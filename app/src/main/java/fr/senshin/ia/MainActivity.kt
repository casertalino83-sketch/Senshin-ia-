// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// and .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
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
import android.provider.MediaStore
import android.provider.ContactsContract
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.app.role.RoleManager
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.speech.RecognitionService
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val CHANNEL_ID = "senshin_rounds_v3"
private const val LEGACY_CHANNEL_ID = "senshin_rounds_v2"
private const val KEY_ROUND_WINDOW_ENABLED = "round_window_enabled"
private const val KEY_ROUND_START_MINUTE = "round_start_minute"
private const val KEY_ROUND_END_MINUTE = "round_end_minute"
private const val PREFS = "senshin_local_data"
private const val KEY_INTERVAL = "interval_minutes"
private const val KEY_ADVANCE = "advance_minutes"
private const val MAX_ROUND_ADVANCE_MINUTES = 30
private val ROUND_ADVANCE_OPTIONS = listOf(0, 5, 10, 15, 20, 25, 30)
private const val KEY_ADVANCE_EXPLICIT = "advance_explicit"
private const val KEY_ACTIVE = "rounds_active"
private const val KEY_NEXT_TARGET = "next_round_target"
private const val KEY_NOTES = "quick_notes"
private const val SECURE_PREFS = "senshin_secure_local"
private const val SECURE_NOTES = "notes_gcm"
private const val SECURE_CONTACTS = "contacts_gcm"
private const val SECURE_PERSONAL_CONTACTS = "personal_contacts_gcm"
private const val SECURE_TASKS = "tasks_gcm"
private const val KEY_WAKE_ENABLED = "wake_word_enabled"
private const val KEY_MICROPHONE_MUTED = "microphone_manually_muted"
private const val NOTES_KEY_ALIAS = "senshin_local_vault_v1"
private var ttsLanguageReady = false

data class QuickNote(
    val id: Long,
    val createdAt: Long,
    val text: String,
    val eventAt: Long = createdAt,
    val eventTimeExplicit: Boolean = false
)
private data class PhoneBookContact(val id: Long, val name: String, val phone: String)
private data class QuickTask(val id: Long, val label: String, val createdAt: Long, val completed: Boolean = false)
private data class PendingCall(val number: String, val label: String, val emergency: Boolean)
private data class PendingSmsRecipient(val number: String, val label: String)
private data class PendingSmsConfirmation(val number: String, val label: String, val body: String)
private data class ChatMessage(val fromUser: Boolean, val text: String)
private enum class CalendarFlowStep { NONE, DATE, TIME, TITLE, REMINDER, ANOTHER_REMINDER, CONFIRM }
private enum class SenshinTab(val title: String, val symbol: String) {
    HOME("Accueil", "⌂"),
    ASSISTANT("Assistant", "◉"),
    PHONE("Téléphone", "☎"),
    ACTIVITY("Activité", "▤"),
    TOOLS("Réglages", "⚙"),
}
private enum class ActivitySection { HOME, ROUNDS, NOTES, RECORDINGS, TASKS }

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_START_VOICE = "fr.senshin.ia.START_VOICE"
        const val EXTRA_WAKE_REQUEST_ID = "fr.senshin.ia.WAKE_REQUEST_ID"
        const val EXTRA_WAKE_COMMAND = "fr.senshin.ia.WAKE_COMMAND"
        const val ACTION_HEADSET_VOICE = "fr.senshin.ia.action.HEADSET_VOICE"
        const val ACTION_WAKE_WORD = "fr.senshin.ia.action.WAKE_WORD"
        const val PREF_WAKE_AUDIO_RELEASED = "wake_audio_released"
        @Volatile private var lastHandledWakeRequestId = 0L
        @Volatile private var foregroundActivity: MainActivity? = null

        fun isForegroundVisible(): Boolean {
            val activity = foregroundActivity ?: return false
            return !activity.isFinishing && activity.hasWindowFocus()
        }

        /**
         * When Senshinia is already visible, deliver the wake directly to that Activity.
         * This avoids asking Android to create a second VoiceInteraction task just to
         * bring an already-visible screen forward.
         */
        fun dispatchWakeRequestToForeground(requestId: Long, command: String? = null): Boolean {
            if (requestId <= 0L) return false
            val activity = foregroundActivity ?: return false

            // RESUMED is not enough: Android may keep an Activity resumed behind
            // keyguard or with the display off. In that case the hidden Activity
            // cannot bring itself back; let the system VoiceInteraction session do it.
            val powerManager = activity.getSystemService(android.os.PowerManager::class.java)
            val keyguardManager = activity.getSystemService(android.app.KeyguardManager::class.java)
            if (powerManager?.isInteractive != true ||
                keyguardManager?.isKeyguardLocked == true ||
                !activity.hasWindowFocus()
            ) {
                android.util.Log.i(
                    "SenshiniaWake",
                    "Activité existante ignorée : écran éteint/verrouillé ou fenêtre sans focus ; transfert Assistant système requis."
                )
                return false
            }

            // This method is always called from the service's main-thread handler.
            // Never report a successful handoff for a UI callback that has only been queued.
            if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
                android.util.Log.w("SenshiniaWake", "Transfert direct refusé hors du thread principal.")
                return false
            }
            return activity.handleForegroundWakeRequest(requestId, command)
        }
    }
    var forceVoiceStartRequest by mutableStateOf(false)
        private set
    var pendingWakeRequestId by mutableStateOf(0L)
        private set
    var pendingWakeCommand by mutableStateOf("")
        private set
    var pendingWakeCommandShouldReturn by mutableStateOf(false)
        private set
    var pendingDialNumber by mutableStateOf<String?>(null)
        private set
    fun consumePendingDialNumber() {
        pendingDialNumber = null
    }

    fun shouldReturnToPreviousAppAfterWake(): Boolean = pendingWakeCommandShouldReturn

    fun clearPendingWakeReturnIntent() {
        pendingWakeCommandShouldReturn = false
    }

    fun consumePendingWakeCommand(): String {
        val command = pendingWakeCommand
        pendingWakeCommand = ""
        return command
    }

    fun consumeForceVoiceStartRequest(): Boolean {
        val shouldStart = forceVoiceStartRequest
        forceVoiceStartRequest = false
        return shouldStart
    }

    private fun handleForegroundWakeRequest(requestId: Long, command: String? = null): Boolean {
        if (foregroundActivity !== this || requestId <= 0L || !hasWindowFocus()) return false
        if (lastHandledWakeRequestId == requestId) {
            if (pendingWakeRequestId == requestId) scheduleWakeActivityVisibleAcknowledgement(requestId)
            return true
        }
        lastHandledWakeRequestId = requestId
        pendingWakeRequestId = requestId
        pendingWakeCommand = command?.trim().orEmpty()
        // Preserve the original background-app handoff when a second wake word
        // arrives while Senshinia is still visible after a failed capture.
        forceVoiceStartRequest = true
        showVoiceOnLockScreen()
        voiceRequestToken++
        scheduleWakeActivityVisibleAcknowledgement(requestId)
        android.util.Log.i("SenshiniaWake", "Mot de réveil transmis directement à MainActivity visible et déverrouillée : " + requestId)
        return true
    }

    private fun scheduleWakeActivityVisibleAcknowledgement(requestId: Long) {
        window.decorView.postDelayed({
            if (pendingWakeRequestId != requestId || isFinishing || !hasWindowFocus()) return@postDelayed
            android.util.Log.i(
                "SenshiniaWake",
                "MainActivity possède réellement le focus de fenêtre ; confirmation du transfert " + requestId + "."
            )
            SenshinVoiceInteractionService.acknowledgeWakeActivityLaunched(this, requestId)
            // Hiding the VoiceInteraction layer from onCreate was too early: the
            // Activity had not necessarily been brought on screen yet. Dismiss only
            // after Android reports that MainActivity really owns window focus.
            SenshinVoiceInteractionSessionService.dismissAfterActivityLaunched()
        }, 350L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val requestId = pendingWakeRequestId
            if (requestId > 0L) scheduleWakeActivityVisibleAcknowledgement(requestId)
        }
    }

    fun acknowledgePendingWakeConversation() {
        val requestId = pendingWakeRequestId
        if (requestId <= 0L) return
        pendingWakeRequestId = 0L
        SenshinVoiceInteractionService.acknowledgeWakeConversationReady(this, requestId)
    }

    fun failPendingWakeConversation(detail: String) {
        val requestId = pendingWakeRequestId
        if (requestId <= 0L) return
        pendingWakeRequestId = 0L
        SenshinVoiceInteractionService.failWakeConversation(this, requestId, detail)
    }

    var voiceRequestToken by mutableIntStateOf(0)
        private set
    var resumeCounter by mutableIntStateOf(0)
        private set

    override fun onResume() {
        super.onResume()
        foregroundActivity = this
        resumeCounter++
        try { CalendarReminderScheduler.restore(this) }
        catch (error: Exception) {
            android.util.Log.e("SenshinCalendarReminder", "Restauration des préavis d'agenda impossible.", error)
        }

        // If HyperOS/Android stopped the foreground wake service while the app
        // was away, restore its persistent notification when it is safe to resume.
        val wakePrefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val assistantRoleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            getSystemService(RoleManager::class.java) else null
        val mayRestoreWake = wakePrefs.getBoolean(KEY_WAKE_ENABLED, false) &&
            !wakePrefs.getBoolean(KEY_MICROPHONE_MUTED, false) &&
            !wakePrefs.getBoolean("wake_service_paused_for_task", false) &&
            !wakePrefs.getBoolean("recorder_active", false) &&
            pendingWakeRequestId == 0L &&
            assistantRoleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true &&
            WakeWordModel.isReady(this) &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (mayRestoreWake) {
            try {
                WakeWordService.resume(this)
            } catch (error: Exception) {
                android.util.Log.w("SenshinStartup", "Restauration de la veille vocale impossible au retour dans l'application.", error)
            }
        }
    }

    override fun onPause() {
        if (foregroundActivity === this) foregroundActivity = null
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preserve the user's hands-free wake-word preference between app launches.
        // SenshinScreen starts the foreground service only if the saved preference,
        // assistant role, model availability and microphone permission are all valid.
        try {
            HeadsetButtonService.start(this)
        } catch (error: Exception) {
            android.util.Log.e("SenshinStartup", "Le service des commandes écouteurs n'a pas pu démarrer.", error)
        }
        try {
            restoreOneShotReminder(this)
            CalendarReminderScheduler.restore(this)
        } catch (error: Exception) {
            android.util.Log.e("SenshinStartup", "La restauration des rappels n'a pas abouti.", error)
        }
        handleVoiceLaunchIntent(intent)
        createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        setContent { SenshinScreen(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleVoiceLaunchIntent(intent)
    }

    private fun handleVoiceLaunchIntent(incoming: Intent?) {
        incoming ?: return
        if (incoming.action == Intent.ACTION_DIAL) {
            pendingDialNumber = incoming.data
                ?.takeIf { it.scheme.equals("tel", ignoreCase = true) }
                ?.schemeSpecificPart
                .orEmpty()
        }
        val wakeRequestId = incoming.getLongExtra(EXTRA_WAKE_REQUEST_ID, 0L)
        val isWakeWordRequest = wakeRequestId > 0L
        val wakeCommand = incoming.getStringExtra(EXTRA_WAKE_COMMAND)?.trim().orEmpty()

        if (isWakeWordRequest) {
            incoming.removeExtra(EXTRA_WAKE_REQUEST_ID)
            if (lastHandledWakeRequestId == wakeRequestId) {
                // A duplicate Assistant launch must not restart an already running
                // conversation, but it may still confirm visibility if it is pending.
                if (pendingWakeRequestId == wakeRequestId) {
                    scheduleWakeActivityVisibleAcknowledgement(wakeRequestId)
                }
                incoming.removeExtra(EXTRA_START_VOICE)
                incoming.removeExtra(EXTRA_WAKE_COMMAND)
                return
            }
            lastHandledWakeRequestId = wakeRequestId
            pendingWakeRequestId = wakeRequestId
            pendingWakeCommand = wakeCommand
            pendingWakeCommandShouldReturn = true
            forceVoiceStartRequest = true
            // Do not acknowledge or hide the system Assistant session here.
            // onCreate/onNewIntent only means the Activity was constructed; wait
            // until its window is actually in front of the user.
            scheduleWakeActivityVisibleAcknowledgement(wakeRequestId)
        }

        incoming.removeExtra(EXTRA_WAKE_COMMAND)
        val shouldStartVoice = incoming.action == Intent.ACTION_ASSIST ||
            incoming.action == Intent.ACTION_VOICE_COMMAND ||
            incoming.action == ACTION_HEADSET_VOICE ||
            incoming.action == ACTION_WAKE_WORD ||
            incoming.getBooleanExtra(EXTRA_START_VOICE, false)

        if (shouldStartVoice) {
            showVoiceOnLockScreen()
            incoming.removeExtra(EXTRA_START_VOICE)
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
    var selectedTab by remember { mutableStateOf(SenshinTab.HOME) }
    val mainActivity = context as? MainActivity
    val pendingDialNumber = mainActivity?.pendingDialNumber
    LaunchedEffect(pendingDialNumber) {
        if (pendingDialNumber != null) selectedTab = SenshinTab.PHONE
    }
    var activitySection by remember { mutableStateOf(ActivitySection.HOME) }
    var interval by remember { mutableIntStateOf(prefs.getInt(KEY_INTERVAL, 60)) }
    var advance by remember { mutableIntStateOf(prefs.getInt(KEY_ADVANCE, 0)) }
    var active by remember { mutableStateOf(prefs.getBoolean(KEY_ACTIVE, false)) }
    var roundStartMinute by remember { mutableIntStateOf(prefs.getInt(KEY_ROUND_START_MINUTE, 8 * 60)) }
    var roundEndMinute by remember { mutableIntStateOf(prefs.getInt(KEY_ROUND_END_MINUTE, 20 * 60)) }
    var nextRoundTarget by remember { mutableLongStateOf(prefs.getLong(KEY_NEXT_TARGET, 0L)) }
    var status by remember { mutableStateOf(if (active) "Rappels de ronde activés" else "Prêt") }
    var custom by remember(interval) { mutableStateOf(interval.toString()) }
    var wakeWordEnabled by remember { mutableStateOf(prefs.getBoolean(KEY_WAKE_ENABLED, false)) }
    var microphoneManuallyDisabled by remember { mutableStateOf(prefs.getBoolean(KEY_MICROPHONE_MUTED, false)) }
    var wakeModelReady by remember { mutableStateOf(WakeWordModel.isReady(context)) }
    var modelDownloading by remember { mutableStateOf(false) }
    val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(RoleManager::class.java) else null
    var assistantRoleEnabled by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) }
    var mediaControlAccessEnabled by remember { mutableStateOf(SenshinDeviceActions.hasMediaAccess(context)) }
    var spotifyClientId by remember { mutableStateOf(prefs.getString("spotify_client_id", "").orEmpty()) }
    var spotifyPlaylistCount by remember { mutableIntStateOf(SpotifyPersonalLibrary.cachedPlaylistCount(context)) }
    var spotifySyncStatus by remember { mutableStateOf(SpotifyPersonalLibrary.lastSyncStatus(context)) }
    LaunchedEffect(resumeCounter) {
        mediaControlAccessEnabled = SenshinDeviceActions.hasMediaAccess(context)
        spotifyPlaylistCount = SpotifyPersonalLibrary.cachedPlaylistCount(context)
        spotifySyncStatus = SpotifyPersonalLibrary.lastSyncStatus(context)
        spotifyClientId = prefs.getString("spotify_client_id", "").orEmpty()
        val storedInterval = prefs.getInt(KEY_INTERVAL, 60).coerceIn(1, 1440)
        val storedAdvance = prefs.getInt(KEY_ADVANCE, 0)
        val storedMaximum = minOf(MAX_ROUND_ADVANCE_MINUTES, (storedInterval - 1).coerceAtLeast(0))
        val normalizedAdvance = if (storedAdvance in ROUND_ADVANCE_OPTIONS && storedAdvance <= storedMaximum) {
            storedAdvance
        } else {
            ROUND_ADVANCE_OPTIONS.lastOrNull { it <= storedMaximum } ?: 0
        }
        if (normalizedAdvance != storedAdvance) prefs.edit().putInt(KEY_ADVANCE, normalizedAdvance).apply()
        try {
            restoreRoundAlarm(context)
        } catch (error: Exception) {
            android.util.Log.e("SenshinRounds", "Restauration du planning impossible.", error)
            status = "Le planning de ronde n'a pas pu être restauré. Ouvre l'onglet Rondes et vérifie les autorisations Alarmes et rappels."
        }
        active = prefs.getBoolean(KEY_ACTIVE, false)
        interval = prefs.getInt(KEY_INTERVAL, 60)
        advance = prefs.getInt(KEY_ADVANCE, 0)
        roundStartMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 8 * 60).coerceIn(0, 1439)
        roundEndMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 20 * 60).coerceIn(0, 1439)
        nextRoundTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
        val exactAlarmManager = context.getSystemService(AlarmManager::class.java)
        if (prefs.getBoolean(KEY_ACTIVE, false) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            exactAlarmManager?.canScheduleExactAlarms() != true
        ) {
            status = "Les rappels sont enregistrés, mais Android peut les retarder tant que Senshinia n'a pas accès aux alarmes exactes ou à une exemption des optimisations de batterie."
        }
        val assistantSelected = roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true
        assistantRoleEnabled = assistantSelected
        val savedWakeEnabled = prefs.getBoolean(KEY_WAKE_ENABLED, false)
        val savedMicrophoneMuted = prefs.getBoolean(KEY_MICROPHONE_MUTED, false)
        wakeWordEnabled = savedWakeEnabled
        microphoneManuallyDisabled = savedMicrophoneMuted
        wakeModelReady = WakeWordModel.isReady(context)
        val micAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        when {
            savedMicrophoneMuted -> {
                context.stopService(Intent(context, WakeWordService::class.java))
                status = "Micro désactivé. Touche l'œil ou double appuie sur les écouteurs pour réactiver."
            }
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
    LaunchedEffect(selectedTab, activitySection) {
        if (selectedTab == SenshinTab.ACTIVITY && activitySection == ActivitySection.ROUNDS) {
            while (true) {
                active = prefs.getBoolean(KEY_ACTIVE, false)
                interval = prefs.getInt(KEY_INTERVAL, 60)
                advance = prefs.getInt(KEY_ADVANCE, 0)
                roundStartMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 8 * 60).coerceIn(0, 1439)
                roundEndMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 20 * 60).coerceIn(0, 1439)
                nextRoundTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
                delay(5_000L)
            }
        }
    }
    var notesSearch by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    val tasks = remember { mutableStateListOf<QuickTask>().apply { addAll(loadTasks(context)) } }
    var pendingMicrophoneMode by remember { mutableStateOf("command") }
    var voiceSessionActive by remember { mutableStateOf(false) }
    // A spoken question is a real multi-turn voice flow: keep the conversation open
    // until the user answers, even when no domain-specific pending state exists.
    var pendingConversationalVoiceFollowUp by remember { mutableStateOf(false) }
    var preparingVoiceCommandReply by remember { mutableStateOf(false) }
    var userRequestedSpeechStop by remember { mutableStateOf(false) }
    var voiceRecognitionFailures by remember { mutableIntStateOf(0) }
    var wakeOnlyRecognitionRetries by remember { mutableIntStateOf(0) }
    var deferredActionAfterSpeech by remember { mutableStateOf<(() -> Unit)?>(null) }
    var afterTtsCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingCall by remember { mutableStateOf<PendingCall?>(null) }
    val latestPendingCall by rememberUpdatedState(pendingCall)
    var confirmedCall by remember { mutableStateOf<PendingCall?>(null) }
    var pendingSmsRecipient by remember { mutableStateOf<PendingSmsRecipient?>(null) }
    var pendingSmsConfirmation by remember { mutableStateOf<PendingSmsConfirmation?>(null) }
    var pendingSmsToSend by remember { mutableStateOf<PendingSmsConfirmation?>(null) }
    var phoneBookContacts by remember { mutableStateOf(loadPhoneBookContacts(context)) }
    var phoneContactsAccessGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    var pendingContactCommand by remember { mutableStateOf("") }
    var pendingCalendarDraft by remember { mutableStateOf<SenshinCalendarDraft?>(null) }
    var calendarFlowStep by remember { mutableStateOf(CalendarFlowStep.NONE) }
    var calendarDatePhrase by remember { mutableStateOf("") }
    var calendarStartMillis by remember { mutableLongStateOf(0L) }
    var calendarEventTitle by remember { mutableStateOf("") }
    var calendarReminderOffsets by remember { mutableStateOf<List<Int>>(emptyList()) }
    var awaitingEmergencyTestRecipient by remember { mutableStateOf(false) }
    var pendingEmergencyTestRecipientCommand by remember { mutableStateOf("") }
    val notes = remember { mutableStateListOf<QuickNote>().apply { addAll(loadNotes(context)) } }
    val chat = remember {
        mutableStateListOf(ChatMessage(false, "Bonjour. Je suis Senshinia. Je peux gérer tes rondes, tes notes et plusieurs commandes vocales."))
    }
    var spokenReply by remember { mutableStateOf("Je suis prête. Dis « Senshin » ou utilise le double appui de tes écouteurs pour me parler.") }
    var assistantSpeaking by remember { mutableStateOf(false) }
    var speechSequence by remember { mutableLongStateOf(0L) }
    var activeUtteranceId by remember { mutableStateOf("") }
    val aiScope = rememberCoroutineScope()
    fun hasPendingVoiceFollowUp(): Boolean =
        pendingConversationalVoiceFollowUp ||
            pendingCall != null ||
            pendingSmsRecipient != null ||
            pendingSmsConfirmation != null ||
            calendarFlowStep != CalendarFlowStep.NONE ||
            pendingCalendarDraft != null ||
            awaitingEmergencyTestRecipient ||
            pendingContactCommand.isNotBlank() ||
            pendingEmergencyTestRecipientCommand.isNotBlank()

    fun normalizeCallConfirmation(value: String): String {
        return java.text.Normalizer.normalize(
            value.lowercase(Locale.FRANCE).replace("’", "'"),
            java.text.Normalizer.Form.NFD
        )
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9']"), " ")
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun isAffirmativeCallConfirmation(value: String): Boolean {
        val phrase = normalizeCallConfirmation(value)
        val firstWord = phrase.substringBefore(' ')
        return firstWord in setOf("oui", "ouais", "ouep", "yep", "ok", "okay", "yes") ||
            phrase.startsWith("je confirme") ||
            phrase.startsWith("confirme") ||
            phrase.startsWith("vas y") ||
            phrase.startsWith("d accord") ||
            phrase.startsWith("bien sur") ||
            phrase.startsWith("tu peux appeler") ||
            phrase.startsWith("je veux bien")
    }

    fun isNegativeCallConfirmation(value: String): Boolean {
        val phrase = normalizeCallConfirmation(value)
        val firstWord = phrase.substringBefore(' ')
        return firstWord in setOf("non", "nan", "no", "stop") ||
            phrase.startsWith("annule") ||
            phrase.startsWith("annuler") ||
            phrase.startsWith("laisse tomber") ||
            phrase.startsWith("je refuse") ||
            phrase.startsWith("je ne veux pas") ||
            phrase.startsWith("je veux pas")
    }

    fun isWakeWordOnlyRecognition(value: String): Boolean {
        val normalized = java.text.Normalizer.normalize(
            value.lowercase(Locale.FRENCH).replace("’", "'"),
            java.text.Normalizer.Form.NFD
        )
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9']"), " ")
            .replace("'", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        // Only discard the actual wake word if it leaks into a fresh command capture.
        // Ignore the short wake-word echo if Android's second recognizer hears
        // "Shenzhen" at the end of "Senshin". This does not activate the wake service:
        // Shenzhen is deliberately absent from WakeWordService wake aliases.
        return normalized in setOf(
            "senshin", "senshine", "senshinia", "shenzhen", "shen zhen",
            "sen shin", "san shin", "sain shin", "sein shin", "sin shin", "sun shin",
            "hey senshin", "hey senshine",
            "une scene", "sunshine", "sun shine", "la sunshine", "la sun shine"
        )
    }
    val localAi = remember { SenshinLocalAi(context) }
    var aiBusy by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { state -> ttsLanguageReady = state == TextToSpeech.SUCCESS }
    }
    val assistantAudioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    }
    val assistantSpeechAudioAttributes = remember {
        android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
    var assistantAudioFocusRequest by remember {
        mutableStateOf<android.media.AudioFocusRequest?>(null)
    }
    fun releaseAssistantAudioFocus() {
        val request = assistantAudioFocusRequest ?: return
        try {
            assistantAudioManager.abandonAudioFocusRequest(request)
        } catch (error: Exception) {
            android.util.Log.w("SenshinAudioFocus", "Impossible de libérer le focus audio.", error)
        } finally {
            assistantAudioFocusRequest = null
        }
    }
    fun requestAssistantAudioFocus() {
        releaseAssistantAudioFocus()
        val request = android.media.AudioFocusRequest.Builder(
            android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        )
            .setAudioAttributes(assistantSpeechAudioAttributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { focusChange ->
                if (
                    focusChange == android.media.AudioManager.AUDIOFOCUS_LOSS ||
                    focusChange == android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    android.util.Log.d("SenshinAudioFocus", "Focus vocal interrompu par une autre application.")
                }
            }
            .build()
        try {
            val result = assistantAudioManager.requestAudioFocus(request)
            if (result == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                assistantAudioFocusRequest = request
            } else {
                android.util.Log.w(
                    "SenshinAudioFocus",
                    "Le focus audio vocal n'a pas été accordé (résultat=$result)."
                )
            }
        } catch (error: Exception) {
            android.util.Log.e("SenshinAudioFocus", "Demande de focus audio impossible.", error)
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            releaseAssistantAudioFocus()
            tts.shutdown()
            ttsLanguageReady = false
        }
    }
    DisposableEffect(localAi) {
        onDispose { localAi.close() }
    }
    fun finishAssistantSpeech(utteranceId: String?, interrupted: Boolean) {
        if (utteranceId.isNullOrBlank() || utteranceId != activeUtteranceId) return
        val wasUserRequestedStop = userRequestedSpeechStop
        userRequestedSpeechStop = false
        assistantSpeaking = false
        activeUtteranceId = ""
        releaseAssistantAudioFocus()
        if (interrupted) {
            // A stopped utterance must never execute a deferred action (for example,
            // a pending call). This does not send any media pause command.
            deferredActionAfterSpeech = null
            pendingCall = null
        } else {
            val deferred = deferredActionAfterSpeech
            deferredActionAfterSpeech = null
            deferred?.invoke()
        }
        // Tapping the stop-speaking control is not a request to close Senshinia.
        // If no clarification remains, return only the microphone to hotword standby.
        if (wasUserRequestedStop && !pendingConversationalVoiceFollowUp && !hasPendingVoiceFollowUp()) {
            voiceSessionActive = false
        }
        afterTtsCallback?.invoke()
    }

    LaunchedEffect(tts) {
        tts.setAudioAttributes(assistantSpeechAudioAttributes)
        tts.language = Locale.FRANCE
        tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    context.mainExecutor.execute { assistantSpeaking = true }
                }
            }
            override fun onDone(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    context.mainExecutor.execute { finishAssistantSpeech(utteranceId, interrupted = false) }
                }
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId == activeUtteranceId && interrupted) {
                    context.mainExecutor.execute { finishAssistantSpeech(utteranceId, interrupted = true) }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == activeUtteranceId) {
                    context.mainExecutor.execute {
                        finishAssistantSpeech(utteranceId, interrupted = false)
                    }
                }
            }
        })
    }
    fun speak(message: String, keepExternalMusicPlaying: Boolean = false) {
        releaseAssistantAudioFocus()
        if (!keepExternalMusicPlaying) {
            requestAssistantAudioFocus()
        }
        if (preparingVoiceCommandReply) {
            pendingConversationalVoiceFollowUp = message.trimEnd().endsWith("?")
            preparingVoiceCommandReply = false
        }
        spokenReply = message
        speechSequence += 1L
        val utteranceId = "senshin-reply-$speechSequence"
        activeUtteranceId = utteranceId
        val result = if (ttsLanguageReady) {
            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } else {
            TextToSpeech.ERROR
        }
        assistantSpeaking = result != TextToSpeech.ERROR
        if (result == TextToSpeech.ERROR) {
            aiScope.launch {
                kotlinx.coroutines.delay(900)
                if (activeUtteranceId == utteranceId) {
                    finishAssistantSpeech(utteranceId, interrupted = false)
                }
            }
        }
    }
    fun speakThen(message: String, action: () -> Unit) {
        voiceSessionActive = false
        deferredActionAfterSpeech = action
        speak(message)
    }

    /**
     * Music commands are one-shot: let the background wake-word service resume
     * only if the user had enabled it. Do not start another long command-mic session,
     * and do not let the reply TTS pause the track that was just selected.
     */
    fun speakMusicReply(message: String) {
        voiceSessionActive = false
        deferredActionAfterSpeech = null
        speak(message, keepExternalMusicPlaying = true)
    }

    fun speakThenMusic(message: String, action: () -> Unit) {
        voiceSessionActive = false
        deferredActionAfterSpeech = action
        speak(message, keepExternalMusicPlaying = true)
    }
    fun stopAssistantSpeech() {
        val cancelledCallConfirmation = pendingCall != null
        pendingCall = null
        deferredActionAfterSpeech = null
        userRequestedSpeechStop = activeUtteranceId.isNotBlank()
        tts.stop()
        assistantSpeaking = false
        status = if (cancelledCallConfirmation) {
            "Voix de Senshinia arrêtée. La confirmation d'appel est annulée ; aucun appel n'a été lancé."
        } else {
            "Voix de Senshinia arrêtée."
        }
        spokenReply = status
        chat.add(ChatMessage(false, status))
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
            status = when {
                pendingEmergencyTestRecipientCommand.isNotBlank() -> "Répertoire prêt. Je recherche le contact pour le test physique."
                pendingContactCommand.isNotBlank() -> "Répertoire prêt. Je recherche le contact demandé."
                else -> "Répertoire du téléphone connecté : ${phoneBookContacts.size} contacts avec numéro."
            }
            if (pendingContactCommand.isBlank() && pendingEmergencyTestRecipientCommand.isBlank()) {
                chat.add(ChatMessage(false, status))
                speak(status)
            }
        } else {
            phoneBookContacts = emptyList()
            val testRecipientRequestPending = pendingEmergencyTestRecipientCommand.isNotBlank()
            pendingContactCommand = ""
            pendingEmergencyTestRecipientCommand = ""
            status = if (testRecipientRequestPending) {
                "Accès aux contacts refusé. Tu peux toujours dicter directement le numéro à tester."
            } else "Accès au répertoire refusé. Aucun appel n'a été lancé."
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }
    val calendarWritePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val draft = pendingCalendarDraft
        pendingCalendarDraft = null
        status = when {
            granted && draft != null -> SenshinDeviceActions.insertCalendarEventDirect(context, draft)
            draft != null -> "L'accès en écriture à Google Agenda a été refusé. Je n'ai pas créé l'événement. Autorise l'accès puis redis ta demande."
            else -> "Aucun rendez-vous n'est en attente."
        }
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val draft = pendingCalendarDraft
        if (draft != null) {
            if (granted) {
                status = "Lecture de l'agenda autorisée. Je demande maintenant l'accès en écriture pour enregistrer le rendez-vous et ses alertes."
                chat.add(ChatMessage(false, status))
                speakThen(status) {
                    calendarWritePermissionLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                }
            } else {
                pendingCalendarDraft = null
                status = "L'accès à Google Agenda a été refusé. Je n'ai rien créé. Autorise l'accès dans les paramètres puis redis ta demande."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
        } else {
            status = if (granted) SenshinDeviceActions.todayAgenda(context)
            else "Accès à l'agenda refusé. Aucun événement n'a été lu."
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }

    fun confirmPendingCall() {
        val target = pendingCall ?: return
        pendingCall = null
        voiceSessionActive = false
        confirmedCall = target
        status = if (target.emergency) {
            "Confirmation reçue. Je transmets l'appel à Android…"
        } else {
            "J'appelle ${target.label}."
        }
        chat.add(ChatMessage(false, status))
        // Do not play TTS over an emergency call being started.
        if (!target.emergency) speak(status) else spokenReply = status
    }
    fun requestCall(number: String, label: String, immediateEmergency: Boolean = false) {
        voiceSessionActive = true
        voiceRecognitionFailures = 0
        val digits = number.filter(Char::isDigit)
        if (digits.isBlank()) {
            status = "Numéro de téléphone invalide. Aucun appel lancé."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }
        val emergency = digits in setOf("15", "17", "18", "112", "114", "115", "119", "191", "196", "197", "116000", "116117")
        if (digits == "114") {
            pendingCall = null
            voiceSessionActive = false
            status = "Le 114 est le service d'urgence par SMS, tchat ou visioconférence, et non un appel vocal classique. Si tu peux parler en sécurité, demande le 15, le 17, le 18 ou le 112. Si parler te met en danger, contacte le 114 par SMS ou via l'application officielle Urgence 114."
            chat.add(ChatMessage(false, status))
            if (immediateEmergency) spokenReply = status else speak(status)
            return
        }
        if (emergency && immediateEmergency) {
            // An explicit spoken emergency request is already the user's instruction.
            // Do not add a second "oui" step; pass it to the native phone flow now.
            pendingCall = null
            voiceSessionActive = false
            confirmedCall = PendingCall(number, label, emergency = true)
            status = "Demande vocale d'urgence reconnue : $label. Je transmets immédiatement au téléphone Android."
            chat.add(ChatMessage(false, status))
            return
        }
        // Typed emergency requests and ordinary contact calls retain yes/no confirmation.
        // Senshin IA never requests or owns the default Phone role.
        pendingCall = PendingCall(number, label, emergency)
        status = if (emergency) {
            "Tu demandes un appel vers $label. Dis « oui » pour confirmer ou « non » pour annuler. Après ton oui, Senshin ouvrira ton application Téléphone habituelle et tentera d'appuyer automatiquement sur Appeler. Si Android ne rend pas le bouton accessible, il faudra utiliser l'écran du téléphone."
        } else {
            "Je vais appeler $label. Dis simplement « oui » pour lancer l'appel, ou « non » pour annuler."
        }
        chat.add(ChatMessage(false, status))
        speak(status)
    }
    fun updateRoundAdvance(minutes: Int) {
        val maxAllowed = minOf(MAX_ROUND_ADVANCE_MINUTES, (interval - 1).coerceAtLeast(0))
        advance = minutes.takeIf { it in ROUND_ADVANCE_OPTIONS && it <= maxAllowed } ?: 0
        prefs.edit().putInt(KEY_ADVANCE, advance).putBoolean(KEY_ADVANCE_EXPLICIT, true).apply()
        if (active) {
            val nextTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
            if (nextTarget > 0L) {
                cancelAlarm(context)
                val startMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 0)
                val endMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 1439)
                scheduleAt(
                    context,
                    roundReminderTriggerAt(nextTarget, advance, startMinute, endMinute)
                        .coerceAtLeast(System.currentTimeMillis() + 1_000L)
                )
            }
        }
    }

    fun startWindowedRounds(roundInterval: Int, startMinute: Int, endMinute: Int) {
        interval = roundInterval
        roundStartMinute = startMinute
        roundEndMinute = endMinute
        if (!prefs.getBoolean(KEY_ADVANCE_EXPLICIT, false)) advance = 0
        val maxAdvance = minOf(60, (interval - 1).coerceAtLeast(0))
        if (advance !in ROUND_ADVANCE_OPTIONS || advance > maxAdvance) {
            advance = ROUND_ADVANCE_OPTIONS.lastOrNull { it <= maxAdvance } ?: 0
        }
        cancelAlarm(context)
        prefs.edit()
            .putInt(KEY_INTERVAL, interval)
            .putInt(KEY_ADVANCE, advance)
            .putInt(KEY_ROUND_START_MINUTE, startMinute)
            .putInt(KEY_ROUND_END_MINUTE, endMinute)
            .putBoolean(KEY_ROUND_WINDOW_ENABLED, true)
            .putBoolean(KEY_ACTIVE, false)
            .remove(KEY_NEXT_TARGET)
            .apply()
        val firstTarget = scheduleFirstWindowedRound(context, interval, advance, startMinute, endMinute)
        if (firstTarget == null) {
            active = false
            nextRoundTarget = 0L
            prefs.edit()
                .putBoolean(KEY_ACTIVE, false)
                .putBoolean(KEY_ROUND_WINDOW_ENABLED, true)
                .remove(KEY_NEXT_TARGET)
                .apply()
            status = "Cette plage de service est déjà terminée aujourd'hui. Lance les rappels avant l'heure de fin ou indique une autre plage."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }
        active = true
        nextRoundTarget = firstTarget
        prefs.edit().putBoolean(KEY_ACTIVE, true).apply()
        val startText = formatDayMinute(startMinute)
        val endText = formatDayMinute(endMinute)
        val leadDescription = if (advance == 0) "à l'heure prévue" else "$advance minute(s) avant chaque ronde"
        status = "Rappels programmés toutes les $interval minutes, de $startText à $endText. Le préavis est de $leadDescription, sans modifier l'intervalle réel des rondes. Le planning s'arrêtera à $endText."
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager?.canScheduleExactAlarms() == true
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        val batteryExempt = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        if (!exactAllowed) {
            val requestBatteryExemption = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !batteryExempt
            val settingsIntent = if (requestBatteryExemption) {
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            status += if (requestBatteryExemption) {
                " Android ne propose pas le menu « Alarmes et rappels » pour Senshinia. J'ouvre la demande d'exemption des optimisations de batterie : accepte-la si Android te le propose, car elle peut aussi autoriser les alarmes exactes."
            } else {
                " Android n'autorise toujours pas les alarmes exactes. Les rappels restent actifs, mais leur déclenchement peut être retardé."
            }
            chat.add(ChatMessage(false, status))
            speakThen(status) {
                try {
                    context.startActivity(settingsIntent)
                } catch (error: Exception) {
                    android.util.Log.e("SenshinRounds", "Ouverture du réglage d'exemption impossible.", error)
                    if (requestBatteryExemption) {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (fallbackError: Exception) {
                            android.util.Log.e("SenshinRounds", "Ouverture des réglages généraux de batterie impossible.", fallbackError)
                        }
                    }
                }
            }
        } else {
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }

    fun stopRounds() {
        cancelAlarm(context)
        active = false
        nextRoundTarget = 0L
        prefs.edit().putBoolean(KEY_ACTIVE, false)
            .putBoolean(KEY_ROUND_WINDOW_ENABLED, true)
            .remove(KEY_NEXT_TARGET)
            .apply()
        status = "Rappels de ronde arrêtés."
        chat.add(ChatMessage(false, status))
        speak(status)
    }

    fun formatCalendarReminderOffset(minutes: Int): String = when {
        minutes % 10_080 == 0 -> "${minutes / 10_080} semaine(s)"
        minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s)"
        minutes % 60 == 0 -> "${minutes / 60} heure(s)"
        else -> "$minutes minute(s)"
    }

    fun submitCalendarDraft(draft: SenshinCalendarDraft) {
        val reminderDescription = if (draft.reminderMinutes.isEmpty()) "sans alerte"
        else draft.reminderMinutes.joinToString(", ") { minutes ->
            when {
                minutes % 10_080 == 0 -> "${minutes / 10_080} semaine(s) avant"
                minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s) avant"
                minutes % 60 == 0 -> "${minutes / 60} heure(s) avant"
                else -> "$minutes minutes avant"
            }
        }
        pendingCalendarDraft = draft
        status = "Je prépare « ${draft.title} » dans Google Agenda, avec le rappel ${reminderDescription}."
        chat.add(ChatMessage(false, status))
        speakThen(status) {
            when {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED ->
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED ->
                    calendarWritePermissionLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                else -> {
                    pendingCalendarDraft = null
                    val result = SenshinDeviceActions.insertCalendarEventDirect(context, draft)
                    status = result
                    chat.add(ChatMessage(false, result))
                    speak(result)
                }
            }
        }
    }

    fun processMessage(
        raw: String,
        fromVoice: Boolean = false,
        alternatives: List<String> = emptyList(),
        confidence: Float? = null
    ) {
        try {
        val rawMessage = raw.trim()
        if (rawMessage.isBlank()) return
        if (fromVoice) {
            // The incoming utterance answers the previous clarification. A new
            // question from the reply will arm the next turn again in speak().
            pendingConversationalVoiceFollowUp = false
            preparingVoiceCommandReply = true
        } else {
            preparingVoiceCommandReply = false
        }

        fun extractSpokenCallTarget(candidate: String): String? {
            val normalized = normalizeContactName(candidate)
            // Keep this list aligned with the explicit call-intent normalization below.
            // Negative statements are deliberately absent: "je ne peux pas appeler X"
            // must never become an instruction to place a call.
            val prefixes = listOf(
                "je veux surtout appeler ", "je veux juste appeler ", "je veux bien appeler ",
                "je veux appeler ", "je voudrais appeler ", "je souhaite appeler ",
                "est ce que tu peux appeler ", "tu peux appeler ",
                "peux tu appeler ", "pourrais tu appeler ",
                "appeler ", "appelle "
            )
            val prefix = prefixes.firstOrNull { normalized.startsWith(it) } ?: return null
            return normalized.removePrefix(prefix).trim().takeIf { it.isNotBlank() }
        }

        val explicitEmergencyTarget = (listOf(rawMessage) + alternatives)
            .firstNotNullOfOrNull { EmergencyVoiceRouter.resolve(it) }
        val forcesDeLOrdreRequest = explicitEmergencyTarget?.number == "17"

        fun resolveCallContact(candidate: String) = extractSpokenCallTarget(candidate)?.let { requested ->
            phoneBookContacts.firstOrNull { contactNameMatches(requested, it.name) }
                ?: if (requested in setOf("scene chinoise", "la scene chinoise", "une scene chinoise")) {
                    // This is a contact-specific ASR correction, never a wake-word alias.
                    // It only resolves when the phone book actually contains "Shenzhen".
                    phoneBookContacts.firstOrNull { normalizeContactName(it.name) == "shenzhen" }
                } else null
        }

        val matchedContactAlternative = if (explicitEmergencyTarget == null && fromVoice && phoneContactsAccessGranted) {
            alternatives.firstNotNullOfOrNull { resolveCallContact(it) }
        } else null
        val message = when {
            explicitEmergencyTarget != null -> explicitEmergencyTarget.command
            matchedContactAlternative != null -> "appelle ${matchedContactAlternative.name}"
            else -> rawMessage
        }
        chat.add(ChatMessage(true, message))
        val rawCommand = message.lowercase(Locale.FRANCE).replace(Regex("[’]"), "'")
            .replace(Regex("^(?:hey|hé)?\\s*(?:senshin(?:\\s*ia)?|shenzhen|shen\\s+zhen)[, :]*"), "").trim()
            .trimEnd('.', '!', '?', ',')
        val normalizedRawCommand = normalizeContactName(rawCommand)
        val positiveCallPrefixes = listOf(
            "je veux surtout appeler ", "je veux juste appeler ", "je veux bien appeler ",
            "je veux appeler ", "je voudrais appeler ", "je souhaite appeler ",
            "est ce que tu peux appeler ", "tu peux appeler ",
            "peux tu appeler ", "pourrais tu appeler ", "appeler "
        )
        val positiveCallPrefix = positiveCallPrefixes.firstOrNull {
            normalizedRawCommand.startsWith(it)
        }
        val command = if (positiveCallPrefix != null) {
            "appelle " + normalizedRawCommand.removePrefix(positiveCallPrefix).trim()
        } else {
            rawCommand
        }
        val normalizedQuestion = normalizeContactName(command)

        // Explicit negative statements are not call intents. Do not let a mention of
        // emergency services inside a sentence such as "je n'aime pas les forces de
        // l'ordre" or "je ne peux pas appeler un contact" fall through to call routing.
        val isNegativeCallStatement =
            Regex("""^(?:je )?(?:ne )?(?:veux|voudrais|souhaite|peux|pourrais|dois) pas appeler(?: |$)""")
                .containsMatchIn(normalizedRawCommand) ||
            Regex("""^(?:je n aime pas|j aime pas) (?:appeler|les forces de l ordre)(?: |$)""")
                .containsMatchIn(normalizedRawCommand)
        if (isNegativeCallStatement) {
            status = "Compris. Je ne lance aucun appel. Pour joindre un contact, dis simplement « appelle » suivi de son nom."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        // Keep the user's existing Messages app as the default inbox. After a
        // spoken confirmation, SmsManager sends the SMS directly and Android
        // persists it in the SMS Provider for the existing Messages app.
        pendingSmsConfirmation?.let { draft ->
            when {
                isNegativeCallConfirmation(message) -> {
                    pendingSmsConfirmation = null
                    status = "D'accord. L'envoi du SMS est annulé."
                }
                isAffirmativeCallConfirmation(message) -> {
                    pendingSmsConfirmation = null
                    pendingSmsToSend = draft
                    status = "D'accord. J'envoie le SMS à ${draft.label}."
                }
                else -> {
                    status = "Je n'envoie rien. Dis oui pour envoyer le SMS à ${draft.label}, ou non pour annuler."
                }
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        pendingSmsRecipient?.let { recipient ->
            if (isNegativeCallConfirmation(message) || normalizeContactName(message) in setOf("annule", "annuler", "laisse tomber")) {
                pendingSmsRecipient = null
                status = "D'accord. La rédaction du SMS est annulée."
            } else {
                val body = rawMessage.trim().trimEnd('.', '!', '?', ',')
                if (body.isBlank() || normalizeCallConfirmation(body) in setOf("oui", "non", "ok")) {
                    status = "Dis-moi le texte à envoyer à ${recipient.label}."
                } else {
                    pendingSmsRecipient = null
                    pendingSmsConfirmation = PendingSmsConfirmation(recipient.number, recipient.label, body)
                    status = "Je vais envoyer à ${recipient.label} : « $body ». Dis oui pour envoyer ou non pour annuler."
                }
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val smsSendPrefixes = listOf(
            "envoie un sms a ", "envoie un message a ", "envoie sms a ", "envoie message a ",
            "envoyer un sms a ", "envoyer un message a ", "envoie un sms au ", "envoie un message au ",
            "envoyer un sms au ", "envoyer un message au "
        )
        val smsSendPrefix = smsSendPrefixes.firstOrNull { normalizedQuestion.startsWith(it) }
        if (smsSendPrefix != null) {
            val requestedTarget = normalizedQuestion.removePrefix(smsSendPrefix).trim()
            val contact = phoneBookContacts.firstOrNull { contactNameMatches(requestedTarget, it.name) }
            val numericTarget = requestedTarget.replace(Regex("[^0-9+]"), "")
            val target = when {
                contact != null -> PendingSmsRecipient(contact.phone, contact.name)
                numericTarget.matches(Regex("""(?:\+?\d{3,})""")) -> PendingSmsRecipient(numericTarget, numericTarget)
                else -> null
            }
            if (target == null || target.number.isBlank()) {
                status = "Je n'ai pas trouvé ce destinataire dans tes contacts. Donne-moi un numéro complet ou ouvre Messages."
            } else {
                pendingSmsRecipient = target
                status = "Quel texte veux-tu envoyer à ${target.label} ?"
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val smsReadPrefixes = listOf(
            "lis les messages de ", "lis les sms de ", "lis les messages ", "lis les sms "
        )
        val smsReadPrefix = smsReadPrefixes.firstOrNull { normalizedQuestion.startsWith(it) }
        val readMessages = normalizedQuestion in setOf(
            "lis mes messages", "lis mes sms", "lis les derniers messages", "lis les derniers sms",
            "lis mon dernier message", "lis mon dernier sms", "ecoute mes messages", "ecoute mes sms"
        )
        if (readMessages || smsReadPrefix != null) {
            val opened = SenshinMessagesLauncher.openInbox(context)
            val requestedName = smsReadPrefix?.let { normalizedQuestion.removePrefix(it).trim() }.orEmpty()
            status = when {
                !opened -> "Impossible d'ouvrir l'application Messages du téléphone."
                requestedName.isNotBlank() -> "J'ouvre Messages. Sélectionne la conversation de $requestedName pour écouter ou lire ses messages."
                else -> "J'ouvre ton application Messages. Tes conversations restent dans cette application."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        // Open the phone's own SoundRecorder through Android's documented action.
        val startRecorder = normalizedQuestion in setOf(
            "enregistre", "commence l enregistrement", "demarre l enregistrement",
            "lance l enregistrement", "enregistre la conversation", "enregistre ma voix",
            "demarre un enregistrement", "lance un enregistrement vocal"
        ) || normalizedQuestion.startsWith("enregistre ma voix ") ||
            normalizedQuestion.startsWith("lance un enregistrement")
        if (startRecorder) {
            // Senshinia owns the recording session. Opening the OEM Dictaphone without
            // starting capture was the previous failure mode.
            voiceSessionActive = false
            pendingMicrophoneMode = "command"
            val recorderPrefs = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
            recorderPrefs.edit()
                .putBoolean("recorder_active", true)
                .putString("recorder_start_state", "STARTING")
                .putLong("recorder_requested_at", System.currentTimeMillis())
                .apply()
            if (wakeWordEnabled && !microphoneManuallyDisabled) WakeWordService.pause(context)
            status = "Je démarre le Dictaphone Senshinia. Tu pourras mettre en pause, reprendre et arrêter depuis l'onglet Audio ou la notification."
            chat.add(ChatMessage(false, status))
            speakThen(status) {
                try {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        throw SecurityException("L'autorisation du microphone n'est pas accordée.")
                    }
                    SenshinRecorderService.start(context)
                    status = "Demande de démarrage envoyée. La notification Senshinia confirmera que le microphone enregistre réellement."
                    chat.add(ChatMessage(false, status))
                } catch (error: Exception) {
                    recorderPrefs.edit()
                        .putBoolean("recorder_active", false)
                        .putString("recorder_start_state", "FAILED_TO_START")
                        .apply()
                    status = "L'enregistrement n'a pas démarré : ${error.message ?: "service microphone indisponible"}."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    if (wakeWordEnabled && !microphoneManuallyDisabled) WakeWordService.resume(context)
                }
            }
            return
        }

        // Conversational Google Calendar reminder wizard. "Rappel" here
        // means an event in the user's calendar, not a standalone timer.
        if (calendarFlowStep != CalendarFlowStep.NONE) {
            val answer = normalizeContactName(message)
            if (answer in setOf("annule", "annuler", "stop", "laisse tomber", "abandonne")) {
                calendarFlowStep = CalendarFlowStep.NONE
                calendarDatePhrase = ""
                calendarStartMillis = 0L
                calendarEventTitle = ""
                calendarReminderOffsets = emptyList()
                status = "D'accord, je n'ai rien ajouté dans ton agenda."
                chat.add(ChatMessage(false, status))
                speak(status)
                return
            }

            val affirmative = answer in setOf("oui", "ouais", "ok", "d accord", "bien sur", "volontiers")
            val negative = answer in setOf("non", "non merci", "pas besoin", "c est tout", "c est bon", "ca suffit")
            when (calendarFlowStep) {
                CalendarFlowStep.DATE -> {
                    val hasDate = Regex("""\b(?:aujourd hui|demain|apres demain|lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\b""").containsMatchIn(answer) ||
                        Regex("""\b(?:le )?\d{1,2}(?:er)?\s+(?:janvier|fevrier|mars|avril|mai|juin|juillet|aout|septembre|octobre|novembre|decembre)\b""").containsMatchIn(answer) ||
                        Regex("""\b\d{1,2}/\d{1,2}(?:/\d{2,4})?\b""").containsMatchIn(answer)
                    if (!hasDate) {
                        status = "Je n'ai pas reconnu le jour. Dis-moi par exemple demain, lundi ou le 12 janvier."
                    } else {
                        calendarDatePhrase = message
                        val target = parseFrenchDateTimeMillis(message)
                        if (target != null && target > System.currentTimeMillis()) {
                            calendarStartMillis = target
                            calendarFlowStep = CalendarFlowStep.TITLE
                            status = "Quel est le titre du rappel ?"
                        } else if (target != null) {
                            status = "Cette date et cette heure sont déjà passées. Donne-moi un moment dans le futur."
                        } else {
                            calendarFlowStep = CalendarFlowStep.TIME
                            status = "À quelle heure ? Par exemple 8 h 30."
                        }
                    }
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                CalendarFlowStep.TIME -> {
                    val target = parseFrenchDateTimeMillis(calendarDatePhrase + " " + message)
                    if (target == null) {
                        status = "Je n'ai pas reconnu l'heure. Donne-moi une heure précise, par exemple 8 h 30."
                    } else if (target <= System.currentTimeMillis()) {
                        status = "Cette date et cette heure sont déjà passées. Donne-moi un moment dans le futur."
                        calendarFlowStep = CalendarFlowStep.DATE
                        calendarDatePhrase = ""
                    } else {
                        calendarStartMillis = target
                        calendarFlowStep = CalendarFlowStep.TITLE
                        status = "Quel est le titre du rappel ?"
                    }
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                CalendarFlowStep.TITLE -> {
                    val title = message.trim().trimEnd('.', '!', '?', ',')
                        .replace(Regex("""(?i)^(?:c'est|c est|ce sera|intitule|titre)\s+"""), "")
                        .trim()
                    if (title.isBlank() || answer in setOf("oui", "non", "je sais pas")) {
                        status = "Donne-moi le titre de ce que tu veux noter dans ton agenda."
                    } else {
                        calendarEventTitle = title
                        calendarReminderOffsets = emptyList()
                        calendarFlowStep = CalendarFlowStep.REMINDER
                        status = "Combien de temps avant veux-tu recevoir ton premier rappel ? Par exemple 5 minutes, 1 heure ou 1 jour. Tu peux dire « aucun » si tu ne veux pas d'alerte."
                    }
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                CalendarFlowStep.REMINDER -> {
                    val noReminder = answer in setOf("aucun", "aucune", "sans rappel", "pas de rappel", "non")
                    val offsets = parseSpokenCalendarReminderOffsets(message)
                    when {
                        noReminder && calendarReminderOffsets.isEmpty() -> {
                            calendarFlowStep = CalendarFlowStep.CONFIRM
                            val dateLabel = java.time.Instant.ofEpochMilli(calendarStartMillis)
                                .atZone(java.time.ZoneId.systemDefault())
                                .format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH:mm", Locale.FRANCE))
                            status = "Je vais ajouter « $calendarEventTitle » dans ton agenda, le $dateLabel, sans notification. Je l'enregistre ?"
                        }
                        offsets.isEmpty() -> {
                            status = "Je n'ai pas compris le délai. Dis par exemple 5 minutes, 30 minutes ou 1 heure."
                        }
                        else -> {
                            calendarReminderOffsets = (calendarReminderOffsets + offsets).distinct().sortedDescending()
                            calendarFlowStep = CalendarFlowStep.ANOTHER_REMINDER
                            status = "C'est noté : ${offsets.joinToString(" et ") { formatCalendarReminderOffset(it) }} avant. Veux-tu ajouter un autre rappel ?"
                        }
                    }
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                CalendarFlowStep.ANOTHER_REMINDER -> {
                    val additionalOffsets = parseSpokenCalendarReminderOffsets(message)
                    when {
                        additionalOffsets.isNotEmpty() -> {
                            calendarReminderOffsets = (calendarReminderOffsets + additionalOffsets).distinct().sortedDescending()
                            status = "C'est noté. Veux-tu ajouter un autre rappel ?"
                        }
                        affirmative -> {
                            calendarFlowStep = CalendarFlowStep.REMINDER
                            status = "Quel délai supplémentaire veux-tu ?"
                        }
                        negative -> {
                            calendarFlowStep = CalendarFlowStep.CONFIRM
                            val dateLabel = java.time.Instant.ofEpochMilli(calendarStartMillis)
                                .atZone(java.time.ZoneId.systemDefault())
                                .format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH:mm", Locale.FRANCE))
                            val reminderLabel = if (calendarReminderOffsets.isEmpty()) "sans notification"
                                else calendarReminderOffsets.joinToString(" et ") { formatCalendarReminderOffset(it) } + " avant"
                            status = "Récapitulatif : « $calendarEventTitle », le $dateLabel, avec $reminderLabel. Je l'enregistre dans ton agenda ?"
                        }
                        else -> status = "Réponds oui pour ajouter un autre délai, ou non si tu as terminé."
                    }
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                CalendarFlowStep.CONFIRM -> {
                    if (affirmative) {
                        val draft = SenshinCalendarDraft(
                            title = calendarEventTitle,
                            startMillis = calendarStartMillis,
                            endMillis = calendarStartMillis + 60L * 60L * 1000L,
                            reminderMinutes = calendarReminderOffsets
                        )
                        calendarFlowStep = CalendarFlowStep.NONE
                        calendarDatePhrase = ""
                        calendarStartMillis = 0L
                        calendarEventTitle = ""
                        calendarReminderOffsets = emptyList()
                        submitCalendarDraft(draft)
                    } else if (negative) {
                        calendarFlowStep = CalendarFlowStep.NONE
                        calendarDatePhrase = ""
                        calendarStartMillis = 0L
                        calendarEventTitle = ""
                        calendarReminderOffsets = emptyList()
                        status = "D'accord, je n'ai rien enregistré dans ton agenda."
                        chat.add(ChatMessage(false, status))
                        speak(status)
                    } else {
                        status = "Je n'ai pas compris. Dis oui pour enregistrer l'événement, ou non pour annuler."
                        chat.add(ChatMessage(false, status))
                        speak(status)
                    }
                    return
                }
                CalendarFlowStep.NONE -> Unit
            }
        }

        val asksCreator = listOf(
            "qui est ton createur", "qui est le createur", "qui t a cree",
            "qui t a concu", "qui t a developpe", "ton createur", "ton developpeur"
        ).any { normalizedQuestion.contains(it) }
        if (asksCreator) {
            status = "Mon créateur est Caserta Lino. Je suis Senshinia, son assistante vocale personnelle."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val asksIntroduction = listOf(
            "presente toi", "presente senshinia", "fais ta presentation", "parle de toi",
            "qui es tu", "qu est ce que tu es", "c est quoi senshinia", "a quoi tu sers",
            "que fais tu", "c est quoi ton role", "quel est ton role", "comment ca marche", "comment tu marches",
            "explique senshinia", "explique ton fonctionnement",
            "comment tu fonctionnes", "comment fonctionne senshinia"
        ).any { normalizedQuestion.contains(it) }
        if (asksIntroduction) {
            status = "Je suis Senshinia, l'assistante vocale personnelle conçue par Caserta Lino. Je suis là pour aider à organiser le service : je peux programmer les rondes sur une plage horaire et arrêter les rappels à l'heure de fin, prendre des notes pour la main courante, créer des rappels et gérer une liste de tâches. Avec les autorisations nécessaires, je peux aussi consulter l'agenda, passer des appels après confirmation, ouvrir un itinéraire et contrôler la musique. Je peux répondre à des questions grâce au modèle d'intelligence artificielle local du téléphone lorsqu'il est disponible. Certaines fonctions dépendent des réglages, des autorisations et de la compatibilité Android. Je suis un outil d'assistance : je ne remplace ni les consignes du site ni les services de secours."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val asksEmergencyMessagePreview =
            (normalizedQuestion.contains("message") &&
                (normalizedQuestion.contains("17") ||
                    normalizedQuestion.contains("force de l ordre") ||
                    normalizedQuestion.contains("urgence"))) ||
                normalizedQuestion.contains("qu est ce que tu dis aux forces de l ordre") ||
                normalizedQuestion.contains("que diras tu aux forces de l ordre") ||
                normalizedQuestion.contains("que dis tu au 17") ||
                normalizedQuestion.contains("qu est ce que tu vas dire au 17") ||
                normalizedQuestion.contains("lis le message d urgence") ||
                normalizedQuestion.contains("ecoute le message du 17") ||
                normalizedQuestion.contains("fais ecouter le message du 17") ||
                normalizedQuestion.contains("fais moi ecouter le message d urgence") ||
                normalizedQuestion.contains("lis le message du 17")
        if (asksEmergencyMessagePreview) {
            val silentPreview = !normalizedQuestion.contains("vocal")
            val announcement = EmergencySupport.emergencyAnnouncementPreview(silentPreview)
            status = if (silentPreview) {
                "Préécoute locale du texte préparé pour une alerte physique silencieuse. Aucun appel ni SMS ne sera lancé. Android utilise son composeur système pour le 17 ; Senshinia ne peut pas garantir que ce texte sera diffusé au correspondant. $announcement"
            } else {
                "Préécoute locale du texte préparé pour une alerte vocale. Aucun appel ni SMS ne sera lancé. Android utilise son composeur système pour le 17 ; Senshinia ne peut pas garantir que ce texte sera diffusé au correspondant. $announcement"
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        // Handle commands about the one-shot physical test before generic test
        // setup and before the positive emergency-activation command.
        val mentionsEmergencyTestState = normalizedQuestion.contains("mode urgence") ||
            normalizedQuestion.contains("mode d urgence") ||
            normalizedQuestion.contains("mode test") ||
            normalizedQuestion.contains("test urgence") ||
            normalizedQuestion.contains("test d urgence") ||
            normalizedQuestion.contains("test physique")
        val asksEmergencyTestDisarm = mentionsEmergencyTestState &&
            !normalizedQuestion.contains("est ce que") &&
            !normalizedQuestion.contains("dis moi si") &&
            !normalizedQuestion.contains("savoir si") &&
            !normalizedQuestion.contains("verifie si") &&
            listOf("desactive", "desarmer", "annule", "arrete", "stoppe", "coupe").any {
                normalizedQuestion.contains(it)
            }
        if (asksEmergencyTestDisarm) {
            val wasArmed = EmergencySupport.isOneShotPhysicalTestArmed()
            val wasWaitingForRecipient = awaitingEmergencyTestRecipient
            awaitingEmergencyTestRecipient = false
            pendingEmergencyTestRecipientCommand = ""
            EmergencySupport.disarmOneShotPhysicalTest()
            status = if (wasArmed || wasWaitingForRecipient) {
                "Mode test physique d'urgence désactivé. Aucun appel ni SMS de test ne sera lancé par le prochain appui."
            } else {
                "Aucun mode test physique n'était armé. Cette commande ne peut pas arrêter une alerte réelle ni raccrocher un appel déjà lancé."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val asksEmergencyTestStatus = mentionsEmergencyTestState && (
            listOf("etat", "statut", "en cours").any { normalizedQuestion.contains(it) } ||
                normalizedQuestion.contains("est ce que") ||
                normalizedQuestion.contains("dis moi si") ||
                normalizedQuestion.contains("savoir si") ||
                normalizedQuestion.contains("verifie si") ||
                listOf("active", "actif", "arme", "desactive").any { normalizedQuestion.endsWith(it) } ||
                normalizedQuestion.endsWith("ou pas")
        )
        if (asksEmergencyTestStatus) {
            val armedLabel = EmergencySupport.oneShotPhysicalTestLabel()
            status = when {
                awaitingEmergencyTestRecipient ->
                    "État du test physique : préparation en cours. J'attends encore le numéro personnel du destinataire ; aucun geste de test n'est armé."
                EmergencySupport.isOneShotPhysicalTestArmed() ->
                    "État du test physique : ACTIVÉ et armé une seule fois pour ${armedLabel ?: "le contact choisi"}. Le prochain maintien de cinq secondes sur Volume + du téléphone appellera uniquement ce contact et enverra un SMS marqué TEST. Le test se désarme après ce geste. Aucun secours ne sera contacté."
                else ->
                    "État du test physique : DÉSACTIVÉ, aucun test n'est armé. Attention : sans test armé, un maintien de cinq secondes sur Volume + du téléphone déclenche le vrai scénario d'urgence."
            }
            status = "Je vérifie le mode test physique, pas l'état d'une alerte réelle. $status"
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        // Accept natural variants such as "test appel d'urgence",
        // "fais un test d'appel d'urgence" and "teste le bouton d'urgence".
        val mentionsTest = command.split(Regex("[^a-z0-9]+"))
            .any { it in setOf("test", "tests", "tester", "teste", "testes") }
        val mentionsEmergencyTestTarget = command.contains("urgence") ||
            command.contains("appel") || command.contains("bouton") ||
            command.contains("volume") || command.contains("pause")
        val asksPhysicalEmergencyTest = mentionsTest && mentionsEmergencyTestTarget
        if (asksPhysicalEmergencyTest) {
            EmergencySupport.disarmOneShotPhysicalTest()
            awaitingEmergencyTestRecipient = true
            pendingEmergencyTestRecipientCommand = ""
            pendingCall = null
            voiceSessionActive = true
            status = "D'accord, c'est un test. Quel numéro veux-tu appeler ? Dis Mamie, Anna, Maman, Papa, un nom enregistré dans tes contacts, ou dicte directement un numéro personnel."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        if (awaitingEmergencyTestRecipient) {
            if (command in setOf("annule", "non", "stop", "laisse tomber")) {
                awaitingEmergencyTestRecipient = false
                status = "D'accord, aucun test ne sera lancé."
                chat.add(ChatMessage(false, status))
                speak(status)
                return
            }

            val config = EmergencySupport.loadConfig(context)
            val requested = normalizeContactName(command)
            var targetNumber = ""
            var targetLabel = ""

            when {
                requested.contains("mamie") || requested.contains("meme") || requested.contains("grand mere") || requested.contains("grand maman") -> {
                    targetNumber = config.grandmotherPhone
                    targetLabel = config.grandmotherName.ifBlank { "Mamie" }
                }
                requested.contains("maman") || requested.contains("mere") -> {
                    targetNumber = config.motherPhone
                    targetLabel = config.motherName.ifBlank { "Maman" }
                }
                requested.contains("papa") || requested.contains("pere") -> {
                    targetNumber = config.fatherPhone
                    targetLabel = config.fatherName.ifBlank { "Papa" }
                }
                requested.contains("anna") -> {
                    targetNumber = config.annaPhone
                    targetLabel = config.annaName.ifBlank { "Anna" }
                }
                requested.contains("contact de test") || requested == "contact test" -> {
                    targetNumber = config.testPhone
                    targetLabel = config.testName.ifBlank { "contact de test" }
                }
            }

            if (targetNumber.filter(Char::isDigit).length < 6 && phoneContactsAccessGranted) {
                val phoneContact = phoneBookContacts.firstOrNull { contactNameMatches(command, it.name) }
                if (phoneContact != null) {
                    targetNumber = phoneContact.phone
                    targetLabel = phoneContact.name
                }
            }

            if (targetNumber.filter(Char::isDigit).length < 6) {
                val spokenNumber = Regex("""\+?\d[\d .()-]{5,}\d""").find(message)?.value
                if (!spokenNumber.isNullOrBlank()) {
                    targetNumber = spokenNumber.filter { it.isDigit() || it == '+' }
                    targetLabel = "numéro dicté"
                }
            }

            if (targetNumber.filter(Char::isDigit).length < 6 && !phoneContactsAccessGranted &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED &&
                !pendingEmergencyTestRecipientCommand.contentEquals(message)
            ) {
                pendingEmergencyTestRecipientCommand = message
                status = "Je peux chercher ce nom dans tes contacts. Autorise l'accès au répertoire, ou dicte directement le numéro."
                chat.add(ChatMessage(false, status))
                speak(status)
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                return
            }

            if (targetNumber.filter(Char::isDigit).length < 6) {
                status = "Je ne trouve pas ce numéro. Enregistre le numéro de Mamie dans les paramètres d'urgence, choisis son contact dans le répertoire, ou dicte un numéro personnel complet."
                chat.add(ChatMessage(false, status))
                speak(status)
                return
            }

            val armed = EmergencySupport.armOneShotPhysicalTest(context, targetNumber, targetLabel)
            awaitingEmergencyTestRecipient = !armed
            voiceSessionActive = !armed
            status = if (armed) {
                "Test prêt pour $targetLabel. Le prochain maintien de cinq secondes sur Volume + du téléphone appellera uniquement ce numéro et lui enverra un SMS de test. Les écouteurs ne déclenchent pas le mode urgence. Aucun secours ne sera contacté. Pour annuler, dis « annule le test »."
            } else {
                "Je n'ai pas armé le test. Le numéro doit être un numéro personnel valide, jamais un numéro de secours. Choisis un autre contact ou dicte un autre numéro."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val emergencyIntent = (command.contains("mode urgence") || normalizedQuestion.contains("mode d urgence")) &&
            !listOf("desactive", "desarmer", "annule", "arrete", "stoppe", "ne lance pas", "ne declenche pas").any {
                normalizedQuestion.contains(it)
            } &&
            (command.contains("active") || command.contains("déclenche") || command.contains("declenche") ||
                command.contains("lance") || command.contains("enclenche") || command == "mode urgence")
        if (emergencyIntent) {
            pendingCall = null
            voiceSessionActive = false
            context.stopService(Intent(context, WakeWordService::class.java))
            EmergencySupport.triggerVoiceEmergency(context)
            status = "Urgence déclenchée. Le téléphone Android prépare le 17 ; appuie sur Appeler. Senshinia transmet séparément les alertes et la position disponible aux contacts configurés."
            chat.add(ChatMessage(false, status))
            spokenReply = status
            return
        }
        // A fresh, explicit emergency request takes priority over an older pending
        // contact confirmation and is dispatched immediately when spoken.
        if (explicitEmergencyTarget != null) {
            requestCall(
                explicitEmergencyTarget.number,
                explicitEmergencyTarget.label,
                immediateEmergency = fromVoice
            )
            return
        }
        if (pendingCall != null) {
            when {
                isNegativeCallConfirmation(command) -> {
                    pendingCall = null
                    voiceSessionActive = false
                    status = "Appel annulé. Aucun numéro n'a été composé."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
                isAffirmativeCallConfirmation(command) -> confirmPendingCall()
                else -> {
                    // A recognition fragment that is not a clear yes/no must not
                    // cancel the pending call. The voice listener will quietly retry.
                    status = "Je n'ai pas reconnu ta réponse. Dis oui pour appeler ou non pour annuler."
                    chat.add(ChatMessage(false, status))
                    if (!fromVoice) speak(status)
                }
            }
            return
        }

        val requestedContactName = if (command.startsWith("appelle ")) {
            command.removePrefix("appelle").trim()
                .replace(Regex("""^(?:moi |mon |ma |mes |le |la |les )"""), "")
                .replace(Regex("""\s+(?:s'il te plait|s il te plait|stp|svp)$"""), "")
        } else ""
        val explicitForcesDeLOrdreRequest = forcesDeLOrdreRequest ||
            (command.startsWith("appelle ") && (
                normalizedQuestion.contains("forces de l ordre") ||
                    normalizedQuestion.contains("force de l ordre")
            ))
        val namedPhoneBookContact = if (command.startsWith("appelle ") && !explicitForcesDeLOrdreRequest) {
            phoneBookContacts.firstOrNull { contactNameMatches(requestedContactName, it.name) }
                ?: if (normalizeContactName(requestedContactName) in setOf(
                    "scene chinoise", "la scene chinoise", "une scene chinoise"
                )) {
                    // Context-only recognition correction: "appelle scène chinoise" can
                    // refer to the saved contact Shenzhen. A real contact must exist, and
                    // requestCall still requires the user's spoken confirmation.
                    phoneBookContacts.firstOrNull { normalizeContactName(it.name) == "shenzhen" }
                } else null
        } else null

        // Contacts are resolved before service keywords. A saved entry named "Police",
        // "Gendarmerie", "Police municipale", etc. is still a personal address-book
        // target; only unmatched explicit service requests reach the emergency dialer.
        if (namedPhoneBookContact != null) {
            requestCall(namedPhoneBookContact.phone, namedPhoneBookContact.name)
            return
        }

        val asksMunicipalPolice = command.startsWith("appelle ") &&
            normalizedQuestion.contains("police municipal")
        if (asksMunicipalPolice) {
            if (!phoneContactsAccessGranted) {
                pendingContactCommand = message
                status = "Autorise l'accès à tes contacts pour retrouver la police municipale enregistrée."
                chat.add(ChatMessage(false, status))
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                return
            }
            val municipalContact = phoneBookContacts.firstOrNull {
                contactNameMatches("police municipale", it.name)
            }
            if (municipalContact != null) {
                requestCall(municipalContact.phone, municipalContact.name)
            } else {
                status = "Je ne trouve pas Police municipale dans les contacts de ton téléphone."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
            return
        }

        if (command.startsWith("appelle ") && !phoneContactsAccessGranted) {
            pendingContactCommand = message
            status = "Autorise l'accès à tes contacts pour trouver le nom demandé."
            chat.add(ChatMessage(false, status))
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            return
        }

        val deleteTaskMatch = Regex("(?i)^(?:supprime la tâche|supprime la tache|retire de ma liste)\\s+(.+)$")
            .find(command)
        if (deleteTaskMatch != null) {
            val target = normalizeContactName(deleteTaskMatch.groupValues[1])
            val updated = tasks.filterNot { normalizeContactName(it.label).contains(target) }
            if (updated.size < tasks.size && persistTasks(context, updated)) {
                tasks.clear()
                tasks.addAll(updated)
                status = "Tâche supprimée de ta liste."
            } else status = "Je ne trouve pas cette tâche dans ta liste."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val cancelPersonalReminder = command.contains("rappel") &&
            !command.contains("ronde") &&
            listOf("annule", "annuler", "supprime", "efface", "arrete", "stoppe").any { command.contains(it) }
        if (cancelPersonalReminder) {
            val cancelled = cancelOneShotReminder(context)
            status = if (cancelled) "Ton rappel personnel a été annulé."
                else "Aucun rappel personnel en attente n'a été trouvé."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val oneShotRoundDelay = if (
            command.contains("ronde") && command.contains("dans") &&
            !Regex("\b(?:toutes les|tous les|chaque)\b").containsMatchIn(command)
        ) extractDurationMinutes(command)?.takeIf { it <= 1440 } else null
        if (oneShotRoundDelay != null) {
            val scheduled = scheduleOneShotReminder(context, oneShotRoundDelay, "C'est l'heure d'effectuer ta ronde.")
            status = if (scheduled) {
                "Un seul rappel de ronde est programmé dans $oneShotRoundDelay minute(s). Aucun planning répétitif n'a été créé."
            } else {
                "Je n'ai pas pu programmer le rappel de ronde. Vérifie les autorisations Alarmes et rappels."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val roundRange = parseRoundTimeRange(command)
        val roundIntervalMarker = Regex("""\b(?:toutes les|tous les|chaque)\b""").find(command)
        val roundInterval = roundIntervalMarker?.let {
            extractDurationMinutes(command.substring(it.range.last + 1))
        }
        if (roundInterval != null && roundRange != null &&
            (command.contains("ronde") || command.contains("rondes") || command.contains("rappel"))
        ) {
            if (roundInterval !in 1..1440) {
                status = "L'intervalle de ronde doit être compris entre 1 minute et 24 heures."
                chat.add(ChatMessage(false, status))
                speak(status)
            } else {
                startWindowedRounds(roundInterval, roundRange.startMinute, roundRange.endMinute)
            }
            return
        }

        val absoluteReminderTarget = if (
            command.startsWith("rappelle") || command.startsWith("préviens") || command.startsWith("previens")
        ) parseFrenchDateTimeMillis(message) else null
        if (absoluteReminderTarget != null) {
            val label = extractSpokenReminderLabel(message)
            val scheduled = scheduleOneShotReminderAt(context, absoluteReminderTarget, label)
            status = if (scheduled) {
                val notificationWarning = if (androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) ""
                    else " Attention : les notifications Senshinia sont désactivées sur Android."
                "C'est noté. Je te rappellerai : $label.$notificationWarning"
            } else {
                "Cette heure est déjà passée ou le rappel n'a pas pu être programmé. Donne-moi une heure future."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val isCalendarReadRequest = command.contains("qu'est-ce que j'ai aujourd'hui") ||
            command.contains("qu est ce que j ai aujourd hui") ||
            command.contains("mes rendez-vous aujourd'hui") ||
            command.contains("mes rendez vous aujourd hui") ||
            command.contains("quels sont mes rendez-vous") ||
            command.contains("quels sont mes rendez vous")
        if (isCalendarReadRequest) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
                status = SenshinDeviceActions.todayAgenda(context)
                chat.add(ChatMessage(false, status))
                speak(status)
            } else {
                status = "Autorise l'accès à ton agenda pour que je puisse lire tes événements."
                chat.add(ChatMessage(false, status))
                speak(status)
                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            }
            return
        }

        val isCalendarCreateRequest = listOf(
            "ajoute un événement", "ajoute un evenement",
            "ajoute un rendez-vous", "ajoute un rendez vous", "ajoute rendez-vous", "ajoute rdv", "ajoute un rdv",
            "ajoute rendez vous", "ajoute un événement dans mon agenda", "ajoute un evenement dans mon agenda",
            "ajoute à mon agenda", "ajoute a mon agenda", "ajoute dans mon agenda",
            "crée un événement", "cree un evenement", "crée un rendez-vous", "cree un rendez vous",
            "planifie un rendez-vous", "planifie un rendez vous", "planifie un événement", "planifie un evenement",
            "programme un rendez-vous", "programme un rendez vous",
            "mets dans mon agenda", "inscris dans mon agenda"
        ).any { command.startsWith(it) } ||
            listOf("mets moi un rappel", "met moi un rappel", "mets un rappel", "met un rappel").any { normalizedQuestion.startsWith(it) }
        if (isCalendarCreateRequest) {
            calendarFlowStep = CalendarFlowStep.DATE
            calendarDatePhrase = ""
            calendarStartMillis = 0L
            calendarEventTitle = ""
            calendarReminderOffsets = emptyList()
            status = "Bien sûr. Pour quand veux-tu ce rappel dans ton agenda ?"
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        // GPS is Waze by default. Google Maps is selected only when the user says
        // "Google Maps" explicitly; this keeps the short command "ouvre le GPS" predictable.
        val googleMapsRequest = normalizedQuestion.contains("google maps")
        val navigationPrefixes = listOf(
            "mets le gps pour aller a ", "mets gps pour aller a ",
            "mets le gps pour ", "mets gps pour ", "mets le gps vers ", "mets gps vers ",
            "mets le gps a ", "mets gps a ",
            "lance le gps pour aller a ", "lance gps pour aller a ",
            "lance le gps pour ", "lance gps pour ", "lance le gps vers ", "lance gps vers ",
            "lance le gps a ", "lance gps a ",
            "ouvre le gps pour aller a ", "ouvre gps pour aller a ",
            "ouvre le gps pour ", "ouvre gps pour ", "ouvre le gps vers ", "ouvre gps vers ",
            "ouvre le gps a ", "ouvre gps a ", "mets le trajet vers ",
            "gps pour aller a ", "gps pour ", "gps vers ", "gps jusqu a ", "gps a ",
            "lance un gps pour ", "lance un gps vers ", "mets un gps pour ",
            "lance l itineraire vers ", "lance l itineraire a ", "lance un itineraire vers ",
            "mets l itineraire vers ", "mets l itineraire a ", "mets un itineraire vers ",
            "calcule l itineraire vers ", "calcule un itineraire vers ",
            "mets le trajet vers ", "lance le trajet vers ",
            "ouvre la navigation vers ", "lance la navigation vers ",
            "itineraire google maps pour ", "itineraire google maps vers ",
            "itineraire waze pour ", "itineraire waze vers ",
            "itineraire pour ", "itineraire vers ", "itineraire jusqu a ",
            "navigue sur google maps vers ", "navigue sur waze vers ",
            "navigue vers ", "navigue a ",
            "emmene moi a ", "emmene moi chez ", "emmene moi jusqu a ",
            "amene moi a ", "amene moi chez ", "ramene moi a ", "ramene moi chez ",
            "conduis moi a ", "conduis moi chez ",
            "va vers ", "va a ", "va chez ", "va au ", "va aux ",
            "guide moi vers ",
            "ouvre google maps vers ", "ouvre maps vers ",
            "ouvre waze vers ", "ouvre waze pour ",
            "lance google maps vers ", "lance google maps pour ",
            "lance waze vers ", "lance waze pour ",
            "waze vers ", "waze pour "
        )
        val navigationPrefix = navigationPrefixes.firstOrNull { normalizedQuestion.startsWith(it) }
        val openGpsOnly = normalizedQuestion in setOf(
            "ouvre le gps", "ouvre gps", "lance le gps", "lance gps",
            "mets le gps", "mets gps", "ouvre la navigation", "lance la navigation",
            "ouvre waze", "lance waze"
        )
        if (navigationPrefix != null || openGpsOnly) {
            var destination = navigationPrefix?.let {
                normalizedQuestion.removePrefix(it).trim()
            }.orEmpty()
            destination = destination
                .replace(Regex("""\s+(?:s il te plait|stp|svp)$"""), "")
                .replace(Regex("""\s+(?:avec|sur|dans)\s+(?:waze|google maps)$"""), "")
                .trim()
            destination = when (destination) {
                "la maison", "ma maison", "chez moi", "mon domicile", "domicile" -> "maison"
                "mon travail", "au travail", "mon bureau", "au bureau", "bureau" -> "travail"
                "avenue 83", "l avenue 83", "a l avenue 83",
                "centre commercial avenue 83", "centre commercial l avenue 83" ->
                    "Avenue 83, La Valette-du-Var, France"
                else -> if (destination.contains("avenue 83")) {
                    "Avenue 83, La Valette-du-Var, France"
                } else destination
            }
            val preferWaze = !googleMapsRequest
            val destinationLabel = destination.ifBlank { "la carte" }
            status = if (preferWaze) {
                if (destination.isBlank()) "J'ouvre Waze." else "Je prépare Waze vers $destinationLabel."
            } else {
                if (destination.isBlank()) "J'ouvre Google Maps." else "Je prépare Google Maps vers $destinationLabel."
            }
            chat.add(ChatMessage(false, status))
            speakThen(status) {
                val result = SenshinDeviceActions.openNavigation(
                    context,
                    destination.ifBlank { null },
                    preferWaze
                )
                status = result
                chat.add(ChatMessage(false, result))
                speak(result)
            }
            return
        }

        val explicitPlaylistUri = Regex(
            """^(?:lance|ouvre|joue)\s+(spotify:playlist:[A-Za-z0-9]+|https?://open\.spotify\.com/playlist/[A-Za-z0-9]+.*)$"""
        ).find(command)?.groupValues?.get(1)
        val personalPlaylistRequest = SpotifyPersonalLibrary.parseVoiceRequest(command)
        if (!explicitPlaylistUri.isNullOrBlank()) {
            status = "Je transmets cette playlist à Spotify pour lancer la lecture."
            chat.add(ChatMessage(false, status))
            SpotifyRemotePlayback.playPlaylist(context, spotifyClientId, explicitPlaylistUri) { success, result ->
                status = if (success) "Lecture Spotify démarrée." else result
                chat.add(ChatMessage(false, status))
                // Spotify App Remote starts playback without taking the screen.
                // Keep the app that was already visible (typically Waze) in front.
                speakMusicReply(status)
            }
            return
        }
        if (personalPlaylistRequest != null) {
            if (spotifyClientId.isBlank()) {
                status = "Pour chercher dans tes playlists et lancer directement la lecture, renseigne le Client ID Spotify dans Paramètres > Spotify."
                chat.add(ChatMessage(false, status))
                speakMusicReply(status)
                return
            }
            if (personalPlaylistRequest.query.isBlank()) {
                status = "Quel est le nom de la playlist que tu veux chercher ou lancer ?"
                chat.add(ChatMessage(false, status))
                speakMusicReply(status)
                return
            }
            status = if (personalPlaylistRequest.searchOnly) {
                "Je cherche dans ta bibliothèque Spotify."
            } else {
                "Je retrouve ta playlist dans ta bibliothèque Spotify."
            }
            chat.add(ChatMessage(false, status))
            SpotifyPersonalLibrary.searchAndPlay(context, spotifyClientId, personalPlaylistRequest) { result ->
                status = result
                chat.add(ChatMessage(false, result))
                // Playback is remote; do not bring Spotify over the navigation app.
                // The normal end-of-turn handoff returns to the previous foreground app.
                speakMusicReply(result)
            }
            return
        }

        // Volume voice commands target only the music stream, not calls or ringtone.
        val normalizedVolumeCommand = normalizedQuestion
        val mentionsMusicVolume = Regex("""\b(?:volume|son|musique|spotify|audio|lecteur)\b""")
            .containsMatchIn(normalizedVolumeCommand) ||
            normalizedVolumeCommand.contains("plus fort") ||
            normalizedVolumeCommand.contains("moins fort")
        val standaloneVolumePhrase = Regex(
            """^(?:(?:monte|monter|augmente|augmenter|hausse|baisse|baisser|diminue|diminuer|reduis|reduire)(?: un peu| legerement| beaucoup| enormement| fortement)?)$"""
        ).matches(normalizedVolumeCommand)
        val requestsVolumeUp = (mentionsMusicVolume || standaloneVolumePhrase) &&
            Regex("""\b(?:monte|monter|augmente|augmenter|hausse|plus fort)\b""")
                .containsMatchIn(normalizedVolumeCommand)
        val requestsVolumeDown = (mentionsMusicVolume || standaloneVolumePhrase) &&
            Regex("""\b(?:baisse|baisser|diminue|diminuer|reduis|reduire|descends|descendre|moins fort)\b""")
                .containsMatchIn(normalizedVolumeCommand)
        if (requestsVolumeUp.xor(requestsVolumeDown)) {
            val volumeIntensity = when {
                listOf("beaucoup", "enormement", "tres fort", "a fond", "au maximum", "maximum", "au max", "fortement")
                    .any { normalizedVolumeCommand.contains(it) } -> 3
                listOf("un peu", "petit peu", "tout petit peu", "legerement", "leger")
                    .any { normalizedVolumeCommand.contains(it) } -> 1
                else -> 2
            }
            status = SenshinDeviceActions.adjustMusicVolume(
                context,
                increase = requestsVolumeUp,
                intensity = volumeIntensity
            )
            chat.add(ChatMessage(false, status))
            // The one-shot media reply closes Senshinia after TTS and restores the
            // previously visible navigation app (for example Waze) automatically.
            speakMusicReply(status)
            return
        }

        val isMusicNow = command.contains("quel morceau") || command.contains("quelle musique") ||
            command.contains("qu'est-ce qui joue") || command.contains("qu est ce qui joue") ||
            command.contains("c'est quoi la musique") || command.contains("c est quoi la musique")
        val isMusicNext = command.contains("musique suivante") || command.contains("morceau suivant") ||
            command.contains("passe la suivante") || command.contains("passe au suivant")
        val isMusicPrevious = command.contains("musique précédente") || command.contains("musique precedente") ||
            command.contains("morceau précédent") || command.contains("morceau precedent")
        val isMusicPause = command.contains("pause la musique") || command.contains("mets en pause") ||
            command.contains("arrête la musique") || command.contains("arrete la musique") ||
            command.contains("pause spotify")
        val isMusicPlay = command.contains("lance la musique") || command.contains("reprends la musique") ||
            command.contains("reprends spotify") || command.contains("lecture spotify")
        val isMusicToggle = command.contains("mets la musique") || command.contains("mets spotify")
        if (isMusicNow || isMusicNext || isMusicPrevious || isMusicPause || isMusicPlay || isMusicToggle) {
            val mediaCommand = when {
                isMusicNow -> SenshinMediaCommand.NOW
                isMusicNext -> SenshinMediaCommand.NEXT
                isMusicPrevious -> SenshinMediaCommand.PREVIOUS
                isMusicPause -> SenshinMediaCommand.PAUSE
                isMusicPlay -> SenshinMediaCommand.PLAY
                else -> SenshinMediaCommand.TOGGLE
            }
            status = SenshinDeviceActions.controlSpotify(context, mediaCommand)
            chat.add(ChatMessage(false, status))
            // PLAY, PAUSE, NEXT, PREVIOUS, TOGGLE and NOW all return to the
            // background wake mode after this single command. The reply must
            // never enqueue a delayed pause that interrupts the selected track.
            speakMusicReply(status)
            return
        }

        val openAppAlias = when {
            command.startsWith("ouvre spotify") || command.startsWith("lance spotify") -> "spotify"
            command in setOf("ouvre maps", "ouvre google maps") -> "maps"
            command in setOf("ouvre le gps", "ouvre gps", "lance le gps", "lance gps") -> "waze"
            command.startsWith("ouvre waze") || command == "lance waze" ||
                command.startsWith("démarre waze") || command.startsWith("demarre waze") ||
                command in setOf("ouvre le gps sur waze", "lance le gps sur waze", "ouvre le gps waze", "gps sur waze") -> "waze"
            command.startsWith("ouvre l'agenda") || command.startsWith("ouvre mon agenda") ||
                command.startsWith("ouvre le calendrier") || command == "ouvre agenda" -> "agenda"
            command.startsWith("ouvre l'appareil photo") || command.startsWith("ouvre la caméra") ||
                command.startsWith("ouvre la camera") -> "camera"
            command.startsWith("ouvre youtube") -> "youtube"
            command.startsWith("ouvre whatsapp") || command.startsWith("ouvre whats app") -> "whatsapp"
            command.startsWith("ouvre chatgpt") || command.startsWith("ouvre chat gpt") -> "chatgpt"
            command.startsWith("ouvre l'horloge") || command.startsWith("ouvre les alarmes") -> "horloge"
            else -> null
        }
        if (openAppAlias != null) {
            val response = when (openAppAlias) {
                "spotify" -> "J'ouvre Spotify."
                "maps" -> "J'ouvre Maps."
                "agenda" -> "J'ouvre ton agenda."
                "camera" -> "J'ouvre l'appareil photo."
                else -> "J'ouvre $openAppAlias."
            }
            status = response
            chat.add(ChatMessage(false, status))
            if (openAppAlias == "spotify") {
                speakThenMusic(status) { SenshinDeviceActions.openInstalledApp(context, openAppAlias) }
            } else {
                speakThen(status) { SenshinDeviceActions.openInstalledApp(context, openAppAlias) }
            }
            return
        }

        val isTaskAdd = command.startsWith("ajoute à ma liste") ||
            command.startsWith("ajoute a ma liste") || command.startsWith("ajoute une tâche") ||
            command.startsWith("ajoute une tache") || command.startsWith("note une tâche") ||
            command.startsWith("note une tache")
        if (isTaskAdd) {
            val label = message.replace(
                Regex("(?i)^(?:ajoute à ma liste|ajoute a ma liste|ajoute une tâche|ajoute une tache|note une tâche|note une tache)\\s*[:,]?\\s*"),
                ""
            ).trim()
            if (label.isBlank()) {
                status = "Que veux-tu ajouter à ta liste ?"
            } else {
                val updated = tasks.toMutableList().apply {
                    add(0, QuickTask(System.currentTimeMillis(), label, System.currentTimeMillis()))
                }
                if (persistTasks(context, updated)) {
                    tasks.clear()
                    tasks.addAll(updated)
                    status = "C'est ajouté à ta liste : $label."
                } else status = "Je n'ai pas pu enregistrer cette tâche."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        if (command.contains("qu'est-ce qu'il me reste à faire") ||
            command.contains("qu est ce qu il me reste a faire") ||
            command.contains("lis ma liste") || command.contains("quelles sont mes tâches") ||
            command.contains("quelles sont mes taches")) {
            val pending = tasks.filterNot { it.completed }
            status = if (pending.isEmpty()) "Ta liste est vide. Tu n'as aucune tâche en attente."
            else "Il te reste ${pending.size} tâche(s). " + pending.joinToString(". ") { it.label }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val completeTaskMatch = Regex("(?i)^(?:termine|termine la tâche|termine la tache|coche|j'ai fait)\\s+(.+)$")
            .find(command)
        if (completeTaskMatch != null) {
            val target = normalizeContactName(completeTaskMatch.groupValues[1])
            val index = tasks.indexOfFirst { !it.completed && normalizeContactName(it.label).contains(target) }
            if (index >= 0) {
                val updated = tasks.toMutableList()
                updated[index] = updated[index].copy(completed = true)
                if (persistTasks(context, updated)) {
                    tasks.clear()
                    tasks.addAll(updated)
                    status = "Tâche terminée : ${updated[index].label}."
                } else status = "Je n'ai pas pu mettre à jour ta liste."
            } else status = "Je ne trouve pas cette tâche dans ta liste."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val requestedDuration = extractDurationMinutes(command)
        val isOneShotReminder = requestedDuration != null &&
            (command.startsWith("rappelle") || command.startsWith("rappel") ||
                command.startsWith("préviens") || command.startsWith("previens")) &&
            Regex("""\b(?:dans|en)\b""").containsMatchIn(command)
        if (isOneShotReminder) {
            val minutes = requestedDuration ?: return
            val reminderText = extractRelativeReminderLabel(message)
            val scheduled = scheduleOneShotReminder(context, minutes, reminderText)
            val delayLabel = when {
                minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s)"
                minutes % 60 == 0 -> "${minutes / 60} heure(s)"
                else -> "$minutes minute(s)"
            }
            status = if (scheduled) {
                val notificationWarning = if (androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) ""
                    else " Attention : les notifications Senshinia sont désactivées sur Android."
                "Rappel programmé dans $delayLabel : $reminderText.$notificationWarning"
            } else {
                "Je n'ai pas pu programmer ce rappel. Vérifie les autorisations Alarmes et rappels."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val asksNextRoundTime = command.contains("prochaine ronde") &&
            (command.contains("combien") || command.contains("quand") ||
                command.contains("à quelle heure") || command.contains("a quelle heure"))
        if (asksNextRoundTime) {
            val nextTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
            active = prefs.getBoolean(KEY_ACTIVE, false)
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

        val isExactRoundTimingRequest =
            (command.contains("à l'heure") || command.contains("a l'heure") ||
                command.contains("au moment de la ronde") || command.contains("sans avance")) &&
            (command.contains("ronde") || command.contains("rappel")) &&
            (command.contains("préviens") || command.contains("previens") ||
                command.contains("alerte") || command.contains("rappelle"))
        if (isExactRoundTimingRequest) {
            updateRoundAdvance(0)
            status = "C'est réglé. La notification sonnera exactement à l'heure de chaque ronde."
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }

        val isAdvanceRequest = requestedDuration != null && command.contains("avant") &&
            (command.contains("préviens") || command.contains("previens") ||
                command.contains("alerte") || command.contains("rappelle"))
        if (isAdvanceRequest) {
            val minutes = requestedDuration ?: return
            val maxAllowed = minOf(60, (interval - 1).coerceAtLeast(0))
            if (minutes !in ROUND_ADVANCE_OPTIONS) {
                status = "Choisis un préavis de 0, 5, 10, 15, 20, 25 ou 30 minutes maximum."
            } else if (minutes > maxAllowed) {
                status = "Avec un intervalle de $interval minutes, le préavis doit rester inférieur à l'intervalle et ne peut pas dépasser $maxAllowed minute(s)."
            } else {
                updateRoundAdvance(minutes)
                status = if (advance == 0) "D'accord. Je te préviendrai à l'heure exacte de chaque ronde."
                    else "D'accord. Je te préviendrai $advance minute(s) avant chaque ronde, sans décaler leur fréquence."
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
                val maxAdvance = minOf(60, (interval - 1).coerceAtLeast(0))
                if (advance !in ROUND_ADVANCE_OPTIONS || advance > maxAdvance) {
                    advance = ROUND_ADVANCE_OPTIONS.lastOrNull { it <= maxAdvance } ?: 0
                }
                prefs.edit().putInt(KEY_INTERVAL, interval).putInt(KEY_ADVANCE, advance).apply()
                status = "Intervalle réglé sur $interval minutes. Pour programmer une seule mission, précise aussi les heures de début et de fin, par exemple : « toutes les 45 minutes de 20 heures à 8 heures du matin »."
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

        val pcContact = phoneBookContacts.firstOrNull {
            val name = normalizeContactName(it.name)
            name == "pc" || name.startsWith("pc ") || name.endsWith(" pc") ||
                name.contains("poste de controle") || name.contains("pc securite")
        }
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
                    status = "Je ne trouve pas de contact PC ou Poste de contrôle dans le répertoire de ton téléphone."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                }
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

            command.contains("ouvre mes enregistrements") ||
                command.contains("ouvre les enregistrements") ||
                command.contains("affiche mes enregistrements") ||
                command.contains("montre mes enregistrements") ||
                command.contains("mes enregistrements") ||
                command.contains("ouvre le dictaphone") ||
                command.contains("ouvre l enregistreur vocal") -> {
                selectedTab = SenshinTab.ACTIVITY
                activitySection = ActivitySection.RECORDINGS
                status = "Voici tes enregistrements. Tu peux les écouter, les supprimer ou en créer un nouveau directement ici."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("lis mes notes") || command.contains("relis mes notes") ||
                command.contains("lire mes notes") || command.contains("ouvre mes notes") ||
                command.contains("ouvre les notes") -> {
                selectedTab = SenshinTab.ACTIVITY
                activitySection = ActivitySection.NOTES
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
                selectedTab = SenshinTab.ACTIVITY
                activitySection = ActivitySection.NOTES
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
                command == "commence mes rondes" -> {
                status = "Pour lancer les rondes, indique aussi les heures de début et de fin de ta mission. Par exemple : « programme mes rondes toutes les 45 minutes de 20 heures à 8 heures du matin »."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("arrête les rondes") || command.contains("arrete les rondes") ||
                command.contains("arrête mes rondes") || command.contains("arrete mes rondes") ||
                command.contains("arrête les rappels") || command.contains("arrete les rappels") ||
                command.contains("stoppe les rondes") || command.contains("stoppe mes rondes") ||
                command.contains("stoppe les rappels") -> stopRounds()

            command.contains("ouvre les rondes") || command.contains("ouvre mes rondes") -> {
                status = "Les rondes se configurent directement à la voix. Par exemple : programme mes rondes toutes les 45 minutes de 20 heures à 8 heures du matin. Tu peux aussi me demander de te prévenir 5 ou 10 minutes avant."
                chat.add(ChatMessage(false, status))
                speak(status)
            }

            command.contains("ouvre le téléphone") || command.contains("ouvre le telephone") ||
                command.contains("ouvre le composeur") || command.contains("ouvre le clavier") -> {
                selectedTab = SenshinTab.PHONE
                status = "J'ouvre le téléphone Senshinia."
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
                status = "Présent. Je peux noter un fait, retrouver tes notes, donner l'heure, programmer tes rappels de ronde ou ouvrir le composeur des secours."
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
                status = "Tu peux me parler naturellement : « appelle Anna », « rappelle-moi demain à 8 heures », « ajoute rendez-vous dentiste vendredi à 14 heures », « qu'est-ce que j'ai aujourd'hui ? », « navigue vers La Garde », « ouvre Spotify », « mets la musique en pause », « morceau suivant », « ajoute à ma liste acheter du pain », « programme mes rondes toutes les 45 minutes de 20 heures à 8 heures du matin », « préviens-moi 10 minutes avant chaque ronde », « arrête les rappels de ronde », « note dans la main courante… », « appelle les forces de l'ordre » ou « appelle la police municipale ». Dis « c'est tout » pour terminer la conversation."
                chat.add(ChatMessage(false, status))
                speak("Je peux répondre à tes questions, programmer les rondes et leurs alertes, gérer tes notes, tes appels, ton agenda, ta liste de tâches, Spotify et ta navigation. Tu peux me parler naturellement et je relance l'écoute après mes réponses.")
            }

            command == "c'est tout" || command == "c est tout" ||
                command.contains("arrête l'écoute") || command.contains("arrete l ecoute") ||
                command.contains("retourne en veille") || command.contains("retour en veille") ||
                command == "au revoir" || command == "bonne nuit" -> {
                voiceSessionActive = false
                status = "D'accord. Je repasse en veille."
                chat.add(ChatMessage(false, status))
                speak(status)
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
        } catch (error: Exception) {
            android.util.Log.e("SenshinCommand", "Échec du traitement d'une commande.", error)
            SenshinCrashDiagnostics.recordHandledCommandError(context, error)
            status = "Une erreur est survenue pendant cette demande. La veille vocale va reprendre."
            runCatching { chat.add(ChatMessage(false, status)) }
            if (fromVoice && wakeWordEnabled && !microphoneManuallyDisabled) {
                runCatching { WakeWordService.resume(context) }
                    .onFailure { android.util.Log.e("SenshinCommand", "Reprise de la veille impossible.", it) }
            }
        }
    }

    val latestProcessMessage by rememberUpdatedState<(String, Boolean, List<String>, Float?) -> Unit> { raw, fromVoice, alternatives, confidence ->
        processMessage(raw, fromVoice, alternatives, confidence)
    }
    LaunchedEffect(pendingContactCommand, pendingEmergencyTestRecipientCommand, phoneContactsAccessGranted) {
        if (phoneContactsAccessGranted && pendingEmergencyTestRecipientCommand.isNotBlank()) {
            val request = pendingEmergencyTestRecipientCommand
            pendingEmergencyTestRecipientCommand = ""
            kotlinx.coroutines.delay(150)
            latestProcessMessage(request, true, emptyList(), null)
        } else if (phoneContactsAccessGranted && pendingContactCommand.isNotBlank()) {
            val request = pendingContactCommand
            pendingContactCommand = ""
            android.util.Log.i("SenshinPhone", "Reprise automatique de la commande après autorisation du répertoire.")
            kotlinx.coroutines.delay(150)
            latestProcessMessage(request, true, emptyList(), null)
        }
    }
    var isListening by remember { mutableStateOf(false) }
    var isStartingSpeechCapture by remember { mutableStateOf(false) }
    // Set only when Android launched SenshinIA over another foreground app.
    // Keep it through multi-step replies and consume it after the final TTS utterance.
    var returnToPreviousAppAfterVoiceTurn by remember { mutableStateOf(false) }
    var retrySpeechCapture by remember { mutableStateOf<(() -> Unit)?>(null) }
    var wakeMicStartRetries by remember { mutableIntStateOf(0) }
    // SpeechRecognizer handles one utterance per startListening call. Limit
    // automatic restarts so silence/no-match cannot create an endless sequence of tones.
    var automaticSpeechRetryCount by remember { mutableIntStateOf(0) }
    var voiceCaptureGeneration by remember { mutableIntStateOf(0) }
    var activeSpeechCaptureGeneration by remember { mutableIntStateOf(0) }
    var speechWatchdogToken by remember { mutableIntStateOf(0) }
    // Prefer Google's installed French speech service when available; otherwise
    // respect the phone's configured recognition engine. Never use Senshinia's
    // own adapter as its delegate, which would create a recursive recognizer.
    var speechRecognizer by remember {
        mutableStateOf(createBestSpeechRecognizer(context))
    }
    fun recreateSpeechRecognizer() {
        val old = speechRecognizer
        try { old?.cancel() } catch (_: Exception) { }
        try { old?.destroy() } catch (_: Exception) { }
        speechRecognizer = createBestSpeechRecognizer(context)
        android.util.Log.i(
            "SenshinSpeech",
            if (speechRecognizer != null) "Moteur vocal recréé après un échec de démarrage."
            else "Aucun moteur vocal disponible après réinitialisation."
        )
    }
    fun returnConversationToWakeStandby() {
        voiceCaptureGeneration += 1 // invalidates any delayed retry from this capture
        activeSpeechCaptureGeneration += 1
        speechWatchdogToken += 1
        voiceSessionActive = false
        isListening = false
        isStartingSpeechCapture = false
        automaticSpeechRetryCount = 0
        val canResumeWakeWord = wakeWordEnabled && wakeModelReady &&
            !microphoneManuallyDisabled &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED &&
            !isPhoneCallActive(context) &&
            !context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
                .getBoolean("recorder_active", false)
        status = when {
            canResumeWakeWord && hasPendingVoiceFollowUp() ->
                "Je garde ta demande en attente. Dis « Senshin » pour reprendre et répondre."
            canResumeWakeWord ->
                "Je reste en veille. Dis « Senshin » quand tu veux me reparler."
            hasPendingVoiceFollowUp() ->
                "La conversation est en pause. Touche l'œil pour reprendre et répondre."
            else ->
                "Le microphone de conversation est arrêté. Touche l'œil pour reparler."
        }
        android.util.Log.i("SenshinSpeech", "Micro de conversation arrêté ; veille du mot de réveil préservée=$canResumeWakeWord.")
        if (canResumeWakeWord) WakeWordService.resume(context)
    }

    fun retryConversationCapture(statusMessage: String, delayMs: Long = 500L) {
        if (!voiceSessionActive) return
        // One initial capture plus at most two automatic retries. After that,
        // leave the eye available so the user can explicitly start a fresh capture.
        if (automaticSpeechRetryCount >= 2) {
            android.util.Log.e("SenshinSpeech", "Deux reprises vocales épuisées ; arrêt de la capture et attente d'une action de l'utilisateur.")
            returnConversationToWakeStandby()
            status = "Je n'ai pas entendu. Touche l'œil pour réessayer."
            chat.add(ChatMessage(false, status))
            return
        }
        automaticSpeechRetryCount += 1
        val attempt = automaticSpeechRetryCount
        status = if (attempt == 1) "Je relance l'écoute une fois…"
            else "Dernière tentative d'écoute…"
        val expectedGeneration = voiceCaptureGeneration
        aiScope.launch {
            kotlinx.coroutines.delay(delayMs)
            if (expectedGeneration == voiceCaptureGeneration && voiceSessionActive && !isListening && !isStartingSpeechCapture) {
                retrySpeechCapture?.invoke()
            }
        }
    }
    fun retryPendingWakeMicrophoneStart(detail: String) {
        val activity = context as? MainActivity ?: return
        val requestId = activity.pendingWakeRequestId
        if (requestId <= 0L) return

        wakeMicStartRetries += 1
        val attempt = wakeMicStartRetries
        if (attempt > 2) {
            activity.failPendingWakeConversation(detail)
            voiceSessionActive = false
            isListening = false
            isStartingSpeechCapture = false
            activeSpeechCaptureGeneration += 1
            speechWatchdogToken += 1
            status = "Le micro de conversation reste occupé. La veille va reprendre automatiquement."
            chat.add(ChatMessage(false, status))
            return
        }

        status = if (attempt == 1) "Je réinitialise le microphone…"
            else "Dernière tentative de démarrage du microphone…"
        recreateSpeechRecognizer()
        aiScope.launch {
            kotlinx.coroutines.delay(350L * attempt)
            if (activity.pendingWakeRequestId == requestId &&
                voiceSessionActive && !isListening
            ) {
                retrySpeechCapture?.invoke()
            }
        }
    }

    fun armSpeechCaptureWatchdog(
        expectedCapture: Int,
        delayMs: Long,
        failureMessage: String
    ) {
        speechWatchdogToken += 1
        val expectedToken = speechWatchdogToken
        aiScope.launch {
            kotlinx.coroutines.delay(delayMs)
            if (expectedToken != speechWatchdogToken ||
                expectedCapture != activeSpeechCaptureGeneration ||
                !voiceSessionActive || (!isListening && !isStartingSpeechCapture)
            ) return@launch

            android.util.Log.w(
                "SenshinSpeech",
                "Aucun callback vocal exploitable dans le délai prévu ; redémarrage du moteur."
            )
            isListening = false
            isStartingSpeechCapture = false
            val pendingWakeId = (context as? MainActivity)?.pendingWakeRequestId ?: 0L
            if (pendingWakeId > 0L) {
                retryPendingWakeMicrophoneStart(failureMessage)
            } else {
                recreateSpeechRecognizer()
                retryConversationCapture(failureMessage, 650L)
            }
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                isStartingSpeechCapture = false
                wakeMicStartRetries = 0
                voiceRecognitionFailures = 0
                status = "MICRO ACTIF — PARLE MAINTENANT"
                armSpeechCaptureWatchdog(
                    activeSpeechCaptureGeneration,
                    22_000L,
                    "Le microphone n'a pas répondu. Je réinitialise l'écoute."
                )
                (context as? MainActivity)?.acknowledgePendingWakeConversation()
            }
            override fun onBeginningOfSpeech() {
                status = "MICRO ACTIF — PARLE"
                armSpeechCaptureWatchdog(
                    activeSpeechCaptureGeneration,
                    45_000L,
                    "La capture vocale s'est bloquée pendant la phrase. Je redémarre le microphone."
                )
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                status = "Je traite ta demande…"
                armSpeechCaptureWatchdog(
                    activeSpeechCaptureGeneration,
                    12_000L,
                    "La reconnaissance n'a pas terminé le traitement. Je relance le micro."
                )
            }
            override fun onError(error: Int) {
                activeSpeechCaptureGeneration += 1
                speechWatchdogToken += 1
                isListening = false
                isStartingSpeechCapture = false
                android.util.Log.w(
                    "SenshinSpeech",
                    "SpeechRecognizer a renvoyé le code $error ; session active=$voiceSessionActive, échecs=$voiceRecognitionFailures."
                )

                val wakeActivity = context as? MainActivity
                val wakeRequestPending = (wakeActivity?.pendingWakeRequestId ?: 0L) > 0L
                if (wakeRequestPending &&
                    error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                ) {
                    retryPendingWakeMicrophoneStart("Le moteur vocal n'a pas démarré correctement (code $error).")
                    return
                }
                if (wakeRequestPending && error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    wakeActivity?.failPendingWakeConversation("Autorisation du microphone refusée par le moteur vocal.")
                }

                // Permission denial is the only recoverable-session error that should
                // close the voice UI immediately. Silence/no-match is normal: a user
                // may pause before speaking, so never abandon an explicitly opened session.
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    voiceSessionActive = false
                    status = "L'autorisation du microphone est nécessaire."
                    chat.add(ChatMessage(false, status))
                    speak(status)
                    return
                }
                if (!voiceSessionActive) return

                if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                ) {
                    val message = when {
                        pendingCall != null -> "Je n'ai pas entendu ta confirmation. Je redémarre l'écoute."
                        hasPendingVoiceFollowUp() -> "Je n'ai pas entendu ta réponse. Je redémarre l'écoute."
                        else -> "Je n'ai pas bien entendu. Je redémarre le microphone."
                    }
                    // Recreate the Android recognizer after repeated empty captures.
                    // This clears engines that remain alive but stop returning useful
                    // hypotheses, without forcing a full Senshinia activity restart.
                    if (automaticSpeechRetryCount == 1) {
                        recreateSpeechRecognizer()
                        retryConversationCapture("$message Je réinitialise aussi le moteur vocal.", 1_000L)
                    } else {
                        retryConversationCapture(message, 550L)
                    }
                    return
                }

                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                    recreateSpeechRecognizer()
                    retryConversationCapture("Le moteur vocal était bloqué. Je le réinitialise.", 900L)
                    return
                }

                voiceRecognitionFailures++
                val engineDisconnected = error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
                    error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == SpeechRecognizer.ERROR_SERVER
                if (engineDisconnected && voiceRecognitionFailures <= 5) {
                    recreateSpeechRecognizer()
                }
                status = when (error) {
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Connexion du moteur vocal interrompue. Je garde la session et je réessaie."
                    SpeechRecognizer.ERROR_TOO_MANY_REQUESTS ->
                        "Le moteur vocal demande une courte pause. Je réessaie."
                    SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
                    SpeechRecognizer.ERROR_CLIENT,
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_SERVER ->
                        "Le moteur vocal a été interrompu. Réinitialisation de l'écoute…"
                    else -> "Incident vocal (code $error). Je garde la session et je réessaie."
                }
                val retryDelay = when {
                    error == SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> 1_800L
                    error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 1_200L
                    else -> 650L
                }
                retryConversationCapture(status, retryDelay)
            }
            override fun onResults(results: Bundle?) {
                activeSpeechCaptureGeneration += 1
                speechWatchdogToken += 1
                isListening = false
                isStartingSpeechCapture = false
                // A cancelled capture must never be treated as a fresh user command.
                if (!voiceSessionActive) return
                voiceRecognitionFailures = 0
                val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.toList().orEmpty()
                val selectedCandidate = if (latestPendingCall != null) {
                    candidates.firstOrNull { candidate ->
                        isAffirmativeCallConfirmation(candidate) || isNegativeCallConfirmation(candidate)
                    }
                } else null
                if (latestPendingCall != null && selectedCandidate == null) {
                    // Never treat an unclear utterance as call consent. Retry once, then
                    // return to the wake-word listener while retaining the confirmation.
                    retryConversationCapture(
                        "Je n'ai pas reconnu ta réponse. Une dernière écoute, puis je repasse en veille."
                    )
                    return
                }
                val confidenceScores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val spoken = (selectedCandidate ?: chooseBestVoiceCandidate(candidates, confidenceScores)).trim()
                val selectedIndex = candidates.indexOf(spoken).takeIf { it >= 0 } ?: 0
                val confidence = confidenceScores?.getOrNull(selectedIndex)
                if (spoken.isNotBlank()) {
                    // SpeechRecognizer can hear the tail of the wake word again after
                    // Vosk hands off the microphone. Never send that word to the AI as a question.
                    if (isWakeWordOnlyRecognition(spoken)) {
                        // The detector sometimes hears the wake word a second time after
                        // handoff. Do not feed it to the command parser or retry forever.
                        wakeOnlyRecognitionRetries = (wakeOnlyRecognitionRetries + 1).coerceAtMost(2)
                        retryConversationCapture(
                            "Mot de réveil entendu une seconde fois. Je relance l'écoute."
                        )
                        return
                    }
                    wakeOnlyRecognitionRetries = 0
                    automaticSpeechRetryCount = 0
                    // A normal request is one-shot. Flows that need an answer re-arm below.
                    voiceSessionActive = false
                    if (latestPendingCall != null) latestProcessMessage(spoken, true, candidates, confidence)
                    else if (pendingMicrophoneMode == "note") {
                        pendingMicrophoneMode = "command"
                        saveNote(spoken)
                    } else latestProcessMessage(spoken, true, candidates, confidence)
                    voiceSessionActive = voiceSessionActive || hasPendingVoiceFollowUp()
                } else {
                    // Empty final results must not cause an unlimited microphone loop.
                    val message = when {
                        pendingCall != null -> "Je n'ai pas reconnu ta confirmation. Je relance la capture."
                        hasPendingVoiceFollowUp() -> "Je n'ai pas reçu de phrase complète. Je relance la capture."
                        else -> "Je n'ai pas reconnu la demande. Je relance la capture."
                    }
                    retryConversationCapture(message)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                if (!voiceSessionActive) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    status = "J'entends : $partial"
                    armSpeechCaptureWatchdog(
                        activeSpeechCaptureGeneration,
                        45_000L,
                        "La capture vocale s'est bloquée. Je redémarre le microphone."
                    )
                }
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
    val callPhonePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = confirmedCall
        confirmedCall = null
        if (target != null) {
            if (granted) {
                val started = placePhoneCall(context, target.number)
                status = if (started) {
                    "Android a reçu la demande d'appel vers ${target.label}."
                } else {
                    "Android n'a pas accepté la demande d'appel. J'ouvre le téléphone système en secours."
                }
                if (!started) openDialer(context, target.number)
                chat.add(ChatMessage(false, status))
                if (!target.emergency) speak(status) else spokenReply = status
            } else {
                status = "Autorisation d'appel refusée. J'ouvre le téléphone système en secours."
                chat.add(ChatMessage(false, status))
                if (!target.emergency) speak(status) else spokenReply = status
                openDialer(context, target.number)
            }
        }
    }
    LaunchedEffect(confirmedCall) {
        val target = confirmedCall ?: return@LaunchedEffect
        confirmedCall = null
        if (target.emergency) {
            val started = placePhoneCall(context, target.number)
            status = if (started) {
                "Ton téléphone Android habituel est ouvert. Senshin tente de déclencher Appeler automatiquement ; le clic envoyé ne confirme pas que l'appel est connecté."
            } else {
                "L'automatisation n'a pas pu démarrer. J'ouvre le téléphone Android habituel ; l'appel devra être lancé manuellement."
            }
            if (!started) openDialer(context, target.number)
            chat.add(ChatMessage(false, status))
            spokenReply = status
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val started = placePhoneCall(context, target.number)
            status = if (started) {
                "Demande d'appel transmise au système téléphonique."
            } else {
                "Android n'a pas accepté la demande d'appel. J'ouvre le téléphone système en secours."
            }
            if (!started) openDialer(context, target.number)
            chat.add(ChatMessage(false, status))
            speak(status)
        } else {
            confirmedCall = target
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
        var recognizer = speechRecognizer
        if (recognizer == null) {
            // Recover a recognizer that was disconnected while the app remained open.
            // Wait briefly so Compose can attach the listener to the replacement engine.
            recreateSpeechRecognizer()
            recognizer = speechRecognizer
            if (recognizer != null) {
                val expectedGeneration = voiceCaptureGeneration
                isStartingSpeechCapture = true
                status = "Je réinitialise le service vocal…"
                aiScope.launch {
                    kotlinx.coroutines.delay(300L)
                    if (expectedGeneration == voiceCaptureGeneration &&
                        voiceSessionActive && !isListening
                    ) {
                        isStartingSpeechCapture = false
                        listenNow()
                    }
                }
                return
            }
            (context as? MainActivity)?.failPendingWakeConversation(
                "Aucun service de reconnaissance vocale Android n'est disponible."
            )
            voiceSessionActive = false
            isStartingSpeechCapture = false
            status = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                "La reconnaissance vocale entièrement hors ligne nécessite Android 12 ou plus."
            } else {
                "Aucun service de reconnaissance vocale n'est disponible sur ce téléphone. Le microphone Senshin reste prêt dès qu'un service vocal Android est disponible."
            }
            chat.add(ChatMessage(false, status))
            speak(status)
            return
        }
        if (isListening || isStartingSpeechCapture) return
        val captureGeneration = activeSpeechCaptureGeneration + 1
        activeSpeechCaptureGeneration = captureGeneration
        voiceCaptureGeneration += 1
        val pendingWakeStart = (context as? MainActivity)?.pendingWakeRequestId?.let { it > 0L } == true
        try {
            isListening = false
            isStartingSpeechCapture = true
            status = "Activation du microphone…"
            armSpeechCaptureWatchdog(
                captureGeneration,
                if (pendingWakeStart) 12_000L else 22_000L,
                "Le service vocal n'a pas confirmé l'écoute. Je réinitialise le microphone."
            )
            recognizer.startListening(speechIntent())
        } catch (_: SecurityException) {
            activeSpeechCaptureGeneration += 1
            speechWatchdogToken += 1
            isListening = false
            isStartingSpeechCapture = false
            (context as? MainActivity)?.failPendingWakeConversation("Autorisation du microphone refusée.")
            status = "Senshin n'a pas l'autorisation d'utiliser le microphone."
            voiceSessionActive = false
        } catch (_: IllegalStateException) {
            activeSpeechCaptureGeneration += 1
            speechWatchdogToken += 1
            isListening = false
            isStartingSpeechCapture = false
            val pendingWake = (context as? MainActivity)?.pendingWakeRequestId ?: 0L
            if (pendingWake > 0L) {
                retryPendingWakeMicrophoneStart("Le service vocal est resté occupé après plusieurs tentatives.")
            } else {
                retryConversationCapture("Le service vocal est bloqué. Je le redémarre.", 700L)
            }
        } catch (error: Exception) {
            activeSpeechCaptureGeneration += 1
            speechWatchdogToken += 1
            isListening = false
            isStartingSpeechCapture = false
            val pendingWake = (context as? MainActivity)?.pendingWakeRequestId ?: 0L
            if (pendingWake > 0L) {
                retryPendingWakeMicrophoneStart(
                    "Impossible de démarrer l'écoute vocale : " + (error.message ?: "erreur inconnue")
                )
            } else if (voiceSessionActive) {
                voiceRecognitionFailures++
                status = "Le microphone se réinitialise. Je prévois deux réécoutes maximum…"
                android.util.Log.e("SenshinSpeech", "Échec de démarrage de l'écoute vocale ; reprise limitée.", error)
                retryConversationCapture(status, 700L)
            } else {
                status = "Impossible de démarrer l'écoute vocale."
                android.util.Log.e("SenshinSpeech", status, error)
            }
        }
    }
    // The wake word is the only spoken trigger. Once Vosk releases the microphone,
    // start Android recognition directly: no TTS prompt and no app-generated beep.
    retrySpeechCapture = { if (voiceSessionActive && !isListening && !isStartingSpeechCapture) listenNow() }

    fun sendSmsDraft(draft: PendingSmsConfirmation) {
        // Clear the queued draft before starting the async send to prevent any
        // recomposition or permission callback from transmitting it twice.
        pendingSmsToSend = null
        status = "Envoi du SMS à ${draft.label}…"
        chat.add(ChatMessage(false, status))
        SenshinMessagesLauncher.sendSms(context, draft.number, draft.body) { result ->
            status = if (result.success) {
                "SMS envoyé à ${draft.label}. Il apparaît dans ton application Messages."
            } else {
                result.message
            }
            chat.add(ChatMessage(false, status))
            android.util.Log.i("SenshinSms", status)
        }
    }

    val smsSendPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val draft = pendingSmsToSend
        if (draft != null) {
            if (granted) {
                sendSmsDraft(draft)
            } else {
                pendingSmsToSend = null
                status = "Autorisation d'envoi SMS refusée. Aucun message n'a été envoyé."
                chat.add(ChatMessage(false, status))
                speak(status)
            }
        }
    }
    LaunchedEffect(pendingSmsToSend) {
        val draft = pendingSmsToSend ?: return@LaunchedEffect
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            sendSmsDraft(draft)
        } else {
            smsSendPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listenNow()
        else {
            (context as? MainActivity)?.failPendingWakeConversation("Autorisation du microphone refusée.")
            voiceSessionActive = false
            isListening = false
            isStartingSpeechCapture = false
            // A system permission denial is not the user's manual mute setting.
            microphoneManuallyDisabled = false
            prefs.edit().putBoolean(KEY_MICROPHONE_MUTED, false).apply()
            context.stopService(Intent(context, WakeWordService::class.java))
            status = "Autorisation du microphone refusée. Autorise le micro dans les réglages de l'application pour reprendre l'écoute."
            chat.add(ChatMessage(false, status))
            speak(status)
        }
    }
    val wakePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && assistantRoleEnabled && WakeWordModel.isReady(context)) {
            prefs.edit().putBoolean(KEY_WAKE_ENABLED, true).putBoolean(KEY_MICROPHONE_MUTED, false).apply()
            microphoneManuallyDisabled = false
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
                prefs.edit().putBoolean(KEY_WAKE_ENABLED, true).putBoolean(KEY_MICROPHONE_MUTED, false).apply()
                microphoneManuallyDisabled = false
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
        val microphoneWasManuallyDisabled = microphoneManuallyDisabled
        if (assistantSpeaking) {
            // Prevent the assistant's own voice from being captured as the user's command.
            tts.stop()
            assistantSpeaking = false
            activeUtteranceId = ""
            releaseAssistantAudioFocus()
        }
        voiceCaptureGeneration += 1
        automaticSpeechRetryCount = 0
        wakeOnlyRecognitionRetries = 0
        // A manually opened microphone session cancels the pending GPS handoff.
        // A hotword-triggered session keeps the original return target through retries.
        val wakeHandoffPending = (context as? MainActivity)?.pendingWakeRequestId?.let { it > 0L } == true
        if (!wakeHandoffPending) {
            returnToPreviousAppAfterVoiceTurn = false
            (context as? MainActivity)?.clearPendingWakeReturnIntent()
        }
        // Opening the assistant only transfers microphone ownership to SpeechRecognizer.
        // Normal speech detection never sends media pause commands.
        microphoneManuallyDisabled = false
        prefs.edit().putBoolean(KEY_MICROPHONE_MUTED, false).apply()
        pendingMicrophoneMode = mode
        voiceSessionActive = true
        voiceRecognitionFailures = 0
        // requestWakeConversation() already stops and releases the wake AudioRecord.
        // Do not send a second PAUSE command during the critical microphone handoff.
        val recordAudioGranted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val shouldTransferFromWakeWord =
            wakeWordEnabled && wakeModelReady && recordAudioGranted &&
                !microphoneWasManuallyDisabled && !wakeHandoffPending
        if (shouldTransferFromWakeWord) WakeWordService.pause(context)
        if (recordAudioGranted) {
            if (shouldTransferFromWakeWord) {
                // The hotword recognizer and SpeechRecognizer must never compete for
                // the same microphone. Wait until WakeWordService has synchronously
                // closed AudioRecord and published that ownership has been released.
                aiScope.launch {
                    val audioPrefs = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
                    var released = audioPrefs.getBoolean(MainActivity.PREF_WAKE_AUDIO_RELEASED, false)

                    // Never let Vosk and Android SpeechRecognizer compete for the same input.
                    // Give HyperOS time to close AudioRecord, then send one bounded pause retry.
                    repeat(2) { attempt ->
                        if (!released && voiceSessionActive && !isListening) {
                            val timeoutMs = if (attempt == 0) 6_000L else 3_500L
                            val deadline = android.os.SystemClock.elapsedRealtime() + timeoutMs
                            while (
                                voiceSessionActive &&
                                !released &&
                                android.os.SystemClock.elapsedRealtime() < deadline
                            ) {
                                kotlinx.coroutines.delay(50L)
                                released = audioPrefs.getBoolean(MainActivity.PREF_WAKE_AUDIO_RELEASED, false)
                            }
                            if (!released && attempt == 0 && voiceSessionActive) {
                                android.util.Log.w(
                                    "SenshinSpeech",
                                    "Le micro de veille n'a pas confirmé sa libération après 6 secondes ; nouvelle demande de pause."
                                )
                                WakeWordService.pause(context)
                            }
                        }
                    }

                    if (!voiceSessionActive) return@launch
                    if (!released) {
                        activeSpeechCaptureGeneration += 1
                        speechWatchdogToken += 1
                        isListening = false
                        voiceSessionActive = false
                        val failure = "Le micro de veille n'a pas confirmé sa libération. Je n'ouvre pas une deuxième écoute pour éviter un conflit audio. Relance Senshin avec tes écouteurs ou depuis l'application."
                        status = failure
                        chat.add(ChatMessage(false, failure))
                        (context as? MainActivity)?.failPendingWakeConversation(failure)
                        android.util.Log.e("SenshinSpeech", failure)
                        return@launch
                    }

                    android.util.Log.i(
                        "SenshinSpeech",
                        "Microphone de veille confirmé libéré ; transfert à SpeechRecognizer."
                    )
                    kotlinx.coroutines.delay(180L)
                    if (voiceSessionActive && !isListening) listenNow()
                }
            } else {
                listenNow()
            }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun stopVoiceSession(muteMicrophone: Boolean = false) {
        returnToPreviousAppAfterVoiceTurn = false
        (context as? MainActivity)?.clearPendingWakeReturnIntent()
        activeSpeechCaptureGeneration += 1
        speechWatchdogToken += 1
        val cancelledCallConfirmation = pendingCall != null
        pendingCall = null
        voiceCaptureGeneration += 1 // cancel delayed retries before stopping the recognizer
        automaticSpeechRetryCount = 0
        microphoneManuallyDisabled = muteMicrophone
        prefs.edit().putBoolean(KEY_MICROPHONE_MUTED, muteMicrophone).apply()
        if (muteMicrophone) context.stopService(Intent(context, WakeWordService::class.java))
        voiceSessionActive = false
        voiceRecognitionFailures = 0
        pendingMicrophoneMode = "command"
        preparingVoiceCommandReply = false
        userRequestedSpeechStop = false
        isListening = false
        isStartingSpeechCapture = false
        deferredActionAfterSpeech = null
        // Invalidate the current TTS callback so stopping the conversation cannot
        // silently re-arm SpeechRecognizer through afterTtsCallback.
        activeUtteranceId = ""
        tts.stop()
        assistantSpeaking = false
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
            // The session is already marked inactive, so a late recognizer callback is ignored.
        }
        val canResumeWakeWord = wakeWordEnabled && wakeModelReady && !microphoneManuallyDisabled &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED &&
            !isPhoneCallActive(context) &&
            !context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
                .getBoolean("recorder_active", false)
        status = when {
            muteMicrophone -> "Micro désactivé. Touche l'œil pour le réactiver."
            cancelledCallConfirmation && canResumeWakeWord ->
                "Confirmation d'appel annulée. Le mode réveil reste actif : dis « Senshin » pour reprendre."
            canResumeWakeWord ->
                "Conversation en pause. Le mode réveil reste actif : dis « Senshin » quand tu veux reprendre."
            cancelledCallConfirmation ->
                "Confirmation d'appel annulée. Le microphone de conversation est arrêté."
            else ->
                "Microphone de conversation arrêté. Touche l'œil pour reprendre."
        }
        chat.add(ChatMessage(false, status))
        if (canResumeWakeWord) WakeWordService.resume(context)
    }

    LaunchedEffect(Unit) {
        afterTtsCallback = {
            val deferred = deferredActionAfterSpeech
            deferredActionAfterSpeech = null
            deferred?.invoke()
            val needsAnotherAnswer = hasPendingVoiceFollowUp()
            if (needsAnotherAnswer || voiceSessionActive) {
                // Follow-up answers reopen Android recognition directly without extra prompts or tones.
                voiceSessionActive = true
                aiScope.launch {
                    kotlinx.coroutines.delay(300L)
                    if (voiceSessionActive && !isListening) listenNow()
                }
            } else {
                voiceSessionActive = false
                if (wakeWordEnabled && !microphoneManuallyDisabled &&
                    !isPhoneCallActive(context) &&
                    !context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
                        .getBoolean("recorder_active", false)
                ) {
                    // Only the lightweight hotword detector returns to standby.
                    // SpeechRecognizer stays stopped until the user calls Senshin again.
                    WakeWordService.resume(context)
                }
                if (returnToPreviousAppAfterVoiceTurn && !assistantSpeaking && activeUtteranceId.isBlank()) {
                    returnToPreviousAppAfterVoiceTurn = false
                    (context as? MainActivity)?.let { activity ->
                        activity.clearPendingWakeReturnIntent()
                        activity.window.decorView.postDelayed({
                            if (!activity.isFinishing && !activity.isDestroyed) activity.finish()
                        }, 180L)
                    }
                }
            }
        }
    }

    LaunchedEffect(resumeCounter) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        phoneContactsAccessGranted = granted
        phoneBookContacts = if (granted) loadPhoneBookContacts(context) else emptyList()

        // If Android/HyperOS stopped the listener while the app was away, opening the
        // visible Activity is a safe moment to restore its microphone foreground service.
        // Wait for any incoming wake-word/notification voice launch to claim the microphone.
        kotlinx.coroutines.delay(900L)
        val hasMicrophone = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val shouldRestoreWake = prefs.getBoolean(KEY_WAKE_ENABLED, false) &&
            !prefs.getBoolean(KEY_MICROPHONE_MUTED, false) &&
            hasMicrophone &&
            WakeWordModel.isReady(context) &&
            !voiceSessionActive &&
            !isListening &&
            !isPhoneCallActive(context) &&
            !prefs.getBoolean("recorder_active", false)
        if (shouldRestoreWake) {
            try {
                WakeWordService.start(context)
                android.util.Log.i("SenshiniaWake", "Service de réveil restauré au retour de l'application au premier plan.")
            } catch (error: Exception) {
                android.util.Log.e("SenshiniaWake", "Restauration du service de réveil au retour de l'application impossible.", error)
            }
        }
    }
    LaunchedEffect(voiceRequestToken) {
        if (voiceRequestToken > 0) {
            selectedTab = SenshinTab.ASSISTANT
            val activity = context as? MainActivity
            val forceStart = activity?.consumeForceVoiceStartRequest() == true
            if (forceStart) {
                returnToPreviousAppAfterVoiceTurn = activity?.shouldReturnToPreviousAppAfterWake() == true
            }
            val firstWakeCommand = activity?.consumePendingWakeCommand()?.trim().orEmpty()
            if (forceStart) {
                returnToPreviousAppAfterVoiceTurn = activity?.shouldReturnToPreviousAppAfterWake() == true
                if (firstWakeCommand.isNotBlank()) {
                    // Vosk transfers the complete wake-word utterance, not only the
                    // wake syllable. Process it now so the command is not lost while
                    // Android SpeechRecognizer takes ownership of the microphone.
                    activity?.acknowledgePendingWakeConversation()
                    voiceSessionActive = true
                    pendingMicrophoneMode = "command"
                    automaticSpeechRetryCount = 0
                    latestProcessMessage(firstWakeCommand, true, listOf(firstWakeCommand), null)
                    voiceSessionActive = voiceSessionActive || hasPendingVoiceFollowUp()
                } else if (!voiceSessionActive && !isListening) {
                    // If the user only said the wake word, start a fresh Android capture.
                    // The handoff remains pending until SpeechRecognizer confirms readiness.
                    startListening("command")
                }
            } else if (voiceSessionActive || isListening) {
                // Physical double tap keeps its existing toggle-to-stop behavior.
                stopVoiceSession()
            } else {
                startListening("command")
            }
        }
    }
    // A pending call is cleared only by a clear spoken "oui", "non", or
    // an explicit user stop. ASR silence/timeouts must not expire the confirmation.
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) sharePosition(context) { status = it }
        else status = "Autorisation de localisation refusée."
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF4058),
            onPrimary = Color.White,
            secondary = Color(0xFFFF8290),
            background = Color(0xFF080B12),
            onBackground = Color(0xFFF3F5FA),
            surface = Color(0xFF111824),
            onSurface = Color(0xFFF3F5FA),
            surfaceVariant = Color(0xFF1A2432),
            onSurfaceVariant = Color(0xFFA8B2C2)
        )
    ) {
        Scaffold(
            containerColor = SenshinPalette.background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0D131D)) {
                    SenshinTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                if (tab == SenshinTab.ACTIVITY) {
                                    activitySection = ActivitySection.HOME
                                }
                                selectedTab = tab
                            },
                            icon = { Text(tab.symbol, fontSize = 20.sp) },
                            label = { Text(tab.title) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                SenshinTab.HOME -> Box(Modifier.padding(innerPadding)) {
                    SenshinHomeDashboard(
                        assistantSpeech = spokenReply,
                        status = status,
                        wakeWordEnabled = wakeWordEnabled,
                        voiceSessionActive = voiceSessionActive || isListening,
                        microphoneMuted = microphoneManuallyDisabled,
                        roundsActive = active,
                        nextRoundTarget = nextRoundTarget,
                        notesCount = notes.size,
                        onOpenAssistant = { selectedTab = SenshinTab.ASSISTANT },
                        onOpenPhone = { selectedTab = SenshinTab.PHONE },
                        onOpenActivity = {
                            selectedTab = SenshinTab.ACTIVITY
                            activitySection = ActivitySection.HOME
                        },
                        onOpenSettings = { selectedTab = SenshinTab.TOOLS },
                        onOpenCalendar = { status = SenshinDeviceActions.openCalendar(context) },
                        onOpenMessages = {
                            status = if (SenshinMessagesLauncher.openInbox(context)) {
                                "Application Messages ouverte."
                            } else {
                                "Impossible d'ouvrir l'application Messages du téléphone."
                            }
                        },
                        onOpenMusic = { status = SenshinDeviceActions.openSpotify(context) },
                        onOpenEmergency = {
                            selectedTab = SenshinTab.TOOLS
                            status = "Ouvre la section Urgence et SOS pour vérifier tes contacts et les autorisations."
                        }
                    )
                }
                SenshinTab.ASSISTANT -> SenshinAssistantPage(
                    messages = chat.map { it.fromUser to it.text },
                    status = status,
                    listening = isListening,
                    starting = isStartingSpeechCapture || (voiceSessionActive && !isListening),
                    wakeWordActive = wakeWordEnabled && !microphoneManuallyDisabled && !voiceSessionActive,
                    microphoneMuted = microphoneManuallyDisabled,
                    speaking = assistantSpeaking,
                    onSendMessage = { message ->
                        latestProcessMessage(message, false, emptyList(), null)
                    },
                    onToggleVoice = {
                        if (voiceSessionActive || isListening || isStartingSpeechCapture) stopVoiceSession(muteMicrophone = true)
                        else startListening("command")
                    },
                    onStopSpeaking = { stopAssistantSpeech() }
                )
                SenshinTab.PHONE -> Box(Modifier.padding(innerPadding)) {
                    SenshinPhoneDashboard(
                        context = context,
                        contacts = phoneBookContacts.map { SenshinContactRow(it.name, it.phone) },
                        onStatus = { status = it },
                        initialNumber = pendingDialNumber,
                        onInitialNumberConsumed = { mainActivity?.consumePendingDialNumber() },
                        roleRefreshToken = mainActivity?.resumeCounter ?: 0,
                        onOpenMessages = {
                            status = if (SenshinMessagesLauncher.openInbox(context)) {
                                "Application Messages ouverte."
                            } else {
                                "Impossible d'ouvrir l'application Messages du téléphone."
                            }
                        }
                    )
                }
                SenshinTab.ACTIVITY -> when (activitySection) {
                    ActivitySection.HOME -> Box(Modifier.padding(innerPadding)) {
                        SenshinActivityHub(
                        roundsActive = active,
                        nextRoundTarget = nextRoundTarget,
                        notesCount = notes.size,
                        taskCount = tasks.size,
                        onOpenCalendar = { status = SenshinDeviceActions.openCalendar(context) },
                        onOpenReminders = { status = SenshinDeviceActions.openCalendar(context) },
                        onOpenRounds = { activitySection = ActivitySection.ROUNDS },
                        onOpenNotes = { activitySection = ActivitySection.NOTES },
                        onOpenRecordings = { activitySection = ActivitySection.RECORDINGS },
                        onOpenTasks = { activitySection = ActivitySection.TASKS }
                        )
                    }
                    ActivitySection.ROUNDS -> RoundsDashboard(
                        modifier = Modifier.padding(innerPadding),
                        active = active,
                        interval = interval,
                        startMinute = roundStartMinute,
                        endMinute = roundEndMinute,
                        nextRoundTarget = nextRoundTarget,
                        advanceMinutes = advance,
                        onAdvanceChange = { minutes -> updateRoundAdvance(minutes) },
                        onStart = { every, from, to -> startWindowedRounds(every, from, to) },
                        onStop = { stopRounds() }
                    )
                    ActivitySection.NOTES -> NotesPage(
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
                    ActivitySection.RECORDINGS -> SenshinRecordingsPage(
                        context = context,
                        modifier = Modifier.padding(innerPadding),
                        onStatus = { status = it }
                    )
                    ActivitySection.TASKS -> SenshinTasksPage(
                        tasks = tasks.map { SenshinTaskRow(it.id, it.label, it.completed) },
                        onAdd = { label ->
                            val updated = tasks.toMutableList().apply {
                                add(0, QuickTask(System.currentTimeMillis(), label, System.currentTimeMillis()))
                            }
                            if (persistTasks(context, updated)) {
                                tasks.clear()
                                tasks.addAll(updated)
                                status = "Tâche ajoutée."
                            } else status = "Impossible d'enregistrer cette tâche."
                        },
                        onToggle = { id ->
                            val updated = tasks.map { task ->
                                if (task.id == id) task.copy(completed = !task.completed) else task
                            }
                            if (persistTasks(context, updated)) {
                                tasks.clear()
                                tasks.addAll(updated)
                            } else status = "Impossible de mettre à jour cette tâche."
                        },
                        onDelete = { id ->
                            val updated = tasks.filterNot { it.id == id }
                            if (persistTasks(context, updated)) {
                                tasks.clear()
                                tasks.addAll(updated)
                                status = "Tâche supprimée."
                            } else status = "Impossible de supprimer cette tâche."
                        }
                    )
                }
                SenshinTab.TOOLS -> ToolsPage(
                    context = context,
                    modifier = Modifier.padding(innerPadding),
                    status = status,
                    spotifyClientId = spotifyClientId,
                    spotifyPlaylistCount = spotifyPlaylistCount,
                    spotifySyncStatus = spotifySyncStatus,
                    assistantEnabled = assistantRoleEnabled,
                    wakeWordEnabled = wakeWordEnabled,
                    wakeModelReady = wakeModelReady,
                    modelDownloading = modelDownloading,
                    mediaControlAccessEnabled = mediaControlAccessEnabled,
                    onOpenMediaAccessSettings = {
                        if (!SenshinDeviceActions.openMediaAccessSettings(context)) {
                            status = "Impossible d'ouvrir l'accès aux notifications Android. Ouvre les paramètres de Senshinia manuellement."
                        }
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
                    onOpenAppInfo = { openAppInfo() },
                    onToggleWakeWord = { setWakeWordEnabled(it) },
                    onDownloadModel = { startWakeModelDownload() },
                    onSpotifyClientIdChange = { spotifyClientId = it },
                    onSaveSpotifyClientId = {
                        prefs.edit().putString("spotify_client_id", spotifyClientId.trim()).apply()
                        spotifyClientId = spotifyClientId.trim()
                        spotifySyncStatus = "Client ID Spotify enregistré sur ce téléphone."
                        status = spotifySyncStatus
                    },
                    onConnectSpotify = {
                        prefs.edit().putString("spotify_client_id", spotifyClientId.trim()).apply()
                        spotifyClientId = spotifyClientId.trim()
                        val message = SpotifyPersonalLibrary.beginAuthorization(context, spotifyClientId)
                        status = message
                        chat.add(ChatMessage(false, message))
                        speak(status)
                    },
                    onSyncSpotify = {
                        val clientId = spotifyClientId.trim()
                        if (clientId.isBlank()) {
                            spotifySyncStatus = "Renseigne ton Client ID Spotify avant de synchroniser."
                        } else {
                            spotifySyncStatus = "Synchronisation Spotify en cours…"
                            Thread {
                                val result = SpotifyPersonalLibrary.syncLibrary(context, clientId)
                                (context as? MainActivity)?.runOnUiThread {
                                    spotifySyncStatus = result
                                    spotifyPlaylistCount = SpotifyPersonalLibrary.cachedPlaylistCount(context)
                                    status = result
                                }
                            }.start()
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
    assistantSpeech: String,
    onToggleVoice: () -> Unit,
    voiceSessionActive: Boolean,
    microphoneManuallyDisabled: Boolean,
    wakeWordEnabled: Boolean,
    assistantSpeaking: Boolean,
    onStopSpeaking: () -> Unit,
    status: String
) {
    val accent = Color(0xFFFF4058)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF080B12), Color(0xFF101725), Color(0xFF080B12))
                )
            )
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "SENSHIN",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 5.sp
                )
                Text(
                    "ASSISTANT VOCAL",
                    color = accent.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    Modifier
                        .size(218.dp)
                        .background(Brush.radialGradient(listOf(Color(0xFF3B1A2A), Color(0xFF1B1A27), Color(0xFF0B111C))), CircleShape)
                        .border(1.dp, accent.copy(alpha = 0.42f), CircleShape)
                        .clickable(onClick = onToggleVoice),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(190.dp)
                            .border(1.dp, Color(0xFF4A2633).copy(alpha = 0.85f), CircleShape)
                    )
                    Box(
                        Modifier
                            .size(162.dp)
                            .border(1.dp, accent.copy(alpha = 0.18f), CircleShape)
                    )
                    SenshinEyeMark(
                        modifier = Modifier.size(width = 156.dp, height = 94.dp),
                        accent = accent
                    )
                }
                Text(
                    when {
                        status.startsWith("MICRO ACTIF") || status.startsWith("J'entends") ->
                            "MICRO ACTIF — PARLE MAINTENANT"
                        voiceSessionActive -> "OUVERTURE DU MICRO…"
                        microphoneManuallyDisabled -> "MICRO DÉSACTIVÉ — TOUCHE POUR ACTIVER"
                        wakeWordEnabled -> "VEILLE ACTIVE — DIS « SENSHIN »"
                        else -> "TOUCHE L’ŒIL POUR PARLER"
                    },
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    "Ou dis « Senshin » pour me réveiller",
                    color = Color(0xFF9CA9BA),
                    fontSize = 12.sp
                )
                if (assistantSpeaking) {
                    OutlinedButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ARRÊTER LA RÉPONSE VOCALE", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 112.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        Text(
                            "ÉTAT",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            status,
                            color = Color(0xFFE7ECF4),
                            fontSize = 13.sp
                        )
                    }
                }
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101722)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 168.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        Text(
                            "RÉPONSE DE SENSHINIA",
                            color = Color(0xFF8492A6),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            assistantSpeech.ifBlank { "Les réponses de Senshinia apparaîtront ici." },
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SenshinEyeMark(
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFFF4058)
) {
    Canvas(modifier) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val eye = Path().apply {
            moveTo(size.width * 0.04f, center.y)
            cubicTo(size.width * 0.26f, size.height * 0.03f, size.width * 0.74f, size.height * 0.03f, size.width * 0.96f, center.y)
            cubicTo(size.width * 0.74f, size.height * 0.97f, size.width * 0.26f, size.height * 0.97f, size.width * 0.04f, center.y)
            close()
        }
        drawPath(
            eye,
            brush = Brush.linearGradient(
                listOf(Color(0xFFFF8793), accent, Color(0xFF8F1F39))
            )
        )
        drawPath(
            eye,
            color = Color.White.copy(alpha = 0.82f),
            style = Stroke(width = 1.7.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF090D15),
            radius = size.height * 0.35f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFB4BC), accent, Color(0xFF8F1F39)),
                center = center,
                radius = size.height * 0.34f
            ),
            radius = size.height * 0.27f,
            center = center
        )
        drawCircle(
            color = Color(0xFF080B12),
            radius = size.height * 0.14f,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.95f),
            radius = size.height * 0.045f,
            center = androidx.compose.ui.geometry.Offset(
                center.x - size.height * 0.055f,
                center.y - size.height * 0.06f
            )
        )
    }
}


@Composable
private fun RoundsDashboard(
    modifier: Modifier,
    active: Boolean,
    interval: Int,
    startMinute: Int,
    endMinute: Int,
    nextRoundTarget: Long,
    advanceMinutes: Int,
    onAdvanceChange: (Int) -> Unit,
    onStart: (Int, Int, Int) -> Unit,
    onStop: () -> Unit
) {
    var intervalText by remember(interval) { mutableStateOf(interval.toString()) }
    var startText by remember(startMinute) { mutableStateOf(formatDayMinute(startMinute)) }
    var endText by remember(endMinute) { mutableStateOf(formatDayMinute(endMinute)) }
    var validation by remember { mutableStateOf("") }
    var advanceMenuExpanded by remember { mutableStateOf(false) }
    val allowedAdvanceOptions = ROUND_ADVANCE_OPTIONS.filter { it <= minOf(60, (interval - 1).coerceAtLeast(0)) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("PLANNING DE RONDES", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Text("État du planning, horaires et prochaine alerte.", color = Color(0xFF9CA9BA), fontSize = 13.sp)
        Card(Modifier.fillMaxWidth().border(1.dp, Color(0xFF304156), RoundedCornerShape(22.dp)), colors = CardDefaults.cardColors(containerColor = Color(0xFF141F2D)), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ÉTAT DU PLANNING", color = Color(0xFF9CAFC5), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Surface(color = if (active) Color(0xFF173E35) else Color(0xFF343744), shape = RoundedCornerShape(50)) {
                        Text(if (active) "ACTIF" else "ARRÊTÉ", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = if (active) Color(0xFF6DE0A6) else Color(0xFFCFD5DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(if (active) "Les rappels sont programmés pour cette plage." else "Aucun rappel de ronde n'est actuellement actif.", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("${formatDayMinute(startMinute)} → ${formatDayMinute(endMinute)}", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Toutes les $interval minutes", color = Color(0xFF75C9FF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (active && nextRoundTarget > 0L) {
                    val nextText = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(nextRoundTarget))
                    Text("Prochaine ronde : $nextText", color = Color(0xFF77D7B0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                } else Text("Le planning enregistré reste visible même lorsqu'il est arrêté.", color = Color(0xFF9CA9BA), fontSize = 12.sp)
                Text(
                    if (advanceMinutes == 0) "Préavis : à l'heure exacte de chaque ronde."
                    else "Préavis : $advanceMinutes min avant chaque ronde, sans changer l'intervalle.",
                    color = Color(0xFF9CA9BA), fontSize = 12.sp
                )
            }
        }
        Card(Modifier.fillMaxWidth().border(1.dp, Color(0xFF26384B), RoundedCornerShape(22.dp)), colors = CardDefaults.cardColors(containerColor = Color(0xFF101A27)), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("CONFIGURATION", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Exemple proposé : 08:00–20:00, toutes les 60 minutes.", color = Color(0xFF9CA9BA), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = startText, onValueChange = { startText = it.filter { ch -> ch.isDigit() || ch == ':' }.take(5); validation = "" },
                        modifier = Modifier.weight(1f), label = { Text("Début · HH:mm") }, singleLine = true, enabled = !active)
                    OutlinedTextField(value = endText, onValueChange = { endText = it.filter { ch -> ch.isDigit() || ch == ':' }.take(5); validation = "" },
                        modifier = Modifier.weight(1f), label = { Text("Fin · HH:mm") }, singleLine = true, enabled = !active)
                }
                OutlinedTextField(value = intervalText, onValueChange = { intervalText = it.filter(Char::isDigit).take(4); validation = "" },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Intervalle en minutes") }, singleLine = true, enabled = !active)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Prévenir avant chaque ronde", color = Color.White, fontWeight = FontWeight.Medium)
                        Text("Le rythme des rondes ne change pas.", color = Color(0xFF9CA9BA), fontSize = 11.sp)
                    }
                    Box {
                        OutlinedButton(onClick = { advanceMenuExpanded = true }) {
                            Text(if (advanceMinutes == 0) "À l'heure" else "$advanceMinutes min")
                        }
                        DropdownMenu(expanded = advanceMenuExpanded, onDismissRequest = { advanceMenuExpanded = false }) {
                            allowedAdvanceOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(if (option == 0) "À l'heure exacte" else "$option minutes avant") },
                                    onClick = {
                                        onAdvanceChange(option)
                                        advanceMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                if (validation.isNotBlank()) Text(validation, color = Color(0xFFFF8B96), fontSize = 12.sp)
                if (active) {
                    Button(onClick = onStop, modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9B3447), contentColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Text("ARRÊTER LES RONDES", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(onClick = {
                        val every = intervalText.toIntOrNull()
                        val from = parseRoundClock(startText)
                        val to = parseRoundClock(endText)
                        when {
                            every == null || every !in 1..1440 -> validation = "L'intervalle doit être entre 1 et 1 440 minutes."
                            from == null || to == null -> validation = "Saisis les horaires au format HH:mm."
                            from == to -> validation = "Les heures de début et de fin doivent être différentes."
                            else -> { validation = ""; onStart(every, from, to) }
                        }
                    }, modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F9D78), contentColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Text("ACTIVER MANUELLEMENT", fontWeight = FontWeight.Bold)
                    }
                }
                Text("Une seule plage de service est programmée. Les rappels s'arrêtent à l'heure de fin et ne redémarrent pas le lendemain.", color = Color(0xFF8293A8), fontSize = 11.sp)
            }
        }
    }
}
private fun parseRoundClock(value: String): Int? {
    val match = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(value.trim()) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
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
    context: Context,
    modifier: Modifier,
    status: String,
    assistantEnabled: Boolean,
    wakeWordEnabled: Boolean,
    wakeModelReady: Boolean,
    modelDownloading: Boolean,
    mediaControlAccessEnabled: Boolean,
    spotifyClientId: String,
    spotifyPlaylistCount: Int,
    spotifySyncStatus: String,
    onSpotifyClientIdChange: (String) -> Unit,
    onSaveSpotifyClientId: () -> Unit,
    onConnectSpotify: () -> Unit,
    onSyncSpotify: () -> Unit,
    onOpenMediaAccessSettings: () -> Unit,
    onShareLocation: () -> Unit,
    onSetAssistant: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onDownloadModel: () -> Unit
) {
    var spotifyExpanded by remember { mutableStateOf(false) }
    var safetyExpanded by remember { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Paramètres", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        if (status.isNotBlank() && status != "Prêt") {
            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 2)
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
            shape = RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Mode mains libres", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            when {
                                wakeWordEnabled -> "Mot « Senshin » activé"
                                !wakeModelReady -> "Modèle vocal à installer"
                                !assistantEnabled -> "Assistant Android à configurer"
                                else -> "Prêt à être activé"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = wakeWordEnabled,
                        onCheckedChange = onToggleWakeWord,
                        enabled = wakeModelReady && assistantEnabled
                    )
                }
                if (!wakeModelReady) {
                    OutlinedButton(
                        onClick = onDownloadModel,
                        enabled = !modelDownloading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (modelDownloading) "Installation…" else "Installer le modèle vocal")
                    }
                }
                TextButton(onClick = onSetAssistant, modifier = Modifier.fillMaxWidth()) {
                    Text(if (assistantEnabled) "Assistant Android configuré" else "Définir Senshinia comme assistant")
                }
                Text(
                    "Pour la veille écran éteint sur POCO : démarrage automatique et batterie sans restriction.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
            shape = RoundedCornerShape(17.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Commandes musicales", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        if (mediaControlAccessEnabled) "Accès aux notifications activé" else "Accès aux notifications requis",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                TextButton(onClick = onOpenMediaAccessSettings) {
                    Text(if (mediaControlAccessEnabled) "Gérer" else "Activer")
                }
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
            shape = RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { spotifyExpanded = !spotifyExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Spotify", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("$spotifyPlaylistCount playlist(s) synchronisée(s)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Text(if (spotifyExpanded) "−" else "+", color = Color.White, fontSize = 22.sp)
                }
                if (spotifyExpanded) {
                    OutlinedTextField(
                        value = spotifyClientId,
                        onValueChange = onSpotifyClientIdChange,
                        label = { Text("Client ID Spotify") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "URI de redirection : ${SpotifyPersonalLibrary.REDIRECT_URI}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                    if (spotifySyncStatus.isNotBlank()) {
                        Text(spotifySyncStatus, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = onSaveSpotifyClientId,
                        enabled = spotifyClientId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Enregistrer") }
                    Button(
                        onClick = onConnectSpotify,
                        enabled = spotifyClientId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Connecter Spotify") }
                    OutlinedButton(
                        onClick = onSyncSpotify,
                        enabled = spotifyClientId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Synchroniser les playlists") }
                }
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
            shape = RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { safetyExpanded = !safetyExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Sécurité et diagnostics", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Urgence, contacts et rapports techniques", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Text(if (safetyExpanded) "−" else "+", color = Color.White, fontSize = 22.sp)
                }
                if (safetyExpanded) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } catch (_: Exception) {
                                    onOpenAppInfo()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Vérifier l'affichage plein écran des appels")
                        }
                    }
                    EmergencySettingsCard(context)
                    SenshinCrashDiagnosticsCard(context)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShareLocation, modifier = Modifier.weight(1f)) {
                Text("Partager ma position", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.weight(1f)) {
                Text("Réglages Android", fontSize = 11.sp)
            }
        }
    }
}

private fun openChatGpt(context: Context): Boolean {
    val launchIntent = try {
        context.packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
    } catch (error: Exception) {
        android.util.Log.w("SenshinChatGPT", "Recherche de l'application ChatGPT impossible.", error)
        null
    }
    if (launchIntent != null) {
        try {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return true
        } catch (error: Exception) {
            android.util.Log.w("SenshinChatGPT", "Lancement de ChatGPT impossible ; ouverture du site en secours.", error)
        }
    }
    return try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (error: Exception) {
        android.util.Log.e("SenshinChatGPT", "L'application et le site ChatGPT sont indisponibles.", error)
        false
    }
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
    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
        if (number.isNotBlank()) data = Uri.fromParts("tel", number, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    try {
        // Android resolves ACTION_DIAL to the user's selected phone application.
        context.startActivity(dialIntent)
    } catch (error: Exception) {
        android.util.Log.e("SenshinPhone", "Impossible d'ouvrir l'application Téléphone Android.", error)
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

private fun createBestSpeechRecognizer(context: Context): SpeechRecognizer? {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) return null
    val services = try {
        context.packageManager.queryIntentServices(
            Intent(RecognitionService.SERVICE_INTERFACE),
            PackageManager.MATCH_DEFAULT_ONLY
        )
    } catch (error: Exception) {
        android.util.Log.w("SenshinSpeech", "Liste des moteurs vocaux indisponible.", error)
        emptyList()
    }
    val configuredService = Settings.Secure.getString(
        context.contentResolver,
        "voice_recognition_service"
    )?.let(ComponentName::unflattenFromString)
        ?.takeIf { configured ->
            configured.packageName != context.packageName &&
                services.any { resolve ->
                    val info = resolve.serviceInfo
                    info != null && info.enabled && info.exported &&
                        info.packageName == configured.packageName &&
                        info.name == configured.className
                }
        }

    val googleService = services.asSequence()
        .mapNotNull { it.serviceInfo }
        .firstOrNull {
            it.enabled && it.exported &&
                it.packageName == "com.google.android.googlequicksearchbox"
        }?.let { ComponentName(it.packageName, it.name) }

    val selectedService = configuredService ?: googleService
    return try {
        if (selectedService != null) {
            android.util.Log.i("SenshinSpeech", "Moteur vocal sélectionné : $selectedService")
            SpeechRecognizer.createSpeechRecognizer(context, selectedService)
        } else {
            android.util.Log.i("SenshinSpeech", "Utilisation du moteur vocal par défaut d'Android.")
            SpeechRecognizer.createSpeechRecognizer(context)
        }
    } catch (error: Exception) {
        android.util.Log.w("SenshinSpeech", "Moteur vocal préféré indisponible ; repli sur Android.", error)
        try { SpeechRecognizer.createSpeechRecognizer(context) }
        catch (fallbackError: Exception) {
            android.util.Log.e("SenshinSpeech", "Aucun moteur vocal Android ne peut être créé.", fallbackError)
            null
        }
    }
}

private fun isPhoneCallActive(context: Context): Boolean {
    return try {
        context.getSystemService(android.telecom.TelecomManager::class.java)?.isInCall == true
    } catch (_: Exception) { false }
}

private fun speechIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fr-FR")
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 7)
    // Leave room for a stressed speaker to pause mid-command; recognition engines
    // may clamp these optional values, so the app also retries bounded capture failures.
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1_000L)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5_000L)
    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
    putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle naturellement à Senshin")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        putStringArrayListExtra(
            RecognizerIntent.EXTRA_BIASING_STRINGS,
            arrayListOf(
                "Senshin", "Senshinia", "Google Agenda", "rendez-vous", "rappelle-moi",
                "rappel", "cinq minutes avant", "dix minutes avant", "quinze minutes avant",
                "une heure avant", "demain", "après-demain", "dictaphone", "enregistre",
                "Waze", "ouvre Waze", "Google Maps", "ouvre Google Maps", "GPS",
                "navigue vers", "itinéraire", "conduis-moi", "emmène-moi",
                "Spotify", "playlist", "lance ma playlist", "joue ma playlist",
                "monte le son", "baisse le son", "volume", "morceau suivant",
                "appelle", "appelle Anna", "appelle le pompier", "appelle les pompiers",
                "appelle les sapeurs-pompiers", "pompiers", "sapeurs-pompiers", "18",
                "appelle le SAMU", "SAMU", "15", "appelle le SAMU social", "SAMU social", "115",
                "appelle la police", "police", "appelle les forces de l'ordre", "forces de l'ordre",
                "appelle la gendarmerie", "gendarmerie", "17", "appelle les secours", "secours", "112",
                "alerte attentat", "alerte enlèvement", "197",
                "114", "115", "119", "191", "196", "main courante", "ronde", "sécurité",
                "Carnoules", "La Garde", "Cuers", "Brignoles", "Puget-Ville"
            )
        )
        putExtra(RecognizerIntent.EXTRA_ENABLE_BIASING_DEVICE_CONTEXT, true)
        putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
    }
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

internal fun encryptLocalValue(raw: String): String? = try {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, getLocalVaultKey())
    val encrypted = cipher.doFinal(raw.toByteArray(Charsets.UTF_8))
    Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
} catch (_: Exception) { null }

internal fun decryptLocalValue(payload: String): String? = try {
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

private fun loadTasks(context: Context): List<QuickTask> {
    val payload = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        .getString(SECURE_TASKS, null) ?: return emptyList()
    val raw = decryptLocalValue(payload) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            QuickTask(
                id = item.getLong("id"),
                label = item.getString("label"),
                createdAt = item.getLong("createdAt"),
                completed = item.optBoolean("completed", false)
            )
        }.sortedByDescending { it.createdAt }
    } catch (error: Exception) {
        android.util.Log.e("SenshinTasks", "Lecture de la liste de tâches impossible.", error)
        emptyList()
    }
}

private fun persistTasks(context: Context, tasks: List<QuickTask>): Boolean {
    val array = JSONArray()
    tasks.forEach { task ->
        array.put(
            JSONObject()
                .put("id", task.id)
                .put("label", task.label)
                .put("createdAt", task.createdAt)
                .put("completed", task.completed)
        )
    }
    val encrypted = encryptLocalValue(array.toString()) ?: return false
    context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(SECURE_TASKS, encrypted).apply()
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

private fun chooseBestVoiceCandidate(
    candidates: List<String>,
    confidenceScores: FloatArray?
): String {
    val clean = candidates.mapIndexedNotNull { index, candidate ->
        candidate.trim().takeIf { it.isNotBlank() }?.let { Triple(index, it, confidenceScores?.getOrNull(index)) }
    }
    if (clean.isEmpty()) return ""
    // SpeechRecognizer returns its N-best candidates in rank order. Only use
    // confidence scores when it actually provides valid scores; never replace the
    // engine's best full sentence with a weaker alternative just because it has
    // one keyword such as "rappel" or "note".
    val scored = clean.filter { it.third != null && it.third!! >= 0f }
    return if (scored.isNotEmpty()) scored.maxByOrNull { it.third!! }!!.second else clean.first().second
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
    val unit = Regex("""\b(minutes?|mins?|min|mn|heures?|h|jours?)\b""").find(command) ?: return null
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
    val multiplier = when {
        unit.value.startsWith("heure") || unit.value == "h" -> 60
        unit.value.startsWith("jour") -> 1_440
        else -> 1
    }
    return (rawNumber * multiplier).takeIf { it in 1..43_200 }
}

private fun extractRelativeReminderLabel(raw: String): String {
    return raw.trim()
        .replace(Regex("""(?i)^(?:hey|hé)?\s*senshin(?:\s*ia)?[, :]*"""), "")
        .replace(Regex("""(?i)^rappelle(?:-moi| moi)?\s*"""), "")
        .replace(Regex("""(?i)^préviens(?:-moi| moi)?\s*"""), "")
        .replace(Regex("""(?i)^previens(?:-moi| moi)?\s*"""), "")
        .replace(
            Regex("""(?i)\b(?:dans|en)\s+(?:\d+|un|une|deux|trois|quatre|cinq|six|sept|huit|neuf|dix|onze|douze|treize|quatorze|quinze|seize|dix-sept|dix-huit|dix-neuf|vingt|trente|quarante|cinquante|soixante)\s*(?:minutes?|mins?|min|mn|heures?|h|jours?)\b"""),
            " "
        )
        .replace(Regex("""(?i)^\s*(?:de|d')\s*"""), "")
        .replace(Regex("""(?i)\s+(?:s'il te plaît|s il te plait|stp|svp)$"""), "")
        .replace(Regex("""\s+"""), " ")
        .trim(' ', '.', ',', ':', ';', '-')
        .ifBlank { "Ton rappel Senshin" }
}

private data class RoundTimeRange(val startMinute: Int, val endMinute: Int)

private fun parseRoundTimeRange(command: String): RoundTimeRange? {
    val normalized = normalizeContactName(command)
    val pattern = Regex("""(?<!\d)(\d{1,2})\s*(?:h\s*(\d{2})?|heures?(?:\s+(\d{1,2}))?)\b""")
    val matches = pattern.findAll(normalized).take(3).toList()
    if (matches.size < 2) return null

    fun parseTime(match: MatchResult, nextTimeStart: Int): Int? {
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].takeIf { it.isNotBlank() }?.toIntOrNull()
            ?: match.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()
            ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null
        val suffixStart = (match.range.last + 1).coerceAtMost(normalized.length)
        val suffixEnd = minOf(normalized.length, match.range.last + 22, nextTimeStart)
        val suffix = normalized.substring(suffixStart, suffixEnd)
        if ((suffix.contains("soir") || suffix.contains("apres midi")) && hour in 1..11) hour += 12
        if (suffix.contains("matin") && hour == 12) hour = 0
        if (suffix.contains("minuit")) hour = 0
        if (suffix.contains("midi") && hour in 1..11) hour = 12
        return hour * 60 + minute
    }

    val start = parseTime(matches[0], matches[1].range.first) ?: return null
    val end = parseTime(matches[1], normalized.length) ?: return null
    if (start == end) return null
    return RoundTimeRange(start, end)
}

private fun formatDayMinute(minutes: Int): String =
    String.format(Locale.FRANCE, "%02d:%02d", minutes / 60, minutes % 60)

private const val KEY_ONE_SHOT_TEXT = "one_shot_reminder_text"
private const val KEY_ONE_SHOT_AT = "one_shot_reminder_at"
private const val ONE_SHOT_REQUEST_CODE = 2
private const val ONE_SHOT_CHANNEL_ID = "senshin_one_shot_v2"

private fun scheduleOneShotReminder(context: Context, minutes: Int, message: String): Boolean {
    if (minutes !in 1..43_200) return false
    val triggerAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes.toLong())
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putLong(KEY_ONE_SHOT_AT, triggerAt)
        .putString(KEY_ONE_SHOT_TEXT, message)
        .apply()
    val scheduled = scheduleOneShotAt(context, triggerAt)
    if (!scheduled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_ONE_SHOT_AT).remove(KEY_ONE_SHOT_TEXT).apply()
    }
    return scheduled
}

private fun scheduleOneShotAt(context: Context, triggerAt: Long): Boolean {
    if (triggerAt <= System.currentTimeMillis()) return false
    return try {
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
        true
    } catch (error: Exception) {
        android.util.Log.e("SenshinReminder", "Programmation du rappel impossible.", error)
        false
    }
}

private fun scheduleOneShotReminderAt(context: Context, triggerAt: Long, message: String): Boolean {
    if (triggerAt <= System.currentTimeMillis()) return false
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putLong(KEY_ONE_SHOT_AT, triggerAt)
        .putString(KEY_ONE_SHOT_TEXT, message)
        .apply()
    val scheduled = scheduleOneShotAt(context, triggerAt)
    if (!scheduled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_ONE_SHOT_AT).remove(KEY_ONE_SHOT_TEXT).apply()
    }
    return scheduled
}

private fun cancelOneShotReminder(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val existing = prefs.getLong(KEY_ONE_SHOT_AT, 0L) != 0L
    return try {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context,
            ONE_SHOT_REQUEST_CODE,
            Intent(context, OneShotReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            manager.cancel(pending)
            pending.cancel()
        }
        prefs.edit().remove(KEY_ONE_SHOT_AT).remove(KEY_ONE_SHOT_TEXT).apply()
        existing
    } catch (error: Exception) {
        android.util.Log.e("SenshinReminder", "Annulation du rappel impossible.", error)
        false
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
                SenshinNotificationAudio.channel(
                    ONE_SHOT_CHANNEL_ID,
                    "Rappels personnels Senshin",
                    "Rappels sonores Senshinia utilisant le volume des notifications Android."
                )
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

private fun scheduleFirstWindowedRound(
    context: Context,
    interval: Int,
    advance: Int,
    startMinute: Int,
    endMinute: Int
): Long? {
    val now = System.currentTimeMillis()
    val target = nextRoundTarget(now, interval, startMinute, endMinute) ?: return null
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putLong(KEY_NEXT_TARGET, target)
        .apply()
    scheduleAt(
        context,
        roundReminderTriggerAt(target, advance, startMinute, endMinute).coerceAtLeast(now + 1000L)
    )
    return target
}

private fun nextRoundTarget(now: Long, interval: Int, startMinute: Int, endMinute: Int): Long? {
    if (interval !in 1..1440 || startMinute !in 0..1439 || endMinute !in 0..1439 || startMinute == endMinute) return null

    val today = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, startMinute / 60)
        set(Calendar.MINUTE, startMinute % 60)
    }
    val todayEnd = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, endMinute / 60)
        set(Calendar.MINUTE, endMinute % 60)
    }

    val overnight = endMinute <= startMinute
    val shiftStart: Calendar
    val shiftEnd: Calendar
    if (!overnight) {
        // A daytime shift is a one-off: once its end time has passed, do not roll it to tomorrow.
        if (now > todayEnd.timeInMillis) return null
        shiftStart = todayStart
        shiftEnd = todayEnd
    } else if (now <= todayEnd.timeInMillis) {
        // Before or exactly at the morning end of an overnight shift: use yesterday's start.
        shiftStart = (todayStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        shiftEnd = todayEnd
    } else {
        // Between the morning end and evening start: prepare tonight's shift, only once.
        shiftStart = todayStart
        shiftEnd = (todayEnd.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    }

    val startAt = shiftStart.timeInMillis
    val endAt = shiftEnd.timeInMillis
    if (now > endAt) return null

    val step = TimeUnit.MINUTES.toMillis(interval.toLong())
    val candidate = if (now <= startAt) {
        startAt
    } else {
        val elapsed = now - startAt
        val intervals = (elapsed + step - 1L) / step
        startAt + intervals * step
    }
    // Always include the exact shift end as the final alert, even when the interval does not divide the range.
    return minOf(candidate, endAt)
}

private fun roundShiftEndForTarget(target: Long, startMinute: Int, endMinute: Int): Long {
    val shiftStart = Calendar.getInstance().apply {
        timeInMillis = target
        val minuteOfDay = get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)
        if (endMinute <= startMinute && minuteOfDay < startMinute) {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        set(Calendar.HOUR_OF_DAY, startMinute / 60)
        set(Calendar.MINUTE, startMinute % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val shiftEnd = (shiftStart.clone() as Calendar).apply {
        if (endMinute <= startMinute) add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, endMinute / 60)
        set(Calendar.MINUTE, endMinute % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return shiftEnd.timeInMillis
}

private fun roundReminderTriggerAt(
    target: Long,
    advance: Int,
    startMinute: Int,
    endMinute: Int
): Long {
    return target - TimeUnit.MINUTES.toMillis(advance.coerceIn(0, 60).toLong())
}

private fun nextRoundTargetAfter(
    currentTarget: Long,
    interval: Int,
    startMinute: Int,
    endMinute: Int
): Long? {
    val shiftEnd = roundShiftEndForTarget(currentTarget, startMinute, endMinute)
    if (currentTarget >= shiftEnd) return null
    val nextCandidate = currentTarget + TimeUnit.MINUTES.toMillis(interval.toLong())
    return minOf(nextCandidate, shiftEnd)
}

private fun finishWindowedRoundSchedule(context: Context, prefs: android.content.SharedPreferences) {
    // Stop this shift while retaining its saved hours for the next manual activation.
    prefs.edit()
        .putBoolean(KEY_ACTIVE, false)
        .putBoolean(KEY_ROUND_WINDOW_ENABLED, true)
        .remove(KEY_NEXT_TARGET)
        .apply()
    cancelAlarm(context)
}

private fun scheduleNextRound(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_ACTIVE, false)) return
    if (!prefs.getBoolean(KEY_ROUND_WINDOW_ENABLED, false)) {
        // Legacy unbounded schedules from older app versions are not resumed.
        finishWindowedRoundSchedule(context, prefs)
        return
    }
    val interval = prefs.getInt(KEY_INTERVAL, 90)
    val advance = prefs.getInt(KEY_ADVANCE, 0)
    val startMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 0)
    val endMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 1439)
    val currentTarget = prefs.getLong(KEY_NEXT_TARGET, 0L)
    val target = if (currentTarget > 0L) {
        nextRoundTargetAfter(currentTarget, interval, startMinute, endMinute)
    } else null

    if (target == null) {
        finishWindowedRoundSchedule(context, prefs)
        return
    }

    val now = System.currentTimeMillis()
    prefs.edit().putLong(KEY_NEXT_TARGET, target).apply()
    scheduleAt(
        context,
        roundReminderTriggerAt(target, advance, startMinute, endMinute).coerceAtLeast(now + 1000L)
    )
}

private fun scheduleAt(context: Context, triggerAt: Long): Boolean {
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pending = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, RoundAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val safeTriggerAt = triggerAt.coerceAtLeast(System.currentTimeMillis() + 1000L)
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            // No special exact-alarm access: retain a wake-up alarm, but Android may defer it in idle mode.
            android.util.Log.w(
                "SenshinRoundAlarm",
                "Exact-alarm access unavailable; using setAndAllowWhileIdle fallback."
            )
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pending)
        } else {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pending)
            } catch (securityError: SecurityException) {
                // Permission may have been revoked between the capability check and the scheduling call.
                android.util.Log.w(
                    "SenshinRoundAlarm",
                    "Exact-alarm access changed during scheduling; using inexact fallback.",
                    securityError
                )
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTriggerAt, pending)
            }
        }
        true
    } catch (error: Exception) {
        android.util.Log.e("SenshinRoundAlarm", "Impossible de programmer la prochaine ronde.", error)
        false
    }
}

private fun restoreRoundAlarm(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_ACTIVE, false)) return
    if (!prefs.getBoolean(KEY_ROUND_WINDOW_ENABLED, false)) {
        finishWindowedRoundSchedule(context, prefs)
        return
    }

    val interval = prefs.getInt(KEY_INTERVAL, 90)
    val advance = prefs.getInt(KEY_ADVANCE, 0)
    val startMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 0)
    val endMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 1439)
    val now = System.currentTimeMillis()
    val target = prefs.getLong(KEY_NEXT_TARGET, 0L)

    if (target <= 0L) {
        finishWindowedRoundSchedule(context, prefs)
        return
    }

    val triggerAt = roundReminderTriggerAt(target, advance, startMinute, endMinute)
    if (triggerAt <= now) {
        val shiftEnd = roundShiftEndForTarget(target, startMinute, endMinute)
        val catchUpDeadline = shiftEnd + TimeUnit.MINUTES.toMillis(30L)

        // Recover only within the active shift (plus a short grace period); never replay a backlog.
        if (now > catchUpDeadline) {
            finishWindowedRoundSchedule(context, prefs)
            return
        }

        var missedTarget = target
        var nextTarget = nextRoundTargetAfter(missedTarget, interval, startMinute, endMinute)
        while (
            nextTarget != null &&
            roundReminderTriggerAt(nextTarget, advance, startMinute, endMinute) <= now
        ) {
            missedTarget = nextTarget
            nextTarget = nextRoundTargetAfter(missedTarget, interval, startMinute, endMinute)
        }

        if (nextTarget == null) {
            finishWindowedRoundSchedule(context, prefs)
        } else {
            prefs.edit().putLong(KEY_NEXT_TARGET, nextTarget).apply()
            scheduleAt(
                context,
                roundReminderTriggerAt(nextTarget, advance, startMinute, endMinute)
                    .coerceAtLeast(now + 1000L)
            )
        }

        // Persist the next target (or deactivate the completed shift) before notifying,
        // so an activity resume cannot send the same catch-up alert twice.
        postRoundReminder(context, missedTarget, delayed = true)
        return
    }

    scheduleAt(context, triggerAt)
}

private fun cancelAlarm(context: Context) {
    val pending = PendingIntent.getBroadcast(context, 1, Intent(context, RoundAlarmReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (pending != null) (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
}

private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val previousSound = manager.getNotificationChannel(LEGACY_CHANNEL_ID)?.sound
            val sound = previousSound ?: Uri.parse("android.resource://${context.packageName}/${R.raw.round_alert}")
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Alertes de ronde", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(sound, audioAttributes)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 170, 120, 170, 120, 170, 120, 170)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }
    }
}

private fun postRoundReminder(context: Context, target: Long, delayed: Boolean) {
    try {
        createNotificationChannel(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val advance = prefs.getInt(KEY_ADVANCE, 0)
        val isWindowed = prefs.getBoolean(KEY_ROUND_WINDOW_ENABLED, false)
        val startMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 0)
        val endMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 1439)
        val isFinalRound = isWindowed && target > 0L &&
            target >= roundShiftEndForTarget(target, startMinute, endMinute)
        val effectiveAdvance = advance.coerceIn(0, 60)
        val timeText = if (target > 0L) {
            SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(target))
        } else {
            ""
        }

        val message = if (delayed) {
            if (timeText.isNotBlank()) {
                "Rappel de ronde retardé. Horaire prévu : $timeText."
            } else {
                "Rappel de ronde retardé."
            }
        } else {
            when {
                isFinalRound && effectiveAdvance > 0 ->
                    "Ta dernière ronde commence à $timeText. Départ dans $effectiveAdvance minute(s). Fin de service ensuite."
                isFinalRound ->
                    "C'est l'heure de ta dernière ronde. Fin de service."
                effectiveAdvance <= 0 ->
                    "C'est l'heure de ta ronde."
                timeText.isNotBlank() ->
                    "Ta ronde commence à $timeText. Départ dans $effectiveAdvance minute(s)."
                else ->
                    "Ta ronde commence dans $effectiveAdvance minute(s)."
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Senshinia — rappel de ronde")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0, 170, 120, 170, 120, 170, 120, 170))
            .setAutoCancel(true)
            .build()

        if (
            Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            context.getSystemService(NotificationManager::class.java).notify(1001, notification)
        } else {
            android.util.Log.w(
                "SenshinRoundAlarm",
                "Notification non envoyée : POST_NOTIFICATIONS n'est pas accordée."
            )
        }
    } catch (error: Exception) {
        android.util.Log.e("SenshinRoundAlarm", "Échec de l'envoi du rappel de ronde.", error)
    }
}

class RoundAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val advance = prefs.getInt(KEY_ADVANCE, 0)
        val target = prefs.getLong(KEY_NEXT_TARGET, 0L)
        val startMinute = prefs.getInt(KEY_ROUND_START_MINUTE, 0)
        val endMinute = prefs.getInt(KEY_ROUND_END_MINUTE, 1439)
        val scheduledFor = if (target > 0L) {
            roundReminderTriggerAt(target, advance, startMinute, endMinute)
        } else {
            0L
        }
        val delayed = scheduledFor > 0L &&
            System.currentTimeMillis() - scheduledFor >= TimeUnit.MINUTES.toMillis(1L)

        try {
            postRoundReminder(context, target, delayed)
        } finally {
            // A notification failure must never prevent the next round from being scheduled.
            try {
                scheduleNextRound(context)
            } catch (error: Exception) {
                android.util.Log.e("SenshinRoundAlarm", "Échec de la programmation de la ronde suivante.", error)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                restoreRoundAlarm(context)
                restoreOneShotReminder(context)
                CalendarReminderScheduler.restore(context)
            }
        }
    }
}