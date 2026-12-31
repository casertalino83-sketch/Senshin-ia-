// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// This file only hands ordinary calls to Android Telecom. The native Phone app
// owns the call screen, incoming-call UI, audio route, speaker and Bluetooth state.
package fr.senshin.ia

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.util.Log

/**
 * Starts an ordinary outgoing call through Android's Telecom service.
 *
 * Emergency numbers are deliberately handed to the native dialer instead.
 * Android requires a preloaded/default dialer for direct emergency placement.
 * The system dialer may require the user to confirm the emergency call.
 */
internal fun isSenshinDefaultDialer(context: Context): Boolean {
    return try {
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == context.packageName
    } catch (error: Exception) {
        Log.e("SenshinPhone", "Impossible de vérifier le rôle Téléphone par défaut.", error)
        false
    }
}

/**
 * Starts a call through Android Telecom.
 * Emergency numbers are sent directly only while Senshinia holds ROLE_DIALER.
 * Android then routes the emergency call through the preloaded system Phone app.
 */
internal fun placePhoneCall(context: Context, number: String): Boolean {
    val clean = number.filterIndexed { index, char ->
        char.isDigit() || (char == '+' && index == 0)
    }
    if (clean.isBlank()) return false

    val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")
    if (clean in emergencyNumbers && !isSenshinDefaultDialer(context)) {
        Log.i("SenshinPhone", "Le téléphone par défaut reste inchangé ; tentative bornée via son interface et l'accessibilité.")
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
