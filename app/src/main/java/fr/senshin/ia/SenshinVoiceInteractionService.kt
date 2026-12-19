package fr.senshin.ia

import android.os.Bundle
import android.util.Log
import android.service.voice.VoiceInteractionService
import androidx.core.content.ContextCompat

class SenshinVoiceInteractionService : VoiceInteractionService() {
    companion object {
        @Volatile private var activeInstance: SenshinVoiceInteractionService? = null

        fun showWakeSession(): Boolean {
            val service = activeInstance ?: run {
                Log.w("SenshiniaWake", "VoiceInteractionService inactif : Senshinia n'est pas l'assistant système sélectionné.")
                return false
            }
            return try {
                service.showSession(Bundle().apply { putBoolean("senshin_wake_word", true) }, 0)
                true
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Android a refusé l'ouverture de la session vocale.", error)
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
                Log.i("SenshiniaWake", "Assistant Android actif : démarrage de l'écoute locale Senshin.")
                ContextCompat.startForegroundService(
                    this,
                    android.content.Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_START)
                )
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Android a bloqué le démarrage du service de réveil.", error)
            }
        } else if (enabled) {
            Log.w("SenshiniaWake", "Mode réveil demandé mais rôle Assistant, modèle ou autorisation microphone manquant.")
        }
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        super.onLaunchVoiceAssistFromKeyguard()
        // Android expects a fresh lock-screen activity from this keyguard callback.
        val launch = android.content.Intent(this, MainActivity::class.java).apply {
            action = android.content.Intent.ACTION_ASSIST
            addFlags(
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            startActivity(launch)
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Impossible d'ouvrir la conversation Senshin depuis l'écran verrouillé.", error)
        }
    }

    override fun onShowSessionFailed(args: Bundle) {
        super.onShowSessionFailed(args)
        Log.e("SenshiniaWake", "Android n'a pas réussi à afficher la session Assistant.")
        WakeWordService.resume(this)
    }

    override fun onShutdown() {
        if (activeInstance === this) {
            activeInstance = null
            try { stopService(android.content.Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
        }
        super.onShutdown()
    }
}
