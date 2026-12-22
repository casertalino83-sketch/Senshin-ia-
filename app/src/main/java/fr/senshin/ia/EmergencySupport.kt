package fr.senshin.ia

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import android.provider.Settings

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
    private const val LAST_TRIGGER_AT = "emergency_last_trigger_at"
    private const val LAST_HEADSET_EVENT = "headset_last_key_event"
    private const val PENDING_CALL_NUMBER = "emergency_pending_call_number"
    private const val PENDING_ANNOUNCEMENT = "emergency_pending_announcement"
    private const val PENDING_ANNOUNCEMENT_AT = "emergency_pending_announcement_at"
    private const val PENDING_ANNOUNCEMENT_TTL_MS = 90_000L
    // Android notification channels are immutable after creation. Version 3 lets
    // Senshinia repair a previously silent channel while migrating any custom URI.
    private const val CHANNEL_ID = "senshin_emergency_status_v3"
    private const val PREVIOUS_CHANNEL_ID = "senshin_emergency_status_v2"
    private const val LEGACY_CHANNEL_ID = "senshin_emergency_status"
    private const val NOTIFICATION_ID = 2790
    private const val DUPLICATE_GUARD_MS = 30_000L
    private const val SILENT_HELP_NUMBER = "114"
    private val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")

    private data class ArmedPhysicalTest(
        val number: String,
        val label: String
    )

    // Deliberately process-memory only: it is never persisted and cannot survive
    // app process death, restart, or package update.
    @Volatile private var armedPhysicalTest: ArmedPhysicalTest? = null
    @Volatile private var lastPhysicalTestHandledAt = 0L
    private const val TEST_DUPLICATE_EVENT_GUARD_MS = 2_500L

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

    @Synchronized
    fun armOneShotPhysicalTest(context: Context, number: String, label: String): Boolean {
        val safeNumber = cleanNumber(number)
        if (safeNumber.filter(Char::isDigit).length < 6 || safeNumber in emergencyNumbers) {
            notify(context, "Test refusé", "Choisis un numéro personnel valide, différent du 15, 17, 18, 112 et des autres numéros d'urgence.")
            return false
        }
        armedPhysicalTest = ArmedPhysicalTest(safeNumber, label.ifBlank { "contact choisi" })
        notify(
            context,
            "TEST PHYSIQUE ARMÉ — UNE FOIS",
            "Le prochain maintien de deux secondes sur le bouton pause des écouteurs, ou de cinq secondes sur Volume + du téléphone, appellera uniquement $label et enverra un SMS de test. Le bouton d'alimentation n'est jamais utilisé. Aucun secours ne sera contacté. Le test se désarme après ce geste."
        )
        return true
    }

    @Synchronized
    fun disarmOneShotPhysicalTest() {
        armedPhysicalTest = null
    }

    @Synchronized
    fun isOneShotPhysicalTestArmed(): Boolean = armedPhysicalTest != null

    fun oneShotPhysicalTestLabel(): String? = armedPhysicalTest?.label

    /**
     * Posts a notification on the exact channel used for emergency/test alerts.
     * Returns false when Android currently blocks app notifications.
     */
    fun testNotificationSound(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        notify(
            context,
            "Test sonore Senshinia",
            "Ceci est une notification de vérification. Si tu n'entends aucun son, règle la sonnerie du canal dans Android."
        )
        return true
    }

    /** Opens the Android channel settings, where the user controls its actual sound. */
    fun openEmergencyNotificationSettings(context: Context): Boolean {
        return try {
            val manager = context.getSystemService(NotificationManager::class.java)
            ensureNotificationChannel(context, manager)
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
            } else {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (error: Exception) {
            Log.e(TAG, "Impossible d'ouvrir les réglages de son des notifications.", error)
            false
        }
    }

    @Synchronized
    private fun consumeOneShotPhysicalTest(): ArmedPhysicalTest? {
        val state = armedPhysicalTest ?: return null
        armedPhysicalTest = null
        return state
    }

    fun isEmergencyKeyServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val expected = ComponentName(context, EmergencyKeyAccessibilityService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    /**
     * Try to open the exact Senshinia accessibility-service detail page first.
     * Some Android/Samsung builds do not expose that deep link; fall back to the
     * general accessibility list and provide a clear in-app instruction.
     */
    fun openEmergencyKeyAccessibilitySettings(context: Context): Boolean {
        val component = ComponentName(context, EmergencyKeyAccessibilityService::class.java)
        return try {
            val detail = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
                .putExtra(Intent.EXTRA_COMPONENT_NAME, component.flattenToString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(detail)
            true
        } catch (detailError: Exception) {
            Log.w(TAG, "Écran direct du service indisponible ; ouverture de la liste d'accessibilité.", detailError)
            try {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                false
            } catch (listError: Exception) {
                Log.e(TAG, "Impossible d'ouvrir les réglages d'accessibilité.", listError)
                false
            }
        }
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
        queueAnnouncement(context, number, "TEST TECHNIQUE SENSHINIA. Ceci est un appel de vérification du message vocal automatique. Aucune urgence réelle. Ce message est une annonce automatique à sens unique ; aucune réponse vocale n'est attendue.")
        return placeCall(context, number)
    }

    fun triggerVoiceEmergency(context: Context) {
        // A real spoken emergency always cancels any test and contacts the real service.
        disarmOneShotPhysicalTest()
        trigger(context, silent = false, source = "commande vocale")
    }

    fun triggerSilentEmergency(context: Context, source: String) {
        val test = consumeOneShotPhysicalTest()
        if (test != null) {
            SenshinDeviceActions.pauseAllActiveMedia(context)
            lastPhysicalTestHandledAt = System.currentTimeMillis()
            val smsSent = sendSms(
                context,
                test.number,
                "TEST SENSHINIA : le geste physique suivant a été détecté : $source. Ceci est uniquement un test. Aucun secours n'a été contacté."
            )
            queueAnnouncement(
                context,
                test.number,
                "TEST TECHNIQUE SENSHINIA. Le geste physique suivant a été détecté : $source. Ceci est uniquement un test. Aucun secours n'est contacté. Ce message est une annonce automatique à sens unique ; aucune réponse vocale n'est attendue."
            )
            val callStarted = placeCall(context, test.number)
            notify(
                context,
                "Test physique consommé",
                if (callStarted) "Un seul appel de test a été lancé vers ${test.label}. SMS remis à Android : $smsSent. Le mode test est maintenant désarmé."
                else "L'appel de test vers ${test.label} n'a pas été lancé. Le mode test est maintenant désarmé. Redemande un test pour réessayer."
            )
            return
        }
        if (System.currentTimeMillis() - lastPhysicalTestHandledAt in 0..TEST_DUPLICATE_EVENT_GUARD_MS) {
            Log.w(TAG, "Événement physique doublon ignoré juste après le test unique.")
            return
        }
        trigger(context, silent = true, source = source)
    }

    fun recordHeadsetEvent(context: Context, description: String) {
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(LAST_HEADSET_EVENT, description.take(240))
            .apply()
    }

    fun headsetEventSummary(context: Context): String =
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
            .getString(LAST_HEADSET_EVENT, null)
            ?: "Aucun événement Bluetooth reçu depuis cette installation."

    fun emergencyAnnouncementPreview(silent: Boolean): String =
        if (silent) {
            "Bonjour. Ceci est un message automatique de Senshinia. Une véritable alerte d'urgence vient d'être déclenchée. La personne utilisant ce téléphone est susceptible d'être en danger et ne peut pas communiquer oralement. Je vous demande de dépêcher immédiatement une équipe de secours sur place, sans attendre un nouvel échange avec la personne. Le téléphone reste en ligne. Si le microphone est actif, vous pourrez entendre les sons et les paroles à proximité, selon la qualité de la liaison. Je reste en ligne."
        } else {
            "Bonjour. Ceci est un message automatique de Senshinia. Une véritable alerte d'urgence vient d'être déclenchée par commande vocale. Je vous demande de dépêcher immédiatement une équipe de secours sur place, sans attendre un nouvel échange avec la personne. La personne pourra vous expliquer ce qui se passe si elle est en mesure de parler. Le microphone du téléphone reste ouvert pendant et après ce message. Vous pouvez entendre les sons et les paroles à proximité, selon la qualité de la liaison. Je reste en ligne."
        }

    private fun trigger(context: Context, silent: Boolean, source: String) {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(LAST_TRIGGER_AT, 0L) < DUPLICATE_GUARD_MS) {
            Log.w(TAG, "Déclenchement ignoré : protection contre les doublons.")
            return
        }
        prefs.edit().putLong(LAST_TRIGGER_AT, now).apply()
        SenshinDeviceActions.pauseAllActiveMedia(context)
        val config = loadConfig(context)

        // Android routes emergency calls through its preloaded system dialer.
        // Senshinia cannot guarantee that its own InCallService or TTS controls
        // the 17 call, so do not queue an announcement that may never be played.
        context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE).edit()
            .remove(PENDING_CALL_NUMBER)
            .remove(PENDING_ANNOUNCEMENT)
            .remove(PENDING_ANNOUNCEMENT_AT)
            .apply()
        val callStarted = placeCall(context, "17")
        sendToTrustedContactsWhenLocationAvailable(context, config, silent, callStarted)
        if (silent) sendToNumberWhenLocationAvailable(
            context, SILENT_HELP_NUMBER,
            "URGENCE — IMPOSSIBLE DE PARLER. Une alerte d'urgence réelle a été déclenchée par Senshinia. La personne ne peut pas communiquer oralement. Demande d'envoi immédiat d'une équipe de secours sur place."
        )
        notify(
            context,
            if (callStarted) "Appel au 17 demandé" else "Appel au 17 à lancer manuellement",
            if (callStarted) {
                "Android utilise son composeur système pour les appels d'urgence. Senshinia ne peut pas garantir la lecture de son message ni contrôler le microphone de cet appel. Parle directement à l'opérateur si tu peux. Les SMS et la localisation configurés sont traités séparément."
            } else {
                "Android n'a pas confirmé le lancement de l'appel au 17. Ouvre le téléphone et appelle directement le 17 ou le 112 si tu es en danger."
            }
        )
    }

    private fun sendToTrustedContactsWhenLocationAvailable(
        context: Context,
        config: EmergencyContactsConfig,
        silent: Boolean,
        callStarted: Boolean
    ) {
        val numbers = listOf(config.motherPhone, config.fatherPhone, config.annaPhone)
            .map(::cleanNumber).filter { it.isNotBlank() && it !in emergencyNumbers }.distinct()
        if (numbers.isEmpty()) {
            notify(context, "Contacts d'urgence non configurés", "Enregistre les numéros de ta mère, de ton père et d'Anna dans Paramètres.")
            return
        }
        val mode = if (silent) "un appui physique" else "une commande vocale"
        withCurrentLocation(context) { location ->
            val position = location?.let { locationDescription(it) } ?: "Localisation GPS indisponible."
            val ability = if (silent) "ne peut pas utiliser son téléphone ni parler" else "a déclenché elle-même l'alerte et pourra vous parler si possible"
            val callStatus = if (callStarted) {
                "Une tentative d'appel au 17 a été lancée depuis le téléphone, sans confirmation qu'un opérateur a répondu."
            } else {
                "Le téléphone n'a pas confirmé le lancement de l'appel au 17. Si vous recevez ce message, contactez directement les secours."
            }
            val body = "ALERTE SENSHINIA. Un mode d'urgence a été déclenché par $mode. " +
                "La personne $ability. " + callStatus + " " + position + " Je vous recontacterai dès que possible."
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
            .putLong(PENDING_ANNOUNCEMENT_AT, System.currentTimeMillis())
            .apply()
    }

    fun consumePendingAnnouncement(context: Context, calledNumber: String): String? {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        val expected = cleanNumber(prefs.getString(PENDING_CALL_NUMBER, "").orEmpty())
        val actual = cleanNumber(calledNumber)
        val queuedAt = prefs.getLong(PENDING_ANNOUNCEMENT_AT, 0L)
        if (queuedAt <= 0L || System.currentTimeMillis() - queuedAt > PENDING_ANNOUNCEMENT_TTL_MS) {
            prefs.edit()
                .remove(PENDING_CALL_NUMBER)
                .remove(PENDING_ANNOUNCEMENT)
                .remove(PENDING_ANNOUNCEMENT_AT)
                .apply()
            return null
        }
        if (expected.isBlank() || expected != actual) return null
        val encrypted = prefs.getString(PENDING_ANNOUNCEMENT, null)
        prefs.edit()
            .remove(PENDING_CALL_NUMBER)
            .remove(PENDING_ANNOUNCEMENT)
            .remove(PENDING_ANNOUNCEMENT_AT)
            .apply()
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
            context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE).edit()
                .remove(PENDING_CALL_NUMBER)
                .remove(PENDING_ANNOUNCEMENT)
                .remove(PENDING_ANNOUNCEMENT_AT)
                .apply()
            Log.e(TAG, "Android a refusé le lancement de l'appel vers $number.", error)
            notify(context, "Appel non confirmé", "Android n'a pas confirmé le lancement de l'appel. Si tu es en danger, appelle directement le 17 ou le 112.")
            false
        }
    }

    private fun ensureNotificationChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            manager.getNotificationChannel(CHANNEL_ID) != null
        ) return

        // Channel sound is immutable once created. Carry over the old custom URI
        // whenever it exists; if the old channel was silent, restore Android's
        // normal notification sound so the user can then choose a custom tone.
        val previousChannel = manager.getNotificationChannel(PREVIOUS_CHANNEL_ID)
            ?: manager.getNotificationChannel(LEGACY_CHANNEL_ID)
        val notificationSound = previousChannel?.sound
            ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI
        val audioAttributes = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Urgences Senshinia", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alertes et résultats des tests physiques Senshinia."
                setSound(notificationSound, audioAttributes)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250, 150, 250)
            }
        )
    }

    private fun notify(context: Context, title: String, text: String) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            ensureNotificationChannel(context, manager)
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
                .setOnlyAlertOnce(false)
                .setSilent(false)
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


@Composable
internal fun EmergencySettingsCard(context: Context) {
    val loaded = remember { EmergencySupport.loadConfig(context) }
    var motherPhone by remember { mutableStateOf(loaded.motherPhone) }
    var fatherPhone by remember { mutableStateOf(loaded.fatherPhone) }
    var annaPhone by remember { mutableStateOf(loaded.annaPhone) }
    var testPhone by remember { mutableStateOf(loaded.testPhone) }
    var testName by remember { mutableStateOf(loaded.testName) }
    var status by remember { mutableStateOf("Les numéros seront chiffrés et conservés uniquement sur ce téléphone.") }
    var headsetDiagnostics by remember { mutableStateOf(EmergencySupport.headsetEventSummary(context)) }
    var confirmTestCall by remember { mutableStateOf(false) }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Autorisation SMS accordée. Enregistre les numéros puis teste l'envoi."
        else "Android n'a pas accordé l'envoi automatique de SMS. Les appels d'urgence restent séparés, mais les SMS ne partiront pas automatiquement."
    }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Autorisation d'appel accordée. Vérifie aussi le rôle Téléphone par défaut avant une mission."
        else "Autorisation d'appel refusée : Senshinia ne pourra pas lancer automatiquement le 17."
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        status = if (grants.values.any { it }) {
            "Accès à la position au premier plan accordé. Pour l'utiliser écran verrouillé/en arrière-plan, ouvre les réglages de Senshinia et choisis « Toujours autoriser » pour la localisation."
        } else {
            "Accès à la localisation refusé : les SMS d'urgence risquent de ne pas contenir ta position."
        }
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("MODE URGENCE", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                "Enregistre les trois contacts qui recevront ta position. Les numéros sont chiffrés et restent sur ce téléphone. Le 17 sera appelé sans validation lorsque tu déclenches le mode urgence.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = motherPhone, onValueChange = { motherPhone = it },
                label = { Text("Téléphone de maman") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fatherPhone, onValueChange = { fatherPhone = it },
                label = { Text("Téléphone de papa") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = annaPhone, onValueChange = { annaPhone = it },
                label = { Text("Téléphone d'Anna") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Pour tester les boutons à la voix : dis « Senshinia, faisons un mode test d'urgence ». Senshinia te demandera qui appeler. Le test ne sera armé que pour un seul maintien physique et ne sera jamais mémorisé après fermeture ou mise à jour.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = testName, onValueChange = { testName = it },
                label = { Text("Nom du contact de test") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testPhone, onValueChange = { testPhone = it },
                label = { Text("Numéro du contact de test") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val config = EmergencyContactsConfig(
                        motherName = "Maman", motherPhone = motherPhone,
                        fatherName = "Papa", fatherPhone = fatherPhone,
                        annaName = "Anna", annaPhone = annaPhone,
                        testName = testName, testPhone = testPhone
                    )
                    status = if (EmergencySupport.saveConfig(context, config)) {
                        "Configuration enregistrée et chiffrée sur le téléphone."
                    } else {
                        "Échec de l'enregistrement chiffré. Vérifie le stockage sécurisé Android."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enregistrer les contacts d'urgence") }

            OutlinedButton(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                        status = "Autorisation d'appel déjà accordée."
                    } else {
                        callPermission.launch(Manifest.permission.CALL_PHONE)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED)
                        "Appels sortants : autorisés"
                    else "Autoriser les appels d'urgence"
                )
            }

            OutlinedButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) {
                        status = "La position au premier plan est autorisée. Ouvre les réglages de Senshinia puis Localisation > « Toujours autoriser » pour la localisation en arrière-plan."
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) { }
                    } else {
                        locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                        "Localisation : vérifier l'accès « Toujours »"
                    else "Autoriser la localisation GPS"
                )
            }

            OutlinedButton(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                        status = if (EmergencySupport.testSms(context)) "SMS de test remis au gestionnaire Android. Vérifie sa réception sur le contact de test."
                        else "Le SMS de test n'a pas pu être envoyé."
                    } else smsPermission.launch(Manifest.permission.SEND_SMS)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Autoriser les SMS / envoyer un SMS de test") }

            OutlinedButton(
                onClick = { confirmTestCall = true },
                enabled = testPhone.filter { it.isDigit() }.length >= 6,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tester l'appel et le message vocal") }

            Text(
                "Important : pour un appel au 17, Android utilise son application Téléphone système. Senshinia ne peut pas garantir la diffusion de son message vocal ni contrôler le micro de cet appel. Si tu peux parler, adresse-toi directement à l'opérateur.",
                color = Color(0xFFFFC46B),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                if (EmergencySupport.isEmergencyKeyServiceEnabled(context))
                    "Volume + du téléphone : service d'accessibilité activé. Pause écouteurs : maintien de 2 secondes via Bluetooth."
                else
                    "Pause écouteurs : maintien de 2 secondes via Bluetooth. Volume + du téléphone : service d'accessibilité à activer manuellement.",
                color = if (EmergencySupport.isEmergencyKeyServiceEnabled(context)) Color(0xFF42C982) else Color(0xFFFFC46B),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                "Son des alertes : Android gère le son au niveau du canal de notification. Utilise le test sonore puis choisis ta sonnerie dans les réglages du canal si nécessaire.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                onClick = {
                    status = if (EmergencySupport.testNotificationSound(context)) {
                        "Notification de test envoyée sur le canal des urgences. Vérifie le son, pas seulement la vibration."
                    } else {
                        "Les notifications Senshinia sont bloquées par Android. Autorise-les dans les réglages de l'application."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tester le son de notification") }
            OutlinedButton(
                onClick = {
                    status = if (EmergencySupport.openEmergencyNotificationSettings(context)) {
                        "Réglages Android du canal Urgences Senshinia ouverts. Active le son et sélectionne ta sonnerie."
                    } else {
                        "Impossible d'ouvrir les réglages du canal. Ouvre manuellement les notifications de Senshinia dans Android."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Configurer la sonnerie dans Android") }

            Text(
                "Diagnostic Bluetooth : " + headsetDiagnostics,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                onClick = { headsetDiagnostics = EmergencySupport.headsetEventSummary(context) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Actualiser le dernier signal écouteurs") }

            OutlinedButton(
                onClick = {
                    val openedDirectly = EmergencySupport.openEmergencyKeyAccessibilitySettings(context)
                    status = if (openedDirectly) {
                        "Écran Senshinia — raccourci Volume + ouvert. Active « Utiliser le service », puis confirme. Android exige cette validation manuelle."
                    } else {
                        "Dans Accessibilité > Applications installées, ouvre « Senshinia — bouton d'urgence », active « Utiliser le service », puis confirme. Reviens ici et vérifie l'activation."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (EmergencySupport.isEmergencyKeyServiceEnabled(context)) "Modifier le service Volume +" else "Activer Volume + — Senshinia") }

            OutlinedButton(
                onClick = {
                    status = if (EmergencySupport.isEmergencyKeyServiceEnabled(context))
                        "Le service Volume + du téléphone est actif. Le bouton pause des écouteurs est géré séparément : maintien de 2 secondes si le Bluetooth transmet l'événement."
                    else
                        "Le service n’est pas activé. Ouvre Accessibilité > Applications installées > Senshinia — bouton d’urgence, puis active « Utiliser le service »."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Vérifier l'activation de Volume +") }

            OutlinedButton(
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        status = "Dans Autorisations > Localisation, choisis « Toujours autoriser » pour permettre la position lorsque l'application est en arrière-plan."
                    } catch (_: Exception) {
                        status = "Ouvre les réglages Android de Senshinia pour autoriser la localisation en arrière-plan."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Vérifier l'autorisation de localisation en arrière-plan") }

            if (EmergencySupport.isOneShotPhysicalTestArmed()) {
                Text("UN SEUL TEST PHYSIQUE EST ARMÉ. Le bouton pause des écouteurs (2 secondes) ou Volume + du téléphone (5 secondes) peut déclencher le test. Le bouton d'alimentation n'est jamais utilisé. Le test s'efface ensuite automatiquement.", color = Color(0xFFFFC46B), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    EmergencySupport.disarmOneShotPhysicalTest()
                    status = "Test physique annulé. Le prochain maintien déclenchera le vrai mode urgence."
                }) { Text("Annuler le test physique armé") }
            }
            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (confirmTestCall) {
        AlertDialog(
            onDismissRequest = { confirmTestCall = false },
            title = { Text("Appel de test") },
            text = { Text("Senshinia va appeler uniquement le numéro de test enregistré et lire un message indiquant qu'il s'agit d'un essai. Aucun appel au 17 et aucun SMS d'urgence ne seront envoyés.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmTestCall = false
                    status = if (EmergencySupport.testCall(context)) "Appel de test lancé. Demande au contact de confirmer qu'il entend le message vocal."
                    else "Appel de test impossible."
                }) { Text("Lancer le test") }
            },
            dismissButton = { TextButton(onClick = { confirmTestCall = false }) { Text("Annuler") } }
        )
    }
}
