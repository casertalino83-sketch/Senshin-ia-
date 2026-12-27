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
        private const val WAKE_FALLBACK_DELAY_MS = 700L
        private const val WAKE_FAILURE_TIMEOUT_MS = 8_000L
        private const val WAKE_READY_WAIT_MS = 1_000L
        private const val WAKE_READY_RETRY_MS = 50L
        private val readinessHandler = Handler(Looper.getMainLooper())

        @Volatile private var activeInstance: SenshinVoiceInteractionService? = null

        fun showWakeSession(context: Context): Boolean {
            val requestId = SystemClock.elapsedRealtimeNanos().coerceAtLeast(1L)
            val readyService = activeInstance
            if (readyService?.systemReady == true) return readyService.requestWakeSession(requestId)
            val appContext = context.applicationContext
            val deadline = SystemClock.elapsedRealtime() + WAKE_READY_WAIT_MS
            val retry = object : Runnable {
                override fun run() {
                    val service = activeInstance
                    if (service?.systemReady == true) {
                        service.requestWakeSession(requestId)
                        return
                    }
                    if (SystemClock.elapsedRealtime() >= deadline) {
                        val selectedByAndroid = try {
                            VoiceInteractionService.isActiveService(appContext, ComponentName(appContext, SenshinVoiceInteractionService::class.java))
                        } catch (_: Exception) { false }
                        val detail = if (selectedByAndroid) {
                            "Android a sélectionné Senshinia, mais n'a pas terminé le démarrage de son service Assistant vocal."
                        } else {
                            "Android affiche Senshinia dans les réglages, mais son service Assistant vocal n'est pas actif."
                        }
                        Log.e("SenshiniaWake", detail)
                        val directFallback = Intent(appContext, MainActivity::class.java).apply {
                            action = MainActivity.ACTION_WAKE_WORD
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            putExtra(MainActivity.EXTRA_START_VOICE, true)
                            putExtra(MainActivity.EXTRA_WAKE_REQUEST_ID, requestId)
                        }
                        try {
                            appContext.startActivity(directFallback)
                            Log.w("SenshiniaWake", "Lancement direct de secours de MainActivity après délai du service Assistant.")
                        } catch (launchError: Exception) {
                            Log.e("SenshiniaWake", "Le lancement direct de secours a été bloqué.", launchError)
                            WakeWordService.reportWakeActivityFailed(appContext, detail)
                        }
                        return
                    }
                    readinessHandler.postDelayed(this, WAKE_READY_RETRY_MS)
                }
            }
            readinessHandler.post(retry)
            return true
        }

        fun acknowledgeWakeActivityLaunched(context: android.content.Context, requestId: Long) {
            if (requestId <= 0L) return
            activeInstance?.noteWakeActivityLaunched(requestId)
        }

        fun acknowledgeWakeConversationReady(context: android.content.Context, requestId: Long) {
            if (requestId <= 0L) return
            val service = activeInstance
            if (service != null) service.noteWakeConversationReady(requestId)
            else WakeWordService.reportWakeActivityOpened(context)
        }

        fun failWakeConversation(context: android.content.Context, requestId: Long, detail: String) {
            if (requestId <= 0L) return
            val service = activeInstance
            if (service != null) service.noteWakeConversationFailed(requestId, detail)
            else WakeWordService.reportWakeActivityFailed(context, detail)
        }
    }

    private val wakeHandler = Handler(Looper.getMainLooper())
    @Volatile private var systemReady = false
    @Volatile private var pendingWakeRequestId = 0L
    private var fallbackRunnable: Runnable? = null
    private var failureTimeoutRunnable: Runnable? = null

    private fun requestWakeSession(requestId: Long): Boolean {
        if (!systemReady) return false
        pendingWakeRequestId = requestId
        val args = Bundle().apply {
            putBoolean(WAKE_SESSION_ARG, true)
            putLong(WAKE_REQUEST_ID, requestId)
        }

        try {
            showSession(args, 0)
            Log.i("SenshiniaWake", "Session Assistant demandée pour la requête $requestId.")
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "showSession a échoué ; lancement direct de secours prévu.", error)
        }

        fallbackRunnable = Runnable {
            if (pendingWakeRequestId == requestId) launchWakeActivityFallback(requestId)
        }.also { wakeHandler.postDelayed(it, WAKE_FALLBACK_DELAY_MS) }

        failureTimeoutRunnable = Runnable {
            noteWakeConversationFailed(
                requestId,
                "Le microphone de conversation n'a pas confirmé son démarrage dans le délai prévu."
            )
        }.also { wakeHandler.postDelayed(it, WAKE_FAILURE_TIMEOUT_MS) }
        return true
    }

    private fun launchWakeActivityFallback(requestId: Long) {
        if (pendingWakeRequestId != requestId) return
        val launch = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WAKE_WORD
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
            putExtra(MainActivity.EXTRA_WAKE_REQUEST_ID, requestId)
        }
        try {
            Log.w("SenshiniaWake", "La session Assistant n'a pas accusé réception ; lancement direct de secours.")
            startActivity(launch)
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Le lancement direct de la conversation a été bloqué.", error)
            WakeWordService.reportWakeActivityFailed(
                this,
                "Android a bloqué l'ouverture de l'activité Assistant."
            )
        }
    }

    private fun noteWakeActivityLaunched(requestId: Long) {
        if (pendingWakeRequestId != requestId) return
        fallbackRunnable?.let(wakeHandler::removeCallbacks)
        fallbackRunnable = null
        Log.i("SenshiniaWake", "MainActivity a reçu la requête $requestId ; attente du démarrage du microphone.")
    }

    private fun noteWakeConversationReady(requestId: Long) {
        if (pendingWakeRequestId != requestId) return
        pendingWakeRequestId = 0L
        fallbackRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        fallbackRunnable = null
        failureTimeoutRunnable = null
        Log.i("SenshiniaWake", "Conversation et microphone prêts (requête $requestId).")
        WakeWordService.reportWakeActivityOpened(this)
    }

    private fun noteWakeConversationFailed(requestId: Long, detail: String) {
        if (pendingWakeRequestId != requestId) return
        pendingWakeRequestId = 0L
        fallbackRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        fallbackRunnable = null
        failureTimeoutRunnable = null
        Log.e("SenshiniaWake", "Démarrage de conversation échoué pour $requestId : $detail")
        WakeWordService.reportWakeActivityFailed(this, detail)
    }

    private fun launchFallbackForPendingWake() {
        val requestId = pendingWakeRequestId
        if (requestId > 0L) launchWakeActivityFallback(requestId)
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
                    android.content.Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_START)
                )
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Android a bloqué le démarrage du service de réveil.", error)
            }
        } else if (manuallyMuted) {
            try { stopService(android.content.Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
            Log.i("SenshiniaWake", "Micro désactivé manuellement : aucun service Vosk ne démarre.")
        } else if (enabled) {
            Log.w("SenshiniaWake", "Mode réveil demandé mais rôle Assistant, modèle ou autorisation microphone manquant.")
        }
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        // Earbud Assistant shortcut is not an emergency trigger.
        EmergencySupport.recordHeadsetEvent(
            this,
            "Raccourci Assistant des écouteurs reçu depuis l'écran verrouillé ; aucune urgence déclenchée."
        )
    }

    override fun onShowSessionFailed(args: Bundle) {
        super.onShowSessionFailed(args)
        Log.e("SenshiniaWake", "Android n'a pas affiché la session Assistant ; lancement direct de secours.")
        launchFallbackForPendingWake()
    }

    override fun onShutdown() {
        systemReady = false
        fallbackRunnable?.let(wakeHandler::removeCallbacks)
        failureTimeoutRunnable?.let(wakeHandler::removeCallbacks)
        fallbackRunnable = null
        failureTimeoutRunnable = null
        pendingWakeRequestId = 0L
        if (activeInstance === this) {
            activeInstance = null
            try { stopService(Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
        }
        super.onShutdown()
    }
}
