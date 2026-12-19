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
    override fun onShow(args: android.os.Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            context.startActivity(launch)
            hide()
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'ouvrir l'interface vocale Senshin.", error)
            WakeWordService.resume(context)
            hide()
        }
    }
}