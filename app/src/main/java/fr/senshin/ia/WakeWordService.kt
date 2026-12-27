// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
package fr.senshin.ia

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Handler
import android.content.pm.ServiceInfo
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class WakeWordService : Service() {
    companion object {
        const val ACTION_START = "fr.senshin.ia.wake.START"
        const val ACTION_STOP = "fr.senshin.ia.wake.STOP"
        const val ACTION_PAUSE = "fr.senshin.ia.wake.PAUSE"
        const val ACTION_RESUME = "fr.senshin.ia.wake.RESUME"
        const val ACTION_WAKE_ACTIVITY_OPENED = "fr.senshin.ia.wake.ACTIVITY_OPENED"
        const val ACTION_WAKE_ACTIVITY_FAILED = "fr.senshin.ia.wake.ACTIVITY_FAILED"
        private const val EXTRA_WAKE_FAILURE_DETAIL = "fr.senshin.ia.wake.FAILURE_DETAIL"

        private const val CHANNEL_ID = "senshinia_wake_word"
        private const val NOTIFICATION_ID = 2708
        private const val SAMPLE_RATE = 16_000

        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_STOP))
        }

        fun pause(context: Context) {
            context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_PAUSE))
        }

        fun resume(context: Context) {
            val prefs = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("wake_word_enabled", false) ||
                prefs.getBoolean("microphone_manually_muted", false)
            ) {
                Log.d("SenshiniaWake", "Reprise ignorée : le mode réveil est désactivé ou le micro est coupé manuellement.")
                return
            }
            context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_RESUME))
        }

        fun reportWakeActivityOpened(context: Context) {
            context.startService(
                Intent(context, WakeWordService::class.java).setAction(ACTION_WAKE_ACTIVITY_OPENED)
            )
        }

        fun reportWakeActivityFailed(context: Context, detail: String) {
            context.startService(
                Intent(context, WakeWordService::class.java)
                    .setAction(ACTION_WAKE_ACTIVITY_FAILED)
                    .putExtra(EXTRA_WAKE_FAILURE_DETAIL, detail.take(160))
            )
        }
    }

    private data class SpeechCandidate(val text: String, val confidence: Float?)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private val audioEffects = mutableListOf<android.media.audiofx.AudioEffect>()
    private val wakeInitialParts = listOf(
        "sen", "san", "sain", "sein", "sin", "sun", "scen", "scene",
        "shen", "shin", "sens", "sans", "cin", "cinq", "cent", "s en"
    )
    private val wakeFinalParts = listOf(
        "shin", "shine", "chin", "chine", "chien", "chinn", "sheen", "shyn",
        "shene", "chen", "chene", "shien", "chinne", "shinn", "sinn", "shing"
    )
    private val generatedPhoneticAliases: Set<String> by lazy {
        wakeInitialParts.flatMap { first ->
            wakeFinalParts.flatMap { last -> listOf("$first $last", "$first$last") }
        }.toSet()
    }

    @Volatile private var paused = false
    @Volatile private var serviceDestroyed = false
    @Volatile private var lastWakeAt = 0L
    @Volatile private var lastAmbientVoicePauseAt = 0L
    @Volatile private var audioRecord: AudioRecord? = null
    @Volatile private var cpuWakeLock: PowerManager.WakeLock? = null
    @Volatile private var retryDelayMs = 1_000L
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .edit().putBoolean("wake_word_enabled", false).apply()
            mainHandler.removeCallbacks(notificationGuardian)
            paused = true
            running.set(false)
            releaseRecorder()
            releaseCpuWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        // Every restart/resume path must respect the user's persistent wake toggle.
        // In particular, media commands may never turn the microphone back on by themselves.
        val wakePrefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val wakeEnabled = wakePrefs.getBoolean("wake_word_enabled", false)
        val microphoneMuted = wakePrefs.getBoolean("microphone_manually_muted", false)
        if (!wakeEnabled || microphoneMuted) {
            paused = true
            running.set(false)
            mainHandler.removeCallbacks(notificationGuardian)
            releaseRecorder()
            releaseCpuWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_WAKE_ACTIVITY_OPENED -> {
                paused = true
                releaseCpuWakeLock()
                updateNotification("Conversation Senshin ouverte. Parle normalement.")
                scheduleNotificationGuardian()
                return START_STICKY
            }
            ACTION_WAKE_ACTIVITY_FAILED -> {
                val detail = intent.getStringExtra(EXTRA_WAKE_FAILURE_DETAIL).orEmpty()
                paused = false
                updateNotification(
                    if (detail.isBlank()) {
                        "Conversation non ouverte. Le micro de veille reprend ; réessaie « Senshin »."
                    } else {
                        "Ouverture bloquée : $detail. Le micro de veille reprend."
                    }
                )
                startWorkerIfNeeded()
                scheduleNotificationGuardian()
                return START_STICKY
            }
        }

        if (!WakeWordModel.isReady(this)) {
            releaseCpuWakeLock()
            updateNotification("Modèle français absent. Télécharge-le depuis Paramètres.")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            releaseCpuWakeLock()
            updateNotification("Microphone non autorisé. Autorise-le dans les réglages Android.")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        // Every start/resume path must be a foreground microphone service. Otherwise Android
        // can create a background service that never gets a working microphone.
        try {
            createNotificationChannel()
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            scheduleNotificationGuardian()
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible de démarrer le service micro", error)
            releaseCpuWakeLock()
            updateNotification("Démarrage micro refusé par Android : ${error.message ?: "autorisation ou économie d'énergie"}")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_PAUSE -> {
                paused = true
                releaseRecorder()
                releaseCpuWakeLock()
                updateNotification("Micro de veille en pause pendant ta commande.")
                return START_STICKY
            }
            ACTION_RESUME -> {
                paused = false
                updateNotification("Micro actif. Dis simplement « Senshin ».")
                startWorkerIfNeeded()
                return START_STICKY
            }
        }

        paused = false
        updateNotification("Initialisation du moteur vocal français…")
        startWorkerIfNeeded()
        return START_STICKY
    }

    private fun startWorkerIfNeeded() {
        if (serviceDestroyed || paused) return
        acquireCpuWakeLock()
        if (!running.compareAndSet(false, true)) return
        worker = Thread({ listenLoop() }, "Senshinia-Hotword").apply {
            isDaemon = true
            start()
        }
    }

    private fun listenLoop() {
        var model: Model? = null
        var recognizer: Recognizer? = null
        try {
            LibVosk.setLogLevel(LogLevel.WARNINGS)
            model = Model(WakeWordModel.directory(this).absolutePath)
            // Keep the full French vocabulary: a restrictive grammar was biasing
            // the decoder toward the wrong phrase ("une chine") instead of hearing the audio.
            // Use n-best alternatives to recover different plausible spellings of the wake word.
            recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
            // Enough alternatives for French homophones without a costly oversized n-best list.
            recognizer.setMaxAlternatives(8)
            val minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) throw IllegalStateException("Taille de tampon microphone invalide.")
            // Short reads let Vosk update partial hypotheses while the wake word is spoken.
            val recorderBufferSize = maxOf(minBuffer, 4_096)
            val buffer = ByteArray(2_048)

            var utteranceAudioBytes = 0L
            var previousPartialWakeText = ""
            var stablePartialWakeReads = 0
            var recorderWakeHeardAtMs = 0L
            while (running.get()) {
                if (paused) {
                    utteranceAudioBytes = 0L
                    previousPartialWakeText = ""
                    stablePartialWakeReads = 0
                    Thread.sleep(100)
                    continue
                }

                val recorder = audioRecord ?: createRecorder(recorderBufferSize).also { audioRecord = it }
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("Android n'a pas initialisé le microphone (AudioRecord).")
                }
                if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.startRecording()
                    if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                        throw IllegalStateException("Le microphone n'est pas passé en mode écoute.")
                    }
                    retryDelayMs = 1_000L
                    updateNotification("Microphone actif. Dis « Senshin ».")
                }

                val count = try {
                    recorder.read(buffer, 0, buffer.size)
                } catch (error: Exception) {
                    Log.e("SenshiniaWake", "Lecture microphone impossible", error)
                    -1
                }
                if (count < 0) {
                    throw IllegalStateException("Erreur de lecture du microphone (code $count).")
                }
                if (count == 0) continue
                utteranceAudioBytes += count.toLong()

                val isFinal = recognizer.acceptWaveForm(buffer, count)
                if (!isFinal) {
                    val partial = extractPartialSpeech(recognizer.partialResult)
                    val normalizedPartial = normalizeSpeech(partial)
                    if (normalizedPartial.isBlank()) {
                        previousPartialWakeText = ""
                        stablePartialWakeReads = 0
                    } else if (normalizedPartial == previousPartialWakeText) {
                        stablePartialWakeReads++
                    } else {
                        previousPartialWakeText = normalizedPartial
                        stablePartialWakeReads = 1
                    }
                    val partialDurationMs = (
                        utteranceAudioBytes * 1_000L / (SAMPLE_RATE.toLong() * 2L)
                    ).toInt()

                    // Headset-only speech activity. The existing on-device French
                    // decoder acts as a local speech signal; transcript text is not retained.
                    if (stablePartialWakeReads >= 2) {
                        pauseMusicForRecognizedVoice(partialDurationMs, partial.isNotBlank())
                    }

                    if (stablePartialWakeReads >= 2 &&
                        isWakePhrase(partial, null, partialDurationMs, true, true)
                    ) {
                        val recorderActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                            .getBoolean("recorder_active", false)
                        if (recorderActive) {
                            // During an OEM recording session, keep listening locally instead
                            // of opening Senshinia over the Dictaphone and stealing the mic.
                            recorderWakeHeardAtMs = android.os.SystemClock.elapsedRealtime()
                        } else if (requestWakeConversation(SpeechCandidate(partial, null), partialDurationMs)) {
                            break
                        }
                    }
                    continue
                }

                previousPartialWakeText = ""
                stablePartialWakeReads = 0
                val utteranceDurationMs = (
                    utteranceAudioBytes * 1_000L / (SAMPLE_RATE.toLong() * 2L)
                ).toInt()
                utteranceAudioBytes = 0L

                // Never activate from a partial hypothesis: wait until the complete short
                // utterance is closed, then inspect all decoder alternatives and confidences.
                val candidates = extractSpeechCandidates(recognizer.result)
                val spoken = candidates.firstOrNull()?.text.orEmpty()
                // Also evaluate completed short utterances: some one-word replies do
                // not produce two identical partial Vosk hypotheses before finalization.
                if (spoken.isNotBlank()) {
                    pauseMusicForRecognizedVoice(utteranceDurationMs, true)
                }
                val recorderSessionActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                    .getBoolean("recorder_active", false)
                if (recorderSessionActive) {
                    // Never retain or display words recorded by the phone's Dictaphone.
                    updateNotification("Dictaphone actif. Dis « Senshin, arrête l'enregistrement » pour arrêter.")
                } else if (spoken.isNotBlank()) {
                    if (SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) {
                        updateNotification("Écoute locale active avec les écouteurs autorisés. En attente de « Senshin ».")
                    } else {
                        Log.v(
                            "SenshiniaWake",
                            "Hypothèses locales : ${candidates.joinToString(" | ") { "${it.text} (${it.confidence ?: -1f})" }}"
                        )
                        updateNotification(
                            "Entendu : « $spoken » (${utteranceDurationMs} ms). En attente de « Senshin »."
                        )
                    }
                }
                val wakeMatch = candidates.withIndex().firstOrNull { (index, candidate) ->
                    isWakePhrase(candidate.text, candidate.confidence, utteranceDurationMs, index == 0, false)
                }?.value
                val recorderActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                    .getBoolean("recorder_active", false)
                if (recorderActive) {
                    val nowElapsed = android.os.SystemClock.elapsedRealtime()
                    val heardWakeRecently = recorderWakeHeardAtMs > 0L &&
                        nowElapsed - recorderWakeHeardAtMs <= 8_000L
                    val stopCommand = candidates.firstOrNull { candidate ->
                        val hasWake = isWakePhrase(
                            candidate.text, candidate.confidence, utteranceDurationMs,
                            candidates.firstOrNull() == candidate, false
                        )
                        (hasWake || heardWakeRecently) && isRecorderStopCommand(candidate.text)
                    }
                    if (stopCommand != null) {
                        val dispatched = SenshinMediaNotificationListener.requestRecorderStop() ||
                            EmergencyKeyAccessibilityService.requestRecorderStopFromVisibleUi()
                        updateNotification(
                            if (dispatched) {
                                "Commande d'arrêt envoyée au Dictaphone. Vérifie que le compteur s'arrête puis sauvegarde."
                            } else {
                                "Je ne trouve pas l'action Arrêter du Dictaphone. Arrête-le depuis sa notification ou son bouton rouge."
                            }
                        )
                        recorderWakeHeardAtMs = 0L
                    } else if (wakeMatch != null) {
                        recorderWakeHeardAtMs = nowElapsed
                        updateNotification("J'ai entendu « Senshin ». Dis maintenant « arrête l'enregistrement ».")
                    } else if (!heardWakeRecently) {
                        recorderWakeHeardAtMs = 0L
                    }
                    // Do not open the normal assistant while the OEM Dictaphone is recording.
                    continue
                }
                if (wakeMatch != null && requestWakeConversation(wakeMatch, utteranceDurationMs)) break
            }
        } catch (error: Exception) {
            val wakeEnabled = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .getBoolean("wake_word_enabled", false)
            // Do not turn a deliberate pause into an automatic restart.
            val shouldRetry = wakeEnabled && !paused && !serviceDestroyed
            // A transient AudioRecord/Vosk error must not permanently disable wake detection.
            paused = !shouldRetry
            Log.e("SenshiniaWake", "Erreur du détecteur vocal ; reprise automatique si le réveil reste activé.", error)
            updateNotification(
                if (shouldRetry) "Détection interrompue. Reprise automatique en cours…"
                else "Mode réveil arrêté : ${error.message ?: "microphone indisponible"}"
            )
        } finally {
            releaseRecorder()
            try { recognizer?.close() } catch (_: Exception) {}
            try { model?.close() } catch (_: Exception) {}
            running.set(false)
            worker = null
            val shouldRestart = !serviceDestroyed && !paused && WakeWordModel.isReady(this) &&
                getSharedPreferences("senshin_local_data", MODE_PRIVATE).getBoolean("wake_word_enabled", false)
            if (shouldRestart) {
                val retryIn = retryDelayMs
                retryDelayMs = (retryDelayMs * 2L).coerceAtMost(15_000L)
                updateNotification("Veille vocale en reprise automatique…")
                mainHandler.postDelayed({
                    if (!serviceDestroyed && !paused && !running.get()) startWorkerIfNeeded()
                }, retryIn)
            } else {
                releaseCpuWakeLock()
            }
        }
    }

    private fun pauseMusicForRecognizedVoice(durationMs: Int, hasTranscript: Boolean) {
        if (!hasTranscript || durationMs < 220) return
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (nowElapsed - lastAmbientVoicePauseAt < 1_000L) return
        if (!SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) return

        val audioManager = getSystemService(android.media.AudioManager::class.java)
        if (audioManager?.mode != android.media.AudioManager.MODE_NORMAL) return
        if (!SenshinDeviceActions.isAnyExternalMediaPlaying(this)) return

        lastAmbientVoicePauseAt = nowElapsed
        val pausedCount = SenshinDeviceActions.pauseAllActiveMedia(this)
        if (pausedCount > 0) {
            Log.i(
                "SenshinHeadsetVoicePause",
                "Voix détectée avec le périphérique autorisé ; lecture média mise en pause ($pausedCount session(s))."
            )
        } else {
            Log.w(
                "SenshinHeadsetVoicePause",
                "Voix détectée et média actif, mais aucun lecteur n'a confirmé la pause."
            )
        }
    }

    private fun acquireCpuWakeLock() {
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        synchronized(this) {
            if (cpuWakeLock?.isHeld == true) return
            try {
                val lock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "$packageName:SenshinWakeWord"
                )
                lock.setReferenceCounted(false)
                lock.acquire()
                cpuWakeLock = lock
            } catch (error: Exception) {
                Log.w("SenshiniaWake", "Verrou CPU écran éteint indisponible.", error)
            }
        }
    }

    private fun releaseCpuWakeLock() {
        synchronized(this) {
            val lock = cpuWakeLock
            cpuWakeLock = null
            try {
                if (lock?.isHeld == true) lock.release()
            } catch (error: Exception) {
                Log.w("SenshiniaWake", "Libération du verrou CPU impossible.", error)
            }
        }
    }

    private fun createRecorder(bufferSize: Int): AudioRecord {
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        attachAudioEffects(recorder)
        return recorder
    }

    private fun attachAudioEffects(recorder: AudioRecord) {
        // Enable only effects supported by the handset. Each failure is non-fatal.
        try {
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(recorder.audioSessionId)?.let {
                    it.enabled = true
                    audioEffects += it
                    Log.i("SenshiniaWake", "Réduction du bruit microphone activée.")
                }
            }
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Réduction du bruit indisponible.", error)
        }
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(recorder.audioSessionId)?.let {
                    it.enabled = true
                    audioEffects += it
                    Log.i("SenshiniaWake", "Réduction de l'écho activée.")
                }
            }
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Réduction de l'écho indisponible.", error)
        }
        try {
            if (AutomaticGainControl.isAvailable()) {
                AutomaticGainControl.create(recorder.audioSessionId)?.let {
                    it.enabled = true
                    audioEffects += it
                    Log.i("SenshiniaWake", "Gain automatique du microphone activé.")
                }
            }
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Gain automatique indisponible.", error)
        }
    }

    private fun extractSpeechCandidates(json: String): List<SpeechCandidate> {
        return try {
            val parsed = JSONObject(json)
            val alternatives = parsed.optJSONArray("alternatives")
            val candidates = mutableListOf<SpeechCandidate>()
            if (alternatives != null) {
                for (index in 0 until alternatives.length()) {
                    val alternative = alternatives.optJSONObject(index) ?: continue
                    val text = alternative.optString("text").trim()
                    if (text.isNotBlank()) {
                        val confidence = alternative.optDouble("confidence", Double.NaN)
                            .takeIf { !it.isNaN() }?.toFloat()
                        candidates += SpeechCandidate(text, confidence)
                    }
                }
            }
            if (candidates.isEmpty()) {
                val text = parsed.optString("text").trim()
                if (text.isNotBlank()) candidates += SpeechCandidate(text, null)
            }
            candidates.distinctBy { it.text.lowercase(Locale.FRENCH) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractPartialSpeech(json: String): String =
        try {
            JSONObject(json).optString("partial")
        } catch (_: Exception) {
            ""
        }

    private fun normalizeSpeech(value: String): String {
        val withoutAccents = java.text.Normalizer.normalize(
            value.lowercase(Locale.FRENCH).replace("’", "'"),
            java.text.Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "")
        return withoutAccents
            .replace(Regex("[^a-z0-9']"), " ")
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isWakePhrase(
        value: String,
        confidence: Float?,
        durationMs: Int,
        isPrimaryHypothesis: Boolean,
        partial: Boolean
    ): Boolean {
        val normalized = normalizeSpeech(value)
        if (normalized.isBlank()) return false
        val tokens = normalized.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return false
        val durationOkay = if (partial) durationMs in 300..5_500 else durationMs in 180..12_000
        if (!durationOkay) return false

        val directNames = setOf("senshin", "senshine", "senshinia", "shenzhen")
        // The user may say "hey Senshin" or continue with a command in the same
        // sentence. Do not reject a valid wake word simply because more than four
        // words follow it.
        val directNameIndex = tokens.indexOfFirst { it in directNames }
        if (directNameIndex in 0..1 || normalized.startsWith("shen zhen")) {
            return isPrimaryHypothesis || (confidence != null && confidence >= 0.24f)
        }

        if (tokens.size > 4) return false
        val observedMisrecognitions = setOf(
            "une chine", "une scene", "sunshine", "la sunshine",
            "sun shine", "la sun shine", "scene chine", "la scene chine",
            "une scene chine"
        )
        if (normalized in observedMisrecognitions) {
            return isPrimaryHypothesis || (confidence != null && confidence >= 0.30f)
        }
        return !partial && normalized in generatedPhoneticAliases &&
            confidence != null && confidence >= 0.42f
    }

    private fun isRecorderStopCommand(value: String): Boolean {
        val normalized = normalizeSpeech(value)
        val stopRequested = Regex("""\b(?:arrete|arretes|stop|annule|annules|termine|termines|finis|stoppe)\b""")
            .containsMatchIn(normalized)
        if (!stopRequested) return false
        val mentionsRecorder = Regex("""\b(?:enregistrement|enregistreur|dictaphone|enregistrer|enregistre)\b""")
            .containsMatchIn(normalized)
        // Also allow the short follow-up "arrête" after the wake word was heard.
        return mentionsRecorder || normalized.split(" ").size <= 2
    }

    private fun requestWakeConversation(match: SpeechCandidate, durationMs: Int): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastWakeAt <= 3_000L) return false
        lastWakeAt = now
        Log.i(
            "SenshiniaWake",
            "Mot de réveil accepté : " + match.text +
                " (confiance " + (match.confidence ?: -1f) +
                ", durée " + durationMs + " ms)."
        )
        paused = true
        releaseRecorder()
        updateNotification("« Senshin » reconnu. Ouverture et démarrage du micro de conversation…")
        mainHandler.post {
            val requested = SenshinVoiceInteractionService.showWakeSession(this)
            if (!requested) {
                Log.w("SenshiniaWake", "Session Assistant non demandée : le service vocal Android est indisponible.")
                updateNotification("Réveil bloqué : Android n'a pas activé le service Assistant vocal Senshinia. Le micro de veille reprend.")
                paused = false
                startWorkerIfNeeded()
            }
        }
        return true
    }

    private fun releaseRecorder() {
        val old = audioRecord
        audioRecord = null
        try { old?.stop() } catch (_: Exception) {}
        audioEffects.forEach { effect ->
            try { effect.enabled = false } catch (_: Exception) {}
            try { effect.release() } catch (_: Exception) {}
        }
        audioEffects.clear()
        try { old?.release() } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Mode réveil Senshinia",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Indique quand Senshinia écoute localement le mot de réveil." }
            )
        }
    }

    private fun buildNotification(message: String = "En veille locale. Dis simplement « Senshin »."): Notification {
        val openApp = PendingIntent.getActivity(
            this, 2708, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Senshinia — veille vocale active")
            .setContentText(message)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
            .apply {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
    }

    /**
     * Android 13+ lets users dismiss some foreground-service notifications. Keep
     * the microphone service running and restore its ongoing notice if it vanishes,
     * provided notifications remain enabled for this app/channel.
     */
    private val notificationGuardian = object : Runnable {
        override fun run() {
            if (serviceDestroyed) return
            val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
            if (!prefs.getBoolean("wake_word_enabled", false) ||
                prefs.getBoolean("microphone_manually_muted", false)
            ) return

            val manager = getSystemService(NotificationManager::class.java)
            if (manager != null && manager.areNotificationsEnabled()) {
                val channelEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
                } else true
                val isVisible = try {
                    manager.activeNotifications.any { it.id == NOTIFICATION_ID }
                } catch (_: Exception) {
                    true
                }

                if (channelEnabled && !isVisible) {
                    try {
                        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                        } else 0
                        ServiceCompat.startForeground(
                            this@WakeWordService,
                            NOTIFICATION_ID,
                            buildNotification("Veille vocale active. Dis « Senshin »."),
                            type
                        )
                        Log.i("SenshiniaWake", "Notification de veille restaurée après disparition.")
                    } catch (error: Exception) {
                        Log.w("SenshiniaWake", "Restauration de la notification impossible.", error)
                    }
                }
            }
            mainHandler.postDelayed(this, 5_000L)
        }
    }

    private fun scheduleNotificationGuardian() {
        mainHandler.removeCallbacks(notificationGuardian)
        mainHandler.postDelayed(notificationGuardian, 5_000L)
    }

    private fun updateNotification(message: String) {
        try {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification(message))
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Impossible de mettre à jour la notification du réveil.", error)
        }
    }

    override fun onDestroy() {
        serviceDestroyed = true
        mainHandler.removeCallbacks(notificationGuardian)
        running.set(false)
        paused = true
        releaseRecorder()
        releaseCpuWakeLock()
        super.onDestroy()
    }
}
