// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// and .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.service.voice.VoiceInteractionService
import androidx.core.content.ContextCompat

class SenshinVoiceInteractionService : VoiceInteractionService() {
    companion object {
        private const val WAKE_SESSION_ARG = "senshin_wake_word"
        private const val WAKE_REQUEST_ID = "fr.senshin.ia.WAKE_REQUEST_ID"
        private const val WAKE_READY_WAIT_MS = 3_000L
        private const val WAKE_READY_RETRY_MS = 50L
        private const val WAKE_FAILURE_TIMEOUT_MS = 13_000L
        private val readinessHandler = Handler(Looper.getMainLooper())

        @Volatile private var activeInstance: SenshinVoiceInteractionService? = null

        /**
         * A background Activity launch is not a valid assistant fallback while the
         * screen is locked. Use Android's selected VoiceInteractionService/Session
         * pathway only; report a real failure instead of silently issuing startActivity.
         */
        fun showWakeSession(
            context: Context,
            requestId: Long = SystemClock.elapsedRealtimeNanos().coerceAtLeast(1L),
            command: String? = null
        ): Boolean {

            // If Senshinia is already visible, deliver the wake directly to its
            // existing Activity. Only use VoiceInteractionSession for a background
            // launch where Android must bring the assistant UI to the foreground.
            if (MainActivity.dispatchWakeRequestToForeground(requestId, command)) {
                Log.i("SenshiniaWake", "Réveil transmis à l'activité Senshinia déjà au premier plan.")
                return true
            }

            val readyService = activeInstance
            if (readyService?.systemReady == true) {
                return readyService.requestWakeSession(requestId, command)
            }

            val appContext = context.applicationContext
            val deadline = SystemClock.elapsedRealtime() + WAKE_READY_WAIT_MS
            val retry = object : Runnable {
                override fun run() {
                    val service = activeInstance
                    if (service?.systemReady == true) {
                        if (!service.requestWakeSession(requestId, command)) {
                            WakeWordService.reportWakeActivityFailed(
                                appContext,
                                "Android a refusé la demande d'ouverture de la session Assistant.",
                                requestId
                            )
                        }
                        return
                    }

                    if (SystemClock.elapsedRealtime() >= deadline) {
                        val selectedByAndroid = try {
                            VoiceInteractionService.isActiveService(
                                appContext,
                                ComponentName(appContext, SenshinVoiceInteractionService::class.java)
                            )
                        } catch (_: Exception) {
                            false
                        }
                        val detail = if (selectedByAndroid) {
                            "Senshinia est sélectionnée comme assistant, mais Android n'a pas démarré son service VoiceInteraction."
                        } else {
                            "Senshinia n'est pas le service Assistant actif d'Android. Sélectionne-la comme assistant numérique."
                        }
                        Log.e("SenshiniaWake", detail)
                        WakeWordService.reportWakeActivityFailed(appContext, detail, requestId)
                        return
                    }
                    readinessHandler.postDelayed(this, WAKE_READY_RETRY_MS)
                }
            }
            readinessHandler.post(retry)
            return true
        }

        fun acknowledgeWakeActivityLaunched(context: Context, requestId: Long) {
            if (requestId <= 0L) return
            activeInstance?.noteWakeActivityLaunched(requestId)
            WakeWordService.reportWakeActivityLaunched(context, requestId)
        }

        fun acknowledgeWakeConversationReady(context: Context, requestId: Long) {
            if (requestId <= 0L) return
            val handled = activeInstance?.noteWakeConversationReady(requestId) == true
            if (!handled) WakeWordService.reportWakeActivityOpened(context, requestId)
        }

        fun failWakeConversation(context: Context, requestId: Long, detail: String) {
            if (requestId <= 0L) return
            val handled = activeInstance?.noteWakeConversationFailed(requestId, detail) == true
            if (!handled) WakeWordService.reportWakeActivityFailed(context, detail, requestId)
        }
    }

    private val wakeHandler = Handler(Looper.getMainLooper())
    @Volatile private var systemReady = false
    @Volatile private var pendingWakeRequestId = 0L
    private var failureTimeoutRunnable: Runnable? = null

    private fun requestWakeSession(requestId: Long, command: String? = null): Boolean {
        if (!systemReady) return false
        pendingWakeRequestId = requestId
        val args = Bundle().apply {
            putBoolean(WAKE_SESSION_ARG, true)
            putLong(WAKE_REQUEST_ID, requestId)
            if (!command.isNullOrBlank()) putString(MainActivity.EXTRA_WAKE_COMMAND, command.trim())
        }

        WakeWordService.reportWakeSessionRequested(this, requestId)
        try {
            showSession(args, 0)
            Log.i("SenshiniaWake", "Session Assistant demandée pour la requête " + requestId + ".")
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "showSession a échoué.", error)
            noteWakeConversationFailed(requestId, "Android a refusé d'afficher la session Assistant.")
            return false
        }

        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable = Runnable {
            noteWakeConversationFailed(
                requestId,
                "La session Assistant n'a pas ouvert l'écran ou n'a pas démarré le micro de conversation."
            )
        }.also { wakeHandler.postDelayed(it, WAKE_FAILURE_TIMEOUT_MS) }
        return true
    }

    private fun noteWakeActivityLaunched(requestId: Long) {
        if (pendingWakeRequestId != requestId) return
        Log.i("SenshiniaWake", "MainActivity a reçu la requête " + requestId + " ; attente de la confirmation micro.")
    }

    private fun noteWakeConversationReady(requestId: Long): Boolean {
        if (pendingWakeRequestId != requestId) return false
        pendingWakeRequestId = 0L
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable = null
        Log.i("SenshiniaWake", "Conversation et microphone prêts (requête " + requestId + ").")
        WakeWordService.reportWakeActivityOpened(this, requestId)
        return true
    }

    private fun noteWakeConversationFailed(requestId: Long, detail: String): Boolean {
        if (pendingWakeRequestId != requestId) return false
        pendingWakeRequestId = 0L
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable = null
        Log.e("SenshiniaWake", "Démarrage de conversation échoué pour " + requestId + " : " + detail)
        WakeWordService.reportWakeActivityFailed(this, detail, requestId)
        return true
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        Log.i("SenshiniaWake", "VoiceInteractionService créé ; attente du signal Android onReady().")
    }

    override fun onReady() {
        super.onReady()
        systemReady = true
        activeInstance = this
        Log.i("SenshiniaWake", "Android a confirmé que le service Assistant peut afficher une session.")
        try {
            HeadsetButtonService.start(this)
        } catch (error: Exception) {
            Log.e("SenshiniaHeadset", "Impossible de réactiver les commandes des écouteurs.", error)
        }
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val enabled = prefs.getBoolean("wake_word_enabled", false)
        val manuallyMuted = prefs.getBoolean("microphone_manually_muted", false)
        val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (enabled && !manuallyMuted && hasMic && WakeWordModel.isReady(this)) {
            try {
                Log.i("SenshiniaWake", "Assistant Android actif : démarrage de l'écoute locale Senshin.")
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_RESTORE)
                )
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Android a bloqué le démarrage du service de réveil.", error)
            }
        } else if (manuallyMuted) {
            try { stopService(Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
            Log.i("SenshiniaWake", "Micro désactivé manuellement : aucun service Vosk ne démarre.")
        } else if (enabled) {
            Log.w("SenshiniaWake", "Mode réveil demandé mais modèle ou autorisation microphone manquant.")
        }
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        EmergencySupport.recordHeadsetEvent(
            this,
            "Raccourci Assistant des écouteurs reçu depuis l'écran verrouillé ; aucune urgence déclenchée."
        )
    }

    override fun onShowSessionFailed(args: Bundle) {
        super.onShowSessionFailed(args)
        val requestId = args.getLong(WAKE_REQUEST_ID, pendingWakeRequestId)
        if (requestId > 0L) {
            noteWakeConversationFailed(requestId, "Android n'a pas affiché la session Assistant.")
        } else {
            WakeWordService.reportWakeActivityFailed(this, "Android n'a pas affiché la session Assistant.")
        }
    }

    override fun onShutdown() {
        systemReady = false
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable = null
        val requestId = pendingWakeRequestId
        if (requestId > 0L) {
            noteWakeConversationFailed(requestId, "Le service Assistant Android a été interrompu.")
        }
        if (activeInstance === this) activeInstance = null
        super.onShutdown()
    }

    override fun onDestroy() {
        systemReady = false
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable = null
        if (activeInstance === this) activeInstance = null
        super.onDestroy()
    }
}
