package fr.senshin.ia

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

internal data class EmergencyContactsConfig(
    val motherName: String = "",
    val motherPhone: String = "",
    val fatherName: String = "",
    val fatherPhone: String = "",
    val annaName: String = "",
    val annaPhone: String = "",
    val testName: String = "",
    val testPhone: String = ""
)

internal object EmergencySupport {
    private const val TAG = "SenshinEmergency"
    private const val SECURE_PREFS = "senshin_secure_local"
    private const val CONFIG_KEY = "emergency_contacts_gcm"
    private const val NORMAL_PREFS = "senshin_local_data"
    private const val TEST_MODE_UNTIL = "emergency_test_mode_until"
    private const val LAST_TRIGGER_AT = "emergency_last_trigger_at"
    private const val PENDING_CALL_NUMBER = "emergency_pending_call_number"
    private const val PENDING_ANNOUNCEMENT = "emergency_pending_announcement"
    private const val CHANNEL_ID = "senshin_emergency_status"
    private const val NOTIFICATION_ID = 2790
    private const val TEST_DURATION_MS = 10 * 60 * 1000L
    private const val DUPLICATE_GUARD_MS = 30_000L
    private const val SILENT_HELP_NUMBER = "114"
    private val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")

    fun loadConfig(context: Context): EmergencyContactsConfig {
        val encrypted = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE).getString(CONFIG_KEY, null)
            ?: return EmergencyContactsConfig()
        val raw = decryptLocalValue(encrypted) ?: return EmergencyContactsConfig()
        return try {
            val json = JSONObject(raw)
            EmergencyContactsConfig(
                motherName = json.optString("motherName"),
                motherPhone = json.optString("motherPhone"),
                fatherName = json.optString("fatherName"),
                fatherPhone = json.optString("fatherPhone"),
                annaName = json.optString("annaName"),
                annaPhone = json.optString("annaPhone"),
                testName = json.optString("testName"),
                testPhone = json.optString("testPhone")
            )
        } catch (error: Exception) {
            Log.e(TAG, "Lecture des contacts d'urgence impossible.", error)
            EmergencyContactsConfig()
        }
    }

    fun saveConfig(context: Context, config: EmergencyContactsConfig): Boolean {
        val json = JSONObject()
            .put("motherName", config.motherName.trim())
            .put("motherPhone", cleanNumber(config.motherPhone))
            .put("fatherName", config.fatherName.trim())
            .put("fatherPhone", cleanNumber(config.fatherPhone))
            .put("annaName", config.annaName.trim())
            .put("annaPhone", cleanNumber(config.annaPhone))
            .put("testName", config.testName.trim())
            .put("testPhone", cleanNumber(config.testPhone))
        val encrypted = encryptLocalValue(json.toString()) ?: return false
        context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE).edit().putString(CONFIG_KEY, encrypted).apply()
        return true
    }

    fun isTestModeArmed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        val until = prefs.getLong(TEST_MODE_UNTIL, 0L)
        if (until <= System.currentTimeMillis()) {
            prefs.edit().remove(TEST_MODE_UNTIL).apply()
            return false
        }
        return true
    }

    fun armTestMode(context: Context): Long {
        val until = System.currentTimeMillis() + TEST_DURATION_MS
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE).edit().putLong(TEST_MODE_UNTIL, until).apply()
        notify(context, "MODE TEST ACTIF", "Pendant 10 minutes, les boutons appellent uniquement le contact de test, jamais les secours.")
        return until
    }

    fun disarmTestMode(context: Context) {
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE).edit().remove(TEST_MODE_UNTIL).apply()
    }

    fun testSms(context: Context): Boolean {
        val number = cleanNumber(loadConfig(context).testPhone)
        if (number.isBlank() || number in emergencyNumbers) {
            notify(context, "Contact de test manquant", "Enregistre un numéro de test personnel, différent des numéros de secours.")
            return false
        }
        return sendSms(context, number, "TEST SENSHINIA : ceci est un essai du SMS d'urgence. Aucun secours n'a été contacté.")
    }

    fun testCall(context: Context): Boolean {
        val number = cleanNumber(loadConfig(context).testPhone)
        if (number.isBlank() || number in emergencyNumbers) {
            notify(context, "Contact de test manquant", "Enregistre un numéro de test personnel, différent des numéros de secours.")
            return false
        }
        queueAnnouncement(context, number, "TEST TECHNIQUE SENSHINIA. Ceci est un appel de vérification du message vocal automatique. Aucune urgence réelle. Merci de confirmer à l'utilisateur que vous avez bien entendu ce message.")
        return placeCall(context, number)
    }

    fun triggerVoiceEmergency(context: Context) {
        trigger(context, silent = false, source = "commande vocale")
    }

    fun triggerSilentEmergency(context: Context, source: String) {
        trigger(context, silent = true, source = source)
    }

    private fun trigger(context: Context, silent: Boolean, source: String) {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(LAST_TRIGGER_AT, 0L) < DUPLICATE_GUARD_MS) {
            Log.w(TAG, "Déclenchement ignoré : protection contre les doublons.")
            return
        }
        prefs.edit().putLong(LAST_TRIGGER_AT, now).apply()
        val config = loadConfig(context)

        if (isTestModeArmed(context)) {
            disarmTestMode(context)
            val testNumber = cleanNumber(config.testPhone)
            if (testNumber.isBlank() || testNumber in emergencyNumbers) {
                notify(context, "Test SOS non exécuté", "Ajoute d'abord un contact de test non urgent dans Paramètres.")
                return
            }
            sendSms(context, testNumber, "TEST SENSHINIA : le bouton d'urgence a été actionné. Ceci est uniquement un test, aucun secours n'est contacté.")
            queueAnnouncement(context, testNumber, "TEST TECHNIQUE SENSHINIA. Le déclencheur physique d'urgence a été détecté. Ceci est uniquement un test. Aucun secours n'est contacté.")
            placeCall(context, testNumber)
            notify(context, "Test du bouton détecté", "Appel de test lancé vers le contact enregistré. Aucun numéro de secours n'a été appelé.")
            return
        }

        val location = lastKnownLocation(context)
        val locationText = location?.let { locationDescription(it) } ?: "Localisation GPS non disponible au moment du déclenchement."
        val script = if (silent) {
            "Bonjour. Ceci est un message automatique de Senshinia. Une alerte d'urgence vient d'être déclenchée par un appui physique. La personne utilisant ce téléphone ne peut actuellement pas parler ni utiliser son téléphone. Je n'ai pas d'autres informations fiables. $locationText Merci de vérifier cette situation et d'envoyer une équipe si nécessaire. Je reste en ligne."
        } else {
            "Bonjour. Ceci est un message automatique de Senshinia. Une alerte d'urgence a été déclenchée par commande vocale. La personne pourra vous expliquer la situation si elle le peut. $locationText Je reste en ligne."
        }

        queueAnnouncement(context, "17", script)
        val callStarted = placeCall(context, "17")
        sendToTrustedContactsWhenLocationAvailable(context, config, silent)
        if (silent) sendToNumberWhenLocationAvailable(
            context, SILENT_HELP_NUMBER,
            "URGENCE — IMPOSSIBLE DE PARLER. Une alerte a été déclenchée par un appui physique sur Senshinia. La personne ne peut pas communiquer oralement."
        )
        notify(
            context,
            if (callStarted) "Mode urgence déclenché" else "Mode urgence déclenché — appel à vérifier",
            if (callStarted) "Appel au 17 lancé. Senshinia tente de lire un message automatique sur le haut-parleur. Vérifie que le correspondant l'entend." else "Android n'a pas confirmé le lancement de l'appel au 17. Utilise directement les secours si tu peux."
        )
    }

    private fun sendToTrustedContactsWhenLocationAvailable(context: Context, config: EmergencyContactsConfig, silent: Boolean) {
        val numbers = listOf(config.motherPhone, config.fatherPhone, config.annaPhone)
            .map(::cleanNumber).filter { it.isNotBlank() && it !in emergencyNumbers }.distinct()
        if (numbers.isEmpty()) {
            notify(context, "Contacts d'urgence non configurés", "Enregistre les numéros de ta mère, de ton père et d'Anna dans Paramètres.")
            return
        }
        val mode = if (silent) "un appui physique" else "une commande vocale"
        withCurrentLocation(context) { location ->
            val position = location?.let { locationDescription(it) } ?: "Localisation GPS indisponible."
            val body = "ALERTE SENSHINIA. Un mode d'urgence a été déclenché par $mode. " +
                "La personne ne peut pas utiliser son téléphone" + if (silent) " ni parler. " else ". " +
                position + " Je vous recontacterai dès que possible."
            numbers.forEach { number -> sendSms(context, number, body) }
        }
    }

    private fun sendToNumberWhenLocationAvailable(context: Context, number: String, prefix: String) {
        withCurrentLocation(context) { location ->
            val body = prefix + " " + (location?.let { locationDescription(it) } ?: "Localisation GPS indisponible.")
            sendSms(context, number, body)
        }
    }

    private fun withCurrentLocation(context: Context, callback: (Location?) -> Unit) {
        val cached = lastKnownLocation(context)
        if (cached != null && System.currentTimeMillis() - cached.time <= 15 * 60 * 1000L) {
            callback(cached)
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            callback(cached)
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val provider = try {
            when {
                manager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true -> LocationManager.GPS_PROVIDER
                manager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
        } catch (_: Exception) { null }
        if (manager == null || provider == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            callback(cached)
            return
        }
        val completed = AtomicBoolean(false)
        val handler = android.os.Handler(context.mainLooper)
        val timeout = Runnable { if (completed.compareAndSet(false, true)) callback(cached) }
        handler.postDelayed(timeout, 7_000L)
        try {
            manager.getCurrentLocation(provider, null, context.mainExecutor) { fresh ->
                handler.removeCallbacks(timeout)
                if (completed.compareAndSet(false, true)) callback(fresh ?: cached)
            }
        } catch (error: Exception) {
            handler.removeCallbacks(timeout)
            if (completed.compareAndSet(false, true)) callback(cached)
            Log.w(TAG, "Position actuelle indisponible.", error)
        }
    }

    private fun lastKnownLocation(context: Context): Location? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) return null
        return try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            manager.getProviders(true).mapNotNull { provider ->
                try { manager.getLastKnownLocation(provider) } catch (_: SecurityException) { null }
            }.maxByOrNull { it.time }
        } catch (error: Exception) {
            Log.w(TAG, "Dernière position connue indisponible.", error)
            null
        }
    }

    private fun locationDescription(location: Location): String {
        val latitude = String.format(java.util.Locale.US, "%.5f", location.latitude)
        val longitude = String.format(java.util.Locale.US, "%.5f", location.longitude)
        val maps = "https://maps.google.com/?q=$latitude,$longitude"
        return "Position GPS (" + location.accuracy.toInt() + " m de précision estimée) : $maps. Coordonnées : $latitude, $longitude."
    }

    private fun cleanNumber(value: String): String =
        value.filterIndexed { index, char -> char.isDigit() || (char == '+' && index == 0) }

    private fun sendSms(context: Context, number: String, message: String): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "SMS non envoyé : permission SEND_SMS absente.")
            notify(context, "SMS non envoyé", "Autorise l'envoi de SMS pour que Senshinia prévienne les contacts.")
            return false
        }
        return try {
            val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: return false
            val parts = manager.divideMessage(message)
            if (parts.size > 1) manager.sendMultipartTextMessage(number, null, parts, null, null)
            else manager.sendTextMessage(number, null, message, null, null)
            Log.i(TAG, "SMS remis au gestionnaire Android pour un destinataire configuré.")
            true
        } catch (error: Exception) {
            Log.e(TAG, "Envoi du SMS impossible.", error)
            false
        }
    }

    private fun queueAnnouncement(context: Context, number: String, script: String) {
        val encrypted = encryptLocalValue(script) ?: return
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE).edit()
            .putString(PENDING_CALL_NUMBER, cleanNumber(number))
            .putString(PENDING_ANNOUNCEMENT, encrypted)
            .apply()
    }

    fun consumePendingAnnouncement(context: Context, calledNumber: String): String? {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        val expected = cleanNumber(prefs.getString(PENDING_CALL_NUMBER, "").orEmpty())
        val actual = cleanNumber(calledNumber)
        if (expected.isBlank() || expected != actual) return null
        val encrypted = prefs.getString(PENDING_ANNOUNCEMENT, null)
        prefs.edit().remove(PENDING_CALL_NUMBER).remove(PENDING_ANNOUNCEMENT).apply()
        return encrypted?.let(::decryptLocalValue)
    }

    private fun placeCall(context: Context, number: String): Boolean {
        return try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                notify(context, "Appel non lancé", "L'autorisation d'appel manque. Appelle directement le 17 ou le 112 si tu es en danger.")
                return false
            }
            val telecom = context.getSystemService(TelecomManager::class.java)
                ?: throw IllegalStateException("TelecomManager indisponible")
            val extras = Bundle().apply {
                putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, true)
            }
            telecom.placeCall(Uri.fromParts("tel", number, null), extras)
            true
        } catch (error: Exception) {
            Log.e(TAG, "Android a refusé le lancement de l'appel vers $number.", error)
            notify(context, "Appel non confirmé", "Android n'a pas confirmé le lancement de l'appel. Si tu es en danger, appelle directement le 17 ou le 112.")
            false
        }
    }

    private fun notify(context: Context, title: String, text: String) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Urgences Senshinia", NotificationManager.IMPORTANCE_HIGH))
            }
            val open = PendingIntent.getActivity(
                context, NOTIFICATION_ID,
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                manager.notify(NOTIFICATION_ID, notification)
            }
        } catch (error: Exception) {
            Log.e(TAG, "Notification d'urgence impossible.", error)
        }
    }
}
