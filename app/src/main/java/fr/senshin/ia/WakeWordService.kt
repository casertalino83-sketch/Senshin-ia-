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
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioManager
import android.media.ToneGenerator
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
        const val ACTION_RESTORE = "fr.senshin.ia.wake.RESTORE"
        const val ACTION_STOP = "fr.senshin.ia.wake.STOP"
        const val ACTION_PAUSE = "fr.senshin.ia.wake.PAUSE"
        const val ACTION_RESUME = "fr.senshin.ia.wake.RESUME"
        const val ACTION_WAKE_SESSION_REQUESTED = "fr.senshin.ia.wake.SESSION_REQUESTED"
        const val ACTION_WAKE_ACTIVITY_LAUNCHED = "fr.senshin.ia.wake.ACTIVITY_LAUNCHED"
        const val ACTION_WAKE_ACTIVITY_OPENED = "fr.senshin.ia.wake.ACTIVITY_OPENED"
        const val ACTION_WAKE_ACTIVITY_FAILED = "fr.senshin.ia.wake.ACTIVITY_FAILED"
        private const val EXTRA_WAKE_FAILURE_DETAIL = "fr.senshin.ia.wake.FAILURE_DETAIL"
        private const val EXTRA_WAKE_REQUEST_ID = "fr.senshin.ia.wake.REQUEST_ID"
        private const val PREF_WAKE_HANDOFF_PENDING = "wake_handoff_pending"
        private const val PREF_WAKE_HANDOFF_STARTED_AT = "wake_handoff_started_at"
        private const val PREF_WAKE_HANDOFF_REQUEST_ID = "wake_handoff_request_id"
        private const val PREF_WAKE_AUDIO_RELEASED = "wake_audio_released"
        private const val PREF_WAKE_HANDOFF_COMMAND = "wake_handoff_command"
        private const val FIRST_COMMAND_WINDOW_MS = 10_000L

        private const val CHANNEL_ID = "senshinia_wake_word"
        private const val NOTIFICATION_ID = 2708
        private const val SAMPLE_RATE = 16_000
        private const val WAKE_HANDOFF_TIMEOUT_MS = 15_000L

        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, WakeWordService::class.java).setAction(ACTION_STOP))
        }

        fun pause(context: Context) {
            context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE).edit()
                .putBoolean(PREF_WAKE_AUDIO_RELEASED, false)
                .commit()
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java).setAction(ACTION_PAUSE),
                "pause"
            )
        }

        fun resume(context: Context) {
            val prefs = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("wake_word_enabled", false) ||
                prefs.getBoolean("microphone_manually_muted", false)
            ) {
                Log.d("SenshiniaWake", "Reprise ignorée : le mode réveil est désactivé ou le micro est coupé manuellement.")
                return
            }
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java).setAction(ACTION_RESUME),
                "reprise"
            )
        }

        private fun dispatchForegroundCommand(context: Context, intent: Intent, label: String) {
            try {
                // VoiceInteractionService is allowed to restore its microphone foreground
                // service from the background. Using startForegroundService also gives a
                // newly-created service the required foreground-start deadline.
                ContextCompat.startForegroundService(context, intent)
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Impossible d'envoyer la commande de $label au service de veille.", error)
            }
        }

        fun reportWakeSessionRequested(context: Context, requestId: Long) {
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java)
                    .setAction(ACTION_WAKE_SESSION_REQUESTED)
                    .putExtra(EXTRA_WAKE_REQUEST_ID, requestId),
                "demande de session Assistant"
            )
        }

        fun reportWakeActivityLaunched(context: Context, requestId: Long) {
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java)
                    .setAction(ACTION_WAKE_ACTIVITY_LAUNCHED)
                    .putExtra(EXTRA_WAKE_REQUEST_ID, requestId),
                "transfert d'écran"
            )
        }

        fun reportWakeActivityOpened(context: Context, requestId: Long) {
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java)
                    .setAction(ACTION_WAKE_ACTIVITY_OPENED)
                    .putExtra(EXTRA_WAKE_REQUEST_ID, requestId),
                "confirmation d'ouverture"
            )
        }

        fun reportWakeActivityFailed(context: Context, detail: String, requestId: Long = 0L) {
            dispatchForegroundCommand(
                context,
                Intent(context, WakeWordService::class.java)
                    .setAction(ACTION_WAKE_ACTIVITY_FAILED)
                    .putExtra(EXTRA_WAKE_FAILURE_DETAIL, detail.take(160))
                    .putExtra(EXTRA_WAKE_REQUEST_ID, requestId),
                "échec d'ouverture"
            )
        }
    }

    private data class SpeechCandidate(val text: String, val confidence: Float?)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private val audioEffects = mutableListOf<android.media.audiofx.AudioEffect>()
    private var wakeReadyToneGenerator: ToneGenerator? = null
    @Volatile private var lastWakeReadyToneAtMs = 0L
    private val wakeInitialParts = listOf(
        "sen", "san", "sain", "sein", "sin", "sun", "scen", "scene",
        "shen", "shin", "sens", "sans", "cin", "cinq", "cent", "s en"
    )
    private val wakeFinalParts = listOf(
        "shin", "shine", "chin", "chine", "chien", "chinn", "sheen", "shyn",
        "shene", "chen", "chene", "shien", "chinne", "shinn", "sinn", "shing"
    )
    private val fastPartialWakeAliases = setOf(
        "senshin", "senshine", "senshinia", "shenzhen",
        "sen shin", "san shin", "sain shin", "sein shin", "sin shin", "sun shin",
        "hey senshin", "hey senshine"
    )
    private val generatedPhoneticAliases: Set<String> by lazy {
        wakeInitialParts.flatMap { first ->
            wakeFinalParts.flatMap { last -> listOf("$first $last", "$first$last") }
        }.toSet()
    }

    @Volatile private var paused = false
    @Volatile private var serviceDestroyed = false
    @Volatile private var lastWakeAt = 0L
    @Volatile private var audioRecord: AudioRecord? = null
    @Volatile private var cpuWakeLock: PowerManager.WakeLock? = null
    @Volatile private var retryDelayMs = 1_000L
    @Volatile private var cachedWakeModel: Model? = null
    @Volatile private var wakeHandoffPending = false
    @Volatile private var screenIsOff = false
    @Volatile private var lastScreenAudioDiagnosticAt = 0L
    private var worker: Thread? = null

    /**
     * Keep the same AudioRecord alive across screen transitions. Recreating the input
     * exactly while HyperOS takes over the keyguard was causing the locked-screen
     * stream to be revoked on some devices.
     */
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenIsOff = true
                    // Do not stop or recreate AudioRecord here. HyperOS can revoke
                    // the just-reopened input when keyguard takes over; retain the live stream.
                    Log.i("SenshiniaWake", "Écran éteint : conservation du même AudioRecord et du verrou CPU.")
                    updateNotification("Écran éteint • écoute maintenue sans couper le micro • dis « Senshin ». ")
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenIsOff = false
                    Log.i("SenshiniaWake", "Écran rallumé : flux AudioRecord conservé.")
                    updateNotification("Écran allumé • veille vocale active • dis « Senshin ». ")
                }
            }
        }
    }

    private val wakeHandoffTimeout = Runnable {
        if (serviceDestroyed) return@Runnable
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val enabled = prefs.getBoolean("wake_word_enabled", false)
        val muted = prefs.getBoolean("microphone_manually_muted", false)
        val pending = prefs.getBoolean(PREF_WAKE_HANDOFF_PENDING, false)
        if (!wakeHandoffPending && !pending) return@Runnable

        wakeHandoffPending = false
        prefs.edit()
            .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
            .putBoolean("wake_service_paused_for_task", false)
            .remove(PREF_WAKE_HANDOFF_STARTED_AT)
            .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
            .apply()

        if (enabled && !muted) {
            Log.e("SenshiniaWake", "Le transfert Assistant a expiré sans confirmation : restauration automatique de la veille.")
            paused = false
            updateNotification("Ouverture non confirmée. Le micro de veille est relancé automatiquement ; redis « Senshin ».")
            startWorkerIfNeeded()
        } else {
            paused = true
            releaseCpuWakeLock()
        }
    }

    private fun restorePendingWakeHandoff(
        prefs: android.content.SharedPreferences,
        retryAssistant: Boolean = true
    ): Boolean {
        if (!prefs.getBoolean(PREF_WAKE_HANDOFF_PENDING, false)) {
            wakeHandoffPending = false
            return false
        }
        val startedAt = prefs.getLong(PREF_WAKE_HANDOFF_STARTED_AT, 0L)
        val requestId = prefs.getLong(PREF_WAKE_HANDOFF_REQUEST_ID, 0L)
        val command = prefs.getString(PREF_WAKE_HANDOFF_COMMAND, "").orEmpty()
        if (startedAt <= 0L || requestId <= 0L) {
            prefs.edit()
                .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                .putBoolean("wake_service_paused_for_task", false)
                .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                .apply()
            wakeHandoffPending = false
            return false
        }

        wakeHandoffPending = true
        paused = true
        // This service instance has no live AudioRecord from the previous process.
        // The conversation recognizer can safely claim the microphone after this point.
        prefs.edit().putBoolean(PREF_WAKE_AUDIO_RELEASED, true).commit()
        val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
        val remaining = (WAKE_HANDOFF_TIMEOUT_MS - elapsed).coerceAtLeast(0L)
        mainHandler.removeCallbacks(wakeHandoffTimeout)
        mainHandler.postDelayed(wakeHandoffTimeout, remaining)

        // If Android killed the service before the Activity was delivered, retry the
        // same request. If the Activity already reported its launch, do not show a
        // second Assistant session over the conversation microphone.
        if (retryAssistant) {
            mainHandler.postDelayed({
                if (!serviceDestroyed && wakeHandoffPending) {
                    SenshinVoiceInteractionService.showWakeSession(this, requestId, command)
                }
            }, 850L)
        }
        return true
    }

    private fun obtainWakeModel(): Model {
        synchronized(this) {
            cachedWakeModel?.let { return it }
            val model = Model(WakeWordModel.directory(this).absolutePath)
            cachedWakeModel = model
            return model
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wakeReadyToneGenerator = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65) }
            .onFailure { Log.w("SenshiniaWake", "Signal sonore de réveil indisponible.", it) }
            .getOrNull()
        try {
            ContextCompat.registerReceiver(
                this,
                screenStateReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenIsOff = !getSystemService(PowerManager::class.java).isInteractive
            Log.i("SenshiniaWake", "Surveillance écran verrouillé installée ; écran éteint=" + screenIsOff + ".")
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Surveillance des transitions écran indisponible.", error)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .edit()
                .putBoolean("wake_word_enabled", false)
                .putBoolean("wake_service_paused_for_task", false)
                .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                .apply()
            mainHandler.removeCallbacks(notificationGuardian)
            mainHandler.removeCallbacks(wakeHandoffTimeout)
            wakeHandoffPending = false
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

        if (!WakeWordModel.isReady(this)) {
            releaseCpuWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            updateNotification("Modèle français absent. Télécharge-le depuis Paramètres.")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            releaseCpuWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            updateNotification("Microphone non autorisé. Autorise-le dans les réglages Android.")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        // Promote every non-stop command, including wake handoff callbacks. A callback can
        // recreate this service after Android/Xiaomi killed its process; it must never resume
        // Vosk as an ordinary background service without a foreground microphone notification.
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
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val action = intent?.action

        when (action) {
            ACTION_WAKE_SESSION_REQUESTED -> {
                val receivedId = intent?.getLongExtra(EXTRA_WAKE_REQUEST_ID, 0L) ?: 0L
                val storedId = prefs.getLong(PREF_WAKE_HANDOFF_REQUEST_ID, 0L)
                if (receivedId > 0L && storedId > 0L && receivedId != storedId) {
                    Log.w("SenshiniaWake", "Ancienne demande Assistant ignorée.")
                    return START_STICKY
                }
                updateNotification("Mot reconnu. Android est sollicité pour ouvrir Senshinia…")
                return START_STICKY
            }
            ACTION_WAKE_ACTIVITY_LAUNCHED -> {
                val receivedId = intent?.getLongExtra(EXTRA_WAKE_REQUEST_ID, 0L) ?: 0L
                val storedId = prefs.getLong(PREF_WAKE_HANDOFF_REQUEST_ID, 0L)
                if (receivedId > 0L && storedId > 0L && receivedId != storedId) {
                    Log.w("SenshiniaWake", "Ancienne confirmation d'ouverture ignorée.")
                    return START_STICKY
                }
                prefs.edit()
                    .putBoolean("wake_service_paused_for_task", true)
                    .putBoolean(PREF_WAKE_AUDIO_RELEASED, true)
                    .commit()
                if (!wakeHandoffPending) restorePendingWakeHandoff(prefs, retryAssistant = false)
                paused = true
                updateNotification("Écran Senshin ouvert — démarrage du microphone de conversation…")
                releaseCpuWakeLock()
                return START_STICKY
            }

            ACTION_WAKE_ACTIVITY_OPENED -> {
                val receivedId = intent?.getLongExtra(EXTRA_WAKE_REQUEST_ID, 0L) ?: 0L
                val storedId = prefs.getLong(PREF_WAKE_HANDOFF_REQUEST_ID, 0L)
                if (receivedId > 0L && storedId > 0L && receivedId != storedId) {
                    Log.w("SenshiniaWake", "Ancienne confirmation de microphone ignorée.")
                    return START_STICKY
                }
                wakeHandoffPending = false
                mainHandler.removeCallbacks(wakeHandoffTimeout)
                prefs.edit()
                    .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                    .putBoolean("wake_service_paused_for_task", true)
                    .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                    .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                    .apply()
                paused = true
                releaseRecorder()
                releaseCpuWakeLock()
                updateNotification("Conversation Senshin ouverte. Parle normalement.")
                return START_STICKY
            }

            ACTION_WAKE_ACTIVITY_FAILED -> {
                val receivedId = intent?.getLongExtra(EXTRA_WAKE_REQUEST_ID, 0L) ?: 0L
                val storedId = prefs.getLong(PREF_WAKE_HANDOFF_REQUEST_ID, 0L)
                if (receivedId > 0L && storedId > 0L && receivedId != storedId) {
                    Log.w("SenshiniaWake", "Ancien échec de transfert ignoré.")
                    return START_STICKY
                }
                wakeHandoffPending = false
                mainHandler.removeCallbacks(wakeHandoffTimeout)
                prefs.edit()
                    .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                    .putBoolean("wake_service_paused_for_task", false)
                    .putBoolean(PREF_WAKE_AUDIO_RELEASED, true)
                    .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                    .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                    .apply()
                val detail = intent.getStringExtra(EXTRA_WAKE_FAILURE_DETAIL).orEmpty()
                paused = false
                updateNotification(
                    if (detail.isBlank()) {
                        "Ouverture bloquée. La veille redémarre ; redis « Senshin »."
                    } else {
                        "Ouverture bloquée : $detail. La veille redémarre."
                    }
                )
                startWorkerIfNeeded()
                return START_STICKY
            }

            ACTION_PAUSE -> {
                wakeHandoffPending = false
                mainHandler.removeCallbacks(wakeHandoffTimeout)
                prefs.edit()
                    .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                    .putBoolean("wake_service_paused_for_task", true)
                    .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                    .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                    .apply()
                paused = true
                releaseRecorder()
                prefs.edit().putBoolean(PREF_WAKE_AUDIO_RELEASED, true).commit()
                releaseCpuWakeLock()
                updateNotification("Micro de veille libéré. Activation du micro de conversation…")
                return START_STICKY
            }

            ACTION_RESUME -> {
                wakeHandoffPending = false
                mainHandler.removeCallbacks(wakeHandoffTimeout)
                prefs.edit()
                    .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                    .putBoolean("wake_service_paused_for_task", false)
                    .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                    .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                    .apply()
                paused = false
                updateNotification("Micro actif. Dis simplement « Senshin ».")
                startWorkerIfNeeded()
                return START_STICKY
            }
        }

        // ACTION_START is an explicit user request from the visible app. RESTORE and
        // Android sticky restarts must instead preserve an active conversation, recorder,
        // or pending Assistant handoff.
        if (action == ACTION_START) {
            wakeHandoffPending = false
            mainHandler.removeCallbacks(wakeHandoffTimeout)
            prefs.edit()
                .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                .putBoolean("wake_service_paused_for_task", false)
                .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                .apply()
            paused = false
            updateNotification("Initialisation de la veille vocale française…")
            startWorkerIfNeeded()
            return START_STICKY
        }

        val handoffRestored = restorePendingWakeHandoff(prefs)
        if (handoffRestored) {
            paused = true
            running.set(false)
            releaseRecorder()
            releaseCpuWakeLock()
            updateNotification("Transfert de conversation en reprise. Le microphone de veille reviendra automatiquement si l'ouverture échoue.")
            return START_STICKY
        }

        val persistedPause = prefs.getBoolean("wake_service_paused_for_task", false)
        val recorderActive = prefs.getBoolean("recorder_active", false)
        if (persistedPause || recorderActive) {
            paused = true
            running.set(false)
            releaseRecorder()
            releaseCpuWakeLock()
            updateNotification(
                if (recorderActive) "Veille en pause pendant l'enregistrement audio."
                else "Veille en pause pendant la conversation."
            )
            return START_STICKY
        }

        paused = false
        updateNotification("Initialisation de la veille vocale française…")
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
            model = obtainWakeModel()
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
            val buffer = ByteArray(1_024)

            var utteranceAudioBytes = 0L
            var previousPartialWakeText = ""
            var stablePartialWakeReads = 0
            var recorderWakeHeardAtMs = 0L
            var partialWakeDetected = false
            var wakeAwaitingCommandUntilMs = 0L
            var wakeAwaitingNotified = false
            while (running.get()) {
                if (paused) {
                    utteranceAudioBytes = 0L
                    previousPartialWakeText = ""
                    stablePartialWakeReads = 0
                    partialWakeDetected = false
                    wakeAwaitingCommandUntilMs = 0L
                    wakeAwaitingNotified = false
                    Thread.sleep(100)
                    continue
                }
                val loopNow = android.os.SystemClock.elapsedRealtime()
                if (wakeAwaitingCommandUntilMs > 0L && loopNow >= wakeAwaitingCommandUntilMs) {
                    partialWakeDetected = false
                    wakeAwaitingCommandUntilMs = 0L
                    wakeAwaitingNotified = false
                    updateNotification("Aucune commande reçue. Le mot de réveil reste en veille.")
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
                    Log.i("SenshiniaWake", "Flux de réveil démarré sur le microphone de reconnaissance du téléphone.")
                    updateNotification("Micro du téléphone actif. Dis « Senshin ».")                }

                val count = try {
                    recorder.read(buffer, 0, buffer.size, AudioRecord.READ_NON_BLOCKING)
                } catch (error: Exception) {
                    Log.e("SenshiniaWake", "Lecture microphone impossible", error)
                    -1
                }
                if (count < 0) {
                    throw IllegalStateException("Erreur de lecture du microphone (code $count).")
                }
                if (count == 0) {
                    try { Thread.sleep(5L) } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        break
                    }
                    continue
                }
                utteranceAudioBytes += count.toLong()

                // RMS is retained only as a screen-off diagnostic; it never pauses music.
                val audioRms = measureAudioRms(buffer, count)
                if (screenIsOff) {
                    val nowElapsed = android.os.SystemClock.elapsedRealtime()
                    if (nowElapsed - lastScreenAudioDiagnosticAt >= 10_000L) {
                        lastScreenAudioDiagnosticAt = nowElapsed
                        updateNotification(
                            "Écran éteint • micro du téléphone actif • signal audio " +
                                audioRms.toInt() + " • dis « Senshin »."
                        )
                    }
                }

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

                    // Wake-word matching uses partial hypotheses for low latency.
                    // Exact "Senshin" hypotheses need one stable read; phonetic aliases
                    // need two stable reads to limit false activations.
                    val isFastExactPartial = normalizedPartial in fastPartialWakeAliases &&
                        normalizedPartial in setOf("senshin", "senshine", "senshinia", "shenzhen", "hey senshin", "hey senshine")
                    val requiredStableReads = if (isFastExactPartial) 1 else 2
                    if (wakeAwaitingCommandUntilMs > android.os.SystemClock.elapsedRealtime() && normalizedPartial.isNotBlank()) {
                        wakeAwaitingCommandUntilMs = android.os.SystemClock.elapsedRealtime() + FIRST_COMMAND_WINDOW_MS
                    }
                    if (stablePartialWakeReads >= requiredStableReads &&
                        isWakePhrase(partial, null, partialDurationMs, true, true)
                    ) {
                        val recorderActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                            .getBoolean("recorder_active", false)
                        if (recorderActive) {
                            // During an OEM recording session, keep listening locally instead
                            // of opening Senshinia over the Dictaphone and stealing the mic.
                            recorderWakeHeardAtMs = android.os.SystemClock.elapsedRealtime()
                        } else {
                            // A partial hypothesis only arms wake mode; it must not release AudioRecord.
                            // Vosk keeps listening so the first command is captured without a mic gap.
                            partialWakeDetected = true
                            wakeAwaitingCommandUntilMs = android.os.SystemClock.elapsedRealtime() + FIRST_COMMAND_WINDOW_MS
                            if (!wakeAwaitingNotified) {
                                wakeAwaitingNotified = true
                                playWakeReadyTone()
                                updateNotification("Senshin détecté • micro prêt • parle maintenant…")
                            }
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
                // Speech-triggered music pause is handled from raw PCM frames above;
                // Vosk remains responsible only for recognizing the wake phrase/commands.
                val recorderSessionActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                    .getBoolean("recorder_active", false)
                if (recorderSessionActive) {
                    // Never retain or display words recorded by the phone's Dictaphone.
                    updateNotification("Dictaphone actif. Dis « Senshin, arrête l'enregistrement » pour arrêter.")
                } else if (spoken.isNotBlank()) {
                    Log.v(
                        "SenshiniaWake",
                        "Hypothèses locales : ${candidates.joinToString(" | ") { "${it.text} (${it.confidence ?: -1f})" }}"
                    )
                    updateNotification(
                        "Entendu : « $spoken » (${utteranceDurationMs} ms). En attente de « Senshin »."
                    )
                }
                val wakeMatch = candidates.withIndex().firstOrNull { (index, candidate) ->
                    isWakePhrase(candidate.text, candidate.confidence, utteranceDurationMs, index == 0, false)
                }?.value
                val partialWakeMatched = partialWakeDetected
                partialWakeDetected = false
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
                        val dispatched = try {
                            SenshinRecorderService.stop(this)
                            true
                        } catch (error: Exception) {
                            Log.w("SenshinRecorder", "Arrêt vocal de l'enregistrement Senshinia impossible.", error)
                            false
                        }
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
                val awaitingCommand = wakeAwaitingCommandUntilMs > android.os.SystemClock.elapsedRealtime()
                val candidateWithWakeAndCommand = candidates.firstOrNull { candidate ->
                    isWakePhrase(candidate.text, candidate.confidence, utteranceDurationMs, candidates.firstOrNull() == candidate, false) &&
                        extractCommandAfterWake(candidate.text).isNotBlank()
                }
                val wakeWasDetected = wakeMatch != null || partialWakeMatched || awaitingCommand
                if (wakeWasDetected) {
                    val sourceText = candidateWithWakeAndCommand?.text ?: run {
                        val primary = spoken
                        if ((wakeMatch != null || partialWakeMatched) && extractCommandAfterWake(primary) == primary) {
                            wakeMatch?.text ?: primary
                        } else {
                            primary
                        }
                    }
                    val command = if (wakeMatch != null || partialWakeMatched || candidateWithWakeAndCommand != null) {
                        extractCommandAfterWake(sourceText)
                    } else {
                        sourceText.trim()
                    }
                    if (command.isBlank()) {
                        wakeAwaitingCommandUntilMs = android.os.SystemClock.elapsedRealtime() + FIRST_COMMAND_WINDOW_MS
                        if (!wakeAwaitingNotified) {
                            wakeAwaitingNotified = true
                            updateNotification("Senshin entendu. J’écoute ta commande pendant 10 secondes…")
                        } else {
                            updateNotification("Senshin entendu. Dis ta commande maintenant…")
                        }
                    } else {
                        wakeAwaitingCommandUntilMs = 0L
                        wakeAwaitingNotified = false
                        val acceptedMatch = wakeMatch ?: candidateWithWakeAndCommand ?: SpeechCandidate("senshin $sourceText", null)
                        if (requestWakeConversation(acceptedMatch, utteranceDurationMs, command)) break
                        wakeAwaitingCommandUntilMs = android.os.SystemClock.elapsedRealtime() + FIRST_COMMAND_WINDOW_MS
                        wakeAwaitingNotified = true
                    }
                }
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
            // Keep the Vosk model resident for the next wake cycle. Reopening the
            // model after every conversation caused avoidable cold-start latency.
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

    private fun playWakeReadyTone() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastWakeReadyToneAtMs < 1_000L) return
        lastWakeReadyToneAtMs = now
        val tone = wakeReadyToneGenerator ?: return
        runCatching { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 80) }
        mainHandler.postDelayed({
            if (!serviceDestroyed && !paused) {
                runCatching { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 80) }
            }
        }, 150L)
    }

    private fun measureAudioRms(buffer: ByteArray, count: Int): Double {
        val sampleCount = count / 2
        if (sampleCount < 1) return 0.0
        var sumSquares = 0.0
        for (index in 0 until sampleCount) {
            val offset = index * 2
            val low = buffer[offset].toInt() and 0xFF
            val high = buffer[offset + 1].toInt()
            val sample = (high shl 8) or low
            sumSquares += sample.toDouble() * sample.toDouble()
        }
        return kotlin.math.sqrt(sumSquares / sampleCount.toDouble())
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

    /** Removes the spoken wake word while preserving the original French command text. */
    private fun extractCommandAfterWake(value: String): String {
        val prefix = Regex(
            """(?i)^\s*(?:(?:hey|hé)\s+)?(?:(?:senshin(?:\s+ia|ia|e)?)|shenzhen|sen\s+shin|san\s+shin|sain\s+shin|sein\s+shin|sin\s+shin|sun\s+shin|une\s+chine|une\s+scene|sunshine|sun\s+shine|la\s+sunshine|scene\s+chine|la\s+scene\s+chine)\b[\s,;:!?.,\-–—]*"""
        )
        return value.replaceFirst(prefix, "").trim()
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
        val durationOkay = if (partial) durationMs in 220..5_500 else durationMs in 180..12_000
        if (!durationOkay) return false

        val directNames = setOf("senshin", "senshine", "senshinia", "shenzhen")
        // The user may say "hey Senshin" or continue with a command in the same
        // sentence. Do not reject a valid wake word simply because more than four
        // words follow it.
        val directNameIndex = tokens.indexOfFirst { it in directNames }
        if (directNameIndex in 0..1 || normalized.startsWith("shen zhen")) {
            return isPrimaryHypothesis || (confidence != null && confidence >= 0.24f)
        }
        if (partial && normalized in fastPartialWakeAliases && tokens.size <= 2) {
            return isPrimaryHypothesis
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

    private fun requestWakeConversation(match: SpeechCandidate, durationMs: Int, firstCommand: String): Boolean {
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
        val requestId = android.os.SystemClock.elapsedRealtimeNanos().coerceAtLeast(1L)
        getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
            .putBoolean("wake_service_paused_for_task", true)
            .putBoolean(PREF_WAKE_HANDOFF_PENDING, true)
            .putBoolean(PREF_WAKE_AUDIO_RELEASED, false)
            .putLong(PREF_WAKE_HANDOFF_STARTED_AT, System.currentTimeMillis())
            .putLong(PREF_WAKE_HANDOFF_REQUEST_ID, requestId)
            .putString(PREF_WAKE_HANDOFF_COMMAND, firstCommand.trim())
            .commit()
        // Close AudioRecord and its effects before the system Assistant is asked to
        // start SpeechRecognizer. MainActivity waits on PREF_WAKE_AUDIO_RELEASED,
        // rather than guessing that a fixed 400 ms delay is enough.
        releaseRecorder()
        getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
            .putBoolean(PREF_WAKE_AUDIO_RELEASED, true)
            .commit()
        Log.i("SenshiniaWake", "AudioRecord de réveil et effets audio libérés avant le transfert du micro.")
        wakeHandoffPending = true
        mainHandler.removeCallbacks(wakeHandoffTimeout)
        mainHandler.postDelayed(wakeHandoffTimeout, WAKE_HANDOFF_TIMEOUT_MS)
        updateNotification("« Senshin » reconnu. Ouverture de la conversation et transfert du microphone…")
        mainHandler.post {
            val requested = SenshinVoiceInteractionService.showWakeSession(this, requestId, firstCommand.trim())
            if (!requested) {
                wakeHandoffPending = false
                mainHandler.removeCallbacks(wakeHandoffTimeout)
                getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
                    .putBoolean(PREF_WAKE_HANDOFF_PENDING, false)
                    .putBoolean("wake_service_paused_for_task", false)
                    .remove(PREF_WAKE_HANDOFF_STARTED_AT)
                    .remove(PREF_WAKE_HANDOFF_REQUEST_ID)
                    .remove(PREF_WAKE_HANDOFF_COMMAND)
                    .apply()
                Log.w("SenshiniaWake", "Session Assistant non demandée : la veille vocale reprend.")
                updateNotification("Ouverture de Senshinia impossible. La veille vocale reprend ; redis « Senshin ».")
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
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WAKE_WORD
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        val openApp = PendingIntent.getActivity(
            this, 2708, openAppIntent,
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
                        // Fallback notification-only re-post if the system refuses a
                        // foreground-promotion refresh while the service is already running.
                        try {
                            manager.notify(
                                NOTIFICATION_ID,
                                buildNotification("Veille vocale active. Dis « Senshin ».")
                            )
                        } catch (notifyError: Exception) {
                            Log.w("SenshiniaWake", "Restauration de la notification impossible.", notifyError)
                        }
                        Log.w("SenshiniaWake", "Actualisation foreground refusée ; tentative notify().", error)
                    }
                }
            }
            mainHandler.postDelayed(this, 2_000L)
        }
    }

    private fun scheduleNotificationGuardian() {
        mainHandler.removeCallbacks(notificationGuardian)
        mainHandler.postDelayed(notificationGuardian, 2_000L)
    }

    private fun updateNotification(message: String) {
        try {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification(message))
        } catch (error: Exception) {
            Log.w("SenshiniaWake", "Impossible de mettre à jour la notification du réveil.", error)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val wakeEnabled = prefs.getBoolean("wake_word_enabled", false)
        val manuallyMuted = prefs.getBoolean("microphone_manually_muted", false)
        if (wakeEnabled && !manuallyMuted) {
            try {
                createNotificationChannel()
                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else 0
                ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(
                    if (paused) {
                        "Application fermée • veille conservée en pause pendant la conversation."
                    } else {
                        "Application fermée • écoute locale maintenue. Dis « Senshin »."
                    }
                ), type)
                scheduleNotificationGuardian()
                if (!paused && !wakeHandoffPending && !running.get()) startWorkerIfNeeded()
                Log.i("SenshiniaWake", "Tâche de l'application retirée : service de veille conservé.")
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Impossible de conserver le service après fermeture de l'écran.", error)
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceDestroyed = true
        mainHandler.removeCallbacks(notificationGuardian)
        mainHandler.removeCallbacks(wakeHandoffTimeout)
        wakeHandoffPending = false
        running.set(false)
        paused = true
        releaseRecorder()
        releaseCpuWakeLock()
        try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) { }
        try {
            worker?.join(1_000L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        synchronized(this) {
            try { cachedWakeModel?.close() } catch (error: Exception) {
                Log.w("SenshiniaWake", "Fermeture du modèle vocal en mémoire impossible.", error)
            }
            cachedWakeModel = null
        }
        runCatching { wakeReadyToneGenerator?.release() }
        wakeReadyToneGenerator = null
        super.onDestroy()
    }
}
