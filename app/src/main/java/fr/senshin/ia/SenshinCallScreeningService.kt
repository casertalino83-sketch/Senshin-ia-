package fr.senshin.ia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import java.util.Locale

/** Caller-ID-only integration. It never rejects, answers or ends a call. */
class SenshinCallScreeningService : CallScreeningService() {
    companion object {
        private const val ANNOUNCEMENT_CHANNEL = "senshinia_incoming_call_announcement"
        private const val ANNOUNCEMENT_NOTIFICATION_ID = 2738
    }

    private val handler = Handler(Looper.getMainLooper())
    private var announcementForeground = false
    private var activeTts: TextToSpeech? = null
    private var routeManager: AudioManager? = null
    private var previousMode: Int? = null
    private var routeOwned = false

    override fun onScreenCall(details: Call.Details) {
        // Always allow calls immediately; lookup and announcement are outside Telecom's response window.
        val response = CallResponse.Builder()
            .setDisallowCall(false).setRejectCall(false)
            .setSkipCallLog(false).setSkipNotification(false).build()
        try { respondToCall(details, response) }
        catch (error: Exception) {
            Log.e("SenshinCallId", "Impossible d'autoriser l'appel dans le délai Android.", error)
            return
        }
        val incoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            details.callDirection == Call.Details.DIRECTION_INCOMING else true
        if (!incoming || !SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) return

        val number = details.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart.orEmpty()
        val label = lookupContact(number)
        if (SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) announce(label)
    }

    private fun lookupContact(number: String): String {
        if (number.isBlank()) return "numéro masqué"
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            return "numéro inconnu"
        return try {
            val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            contentResolver.query(lookup, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotBlank() } ?: "numéro inconnu"
                else "numéro inconnu"
            } ?: "numéro inconnu"
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Recherche du contact impossible.", error)
            "numéro inconnu"
        }
    }

    private fun announce(label: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val audio = getSystemService(AudioManager::class.java) ?: return
        releaseAnnouncement()
        val oldMode = audio.mode
        try {
            // Enter communication mode before querying available communication routes;
            // some Bluetooth headsets expose their SCO/BLE route only in this mode.
            audio.mode = AudioManager.MODE_IN_COMMUNICATION
            val approved = SenshinBluetoothProfile.approvedCommunicationDevice(this)
            if (approved == null || !audio.setCommunicationDevice(approved)) {
                audio.mode = oldMode
                return
            }
            routeManager = audio
            previousMode = oldMode
            routeOwned = true
            if (!promoteForAnnouncement()) {
                releaseAnnouncement()
                return
            }
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Route vers les écouteurs non disponible.", error)
            try { audio.mode = oldMode } catch (_: Exception) {}
            return
        }

        lateinit var tts: TextToSpeech
        tts = TextToSpeech(this) { result ->
            if (result != TextToSpeech.SUCCESS) {
                finishAnnouncementService()
                return@TextToSpeech
            }
            try {
                tts.language = Locale.FRANCE
                tts.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { handler.post { finishAnnouncementService() } }
                    override fun onError(utteranceId: String?) { handler.post { finishAnnouncementService() } }
                })
                activeTts = tts
                tts.speak("Appel de $label. Tu peux répondre avec le bouton de tes écouteurs.",
                    TextToSpeech.QUEUE_FLUSH, null, "senshin-incoming-call")
                handler.postDelayed({ finishAnnouncementService() }, 7_000L)
            } catch (error: Exception) {
                Log.e("SenshinCallId", "Annonce vocale impossible.", error)
                try { tts.shutdown() } catch (_: Exception) {}
                finishAnnouncementService()
            }
        }
    }

    private fun promoteForAnnouncement(): Boolean {
        if (announcementForeground) return true
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(
                        ANNOUNCEMENT_CHANNEL,
                        "Annonce des appels dans les écouteurs",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { description = "Annonce brièvement le nom du correspondant dans les écouteurs autorisés." }
                )
            }
            val notification = NotificationCompat.Builder(this, ANNOUNCEMENT_CHANNEL)
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle("Senshinia — annonce d'appel")
                .setContentText("Annonce du correspondant dans les écouteurs Bluetooth autorisés.")
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build()
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
            ServiceCompat.startForeground(this, ANNOUNCEMENT_NOTIFICATION_ID, notification, type)
            announcementForeground = true
            return true
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Impossible de maintenir le service pendant l'annonce audio.", error)
            return false
        }
    }

    private fun finishAnnouncementService() {
        releaseAnnouncement()
        if (announcementForeground) {
            try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
            announcementForeground = false
        }
        stopSelf()
    }

    private fun releaseAnnouncement() {
        activeTts?.let { try { it.stop() } catch (_: Exception) {}; try { it.shutdown() } catch (_: Exception) {} }
        activeTts = null
        if (routeOwned) {
            val audio = routeManager
            try {
                audio?.clearCommunicationDevice()
                val old = previousMode
                if (old != null && audio?.mode == AudioManager.MODE_IN_COMMUNICATION) audio.mode = old
            } catch (error: Exception) {
                Log.w("SenshinCallId", "Restauration de l'audio impossible.", error)
            }
        }
        routeOwned = false
        routeManager = null
        previousMode = null
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        releaseAnnouncement()
        if (announcementForeground) {
            try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
            announcementForeground = false
        }
        super.onDestroy()
    }
}
