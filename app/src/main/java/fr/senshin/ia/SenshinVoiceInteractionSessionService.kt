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
    override fun onCreate() {
        super.onCreate()
        Log.i("SenshiniaWake", "VoiceInteractionSessionService lié par Android.")
    }

    override fun onNewSession(args: android.os.Bundle): VoiceInteractionSession {
        Log.i("SenshiniaWake", "Android crée une nouvelle session Assistant.")
        return SenshinVoiceInteractionSession(this)
    }
}

class SenshinVoiceInteractionSession(context: android.content.Context) : VoiceInteractionSession(context) {
    private val sessionHandler = Handler(Looper.getMainLooper())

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
        try {
            // This system-authorized API is the supported path for bringing an assistant
            // Activity to the front while the device is locked.
            startAssistantActivity(launch)
            Log.i(
                "SenshiniaWake",
                if (wakeRequestId > 0L) "startAssistantActivity appelé pour le réveil " + wakeRequestId + "."
                else "startAssistantActivity appelé."
            )
            // Avoid hiding the session in the same frame as the Activity launch.
            // Let ActivityTaskManager place MainActivity above the keyguard first.
            sessionHandler.postDelayed({ hide() }, 500L)
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "startAssistantActivity a échoué.", error)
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
}
