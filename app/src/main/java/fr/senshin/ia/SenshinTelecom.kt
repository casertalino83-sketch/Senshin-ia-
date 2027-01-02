package fr.senshin.ia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.os.Bundle
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.lang.ref.WeakReference

internal object SenshinAudioRoutes {
    const val EARPIECE = 1
    const val BLUETOOTH = 2
    const val WIRED_HEADSET = 3
    const val SPEAKER = 4
}

internal data class SenshinCallUiModel(
    val id: Int,
    val number: String,
    val displayName: String,
    val state: Int,
    val incoming: Boolean,
    val capabilities: Int,
    val connectTimeMillis: Long,
    val disconnectCause: Int?,
    val canConference: Boolean
)

internal data class SenshinAudioEndpoint(
    val id: String,
    val name: String,
    val type: Int
)

internal object SenshinCallController {
    private const val TAG = "SenshinTelecom"
    private val liveCalls = LinkedHashMap<Int, Call>()
    private val callbacks = LinkedHashMap<Int, Call.Callback>()
    private val contactNameCache = LinkedHashMap<String, String>()
    private var serviceRef: WeakReference<SenshinInCallService>? = null

    val calls = mutableStateListOf<SenshinCallUiModel>()
    var isMuted = mutableStateOf(false)
        private set
    var audioEndpoints = mutableStateOf<List<SenshinAudioEndpoint>>(emptyList())
        private set
    var currentAudioEndpointType = mutableIntStateOf(SenshinAudioRoutes.EARPIECE)
        private set
    var supportedAudioRouteMask = mutableIntStateOf(
        CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
    )
        private set
    var lastError = mutableStateOf("")
        private set

    internal fun attachService(service: SenshinInCallService) {
        serviceRef = WeakReference(service)
        service.updateAudioSnapshot()
    }

    internal fun detachService(service: SenshinInCallService) {
        if (serviceRef?.get() === service) serviceRef = null
    }

    internal fun onCallAdded(context: Context, call: Call) {
        val id = System.identityHashCode(call)
        liveCalls[id] = call
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) = refresh(call)
            override fun onDetailsChanged(call: Call, details: Call.Details) = refresh(call)
        }
        callbacks[id] = callback
        try {
            call.registerCallback(callback)
        } catch (error: Exception) {
            Log.e(TAG, "Impossible d'enregistrer le suivi d'appel.", error)
        }
        val model = modelOf(context, call)
        upsert(model)
        if (model.incoming && model.state == Call.STATE_RINGING) {
            SenshinCallNotifications.showIncoming(context, model)
            if (SenshinBluetoothProfile.isApprovedHeadsetConnected(context) && model.displayName.isNotBlank()) {
                try { SenshinCallAnnouncementService.start(context, model.displayName) }
                catch (error: Exception) { Log.w(TAG, "Annonce de l'appelant indisponible.", error) }
            }
        } else {
            SenshinCallNotifications.showOngoing(context, model)
            // An outgoing call was initiated from the visible Senshinia dialer. Bring
            // the dedicated in-call screen forward; the persistent notification is
            // the fallback when Android blocks a service-originated activity launch.
            runCatching {
                context.startActivity(
                    Intent(context, SenshinInCallActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                )
            }.onFailure { Log.w(TAG, "Ouverture automatique de l'écran d'appel impossible ; notification conservée.", it) }
        }
    }

    internal fun onCallRemoved(context: Context, call: Call) {
        val id = System.identityHashCode(call)
        val model = modelOf(context, call)
        try { callbacks.remove(id)?.let(call::unregisterCallback) }
        catch (error: Exception) { Log.w(TAG, "Retrait du callback d'appel impossible.", error) }
        liveCalls.remove(id)
        calls.removeAll { it.id == id }
        SenshinCallNotifications.cancelIncoming(context, id)
        if (model.incoming && model.disconnectCause == android.telecom.DisconnectCause.MISSED) {
            SenshinCallNotifications.showMissedCall(context, model)
        }
    }

    internal fun onAudioStateChanged(audioState: CallAudioState) {
        isMuted.value = audioState.isMuted
        supportedAudioRouteMask.intValue = audioState.supportedRouteMask
        currentAudioEndpointType.intValue = when (audioState.route) {
            CallAudioState.ROUTE_SPEAKER -> SenshinAudioRoutes.SPEAKER
            CallAudioState.ROUTE_BLUETOOTH -> SenshinAudioRoutes.BLUETOOTH
            CallAudioState.ROUTE_WIRED_HEADSET -> SenshinAudioRoutes.WIRED_HEADSET
            else -> SenshinAudioRoutes.EARPIECE
        }
    }

    internal fun onAvailableEndpointsChanged(endpoints: List<CallEndpoint>) {
        audioEndpoints.value = endpoints.mapNotNull { endpoint ->
            val routeType = when (endpoint.endpointType) {
                CallEndpoint.TYPE_EARPIECE -> SenshinAudioRoutes.EARPIECE
                CallEndpoint.TYPE_BLUETOOTH -> SenshinAudioRoutes.BLUETOOTH
                CallEndpoint.TYPE_WIRED_HEADSET -> SenshinAudioRoutes.WIRED_HEADSET
                CallEndpoint.TYPE_SPEAKER -> SenshinAudioRoutes.SPEAKER
                else -> null
            }
            routeType?.let { SenshinAudioEndpoint(endpoint.identifier.toString(), endpoint.endpointName.toString(), it) }
        }
    }

    internal fun onEndpointChanged(endpoint: CallEndpoint) {
        currentAudioEndpointType.intValue = when (endpoint.endpointType) {
            CallEndpoint.TYPE_EARPIECE -> SenshinAudioRoutes.EARPIECE
            CallEndpoint.TYPE_BLUETOOTH -> SenshinAudioRoutes.BLUETOOTH
            CallEndpoint.TYPE_WIRED_HEADSET -> SenshinAudioRoutes.WIRED_HEADSET
            CallEndpoint.TYPE_SPEAKER -> SenshinAudioRoutes.SPEAKER
            else -> SenshinAudioRoutes.EARPIECE
        }
    }

    private fun refresh(call: Call) {
        val context = serviceRef?.get() ?: return
        val model = modelOf(context, call)
        upsert(model)
        when {
            model.state == Call.STATE_DISCONNECTED -> SenshinCallNotifications.cancelIncoming(context, model.id)
            model.incoming && model.state == Call.STATE_RINGING ->
                SenshinCallNotifications.showIncoming(context, model)
            else -> SenshinCallNotifications.showOngoing(context, model)
        }
    }

    private fun upsert(model: SenshinCallUiModel) {
        val index = calls.indexOfFirst { it.id == model.id }
        if (index >= 0) calls[index] = model else calls.add(model)
    }

    private fun modelOf(context: Context, call: Call): SenshinCallUiModel {
        val details = call.details
        val number = details.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart.orEmpty()
        // Telecom often omits callerDisplayName for outgoing calls, even when the
        // number belongs to a saved contact. Resolve the real Android contact first.
        val contactName = resolveContactDisplayName(context, number)
        val systemDisplayName = details.callerDisplayName?.toString()?.trim().orEmpty()
        val display = contactName
            ?: systemDisplayName.takeIf { it.isNotBlank() && it != number }
            ?: number.ifBlank { "Numéro masqué" }
        val incoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            call.state == Call.STATE_RINGING
        }
        val cause = if (call.state == Call.STATE_DISCONNECTED) details.disconnectCause?.code else null
        return SenshinCallUiModel(
            id = System.identityHashCode(call),
            number = number,
            displayName = display,
            state = call.state,
            incoming = incoming,
            capabilities = details.callCapabilities,
            connectTimeMillis = details.connectTimeMillis,
            disconnectCause = cause,
            canConference = runCatching { call.conferenceableCalls.isNotEmpty() }.getOrDefault(false)
        )
    }

    /**
     * Resolve call numbers against the user's Android address book.
     * PhoneLookup is the fast path; the fallback handles 06… versus +336… formats.
     */
    private fun resolveContactDisplayName(context: Context, number: String): String? {
        if (number.isBlank() || number.filter(Char::isDigit).length < 6) return null
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null

        val cacheKey = ContactPhoneMatcher.normalize(number)
        if (cacheKey.isBlank()) return null
        contactNameCache[cacheKey]?.let { return it }

        val lookupUri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        try {
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    if (name.isNotBlank()) {
                        contactNameCache[cacheKey] = name
                        return name
                    }
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Recherche PhoneLookup impossible ; comparaison complète du répertoire utilisée.", error)
        }

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null
            )?.use { cursor ->
                val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val candidateName = cursor.getString(nameColumn)?.trim().orEmpty()
                    val candidateNumber = cursor.getString(numberColumn)?.trim().orEmpty()
                    if (candidateName.isBlank() || candidateNumber.isBlank()) continue
                    val matches = runCatching { PhoneNumberUtils.compare(context, number, candidateNumber) }.getOrDefault(false) ||
                        ContactPhoneMatcher.matches(number, candidateNumber)
                    if (matches) {
                        contactNameCache[cacheKey] = candidateName
                        return candidateName
                    }
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Comparaison des numéros avec les contacts Android impossible.", error)
        }
        return null
    }

    fun answer(id: Int) {
        runCatching { liveCalls[id]?.answer(VideoProfile.STATE_AUDIO_ONLY) }
            .onFailure { lastError.value = "Impossible de répondre : ${it.message.orEmpty()}" }
    }

    fun decline(id: Int) {
        runCatching { liveCalls[id]?.reject(false, null) }
            .onFailure { lastError.value = "Impossible de refuser l'appel : ${it.message.orEmpty()}" }
    }

    fun disconnect(id: Int) {
        runCatching { liveCalls[id]?.disconnect() }
            .onFailure { lastError.value = "Impossible de raccrocher : ${it.message.orEmpty()}" }
    }

    fun toggleHold(id: Int) {
        val call = liveCalls[id] ?: return
        val supportsHold = call.details.callCapabilities and Call.Details.CAPABILITY_SUPPORT_HOLD != 0
        if (!supportsHold) return
        runCatching {
            if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
        }.onFailure { lastError.value = "Mise en attente indisponible : ${it.message.orEmpty()}" }
    }

    fun switchToCall(id: Int) {
        val call = liveCalls[id] ?: return
        if (call.state != Call.STATE_HOLDING) return
        runCatching { call.unhold() }
            .onFailure { lastError.value = "Impossible de reprendre cet appel : ${it.message.orEmpty()}" }
    }

    fun conference(id: Int) {
        val call = liveCalls[id] ?: return
        val otherCall = runCatching { call.conferenceableCalls.firstOrNull() }.getOrNull()
        if (otherCall == null) {
            lastError.value = "Ton opérateur ne propose pas la fusion de ces deux appels."
            return
        }
        runCatching { call.conference(otherCall) }
            .onFailure { lastError.value = "Fusion des appels impossible : ${it.message.orEmpty()}" }
    }

    fun sendDtmf(id: Int, digit: Char) {
        val call = liveCalls[id] ?: return
        runCatching {
            call.playDtmfTone(digit)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { call.stopDtmfTone() } }, 140L)
        }.onFailure { lastError.value = "Clavier DTMF indisponible : ${it.message.orEmpty()}" }
    }

    fun setMuted(muted: Boolean) {
        runCatching {
            serviceRef?.get()?.setMuted(muted)
            isMuted.value = muted
        }.onFailure { lastError.value = "Microphone de l'appel indisponible : ${it.message.orEmpty()}" }
    }

    fun requestAudioEndpoint(type: Int) {
        val service = serviceRef?.get() ?: return
        if (Build.VERSION.SDK_INT >= 34) {
            service.requestEndpointType(type)
        } else {
            val route = when (type) {
                SenshinAudioRoutes.SPEAKER -> CallAudioState.ROUTE_SPEAKER
                SenshinAudioRoutes.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
                SenshinAudioRoutes.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
                else -> CallAudioState.ROUTE_EARPIECE
            }
            runCatching { service.setAudioRoute(route) }
                .onFailure { lastError.value = "Changement de sortie audio impossible : ${it.message.orEmpty()}" }
        }
    }

    fun placeOutgoingCall(context: Context, number: String): Boolean {
        if (number.isBlank()) return false
        val roleManager = if (Build.VERSION.SDK_INT >= 29) context.getSystemService(android.app.role.RoleManager::class.java) else null
        if (roleManager?.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER) != true) return false
        return try {
            val telecom = context.getSystemService(TelecomManager::class.java) ?: return false
            telecom.placeCall(Uri.fromParts("tel", number, null), Bundle())
            true
        } catch (error: Exception) {
            lastError.value = "Android n'a pas accepté l'appel : ${error.message.orEmpty()}"
            Log.e(TAG, "Échec de placeCall.", error)
            false
        }
    }

    internal fun callWithId(id: Int): Call? = liveCalls[id]
}

class SenshinInCallService : InCallService() {
    private var availableEndpointsSnapshot: List<CallEndpoint> = emptyList()

    override fun onCreate() {
        super.onCreate()
        SenshinCallController.attachService(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        SenshinCallController.onCallAdded(this, call)
    }

    override fun onCallRemoved(call: Call) {
        SenshinCallController.onCallRemoved(this, call)
        super.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        SenshinCallController.onAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        SenshinCallController.detachService(this)
        super.onDestroy()
    }

    @RequiresApi(34)
    override fun onAvailableCallEndpointsChanged(availableEndpoints: MutableList<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        availableEndpointsSnapshot = availableEndpoints.toList()
        SenshinCallController.onAvailableEndpointsChanged(availableEndpointsSnapshot)
    }

    @RequiresApi(34)
    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        SenshinCallController.onEndpointChanged(callEndpoint)
    }

    @RequiresApi(34)
    internal fun requestEndpointType(type: Int) {
        val nativeType = when (type) {
            SenshinAudioRoutes.EARPIECE -> CallEndpoint.TYPE_EARPIECE
            SenshinAudioRoutes.BLUETOOTH -> CallEndpoint.TYPE_BLUETOOTH
            SenshinAudioRoutes.WIRED_HEADSET -> CallEndpoint.TYPE_WIRED_HEADSET
            SenshinAudioRoutes.SPEAKER -> CallEndpoint.TYPE_SPEAKER
            else -> CallEndpoint.TYPE_EARPIECE
        }
        val endpoint = availableEndpointsSnapshot.firstOrNull { it.endpointType == nativeType }
        if (endpoint == null) {
            SenshinCallController.lastError.value = "Cette sortie audio n'est pas disponible pour cet appel."
            return
        }
        requestCallEndpointChange(
            endpoint,
            mainExecutor,
            object : OutcomeReceiver<Void, CallEndpointException> {
                override fun onResult(result: Void?) {
                    SenshinCallController.onEndpointChanged(endpoint)
                }
                override fun onError(error: CallEndpointException) {
                    SenshinCallController.lastError.value = "Changement de sortie audio refusé : ${error.message.orEmpty()}"
                }
            }
        )
    }

    internal fun updateAudioSnapshot() {
        if (Build.VERSION.SDK_INT >= 34) {
            SenshinCallController.onAvailableEndpointsChanged(availableEndpointsSnapshot)
            currentCallEndpoint?.let(SenshinCallController::onEndpointChanged)
        } else {
            callAudioState?.let(SenshinCallController::onAudioStateChanged)
        }
    }
}

class SenshinCallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val callId = intent.getIntExtra(SenshinCallNotifications.EXTRA_CALL_ID, -1)
        when (intent.action) {
            SenshinCallNotifications.ACTION_ANSWER -> SenshinCallController.answer(callId)
            SenshinCallNotifications.ACTION_DECLINE -> SenshinCallController.decline(callId)
            SenshinCallNotifications.ACTION_END -> SenshinCallController.disconnect(callId)
        }
    }
}

internal object SenshinCallNotifications {
    const val ACTION_ANSWER = "fr.senshin.ia.action.ANSWER_CALL"
    const val ACTION_DECLINE = "fr.senshin.ia.action.DECLINE_CALL"
    const val ACTION_END = "fr.senshin.ia.action.END_CALL"
    const val EXTRA_CALL_ID = "fr.senshin.ia.extra.CALL_ID"
    private const val CHANNEL_ID = "senshin_calls"
    private const val TAG = "SenshinCallNotifications"

    private fun notificationManager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26 && notificationManager(context).getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager(context).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Appels Senshinia", NotificationManager.IMPORTANCE_HIGH).apply {
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                }
            )
        }
    }

    private fun actionPendingIntent(context: Context, action: String, id: Int): PendingIntent {
        val intent = Intent(context, SenshinCallActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_CALL_ID, id)
        }
        return PendingIntent.getBroadcast(
            context, id * 31 + action.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showIncoming(context: Context, call: SenshinCallUiModel) {
        try {
            ensureChannel(context)
            val openIntent = Intent(context, SenshinInCallActivity::class.java)
                .putExtra(EXTRA_CALL_ID, call.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val fullScreen = PendingIntent.getActivity(
                context, call.id, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_call)
                .setContentTitle(call.displayName)
                .setContentText(if (call.number.isBlank()) "Appel entrant · numéro masqué" else "Appel entrant · ${call.number}")
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setFullScreenIntent(fullScreen, true)
                .setContentIntent(fullScreen)
                .addAction(android.R.drawable.ic_menu_call, "Répondre", actionPendingIntent(context, ACTION_ANSWER, call.id))
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Refuser", actionPendingIntent(context, ACTION_DECLINE, call.id))
                .build()
            notificationManager(context).notify(call.id, notification)
        } catch (error: Exception) {
            Log.e(TAG, "Notification d'appel entrant impossible.", error)
        }
    }

    fun cancelIncoming(context: Context, id: Int) {
        runCatching { notificationManager(context).cancel(id) }
    }

    fun showOngoing(context: Context, call: SenshinCallUiModel) {
        try {
            ensureChannel(context)
            val openIntent = Intent(context, SenshinInCallActivity::class.java)
                .putExtra(EXTRA_CALL_ID, call.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val open = PendingIntent.getActivity(
                context, call.id + 50_000, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stateLabel = when (call.state) {
                Call.STATE_DIALING, Call.STATE_CONNECTING -> "Appel en cours de connexion"
                Call.STATE_HOLDING -> "Appel en attente"
                else -> "Appel en cours"
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_call)
                .setContentTitle(call.displayName.ifBlank { "Appel en cours" })
                .setContentText(if (call.number.isBlank()) stateLabel else "$stateLabel · ${call.number}")
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(open)
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Raccrocher",
                    actionPendingIntent(context, ACTION_END, call.id)
                )
                .build()
            notificationManager(context).notify(call.id, notification)
        } catch (error: Exception) {
            Log.e(TAG, "Notification d'appel en cours impossible.", error)
        }
    }

    fun showMissedCall(context: Context, call: SenshinCallUiModel) {
        try {
            ensureChannel(context)
            val dialIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_DIAL
                if (call.number.isNotBlank()) data = Uri.fromParts("tel", call.number, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val content = PendingIntent.getActivity(
                context, call.id + 100_000, dialIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_call)
                .setContentTitle("Appel manqué")
                .setContentText(if (call.number.isBlank()) call.displayName else "${call.displayName} · ${call.number}")
                .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(content)
                .addAction(android.R.drawable.ic_menu_call, "Rappeler", content)
                .build()
            notificationManager(context).notify(call.id + 100_000, notification)
        } catch (error: Exception) {
            Log.e(TAG, "Notification d'appel manqué impossible.", error)
        }
    }
}
