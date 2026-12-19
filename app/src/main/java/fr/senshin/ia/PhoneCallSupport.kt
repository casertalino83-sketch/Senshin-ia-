package fr.senshin.ia

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal object SenshinCallUi {
    var currentCall: Call? by mutableStateOf(null)
    var callState: Int by mutableIntStateOf(Call.STATE_DISCONNECTED)
    var callerLabel: String by mutableStateOf("Appel")
    var muted: Boolean by mutableStateOf(false)
    var speaker: Boolean by mutableStateOf(false)
    var service: SenshinInCallService? = null
}

class SenshinInCallService : InCallService() {
    private val callbacks = mutableMapOf<Call, Call.Callback>()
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
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) = syncCall(call)
            override fun onDetailsChanged(call: Call, details: Call.Details) = syncCall(call)
        }
        callbacks[call] = callback
        call.registerCallback(callback)

        try {
            val launch = Intent(this, SenshinCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(launch)
        } catch (_: Exception) {
            // Telecom keeps ownership of the call even if the OEM blocks the custom UI launch.
        }
    }

    override fun onCallRemoved(call: Call) {
        if (dtmfCall === call) stopCurrentDtmfTone()
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (SenshinCallUi.currentCall === call) {
            SenshinCallUi.currentCall = null
            SenshinCallUi.callState = Call.STATE_DISCONNECTED
            SenshinCallUi.callerLabel = "Appel terminé"
            SenshinCallUi.muted = false
            SenshinCallUi.speaker = false
        }
        super.onCallRemoved(call)
    }

    private fun syncCall(call: Call) {
        SenshinCallUi.callState = call.state
        val details = call.details
        SenshinCallUi.callerLabel = details.callerDisplayName?.toString()?.takeIf { it.isNotBlank() }
            ?: details.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
            ?: "Appel téléphonique"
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
    }

    fun toggleSpeaker() {
        val next = !SenshinCallUi.speaker
        setAudioRoute(if (next) android.telecom.CallAudioState.ROUTE_SPEAKER else android.telecom.CallAudioState.ROUTE_EARPIECE)
        SenshinCallUi.speaker = next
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
            MaterialTheme {
                Surface {
                    val call = SenshinCallUi.currentCall
                    val state = SenshinCallUi.callState
                    val label = SenshinCallUi.callerLabel
                    val service = SenshinCallUi.service
                    Column(
                        Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            when (state) {
                                Call.STATE_RINGING -> "Appel entrant"
                                Call.STATE_DIALING, Call.STATE_CONNECTING -> "Appel en cours de connexion"
                                Call.STATE_ACTIVE -> "En communication"
                                Call.STATE_HOLDING -> "Appel en attente"
                                Call.STATE_DISCONNECTED -> "Aucun appel actif"
                                else -> "Téléphone"
                            },
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                        if (call != null && state == Call.STATE_RINGING) {
                            Button(onClick = { service?.answerCurrentCall() }) { Text("Répondre") }
                            OutlinedButton(onClick = { service?.rejectCurrentCall() }) { Text("Refuser") }
                        } else if (call != null && state != Call.STATE_DISCONNECTED) {
                            OutlinedButton(onClick = { service?.toggleMute() }) {
                                Text(if (SenshinCallUi.muted) "Réactiver le micro" else "Couper le micro")
                            }
                            OutlinedButton(onClick = { service?.toggleSpeaker() }) {
                                Text(if (SenshinCallUi.speaker) "Revenir à l'écouteur" else "Haut-parleur")
                            }
                            Text("Clavier numérique", style = MaterialTheme.typography.titleMedium)
                            listOf(
                                listOf('1', '2', '3'),
                                listOf('4', '5', '6'),
                                listOf('7', '8', '9'),
                                listOf('*', '0', '#')
                            ).forEach { row ->
                                androidx.compose.foundation.layout.Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    row.forEach { digit ->
                                        OutlinedButton(
                                            onClick = { service?.sendDtmfDigit(digit) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text(digit.toString(), style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                }
                            }
                            Text(
                                "Les touches envoient les signaux nécessaires aux menus téléphoniques.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(onClick = { service?.endCurrentCall() }) { Text("Raccrocher") }
                        }
                    }
                }
            }
        }
    }
}
