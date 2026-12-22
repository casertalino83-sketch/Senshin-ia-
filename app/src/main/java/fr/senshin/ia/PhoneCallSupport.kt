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
internal fun placePhoneCall(context: Context, number: String) {
    val clean = number.filterIndexed { index, char ->
        char.isDigit() || (char == '+' && index == 0)
    }
    if (clean.isBlank()) return

    val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")
    if (clean in emergencyNumbers) {
        openDialer(context, clean)
        return
    }

    try {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: throw IllegalStateException("TelecomManager indisponible")
        // No custom InCallService and no audio-route extras:
        // Android's selected Phone app manages the call normally.
        telecomManager.placeCall(Uri.fromParts("tel", clean, null), Bundle())
    } catch (error: SecurityException) {
        Log.e("SenshinPhone", "Android a refusé le lancement de l'appel.", error)
        openDialer(context, clean)
    } catch (error: Exception) {
        Log.e("SenshinPhone", "Impossible de lancer l'appel via Android Telecom.", error)
        openDialer(context, clean)
    }
}
