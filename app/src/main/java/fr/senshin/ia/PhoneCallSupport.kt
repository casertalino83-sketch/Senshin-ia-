package fr.senshin.ia

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.Locale

private val PhoneBackground = Color(0xFF101820)
private val PhonePanel = Color(0xFF1B2732)
private val PhoneMuted = Color(0xFF9EADB8)
private val PhoneGreen = Color(0xFF20B66A)
private val PhoneRed = Color(0xFFE44848)
private val PhoneBlue = Color(0xFF69A9F5)

private const val CALL_NOTIFICATION_CHANNEL = "senshin_ongoing_calls"
private const val INCOMING_CALL_NOTIFICATION_CHANNEL = "senshin_incoming_calls_v2"
private const val CALL_NOTIFICATION_ID = 4810
private const val ACTION_CALL_ANSWER = "fr.senshin.ia.action.CALL_ANSWER"
private const val ACTION_CALL_REJECT = "fr.senshin.ia.action.CALL_REJECT"
private const val ACTION_CALL_TOGGLE_MUTE = "fr.senshin.ia.action.CALL_TOGGLE_MUTE"
private const val ACTION_CALL_TOGGLE_SPEAKER = "fr.senshin.ia.action.CALL_TOGGLE_SPEAKER"
private const val ACTION_CALL_END = "fr.senshin.ia.action.CALL_END"
private const val ACTION_CALL_RESTORE = "fr.senshin.ia.action.CALL_RESTORE"

internal object SenshinCallUi {
    var currentCall: Call? by mutableStateOf(null)
    var callState: Int by mutableStateOf(Call.STATE_DISCONNECTED)
    var callerLabel: String by mutableStateOf("Appel")
    var callerNumber: String by mutableStateOf("")
    var connectedAt: Long by mutableLongStateOf(0L)
    var muted: Boolean by mutableStateOf(false)
    var speaker: Boolean by mutableStateOf(false)
    var bluetooth: Boolean by mutableStateOf(false)
    var bluetoothAvailable: Boolean by mutableStateOf(false)
    var emergencyAnnouncementStatus: String by mutableStateOf("")
    var service: SenshinInCallService? = null
}

class SenshinInCallService : InCallService() {
    private val callbacks = mutableMapOf<Call, Call.Callback>()
    private var callNotificationInForeground = false

    private fun ensureCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CALL_NOTIFICATION_CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CALL_NOTIFICATION_CHANNEL,
                    "Appel en cours — Senshinia",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Accès rapide à l'appel en cours, avec son correspondant et sa durée."
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
        if (manager.getNotificationChannel(INCOMING_CALL_NOTIFICATION_CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    INCOMING_CALL_NOTIFICATION_CHANNEL,
                    "Appels entrants — Senshinia",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Affichage prioritaire de l'interface d'appel entrant Senshinia."
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
            )
        }
    }

    private fun callActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, SenshinCallNotificationReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun refreshOngoingCallNotification(call: Call? = SenshinCallUi.currentCall) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (call == null || call.state == Call.STATE_DISCONNECTED) {
            removeOngoingCallNotification(manager)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            android.util.Log.w("SenshinPhone", "Notification d'appel non affichée : autorisation POST_NOTIFICATIONS absente.")
            return
        }
        ensureCallNotificationChannel()

        val active = call.state == Call.STATE_ACTIVE || call.state == Call.STATE_HOLDING
        val openCall = Intent(this, SenshinCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this, 4810, openCall,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val status = when (call.state) {
            Call.STATE_RINGING -> "Appel entrant"
            Call.STATE_DIALING -> "Appel sortant"
            Call.STATE_CONNECTING -> "Connexion en cours"
            Call.STATE_ACTIVE -> "Appel en cours"
            Call.STATE_HOLDING -> "Appel en attente"
            else -> "Appel"
        }
        val incoming = call.state == Call.STATE_RINGING
        val channelId = if (incoming) INCOMING_CALL_NOTIFICATION_CHANNEL else CALL_NOTIFICATION_CHANNEL
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(SenshinCallUi.callerLabel.ifBlank { "Appel" })
            .setContentText(if (call.state == Call.STATE_ACTIVE && SenshinCallUi.emergencyAnnouncementStatus.isNotBlank()) SenshinCallUi.emergencyAnnouncementStatus else status)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(if (incoming) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setContentIntent(openPending)
            .setDeleteIntent(callActionPendingIntent(ACTION_CALL_RESTORE, 4816))

        if (active && SenshinCallUi.connectedAt > 0L) {
            builder.setWhen(SenshinCallUi.connectedAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
        } else {
            builder.setShowWhen(false)
        }

        val person = Person.Builder()
            .setName(SenshinCallUi.callerLabel.ifBlank { "Correspondant" })
            .setImportant(true)
            .build()
        if (call.state == Call.STATE_RINGING) {
            // Incoming-call notifications need a full-screen route to the dialer UI;
            // starting an Activity directly from a background service is not reliable.
            builder.setFullScreenIntent(openPending, true)
            builder.setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    person,
                    callActionPendingIntent(ACTION_CALL_REJECT, 4812),
                    callActionPendingIntent(ACTION_CALL_ANSWER, 4811)
                )
            )
        } else {
            if (active) {
                builder.setStyle(
                    NotificationCompat.CallStyle.forOngoingCall(
                        person,
                        callActionPendingIntent(ACTION_CALL_END, 4815)
                    )
                )
            } else {
                builder.addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Annuler l'appel",
                    callActionPendingIntent(ACTION_CALL_END, 4815)
                )
            }
            builder.addAction(
                android.R.drawable.ic_lock_silent_mode_off,
                if (SenshinCallUi.muted) "Activer micro" else "Couper micro",
                callActionPendingIntent(ACTION_CALL_TOGGLE_MUTE, 4813)
            )
            builder.addAction(
                android.R.drawable.ic_lock_silent_mode_off,
                if (SenshinCallUi.speaker) "Désactiver HP" else "Haut-parleur",
                callActionPendingIntent(ACTION_CALL_TOGGLE_SPEAKER, 4814)
            )
        }
        val notification = builder.build()
        if (call.state != Call.STATE_RINGING && canUsePhoneCallForegroundService()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        CALL_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                    )
                } else {
                    startForeground(CALL_NOTIFICATION_ID, notification)
                }
                callNotificationInForeground = true
            } catch (error: Exception) {
                android.util.Log.w("SenshinPhone", "Le service d'appel de premier plan n'a pas démarré ; notification simple utilisée.", error)
                manager.notify(CALL_NOTIFICATION_ID, notification)
            }
        } else {
            if (callNotificationInForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                callNotificationInForeground = false
            }
            manager.notify(CALL_NOTIFICATION_ID, notification)
        }
    }

    private fun canUsePhoneCallForegroundService(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                getSystemService(TelecomManager::class.java)?.defaultDialerPackage == packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun removeOngoingCallNotification(manager: NotificationManager? = getSystemService(NotificationManager::class.java)) {
        try {
            if (callNotificationInForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                callNotificationInForeground = false
            } else {
                manager?.cancel(CALL_NOTIFICATION_ID)
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinPhone", "Impossible de retirer la notification d'appel.", error)
        }
    }

    private val announcedEmergencyCalls = mutableSetOf<Call>()
    private val pendingAnnouncements = java.util.concurrent.ConcurrentHashMap<Call, String>()
    private val startedAnnouncements = java.util.concurrent.ConcurrentHashMap.newKeySet<Call>()
    private val speakerRouteRequests = java.util.concurrent.ConcurrentHashMap.newKeySet<Call>()
    private val announcementRouteTimeouts = java.util.concurrent.ConcurrentHashMap<Call, Runnable>()
    private var availableCallEndpoints: List<CallEndpoint> = emptyList()
    private var emergencyTts: android.speech.tts.TextToSpeech? = null
    private val announcementHandler = Handler(Looper.getMainLooper())
    private val dtmfHandler = Handler(Looper.getMainLooper())
    private var dtmfCall: Call? = null
    private var dtmfStopTask: Runnable? = null

    private fun stopCurrentDtmfTone() {
        dtmfStopTask?.let(dtmfHandler::removeCallbacks)
        dtmfStopTask = null
        try { dtmfCall?.stopDtmfTone() } catch (_: Exception) { }
        dtmfCall = null
    }

    fun sendDtmfDigit(digit: Char) {
        if (digit !in "0123456789*#") return
        val call = SenshinCallUi.currentCall ?: return
        stopCurrentDtmfTone()
        try {
            call.playDtmfTone(digit)
            dtmfCall = call
            val stopTask = Runnable {
                if (dtmfCall === call) {
                    try { call.stopDtmfTone() } catch (_: Exception) { }
                    dtmfCall = null
                }
                dtmfStopTask = null
            }
            dtmfStopTask = stopTask
            dtmfHandler.postDelayed(stopTask, 180L)
        } catch (error: Exception) {
            android.util.Log.w("SenshinPhone", "Impossible d'envoyer la touche DTMF $digit.", error)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        SenshinCallUi.service = this
        SenshinCallUi.currentCall = call
        syncCall(call)
        ensureCallNotificationChannel()
        refreshOngoingCallNotification(call)
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) = syncCall(call)
            override fun onDetailsChanged(call: Call, details: Call.Details) = syncCall(call)
        }
        callbacks[call] = callback
        call.registerCallback(callback)
        // Telecom invokes onBringToForeground when its in-call UI should be shown.
        // The high-importance CallStyle notification above is the lock-screen fallback.
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        try {
            val launch = Intent(this, SenshinCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("senshin_show_dialpad", showDialpad)
            }
            startActivity(launch)
        } catch (error: Exception) {
            android.util.Log.e("SenshinPhone", "Telecom a demandé l'affichage de l'appel, mais Senshinia n'a pas pu ouvrir son écran.", error)
        }
    }

    override fun onCallRemoved(call: Call) {
        if (dtmfCall === call) stopCurrentDtmfTone()
        pendingAnnouncements.remove(call)
        startedAnnouncements.remove(call)
        speakerRouteRequests.remove(call)
        announcementRouteTimeouts.remove(call)?.let(announcementHandler::removeCallbacks)
        announcedEmergencyCalls.remove(call)
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (SenshinCallUi.currentCall === call) {
            SenshinCallUi.currentCall = null
            SenshinCallUi.callState = Call.STATE_DISCONNECTED
            SenshinCallUi.callerLabel = "Appel terminé"
            SenshinCallUi.callerNumber = ""
            SenshinCallUi.connectedAt = 0L
            SenshinCallUi.muted = false
            SenshinCallUi.speaker = false
            SenshinCallUi.bluetooth = false
            SenshinCallUi.bluetoothAvailable = false
            SenshinCallUi.emergencyAnnouncementStatus = ""
            removeOngoingCallNotification()
        }
        if (SenshinCallUi.currentCall == null) {
            SenshinCallUi.service = null
            emergencyTts?.stop()
            emergencyTts?.shutdown()
            emergencyTts = null
        }
        super.onCallRemoved(call)
    }

    private fun syncCall(call: Call) {
        SenshinCallUi.callState = call.state
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        SenshinCallUi.callerNumber = number
        val savedName = resolvePhoneContactName(number)
        val carrierName = call.details.callerDisplayName?.toString()?.takeIf {
            it.isNotBlank() && it.filter(Char::isDigit).length < 6
        }
        SenshinCallUi.callerLabel = savedName ?: carrierName ?: when {
            number.isBlank() -> "Numéro masqué"
            else -> "Appel inconnu"
        }
        if (call.state == Call.STATE_ACTIVE && SenshinCallUi.connectedAt == 0L) {
            SenshinCallUi.connectedAt = call.details.connectTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        }
        if (call.state == Call.STATE_RINGING || call.state == Call.STATE_DIALING || call.state == Call.STATE_CONNECTING) {
            SenshinCallUi.connectedAt = 0L
        }
        refreshOngoingCallNotification(call)
    }

    private fun scheduleAnnouncementRouteTimeout(call: Call) {
        announcementRouteTimeouts.remove(call)?.let(announcementHandler::removeCallbacks)
        val timeout = Runnable {
            if (pendingAnnouncements.remove(call) != null) {
                speakerRouteRequests.remove(call)
                SenshinCallUi.emergencyAnnouncementStatus = "Android n'a pas confirmé le haut-parleur. Le message n'a pas été lu ; active le bouton HP manuellement et relance le test."
                android.util.Log.e("SenshinEmergency", "Route haut-parleur non confirmée ; annonce vocale annulée.")
                refreshOngoingCallNotification(call)
            }
            announcementRouteTimeouts.remove(call)
        }
        announcementRouteTimeouts[call] = timeout
        announcementHandler.postDelayed(timeout, 4_000L)
    }

    private fun failPendingAnnouncementRoute(call: Call, error: Throwable) {
        pendingAnnouncements.remove(call)
        speakerRouteRequests.remove(call)
        announcementRouteTimeouts.remove(call)?.let(announcementHandler::removeCallbacks)
        SenshinCallUi.emergencyAnnouncementStatus = "Impossible d'activer le haut-parleur. Le message vocal n'a pas été lu ; parle directement au correspondant."
        android.util.Log.e("SenshinEmergency", "Échec de la route haut-parleur pour l'annonce.", error)
        refreshOngoingCallNotification(call)
    }

    private fun requestSpeakerForAnnouncement(call: Call, script: String) {
        if (call.state != Call.STATE_ACTIVE) return
        pendingAnnouncements[call] = script
        try {
            setMuted(false)
            SenshinCallUi.muted = false
        } catch (error: Exception) {
            failPendingAnnouncementRoute(call, error)
            return
        }
        SenshinCallUi.emergencyAnnouncementStatus = "Demande du haut-parleur au système…"
        refreshOngoingCallNotification(call)
        scheduleAnnouncementRouteTimeout(call)
        if (Build.VERSION.SDK_INT >= 34) {
            requestSpeakerEndpointWhenAvailable(call)
        } else {
            try {
                @Suppress("DEPRECATION")
                setAudioRoute(CallAudioState.ROUTE_SPEAKER)
                if (callAudioState?.route == CallAudioState.ROUTE_SPEAKER) {
                    maybeStartPendingAnnouncement(call, speakerConfirmed = true)
                }
            } catch (error: Exception) {
                failPendingAnnouncementRoute(call, error)
            }
        }
    }

    private fun requestSpeakerEndpointWhenAvailable(call: Call) {
        if (Build.VERSION.SDK_INT < 34 || pendingAnnouncements[call] == null) return
        val endpoint = availableCallEndpoints.firstOrNull { it.endpointType == CallEndpoint.TYPE_SPEAKER }
        if (endpoint == null) {
            SenshinCallUi.emergencyAnnouncementStatus = "En attente du haut-parleur Android…"
            refreshOngoingCallNotification(call)
            return
        }
        if (!speakerRouteRequests.add(call)) return
        try {
            requestCallEndpointChange(endpoint, mainExecutor, object : OutcomeReceiver<Void, CallEndpointException> {
                override fun onResult(result: Void?) {
                    android.util.Log.i("SenshinEmergency", "Android a accepté la demande de haut-parleur ; attente de confirmation du point audio actif.")
                }
                override fun onError(error: CallEndpointException) {
                    failPendingAnnouncementRoute(call, error)
                }
            })
        } catch (error: Exception) {
            failPendingAnnouncementRoute(call, error)
        }
    }

    private fun maybeStartPendingAnnouncement(call: Call, speakerConfirmed: Boolean) {
        if (!speakerConfirmed || call.state != Call.STATE_ACTIVE) return
        val script = pendingAnnouncements[call] ?: return
        if (!startedAnnouncements.add(call)) return
        pendingAnnouncements.remove(call)
        speakerRouteRequests.remove(call)
        announcementRouteTimeouts.remove(call)?.let(announcementHandler::removeCallbacks)
        SenshinCallUi.speaker = true
        SenshinCallUi.muted = false
        SenshinCallUi.emergencyAnnouncementStatus = "Haut-parleur confirmé par Android. Préparation du message vocal…"
        refreshOngoingCallNotification(call)
        announcementHandler.postDelayed({
            if (call.state == Call.STATE_ACTIVE) announceEmergencyOnSpeaker(call, script)
        }, 350L)
    }

    override fun onAvailableCallEndpointsChanged(availableEndpoints: List<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        availableCallEndpoints = availableEndpoints
        SenshinCallUi.bluetoothAvailable = availableEndpoints.any { it.endpointType == CallEndpoint.TYPE_BLUETOOTH }
        SenshinCallUi.currentCall?.let { call ->
            if (availableEndpoints.any { it.endpointType == CallEndpoint.TYPE_SPEAKER }) {
                requestSpeakerEndpointWhenAvailable(call)
            }
        }
    }

    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        val isSpeaker = callEndpoint.endpointType == CallEndpoint.TYPE_SPEAKER
        SenshinCallUi.speaker = isSpeaker
        SenshinCallUi.bluetooth = callEndpoint.endpointType == CallEndpoint.TYPE_BLUETOOTH
        SenshinCallUi.currentCall?.let { call ->
            maybeStartPendingAnnouncement(call, isSpeaker)
            refreshOngoingCallNotification(call)
        }
    }

    private fun announceEmergencyOnSpeaker(call: Call, script: String) {
        refreshOngoingCallNotification(call)
        if (call.state != Call.STATE_ACTIVE) return

        // Keep the normal phone-call microphone open while the announcement is
        // played through the loudspeaker, then explicitly leave it unmuted.
        try {
            setMuted(false)
            SenshinCallUi.muted = false
            SenshinCallUi.speaker = true
            SenshinCallUi.emergencyAnnouncementStatus = "Lecture locale sur le haut-parleur confirmée. Le correspondant doit confirmer qu'il l'entend."
        } catch (error: Exception) {
            android.util.Log.e("SenshinEmergency", "Impossible de préparer le micro et le haut-parleur.", error)
            SenshinCallUi.emergencyAnnouncementStatus = "Annonce en cours ; vérification du micro nécessaire."
        }
        refreshOngoingCallNotification(call)

        emergencyTts?.stop()
        emergencyTts?.shutdown()
        val engineRef = java.util.concurrent.atomic.AtomicReference<android.speech.tts.TextToSpeech?>()
        val engine = android.speech.tts.TextToSpeech(this) { result ->
            val tts = engineRef.get() ?: return@TextToSpeech
            if (result == android.speech.tts.TextToSpeech.SUCCESS) {
                try {
                    tts.language = Locale.FRANCE
                    tts.setSpeechRate(0.92f)
                    tts.setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                SenshinCallUi.emergencyAnnouncementStatus = "Lecture locale en cours sur le haut-parleur — micro ouvert."
                                refreshOngoingCallNotification(call)
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                if (call.state != Call.STATE_ACTIVE) return@post
                                try {
                                    setMuted(false)
                                    SenshinCallUi.muted = false
                                    SenshinCallUi.speaker = true
                                    SenshinCallUi.emergencyAnnouncementStatus = "Lecture locale terminée. Vérifie que le correspondant a entendu ; sinon parle directement."
                                } catch (error: Exception) {
                                    android.util.Log.e("SenshinEmergency", "Impossible de confirmer le micro après l'annonce.", error)
                                    SenshinCallUi.emergencyAnnouncementStatus = "Annonce terminée — vérifie que le micro n'est pas coupé."
                                }
                                refreshOngoingCallNotification(call)
                            }
                        }

                        override fun onError(utteranceId: String?) {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                SenshinCallUi.emergencyAnnouncementStatus = "Échec de lecture du message — micro non coupé, parle directement au 17."
                                try {
                                    setMuted(false)
                                    SenshinCallUi.muted = false
                                } catch (_: Exception) {}
                                refreshOngoingCallNotification(call)
                            }
                        }
                    })
                    val queued = tts.speak(script, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "senshin-emergency-announcement")
                    if (queued == android.speech.tts.TextToSpeech.ERROR) {
                        SenshinCallUi.emergencyAnnouncementStatus = "Le message vocal n'a pas démarré — micro non coupé, parle directement au 17."
                        android.util.Log.e("SenshinEmergency", "Le moteur TTS a refusé le message d'urgence.")
                        refreshOngoingCallNotification(call)
                    }
                } catch (error: Exception) {
                    SenshinCallUi.emergencyAnnouncementStatus = "Erreur de lecture — micro non coupé, parle directement au 17."
                    android.util.Log.e("SenshinEmergency", "Lecture de l'annonce d'urgence impossible.", error)
                    refreshOngoingCallNotification(call)
                }
            } else {
                SenshinCallUi.emergencyAnnouncementStatus = "Moteur vocal indisponible — micro non coupé, parle directement au 17."
                android.util.Log.e("SenshinEmergency", "Le moteur vocal français n'est pas prêt pour l'annonce.")
                refreshOngoingCallNotification(call)
            }
        }
        engineRef.set(engine)
        emergencyTts = engine
    }

    private fun resolvePhoneContactName(number: String): String? {
        if (number.isBlank() || ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotBlank() } else null
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinPhone", "Impossible de retrouver le nom du correspondant.", error)
            null
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        SenshinCallUi.speaker = audioState.route == CallAudioState.ROUTE_SPEAKER
        SenshinCallUi.bluetooth = audioState.route == CallAudioState.ROUTE_BLUETOOTH
        SenshinCallUi.bluetoothAvailable =
            audioState.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH != 0
        SenshinCallUi.muted = audioState.isMuted
        if (SenshinCallUi.emergencyAnnouncementStatus.isNotBlank()) {
            SenshinCallUi.emergencyAnnouncementStatus = if (audioState.isMuted) {
                "Microphone coupé par Android. Active-le avant de parler au 17."
            } else if (SenshinCallUi.emergencyAnnouncementStatus.contains("Microphone coupé")) {
                "Microphone ouvert. Tu peux parler au 17."
            } else {
                SenshinCallUi.emergencyAnnouncementStatus
            }
        }
        SenshinCallUi.currentCall?.let { call ->
            maybeStartPendingAnnouncement(call, audioState.route == CallAudioState.ROUTE_SPEAKER)
            refreshOngoingCallNotification(call)
        }
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        super.onMuteStateChanged(isMuted)
        SenshinCallUi.muted = isMuted
        SenshinCallUi.currentCall?.let(::refreshOngoingCallNotification)
    }

    fun answerCurrentCall() {
        SenshinCallUi.currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectCurrentCall() {
        SenshinCallUi.currentCall?.reject(false, null)
    }

    fun endCurrentCall() {
        SenshinCallUi.currentCall?.disconnect()
    }

    fun toggleMute() {
        val next = !SenshinCallUi.muted
        setMuted(next)
        SenshinCallUi.muted = next
        refreshOngoingCallNotification()
    }

    private fun requestManualAudioEndpoint(endpointType: Int) {
        if (Build.VERSION.SDK_INT >= 34) {
            val endpoint = availableCallEndpoints.firstOrNull { it.endpointType == endpointType } ?: run {
                android.util.Log.w("SenshinPhone", "Point audio $endpointType indisponible.")
                return
            }
            try {
                requestCallEndpointChange(endpoint, mainExecutor, object : OutcomeReceiver<Void, CallEndpointException> {
                    override fun onResult(result: Void?) = Unit
                    override fun onError(error: CallEndpointException) {
                        android.util.Log.e("SenshinPhone", "Changement de point audio refusé.", error)
                    }
                })
            } catch (error: Exception) {
                android.util.Log.e("SenshinPhone", "Changement de point audio impossible.", error)
            }
        } else {
            @Suppress("DEPRECATION")
            setAudioRoute(endpointType)
        }
    }

    fun toggleSpeaker() {
        val next = !SenshinCallUi.speaker
        requestManualAudioEndpoint(if (next) CallEndpoint.TYPE_SPEAKER else CallEndpoint.TYPE_EARPIECE)
    }

    fun toggleBluetooth() {
        if (!SenshinCallUi.bluetoothAvailable) return
        val next = !SenshinCallUi.bluetooth
        requestManualAudioEndpoint(if (next) CallEndpoint.TYPE_BLUETOOTH else CallEndpoint.TYPE_EARPIECE)
    }

    fun toggleHold() {
        val call = SenshinCallUi.currentCall ?: return
        try {
            if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
        } catch (error: Exception) {
            android.util.Log.w("SenshinPhone", "Mise en attente indisponible.", error)
        }
    }
}

class SenshinCallNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val service = SenshinCallUi.service ?: return
        when (intent.action) {
            ACTION_CALL_ANSWER -> service.answerCurrentCall()
            ACTION_CALL_REJECT -> service.rejectCurrentCall()
            ACTION_CALL_TOGGLE_MUTE -> service.toggleMute()
            ACTION_CALL_TOGGLE_SPEAKER -> service.toggleSpeaker()
            ACTION_CALL_END -> service.endCurrentCall()
            ACTION_CALL_RESTORE -> service.refreshOngoingCallNotification()
        }
    }
}

class SenshinDialerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialNumber = intent?.data?.schemeSpecificPart.orEmpty()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = PhoneGreen,
                secondary = PhoneBlue,
                background = PhoneBackground,
                surface = PhonePanel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                var number by remember { mutableStateOf(initialNumber) }
                var matchedName by remember { mutableStateOf("") }
                var callWhenPermissionGranted by remember { mutableStateOf(false) }
                val roleManager = if (Build.VERSION.SDK_INT >= 29) getSystemService(RoleManager::class.java) else null
                var isDefaultDialer by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true) }
                val dialerRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                    isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
                }
                val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    if (granted && callWhenPermissionGranted) {
                        callWhenPermissionGranted = false
                        placeCall(number)
                    } else if (!granted) {
                        callWhenPermissionGranted = false
                    }
                }
                LaunchedEffect(number) {
                    matchedName = lookupContactName(this@SenshinDialerActivity, number).orEmpty()
                }
                Surface(Modifier.fillMaxSize(), color = PhoneBackground) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SENSHIN", color = PhoneGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                            Text("Téléphone", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            if (!isDefaultDialer) {
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            if (Build.VERSION.SDK_INT >= 29 && roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true) {
                                                dialerRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                startActivity(
                                                    Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(
                                                        TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName
                                                    )
                                                )
                                            }
                                        } catch (error: Exception) {
                                            android.util.Log.e("SenshinPhone", "Impossible de demander le rôle Téléphone.", error)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Définir Senshinia comme téléphone par défaut")
                                }
                            } else {
                                Text("Téléphone par défaut actif", color = PhoneGreen, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = number,
                                onValueChange = { number = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '*' || ch == '#' }.take(24) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Numéro à composer") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                            )
                            if (matchedName.isNotBlank()) {
                                Text(matchedName, color = PhoneGreen, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("*", "0", "#")
                            ).forEach { digits ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    digits.forEach { digit ->
                                        Button(
                                            onClick = { number += digit },
                                            modifier = Modifier.weight(1f).height(64.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = PhonePanel, contentColor = Color.White)
                                        ) {
                                            Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { number = number.dropLast(1) }, modifier = Modifier.weight(1f).height(56.dp)) {
                                    Text("Effacer")
                                }
                                Button(
                                    onClick = {
                                        if (number.filter(Char::isDigit).length >= 3) {
                                            if (ContextCompat.checkSelfPermission(this@SenshinDialerActivity, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                                                placeCall(number)
                                            } else {
                                                callWhenPermissionGranted = true
                                                permissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                            }
                                        }
                                    },
                                    enabled = number.filter(Char::isDigit).length >= 3,
                                    modifier = Modifier.weight(1f).height(56.dp),
                                    shape = RoundedCornerShape(28.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen, contentColor = Color.White)
                                ) {
                                    Text("Appeler", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    this@SenshinDialerActivity.startActivity(
                                        Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                                    )
                                } catch (viewError: Exception) {
                                    try {
                                        this@SenshinDialerActivity.startActivity(
                                            Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                                        )
                                    } catch (pickError: Exception) {
                                        android.util.Log.e("SenshinPhone", "Impossible d'ouvrir l'application Contacts.", pickError)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ouvrir mes contacts Android")
                        }
                        Text(
                            if (isDefaultDialer) {
                                "Choisis un contact dans Android : l'appel est pris en charge par Senshinia."
                            } else {
                                "Choisis un contact dans Android. Pour que Senshinia gère l'appel, définis-la comme téléphone par défaut."
                            },
                            color = PhoneMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Text("Les appels passent par le réseau de ton opérateur.", color = PhoneMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    private fun placeCall(rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isBlank()) return
        try {
            val telecomManager = getSystemService(TelecomManager::class.java)
        telecomManager.placeCall(Uri.fromParts("tel", number, null), Bundle())
        } catch (error: SecurityException) {
            android.util.Log.e("SenshinPhone", "Autorisation Téléphone refusée.", error)
        } catch (error: Exception) {
            android.util.Log.e("SenshinPhone", "Impossible de lancer l'appel.", error)
        }
    }
}

class SenshinCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = PhoneGreen,
                secondary = PhoneBlue,
                background = PhoneBackground,
                surface = PhonePanel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                val call = SenshinCallUi.currentCall
                val state = SenshinCallUi.callState
                val label = SenshinCallUi.callerLabel
                val number = SenshinCallUi.callerNumber
                val service = SenshinCallUi.service
                var keypadVisible by remember { mutableStateOf(false) }
                var elapsedSeconds by remember { mutableLongStateOf(0L) }

                LaunchedEffect(call, state, SenshinCallUi.connectedAt) {
                    if ((state == Call.STATE_ACTIVE || state == Call.STATE_HOLDING) && SenshinCallUi.connectedAt > 0L) {
                        while (true) {
                            elapsedSeconds = ((System.currentTimeMillis() - SenshinCallUi.connectedAt) / 1000L).coerceAtLeast(0L)
                            delay(1000)
                        }
                    } else {
                        elapsedSeconds = 0L
                    }
                }

                Surface(Modifier.fillMaxSize(), color = PhoneBackground) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SENSHIN • TÉLÉPHONE", color = PhoneGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Spacer(Modifier.height(26.dp))
                            Box(
                                Modifier.size(132.dp).background(Brush.radialGradient(listOf(Color(0xFF31536B), Color(0xFF192C3C), Color(0xFF101B29))), CircleShape).border(1.dp, PhoneBlue.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label.take(1).uppercase(Locale.FRANCE), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(label, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (number.isNotBlank()) {
                                Text(number, color = PhoneMuted, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                when (state) {
                                    Call.STATE_RINGING -> "Appel entrant"
                                    Call.STATE_DIALING -> "Appel sortant"
                                    Call.STATE_CONNECTING -> "Connexion…"
                                    Call.STATE_ACTIVE -> formatCallDuration(elapsedSeconds)
                                    Call.STATE_HOLDING -> "En attente · ${formatCallDuration(elapsedSeconds)}"
                                    Call.STATE_DISCONNECTED -> "Appel terminé"
                                    else -> "Téléphone"
                                },
                                color = PhoneGreen,
                                fontSize = if (state == Call.STATE_ACTIVE || state == Call.STATE_HOLDING) 25.sp else 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (call != null && state == Call.STATE_RINGING) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CallAction("Refuser", "×", PhoneRed) { service?.rejectCurrentCall() }
                                CallAction("Répondre", "☎", PhoneGreen) { service?.answerCurrentCall() }
                            }
                        } else if (call != null && state != Call.STATE_DISCONNECTED) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                if (SenshinCallUi.emergencyAnnouncementStatus.isNotBlank()) {
                                    Text(
                                        SenshinCallUi.emergencyAnnouncementStatus,
                                        color = PhoneGreen,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    CallAction(if (SenshinCallUi.muted) "Micro actif" else "Muet", "♩", if (SenshinCallUi.muted) PhoneGreen else PhonePanel) { service?.toggleMute() }
                                    CallAction(if (SenshinCallUi.speaker) "Écouteur" else "HP", "◖", if (SenshinCallUi.speaker) PhoneGreen else PhonePanel) { service?.toggleSpeaker() }
                                    CallAction(if (state == Call.STATE_HOLDING) "Reprendre" else "Pause", "Ⅱ", PhonePanel) { service?.toggleHold() }
                                }
                                if (SenshinCallUi.bluetoothAvailable) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CallAction(
                                            if (SenshinCallUi.bluetooth) "Bluetooth actif" else "Bluetooth",
                                            "BT",
                                            if (SenshinCallUi.bluetooth) PhoneGreen else PhonePanel
                                        ) { service?.toggleBluetooth() }
                                    }
                                }
                                Button(
                                    onClick = { keypadVisible = !keypadVisible },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PhonePanel, contentColor = Color.White)
                                ) {
                                    Text(if (keypadVisible) "Masquer le clavier" else "Afficher le clavier", fontWeight = FontWeight.SemiBold)
                                }
                                if (keypadVisible) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            listOf('1', '2', '3'),
                                            listOf('4', '5', '6'),
                                            listOf('7', '8', '9'),
                                            listOf('*', '0', '#')
                                        ).forEach { row ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                row.forEach { digit ->
                                                    Button(
                                                        onClick = { service?.sendDtmfDigit(digit) },
                                                        modifier = Modifier.weight(1f).height(48.dp),
                                                        shape = CircleShape,
                                                        colors = ButtonDefaults.buttonColors(containerColor = PhonePanel, contentColor = Color.White)
                                                    ) { Text(digit.toString(), fontSize = 20.sp) }
                                                }
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = { service?.endCurrentCall() },
                                    modifier = Modifier.size(76.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = PhoneRed, contentColor = Color.White)
                                ) {
                                    Text("☎", fontSize = 30.sp)
                                }
                                Text("Raccrocher", color = PhoneMuted, fontSize = 13.sp)
                            }
                        } else {
                            Text("Aucun appel en cours", color = PhoneMuted, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun CallAction(title: String, symbol: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(76.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
        ) {
            Text(symbol, fontSize = 26.sp)
        }
        Text(title, color = Color.White, fontSize = 12.sp)
    }
}

private fun lookupContactName(context: android.content.Context, number: String): String? {
    if (number.isBlank() || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
    return try {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotBlank() } else null
        }
    } catch (error: Exception) {
        android.util.Log.w("SenshinPhone", "Lecture du nom de contact impossible.", error)
        null
    }
}

internal fun placePhoneCall(context: android.content.Context, number: String) {
    val clean = number.filterIndexed { index, char -> char.isDigit() || (char == '+' && index == 0) }
    val emergencyNumbers = setOf("15", "17", "18", "112", "114", "115", "119", "191", "196")
    if (clean in emergencyNumbers) {
        // Android requires the selected or preloaded dialer to place emergency calls.
        // Senshinia is only the Assistant, so hand the number to the native dialer.
        openDialer(context, clean)
        return
    }
    try {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
        telecomManager.placeCall(Uri.fromParts("tel", clean, null), Bundle())
    } catch (error: SecurityException) {
        android.util.Log.e("SenshinPhone", "Android a refusé le lancement de l'appel.", error)
        openDialer(context, clean)
    } catch (error: Exception) {
        android.util.Log.e("SenshinPhone", "Impossible de lancer l'appel.", error)
        openDialer(context, clean)
    }
}

private fun formatCallDuration(seconds: Long): String {
    val minutes = seconds / 60L
    val remainingSeconds = seconds % 60L
    return String.format(Locale.FRANCE, "%02d:%02d", minutes, remainingSeconds)
}
