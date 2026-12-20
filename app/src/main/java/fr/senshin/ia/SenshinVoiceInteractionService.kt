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
        // Do not call ACTION_ASSIST or reopen the Android assistant picker/session.
        // The user has already selected Senshinia; open its normal activity directly.
        val launch = android.content.Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_HEADSET_VOICE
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
            Log.e("SenshiniaWake", "Impossible d'ouvrir directement Senshin depuis les écouteurs.", error)
        }
    }

    override fun onShowSessionFailed(args: Bundle) {
        super.onShowSessionFailed(args)
        Log.e("SenshiniaWake", "Android n'a pas affiché la session Assistant ; ouverture directe de Senshin.")
        try {
            startActivity(android.content.Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_HEADSET_VOICE
                addFlags(
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                        android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(MainActivity.EXTRA_START_VOICE, true)
            })
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "L'ouverture directe de Senshin a échoué.", error)
        }
    }

    override fun onShutdown() {
        if (activeInstance === this) {
            activeInstance = null
            try { stopService(android.content.Intent(this, WakeWordService::class.java)) } catch (_: Exception) {}
        }
        super.onShutdown()
    }
}
