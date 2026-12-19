package fr.senshin.ia

import android.os.Bundle
import android.service.voice.VoiceInteractionService
import androidx.core.content.ContextCompat

class SenshinVoiceInteractionService : VoiceInteractionService() {
    companion object {
        @Volatile private var activeInstance: SenshinVoiceInteractionService? = null

        fun showWakeSession(): Boolean {
            val service = activeInstance ?: return false
            return try {
                service.showSession(Bundle().apply { putBoolean("senshinia_wake_word", true) }, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    override fun onReady() {
        super.onReady()
        activeInstance = this
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        val enabled = prefs.getBoolean("wake_word_enabled", false)
        val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (enabled && hasMic && WakeWordModel.isReady(this)) {
            try {
                ContextCompat.startForegroundService(
                    this,
                    android.content.Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_START)
                )
            } catch (_: Exception) {
                // The user can restart the wake-word mode from Senshinia settings.
            }
        }
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        super.onLaunchVoiceAssistFromKeyguard()
        val launch = android.content.Intent(this, MainActivity::class.java).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        startActivity(launch)
    }

    override fun onShutdown() {
        if (activeInstance === this) {
            activeInstance = null
            try { stopService(android.content.Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
        }
        super.onShutdown()
    }
}
