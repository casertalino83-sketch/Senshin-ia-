package fr.senshin.ia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.Locale

/** Brief foreground playback service for caller announcements routed only to the approved headset. */
class SenshinCallAnnouncementService : Service() {
    companion object {
        private const val EXTRA_LABEL = "fr.senshin.ia.call.EXTRA_LABEL"
        private const val CHANNEL_ID = "senshinia_incoming_call_announcement"
        private const val NOTIFICATION_ID = 2738

        fun start(context: android.content.Context, callerLabel: String) {
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, SenshinCallAnnouncementService::class.java)
                        .setAction(Intent.ACTION_RUN)
                        .putExtra(EXTRA_LABEL, callerLabel.take(100))
                )
            } catch (error: Exception) {
                Log.w("SenshinCallId", "Android a bloqué le service d'annonce des appels.", error)
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var audioManager: AudioManager? = null
    private var previousAudioMode: Int? = null
    private var routeOwned = false
    private var finished = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Impossible de démarrer le service audio d'annonce.", error)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val label = intent?.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { "numéro inconnu" }
        if (!SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) {
            finish(startId)
            return START_NOT_STICKY
        }
        routeAudioToApprovedHeadset() ?: run {
            finish(startId)
            return START_NOT_STICKY
        }
        speakCaller(label, startId)
        return START_NOT_STICKY
    }

    private fun routeAudioToApprovedHeadset(): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val audio = getSystemService(AudioManager::class.java) ?: return null
        val oldMode = audio.mode
        return try {
            audio.mode = AudioManager.MODE_IN_COMMUNICATION
            val approved = SenshinBluetoothProfile.approvedCommunicationDevice(this)
            if (approved == null || !SenshinBluetoothProfile.isApprovedHeadsetConnected(this) ||
                !audio.setCommunicationDevice(approved)
            ) {
                audio.mode = oldMode
                null
            } else {
                audioManager = audio
                previousAudioMode = oldMode
                routeOwned = true
                approved
            }
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Routage vers les écouteurs autorisés impossible.", error)
            try { audio.mode = oldMode } catch (_: Exception) {}
            null
        }
    }

    private fun speakCaller(label: String, startId: Int) {
        lateinit var speech: TextToSpeech
        speech = TextToSpeech(this) { result ->
            if (result != TextToSpeech.SUCCESS) {
                finish(startId)
                return@TextToSpeech
            }
            try {
                speech.language = Locale.FRANCE
                speech.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        handler.post { finish(startId) }
                    }
                    override fun onError(utteranceId: String?) {
                        handler.post { finish(startId) }
                    }
                })
                tts = speech
                speech.speak(
                    "Appel de $label. Tu peux répondre avec le bouton de tes écouteurs.",
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "senshin-incoming-call"
                )
                handler.postDelayed({ finish(startId) }, 7_000L)
            } catch (error: Exception) {
                Log.e("SenshinCallId", "Annonce vocale impossible.", error)
                try { speech.shutdown() } catch (_: Exception) {}
                finish(startId)
            }
        }
    }

    private fun buildNotification(): android.app.Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("Senshinia — identification d'appel")
            .setContentText("Annonce du correspondant dans les écouteurs autorisés.")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Annonce des appels dans les écouteurs",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Annonce brièvement le nom du correspondant dans les écouteurs autorisés." }
            )
        }
    }

    private fun finish(startId: Int) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        tts?.let { speech ->
            try { speech.stop() } catch (_: Exception) {}
            try { speech.shutdown() } catch (_: Exception) {}
        }
        tts = null
        if (routeOwned) {
            try {
                audioManager?.clearCommunicationDevice()
                val oldMode = previousAudioMode
                if (oldMode != null && audioManager?.mode == AudioManager.MODE_IN_COMMUNICATION) {
                    audioManager?.mode = oldMode
                }
            } catch (error: Exception) {
                Log.w("SenshinCallId", "Impossible de restaurer la route audio précédente.", error)
            }
        }
        routeOwned = false
        audioManager = null
        previousAudioMode = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    override fun onDestroy() {
        if (!finished) finish(stopSelfResult = false)
        super.onDestroy()
    }

    private fun finish(stopSelfResult: Boolean) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        tts?.let { speech ->
            try { speech.stop() } catch (_: Exception) {}
            try { speech.shutdown() } catch (_: Exception) {}
        }
        tts = null
        if (routeOwned) {
            try {
                audioManager?.clearCommunicationDevice()
                val oldMode = previousAudioMode
                if (oldMode != null && audioManager?.mode == AudioManager.MODE_IN_COMMUNICATION) {
                    audioManager?.mode = oldMode
                }
            } catch (_: Exception) {}
        }
        routeOwned = false
        audioManager = null
        previousAudioMode = null
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
        if (stopSelfResult) stopSelf()
    }
}
