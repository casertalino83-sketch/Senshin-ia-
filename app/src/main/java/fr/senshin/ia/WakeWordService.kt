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
import android.media.AudioManager
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.view.KeyEvent
import android.content.BroadcastReceiver
import android.content.IntentFilter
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
        private const val HEADSET_WAKE_COOLDOWN_MS = 1_200L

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

    private data class SpeechCandidate(val text: String, val confidence: Float?)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private var headsetMediaSession: MediaSession? = null
    private var screenReceiverRegistered = false
    private var lastHeadsetWakeAt = 0L
    private val audioEffects = mutableListOf<android.media.audiofx.AudioEffect>()

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // Keep the Bluetooth command session available after lock/unlock transitions.
            if (intent?.action == Intent.ACTION_SCREEN_OFF || intent?.action == Intent.ACTION_SCREEN_ON) {
                headsetMediaSession?.isActive = true
            }
        }
    }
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

        ensureHeadsetMediaSession()
        registerScreenStateReceiver()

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
            // Keep the full French vocabulary: a restrictive grammar was biasing
            // the decoder toward the wrong phrase ("une chine") instead of hearing the audio.
            // Use n-best alternatives to recover different plausible spellings of the wake word.
            recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
            recognizer.setMaxAlternatives(7)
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
                if (!isFinal) continue

                // Never activate from a partial hypothesis: wait until the complete short
                // utterance is closed, then inspect all decoder alternatives and confidences.
                val candidates = extractSpeechCandidates(recognizer.result)
                val spoken = candidates.firstOrNull()?.text.orEmpty()
                if (spoken.isNotBlank()) {
                    Log.v(
                        "SenshiniaWake",
                        "Hypothèses locales : ${candidates.joinToString(" | ") { "${it.text} (${it.confidence ?: -1f})" }}"
                    )
                    updateNotification("Entendu : « $spoken ». En attente de « Senshin ».")
                }
                val wakeMatch = candidates.firstOrNull { isWakePhrase(it.text, it.confidence) }
                if (wakeMatch != null) {
                    val now = System.currentTimeMillis()
                    if (now - lastWakeAt > 3_000) {
                        lastWakeAt = now
                        Log.i("SenshiniaWake", "Mot de réveil reconnu : ${wakeMatch.text} (confiance ${wakeMatch.confidence})")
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

    private fun normalizeSpeech(value: String): String =
        value.lowercase(Locale.FRENCH)
            .replace("’", "'")
            .replace(Regex("[^a-zà-ÿ']"), " ")
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun isWakePhrase(value: String, confidence: Float?): Boolean {
        val normalized = normalizeSpeech(value)
        if (normalized.isBlank()) return false

        // These are direct spellings of the intended name. Keep the match strict so
        // ordinary conversation or a song lyric cannot wake the phone accidentally.
        val directNames = setOf(
            "senshin", "senshine", "senshinia",
            "shenzhen", "shen zhen"
        )
        if (normalized in directNames) return confidence == null || confidence >= 0.25f

        // Recovery spellings actually observed with the French small model. They need
        // a stronger decoder score because they are normal French expressions too.
        val phoneticAliases = setOf(
            "une chine", "sans chien", "saint chien", "sein chien", "ce chien",
            "sens chine", "saint chine", "sans chin", "cinq chiens", "cinq chine",
            "cinq chin", "cent chiens", "s en chine", "s enchaîne", "s en chain",
            "s en chêne", "s en chienne", "ce chin"
        )
        return normalized in phoneticAliases && confidence != null && confidence >= 0.50f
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

    private fun ensureHeadsetMediaSession() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || headsetMediaSession != null) return
        try {
            val session = MediaSession(this, "SenshiniaBluetoothWake")
            session.setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    if (mediaButtonIntent.action == Intent.ACTION_MEDIA_BUTTON) {
                        val event = if (Build.VERSION.SDK_INT >= 33) {
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT) as? KeyEvent
                        }
                        if (event != null && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                            if (event.keyCode == KeyEvent.KEYCODE_VOICE_ASSIST) {
                                triggerHeadsetWake("commande vocale Bluetooth")
                                return true
                            }
                            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
                                triggerHeadsetWake("double appui Bluetooth")
                                return true
                            }
                        }
                    }
                    // Android handles the play/pause double-tap timing and calls onSkipToNext.
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }

                override fun onPlay() {
                    // Preserve a normal single tap by forwarding it to the previous media session.
                    forwardMediaButtonToMusic(KeyEvent.KEYCODE_MEDIA_PLAY)
                }

                override fun onPause() {
                    forwardMediaButtonToMusic(KeyEvent.KEYCODE_MEDIA_PAUSE)
                }

                override fun onSkipToNext() {
                    // Android maps the common double-tap headset gesture to SKIP_TO_NEXT.
                    triggerHeadsetWake("double appui Bluetooth")
                }
            })
            // Android delays a single play/pause tap to see whether a second one follows.
            // Singles are forwarded to the music app; a double tap opens Senshin.
            val audioManager = getSystemService(AudioManager::class.java)
            val musicIsPlaying = audioManager?.isMusicActive == true
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setState(
                        if (musicIsPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                        0L,
                        if (musicIsPlaying) 1f else 0f
                    )
                    .setActions(
                        PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_SKIP_TO_NEXT
                    )
                    .build()
            )
            headsetMediaSession = session
            // It remains active while wake mode is enabled. Single play/pause taps are
            // forwarded to the music app; double taps are routed to Senshin.
            session.isActive = true
            Log.i("SenshiniaWake", "Session Bluetooth Senshin active.")
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'activer la réception des boutons Bluetooth.", error)
        }
    }

    private fun forwardMediaButtonToMusic(keyCode: Int) {
        val session = headsetMediaSession ?: return
        // Temporarily yield media-key priority so the music app can process the single tap.
        try {
            session.isActive = false
            val audioManager = getSystemService(AudioManager::class.java)
            if (audioManager != null) {
                val downTime = android.os.SystemClock.uptimeMillis()
                audioManager.dispatchMediaKeyEvent(
                    KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0)
                )
                audioManager.dispatchMediaKeyEvent(
                    KeyEvent(downTime, downTime + 1L, KeyEvent.ACTION_UP, keyCode, 0)
                )
            }
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Impossible de transmettre l'appui simple à la musique.", error)
        }
        mainHandler.postDelayed({
            if (!serviceDestroyed) {
                try {
                    session.isActive = true
                    val audioManager = getSystemService(AudioManager::class.java)
                    val playing = audioManager?.isMusicActive == true
                    session.setPlaybackState(
                        PlaybackState.Builder()
                            .setState(
                                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                                0L,
                                if (playing) 1f else 0f
                            )
                            .setActions(
                                PlaybackState.ACTION_PLAY_PAUSE or
                                    PlaybackState.ACTION_PLAY or
                                    PlaybackState.ACTION_PAUSE or
                                    PlaybackState.ACTION_SKIP_TO_NEXT
                            )
                            .build()
                    )
                } catch (error: Exception) {
                    Log.w("SenshiniaWake", "Impossible de réactiver les commandes Bluetooth Senshin.", error)
                }
            }
        }, 250L)
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(screenStateReceiver, filter)
            }
            screenReceiverRegistered = true
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Impossible de suivre l'état de l'écran pour les boutons Bluetooth.", error)
        }
    }

    private fun triggerHeadsetWake(source: String) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastHeadsetWakeAt < HEADSET_WAKE_COOLDOWN_MS) return
        lastHeadsetWakeAt = now
        paused = true
        releaseRecorder()
        Log.i("SenshiniaWake", "Déclenchement Senshin depuis les écouteurs : $source")
        updateNotification("Écouteurs détectés. Ouverture de Senshin…")
        mainHandler.post {
            // Headset gesture must open the ordinary Senshin screen directly.
            // Do not call showSession()/ACTION_ASSIST here: those enter Android's
            // assistant surface and may bring back its setup/settings UI.
            val launch = Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_HEADSET_VOICE
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(MainActivity.EXTRA_START_VOICE, true)
            }
            try {
                startActivity(launch)
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Android a bloqué l'ouverture directe depuis les écouteurs.", error)
                updateNotification("Appui détecté, mais Android a bloqué l'ouverture de Senshin.")
                paused = false
            }
        }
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
        if (screenReceiverRegistered) {
            try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) {}
            screenReceiverRegistered = false
        }
        headsetMediaSession?.let {
            try { it.isActive = false } catch (_: Exception) {}
            try { it.release() } catch (_: Exception) {}
        }
        headsetMediaSession = null
        super.onDestroy()
    }
}
