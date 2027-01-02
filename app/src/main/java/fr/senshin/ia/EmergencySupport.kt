// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
package fr.senshin.ia

import android.Manifest
import android.app.role.RoleManager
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
    val grandmotherName: String = "",
    val grandmotherPhone: String = "",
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
    private const val LAST_HEADSET_EVENTS = "headset_key_event_history"
    private val headsetDiagnosticLock = Any()
    private const val CHANNEL_ID = "senshin_emergency_status_v2"
    private const val LEGACY_CHANNEL_ID = "senshin_emergency_status"
    private const val NOTIFICATION_ID = 2790
    private const val DUPLICATE_GUARD_MS = 30_000L
    private const val SILENT_HELP_NUMBER = "114"
    private val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196", "197", "116000", "116117")

    private data class ArmedPhysicalTest(
        val number: String,
        val label: String
    )

    private data class ArmedDialerCall(
        val number: String,
        val label: String,
        val emergency: Boolean,
        val expiresAt: Long
    )

    // Deliberately process-memory only: it is never persisted and cannot survive
    // app process death, restart, or package update.
    @Volatile private var armedPhysicalTest: ArmedPhysicalTest? = null
    @Volatile private var lastPhysicalTestHandledAt = 0L
    @Volatile private var armedDialerCall: ArmedDialerCall? = null
    private const val TEST_DUPLICATE_EVENT_GUARD_MS = 2_500L
    private const val DIALER_CALL_WINDOW_MS = 30_000L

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
                grandmotherName = json.optString("grandmotherName"),
                grandmotherPhone = json.optString("grandmotherPhone"),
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
            .put("grandmotherName", config.grandmotherName.trim())
            .put("grandmotherPhone", cleanNumber(config.grandmotherPhone))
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
            "Le prochain maintien de cinq secondes sur Volume + du téléphone appellera uniquement $label et enverra un SMS de test. Le maintien long des écouteurs ne déclenche plus l'urgence. Aucun secours ne sera contacté. Le test se désarme après ce geste."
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
        val config = loadConfig(context)
        val number = cleanNumber(config.testPhone)
        if (number.filter(Char::isDigit).length < 6 || number in emergencyNumbers) {
            notify(context, "Contact de test manquant", "Enregistre un numéro personnel valide, différent de tous les numéros de secours.")
            return false
        }
        if (!isEmergencyKeyServiceEnabled(context)) {
            notify(context, "Accessibilité nécessaire", "Active d'abord le service « Senshin IA — bouton d'urgence » dans Accessibilité. Le test doit vérifier le clic automatique.")
            return false
        }
        return startAccessibilityDialerCall(context, number, config.testName.ifBlank { "contact de test" }, emergency = false)
    }

    /**
     * Opens the user's existing default Phone app and arms a single, short-lived
     * accessibility click. The click is allowed only after the visible dialer
     * exposes the exact requested number and a recognizable Call button.
     * Returning true means the dialer was opened, not that the call connected.
     */
    fun startAccessibilityDialerCall(
        context: Context,
        number: String,
        label: String,
        emergency: Boolean
    ): Boolean {
        val safeNumber = cleanNumber(number)
        val valid = if (emergency) safeNumber in emergencyNumbers
            else safeNumber.filter(Char::isDigit).length >= 6 && safeNumber !in emergencyNumbers
        if (!valid || !isEmergencyKeyServiceEnabled(context)) return false
        armedDialerCall = ArmedDialerCall(
            number = safeNumber,
            label = label.ifBlank { safeNumber },
            emergency = emergency,
            expiresAt = android.os.SystemClock.elapsedRealtime() + DIALER_CALL_WINDOW_MS
        )
        return try {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", safeNumber, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
            recordHeadsetEvent(context, "Automatisation d'appel armée pour $safeNumber ; attente du bouton Appeler.")
            true
        } catch (error: Exception) {
            armedDialerCall = null
            Log.e(TAG, "Impossible d'ouvrir le composeur pour l'automatisation d'appel.", error)
            false
        }
    }

    fun pendingDialerAutoCallNumber(context: Context): String? {
        val pending = armedDialerCall ?: return null
        if (android.os.SystemClock.elapsedRealtime() > pending.expiresAt) {
            armedDialerCall = null
            recordHeadsetEvent(context, "Automatisation d'appel expirée : aucun bouton Appeler sûr n'a été trouvé.")
            notify(context, "Appel non lancé automatiquement", "Le composeur n'a pas exposé un bouton Appeler vérifiable. Aucun appel n'est confirmé ; utilise le téléphone manuellement.")
            return null
        }
        return pending.number
    }

    fun completeDialerAutoCall(context: Context, clicked: Boolean, detail: String) {
        val pending = armedDialerCall ?: return
        armedDialerCall = null
        val result = if (clicked) {
            "Clic d'accessibilité envoyé sur Appeler pour ${pending.label} (${pending.number}). Cela ne confirme ni la connexion ni le décroché."
        } else {
            "Automatisation abandonnée pour ${pending.label} (${pending.number}) : $detail. Aucun appel n'est confirmé."
        }
        recordHeadsetEvent(context, result)
        notify(context, if (clicked) "Commande Appeler envoyée" else "Appel automatique non lancé", result)
    }

    fun triggerVoiceEmergency(context: Context) {
        // A real spoken emergency always cancels any test and contacts the real service.
        disarmOneShotPhysicalTest()
        trigger(context, silent = false, source = "commande vocale")
    }

    /**
     * For the selected default dialer, emergency calls must go through TelecomManager.
     * Android may route the actual emergency call UI to the preloaded dialer even when
     * Senshinia owns ROLE_DIALER. Without that role, keep the existing checked dialer flow.
     */
    fun startEmergencyCall(context: Context, number: String, label: String): Boolean {
        val safeNumber = cleanNumber(number)
        if (safeNumber !in emergencyNumbers) return false
        val telecomResult = placeEmergencyCallThroughTelecomWhenDefault(context, safeNumber)
        return when (telecomResult) {
            true -> true
            false -> {
                // A failed Telecom request must not be reported as a successful call.
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", safeNumber, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                    false
                } catch (error: Exception) {
                    Log.e(TAG, "Impossible d'ouvrir le composeur après un refus Telecom.", error)
                    notifyEmergencyDialerAction(context, safeNumber)
                    false
                }
            }
            null -> startAccessibilityDialerCall(context, safeNumber, label, emergency = true)
        }
    }

    /**
     * Returns null when Senshinia is not the selected dialer; true when Telecom accepted
     * the request; false when Senshinia was selected but Telecom rejected the request.
     */
    private fun placeEmergencyCallThroughTelecomWhenDefault(context: Context, number: String): Boolean? {
        val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            context.getSystemService(RoleManager::class.java) else null
        val ownsDialerRole = runCatching {
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        }.getOrDefault(false)
        if (!ownsDialerRole) return null

        return try {
            val telecom = context.getSystemService(TelecomManager::class.java)
                ?: throw IllegalStateException("TelecomManager indisponible")
            telecom.placeCall(Uri.fromParts("tel", number, null), Bundle())
            Log.i(TAG, "Demande d'appel d'urgence transmise via TelecomManager.placeCall.")
            true
        } catch (error: Exception) {
            Log.e(TAG, "Telecom a refusé la demande d'appel d'urgence.", error)
            notifyEmergencyDialerAction(context, number)
            false
        }
    }

    @Synchronized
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
            val dialerOpened = placeCall(context, test.number)
            notify(
                context,
                "Test physique consommé",
                if (dialerOpened) "Un appel a été remis au téléphone Android vers ${test.label}. SMS remis à Android : $smsSent. Le mode test est maintenant désarmé."
                else "Le téléphone n'a pas pu lancer l'appel de test vers ${test.label}. Le mode test est maintenant désarmé. Redemande un test pour réessayer."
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
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        synchronized(headsetDiagnosticLock) {
            val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.FRANCE)
                .format(java.util.Date())
            val entry = "$timestamp · ${description.replace("\n", " ").take(300)}"
            val previous = prefs.getString(LAST_HEADSET_EVENTS, null).orEmpty()
                .lineSequence().filter { it.isNotBlank() }.toList()
            val history = (listOf(entry) + previous).take(12).joinToString("\n")
            prefs.edit()
                .putString(LAST_HEADSET_EVENT, description.take(240))
                .putString(LAST_HEADSET_EVENTS, history)
                .apply()
        }
    }

    fun headsetEventSummary(context: Context): String {
        val prefs = context.getSharedPreferences(NORMAL_PREFS, Context.MODE_PRIVATE)
        return prefs.getString(LAST_HEADSET_EVENTS, null)?.takeIf { it.isNotBlank() }
            ?: prefs.getString(LAST_HEADSET_EVENT, null)
            ?: "Aucun événement Bluetooth reçu depuis cette installation."
    }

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

        // When Senshinia owns ROLE_DIALER, send emergency numbers through TelecomManager.
        // Android may hand the actual emergency UI to the preloaded system dialer.
        // Otherwise preserve the native-dialer fallback.
        val dialerOpened = placeCall(context, "17")
        sendToTrustedContactsWhenLocationAvailable(context, config, silent, dialerOpened)
        if (silent) {
            val callStatus = if (dialerOpened) {
                "Android a reçu la demande d'appel vers le 17 ou a ouvert l'écran de composition. La connexion n'est pas confirmée."
            } else {
                "Android n'a pas confirmé le lancement de l'appel au 17. Ouvre le téléphone et appelle les secours directement."
            }
            sendToNumberWhenLocationAvailable(
                context,
                SILENT_HELP_NUMBER,
                "ALERTE D'URGENCE AUTOMATIQUE SENSHINIA. Je suis en danger. Je ne peux pas utiliser mon téléphone ni répondre aux messages ou aux questions. " +
                    callStatus + " Merci d'utiliser la position GPS jointe et de transmettre cette alerte au service d'urgence compétent. Je ne suis pas en mesure de poursuivre l'échange."
            )
        }
        notify(
            context,
            if (dialerOpened) "Composeur du 17 préparé" else "Composeur du 17 à ouvrir manuellement",
            if (dialerOpened) {
                if (silent) {
                    "Android a accepté la demande ou a ouvert le composeur sur le 17. Vérifie que l'appel est réellement connecté ; Senshinia ne peut pas confirmer le décroché."
                } else {
                    "Le composeur Téléphone Android est préparé sur le 17, mais l'appel n'est pas encore parti : appuie sur Appeler. Senshinia ne peut pas lire de message dans l'appel ni confirmer le décroché."
                }
            } else {
                "Android n'a pas confirmé le lancement. Ouvre le téléphone et appelle le 17 ou le 112 si tu es en danger."
            }
        )
    }

    private fun sendToTrustedContactsWhenLocationAvailable(
        context: Context,
        config: EmergencyContactsConfig,
        silent: Boolean,
        dialerOpened: Boolean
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
            val callStatus = if (dialerOpened) {
                "Android a reçu la demande d'appel vers le 17 ou a ouvert l'écran de composition. La connexion n'est pas confirmée."
            } else {
                "Le composeur du 17 n'a pas pu être ouvert. Contactez directement les secours."
            }
            val body = "ALERTE SENSHINIA. Un mode d'urgence a été déclenché par $mode. " +
                "La personne $ability. " + callStatus + " " + position + " Je vous recontacterai dès que possible."
            numbers.forEach { number -> sendSms(context, number, body) }
        }
    }

    private fun sendToNumberWhenLocationAvailable(context: Context, number: String, prefix: String) {
        withCurrentLocation(context) { location ->
            val body = prefix + " " + (location?.let { locationDescription(it) } ?: "Localisation GPS indisponible.")
            val acceptedByAndroid = sendSms(context, number, body)
            if (number == SILENT_HELP_NUMBER) {
                notify(
                    context,
                    if (acceptedByAndroid) "SMS 114 remis à Android" else "SMS 114 non envoyé",
                    if (acceptedByAndroid) {
                        "Android a accepté la demande d'envoi. La réception et la prise en charge par le 114 ne sont pas confirmées."
                    } else {
                        "Le SMS au 114 n'a pas été remis à Android. Vérifie à l'avance l'autorisation SMS, la carte SIM et le réseau. L'appel au 17 reste indépendant."
                    }
                )
            }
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

    private fun placeCall(context: Context, number: String): Boolean {
        val clean = cleanNumber(number)
        if (clean in emergencyNumbers) {
            val telecomResult = placeEmergencyCallThroughTelecomWhenDefault(context, clean)
            if (telecomResult != null) return telecomResult

            // If Senshinia is not the selected dialer, leave the emergency decision
            // to Android's currently configured Phone application.
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", clean, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return try {
                context.startActivity(dialIntent)
                true
            } catch (error: Exception) {
                Log.e(TAG, "Ouverture du composeur natif pour le numéro d'urgence impossible.", error)
                notifyEmergencyDialerAction(context, clean)
                false
            }
        }
        return try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                notify(context, "Appel de test non lancé", "L'autorisation d'appel manque. Ouvre l'application Téléphone Android pour appeler le contact de test.")
                return false
            }
            val telecom = context.getSystemService(TelecomManager::class.java)
                ?: throw IllegalStateException("TelecomManager indisponible")
            // No speakerphone extra: Android and the selected phone app own audio routing.
            telecom.placeCall(Uri.fromParts("tel", clean, null), Bundle())
            true
        } catch (error: Exception) {
            Log.e(TAG, "Android a refusé le lancement de l'appel vers le contact de test.", error)
            notify(context, "Appel de test non confirmé", "Android n'a pas lancé l'appel. Ouvre le téléphone natif et appelle le contact de test.")
            false
        }
    }

    private fun notifyEmergencyDialerAction(context: Context, number: String) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Urgences Senshinia", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "Alertes et actions d'urgence Senshinia."
                        enableVibration(true)
                    }
                )
            }
            val openDialer = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID + number.hashCode(),
                Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("Ouvrir le téléphone pour appeler le $number")
                .setContentText("Appuie sur cette notification pour ouvrir le composeur Android.")
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openDialer)
                .build()
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                manager.notify(NOTIFICATION_ID + 1, notification)
            }
        } catch (error: Exception) {
            Log.e(TAG, "Notification d'ouverture du composeur impossible.", error)
        }
    }

    private fun notify(context: Context, title: String, text: String) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(CHANNEL_ID) == null) {
                val previousChannel = manager.getNotificationChannel(LEGACY_CHANNEL_ID)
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


@Composable
internal fun EmergencySettingsCard(context: Context) {
    val loaded = remember { EmergencySupport.loadConfig(context) }
    var motherPhone by remember { mutableStateOf(loaded.motherPhone) }
    var fatherPhone by remember { mutableStateOf(loaded.fatherPhone) }
    var annaPhone by remember { mutableStateOf(loaded.annaPhone) }
    var grandmotherName by remember { mutableStateOf(loaded.grandmotherName) }
    var grandmotherPhone by remember { mutableStateOf(loaded.grandmotherPhone) }
    var testPhone by remember { mutableStateOf(loaded.testPhone) }
    var testName by remember { mutableStateOf(loaded.testName) }
    var status by remember { mutableStateOf("Les numéros seront chiffrés et conservés uniquement sur ce téléphone.") }
    var headsetDiagnostics by remember { mutableStateOf(EmergencySupport.headsetEventSummary(context)) }
    var confirmTestCall by remember { mutableStateOf(false) }
    var confirmGrandmotherPhysicalTest by remember { mutableStateOf(false) }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Autorisation SMS accordée. Enregistre les numéros puis teste l'envoi."
        else "Android n'a pas accordé l'envoi automatique de SMS. Les appels d'urgence restent séparés, mais les SMS ne partiront pas automatiquement."
    }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "Autorisation d'appel accordée. Les appels ordinaires peuvent être lancés par Senshinia via le téléphone Android."
        else "Autorisation d'appel refusée : les appels ordinaires s'ouvriront dans le téléphone Android pour être lancés manuellement. Les numéros d'urgence restent remis au composeur natif."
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
                "Senshin IA · version ${BuildConfig.VERSION_NAME}",
                color = Color(0xFF8DBBFF),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                "Enregistre les contacts qui recevront ta position. Une demande vocale explicite vers la police, les pompiers, le SAMU ou un numéro d'urgence lance immédiatement le parcours d'appel, sans demander un deuxième « oui ». Senshin ouvre ton application Téléphone habituelle et, si le service d'accessibilité est activé, tente de sélectionner Appeler automatiquement. Les demandes écrites et les appels à des contacts gardent leur confirmation.",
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
            OutlinedTextField(
                value = grandmotherName, onValueChange = { grandmotherName = it },
                label = { Text("Nom de ta grand-mère (ex. Mamie)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = grandmotherPhone, onValueChange = { grandmotherPhone = it },
                label = { Text("Téléphone de ta grand-mère") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { confirmGrandmotherPhysicalTest = true },
                enabled = grandmotherPhone.filter(Char::isDigit).length >= 6,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Préparer un test physique vers Mamie") }
            Text("Tu peux aussi préparer le test à la voix : « Senshinia, test du bouton d'urgence », puis « Mamie ». Le test sera armé une seule fois pour Volume + maintenu cinq secondes. Les écouteurs ne déclenchent pas l'urgence.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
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
                        grandmotherName = grandmotherName, grandmotherPhone = grandmotherPhone,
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
                        "Appels aux contacts : autorisés"
                    else "Autoriser les appels aux contacts"
                )
            }

            Text(
                "Senshin IA ne remplace pas ton application Téléphone. Une commande vocale explicite vers les secours part sans étape « oui » supplémentaire ; l'accessibilité doit être activée une seule fois pour que Senshin tente de sélectionner Appeler dans le composeur habituel. Android/HyperOS peut toutefois bloquer ce clic : si le bouton n'est pas accessible, le composeur reste ouvert et l'appel doit être lancé manuellement.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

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
            ) { Text("Tester un appel vers le contact personnel") }

            Text(
                "Important : le test ci-dessous doit utiliser un numéro personnel, jamais un numéro d'urgence. Il vérifie le parcours du composeur sans appeler les secours. Un clic envoyé ne prouve pas que l'appel est connecté ; la compatibilité dépend de l'interface Android/HyperOS. Configure aussi le SOS d'urgence intégré au téléphone comme solution indépendante.",
                color = Color(0xFFFFC46B),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                "SOS natif du POCO : dans Paramètres > Sécurité et urgence > SOS d'urgence, configure « Appeler les services d'urgence » et, si proposé, « Démarrer les actions automatiquement ». Ce SOS se déclenche par cinq pressions rapides sur Alimentation et reste indépendant de Senshin.",
                color = Color(0xFFFFC46B),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                if (EmergencySupport.isEmergencyKeyServiceEnabled(context))
                    "Accessibilité active : Senshin peut tenter de sélectionner Appeler automatiquement après une commande vocale explicite vers les secours. Ce service sert aussi au raccourci Volume +."
                else
                    "Accessibilité inactive : active ce service une seule fois pour que Senshin puisse tenter de sélectionner Appeler après une commande vocale d'urgence. Il sert aussi au raccourci Volume +.",
                color = if (EmergencySupport.isEmergencyKeyServiceEnabled(context)) Color(0xFF42C982) else Color(0xFFFFC46B),
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                "Historique des signaux physiques :\n" + headsetDiagnostics,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                onClick = { headsetDiagnostics = EmergencySupport.headsetEventSummary(context) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Actualiser l'historique des signaux") }

            OutlinedButton(
                onClick = {
                    val openedDirectly = EmergencySupport.openEmergencyKeyAccessibilitySettings(context)
                    status = if (openedDirectly) {
                        "Écran d'accessibilité Senshinia ouvert. Active « Utiliser le service », puis confirme. Cette autorisation permet aussi à Senshin de tenter le clic automatique sur Appeler dans ton composeur habituel."
                    } else {
                        "Dans Accessibilité > Applications installées, ouvre « Senshin IA — bouton d'urgence », active « Utiliser le service », puis confirme. Reviens ici et relance le test d'appel personnel."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (EmergencySupport.isEmergencyKeyServiceEnabled(context)) "Régler l'accessibilité des appels et boutons" else "Activer l'accessibilité pour les appels automatiques") }

            OutlinedButton(
                onClick = {
                    status = if (EmergencySupport.isEmergencyKeyServiceEnabled(context))
                        "Le filtre d'accessibilité est actif. Il surveille le maintien de Volume + du téléphone pendant cinq secondes. Les écouteurs ne déclenchent plus le mode urgence."
                    else
                        "Le service n’est pas activé. Ouvre Accessibilité > Applications installées > Senshin IA — bouton d’urgence, puis active « Utiliser le service »."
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
                Text("UN SEUL TEST PHYSIQUE EST ARMÉ. Seul un maintien de Volume + du téléphone pendant cinq secondes déclenchera le test. Les écouteurs n'appellent personne. Le test s'efface ensuite automatiquement.", color = Color(0xFFFFC46B), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    EmergencySupport.disarmOneShotPhysicalTest()
                    status = "Test physique annulé. Le prochain maintien de Volume + pendant cinq secondes déclenchera le vrai mode urgence."
                }) { Text("Annuler le test physique armé") }
            }
            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (confirmGrandmotherPhysicalTest) {
        AlertDialog(
            onDismissRequest = { confirmGrandmotherPhysicalTest = false },
            title = { Text("Préparer le test physique de Mamie") },
            text = { Text("Le prochain maintien de cinq secondes sur Volume + du téléphone appellera uniquement ${grandmotherName.ifBlank { "Mamie" }} et enverra un SMS marqué TEST. Le test se désarme après un seul geste. Aucun numéro d'urgence ne sera appelé. Vérifie que le numéro enregistré est bien celui de Mamie.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmGrandmotherPhysicalTest = false
                    val armed = EmergencySupport.armOneShotPhysicalTest(
                        context,
                        grandmotherPhone,
                        grandmotherName.ifBlank { "Mamie" }
                    )
                    status = if (armed) {
                        "Test armé une seule fois vers ${grandmotherName.ifBlank { "Mamie" }}. Le prochain maintien Volume + de cinq secondes lancera uniquement ce test."
                    } else {
                        "Le test n'a pas été armé. Vérifie le numéro personnel de Mamie et réessaie."
                    }
                }) { Text("Armer le test une fois") }
            },
            dismissButton = { TextButton(onClick = { confirmGrandmotherPhysicalTest = false }) { Text("Annuler") } }
        )
    }

    if (confirmTestCall) {
        AlertDialog(
            onDismissRequest = { confirmTestCall = false },
            title = { Text("Appel de test") },
            text = { Text("Test réel vers le numéro personnel enregistré : Senshin ouvre ton application Téléphone habituelle et tente d'appuyer automatiquement sur Appeler après avoir vérifié que le numéro exact est affiché. Le téléphone peut réellement appeler ce contact. Aucun numéro d'urgence ni SMS d'urgence ne sera utilisé. Tu peux annuler depuis l'application Téléphone si nécessaire.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmTestCall = false
                    status = if (EmergencySupport.testCall(context)) "Test lancé dans le téléphone natif. Vérifie si l'appel part réellement et consulte l'historique des signaux."
                    else "Test non lancé : vérifie le numéro personnel et active le service d'accessibilité Senshinia."
                }) { Text("Lancer le test") }
            },
            dismissButton = { TextButton(onClick = { confirmTestCall = false }) { Text("Annuler") } }
        )
    }
}
