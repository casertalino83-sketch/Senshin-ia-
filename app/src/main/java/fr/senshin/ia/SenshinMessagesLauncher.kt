package fr.senshin.ia

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens the user's existing Android messaging app.
 * Senshinia never becomes the SMS/MMS/RCS inbox and never sends SMS itself.
 */
internal object SenshinMessagesLauncher {
    fun openInbox(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_MESSAGING)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrElse { false }
    }

    fun openComposer(context: Context, destination: String, message: String): Boolean {
        val number = destination.trim()
        if (number.isBlank()) return false
        val intent = Intent(
            Intent.ACTION_SENDTO,
            Uri.fromParts("smsto", number, null)
        ).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrElse { false }
    }
}
