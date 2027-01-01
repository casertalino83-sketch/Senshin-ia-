// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Senshin never owns the phone role. Android's existing default Phone app owns all call UI.
package fr.senshin.ia

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.util.Log

/**
 * Starts a call after the assistant has obtained the user's confirmation.
 * For emergency numbers, attempt the bounded accessibility action in the
 * currently selected default Phone app; Senshin never requests ROLE_DIALER.
 * If this attempt is unavailable, the caller opens the native dialer as fallback.
 */
internal fun placePhoneCall(context: Context, number: String): Boolean {
    val clean = number.filterIndexed { index, char ->
        char.isDigit() || (char == '+' && index == 0)
    }
    if (clean.isBlank()) return false

    val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196", "197", "116000", "116117")
    if (clean in emergencyNumbers) {
        Log.i("SenshinPhone", "Senshin IA conserve l'application Téléphone par défaut ; tentative bornée après confirmation vocale.")
        return EmergencySupport.startAccessibilityDialerCall(
            context,
            clean,
            "urgence $clean",
            emergency = true
        )
    }

    return try {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: throw IllegalStateException("TelecomManager indisponible")
        telecomManager.placeCall(Uri.fromParts("tel", clean, null), Bundle())
        true
    } catch (error: SecurityException) {
        Log.e("SenshinPhone", "Android a refusé la demande d'appel.", error)
        false
    } catch (error: Exception) {
        Log.e("SenshinPhone", "Impossible de transmettre l'appel à Android Telecom.", error)
        false
    }
}
