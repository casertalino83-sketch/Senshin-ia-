// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Emergency dispatch uses TelecomManager when Senshinia holds ROLE_DIALER; otherwise
// hand off to the currently selected Android Phone app.
package fr.senshin.ia

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.util.Log

/**
 * Starts a call after the assistant has obtained the user's confirmation.
 * Emergency calls use TelecomManager when Senshinia holds ROLE_DIALER, so Android
 * can route them through its emergency-call policy and preloaded dialer. Otherwise
 * use the existing exact-number/accessibility handoff to the current Phone app.
 */
internal fun placePhoneCall(context: Context, number: String): Boolean {
    val clean = number.filterIndexed { index, char ->
        char.isDigit() || (char == '+' && index == 0)
    }
    if (clean.isBlank()) return false

    val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196", "197", "116000", "116117")
    if (clean in emergencyNumbers) {
        Log.i("SenshinPhone", "Demande d'appel d'urgence envoyée au gestionnaire Android selon le rôle Téléphone actuel.")
        return EmergencySupport.startEmergencyCall(context, clean, "urgence $clean")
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
