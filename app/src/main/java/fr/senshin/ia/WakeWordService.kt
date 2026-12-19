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
import android.os.Build
import android.os.IBinder
import android.os.Looper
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

        private const val CHANNEL_ID = "senshinia_wake_word"
        private const val NOTIFICATION_ID = 2708
        private const val SAMPLE_RATE = 16_000
        private const val WAKE_WORD_GRAMMAR =
            """["une chine", "sans chien", "saint chien", "ce chien", "[unk]"]"""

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
            context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_RESUME))
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    @Volatile private var paused = false
    @Volatile private var serviceDestroyed = false
    @Volatile private var lastWakeAt = 0L
    @Volatile private var audioRecord: AudioRecord? = null
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                    .edit().putBoolean("wake_word_enabled", false).apply()
                paused = true
                running.set(false)
                releaseRecorder()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!WakeWordModel.isReady(this)) {
            updateNotification("Modèle français absent. Télécharge-le depuis Paramètres.")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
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
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible de démarrer le service micro", error)
            updateNotification("Démarrage micro refusé par Android : ${error.message ?: "autorisation ou économie d'énergie"}")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_PAUSE -> {
                paused = true
                releaseRecorder()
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
            // Bias the small French model toward the closest forms it commonly gives
            // for the custom name. [unk] preserves a safe fallback for anything else.
            // If this model build has no look-ahead graph, fall back to its full vocabulary.
            recognizer = try {
                Recognizer(model, SAMPLE_RATE.toFloat(), WAKE_WORD_GRAMMAR)
            } catch (grammarError: Exception) {
                Log.w("SenshiniaWake", "Grammaire de réveil indisponible ; retour au modèle français complet.", grammarError)
                Recognizer(model, SAMPLE_RATE.toFloat())
            }
            recognizer.setMaxAlternatives(5)
            val minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) throw IllegalStateException("Taille de tampon microphone invalide.")
            val buffer = ByteArray(maxOf(minBuffer * 2, 8_192))

            while (running.get()) {
                if (paused) {
                    Thread.sleep(100)
                    continue
                }

                val recorder = audioRecord ?: createRecorder(buffer.size).also { audioRecord = it }
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("Android n'a pas initialisé le microphone (AudioRecord).")
                }
                if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.startRecording()
                    if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                        throw IllegalStateException("Le microphone n'est pas passé en mode écoute.")
                    }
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

                val isFinal = recognizer.acceptWaveForm(buffer, count)
                val json = if (isFinal) recognizer.result else recognizer.partialResult
                val candidates = extractSpeechCandidates(json, isFinal)
                val spoken = candidates.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    Log.v("SenshiniaWake", "Transcriptions locales : ${candidates.joinToString(" | ")}")
                    if (isFinal) updateNotification("Entendu : « $spoken ». En attente de « Senshin ».")
                }
                val wakeMatch = candidates.firstOrNull { isWakePhrase(it) }
                if (wakeMatch != null) {
                    val now = System.currentTimeMillis()
                    if (now - lastWakeAt > 3_000) {
                        lastWakeAt = now
                        Log.i("SenshiniaWake", "Mot de réveil reconnu : $wakeMatch")
                        paused = true
                        releaseRecorder()
                        updateNotification("« Senshin » reconnu. Ouverture de l'assistant…")
                        mainHandler.post {
                            val shown = SenshinVoiceInteractionService.showWakeSession()
                            if (!shown) {
                                Log.w("SenshiniaWake", "Échec : Senshinia n'est pas l'assistant Android actif.")
                                updateNotification("Réveil bloqué : choisis Senshinia comme assistant Android.")
                                paused = false
                            }
                        }
                    }
                }
            }
        } catch (error: Exception) {
            paused = true
            Log.e("SenshiniaWake", "Le détecteur vocal s'est arrêté", error)
            updateNotification("Mode réveil arrêté : ${error.message ?: "modèle ou microphone indisponible"}")
        } finally {
            releaseRecorder()
            try { recognizer?.close() } catch (_: Exception) {}
            try { model?.close() } catch (_: Exception) {}
            running.set(false)
            worker = null
            if (!serviceDestroyed && !paused && WakeWordModel.isReady(this) &&
                getSharedPreferences("senshin_local_data", MODE_PRIVATE).getBoolean("wake_word_enabled", false)
            ) {
                mainHandler.postDelayed({
                    if (!serviceDestroyed && !paused && !running.get()) startWorkerIfNeeded()
                }, 1_000)
            }
        }
    }

    private fun createRecorder(bufferSize: Int): AudioRecord {
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
    }

    private fun extractSpeechCandidates(json: String, isFinal: Boolean): List<String> {
        return try {
            val parsed = JSONObject(json)
            val candidates = mutableListOf(parsed.optString(if (isFinal) "text" else "partial"))
            if (isFinal) {
                val alternatives = parsed.optJSONArray("alternatives")
                if (alternatives != null) {
                    for (index in 0 until alternatives.length()) {
                        val alternative = alternatives.optJSONObject(index) ?: continue
                        candidates += alternative.optString("text")
                    }
                }
            }
            candidates.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeSpeech(value: String): String =
        value.lowercase(Locale.FRENCH)
            .replace("’", "'")
            .replace(Regex("[^a-zà-ÿ']"), " ")
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            for (j in b.indices) {
                val substitution = previous[j] + if (a[i] == b[j]) 0 else 1
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    substitution
                )
            }
            previous = current
        }
        return previous[b.length]
    }

    private fun isWakePhrase(value: String): Boolean {
        val normalized = normalizeSpeech(value)
        if (normalized.isBlank()) return false
        if (normalized.split(" ").any { it == "senshin" }) return true

        // Vosk's general French model often writes the proper name as ordinary words.
        // Match short acoustic look-alikes, but only on a short utterance/window so
        // an unrelated sentence that happens to contain "chien" cannot wake the app.
        val variants = setOf(
            "senshin", "senshinia", "senshine",
            // The currently observed French-model error on the user's device:
            // "Senshin" is decoded as "une chine".
            "une chine",
            "sans chien", "saint chien", "sein chien", "ce chien",
            "c est un chien", "c est chien", "c est en chine", "c est une chine",
            "c est chine", "sens chine", "sens chin", "saint chin", "saint chine",
            "sans chin", "cinq chiens", "cinq chine", "cinq chin", "cent chiens",
            "s en chine", "s enchaîne", "s en chain", "s en chêne", "s en chienne",
            "c est shine", "ce chin"
        )

        val words = normalized.split(" ").filter { it.isNotBlank() }
        val candidates = mutableSetOf(normalized)
        for (size in 1..minOf(4, words.size)) {
            for (start in 0..(words.size - size)) {
                candidates += words.subList(start, start + size).joinToString(" ")
            }
        }
        return candidates.any { candidate ->
            variants.any { target ->
                candidate == target ||
                    (kotlin.math.abs(candidate.length - target.length) <= 1 &&
                        editDistance(candidate.replace(" ", ""), target.replace(" ", "")) <= 1)
            }
        }
    }

    private fun releaseRecorder() {
        val old = audioRecord
        audioRecord = null
        try { old?.stop() } catch (_: Exception) {}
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
        val stopService = PendingIntent.getService(
            this, 2709, Intent(this, WakeWordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Senshinia — mode réveil")
            .setContentText(message)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_media_pause, "Désactiver", stopService)
            .build()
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
        running.set(false)
        paused = true
        releaseRecorder()
        super.onDestroy()
    }
}
