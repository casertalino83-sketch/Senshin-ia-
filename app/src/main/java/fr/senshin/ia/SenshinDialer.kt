// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
package fr.senshin.ia

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val SENSHIN_CALL_CHANNEL = "senshin_default_phone_calls"
private const val SENSHIN_CALL_NOTIFICATION_ID = 7410

internal object SenshinCallRegistry {
    private val mutableCalls = MutableStateFlow<List<Call>>(emptyList())
    val calls = mutableCalls.asStateFlow()

    @Volatile
    var service: SenshinInCallService? = null
        private set

    internal fun attach(value: SenshinInCallService) {
        service = value
    }

    internal fun detach(value: SenshinInCallService) {
        if (service === value) service = null
    }

    internal fun publish(value: List<Call>) {
        mutableCalls.value = value
    }
}

/**
 * The default-dialer role requires an ACTION_DIAL activity and an InCallService
 * that supplies incoming-call and ongoing-call UI. Emergency calls themselves
 * are always handed to Android's preloaded Phone app by Telecom.
 */
class SenshinInCallService : InCallService() {
    private val activeCalls = mutableListOf<Call>()
    private val callbacks = mutableMapOf<Call, Call.Callback>()

    override fun onCreate() {
        super.onCreate()
        SenshinCallRegistry.attach(this)
        ensureCallNotificationChannel()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        if (!activeCalls.contains(call)) activeCalls.add(call)

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                publishCalls()
                updateCallNotification(call)
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                publishCalls()
                updateCallNotification(call)
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback)
        publishCalls()
        updateCallNotification(call)
    }

    override fun onCallRemoved(call: Call) {
        callbacks.remove(call)?.let { callback ->
            try {
                call.unregisterCallback(callback)
            } catch (_: Exception) {
            }
        }
        activeCalls.remove(call)
        publishCalls()
        cancelCallNotification(call)
        super.onCallRemoved(call)
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        try {
            startActivity(
                Intent(this, SenshinInCallActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("show_dialpad", showDialpad)
                }
            )
        } catch (error: Exception) {
            Log.e("SenshinDialer", "Impossible d'afficher l'écran d'appel.", error)
            activeCalls.lastOrNull()?.let(::updateCallNotification)
        }
    }

    override fun onDestroy() {
        callbacks.forEach { (call, callback) ->
            try {
                call.unregisterCallback(callback)
            } catch (_: Exception) {
            }
        }
        callbacks.clear()
        activeCalls.clear()
        publishCalls()
        SenshinCallRegistry.detach(this)
        super.onDestroy()
    }

    private fun publishCalls() {
        SenshinCallRegistry.publish(activeCalls.toList())
    }

    private fun ensureCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(SENSHIN_CALL_CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    SENSHIN_CALL_CHANNEL,
                    "Appels téléphoniques",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Interface des appels entrants et en cours."
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    private fun updateCallNotification(call: Call) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val notificationId = SENSHIN_CALL_NOTIFICATION_ID + (call.hashCode() and 0x3fff)
        val openCallUi = PendingIntent.getActivity(
            this,
            notificationId,
            Intent(this, SenshinInCallActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val incoming = call.state == Call.STATE_RINGING
        val address = call.details.handle?.schemeSpecificPart.orEmpty()
        val title = if (incoming) "Appel entrant" else "Appel téléphonique"
        val body = address.ifBlank { "Numéro masqué ou indisponible" }

        val notification = NotificationCompat.Builder(this, SENSHIN_CALL_CHANNEL)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openCallUi)
            .setFullScreenIntent(openCallUi, true)
            .build()

        if (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            try {
                manager.notify(notificationId, notification)
            } catch (error: Exception) {
                Log.e("SenshinDialer", "Notification d'appel impossible.", error)
            }
        }
    }

    private fun cancelCallNotification(call: Call) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(SENSHIN_CALL_NOTIFICATION_ID + (call.hashCode() and 0x3fff))
    }

    internal fun setCallMuted(muted: Boolean) {
        try {
            setMuted(muted)
        } catch (error: Exception) {
            Log.w("SenshinDialer", "Changement du micro d'appel refusé.", error)
        }
    }

    internal fun setCallSpeaker(enabled: Boolean) {
        try {
            @Suppress("DEPRECATION")
            setAudioRoute(
                if (enabled) CallAudioState.ROUTE_SPEAKER
                else CallAudioState.ROUTE_EARPIECE
            )
        } catch (error: Exception) {
            Log.w("SenshinDialer", "Changement de sortie audio refusé.", error)
        }
    }
}

/** Minimal dial pad required by Android's default-phone-app role. */
class SenshinDialerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialNumber = intent?.data?.schemeSpecificPart.orEmpty()
        setContent {
            MaterialTheme {
                SenshinDialPad(initialNumber = initialNumber, onClose = { finish() })
            }
        }
    }
}

@Composable
private fun SenshinDialPad(initialNumber: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var number by remember { mutableStateOf(initialNumber) }
    var feedback by remember { mutableStateOf("Compose un numéro puis appuie sur Appeler.") }

    val callPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val result = placeDialerCall(context, number)
            if (result == null) onClose() else feedback = result
        } else {
            feedback = "Autorisation d'appel refusée."
        }
    }

    fun dial() {
        val clean = number.filterIndexed { index, char ->
            char.isDigit() || (char == '+' && index == 0)
        }
        if (clean.isBlank()) {
            feedback = "Saisis un numéro valide."
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            callPermission.launch(Manifest.permission.CALL_PHONE)
            return
        }
        val result = placeDialerCall(context, clean)
        if (result == null) onClose() else feedback = result
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Téléphone Senshinia", style = MaterialTheme.typography.headlineSmall)
            TextField(
                value = number,
                onValueChange = { number = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Numéro") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("*", "0", "#")
            )
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        OutlinedButton(
                            onClick = { number += key },
                            modifier = Modifier.weight(1f).height(58.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(key, fontSize = 23.sp)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { number = number.dropLast(1) },
                    modifier = Modifier.weight(1f)
                ) { Text("Effacer") }
                Button(
                    onClick = { dial() },
                    modifier = Modifier.weight(1f)
                ) { Text("Appeler") }
            }
            Text(feedback, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text("Fermer")
            }
        }
    }
}

private fun placeDialerCall(context: Context, number: String): String? {
    return try {
        val telecom = context.getSystemService(TelecomManager::class.java)
            ?: throw IllegalStateException("Service téléphonique indisponible.")
        telecom.placeCall(Uri.fromParts("tel", number, null), Bundle())
        null
    } catch (error: Exception) {
        Log.e("SenshinDialer", "Android n'a pas accepté l'appel.", error)
        "Android n'a pas accepté l'appel : " + (error.message ?: "erreur inconnue")
    }
}

/** Minimal in-call screen used for both ringing and active calls. */
class SenshinInCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme {
                SenshinInCallScreen(onClose = { finish() })
            }
        }
    }
}

@Composable
private fun SenshinInCallScreen(onClose: () -> Unit) {
    val calls by SenshinCallRegistry.calls.collectAsState()
    val call = calls.firstOrNull { it.state != Call.STATE_DISCONNECTED }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (call == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Aucun appel en cours.", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onClose) { Text("Fermer") }
            }
        } else {
            val address = call.details.handle?.schemeSpecificPart
                ?.takeIf { it.isNotBlank() }
                ?: call.details.callerDisplayName?.toString()?.takeIf { it.isNotBlank() }
                ?: "Numéro masqué"
            val ringing = call.state == Call.STATE_RINGING
            val stateLabel = when (call.state) {
                Call.STATE_RINGING -> "Appel entrant"
                Call.STATE_DIALING -> "Appel en cours de lancement"
                Call.STATE_CONNECTING -> "Connexion…"
                Call.STATE_ACTIVE -> "En communication"
                Call.STATE_HOLDING -> "Appel en attente"
                Call.STATE_DISCONNECTING -> "Fin de l'appel…"
                Call.STATE_DISCONNECTED -> "Appel terminé"
                else -> "Appel téléphonique"
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Text(stateLabel, style = MaterialTheme.typography.titleLarge)
                Text(address, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                if (ringing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Button(
                            onClick = { call.answer(VideoProfile.STATE_AUDIO_ONLY) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Répondre") }
                        OutlinedButton(
                            onClick = { call.reject(false, null) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Refuser") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                muted = !muted
                                SenshinCallRegistry.service?.setCallMuted(muted)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (muted) "Micro coupé" else "Couper micro") }
                        OutlinedButton(
                            onClick = {
                                speaker = !speaker
                                SenshinCallRegistry.service?.setCallSpeaker(speaker)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (speaker) "Haut-parleur actif" else "Haut-parleur") }
                    }
                    Button(
                        onClick = { call.disconnect() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Raccrocher") }
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Réduire")
                }
            }
        }
    }
}
