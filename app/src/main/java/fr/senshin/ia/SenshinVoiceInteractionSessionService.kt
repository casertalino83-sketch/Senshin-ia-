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
            // Use the same private action as the Bluetooth gesture. Never reopen the
            // Android assistant chooser/settings surface from this callback.
            action = MainActivity.ACTION_HEADSET_VOICE
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            context.startActivity(launch)
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'ouvrir directement la conversation Senshin.", error)
        } finally {
            hide()
        }
    }
}