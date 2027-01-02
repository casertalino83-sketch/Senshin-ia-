package fr.senshin.ia

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.UUID

internal data class SmsSendResult(
    val success: Boolean,
    val message: String
)

/**
 * Keeps Android's existing Messages app as the default inbox.
 *
 * SMS sent through SmsManager are automatically persisted by Android in the
 * SMS Provider while Senshinia is not the default SMS app. Messages then shows
 * the sent message in its regular conversation history.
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

    /**
     * Send an SMS without opening another app. The user's default Messages app
     * is not changed and receives Android's persisted outgoing SMS entry.
     * Each SMS segment has a sent-result callback so Senshinia never reports
     * success before Android confirms that the carrier accepted every segment.
     */
    @Suppress("DEPRECATION")
    fun sendSms(
        context: Context,
        destination: String,
        body: String,
        onResult: (SmsSendResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val number = destination.trim()
        val message = body.trim()
        if (number.isBlank() || message.isBlank()) {
            onResult(SmsSendResult(false, "Le destinataire ou le texte du SMS est vide."))
            return
        }
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            onResult(SmsSendResult(false, "L'autorisation d'envoi SMS n'est pas accordée."))
            return
        }
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_MESSAGING)) {
            onResult(SmsSendResult(false, "Ce téléphone ne prend pas en charge l'envoi de SMS."))
            return
        }

        var receiverRegistered = false
        var receiverCompleted = false
        var completedParts = 0
        var firstFailureCode: Int? = null
        var noDefaultSubscription = false
        val actionBase = "${appContext.packageName}.SMS_SENT.${UUID.randomUUID()}"
        lateinit var receiver: BroadcastReceiver

        fun finish(result: SmsSendResult) {
            if (receiverCompleted) return
            receiverCompleted = true
            if (receiverRegistered) {
                try { appContext.unregisterReceiver(receiver) } catch (_: Exception) { }
                receiverRegistered = false
            }
            onResult(result)
        }

        try {
            val smsManager = SmsManager.getDefault()
            val parts = smsManager.divideMessage(message)
            if (parts.isEmpty()) {
                onResult(SmsSendResult(false, "Le texte du SMS ne peut pas être envoyé."))
                return
            }

            val filter = IntentFilter()
            parts.indices.forEach { index -> filter.addAction("$actionBase.$index") }
            receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (receiverCompleted) return
                    completedParts += 1
                    if (resultCode != Activity.RESULT_OK && firstFailureCode == null) {
                        firstFailureCode = resultCode
                        noDefaultSubscription = intent?.getBooleanExtra("noDefault", false) == true
                    }
                    if (completedParts >= parts.size) {
                        val failure = firstFailureCode
                        if (failure == null) {
                            finish(SmsSendResult(true, "SMS transmis à l'opérateur."))
                        } else {
                            val detail = when {
                                noDefaultSubscription ->
                                    "Aucune SIM SMS par défaut n'est sélectionnée. Choisis la SIM d'envoi dans les réglages Android."
                                failure == SmsManager.RESULT_ERROR_NO_SERVICE ->
                                    "Aucun réseau mobile disponible. Le SMS n'a pas été envoyé."
                                failure == SmsManager.RESULT_ERROR_RADIO_OFF ->
                                    "La radio mobile est désactivée. Le SMS n'a pas été envoyé."
                                failure == SmsManager.RESULT_ERROR_LIMIT_EXCEEDED ->
                                    "La limite d'envoi de SMS est atteinte. Réessaie plus tard."
                                else ->
                                    "Android n'a pas pu envoyer le SMS (code $failure). Vérifie le réseau et la SIM sélectionnée."
                            }
                            finish(SmsSendResult(false, detail))
                        }
                    }
                }
            }
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            parts.indices.forEach { index ->
                val callbackIntent = Intent("$actionBase.$index")
                    .setPackage(appContext.packageName)
                    .putExtra("sms_part_index", index)
                sentIntents.add(
                    PendingIntent.getBroadcast(
                        appContext,
                        actionBase.hashCode() + index,
                        callbackIntent,
                        flags
                    )
                )
            }

            if (parts.size == 1) {
                smsManager.sendTextMessage(number, null, message, sentIntents.first(), null)
            } else {
                smsManager.sendMultipartTextMessage(number, null, parts, sentIntents, null)
            }
        } catch (error: SecurityException) {
            Log.e("SenshinSms", "Permission ou accès SMS refusé.", error)
            finish(SmsSendResult(false, "Android a refusé l'accès d'envoi SMS. Vérifie l'autorisation Senshinia."))
        } catch (error: Exception) {
            Log.e("SenshinSms", "L'envoi du SMS a échoué.", error)
            finish(SmsSendResult(false, "Impossible d'envoyer le SMS. Vérifie le réseau, la SIM et les paramètres SMS."))
        }
    }
}
