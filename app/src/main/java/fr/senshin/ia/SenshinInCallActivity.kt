package fr.senshin.ia

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
    val liveCalls = SenshinCallController.calls.filter { it.state != Call.STATE_DISCONNECTED }
    val preferredCall = liveCalls.firstOrNull { it.state == Call.STATE_RINGING }
        ?: liveCalls.firstOrNull { it.state == Call.STATE_ACTIVE }
        ?: liveCalls.firstOrNull { it.state == Call.STATE_DIALING || it.state == Call.STATE_CONNECTING }
        ?: liveCalls.firstOrNull { it.state == Call.STATE_HOLDING }
    var selectedCallId by remember { mutableStateOf<Int?>(null) }
    val call = liveCalls.firstOrNull { it.id == selectedCallId } ?: preferredCall

    LaunchedEffect(liveCalls.map { it.id }) {
        if (selectedCallId != null && liveCalls.none { it.id == selectedCallId }) {
            selectedCallId = preferredCall?.id
        }
    }
    val muted by SenshinCallController.isMuted
    val currentRoute by SenshinCallController.currentAudioEndpointType
    val endpoints by SenshinCallController.audioEndpoints
    val supportedRouteMask by SenshinCallController.supportedAudioRouteMask
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showKeypad by remember(call?.id) { androidx.compose.runtime.mutableStateOf(false) }

    // Android Back closes the DTMF keypad first; it must never leave the active call screen.
    BackHandler(enabled = showKeypad) {
        showKeypad = false
    }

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
            SenshinEyeOrb(Modifier.size(116.dp))
            Text("Aucun appel en cours", color = SenshinPalette.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onClose, modifier = Modifier.padding(top = 18.dp)) { Text("Fermer") }
        }
        return
    }

    val ringing = call.state == Call.STATE_RINGING
    val holding = call.state == Call.STATE_HOLDING
    val elapsed = if (call.connectTimeMillis > 0L) (now - call.connectTimeMillis).coerceAtLeast(0L) else 0L
    val duration = "%02d:%02d".format(elapsed / 60_000L, (elapsed / 1_000L) % 60L)
    val holdSupported = call.capabilities and Call.Details.CAPABILITY_SUPPORT_HOLD != 0
    val speakerAvailable = if (Build.VERSION.SDK_INT >= 34) {
        endpoints.any { it.type == SenshinAudioRoutes.SPEAKER }
    } else {
        supportedRouteMask and CallAudioState.ROUTE_SPEAKER != 0
    }
    val bluetoothAvailable = if (Build.VERSION.SDK_INT >= 34) {
        endpoints.any { it.type == SenshinAudioRoutes.BLUETOOTH }
    } else {
        supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH != 0
    }
    val routeSpeaker = currentRoute == SenshinAudioRoutes.SPEAKER
    val routeBluetooth = currentRoute == SenshinAudioRoutes.BLUETOOTH

    Column(
        Modifier.fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF080B14), Color(0xFF142237), Color(0xFF080D16))
                )
            )
            .padding(horizontal = 24.dp, vertical = 27.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SENSHIN", color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(if (ringing) "APPEL ENTRANT" else "TÉLÉPHONE", color = SenshinPalette.accentSoft, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }

        if (liveCalls.size > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                liveCalls.forEach { item ->
                    val label = when (item.state) {
                        Call.STATE_RINGING -> "Entrant"
                        Call.STATE_HOLDING -> "En attente"
                        Call.STATE_ACTIVE -> "En cours"
                        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Connexion"
                        else -> "Appel"
                    }
                    Button(
                        onClick = {
                            selectedCallId = item.id
                            if (item.state == Call.STATE_HOLDING) SenshinCallController.switchToCall(item.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (item.id == call?.id) SenshinPalette.accent.copy(alpha = 0.85f) else SenshinPalette.card
                        ),
                        shape = RoundedCornerShape(13.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "${item.displayName.ifBlank { item.number.ifBlank { "Numéro privé" } }} · $label",
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(0.65f))
        Box(
            Modifier.size(124.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFF633044), Color(0xFF1D2A3B), Color(0xFF111B29))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(108.dp).background(Color(0xFF1B2A3D), CircleShape), contentAlignment = Alignment.Center) {
                Text(call.displayName.take(1).uppercase().ifBlank { "?" }, color = SenshinPalette.text, fontSize = 42.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            call.displayName.ifBlank { "Numéro inconnu" },
            color = SenshinPalette.text,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(7.dp))
        Text(call.number.ifBlank { "Numéro masqué" }, color = SenshinPalette.muted, fontSize = 14.sp, letterSpacing = 0.6.sp)
        Spacer(Modifier.height(17.dp))
        Text(
            when {
                ringing -> "Appel entrant"
                holding -> "En attente"
                call.state == Call.STATE_CONNECTING || call.state == Call.STATE_DIALING -> "Connexion en cours…"
                call.state == Call.STATE_ACTIVE -> duration
                else -> "Appel"
            },
            color = if (ringing) SenshinPalette.accentSoft else SenshinPalette.success,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(Modifier.weight(0.85f))

        if (ringing) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 17.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(
                        Modifier.size(70.dp).background(Color(0xFFB52D45), CircleShape).clickable {
                            SenshinCallController.decline(call.id)
                            onClose()
                        },
                        contentAlignment = Alignment.Center
                    ) { Text("×", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light) }
                    Text("Refuser", color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(
                        Modifier.size(70.dp).background(Color(0xFF218C67), CircleShape).clickable {
                            SenshinCallController.answer(call.id)
                        },
                        contentAlignment = Alignment.Center
                    ) { Text("☎", color = Color.White, fontSize = 27.sp) }
                    Text("Répondre", color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            if (showKeypad) {
                Button(
                    onClick = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(bottom = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SenshinPalette.accent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Retour aux commandes d'appel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                val digits = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
                digits.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { digit ->
                            Button(
                                onClick = { SenshinCallController.sendDtmf(call.id, digit.first()) },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.card, contentColor = SenshinPalette.text)
                            ) { Text(digit, fontSize = 17.sp) }
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CallActionButton(if (muted) "Micro actif" else "Muet", if (muted) "●" else "◌", if (muted) Color(0xFF344A5E) else SenshinPalette.card, Modifier.weight(1f)) {
                        SenshinCallController.setMuted(!muted)
                    }
                    CallActionButton("Clavier", "▦", SenshinPalette.card, Modifier.weight(1f)) {
                        showKeypad = true
                    }
                    CallActionButton("Haut-parleur", "◖", if (routeSpeaker) Color(0xFF4A2534) else SenshinPalette.card, Modifier.weight(1f), enabled = speakerAvailable) {
                        SenshinCallController.requestAudioEndpoint(if (routeSpeaker) SenshinAudioRoutes.EARPIECE else SenshinAudioRoutes.SPEAKER)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CallActionButton("Bluetooth", "ᛒ", if (routeBluetooth) Color(0xFF4A2534) else SenshinPalette.card, Modifier.weight(1f), enabled = bluetoothAvailable) {
                        SenshinCallController.requestAudioEndpoint(if (routeBluetooth) SenshinAudioRoutes.EARPIECE else SenshinAudioRoutes.BLUETOOTH)
                    }
                    CallActionButton(if (holding) "Reprendre" else "Attente", "Ⅱ", SenshinPalette.card, Modifier.weight(1f), enabled = holdSupported) {
                        SenshinCallController.toggleHold(call.id)
                    }
                    CallActionButton(
                        if (call.canConference) "Fusionner" else "Nouvel appel",
                        if (call.canConference) "⇄" else "+",
                        SenshinPalette.card,
                        Modifier.weight(1f)
                    ) {
                        if (call.canConference) SenshinCallController.conference(call.id)
                        else onOpenDialer()
                    }
                }
            }
            if (SenshinCallController.lastError.value.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(SenshinCallController.lastError.value, color = SenshinPalette.warning, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier.size(67.dp).background(Brush.linearGradient(listOf(Color(0xFFFF7182), SenshinPalette.accent, Color(0xFFB92342))), CircleShape)
                    .clickable {
                        SenshinCallController.disconnect(call.id)
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) { Text("☎", color = Color.White, fontSize = 27.sp) }
            Spacer(Modifier.height(8.dp))
            Text("Raccrocher", color = SenshinPalette.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(0.45f))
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
