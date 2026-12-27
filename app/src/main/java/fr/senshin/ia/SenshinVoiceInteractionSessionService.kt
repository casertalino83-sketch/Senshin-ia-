// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// and .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.content.Intent
import android.util.Log
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

class SenshinVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: android.os.Bundle): VoiceInteractionSession =
        SenshinVoiceInteractionSession(this)
}

class SenshinVoiceInteractionSession(context: android.content.Context) : VoiceInteractionSession(context) {
    override fun onPrepareShow(args: android.os.Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        // The assistant activity is the visual surface; do not show Android's empty assistant plate.
        setUiEnabled(false)
    }

    override fun onShow(args: android.os.Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val wakeRequestId = args?.getLong("fr.senshin.ia.WAKE_REQUEST_ID", 0L) ?: 0L
        val launch = Intent(context, MainActivity::class.java).apply {
            // Use Android's assistant-activity pathway so the invocation is handled
            // as the selected assistant, not as a generic background activity launch.
            action = if (wakeRequestId > 0L) MainActivity.ACTION_WAKE_WORD else MainActivity.ACTION_HEADSET_VOICE
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_START_VOICE, true)
            if (wakeRequestId > 0L) putExtra(MainActivity.EXTRA_WAKE_REQUEST_ID, wakeRequestId)
        }
        try {
            startAssistantActivity(launch)
            Log.i(
                "SenshiniaWake",
                if (wakeRequestId > 0L) "Activité Assistant lancée pour le réveil $wakeRequestId."
                else "Activité Assistant lancée."
            )
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'ouvrir directement la conversation Senshin.", error)
            if (wakeRequestId > 0L) {
                SenshinVoiceInteractionService.failWakeConversation(
                    context,
                    wakeRequestId,
                    "Android a refusé le lancement de l'écran Senshin."
                )
            }
        } finally {
            hide()
        }
    }
}