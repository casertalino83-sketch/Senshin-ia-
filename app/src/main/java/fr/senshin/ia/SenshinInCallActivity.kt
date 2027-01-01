package fr.senshin.ia

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class SenshinInCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showCallWindow()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = SenshinPalette.accent,
                onPrimary = Color.White,
                background = SenshinPalette.background,
                onBackground = SenshinPalette.text,
                surface = SenshinPalette.surface,
                onSurface = SenshinPalette.text
            )) {
                SenshinInCallScreen(
                    onOpenDialer = {
                        startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showCallWindow()
    }

    private fun showCallWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }
}

@Composable
private fun SenshinInCallScreen(onOpenDialer: () -> Unit, onClose: () -> Unit) {
    val call = SenshinCallController.calls.firstOrNull { it.state == Call.STATE_RINGING }
        ?: SenshinCallController.calls.firstOrNull { it.state != Call.STATE_DISCONNECTED }
    val muted by SenshinCallController.isMuted
    val currentRoute by SenshinCallController.currentAudioEndpointType
    val endpoints by SenshinCallController.audioEndpoints
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showKeypad by remember(call?.id) { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(call?.id, call?.state) {
        while (call != null && call.state in setOf(Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_HOLDING)) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    if (call == null) {
        Column(
            Modifier.fillMaxSize().background(SenshinPalette.background).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Aucun appel en cours", color = SenshinPalette.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onClose, modifier = Modifier.padding(top = 18.dp)) { Text("Fermer") }
        }
        return
    }

    val ringing = call.state == Call.STATE_RINGING
    val holding = call.state == Call.STATE_HOLDING
    val elapsed = if (call.connectTimeMillis > 0L) (now - call.connectTimeMillis).coerceAtLeast(0L) else 0L
    val duration = "%02d:%02d".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L)
    val holdSupported = call.capabilities and Call.Details.CAPABILITY_SUPPORT_HOLD != 0
    val speakerAvailable = endpoints.any { it.type == CallEndpoint.TYPE_SPEAKER } || Build.VERSION.SDK_INT < 34
    val bluetoothAvailable = endpoints.any { it.type == CallEndpoint.TYPE_BLUETOOTH } || Build.VERSION.SDK_INT < 34
    val routeSpeaker = currentRoute == CallEndpoint.TYPE_SPEAKER
    val routeBluetooth = currentRoute == CallEndpoint.TYPE_BLUETOOTH

    Column(
        Modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(SenshinPalette.background, Color(0xFF0D1928), SenshinPalette.background)
            )
        ).padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(if (ringing) "APPEL ENTRANT" else "APPEL", color = SenshinPalette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Box(Modifier.size(92.dp).background(Color(0xFF25364A), CircleShape), contentAlignment = Alignment.Center) {
            Text(call.displayName.take(1).uppercase(), color = SenshinPalette.text, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        }
        Text(call.displayName, color = SenshinPalette.text, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(call.number.ifBlank { "Numéro masqué" }, color = SenshinPalette.muted, fontSize = 14.sp)
        Text(
            when {
                ringing -> "Sonnerie"
                holding -> "En attente"
                call.state == Call.STATE_CONNECTING || call.state == Call.STATE_DIALING -> "Connexion…"
                call.state == Call.STATE_ACTIVE -> duration
                else -> "Appel"
            },
            color = SenshinPalette.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (ringing) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
                CallActionButton("Refuser", "×", Color(0xFFB52D45), Modifier.weight(1f)) {
                    SenshinCallController.decline(call.id)
                    onClose()
                }
                CallActionButton("Répondre", "☎", Color(0xFF218C67), Modifier.weight(1f)) {
                    SenshinCallController.answer(call.id)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CallActionButton(if (muted) "Micro actif" else "Muet", if (muted) "●" else "◌", SenshinPalette.card, Modifier.weight(1f)) {
                    SenshinCallController.setMuted(!muted)
                }
                CallActionButton("Clavier", "⋮", SenshinPalette.card, Modifier.weight(1f)) {
                    showKeypad = !showKeypad
                }
                CallActionButton(if (routeSpeaker) "Haut-parleur" else "Haut-parleur", "◖", if (routeSpeaker) Color(0xFF4A2534) else SenshinPalette.card, Modifier.weight(1f), enabled = speakerAvailable) {
                    SenshinCallController.requestAudioEndpoint(if (routeSpeaker) CallEndpoint.TYPE_EARPIECE else CallEndpoint.TYPE_SPEAKER)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CallActionButton("Bluetooth", "ᛒ", if (routeBluetooth) Color(0xFF4A2534) else SenshinPalette.card, Modifier.weight(1f), enabled = bluetoothAvailable) {
                    SenshinCallController.requestAudioEndpoint(if (routeBluetooth) CallEndpoint.TYPE_EARPIECE else CallEndpoint.TYPE_BLUETOOTH)
                }
                CallActionButton(if (holding) "Reprendre" else "Attente", "Ⅱ", SenshinPalette.card, Modifier.weight(1f), enabled = holdSupported) {
                    SenshinCallController.toggleHold(call.id)
                }
                CallActionButton("Ajouter", "+", SenshinPalette.card, Modifier.weight(1f)) {
                    onOpenDialer()
                }
            }
            if (showKeypad) {
                val digits = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
                digits.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { digit ->
                            Button(
                                onClick = { SenshinCallController.sendDtmf(call.id, digit.first()) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.card, contentColor = SenshinPalette.text)
                            ) { Text(digit, fontSize = 18.sp) }
                        }
                    }
                }
            }
            if (SenshinCallController.lastError.value.isNotBlank()) {
                Text(SenshinCallController.lastError.value, color = SenshinPalette.warning, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    SenshinCallController.disconnect(call.id)
                    onClose()
                },
                modifier = Modifier.size(74.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent, contentColor = Color.White)
            ) { Text("☎", fontSize = 28.sp) }
            Text("Raccrocher", color = SenshinPalette.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CallActionButton(
    label: String,
    symbol: String,
    color: Color,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(86.dp).clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = color),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(symbol, color = if (enabled) SenshinPalette.text else SenshinPalette.muted, fontSize = 21.sp)
            Spacer(Modifier.height(5.dp))
            Text(label, color = if (enabled) SenshinPalette.text else SenshinPalette.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}
