package fr.senshin.ia

import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

/**
 * Caller-ID-only integration.
 * The native Phone app remains responsible for ringing, answering and ending calls.
 */
class SenshinCallScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        // Always allow calls immediately. No filtering, rejection or silencing.
        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        try {
            respondToCall(details, response)
        } catch (error: Exception) {
            Log.e("SenshinCallId", "Impossible d'autoriser l'appel dans le délai Android.", error)
            return
        }

        val incoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            true
        }
        if (!incoming || !SenshinBluetoothProfile.isApprovedHeadsetConnected(this)) return

        val number = details.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart.orEmpty()
        val label = lookupContact(number)
        // The separate short-lived audio service survives Telecom unbinding this screening service.
        SenshinCallAnnouncementService.start(this, label)
    }

    private fun lookupContact(number: String): String {
        if (number.isBlank()) return "numéro inconnu"
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return "numéro inconnu"
        }
        return try {
            val lookup = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            contentResolver.query(
                lookup,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.trim()?.takeIf { it.isNotBlank() } ?: "numéro inconnu"
                } else {
                    "numéro inconnu"
                }
            } ?: "numéro inconnu"
        } catch (error: Exception) {
            Log.w("SenshinCallId", "Recherche du contact impossible.", error)
            "numéro inconnu"
        }
    }
}
