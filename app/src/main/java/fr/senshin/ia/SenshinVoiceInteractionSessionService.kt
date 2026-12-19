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
        val launch = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            // Open the ordinary Senshin app task, not the separate assistant overlay task.
            // MainActivity receives ACTION_ASSIST and starts listening as soon as it resumes.
            context.startActivity(launch)
            hide()
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'ouvrir directement la conversation Senshin.", error)
            try {
                // System-managed fallback for Android builds that block direct activity launch.
                startAssistantActivity(launch)
                hide()
            } catch (fallbackError: Exception) {
                Log.e("SenshiniaWake", "Impossible d'ouvrir la conversation Senshin.", fallbackError)
                WakeWordService.resume(context)
                hide()
            }
        }
    }
}