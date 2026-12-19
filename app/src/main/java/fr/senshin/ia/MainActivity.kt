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
import android.app.role.RoleManager
import android.speech.RecognizerIntent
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

private const val CHANNEL_ID = "senshin_rounds"
private const val PREFS = "senshin_local_data"
private const val KEY_INTERVAL = "interval_minutes"
private const val KEY_ADVANCE = "advance_minutes"
private const val KEY_ACTIVE = "rounds_active"
private const val KEY_NEXT_TARGET = "next_round_target"
private const val KEY_NOTES = "quick_notes"
private var ttsLanguageReady = false

data class QuickNote(val id: Long, val createdAt: Long, val text: String)
private data class ChatMessage(val fromUser: Boolean, val text: String)
private enum class SenshinTab(val title: String, val symbol: String) {
    HOME("Accueil", "⌂"), ROUNDS("Rondes", "◷"), NOTES("Notes", "▤"), TOOLS("Outils", "⚙")
}

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_START_VOICE = "fr.senshin.ia.START_VOICE" }
    var voiceRequestToken by mutableIntStateOf(0)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) {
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
        if (intent.getBooleanExtra(EXTRA_START_VOICE, false)) {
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
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableStateOf(SenshinTab.HOME) }
    var interval by remember { mutableIntStateOf(prefs.getInt(KEY_INTERVAL, 90)) }
    var advance by remember { mutableIntStateOf(prefs.getInt(KEY_ADVANCE, 5)) }
    var active by remember { mutableStateOf(prefs.getBoolean(KEY_ACTIVE, false)) }
    var status by remember { mutableStateOf(if (active) "Rappels de ronde activés" else "Prêt") }
    var custom by remember(interval) { mutableStateOf(interval.toString()) }
    var noteText by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var pendingMicrophoneMode by remember { mutableStateOf("command") }
    var trustName by remember { mutableStateOf(prefs.getString("trust_contact_name", "") ?: "") }
    var trustPhone by remember { mutableStateOf(prefs.getString("trust_contact_phone", "") ?: "") }
    var numberToDial by remember { mutableStateOf<String?>(null) }
    val notes = remember { mutableStateListOf<QuickNote>().apply { addAll(loadNotes(context)) } }
    val chat = remember {
        mutableStateListOf(ChatMessage(false, "Bonjour. Je suis Senshin. Je peux gérer tes rondes, tes notes et quelques commandes vocales."))
    }
    val tts = remember {
        TextToSpeech(context) { state -> ttsLanguageReady = state == TextToSpeech.SUCCESS }
    }
    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown(); ttsLanguageReady = false }
    }
    LaunchedEffect(tts) { tts.language = Locale.FRANCE }
    fun speak(message: String) {
        if (ttsLanguageReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "senshin-reply")
    }
    fun saveNote(raw: String) {
        val cleaned = raw.trim()
            .removePrefix("note que ").removePrefix("Note que ")
            .removePrefix("note moi ").removePrefix("Note moi ").trim()
        if (cleaned.isBlank()) {
            status = "La note est vide."
            chat.add(ChatMessage(false, status))
            speak(status)
        } else {
            val now = System.currentTimeMillis()
            notes.add(0, QuickNote(now, now, cleaned))
            persistNotes(context, notes)
            noteText = ""
            status = "Note enregistrée."
            chat.add(ChatMessage(false, "Note enregistrée : $cleaned"))
            speak(status)
        }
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
    fun processMessage(raw: String) {
        val message = raw.trim()
        if (message.isBlank()) return
        chat.add(ChatMessage(true, message))
        val command = message.lowercase(Locale.FRANCE)
        when {
            command.startsWith("note que ") || command.startsWith("note ") || command.startsWith("garde en mémoire ") -> saveNote(message)
            command.contains("lis mes notes") || command.contains("relis mes notes") || command.contains("lire mes notes") -> {
                if (notes.isEmpty()) {
                    status = "Tu n'as pas encore de note."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                } else {
                    val latest = notes.take(5).joinToString(". ") { it.text }
                    status = "Lecture des dernières notes."
                    chat.add(ChatMessage(false, "Voici tes dernières notes : $latest"))
                    speak("Tes dernières notes : $latest")
                }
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
            command.contains("quelle heure") || command.contains("donne-moi l'heure") || command.contains("donne moi l'heure") -> {
                status = "Il est ${SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())}."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            command.contains("démarre les rondes") || command.contains("demarre les rondes") || command.contains("active les rondes") || command.contains("démarre les rappels") -> startRounds()
            command.contains("arrête les rondes") || command.contains("arrete les rondes") || command.contains("arrête les rappels") -> stopRounds()
            command.contains("ouvre chatgpt") || command.contains("ouvre chat gpt") || command.contains("lance chatgpt") -> {
                status = "J'ouvre ChatGPT."
                chat.add(ChatMessage(false, status))
                speak(status)
                openChatGpt(context)
            }
            else -> {
                val answer = "Je peux exécuter mes commandes locales, mais je n'ai pas encore de moteur de conversation IA intégré. Je transmets ta demande à ChatGPT."
                status = "Ouverture de ChatGPT."
                chat.add(ChatMessage(false, answer))
                speak("Je transmets ta demande à ChatGPT.")
                sharePromptToChatGPT(context, message)
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                if (pendingMicrophoneMode == "note") saveNote(spoken) else processMessage(spoken)
            } else {
                status = "Je n'ai pas compris. Réessaie en parlant distinctement."
            }
        } else {
            status = "Écoute terminée. Appuie sur le micro pour recommencer."
        }
    }
    val assistantRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java) else null
        status = if (roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) {
            "Senshin est maintenant sélectionné comme assistant Android."
        } else {
            "Android n'a pas confirmé le choix. Vérifie Assistant numérique dans les paramètres."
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
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                voiceLauncher.launch(speechIntent())
                status = "J'écoute…"
            } catch (_: Exception) {
                status = "Le service de reconnaissance vocale Android n'est pas disponible."
            }
        } else {
            status = "Autorisation du microphone refusée. Active-la dans les réglages de l'application."
        }
    }
    fun startListening(mode: String = "command") {
        pendingMicrophoneMode = mode
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            try {
                voiceLauncher.launch(speechIntent())
                status = "J'écoute…"
            } catch (_: Exception) {
                status = "Aucun service vocal disponible. Vérifie la saisie vocale Google dans Android."
            }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(voiceRequestToken) {
        if (voiceRequestToken > 0) {
            kotlinx.coroutines.delay(250)
            startListening("command")
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) sharePosition(context) { status = it }
        else status = "Autorisation de localisation refusée."
    }

    if (numberToDial != null) {
        AlertDialog(
            onDismissRequest = { numberToDial = null },
            title = { Text("Confirmer l'appel") },
            text = { Text("Senshin va ouvrir le composeur avec le numéro $numberToDial. L'appel ne sera pas lancé automatiquement.") },
            confirmButton = {
                TextButton(onClick = {
                    val number = numberToDial.orEmpty()
                    numberToDial = null
                    openDialer(context, number)
                }) { Text("Ouvrir le composeur") }
            },
            dismissButton = { TextButton(onClick = { numberToDial = null }) { Text("Annuler") } }
        )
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
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                SenshinTab.HOME -> HomePage(
                    modifier = Modifier.padding(innerPadding),
                    chat = chat,
                    chatInput = chatInput,
                    onChatInputChange = { chatInput = it },
                    onSend = { val value = chatInput; chatInput = ""; processMessage(value) },
                    onSpeak = { startListening("command") },
                    status = status,
                    onRounds = { selectedTab = SenshinTab.ROUNDS },
                    onNotes = { selectedTab = SenshinTab.NOTES }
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
                    modifier = Modifier.padding(innerPadding), notes = notes, noteText = noteText,
                    onTextChange = { noteText = it }, onSave = { saveNote(noteText) },
                    onDictate = { startListening("note") }, onRead = {
                        if (notes.isEmpty()) status = "Tu n'as pas encore de note."
                        else speak("Tes dernières notes : " + notes.take(5).joinToString(". ") { it.text })
                    }, onDelete = { note -> notes.remove(note); persistNotes(context, notes); status = "Note supprimée." }
                )
                SenshinTab.TOOLS -> ToolsPage(
                    modifier = Modifier.padding(innerPadding),
                    status = status,
                    trustName = trustName, trustPhone = trustPhone,
                    onNameChange = { trustName = it }, onPhoneChange = { trustPhone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                    onSaveContact = {
                        prefs.edit().putString("trust_contact_name", trustName.trim()).putString("trust_contact_phone", trustPhone.trim()).apply()
                        status = "Contact enregistré sur le téléphone."
                    },
                    onCallContact = { numberToDial = trustPhone.trim() },
                    onDial = { numberToDial = it },
                    onShareLocation = {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) sharePosition(context) { status = it }
                        else locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    onSetAssistant = {
                        try {
                            val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java) else null
                            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                                assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
                            } else {
                                openAssistantSettings()
                            }
                        } catch (_: Exception) {
                            openAssistantSettings()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun HomePage(
    modifier: Modifier,
    chat: List<ChatMessage>,
    chatInput: String,
    onChatInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSpeak: () -> Unit,
    status: String,
    onRounds: () -> Unit,
    onNotes: () -> Unit
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("SENSHIN IA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Ton assistant de service", style = MaterialTheme.typography.bodyLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Assistant prêt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text("Conversation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        chat.takeLast(8).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                Surface(
                    color = if (line.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Text(line.text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Button(
            onClick = onSpeak,
            modifier = Modifier.fillMaxWidth().height(66.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Text("🎙  Parler à Senshin", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
        Text("Appuie une fois, parle, puis valide la dictée Android.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = chatInput, onValueChange = onChatInputChange,
            label = { Text("Écrire à Senshin…") },
            modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 4
        )
        Button(onClick = onSend, enabled = chatInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Envoyer") }
        HorizontalDivider()
        Text("Accès rapide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRounds, modifier = Modifier.weight(1f)) { Text("◷  Mes rondes") }
            OutlinedButton(onClick = onNotes, modifier = Modifier.weight(1f)) { Text("▤  Mes notes") }
        }
        Text(
            "Les commandes locales fonctionnent sans abonnement. Pour une conversation libre avec une IA, Senshin transmet la demande à ChatGPT : aucun moteur IA payant n'est intégré dans l'application.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun RoundsPage(
    modifier: Modifier, interval: Int, custom: String, advance: Int, active: Boolean, status: String,
    onCustomChange: (String) -> Unit, onPreset: (Int) -> Unit, onAdvance: (Int) -> Unit,
    onStart: () -> Unit, onStop: () -> Unit
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Rondes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Configure tes rappels de ronde indépendamment de la conversation.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (active) "Rappels actifs" else "Rappels désactivés", style = MaterialTheme.typography.titleMedium)
                Text(status)
            }
        }
        Text("Intervalle", style = MaterialTheme.typography.titleLarge)
        Text("Intervalle sélectionné : $interval minutes")
        OutlinedTextField(value = custom, onValueChange = onCustomChange, label = { Text("Minutes personnalisées") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(45, 60, 90).forEach { value -> FilterChip(selected = interval == value, onClick = { onPreset(value) }, label = { Text("$value min") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(120, 180).forEach { value -> FilterChip(selected = interval == value, onClick = { onPreset(value) }, label = { Text("$value min") }) }
        }
        HorizontalDivider()
        Text("Avertissement avant la ronde", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 5, 10, 15).forEach { value ->
                FilterChip(selected = advance == value, onClick = { onAdvance(value) }, label = { Text(if (value == 0) "À l'heure" else "$value min") })
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Démarrer les rappels") }
        OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Arrêter les rappels") }
        Text("Les notifications peuvent être retardées par l'économie de batterie. Vérifie toujours les consignes de ton site.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NotesPage(
    modifier: Modifier, notes: List<QuickNote>, noteText: String,
    onTextChange: (String) -> Unit, onSave: () -> Unit, onDictate: () -> Unit,
    onRead: () -> Unit, onDelete: (QuickNote) -> Unit
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Notes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Tes notes restent enregistrées localement sur ce téléphone. Elles ne constituent pas une main courante officielle.")
        OutlinedTextField(value = noteText, onValueChange = onTextChange, label = { Text("Information à garder") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Button(onClick = onSave, enabled = noteText.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Enregistrer la note") }
        OutlinedButton(onClick = onDictate, modifier = Modifier.fillMaxWidth()) { Text("🎙  Dicter une note") }
        OutlinedButton(onClick = onRead, enabled = notes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Lire mes dernières notes à voix haute") }
        HorizontalDivider()
        Text("Notes enregistrées (${notes.size})", style = MaterialTheme.typography.titleLarge)
        if (notes.isEmpty()) Text("Aucune note pour le moment.")
        notes.forEach { note ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatDate(note.createdAt), style = MaterialTheme.typography.labelMedium)
                    Text(note.text, style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { onDelete(note) }) { Text("Supprimer") }
                }
            }
        }
    }
}

@Composable
private fun ToolsPage(
    modifier: Modifier, status: String, trustName: String, trustPhone: String,
    onNameChange: (String) -> Unit, onPhoneChange: (String) -> Unit,
    onSaveContact: () -> Unit, onCallContact: () -> Unit, onDial: (String) -> Unit,
    onShareLocation: () -> Unit, onSetAssistant: () -> Unit
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Outils", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) { Text(status, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium) }
        Text("Urgence", style = MaterialTheme.typography.titleLarge)
        Text("Chaque bouton demande confirmation puis ouvre le composeur. Aucun appel n'est lancé automatiquement.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onDial("112") }, modifier = Modifier.weight(1f)) { Text("112") }
            OutlinedButton(onClick = { onDial("17") }, modifier = Modifier.weight(1f)) { Text("Police 17") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onDial("18") }, modifier = Modifier.weight(1f)) { Text("Pompiers 18") }
            OutlinedButton(onClick = { onDial("15") }, modifier = Modifier.weight(1f)) { Text("SAMU 15") }
        }
        HorizontalDivider()
        Text("Contact de confiance", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(value = trustName, onValueChange = onNameChange, label = { Text("Nom du contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = trustPhone, onValueChange = onPhoneChange, label = { Text("Numéro de téléphone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = onSaveContact, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le contact") }
        OutlinedButton(onClick = onCallContact, enabled = trustPhone.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (trustName.isBlank()) "Appeler le contact enregistré" else "Appeler $trustName")
        }
        OutlinedButton(onClick = onShareLocation, modifier = Modifier.fillMaxWidth()) { Text("Partager volontairement ma position") }
        HorizontalDivider()
        Text("Assistant Android", style = MaterialTheme.typography.titleLarge)
        Text("Ce réglage permet de choisir Senshin comme assistant système. Il est indépendant du bouton micro sur l'accueil.")
        OutlinedButton(onClick = onSetAssistant, modifier = Modifier.fillMaxWidth()) { Text("Définir Senshin comme assistant Android") }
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

private fun openDialer(context: Context, number: String) {
    if (number.isBlank()) return
    try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))) } catch (_: Exception) { }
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
    putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle à Senshin")
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
}

private fun loadNotes(context: Context): List<QuickNote> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NOTES, "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            QuickNote(item.getLong("id"), item.getLong("createdAt"), item.getString("text"))
        }.sortedByDescending { it.createdAt }
    } catch (_: Exception) { emptyList() }
}

private fun persistNotes(context: Context, notes: List<QuickNote>) {
    val array = JSONArray()
    notes.forEach { note -> array.put(JSONObject().put("id", note.id).put("createdAt", note.createdAt).put("text", note.text)) }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_NOTES, array.toString()).apply()
}

private fun formatDate(timestamp: Long) = SimpleDateFormat("dd/MM/yyyy à HH:mm", Locale.FRANCE).format(Date(timestamp))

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
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) restoreRoundAlarm(context)
    }
}