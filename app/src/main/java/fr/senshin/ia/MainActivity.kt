package fr.senshin.ia

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.ContactsContract
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.app.role.RoleManager
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val CHANNEL_ID = "senshin_rounds"
private const val PREFS = "senshin_local_data"
private const val KEY_INTERVAL = "interval_minutes"
private const val KEY_ADVANCE = "advance_minutes"
private const val KEY_ACTIVE = "rounds_active"
private const val KEY_NEXT_TARGET = "next_round_target"
private const val KEY_NOTES = "quick_notes"
private const val SECURE_PREFS = "senshin_secure_local"
private const val SECURE_NOTES = "notes_gcm"
private const val SECURE_CONTACTS = "contacts_gcm"
private const val SECURE_PERSONAL_CONTACTS = "personal_contacts_gcm"
private const val KEY_WAKE_ENABLED = "wake_word_enabled"
private const val KEY_CONTACTS_PROMPTED = "phone_contacts_permission_prompted"
private const val NOTES_KEY_ALIAS = "senshin_local_vault_v1"
private var ttsLanguageReady = false

data class QuickNote(
    val id: Long,
    val createdAt: Long,
    val text: String,
    val eventAt: Long = createdAt,
    val eventTimeExplicit: Boolean = false
)
data class WorkContact(val id: Long, val name: String, val phone: String)
data class PersonalContact(val id: Long, val name: String, val phone: String)
private data class PhoneBookContact(val id: Long, val name: String, val phone: String)
private data class PendingCall(val number: String, val label: String, val emergency: Boolean)
private data class ChatMessage(val fromUser: Boolean, val text: String)
private enum class SenshinTab(val title: String, val symbol: String) {
    HOME("Accueil", "⌂"), ROUNDS("Rondes", "◷"), NOTES("Notes", "▤"), TOOLS("Paramètres", "⚙")
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_START_VOICE = "fr.senshin.ia.START_VOICE"
        const val ACTION_HEADSET_VOICE = "fr.senshin.ia.action.HEADSET_VOICE"
    }
    var voiceRequestToken by mutableIntStateOf(0)
        private set
    var incomingDialNumber by mutableStateOf("")
        private set
    var dialerPageRequested by mutableStateOf(false)
        private set
    var resumeCounter by mutableIntStateOf(0)
        private set

    override fun onResume() {
        super.onResume()
        resumeCounter++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preserve the user's hands-free wake-word preference between app launches.
        // SenshinScreen starts the foreground service only if the saved preference,
        // assistant role, model availability and microphone permission are all valid.
        HeadsetButtonService.start(this)
        restoreOneShotReminder(this)
        if (intent?.action == Intent.ACTION_DIAL) {
            incomingDialNumber = intent.data?.schemeSpecificPart.orEmpty()
            dialerPageRequested = true
        }
        if (intent?.action == Intent.ACTION_ASSIST || intent?.action == Intent.ACTION_VOICE_COMMAND ||
            intent?.action == ACTION_HEADSET_VOICE ||
            intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true
        ) {
            showVoiceOnLockScreen()
            intent.removeExtra(EXTRA_START_VOICE)
            voiceRequestToken++
        }
        createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        setContent { SenshinScreen(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_DIAL) {
            incomingDialNumber = intent.data?.schemeSpecificPart.orEmpty()
            dialerPageRequested = true
        }
        if (intent.action == Intent.ACTION_ASSIST || intent.action == Intent.ACTION_VOICE_COMMAND ||
            intent.action == ACTION_HEADSET_VOICE ||
            intent.getBooleanExtra(EXTRA_START_VOICE, false)
        ) {
            showVoiceOnLockScreen()
            intent.removeExtra(EXTRA_START_VOICE)
            voiceRequestToken++
        }
    }

    private fun showVoiceOnLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }
}

@Composable
private fun SenshinScreen(context: Context) {
    val voiceRequestToken = (context as? MainActivity)?.voiceRequestToken ?: 0
    val resumeCounter = (context as? MainActivity)?.resumeCounter ?: 0
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var selectedTab by remember((context as? MainActivity)?.dialerPageRequested, (context as? MainActivity)?.incomingDialNumber) {
        mutableStateOf(if ((context as? MainActivity)?.dialerPageRequested == true) SenshinTab.TOOLS else SenshinTab.HOME)
    }
    var interval by remember { mutableIntStateOf(prefs.getInt(KEY_INTERVAL, 90)) }
    var advance by remember { mutableIntStateOf(prefs.getInt(KEY_ADVANCE, 5)) }
    var active by remember { mutableStateOf(prefs.getBoolean(KEY_ACTIVE, false)) }
    var status by remember { mutableStateOf(if (active) "Rappels de ronde activés" else "Prêt") }
    var custom by remember(interval) { mutableStateOf(interval.toString()) }
    var personalContactNameInput by remember { mutableStateOf("") }
    var personalContactPhoneInput by remember { mutableStateOf("") }
    var wakeWordEnabled by remember { mutableStateOf(prefs.getBoolean(KEY_WAKE_ENABLED, false)) }
    var wakeModelReady by remember { mutableStateOf(WakeWordModel.isReady(context)) }
    var modelDownloading by remember { mutableStateOf(false) }
    val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java) else null
    var assistantRoleEnabled by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) }
    var dialerRoleEnabled by remember { mutableStateOf(Build.VERSION.SDK_INT >= 29 && roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true) }
    LaunchedEffect(resumeCounter) {
        val assistantSelected = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
        assistantRoleEnabled = assistantSelected
        dialerRoleEnabled = Build.VERSION.SDK_INT >= 29 && roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        val savedWakeEnabled = prefs.getBoolean(KEY_WAKE_ENABLED, false)
        wakeWordEnabled = savedWakeEnabled
        wakeModelReady = WakeWordModel.isReady(context)
        val micAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        when {
            savedWakeEnabled && assistantSelected && wakeModelReady && micAllowed -> {
                try {
                    WakeWordService.start(context)
                } catch (_: Exception) {
                    status = "Android a bloqué le démarrage du mode réveil. Vérifie l'autorisation microphone et la batterie."
                }
            }
            savedWakeEnabled -> {
                context.stopService(Intent(context, WakeWordService::class.java))
                status = "Pour réveiller Senshin écran verrouillé, sélectionne Senshinia comme assistant Android et autorise le microphone."
            }
        }
    }
    var notesSearch by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var pendingMicrophoneMode by remember { mutableStateOf("command") }
    var contactNameInput by remember { mutableStateOf("") }
    var contactPhoneInput by remember { mutableStateOf("") }
    var dialNumber by remember((context as? MainActivity)?.incomingDialNumber) {
        mutableStateOf((context as? MainActivity)?.incomingDialNumber ?: "")
    }
    var pendingCall by remember { mutableStateOf<PendingCall?>(null) }
    val latestPendingCall by rememberUpdatedState(pendingCall)
    var confirmedCall by remember { mutableStateOf<PendingCall?>(null) }
    val contacts = remember { mutableStateListOf<WorkContact>().apply { addAll(loadWorkContacts(context)) } }
    val personalContacts = remember { mutableStateListOf<PersonalContact>().apply { addAll(loadPersonalContacts(context)) } }
    var phoneBookContacts by remember { mutableStateOf(loadPhoneBookContacts(context)) }
    var phoneContactsAccessGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    val notes = remember { mutableStateListOf<QuickNote>().apply { addAll(loadNotes(context)) } }
    val chat = remember {
        mutableStateListOf(ChatMessage(false, "Bonjour. Je suis Senshin. Je peux gérer tes rondes, tes notes et quelques commandes vocales."))
    }
    var spokenReply by remember { mutableStateOf("Je suis prête. Dis « Senshin » ou utilise le double appui de tes écouteurs pour me parler.") }
    val aiScope = rememberCoroutineScope()
    val localAi = remember { SenshinLocalAi(context) }
    var aiBusy by remember { mutableStateOf(false) }
    var callPromptFinished by remember { mutableStateOf(false) }
    var callPromptVersion by remember { mutableIntStateOf(0) }
    var confirmationAttempts by remember { mutableIntStateOf(0) }
    val tts = remember {
        TextToSpeech(context) { state -> ttsLanguageReady = state == TextToSpeech.SUCCESS }
    }
    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown(); ttsLanguageReady = false }
    }
    DisposableEffect(localAi) {
        onDispose { localAi.close() }
    }
    LaunchedEffect(tts) {
        tts.language = Locale.FRANCE
        tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId == "senshin-reply") {
                    context.mainExecutor.execute {
                        if (latestPendingCall != null) callPromptFinished = true
                        else if (wakeWordEnabled) WakeWordService.resume(context)
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == "senshin-reply") {
                    context.mainExecutor.execute {
                        if (latestPendingCall != null) callPromptFinished = true
                        else if (wakeWordEnabled) WakeWordService.resume(context)
                    }
                }
            }
        })
    }
    fun speak(message: String) {
        spokenReply = message
        if (pendingCall != null) {
            callPromptFinished = false
            callPromptVersion++
        }
        if (ttsLanguageReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "senshin-reply")
    }
    fun askLocalAi(question: String) {
        if (aiBusy) {
            status = "Je termine déjà une réponse. Réessaie juste après."
            speak(status)
            return
        }
        val recentHistory = chat.dropLast(1).takeLast(8).map { it.fromUser to it.text }
        aiBusy = true
        status = "Je réfléchis sur le téléphone…"
        aiScope.launch {
            try {
                when (val result = localAi.answer(question, recentHistory) { progress ->
                    status = progress
                }) {
                    is SenshinAiResult.Answer -> {
                        status = result.text
                        chat.add(ChatMessage(false, result.text))
                        speak(result.text)
                    }
                    is SenshinAiResult.Info -> {
                        status = result.message
                        chat.add(ChatMessage(false, result.message))
                        speak(result.message)
                    }
                }
            } catch (error: Exception) {
                android.util.Log.e("SenshinAI", "Réponse IA locale impossible.", error)
                status = "Je n'arrive pas à répondre pour le moment. Vérifie que le modèle IA du téléphone est prêt."
                chat.add(ChatMessage(false, status))
                speak(status)
            } finally {
                aiBusy = false
            }
        }
    }
    fun prepareLocalAi() {
        if (aiBusy) return
        aiBusy = true
        status = "Vérification de l'IA locale…"
        aiScope.launch {
            try {
                val message = localAi.prepare { progress -> status = progress }
                status = message ?: "L'IA locale est prête. Tu peux maintenant me poser des questions naturellement."
                chat.add(ChatMessage(false, status))
                speak(status)
            } catch (error: Exception) {
                android.util.Log.e("SenshinAI", "Préparation de Gemini Nano impossible.", error)
                status = "La préparation de l'IA locale a échoué. Vérifie les mises à jour Android et AICore."
                chat.add(ChatMessage(false, status))
                speak(status)
            } finally {
                aiBusy = false
            }
        }
    }
    fun saveNote(raw: String) {
        val cleanedStart = raw.trim()
            .replace(Regex("(?i)^(?:hey|hé)?\\s*senshin(?:\\s*ia)?[, :]*"), "")
            .replace(Regex("(?i)^(?:note(?: dans la main courante| dans le truc main courante| de service)?|ajoute(?:r)? (?:une note|à la main courante)|ajoute dans la main courante|inscris (?:dans la main courante|une note)|enregistre (?:une note|dans la main courante)|dans la main courante|main courante|garde en mémoire|note que|note moi)\\s*[:,]?\\s*"), "")
            .trim().trim(':', '-', ' ')
        val explicitTime = Regex("(?i)(?:\\b(?:il est|à|a|vers|heure)\\s+)?\\b([01]?\\d|2[0-3])\\s*(?:h|heures?)\\s*([0-5]\\d)?\\b").find(cleanedStart)
        val now = System.currentTimeMillis()
        val eventAt = if (explicitTime != null) {
            val hour = explicitTime.groupValues[1].toIntOrNull() ?: -1
            val minute = explicitTime.groupValues[2].takeIf { it.isNotBlank() }?.toIntOrNull() ?: 0
            java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else now
        val cleaned = if (explicitTime != null) {
            cleanedStart.removeRange(explicitTime.range)
                .replace(Regex("\\s{2,}"), " ")
                .replace(Regex("\\s*[,;]\\s*[,;]+\\s*"), ", ")
                .trim(' ', ',', ';', ':', '-')
        } else cleanedStart
        if (cleaned.isBlank()) {
            status = "Dis-moi ce que je dois inscrire dans tes notes de service."
            chat.add(ChatMessage(false, status))
            speak(status)
        } else {
            notes.add(0, QuickNote(now, now, cleaned, eventAt, explicitTime != null))
            if (notes.size > 500) notes.subList(500, notes.size).clear()
            if (!persistNotes(context, notes)) {
                notes.removeAt(0)
                status = "Échec du chiffrement local. La note n'a pas été enregistrée."
                chat.add(ChatMessage(false, status))
                speak(status)
                return
            }
            noteText = ""
            val eventLabel = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(eventAt))
            val savedLabel = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date(now))
            status = if (explicitTime != null) "Fait horodaté à $eventLabel. Note enregistrée à $savedLabel."
                else "Note enregistrée à $savedLabel."
            chat.add(ChatMessage(false, "Note enregistrée : $cleaned"))
            speak(if (explicitTime != null) "C'est noté. Fait à $eventLabel, enregistré à $savedLabel." else "C'est noté. Note enregistrée à $savedLabel.")
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        phoneContactsAccessGranted = granted
        if (granted) {
            phoneBookContacts = loadPhoneBookContacts(context)
            status = "Accès au répertoire autorisé : ${phoneBookContacts.size} contacts avec numéro sont disponibles dans Senshin."
        } else {
            phoneBookContacts = emptyList()
            status = "Accès aux contacts refusé. Les contacts ajoutés manuellement restent disponibles."
        }
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun confirmPendingCall() {
        val target = pendingCall ?: return
        pendingCall = null
        confirmedCall = target
        status = "J'appelle ${target.label}."
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun requestCall(number: String, label: String) {
        val digits = number.filter(Char::isDigit)
        if (digits.isBlank()) {
            status = "Numéro de téléphone invalide. Aucun appel lancé."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }
        val emergency = digits in setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")
        callPromptFinished = false
        confirmationAttempts = 0
        pendingCall = PendingCall(number, label, emergency)
        status = "Je vais appeler $label. Dis simplement « oui » pour lancer l'appel, ou « non » pour annuler."
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun addWorkContact() {
        val name = contactNameInput.trim()
        val phone = contactPhoneInput.trim()
        if (name.isBlank() || phone.filter(Char::isDigit).length < 3) {
            status = "Renseigne un nom et un numéro valide."
            speak(status)
            return
        }
        val contact = WorkContact(System.currentTimeMillis(), name, phone)
        contacts.add(contact)
        if (!persistWorkContacts(context, contacts)) {
            contacts.remove(contact)
            status = "Échec du chiffrement local. Le contact n'a pas été enregistré."
            speak(status)
            return
        }
        contactNameInput = ""
        contactPhoneInput = ""
        status = "Contact professionnel $name enregistré localement."
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun addPersonalContact() {
        val name = personalContactNameInput.trim()
        val phone = personalContactPhoneInput.trim()
        if (personalContacts.size >= 10) {
            status = "Tu as déjà dix favoris personnels. Supprime-en un pour le remplacer."
            speak(status)
            return
        }
        if (name.isBlank() || phone.filter(Char::isDigit).length < 3) {
            status = "Renseigne un nom et un numéro valide."
            speak(status)
            return
        }
        if (personalContacts.any { it.name.equals(name, ignoreCase = true) || it.phone == phone }) {
            status = "Ce contact personnel est déjà enregistré."
            speak(status)
            return
        }
        val contact = PersonalContact(System.currentTimeMillis(), name, phone)
        personalContacts.add(contact)
        if (!persistPersonalContacts(context, personalContacts)) {
            personalContacts.remove(contact)
            status = "Échec du chiffrement local. Le contact personnel n'a pas été enregistré."
            speak(status)
            return
        }
        personalContactNameInput = ""
        personalContactPhoneInput = ""
        status = "Contact personnel $name enregistré sur ce téléphone."
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun startRounds() {
        prefs.edit().putInt(KEY_INTERVAL, interval).putInt(KEY_ADVANCE, advance)
            .putBoolean(KEY_ACTIVE, true).apply()
        scheduleFirstRound(context, interval, advance)
        active = true
        status = "Rappels activés toutes les $interval minutes."
        chat.add(ChatMessage(false, status))
        speak(status)
    }

    fun stopRounds() {
        cancelAlarm(context)
        active = false
        prefs.edit().putBoolean(KEY_ACTIVE, false).remove(KEY_NEXT_TARGET).apply()
        status = "Rappels arrêtés."
        chat.add(ChatMessage(false, status))
        speak(status)
    }

    fun processMessage(
        raw: String,
        fromVoice: Boolean = false,
        alternatives: List<String> = emptyList(),
        confidence: Float? = null
    ) {
        val message = raw.trim()
        if (message.isBlank()) return
        chat.add(ChatMessage(true, message))
        val command = message.lowercase(Locale.FRANCE).replace(Regex("[’]"), "'")
            .replace(Regex("^(?:hey|hé)?\\s*senshin(?:\\s*ia)?[, :]*"), "").trim()
            .trimEnd('.', '!', '?', ',')
        if (pendingCall != null) {
            val affirmative = setOf("oui", "ouais", "oui je confirme", "je confirme", "confirme", "vas-y confirme", "vas y confirme")
            val negative = setOf("non", "non annule", "annule", "annuler", "stop", "ne lance pas", "laisse tomber")
            when {
                command in negative || command.startsWith("non ") -> {
                    pendingCall = null
                    status = "Appel annulé. Aucun numéro n'a été composé."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
                // A clear affirmative is the confirmation. Do not reject "oui"
                // because Android's confidence score is low or alternatives disagree.
                command in affirmative -> confirmPendingCall()
                else -> {
                    status = "Réponds simplement « oui » pour appeler, ou « non » pour annuler."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
            }
            return
        }
        val asksMunicipalPolice = command.startsWith("appelle ") && (
            command.contains("police municipale") || command.contains("police municipal")
        )
        if (asksMunicipalPolice) {
            val municipalContact = phoneBookContacts.firstOrNull {
                contactNameMatches("police municipale", it.name)
            }?.let { it.phone to it.name }
                ?: contacts.firstOrNull {
                    normalizeContactName(it.name).contains("police municipale")
                }?.let { it.phone to it.name }
                ?: personalContacts.firstOrNull {
                    normalizeContactName(it.name).contains("police municipale")
                }?.let { it.phone to it.name }
            if (municipalContact != null) {
                requestCall(municipalContact.first, municipalContact.second)
            } else {
                status = "Je ne trouve pas de contact Police municipale enregistré. Ajoute le numéro de la commune où tu travailles."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            return
        }

        val asksEmergencyServices = command.startsWith("appelle ") && (
            command.contains("forces de l'ordre") || command.contains("force de l'ordre") ||
            command.contains("police nationale") || command.contains("police") ||
            command.contains("flics") || command.contains("gendarmerie") ||
            command.contains("gendarmes") || command.contains("le 17") ||
            command.contains("numéro 17") || command.contains("numero 17")
        )
        val asksFirefighters = command.startsWith("appelle ") &&
            (command.contains("pompiers") || command.contains("sapeurs pompiers") || command.contains("le 18"))
        val asksSamu = command.startsWith("appelle ") &&
            (command.contains("samu") || command.contains("le 15"))
        val asksEuropeanEmergency = command.startsWith("appelle ") &&
            (command.contains("112") || command.contains("urgence européenne") || command.contains("urgence europeenne"))
        if (asksEmergencyServices || asksFirefighters || asksSamu || asksEuropeanEmergency) {
            val number = when {
                asksFirefighters -> "18"
                asksSamu -> "15"
                asksEuropeanEmergency -> "112"
                else -> "17"
            }
            val label = when (number) {
                "17" -> "la police nationale / gendarmerie, 17"
                "18" -> "les pompiers, 18"
                "15" -> "le SAMU, 15"
                else -> "les urgences, 112"
            }
            requestCall(number, label)
            return
        }

        val requestedDuration = extractDurationMinutes(command)

        val isOneShotReminder = requestedDuration != null &&
            (command.contains("rappelle moi dans") || command.contains("rappelle-moi dans") ||
                command.contains("rappel dans") || command.contains("préviens moi dans") ||
                command.contains("previens moi dans"))
        if (isOneShotReminder) {
            val minutes = requestedDuration ?: return
            val durationUnit = Regex("""\b(minutes?|mins?|min|mn|heures?|h)\b""").find(command)
            var reminderText = durationUnit?.let { command.substring(it.range.last + 1) }.orEmpty()
                .trim().trimStart(',', ':', '-', ' ')
                .replace(Regex("""^(?:de|d'|que)\s*"""), "")
                .trim()
            if (reminderText.isBlank()) reminderText = "Ton rappel"
            scheduleOneShotReminder(context, minutes, reminderText)
            status = "C'est noté. Je te rappellerai dans $minutes minute(s) : $reminderText."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val asksNextRoundTime = command.contains("prochaine ronde") &&
            (command.contains("combien") || command.contains("quand") ||
                command.contains("à quelle heure") || command.contains("a quelle heure"))
        if (asksNextRoundTime) {
            val nextTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
            status = when {
                !active || nextTarget <= 0L -> "Les rappels de ronde ne sont pas activés."
                nextTarget <= System.currentTimeMillis() -> "Ta prochaine ronde est prévue maintenant."
                else -> {
                    val remaining = TimeUnit.MILLISECONDS.toMinutes(nextTarget - System.currentTimeMillis()).coerceAtLeast(1L)
                    "Ta prochaine ronde est prévue dans environ $remaining minute(s), à " +
                        SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(nextTarget)) + "."
                }
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val isRoundShift = requestedDuration != null && command.contains("prochaine ronde") &&
            (command.contains("décale") || command.contains("decale") ||
                command.contains("reporte") || command.contains("avance"))
        if (isRoundShift) {
            val minutes = requestedDuration ?: return
            val nextTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
            if (!active || nextTarget <= 0L) {
                status = "Les rondes ne sont pas activées. Je ne peux pas décaler la prochaine."
            } else {
                val direction = if (command.contains("avance")) -1L else 1L
                val shifted = nextTarget + direction * TimeUnit.MINUTES.toMillis(minutes.toLong())
                prefs.edit().putLong(KEY_NEXT_TARGET, shifted).apply()
                cancelAlarm(context)
                scheduleAt(context, (shifted - TimeUnit.MINUTES.toMillis(advance.toLong()))
                    .coerceAtLeast(System.currentTimeMillis() + 1_000L))
                status = "C'est fait. La prochaine ronde est décalée de $minutes minute(s)."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val isAdvanceRequest = requestedDuration != null && command.contains("avant") &&
            (command.contains("préviens") || command.contains("previens") ||
                command.contains("alerte") || command.contains("rappelle"))
        if (isAdvanceRequest) {
            val minutes = requestedDuration ?: return
            if (minutes > (interval - 1).coerceAtLeast(0)) {
                status = "L'avance doit être comprise entre 0 et " + (interval - 1).coerceAtLeast(0) + " minute(s)."
            } else {
                advance = minutes
                prefs.edit().putInt(KEY_ADVANCE, advance).apply()
                if (active) {
                    val nextTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
                    if (nextTarget > 0L) {
                        cancelAlarm(context)
                        scheduleAt(context, (nextTarget - TimeUnit.MINUTES.toMillis(advance.toLong()))
                            .coerceAtLeast(System.currentTimeMillis() + 1_000L))
                    }
                }
                status = "D'accord. Je te préviendrai $advance minute(s) avant chaque ronde."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val isRoundIntervalRequest = requestedDuration != null &&
            (command.contains("rondes") || command.contains("rappels")) &&
            (command.contains("toutes les") || command.contains("chaque") ||
                command.contains("intervalle") || command.contains("tous les"))
        if (isRoundIntervalRequest) {
            val minutes = requestedDuration ?: return
            if (minutes !in 1..1440) {
                status = "L'intervalle doit être compris entre 1 minute et 24 heures."
            } else {
                interval = minutes
                custom = minutes.toString()
                if (advance >= interval) advance = (interval - 1).coerceAtLeast(0)
                prefs.edit().putInt(KEY_INTERVAL, interval).putInt(KEY_ADVANCE, advance).apply()
                val shouldStart = command.contains("lance") || command.contains("démarre") ||
                    command.contains("demarre") || command.contains("active") || command.contains("commence") ||
                    command.contains("mets les rondes") || command.contains("mets en place les rondes")
                if (active || shouldStart) {
                    prefs.edit().putBoolean(KEY_ACTIVE, true).apply()
                    scheduleFirstRound(context, interval, advance)
                    active = true
                    status = "C'est réglé. Les rondes reviennent toutes les $interval minutes, avec une alerte $advance minute(s) avant."
                } else {
                    status = "Intervalle réglé sur $interval minutes, avec une alerte $advance minute(s) avant. Dis « démarre mes rondes » pour activer les rappels."
                }
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        if (command.contains("prépare l'ia") || command.contains("prepare l'ia") ||
            command.contains("active l'ia locale") || command.contains("télécharge l'ia") ||
            command.contains("telecharge l'ia")) {
            prepareLocalAi()
            return
        }

        val pcContact = contacts.firstOrNull {
            val name = it.name.lowercase(Locale.FRANCE)
            name.contains("pc") || name.contains("poste de contrôle") || name.contains("poste de controle")
        }
        val namedWorkContact = contacts.firstOrNull {
            command.startsWith("appelle ") && command.contains(it.name.lowercase(Locale.FRANCE))
        }
        val namedPersonalContact = personalContacts.firstOrNull {
            command.startsWith("appelle ") && command.contains(it.name.lowercase(Locale.FRANCE))
        }
        val requestedContactName = command.removePrefix("appelle").trim()
        val namedPhoneBookContact = if (command.startsWith("appelle ")) {
            phoneBookContacts.firstOrNull { contactNameMatches(requestedContactName, it.name) }
        } else null
        when {
            command.startsWith("note ") || command == "note" ||
                command.startsWith("note que ") || command.startsWith("note moi ") ||
                command.startsWith("note dans la main courante") ||
                command.startsWith("note dans le truc main courante") ||
                command.startsWith("dans la main courante") || command.startsWith("main courante") ||
                command.startsWith("note de service") ||
                command.startsWith("ajoute une note") ||
                command.startsWith("ajoute à la main courante") ||
                command.startsWith("ajoute dans la main courante") ||
                command.startsWith("inscris dans la main courante") ||
                command.startsWith("enregistre dans la main courante") ||
                command.startsWith("garde en mémoire ") -> saveNote(message)

            command.contains("appelle mon pc") || command.contains("appelle le pc") ||
                command.contains("appelle le poste de contrôle") || command.contains("appelle le poste de controle") -> {
                if (pcContact != null) requestCall(pcContact.phone, pcContact.name)
                else {
                    status = "Je n'ai pas encore de contact PC enregistré. Ajoute-le dans Contacts professionnels."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
            }

            namedWorkContact != null -> requestCall(namedWorkContact.phone, namedWorkContact.name)
            namedPersonalContact != null -> requestCall(namedPersonalContact.phone, namedPersonalContact.name)
            namedPhoneBookContact != null -> requestCall(namedPhoneBookContact.phone, namedPhoneBookContact.name)

            command.startsWith("appelle ") && !phoneContactsAccessGranted -> {
                status = "Je n'ai pas accès à ton répertoire. Autorise Contacts dans les paramètres de Senshin, puis répète le nom."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.startsWith("appelle ") && !(
                command.contains("police") || command.contains("forces de l'ordre") ||
                command.contains("gendarmes") || command.contains("gendarmerie") ||
                command.contains("le 17") || command.contains("le 112") ||
                command.contains("les secours") || command.contains("pompiers") ||
                command.contains("le 18") || command.contains("samu") || command.contains("le 15")
            ) -> {
                status = "Je ne trouve pas ce nom dans tes contacts. Vérifie le nom enregistré dans ton téléphone."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.startsWith("appelle") && (
                command.contains("police") || command.contains("forces de l'ordre") ||
                command.contains("gendarmes") || command.contains("gendarmerie") ||
                command.contains("le 17") || command.contains("le 112") ||
                command.contains("les secours") || command.contains("pompiers") ||
                command.contains("le 18") || command.contains("samu") || command.contains("le 15")
            ) -> {
                val number = when {
                    command.contains("112") || command.contains("secours") -> "112"
                    command.contains("pompier") || command.contains("18") -> "18"
                    command.contains("samu") || command.contains("15") -> "15"
                    else -> "17"
                }
                val label = when (number) {
                    "17" -> "la police, 17"
                    "18" -> "les pompiers, 18"
                    "15" -> "le SAMU, 15"
                    else -> "les secours, 112"
                }
                requestCall(number, label)
            }

            command.contains("lis mes notes") || command.contains("relis mes notes") ||
                command.contains("lire mes notes") || command.contains("ouvre mes notes") ||
                command.contains("ouvre les notes") -> {
                selectedTab = SenshinTab.NOTES
                if (notes.isEmpty()) {
                    status = "Tu n'as pas encore de note de service."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                } else {
                    val latest = notes.take(5).joinToString(". ") {
                        "${SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(it.eventAt))} : ${it.text}"
                    }
                    status = "Voici tes ${minOf(5, notes.size)} dernières notes."
                    chat.add(ChatMessage(false, latest))
                    speak("Voici tes dernières notes. $latest")
                }
            }

            command.startsWith("recherche la note") || command.startsWith("retrouve la note") ||
                command.startsWith("cherche dans mes notes") || command.startsWith("recherche dans mes notes") -> {
                val query = message.substringAfter("note", message).substringAfter("sur", "").trim()
                    .ifBlank { message.substringAfter("notes", "").trim() }
                val matches = if (query.isBlank()) emptyList() else notes.filter { it.text.contains(query, ignoreCase = true) }.take(5)
                selectedTab = SenshinTab.NOTES
                status = if (matches.isEmpty()) {
                    if (query.isBlank()) "Dis-moi les mots à rechercher." else "Je n'ai trouvé aucune note contenant « $query »."
                } else {
                    "J'ai trouvé ${matches.size} note(s) : " + matches.joinToString(". ") { "${formatDate(it.eventAt)} : ${it.text}" }
                }
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("combien de notes") || command.contains("nombre de notes") -> {
                status = "Tu as ${notes.size} note(s) de service enregistrée(s) sur ce téléphone."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("supprime") && (command.contains("dernière note") || command.contains("derniere note")) -> {
                if (notes.isNotEmpty()) {
                    notes.removeAt(0)
                    persistNotes(context, notes)
                    status = "Dernière note supprimée."
                } else status = "Aucune note à supprimer."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("quelle heure") || command.contains("quelle heure est-il") ||
                command.contains("il est quelle heure") || command.contains("donne-moi l'heure") ||
                command.contains("donne moi l'heure") || command == "l'heure" -> {
                status = "Il est ${SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())}."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("quelle date") || command.contains("on est quel jour") ||
                command.contains("quel jour sommes-nous") || command.contains("date d'aujourd'hui") -> {
                status = "Nous sommes le ${SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE).format(Date())}."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("démarre les rondes") || command.contains("demarre les rondes") ||
                command.contains("active les rondes") || command.contains("démarre les rappels") ||
                command.contains("active les rappels") || command == "lance mes rondes" ||
                command == "lance les rondes" || command == "démarre mes rondes" ||
                command == "demarre mes rondes" || command == "active mes rondes" ||
                command == "commence mes rondes" -> startRounds()

            command.contains("arrête les rondes") || command.contains("arrete les rondes") ||
                command.contains("arrête mes rondes") || command.contains("arrete mes rondes") ||
                command.contains("arrête les rappels") || command.contains("arrete les rappels") ||
                command.contains("stoppe les rondes") || command.contains("stoppe mes rondes") ||
                command.contains("stoppe les rappels") -> stopRounds()

            command.contains("ouvre les rondes") || command.contains("ouvre mes rondes") -> {
                selectedTab = SenshinTab.ROUNDS
                status = "Page des rondes ouverte."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("ouvre le téléphone") || command.contains("ouvre le telephone") ||
                command.contains("ouvre le composeur") || command.contains("ouvre le clavier") -> {
                try {
                    context.startActivity(Intent(context, SenshinDialerActivity::class.java))
                    status = "J'ouvre le téléphone Senshin."
                } catch (_: Exception) {
                    status = "Impossible d'ouvrir le téléphone Senshin."
                }
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("ouvre les contacts") || command.contains("ouvre le répertoire") ||
                command.contains("ouvre mon répertoire") -> {
                openPhoneContacts(context)
                status = "J'ouvre l'application Contacts habituelle. Les appels seront ensuite passés par ton application Téléphone."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("ouvre les outils") || command.contains("ouvre les paramètres") -> {
                selectedTab = SenshinTab.TOOLS
                status = "Page des outils ouverte."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("bonjour") || command.contains("salut") || command.contains("bonsoir") ||
                command.contains("ça va") || command.contains("ca va") || command.contains("comment vas-tu") -> {
                status = "Présent. Je peux noter un fait, retrouver tes notes, donner l'heure, gérer tes rondes ou ouvrir le composeur des secours."
                chat.add(ChatMessage(false, status))
                speak("Présent. Qu'est-ce que je peux faire pour toi ?")
            }

            command.contains("qui es-tu") || command.contains("comment tu t'appelles") -> {
                status = "Je suis Senshin, ton assistant de service. Mes commandes de notes, d'heure, de rondes et d'appel sont traitées directement sur le téléphone."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("que peux-tu faire") || command.contains("qu'est-ce que tu sais faire") ||
                command == "aide" || command.contains("quelles sont tes commandes") -> {
                status = "Tu peux me parler naturellement : « bonjour », poser une question, « démarre les rondes toutes les 45 minutes », « préviens-moi 5 minutes avant », « dans combien de temps est ma prochaine ronde ? », « décale la prochaine ronde de 10 minutes », « rappelle-moi dans 20 minutes de vérifier les accès », « note dans la main courante… », « lis mes notes », « appelle mon PC », « appelle les forces de l'ordre » ou « appelle la police municipale ». Dis aussi « prépare l'IA » pour installer l'IA locale sur le Wi-Fi."
                chat.add(ChatMessage(false, status))
                speak("Je peux répondre à tes questions avec mon intelligence artificielle locale, gérer tes rondes, tes rappels, tes notes et tes appels. Tu peux me parler normalement.")
            }

            command.contains("merci") -> {
                status = "Avec plaisir. Je reste disponible."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("ouvre chatgpt") || command.contains("ouvre chat gpt") || command.contains("lance chatgpt") -> {
                status = "J'ouvre ChatGPT à ta demande."
                chat.add(ChatMessage(false, status))
                speak(status)
                openChatGpt(context)
            }

            else -> askLocalAi(message)
        }
    }

    val latestProcessMessage by rememberUpdatedState<(String, Boolean, List<String>, Float?) -> Unit> { raw, fromVoice, alternatives, confidence ->
        processMessage(raw, fromVoice, alternatives, confidence)
    }
    var isListening by remember { mutableStateOf(false) }
    val speechRecognizer = remember {
        try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        } catch (_: Exception) { null }
    }
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                status = "Micro actif. Je t'écoute…"
            }
            override fun onBeginningOfSpeech() { status = "Je t'écoute. Parle naturellement." }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status = "Je traite ta demande…" }
            override fun onError(error: Int) {
                isListening = false
                status = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Je n'ai pas compris. Réessaie en parlant distinctement."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "L'autorisation du microphone est nécessaire."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Le micro est déjà utilisé. Réessaie dans un instant."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Le service vocal est indisponible. Vérifie la connexion."
                    else -> "La reconnaissance vocale a échoué (code $error). Réessaie."
                }
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.toList().orEmpty()
                val confirmationWords = setOf(
                    "oui", "ouais", "ok", "d'accord", "d accord", "je confirme", "oui je confirme",
                    "non", "non annule", "annule", "annuler", "stop"
                )
                val selectedCandidate = if (latestPendingCall != null) {
                    candidates.firstOrNull { candidate ->
                        candidate.lowercase(Locale.FRANCE).replace(Regex("[’]"), "'")
                            .trim().trimEnd('.', '!', '?', ',') in confirmationWords
                    }
                } else null
                val spoken = (selectedCandidate ?: chooseBestVoiceCandidate(candidates)).trim()
                val selectedIndex = candidates.indexOf(spoken).takeIf { it >= 0 } ?: 0
                val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.getOrNull(selectedIndex)
                if (spoken.isNotBlank()) {
                    if (latestPendingCall != null) latestProcessMessage(spoken, true, candidates, confidence)
                    else if (pendingMicrophoneMode == "note") saveNote(spoken)
                    else latestProcessMessage(spoken, true, candidates, confidence)
                } else {
                    status = "Je n'ai pas compris. Réessaie en parlant distinctement."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) status = "J'entends : $partial"
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            try { speechRecognizer?.cancel(); speechRecognizer?.destroy() } catch (_: Exception) { }
        }
    }
    val assistantRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java) else null
        assistantRoleEnabled = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
        status = if (assistantRoleEnabled) {
            "Senshinia est sélectionnée comme assistant Android. Le geste Assistant du téléphone peut maintenant l'ouvrir."
        } else {
            "Android ou HyperOS a refusé le rôle Assistant. Ouvre les réglages de l'application Senshinia, puis réessaie."
        }
        if (assistantRoleEnabled && wakeWordEnabled && wakeModelReady &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) WakeWordService.start(context)
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    val dialerRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        dialerRoleEnabled = Build.VERSION.SDK_INT >= 29 &&
            (context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_DIALER) == true)
        status = if (dialerRoleEnabled) {
            "Senshinia est maintenant ton application Téléphone. Les appels entrants et sortants peuvent utiliser son interface."
        } else {
            "Le rôle Téléphone n'a pas été activé. Tu peux toujours utiliser ton application habituelle."
        }
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    val callPhonePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = confirmedCall
        confirmedCall = null
        if (target != null) {
            if (granted) placePhoneCall(context, target.number)
            else {
                status = "Autorisation d'appel refusée. J'ouvre le composeur Téléphone pour terminer manuellement."
                chat.add(ChatMessage(false, status))
                speak(status)
                openDialer(context, target.number)
            }
        }
    }
    LaunchedEffect(confirmedCall) {
        val target = confirmedCall ?: return@LaunchedEffect
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            confirmedCall = null
            placePhoneCall(context, target.number)
        } else {
            callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }
    fun openAppInfo() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            )
        } catch (_: Exception) {
            status = "Impossible d'ouvrir la fiche de Senshin dans les paramètres."
            speak(status)
        }
    }
    fun openAssistantSettings() {
        val settingsIntents = listOf(
            Intent("android.settings.VOICE_INPUT_SETTINGS"),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        )
        for (settingsIntent in settingsIntents) {
            try {
                context.startActivity(settingsIntent)
                status = "Choisis Senshin dans les paramètres d'assistant numérique."
                return
            } catch (_: Exception) { }
        }
        status = "Les paramètres d'assistant ne sont pas accessibles sur cette version Android."
    }
    fun listenNow() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            status = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                "La reconnaissance vocale entièrement hors ligne nécessite Android 12 ou plus."
            } else {
                "Aucun service de reconnaissance vocale n'est disponible sur ce téléphone. Le microphone Senshin reste prêt dès qu'un service vocal Android est disponible."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }
        try {
            recognizer.startListening(speechIntent())
            status = "Activation du microphone…"
        } catch (_: SecurityException) {
            status = "Senshin n'a pas l'autorisation d'utiliser le microphone."
        } catch (_: IllegalStateException) {
            status = "Le service vocal est occupé. Réessaie dans un instant."
        } catch (_: Exception) {
            status = "Impossible de démarrer l'écoute vocale."
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listenNow()
        else {
            status = "Autorisation du microphone refusée. Active-la dans les réglages de l'application."
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }
    val wakePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && assistantRoleEnabled && WakeWordModel.isReady(context)) {
            prefs.edit().putBoolean(KEY_WAKE_ENABLED, true).apply()
            wakeWordEnabled = true
            WakeWordService.start(context)
            status = "Mode réveil Senshin activé. Dis « Senshin » pour ouvrir la conversation."
        } else if (!granted) {
            status = "Autorisation microphone refusée. Le mode réveil reste désactivé."
        } else if (!assistantRoleEnabled) {
            status = "Définis d'abord Senshinia comme assistant Android pour activer le mode réveil."
        } else {
            status = "Télécharge d'abord le modèle vocal français."
        }
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun setWakeWordEnabled(enabled: Boolean) {
        if (!enabled) {
            prefs.edit().putBoolean(KEY_WAKE_ENABLED, false).apply()
            wakeWordEnabled = false
            WakeWordService.stop(context)
            status = "Mode réveil Senshinia désactivé."
            speak(status)
            return
        }
        when {
            !assistantRoleEnabled -> {
                status = "Active d'abord Senshinia comme assistant Android. C'est nécessaire au mode réveil en arrière-plan."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            !wakeModelReady || !WakeWordModel.isReady(context) -> {
                status = "Télécharge d'abord le modèle vocal français dans Paramètres."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ->
                wakePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            else -> {
                prefs.edit().putBoolean(KEY_WAKE_ENABLED, true).apply()
                wakeWordEnabled = true
                WakeWordService.start(context)
                status = "Mode réveil Senshin activé. Dis « Senshin » pour me réveiller."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
        }
    }
    fun startWakeModelDownload() {
        if (modelDownloading) return
        modelDownloading = true
        status = "Préparation du modèle vocal français…"
        WakeWordModel.downloadAndInstall(context) { message ->
            status = message
            wakeModelReady = WakeWordModel.isReady(context)
            if (wakeModelReady || message.startsWith("Échec")) modelDownloading = false
        }
    }
    fun startListening(mode: String = "command") {
        pendingMicrophoneMode = mode
        if (wakeWordEnabled) WakeWordService.pause(context)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            listenNow()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(resumeCounter, phoneContactsAccessGranted) {
        if (phoneContactsAccessGranted) phoneBookContacts = loadPhoneBookContacts(context)
    }
    LaunchedEffect(voiceRequestToken) {
        if (voiceRequestToken > 0) {
            // Every headset/assistant launch returns to the actual Senshin home screen,
            // even when the previous app state was left on Paramètres or another tab.
            selectedTab = SenshinTab.HOME
            pendingMicrophoneMode = "command"
            kotlinx.coroutines.delay(250)
            startListening("command")
        }
    }
    LaunchedEffect(pendingCall?.number, pendingCall?.label) {
        val waitingFor = pendingCall ?: return@LaunchedEffect
        kotlinx.coroutines.delay(20_000)
        if (pendingCall?.number == waitingFor.number && pendingCall?.label == waitingFor.label) {
            pendingCall = null
            status = "Confirmation expirée. Aucun appel n'a été lancé."
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }
    LaunchedEffect(callPromptVersion, pendingCall?.number, pendingCall?.label) {
        val waitingFor = pendingCall ?: return@LaunchedEffect
        if (callPromptVersion == 0) return@LaunchedEffect
        // Wait for Senshin to finish speaking before opening the microphone.
        var waited = 0
        while (!callPromptFinished && waited < 8_000) {
            kotlinx.coroutines.delay(100)
            waited += 100
        }
        if (pendingCall?.number == waitingFor.number && pendingCall?.label == waitingFor.label) {
            val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            when {
                !micGranted -> {
                    status = "Autorise le microphone une première fois pour confirmer les appels à la voix."
                    chat.add(ChatMessage(false, status))
                }
                speechRecognizer == null -> {
                    status = "La reconnaissance vocale n'est pas disponible sur ce téléphone. Aucun appel n'est lancé."
                    chat.add(ChatMessage(false, status))
                }
                confirmationAttempts < 3 -> {
                    confirmationAttempts++
                    startListening("command")
                }
                else -> {
                    status = "Je n'ai pas pu comprendre la confirmation après trois essais. Aucun appel n'est lancé."
                    chat.add(ChatMessage(false, status))
                }
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) sharePosition(context) { status = it }
        else status = "Autorisation de localisation refusée."
    }

    MaterialTheme {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    SenshinTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Text(tab.symbol, fontSize = 20.sp) },
                            label = { Text(tab.title) }
                        )
                    }
                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            try {
                                context.startActivity(Intent(context, SenshinDialerActivity::class.java))
                            } catch (error: Exception) {
                                status = "Impossible d'ouvrir le téléphone Senshin."
                                android.util.Log.e("SenshinPhone", "Ouverture du composeur impossible.", error)
                            }
                        },
                        icon = { Text("☎", fontSize = 20.sp) },
                        label = { Text("Téléphone") }
                    )
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                SenshinTab.HOME -> HomePage(
                    modifier = Modifier.padding(innerPadding),
                    assistantSpeech = spokenReply,
                    onSpeak = { startListening("command") },
                    status = status
                )
                SenshinTab.ROUNDS -> RoundsPage(
                    modifier = Modifier.padding(innerPadding), interval = interval, custom = custom,
                    advance = advance, active = active, status = status,
                    onCustomChange = { custom = it.filter(Char::isDigit).take(4) },
                    onPreset = { interval = it; custom = it.toString() },
                    onAdvance = { advance = it },
                    onStart = {
                        val parsed = custom.toIntOrNull()
                        when {
                            parsed == null || parsed !in 1..1440 -> status = "Entre 1 et 1 440 minutes."
                            advance >= parsed -> status = "L'avance doit être inférieure à l'intervalle."
                            else -> { interval = parsed; startRounds() }
                        }
                    },
                    onStop = { stopRounds() }
                )
                SenshinTab.NOTES -> NotesPage(
                    modifier = Modifier.padding(innerPadding),
                    notes = notes,
                    noteText = noteText,
                    search = notesSearch,
                    onSearchChange = { notesSearch = it },
                    onTextChange = { noteText = it },
                    onSave = { saveNote(noteText) },
                    onDictate = { startListening("note") },
                    onRead = {
                        if (notes.isEmpty()) status = "Tu n'as pas encore de note."
                        else speak(notes.take(10).joinToString(". ") { "${formatDate(it.eventAt)} : ${it.text}" })
                    },
                    onShare = { shareNotes(context, notes) },
                    onDelete = { note ->
                        val index = notes.indexOf(note)
                        if (index >= 0) {
                            val updated = notes.toMutableList().apply { removeAt(index) }
                            if (persistNotes(context, updated)) {
                                notes.removeAt(index)
                                status = "Note supprimée."
                            } else status = "Impossible de mettre à jour le stockage chiffré."
                        }
                    }
                )
                SenshinTab.TOOLS -> ToolsPage(
                    modifier = Modifier.padding(innerPadding),
                    status = status,
                    contacts = contacts,
                    contactName = contactNameInput,
                    contactPhone = contactPhoneInput,
                    personalContacts = personalContacts,
                    phoneBookContacts = phoneBookContacts,
                    phoneContactsAccessGranted = phoneContactsAccessGranted,
                    personalContactName = personalContactNameInput,
                    personalContactPhone = personalContactPhoneInput,
                    dialNumber = dialNumber,
                    assistantEnabled = assistantRoleEnabled,
                    dialerEnabled = dialerRoleEnabled,
                    wakeWordEnabled = wakeWordEnabled,
                    wakeModelReady = wakeModelReady,
                    modelDownloading = modelDownloading,
                    onContactNameChange = { contactNameInput = it },
                    onContactPhoneChange = { contactPhoneInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                    onAddContact = { addWorkContact() },
                    onCallContact = { requestCall(it.phone, it.name) },
                    onDeleteContact = {
                        val index = contacts.indexOf(it)
                        if (index >= 0) {
                            val updated = contacts.toMutableList().apply { removeAt(index) }
                            if (persistWorkContacts(context, updated)) {
                                contacts.removeAt(index)
                                status = "Contact professionnel supprimé."
                            } else status = "Impossible de mettre à jour les contacts chiffrés."
                        }
                    },
                    onPersonalNameChange = { personalContactNameInput = it },
                    onPersonalPhoneChange = { personalContactPhoneInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                    onAddPersonalContact = { addPersonalContact() },
                    onCallPersonalContact = { requestCall(it.phone, it.name) },
                    onDeletePersonalContact = {
                        val index = personalContacts.indexOf(it)
                        if (index >= 0) {
                            val updated = personalContacts.toMutableList().apply { removeAt(index) }
                            if (persistPersonalContacts(context, updated)) {
                                personalContacts.removeAt(index)
                                status = "Contact personnel supprimé."
                            } else status = "Impossible de mettre à jour les contacts chiffrés."
                        }
                    },
                    onOpenPhoneContacts = {
                        if (phoneContactsAccessGranted) {
                            phoneBookContacts = loadPhoneBookContacts(context)
                            status = "Répertoire actualisé : ${phoneBookContacts.size} contacts avec numéro sont disponibles."
                            openPhoneContacts(context)
                        } else {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    onRequestPhoneContacts = {
                        if (phoneContactsAccessGranted) {
                            phoneBookContacts = loadPhoneBookContacts(context)
                            status = "Répertoire actualisé : ${phoneBookContacts.size} contacts avec numéro."
                            chat.add(ChatMessage(false, status))
                            speak(status)
                        } else contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onCallPhoneBookContact = { requestCall(it.phone, it.name) },
                    onDialNumberChange = { dialNumber = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                    onDialDigit = { digit -> dialNumber = (dialNumber + digit).take(20) },
                    onClearDialNumber = { dialNumber = dialNumber.dropLast(1) },
                    onCallNumber = { if (dialNumber.isNotBlank()) requestCall(dialNumber, "le numéro $dialNumber") },
                    onDial = { number ->
                        val label = when (number) { "17" -> "la police, 17"; "18" -> "les pompiers, 18"; "15" -> "le SAMU, 15"; else -> "les secours, 112" }
                        requestCall(number, label)
                    },
                    onShareLocation = {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) sharePosition(context) { status = it }
                        else locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    onSetAssistant = {
                        try {
                            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                                assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
                            } else openAssistantSettings()
                        } catch (_: Exception) { openAssistantSettings() }
                    },
                    onSetDefaultDialer = {
                        try {
                            if (Build.VERSION.SDK_INT >= 29 && roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true) {
                                dialerRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                            } else {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                            }
                        } catch (_: Exception) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                        }
                    },
                    onOpenAppInfo = { openAppInfo() },
                    onToggleWakeWord = { setWakeWordEnabled(it) },
                    onDownloadModel = { startWakeModelDownload() }
                )
            }
        }
    }
}

@Composable
private fun HomePage(
    modifier: Modifier,
    assistantSpeech: String,
    onSpeak: () -> Unit,
    status: String
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("SENSHIN", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Ton assistant de service", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onSpeak,
                modifier = Modifier.size(164.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("◎", fontSize = 48.sp, lineHeight = 52.sp)
                    Text("SENSHIN", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text("Appuie pour parler", style = MaterialTheme.typography.bodyMedium)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ÉTAT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(status, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                HorizontalDivider()
                Text("CE QUE SENSHIN DIT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(assistantSpeech, style = MaterialTheme.typography.bodyLarge, maxLines = 5)
            }
        }
    }
}

@Composable
private fun RoundsPage(
    modifier: Modifier, interval: Int, custom: String, advance: Int, active: Boolean, status: String,
    onCustomChange: (String) -> Unit, onPreset: (Int) -> Unit, onAdvance: (Int) -> Unit,
    onStart: () -> Unit, onStop: () -> Unit
) {
    var showAdvanced by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Rondes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (active) "●" else "○", color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(if (active) "Rappels activés" else "Rappels arrêtés", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(if (active) "Une alerte revient toutes les $interval minutes." else "Configure ton intervalle puis démarre les rappels.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (active) Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text("Intervalle entre les rondes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Sélection : $interval minutes", style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(45, 60, 90).forEach { value ->
                FilterChip(selected = interval == value, onClick = { onPreset(value) }, label = { Text("$value min") })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(120, 180).forEach { value ->
                FilterChip(selected = interval == value, onClick = { onPreset(value) }, label = { Text("$value min") })
            }
        }

        OutlinedButton(onClick = { showAdvanced = !showAdvanced }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showAdvanced) "Masquer les réglages avancés" else "Intervalle personnalisé et avertissement")
        }

        if (showAdvanced) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Intervalle personnalisé", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = custom,
                        onValueChange = onCustomChange,
                        label = { Text("Minutes (1 à 1 440)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Avertissement avant la ronde", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 15).forEach { value ->
                            FilterChip(
                                selected = advance == value,
                                onClick = { onAdvance(value) },
                                label = { Text(if (value == 0) "À l'heure" else "$value min") }
                            )
                        }
                    }
                }
            }
        }

        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (active) "Redémarrer les rappels" else "Démarrer les rappels")
        }
        OutlinedButton(onClick = onStop, enabled = active, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Arrêter les rappels")
        }
        Text(
            "Les alertes dépendent des autorisations et de la gestion de batterie HyperOS. Respecte toujours les consignes du site.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NotesPage(
    modifier: Modifier,
    notes: List<QuickNote>,
    noteText: String,
    search: String,
    onSearchChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDictate: () -> Unit,
    onRead: () -> Unit,
    onShare: () -> Unit,
    onDelete: (QuickNote) -> Unit
) {
    val filtered = if (search.isBlank()) notes else notes.filter {
        it.text.contains(search, ignoreCase = true) ||
            formatDate(it.eventAt).contains(search, ignoreCase = true)
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Notes de service", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Ton carnet de travail local. Chaque note garde l'heure des faits et l'heure de saisie.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Nouvelle observation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = noteText,
                    onValueChange = onTextChange,
                    label = { Text("Décrire les faits") },
                    placeholder = { Text("Lieu, heure, tenue, faits observés…") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onDictate, modifier = Modifier.weight(1f)) { Text("Dicter") }
                    OutlinedButton(
                        onClick = onSave,
                        enabled = noteText.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Enregistrer") }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            label = { Text("Rechercher dans les notes") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRead, enabled = notes.isNotEmpty(), modifier = Modifier.weight(1f)) {
                Text("Lire")
            }
            OutlinedButton(onClick = onShare, enabled = notes.isNotEmpty(), modifier = Modifier.weight(1f)) {
                Text("Exporter")
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Enregistrées", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} / ${notes.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (filtered.isEmpty()) {
            Text(
                if (notes.isEmpty()) "Aucune note pour le moment." else "Aucun résultat pour cette recherche.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        filtered.forEach { note ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Faits : ${formatDate(note.eventAt)}" + if (note.eventTimeExplicit) " · heure dictée" else " · heure automatique",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Saisie : ${formatDate(note.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(note.text, style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { onDelete(note) }) { Text("Supprimer cette note") }
                }
            }
        }
        Text(
            "Ce carnet ne remplace pas la main courante officielle ni le PDA de ton entreprise.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ToolsPage(
    modifier: Modifier,
    status: String,
    contacts: List<WorkContact>,
    contactName: String,
    contactPhone: String,
    personalContacts: List<PersonalContact>,
    phoneBookContacts: List<PhoneBookContact>,
    phoneContactsAccessGranted: Boolean,
    personalContactName: String,
    personalContactPhone: String,
    dialNumber: String,
    assistantEnabled: Boolean,
    dialerEnabled: Boolean,
    wakeWordEnabled: Boolean,
    wakeModelReady: Boolean,
    modelDownloading: Boolean,
    onContactNameChange: (String) -> Unit,
    onContactPhoneChange: (String) -> Unit,
    onAddContact: () -> Unit,
    onCallContact: (WorkContact) -> Unit,
    onDeleteContact: (WorkContact) -> Unit,
    onPersonalNameChange: (String) -> Unit,
    onPersonalPhoneChange: (String) -> Unit,
    onAddPersonalContact: () -> Unit,
    onCallPersonalContact: (PersonalContact) -> Unit,
    onDeletePersonalContact: (PersonalContact) -> Unit,
    onOpenPhoneContacts: () -> Unit,
    onRequestPhoneContacts: () -> Unit,
    onCallPhoneBookContact: (PhoneBookContact) -> Unit,
    onDialNumberChange: (String) -> Unit,
    onDialDigit: (String) -> Unit,
    onClearDialNumber: () -> Unit,
    onCallNumber: () -> Unit,
    onDial: (String) -> Unit,
    onShareLocation: () -> Unit,
    onSetAssistant: () -> Unit,
    onSetDefaultDialer: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onDownloadModel: () -> Unit
) {
    var showKeypad by remember { mutableStateOf(false) }
    var phoneBookSearch by remember { mutableStateOf("") }
    val filteredPhoneBookContacts = remember(phoneBookContacts, phoneBookSearch) {
        val query = phoneBookSearch.trim()
        if (query.isBlank()) phoneBookContacts else phoneBookContacts.filter {
            it.name.contains(query, ignoreCase = true) || it.phone.contains(query)
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Paramètres", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Text(status, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Contacts professionnels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("PC, chef de poste et collègues. Appel vocal après confirmation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = contactName, onValueChange = onContactNameChange, label = { Text("Nom du contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPhone, onValueChange = onContactPhoneChange, label = { Text("Numéro professionnel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = onAddContact, enabled = contactName.isNotBlank() && contactPhone.filter(Char::isDigit).length >= 3, modifier = Modifier.fillMaxWidth()) {
                    Text("Ajouter un contact professionnel")
                }
                if (contacts.isEmpty()) Text("Aucun contact professionnel.", style = MaterialTheme.typography.bodySmall)
                contacts.forEach { contact ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(contact.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(contact.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onCallContact(contact) }) { Text("Appeler") }
                        TextButton(onClick = { onDeleteContact(contact) }) { Text("Retirer") }
                    }
                    HorizontalDivider()
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Contacts personnels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("${personalContacts.size}/10", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Tes dix favoris personnels maximum sont séparés du répertoire professionnel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (personalContacts.size < 10) {
                    OutlinedTextField(value = personalContactName, onValueChange = onPersonalNameChange, label = { Text("Nom (ex. famille)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = personalContactPhone, onValueChange = onPersonalPhoneChange, label = { Text("Numéro personnel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = onAddPersonalContact, enabled = personalContactName.isNotBlank() && personalContactPhone.filter(Char::isDigit).length >= 3, modifier = Modifier.fillMaxWidth()) {
                        Text("Ajouter parmi mes 10 favoris")
                    }
                } else {
                    Text("Les dix emplacements sont occupés. Retire un favori pour le remplacer.", style = MaterialTheme.typography.bodySmall)
                }
                if (personalContacts.isEmpty()) Text("Aucun favori personnel enregistré.", style = MaterialTheme.typography.bodySmall)
                personalContacts.forEach { contact ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(contact.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(contact.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onCallPersonalContact(contact) }) { Text("Appeler") }
                        TextButton(onClick = { onDeletePersonalContact(contact) }) { Text("Retirer") }
                    }
                    HorizontalDivider()
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Répertoire complet du téléphone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (phoneContactsAccessGranted) {
                        "${phoneBookContacts.size} contacts avec numéro sont accessibles à Senshin pour les appels vocaux."
                    } else {
                        "Autorise l'accès à tes contacts pour que Senshin retrouve aussi ta famille et les numéros enregistrés dans le téléphone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onRequestPhoneContacts, modifier = Modifier.fillMaxWidth()) {
                    Text(if (phoneContactsAccessGranted) "Actualiser le répertoire" else "Autoriser l'accès à tous mes contacts")
                }
                if (phoneContactsAccessGranted) {
                    OutlinedTextField(
                        value = phoneBookSearch,
                        onValueChange = { phoneBookSearch = it },
                        label = { Text("Rechercher un nom ou un numéro") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${filteredPhoneBookContacts.size} contact(s) affiché(s) sur ${phoneBookContacts.size}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (filteredPhoneBookContacts.isEmpty()) {
                        Text(
                            if (phoneBookSearch.isBlank()) "Aucun contact avec numéro n'a été trouvé dans le répertoire."
                            else "Aucun contact ne correspond à cette recherche.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredPhoneBookContacts.forEach { contact ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(contact.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(contact.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onCallPhoneBookContact(contact) }) { Text("Appeler") }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = onOpenPhoneContacts, modifier = Modifier.fillMaxWidth()) {
            Text("Ouvrir l'application Contacts habituelle")
        }
        Text(
            "Senshin retrouve tes contacts, puis ouvre ton application Téléphone habituelle. Senshinia ne remplace pas ton application d'appel.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Téléphone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Composer un numéro ou appeler un contact du répertoire système.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { showKeypad = !showKeypad }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showKeypad) "Masquer le pavé numérique" else "Ouvrir le pavé numérique")
                }
                if (showKeypad) {
                    OutlinedTextField(value = dialNumber, onValueChange = onDialNumberChange, label = { Text("Numéro à appeler") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("+", "0", "⌫")).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { key ->
                                OutlinedButton(
                                    onClick = { if (key == "⌫") onClearDialNumber() else onDialDigit(key) },
                                    modifier = Modifier.weight(1f)
                                ) { Text(key, style = MaterialTheme.typography.titleLarge) }
                            }
                        }
                    }
                    Button(onClick = onCallNumber, enabled = dialNumber.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Appeler") }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Téléphone Senshinia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (dialerEnabled) "Senshinia est l'application Téléphone par défaut. Les appels peuvent s'ouvrir dans l'interface Senshin."
                    else "Pour recevoir et gérer les appels dans Senshin, définis Senshinia comme application Téléphone par défaut.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onSetDefaultDialer, modifier = Modifier.fillMaxWidth()) {
                    Text(if (dialerEnabled) "Gérer l'application Téléphone par défaut" else "Définir Senshinia comme application Téléphone")
                }
                Text("L'accès aux appels nécessite aussi l'autorisation Téléphone. Android te la demandera au premier appel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Numéros d'urgence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Senshinia demande une confirmation vocale avant de lancer un appel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onDial("17") }, modifier = Modifier.weight(1f)) { Text("Police · 17") }
                    OutlinedButton(onClick = { onDial("112") }, modifier = Modifier.weight(1f)) { Text("Secours · 112") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onDial("18") }, modifier = Modifier.weight(1f)) { Text("Pompiers · 18") }
                    OutlinedButton(onClick = { onDial("15") }, modifier = Modifier.weight(1f)) { Text("SAMU · 15") }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mode réveil « Senshinia »", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        wakeWordEnabled -> "Le détecteur vocal local est activé. Une notification reste visible pendant l'écoute."
                        !wakeModelReady -> "Télécharge d'abord le modèle français (environ 41 Mo, une seule fois)."
                        !assistantEnabled -> "Le rôle Assistant Android est nécessaire pour maintenir l'écoute en arrière-plan."
                        else -> "Le modèle est prêt. Active le mode réveil pour dire « Senshinia » écran verrouillé."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!wakeModelReady) {
                    Button(onClick = onDownloadModel, enabled = !modelDownloading, modifier = Modifier.fillMaxWidth()) {
                        Text(if (modelDownloading) "Téléchargement en cours…" else "Télécharger le modèle français")
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Écoute locale", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text("Désactivable à tout moment", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = wakeWordEnabled, onCheckedChange = onToggleWakeWord, enabled = wakeModelReady && assistantEnabled)
                }
                OutlinedButton(onClick = onSetAssistant, modifier = Modifier.fillMaxWidth()) {
                    Text(if (assistantEnabled) "Assistant Android activé" else "Définir Senshinia comme assistant Android")
                }
                Text(
                    "Sur POCO/HyperOS, le geste documenté est un appui maintenu environ 0,5 seconde : Paramètres > Paramètres supplémentaires > Raccourcis gestuels > Lancer l'assistant numérique > activer « Appuyer et maintenir le bouton Marche/Arrêt ». Le double appui n'est pas le raccourci Assistant standard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Application Téléphone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Senshin n'a pas besoin d'être ton application Téléphone par défaut. Après ta confirmation vocale, le numéro est envoyé à une application Téléphone externe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(onClick = onShareLocation, modifier = Modifier.fillMaxWidth()) {
            Text("Partager volontairement ma position")
        }
        OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
            Text("Ouvrir les réglages Android de Senshinia")
        }
        Text(
            "Les notes et contacts restent chiffrés sur le téléphone. Les appels et commandes vocales doivent être vérifiés sur l'appareil avant utilisation en service.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun openChatGpt(context: Context): Boolean {
    return try {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        true
    } catch (_: Exception) { false }
}

private fun sharePromptToChatGPT(context: Context, prompt: String): Boolean {
    return try {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, prompt)
            setPackage("com.openai.chatgpt")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(send)
        true
    } catch (_: Exception) {
        openChatGpt(context)
    }
}

private fun shareNotes(context: Context, notes: List<QuickNote>) {
    if (notes.isEmpty()) return
    val exportText = buildString {
        append("NOTES DE SERVICE — SENSHIN IA\n")
        append("Export du ${formatDate(System.currentTimeMillis())}\n")
        append("Relevé de travail local. Ce document ne remplace pas la main courante officielle.\n\n")
        notes.sortedByDescending { it.createdAt }.forEach { note ->
            append("Fait observé : ${formatDate(note.eventAt)}")
            if (note.eventTimeExplicit) append(" (heure indiquée oralement)")
            append("\nSaisie dans Senshin : ${formatDate(note.createdAt)}\n")
            append(note.text.trim())
            append("\n\n")
        }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Notes de service Senshin IA")
        putExtra(Intent.EXTRA_TEXT, exportText)
    }
    try { context.startActivity(Intent.createChooser(send, "Récupérer mes notes")) }
    catch (_: Exception) { }
}

internal fun openDialer(context: Context, number: String) {
    if (number.isBlank()) return
    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        // Never send the call back to Senshinia itself. Prefer the handset's actual
        // phone app; when Senshinia currently owns ROLE_DIALER, offer external dialers.
        val externalHandlers = context.packageManager
            .queryIntentActivities(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }

        when {
            externalHandlers.isEmpty() -> context.startActivity(dialIntent)
            externalHandlers.size == 1 -> {
                val handler = externalHandlers.first().activityInfo
                dialIntent.setClassName(handler.packageName, handler.name)
                context.startActivity(dialIntent)
            }
            else -> {
                val first = externalHandlers.first().activityInfo
                val primary = Intent(dialIntent).setClassName(first.packageName, first.name)
                val alternatives = externalHandlers.drop(1).map { resolve ->
                    Intent(dialIntent).setClassName(resolve.activityInfo.packageName, resolve.activityInfo.name)
                }.toTypedArray()
                val chooser = Intent.createChooser(primary, "Choisir ton application Téléphone")
                    .putExtra(Intent.EXTRA_INITIAL_INTENTS, alternatives)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    } catch (error: Exception) {
        android.util.Log.e("SenshinPhone", "Impossible d'ouvrir une application Téléphone externe.", error)
    }
}

private fun sharePosition(context: Context, onStatus: (String) -> Unit) {
    try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                onStatus("Active la localisation du téléphone pour obtenir ta position.")
                return
            }
            manager.getCurrentLocation(provider, null, context.mainExecutor) { location ->
                if (location != null) sendPosition(context, location, onStatus)
                else onStatus("Position indisponible pour le moment. Réessaie dehors.")
            }
        } else {
            val location = manager.getProviders(true).mapNotNull { name ->
                try { manager.getLastKnownLocation(name) } catch (_: SecurityException) { null }
            }.maxByOrNull { it.time }
            if (location != null) sendPosition(context, location, onStatus)
            else onStatus("Position indisponible sur cette version Android.")
        }
    } catch (_: SecurityException) { onStatus("L'autorisation de localisation est nécessaire.") }
    catch (_: Exception) { onStatus("Impossible de récupérer la position.") }
}

private fun sendPosition(context: Context, location: Location, onStatus: (String) -> Unit) {
    val mapUrl = "https://maps.google.com/?q=" + location.latitude + "," + location.longitude
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Ma position : " + mapUrl)
    }
    try {
        context.startActivity(Intent.createChooser(send, "Partager ma position"))
        onStatus("Position prête à être partagée. Choisis toi-même le destinataire.")
    } catch (_: Exception) { onStatus("Impossible d'ouvrir le partage de position.") }
}

private fun speechIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fr-FR")
    // Do not force the smaller offline model: allow the handset's best available French engine.
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 7)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
    putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle clairement à Senshin")
}

private fun getLocalVaultKey(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(NOTES_KEY_ALIAS, null) as? SecretKey)?.let { return it }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(
        KeyGenParameterSpec.Builder(
            NOTES_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
    )
    return generator.generateKey()
}

private fun encryptLocalValue(raw: String): String? = try {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, getLocalVaultKey())
    val encrypted = cipher.doFinal(raw.toByteArray(Charsets.UTF_8))
    Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
} catch (_: Exception) { null }

private fun decryptLocalValue(payload: String): String? = try {
    val bytes = Base64.decode(payload, Base64.NO_WRAP)
    if (bytes.size <= 12) {
        null
    } else {
        val iv = bytes.copyOfRange(0, 12)
        val body = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getLocalVaultKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    }
} catch (_: Exception) { null }

private fun loadNotes(context: Context): List<QuickNote> {
    val secure = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
    val encrypted = secure.getString(SECURE_NOTES, null)
    val legacy = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NOTES, null)
    val raw = when {
        encrypted != null -> decryptLocalValue(encrypted) ?: return emptyList()
        else -> legacy ?: "[]"
    }
    return try {
        val array = JSONArray(raw)
        val loaded = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val created = item.getLong("createdAt")
            QuickNote(
                item.getLong("id"),
                created,
                item.getString("text"),
                item.optLong("eventAt", created),
                item.optBoolean("eventTimeExplicit", false)
            )
        }.sortedByDescending { it.createdAt }
        if (encrypted == null && legacy != null && loaded.isNotEmpty()) persistNotes(context, loaded)
        loaded
    } catch (_: Exception) { emptyList() }
}

private fun persistNotes(context: Context, notes: List<QuickNote>): Boolean {
    val array = JSONArray()
    notes.forEach { note ->
        array.put(
            JSONObject()
                .put("id", note.id)
                .put("createdAt", note.createdAt)
                .put("eventAt", note.eventAt)
                .put("eventTimeExplicit", note.eventTimeExplicit)
                .put("text", note.text)
        )
    }
    val encrypted = encryptLocalValue(array.toString()) ?: return false
    context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(SECURE_NOTES, encrypted).apply()
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_NOTES).apply()
    return true
}

private fun loadWorkContacts(context: Context): List<WorkContact> {
    val secure = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
    val encrypted = secure.getString(SECURE_CONTACTS, null)
    if (encrypted != null) {
        val raw = decryptLocalValue(encrypted) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                WorkContact(item.getLong("id"), item.getString("name"), item.getString("phone"))
            }
        } catch (_: Exception) { emptyList() }
    }
    val legacyPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val legacyName = legacyPrefs.getString("trust_contact_name", "").orEmpty().trim()
    val legacyPhone = legacyPrefs.getString("trust_contact_phone", "").orEmpty().trim()
    if (legacyName.isBlank() || legacyPhone.isBlank()) return emptyList()
    val migrated = listOf(WorkContact(System.currentTimeMillis(), legacyName, legacyPhone))
    if (persistWorkContacts(context, migrated)) {
        legacyPrefs.edit().remove("trust_contact_name").remove("trust_contact_phone").apply()
    }
    return migrated
}

private fun persistWorkContacts(context: Context, contacts: List<WorkContact>): Boolean {
    val array = JSONArray()
    contacts.forEach { contact ->
        array.put(JSONObject().put("id", contact.id).put("name", contact.name).put("phone", contact.phone))
    }
    val encrypted = encryptLocalValue(array.toString()) ?: return false
    context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(SECURE_CONTACTS, encrypted).apply()
    return true
}

private fun loadPersonalContacts(context: Context): List<PersonalContact> {
    val secure = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
    val encrypted = secure.getString(SECURE_PERSONAL_CONTACTS, null) ?: return emptyList()
    val raw = decryptLocalValue(encrypted) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            PersonalContact(item.getLong("id"), item.getString("name"), item.getString("phone"))
        }.take(10)
    } catch (_: Exception) { emptyList() }
}

private fun persistPersonalContacts(context: Context, contacts: List<PersonalContact>): Boolean {
    if (contacts.size > 10) return false
    val array = JSONArray()
    contacts.forEach { contact ->
        array.put(JSONObject().put("id", contact.id).put("name", contact.name).put("phone", contact.phone))
    }
    val encrypted = encryptLocalValue(array.toString()) ?: return false
    context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(SECURE_PERSONAL_CONTACTS, encrypted).apply()
    return true
}

private fun loadPhoneBookContacts(context: Context): List<PhoneBookContact> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    return try {
        val contacts = mutableListOf<PhoneBookContact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)?.trim().orEmpty()
                val number = cursor.getString(numberColumn)?.trim().orEmpty()
                if (name.isNotBlank() && number.filter(Char::isDigit).length >= 3) {
                    contacts += PhoneBookContact(id, name, number)
                }
            }
        }
        contacts.distinctBy { "${it.id}:${it.phone.filter(Char::isDigit)}" }
    } catch (error: Exception) {
        android.util.Log.e("SenshinPhone", "Lecture du répertoire Android impossible.", error)
        emptyList()
    }
}

private fun chooseBestVoiceCandidate(candidates: List<String>): String {
    if (candidates.isEmpty()) return ""
    val actionWords = listOf(
        "appelle", "appeler", "police", "gendarmes", "gendarmerie", "forces de l'ordre",
        "ronde", "rondes", "rappel", "rappelle", "minutes", "heure", "note",
        "main courante", "bonjour", "salut", "bonsoir", "quelle heure", "quelle date",
        "prochaine", "décale", "decale", "préviens", "previens", "ouvre", "arrête",
        "arrete", "démarre", "demarre", "prépare l'ia", "prepare l'ia"
    )
    return candidates.firstOrNull { candidate ->
        val normalized = normalizeContactName(candidate)
        actionWords.any { normalized.contains(normalizeContactName(it)) }
    } ?: candidates.first()
}

private fun parseFrenchNumberWords(raw: String): Int? {
    val value = normalizeContactName(raw)
    val direct = mapOf(
        "zero" to 0, "un" to 1, "une" to 1, "deux" to 2, "trois" to 3,
        "quatre" to 4, "cinq" to 5, "six" to 6, "sept" to 7, "huit" to 8,
        "neuf" to 9, "dix" to 10, "onze" to 11, "douze" to 12, "treize" to 13,
        "quatorze" to 14, "quinze" to 15, "seize" to 16, "dix sept" to 17,
        "dix huit" to 18, "dix neuf" to 19, "vingt" to 20, "trente" to 30,
        "quarante" to 40, "cinquante" to 50, "soixante" to 60
    )
    direct[value]?.let { return it }
    val parts = value.split(" ").filter { it.isNotBlank() }
    if (parts.size == 2) {
        val tens = direct[parts[0]] ?: return null
        val unit = direct[parts[1]] ?: return null
        if (tens in 20..60 && unit in 1..9) return tens + unit
        if (tens == 60 && unit in 10..19) return 60 + unit
    }
    if (value == "soixante dix") return 70
    if (value == "quatre vingt") return 80
    if (value == "quatre vingt dix") return 90
    return null
}

private fun extractDurationMinutes(command: String): Int? {
    val unit = Regex("""\b(minutes?|mins?|min|mn|heures?|h)\b""").find(command) ?: return null
    val beforeUnit = command.substring(0, unit.range.first).trim()
    val numeric = Regex("""(\d{1,4})\s*$""").find(beforeUnit)
    val rawNumber = if (numeric != null) {
        numeric.groupValues[1].toIntOrNull()
    } else {
        val tokens = beforeUnit.split(Regex("""[\s-]+""")).filter { it.isNotBlank() }
        (minOf(3, tokens.size) downTo 1).asSequence()
            .mapNotNull { count -> parseFrenchNumberWords(tokens.takeLast(count).joinToString(" ")) }
            .firstOrNull()
    } ?: return null
    val multiplier = if (unit.value.startsWith("heure") || unit.value == "h") 60 else 1
    return (rawNumber * multiplier).takeIf { it in 1..1440 }
}

private const val KEY_ONE_SHOT_TEXT = "one_shot_reminder_text"
private const val KEY_ONE_SHOT_AT = "one_shot_reminder_at"
private const val ONE_SHOT_REQUEST_CODE = 2
private const val ONE_SHOT_CHANNEL_ID = "senshin_one_shot"

private fun scheduleOneShotReminder(context: Context, minutes: Int, message: String) {
    val triggerAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes.toLong())
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putLong(KEY_ONE_SHOT_AT, triggerAt)
        .putString(KEY_ONE_SHOT_TEXT, message)
        .apply()
    scheduleOneShotAt(context, triggerAt)
}

private fun scheduleOneShotAt(context: Context, triggerAt: Long) {
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pending = PendingIntent.getBroadcast(
        context,
        ONE_SHOT_REQUEST_CODE,
        Intent(context, OneShotReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    } else {
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
}

private fun restoreOneShotReminder(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val triggerAt = prefs.getLong(KEY_ONE_SHOT_AT, 0L)
    if (triggerAt > System.currentTimeMillis()) {
        scheduleOneShotAt(context, triggerAt)
    } else if (triggerAt != 0L) {
        prefs.edit().remove(KEY_ONE_SHOT_AT).remove(KEY_ONE_SHOT_TEXT).apply()
    }
}

class OneShotReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val message = prefs.getString(KEY_ONE_SHOT_TEXT, "Ton rappel Senshin").orEmpty()
        prefs.edit().remove(KEY_ONE_SHOT_AT).remove(KEY_ONE_SHOT_TEXT).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(ONE_SHOT_CHANNEL_ID, "Rappels personnels Senshin", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val openApp = PendingIntent.getActivity(
            context, ONE_SHOT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ONE_SHOT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Senshinia — rappel")
            .setContentText(message.ifBlank { "Ton rappel est arrivé." })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        if (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            context.getSystemService(NotificationManager::class.java).notify(1002, notification)
        }
    }
}

private fun normalizeContactName(value: String): String {
    val decomposed = java.text.Normalizer.normalize(value.lowercase(Locale.FRANCE), java.text.Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}

private fun contactNameMatches(requestedName: String, storedName: String): Boolean {
    val requested = normalizeContactName(requestedName)
    val stored = normalizeContactName(storedName)
    if (requested.isBlank() || stored.isBlank()) return false
    if (requested == stored || requested.contains(stored) || stored.contains(requested)) return true
    val requestedWords = requested.split(" ").filter { it.length >= 3 }
    val storedWords = stored.split(" ").filter { it.length >= 3 }
    return requestedWords.isNotEmpty() && requestedWords.any { it in storedWords }
}

private fun openPhoneContacts(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (_: Exception) { false }
    }
}

private fun formatDate(timestamp: Long) = SimpleDateFormat("dd/MM/yyyy à HH:mm:ss", Locale.FRANCE).format(Date(timestamp))

private fun scheduleFirstRound(context: Context, interval: Int, advance: Int) {
    val target = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(interval.toLong())
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_NEXT_TARGET, target).apply()
    scheduleAt(context, target - TimeUnit.MINUTES.toMillis(advance.toLong()))
}

private fun scheduleNextRound(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_ACTIVE, false)) return
    val interval = prefs.getInt(KEY_INTERVAL, 90)
    val advance = prefs.getInt(KEY_ADVANCE, 5)
    val step = TimeUnit.MINUTES.toMillis(interval.toLong())
    var target = prefs.getLong(KEY_NEXT_TARGET, System.currentTimeMillis()) + step
    while (target - TimeUnit.MINUTES.toMillis(advance.toLong()) <= System.currentTimeMillis()) target += step
    prefs.edit().putLong(KEY_NEXT_TARGET, target).apply()
    scheduleAt(context, target - TimeUnit.MINUTES.toMillis(advance.toLong()))
}

private fun scheduleAt(context: Context, triggerAt: Long) {
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pending = PendingIntent.getBroadcast(context, 1, Intent(context, RoundAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    } else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
}

private fun restoreRoundAlarm(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_ACTIVE, false)) return
    val interval = prefs.getInt(KEY_INTERVAL, 90)
    val advance = prefs.getInt(KEY_ADVANCE, 5)
    val step = TimeUnit.MINUTES.toMillis(interval.toLong())
    val now = System.currentTimeMillis()
    var target = prefs.getLong(KEY_NEXT_TARGET, 0L)
    if (target <= now) {
        target = if (target == 0L) now + step else target + step
        while (target - TimeUnit.MINUTES.toMillis(advance.toLong()) <= now) target += step
        prefs.edit().putLong(KEY_NEXT_TARGET, target).apply()
    }
    scheduleAt(context, (target - TimeUnit.MINUTES.toMillis(advance.toLong())).coerceAtLeast(now + 1000))
}

private fun cancelAlarm(context: Context) {
    val pending = PendingIntent.getBroadcast(context, 1, Intent(context, RoundAlarmReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (pending != null) (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
}

private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL_ID, "Rappels de ronde", NotificationManager.IMPORTANCE_HIGH))
    }
}

class RoundAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        createNotificationChannel(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val advance = prefs.getInt(KEY_ADVANCE, 5)
        val message = if (advance == 0) "C'est l'heure de ta ronde." else "Ta ronde est prévue dans $advance minutes."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Senshin IA — rappel de ronde")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            context.getSystemService(NotificationManager::class.java).notify(1001, notification)
        }
        scheduleNextRound(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            restoreRoundAlarm(context)
            restoreOneShotReminder(context)
        }
    }
}