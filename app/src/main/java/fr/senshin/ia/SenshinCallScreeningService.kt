package fr.senshin.ia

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
    private val handler = Handler(Looper.getMainLooper())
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
        handler.postDelayed({
            if (SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) announce(label)
        }, 500L)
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
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Route vers les écouteurs non disponible.", error)
            try { audio.mode = oldMode } catch (_: Exception) {}
            return
        }

        lateinit var tts: TextToSpeech
        tts = TextToSpeech(this) { result ->
            if (result != TextToSpeech.SUCCESS) {
                releaseAnnouncement()
                return@TextToSpeech
            }
            try {
                tts.language = Locale.FRANCE
                tts.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { handler.post { releaseAnnouncement() } }
                    override fun onError(utteranceId: String?) { handler.post { releaseAnnouncement() } }
                })
                activeTts = tts
                tts.speak("Appel de $label. Tu peux répondre avec le bouton de tes écouteurs.",
                    TextToSpeech.QUEUE_FLUSH, null, "senshin-incoming-call")
                handler.postDelayed({ releaseAnnouncement() }, 7_000L)
            } catch (error: Exception) {
                Log.e("SenshinCallId", "Annonce vocale impossible.", error)
                try { tts.shutdown() } catch (_: Exception) {}
                releaseAnnouncement()
            }
        }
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
        super.onDestroy()
    }
}
