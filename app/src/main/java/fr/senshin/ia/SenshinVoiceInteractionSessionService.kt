// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// and .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

class SenshinVoiceInteractionSessionService : VoiceInteractionSessionService() {
    companion object {
        @Volatile private var activeSession: SenshinVoiceInteractionSession? = null

        /**
         * Keep the system-owned assistant surface alive until MainActivity confirms it
         * has actually received the wake request. Hiding it immediately after
         * startAssistantActivity() races ActivityTaskManager on a locked screen.
         */
        fun dismissAfterActivityLaunched() {
            activeSession?.dismissAfterActivityLaunched()
        }

        private fun attach(session: SenshinVoiceInteractionSession) {
            activeSession = session
        }

        internal fun detachSession(session: SenshinVoiceInteractionSession) {
            if (activeSession === session) activeSession = null
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i("SenshiniaWake", "VoiceInteractionSessionService lié par Android.")
    }

    override fun onNewSession(args: android.os.Bundle): VoiceInteractionSession {
        Log.i("SenshiniaWake", "Android crée une nouvelle session Assistant.")
        return SenshinVoiceInteractionSession(this).also(::attach)
    }

    override fun onDestroy() {
        activeSession = null
        super.onDestroy()
    }
}

class SenshinVoiceInteractionSession(context: android.content.Context) : VoiceInteractionSession(context) {
    private val sessionHandler = Handler(Looper.getMainLooper())
    private var hideWatchdog: Runnable? = null

    override fun onPrepareShow(args: android.os.Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        // The app Activity is the visual surface; disable only the empty assistant plate.
        setUiEnabled(false)
        Log.i("SenshiniaWake", "Session Assistant préparée.")
    }

    override fun onShow(args: android.os.Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val wakeRequestId = args?.getLong("fr.senshin.ia.WAKE_REQUEST_ID", 0L) ?: 0L
        val launch = Intent(context, MainActivity::class.java).apply {
            action = if (wakeRequestId > 0L) MainActivity.ACTION_WAKE_WORD else MainActivity.ACTION_HEADSET_VOICE
            // startAssistantActivity adds NEW_TASK itself; keep only the
            // launch-mode flags that control reuse of an existing MainActivity.
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_START_VOICE, true)
            if (wakeRequestId > 0L) putExtra(MainActivity.EXTRA_WAKE_REQUEST_ID, wakeRequestId)
        }

        // This system lock keeps the CPU awake while Android brings the Activity
        // above the keyguard. The system releases it when we hide the session.
        setKeepAwake(true)
        hideWatchdog?.let(sessionHandler::removeCallbacks)
        hideWatchdog = Runnable {
            Log.e("SenshiniaWake", "Le watchdog Assistant masque la session : MainActivity n'a pas confirmé sa réception.")
            setKeepAwake(false)
            hide()
        }.also { sessionHandler.postDelayed(it, 6_000L) }

        try {
            // This system-authorized API is the supported path for bringing an assistant
            // Activity to the foreground while the device is locked.
            startAssistantActivity(launch)
            Log.i(
                "SenshiniaWake",
                if (wakeRequestId > 0L) "startAssistantActivity appelé pour le réveil " + wakeRequestId + "."
                else "startAssistantActivity appelé."
            )
            // Do not hide after an arbitrary 500 ms. MainActivity dismisses the
            // session only after onCreate/onNewIntent receives the wake request.
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "startAssistantActivity a échoué.", error)
            hideWatchdog?.let(sessionHandler::removeCallbacks)
            hideWatchdog = null
            setKeepAwake(false)
            if (wakeRequestId > 0L) {
                SenshinVoiceInteractionService.failWakeConversation(
                    context,
                    wakeRequestId,
                    "Android a refusé le lancement de l'écran Senshin : " +
                        (error.message ?: "erreur inconnue")
                )
            }
            sessionHandler.post { hide() }
        }
    }

    fun dismissAfterActivityLaunched() {
        sessionHandler.post {
            hideWatchdog?.let(sessionHandler::removeCallbacks)
            hideWatchdog = null
            Log.i("SenshiniaWake", "MainActivity a confirmé son lancement ; fermeture propre de la session Assistant.")
            setKeepAwake(false)
            SenshinVoiceInteractionSessionService.detachSession(this)
            hide()
        }
    }

    override fun onDestroy() {
        hideWatchdog?.let(sessionHandler::removeCallbacks)
        hideWatchdog = null
        setKeepAwake(false)
        SenshinVoiceInteractionSessionService.detachSession(this)
        super.onDestroy()
    }
}
