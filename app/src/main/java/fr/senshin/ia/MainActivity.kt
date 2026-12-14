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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_START_VOICE = "fr.senshin.ia.START_VOICE" }
    var voiceRequestToken by mutableIntStateOf(0)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) {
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
            intent.removeExtra(EXTRA_START_VOICE)
            voiceRequestToken++
        }
    }
}

@Composable
private fun SenshinScreen(context: Context) {
    val voiceRequestToken = (context as? MainActivity)?.voiceRequestToken ?: 0
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var interval by remember { mutableIntStateOf(prefs.getInt(KEY_INTERVAL, 90)) }
    var advance by remember { mutableIntStateOf(prefs.getInt(KEY_ADVANCE, 5)) }
    var active by remember { mutableStateOf(prefs.getBoolean(KEY_ACTIVE, false)) }
    var status by remember { mutableStateOf(if (active) "Rappels de ronde activés" else "Aucun rappel programmé") }
    var custom by remember(interval) { mutableStateOf(interval.toString()) }
    var noteText by remember { mutableStateOf("") }
    var pendingMicrophoneMode by remember { mutableStateOf("command") }
    var trustName by remember { mutableStateOf(prefs.getString("trust_contact_name", "") ?: "") }
    var trustPhone by remember { mutableStateOf(prefs.getString("trust_contact_phone", "") ?: "") }
    var numberToDial by remember { mutableStateOf<String?>(null) }
    val notes = remember { mutableStateListOf<QuickNote>().apply { addAll(loadNotes(context)) } }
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
            speak(status)
        } else {
            val now = System.currentTimeMillis()
            notes.add(0, QuickNote(now, now, cleaned))
            persistNotes(context, notes)
            noteText = ""
            status = "Note enregistrée."
            speak(status)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) saveNote(spoken)
        }
    }
    val voiceCommandLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().trim()
            val command = spoken.lowercase(Locale.FRANCE)
            when {
                command.startsWith("note que ") || command.startsWith("note ") || command.startsWith("garde en mémoire ") -> saveNote(spoken)
                command.contains("lis mes notes") || command.contains("relis mes notes") || command.contains("lire mes notes") -> {
                    if (notes.isEmpty()) {
                        status = "Tu n'as pas encore de note."
                        speak(status)
                    } else {
                        speak("Tes dernières notes : " + notes.take(5).joinToString(". ") { it.text })
                        status = "Lecture des dernières notes."
                    }
                }
                command.contains("supprime") && (command.contains("dernière note") || command.contains("dernier note")) -> {
                    if (notes.isNotEmpty()) {
                        notes.removeAt(0)
                        persistNotes(context, notes)
                        status = "Dernière note supprimée."
                    } else status = "Aucune note à supprimer."
                    speak(status)
                }
                command.contains("quelle heure") || command.contains("donne-moi l'heure") -> {
                    val time = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())
                    status = "Il est $time."
                    speak(status)
                }
                command.contains("ouvre chatgpt") || command.contains("ouvre chat gpt") ||
                    command.contains("lance chatgpt") || command.contains("lance chat gpt") -> {
                    status = "J'ouvre ChatGPT."
                    speak(status)
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (!openChatGpt(context)) {
                            status = "Impossible d'ouvrir ChatGPT sur ce téléphone."
                            speak(status)
                        }
                    }, 800L)
                }
                else -> {
                    status = "Je ne sais pas traiter cette demande. Je passe sur ChatGPT."
                    speak(status)
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (!openChatGpt(context)) {
                            status = "Impossible d'ouvrir ChatGPT sur ce téléphone."
                            speak(status)
                        }
                    }, 1000L)
                }
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (pendingMicrophoneMode == "note") speechLauncher.launch(speechIntent())
            else voiceCommandLauncher.launch(speechIntent())
        } else status = "Autorisation du microphone refusée."
    }

    LaunchedEffect(voiceRequestToken) {
        if (voiceRequestToken > 0) {
            kotlinx.coroutines.delay(300)
            speak("Oui, qu'est-ce qu'il y a ?")
            kotlinx.coroutines.delay(900)
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                voiceCommandLauncher.launch(speechIntent())
            } else {
                pendingMicrophoneMode = "command"
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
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
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("SENSHIN IA", style = MaterialTheme.typography.headlineMedium)
            Text("Assistant de service — fonctions locales")
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 29) {
                    val roleManager = context.getSystemService(RoleManager::class.java)
                    if (roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
                        context.startActivity(intent)
                    } else {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                    }
                } else {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Définir Senshin IA comme assistant vocal") }
            Text("Android te demandera de confirmer ce choix dans ses réglages.")
            HorizontalDivider()
            Text("Rappels de ronde", style = MaterialTheme.typography.titleLarge)
            Text("Intervalle : $interval minutes")
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it.filter(Char::isDigit).take(4) },
                label = { Text("Intervalle personnalisé en minutes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(45, 60, 90, 120, 180).forEach { value ->
                    OutlinedButton(onClick = { interval = value; custom = value.toString() }) { Text("$value") }
                }
            }
            Text("Rappel avant l'heure prévue")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15).forEach { value ->
                    FilterChip(
                        selected = advance == value,
                        onClick = { advance = value },
                        label = { Text(if (value == 0) "À l'heure" else "$value min") }
                    )
                }
            }
            Button(onClick = {
                val parsed = custom.toIntOrNull()
                when {
                    parsed == null || parsed !in 1..1440 -> status = "Entre 1 et 1 440 minutes."
                    advance >= parsed -> status = "L'avance doit être inférieure à l'intervalle."
                    else -> {
                        interval = parsed
                        prefs.edit().putInt(KEY_INTERVAL, interval).putInt(KEY_ADVANCE, advance)
                            .putBoolean(KEY_ACTIVE, true).apply()
                        scheduleFirstRound(context, interval, advance)
                        active = true
                        status = "Rappels activés toutes les $interval minutes."
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Démarrer les rappels") }
            OutlinedButton(onClick = {
                cancelAlarm(context)
                active = false
                prefs.edit().putBoolean(KEY_ACTIVE, false).remove(KEY_NEXT_TARGET).apply()
                status = "Rappels arrêtés."
            }, modifier = Modifier.fillMaxWidth()) { Text("Arrêter les rappels") }
            Text(status)

            HorizontalDivider()
            Text("Urgence", style = MaterialTheme.typography.titleLarge)
            Text("Chaque bouton demande confirmation puis ouvre le composeur. L'appel n'est jamais lancé automatiquement.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { numberToDial = "112" }, modifier = Modifier.weight(1f)) { Text("112") }
                OutlinedButton(onClick = { numberToDial = "17" }, modifier = Modifier.weight(1f)) { Text("Police 17") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { numberToDial = "18" }, modifier = Modifier.weight(1f)) { Text("Pompiers 18") }
                OutlinedButton(onClick = { numberToDial = "15" }, modifier = Modifier.weight(1f)) { Text("SAMU 15") }
            }

            HorizontalDivider()
            Text("Contact de confiance", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = trustName,
                onValueChange = { trustName = it },
                label = { Text("Nom du contact") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = trustPhone,
                onValueChange = { trustPhone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(20) },
                label = { Text("Numéro de téléphone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                prefs.edit().putString("trust_contact_name", trustName.trim())
                    .putString("trust_contact_phone", trustPhone.trim()).apply()
                status = "Contact enregistré sur le téléphone."
            }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le contact") }
            OutlinedButton(
                onClick = { numberToDial = trustPhone.trim() },
                enabled = trustPhone.trim().isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (trustName.isBlank()) "Appeler le contact enregistré" else "Appeler $trustName") }
            OutlinedButton(onClick = {
                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine || coarse) sharePosition(context) { status = it }
                else locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }, modifier = Modifier.fillMaxWidth()) { Text("Partager volontairement ma position") }

            HorizontalDivider()
            Text("Notes personnelles", style = MaterialTheme.typography.titleLarge)
            Text("Les notes restent sur ce téléphone. Ce n'est pas une main courante officielle.")
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Information à garder") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { saveNote(noteText) },
                enabled = noteText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enregistrer la note") }
            OutlinedButton(onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    speechLauncher.launch(speechIntent())
                } else {
                    pendingMicrophoneMode = "note"
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Dicter une note") }
            Surface(
                modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                    detectTapGestures(onLongPress = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            voiceCommandLauncher.launch(speechIntent())
                        } else {
                            pendingMicrophoneMode = "command"
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    })
                },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Maintenir appuyé pour parler", style = MaterialTheme.typography.titleMedium)
                    Text("Dicte une note, demande la lecture de tes notes ou l'heure. Garde le doigt appuyé pour démarrer l'écoute.", style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(onClick = {
                if (notes.isEmpty()) {
                    status = "Tu n'as pas encore de note."
                    speak(status)
                } else {
                    val latest = notes.take(5).joinToString(". ") { it.text }
                    speak("Tes dernières notes : $latest")
                    status = "Lecture des dernières notes."
                }
            }, enabled = notes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text("Lire mes dernières notes à voix haute")
            }
            if (notes.isEmpty()) Text("Aucune note enregistrée.")
            notes.forEach { note ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(formatDate(note.createdAt), style = MaterialTheme.typography.labelMedium)
                        Text(note.text, style = MaterialTheme.typography.bodyLarge)
                        TextButton(onClick = {
                            notes.remove(note)
                            persistNotes(context, notes)
                            status = "Note supprimée."
                        }) { Text("Supprimer cette note") }
                    }
                }
            }
            HorizontalDivider()
            Text("À savoir", style = MaterialTheme.typography.titleMedium)
            Text("Les notifications peuvent être retardées par l'économie de batterie. Vérifie toujours les rondes selon les consignes de ton site.")
            Text("La dictée dépend du service vocal configuré sur Android. Le mot-clé permanent « Senshin » en arrière-plan n'est pas encore intégré.")
        }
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
    } catch (_: Exception) {
        false
    }
}

private fun openDialer(context: Context, number: String) {
    if (number.isBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    } catch (_: Exception) {
        // Keep the app open if no dialer is available.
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
    } catch (_: SecurityException) {
        onStatus("L'autorisation de localisation est nécessaire.")
    } catch (_: Exception) {
        onStatus("Impossible de récupérer la position.")
    }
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
    } catch (_: Exception) {
        onStatus("Impossible d'ouvrir le partage de position.")
    }
}

private fun speechIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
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
    notes.forEach { note ->
        array.put(JSONObject().put("id", note.id).put("createdAt", note.createdAt).put("text", note.text))
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_NOTES, array.toString()).apply()
}

private fun formatDate(timestamp: Long) =
    SimpleDateFormat("dd/MM/yyyy à HH:mm", Locale.FRANCE).format(Date(timestamp))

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
    val pending = PendingIntent.getBroadcast(
        context, 1, Intent(context, RoundAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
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
    val pending = PendingIntent.getBroadcast(
        context, 1, Intent(context, RoundAlarmReceiver::class.java),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )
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
