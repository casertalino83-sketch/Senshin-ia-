package fr.senshin.ia

import android.content.Context
import android.content.Intent
import android.app.role.RoleManager
import android.os.Build
import android.provider.Settings
import android.net.Uri
import android.provider.ContactsContract
import android.provider.CallLog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object SenshinPalette {
    val background = Color(0xFF080D16)
    val surface = Color(0xFF101A28)
    val card = Color(0xFF172536)
    val cardDeep = Color(0xFF0D1521)
    val accent = Color(0xFFF04458)
    val accentSoft = Color(0xFFFF7B8C)
    val text = Color(0xFFF7F9FC)
    val muted = Color(0xFFAAB6C7)
    val success = Color(0xFF4DD19A)
    val warning = Color(0xFFF0B45B)
    val border = Color(0xFF29394C)
}

internal data class SenshinContactRow(val name: String, val phone: String)

private enum class PhoneHomeSection(val title: String, val symbol: String) {
    FAVORITES("Favoris", "☆"),
    RECENTS("Récents", "◷"),
    CONTACTS("Contacts", "♙"),
    KEYPAD("Clavier", "▦"),
    SETTINGS("Options", "⚙")
}

@Composable
internal fun SenshinHomeDashboard(
    assistantSpeech: String,
    status: String,
    wakeWordEnabled: Boolean,
    voiceSessionActive: Boolean,
    microphoneMuted: Boolean,
    roundsActive: Boolean,
    nextRoundTarget: Long,
    notesCount: Int,
    onOpenAssistant: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenEmergency: () -> Unit
) {
    val readiness = when {
        microphoneMuted -> "Micro désactivé"
        voiceSessionActive -> "Micro actif"
        wakeWordEnabled -> "Veille locale active"
        else -> "Assistant prêt"
    }
    val readinessColor = when {
        microphoneMuted -> SenshinPalette.warning
        voiceSessionActive || wakeWordEnabled -> SenshinPalette.success
        else -> SenshinPalette.muted
    }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070B13), SenshinPalette.background, Color(0xFF0C1726))))
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(43.dp)
                        .background(Brush.linearGradient(listOf(Color(0xFF42202D), Color(0xFF171D2A))), CircleShape)
                        .border(1.dp, Color(0xFFB63B52).copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { SenshinEyeOrb(Modifier.size(37.dp)) }
                Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("SENSHIN", color = SenshinPalette.text, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 2.1.sp)
                        Text("IA", color = SenshinPalette.accent, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                    Text("PERSONAL ASSISTANT", color = SenshinPalette.muted, fontSize = 8.sp, letterSpacing = 1.65.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                Modifier.size(42.dp).background(SenshinPalette.surface, CircleShape)
                    .border(1.dp, SenshinPalette.border, CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) { Text("⚙", color = SenshinPalette.text, fontSize = 19.sp) }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF354255).copy(alpha = 0.75f))
        ) {
            Box(
                Modifier.fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color(0xFF172437), Color(0xFF101A29), Color(0xFF0D1521)))
                )
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SYSTÈME PERSONNEL", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                        Row(
                            Modifier.background(Color(0xFF0B121C), RoundedCornerShape(30.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(6.dp).background(readinessColor, CircleShape))
                            Text(readiness, color = readinessColor, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(190.dp).clickable(onClick = onOpenAssistant), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(190.dp).background(Brush.radialGradient(listOf(Color(0xFF70253A).copy(alpha = 0.23f), Color.Transparent)), CircleShape))
                        SenshinEyeOrb(Modifier.size(174.dp))
                    }
                    Text(
                        when {
                            microphoneMuted -> "MICROPHONE DÉSACTIVÉ"
                            voiceSessionActive -> "JE T'ÉCOUTE"
                            wakeWordEnabled -> "À TON ÉCOUTE"
                            else -> "PRÊTE À T'ACCOMPAGNER"
                        },
                        color = SenshinPalette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        if (wakeWordEnabled) "Dis « Senshin » ou touche l'œil pour parler."
                        else "Touche l'œil pour démarrer une conversation.",
                        color = SenshinPalette.muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onOpenAssistant,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent, contentColor = Color.White)
                    ) {
                        Text("Ouvrir l'assistant", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ACCÈS RAPIDE", color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Tes outils", color = SenshinPalette.muted, fontSize = 10.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                SenshinQuickAction("Téléphone", "☎", Modifier.weight(1f), onOpenPhone)
                SenshinQuickAction("Messages", "▤", Modifier.weight(1f), onOpenMessages)
                SenshinQuickAction("Agenda", "▦", Modifier.weight(1f), onOpenCalendar)
                SenshinQuickAction("Musique", "♫", Modifier.weight(1f), onOpenMusic)
            }
        }

        Card(
            Modifier.fillMaxWidth().clickable(onClick = onOpenEmergency),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF211721)),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8F3449).copy(alpha = 0.55f))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(42.dp).background(Color(0xFF49202F), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Text("SOS", color = Color(0xFFFF8293), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Protection d'urgence", color = SenshinPalette.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("SOS · contacts · autorisations", color = SenshinPalette.muted, fontSize = 10.sp)
                }
                Text("›", color = SenshinPalette.accentSoft, fontSize = 25.sp)
            }
        }

        Card(
            Modifier.fillMaxWidth().clickable(onClick = onOpenActivity),
            colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border.copy(alpha = 0.7f))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(39.dp).background(Color(0xFF223449), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Text("◷", color = Color(0xFFB7C7DA), fontSize = 21.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("VOTRE ACTIVITÉ", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text(
                        when {
                            roundsActive && nextRoundTarget > 0L -> "Prochaine ronde · ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(java.util.Date(nextRoundTarget))}"
                            roundsActive -> "Planning de rondes actif"
                            else -> "$notesCount note(s) enregistrée(s)"
                        },
                        color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Text("›", color = SenshinPalette.muted, fontSize = 23.sp)
            }
        }
        if (assistantSpeech.isNotBlank()) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SenshinPalette.cardDeep),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DERNIÈRE RÉPONSE", color = SenshinPalette.accentSoft, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(assistantSpeech, color = SenshinPalette.text, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (status.isNotBlank()) Text(status, color = SenshinPalette.muted, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
internal fun SenshinEyeOrb(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF4A2030).copy(alpha = 0.78f), Color(0xFF1B1A28).copy(alpha = 0.8f), Color.Transparent), center, maxRadius),
            radius = maxRadius, center = center
        )
        drawCircle(Color(0xFFFF566B).copy(alpha = 0.16f), maxRadius * 0.91f, center, style = Stroke(width = 1.2.dp.toPx()))
        drawCircle(Color(0xFFFF566B).copy(alpha = 0.45f), maxRadius * 0.82f, center, style = Stroke(width = 2.2.dp.toPx()))
        drawCircle(Color(0xFFFFA0AB).copy(alpha = 0.12f), maxRadius * 0.72f, center, style = Stroke(width = 1.dp.toPx()))
        val eye = Path().apply {
            moveTo(size.width * 0.14f, center.y)
            cubicTo(size.width * 0.34f, size.height * 0.35f, size.width * 0.66f, size.height * 0.35f, size.width * 0.86f, center.y)
            cubicTo(size.width * 0.66f, size.height * 0.65f, size.width * 0.34f, size.height * 0.65f, size.width * 0.14f, center.y)
            close()
        }
        drawPath(eye, Brush.linearGradient(listOf(Color(0xFFFF9DA8), SenshinPalette.accent, Color(0xFF8C1730))))
        drawPath(eye, Color(0xFFFFD8DC), style = Stroke(width = 1.4.dp.toPx()))
        drawCircle(Color(0xFF090D15), maxRadius * 0.235f, center)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB7C0), SenshinPalette.accent, Color(0xFF79162A)), center, maxRadius * 0.23f), maxRadius * 0.18f, center)
        drawCircle(Color(0xFF070A11), maxRadius * 0.083f, center)
        drawCircle(Color.White.copy(alpha = 0.9f), maxRadius * 0.025f, Offset(center.x - maxRadius * 0.06f, center.y - maxRadius * 0.06f))
    }
}

@Composable
private fun SenshinQuickAction(label: String, symbol: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick).aspectRatio(0.9f), colors = CardDefaults.cardColors(containerColor = SenshinPalette.card), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxSize().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(symbol, color = SenshinPalette.text, fontSize = 23.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text(label, color = SenshinPalette.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
internal fun SenshinPhoneDashboard(
    context: Context,
    contacts: List<SenshinContactRow>,
    onStatus: (String) -> Unit,
    initialNumber: String? = null,
    onInitialNumberConsumed: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    roleRefreshToken: Int = 0
) {
    val prefs = remember { context.getSharedPreferences("senshin_phone_ui", Context.MODE_PRIVATE) }
    var section by remember { mutableStateOf(PhoneHomeSection.FAVORITES) }
    var dialedNumber by remember { mutableStateOf("") }
    var favoriteNumbers by remember { mutableStateOf(prefs.getStringSet("favorite_numbers", emptySet())?.toSet().orEmpty()) }
    var search by remember { mutableStateOf("") }
    val roleManager = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.getSystemService(RoleManager::class.java) else null
    }
    var isDefaultDialer by remember(roleManager) {
        mutableStateOf(runCatching { roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true }.getOrDefault(false))
    }
    val roleRequestLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = runCatching {
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        }.getOrDefault(false)
        onStatus(
            if (isDefaultDialer) "Senshin IA est maintenant l'application Téléphone par défaut."
            else "Senshin IA n'a pas été sélectionnée. Ton application Téléphone actuelle reste active."
        )
    }

    LaunchedEffect(roleRefreshToken) {
        isDefaultDialer = runCatching {
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        }.getOrDefault(false)
    }

    LaunchedEffect(initialNumber) {
        if (initialNumber != null) {
            if (initialNumber.isNotBlank()) {
                dialedNumber = initialNumber
                section = PhoneHomeSection.KEYPAD
            }
            onInitialNumberConsumed()
        }
    }

    fun setFavorite(number: String) {
        val updated = favoriteNumbers.toMutableSet()
        if (!updated.add(number)) updated.remove(number)
        favoriteNumbers = updated
        prefs.edit().putStringSet("favorite_numbers", updated).apply()
    }

    fun openSystemSetting(action: String, failureMessage: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            onStatus(failureMessage)
        }
    }

    fun requestDefaultDialer() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true
            ) {
                roleRequestLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
            } else {
                openSystemSetting(
                    Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                    "Impossible d'ouvrir les applications par défaut Android."
                )
            }
        } catch (_: Exception) {
            openSystemSetting(
                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                "Impossible d'ouvrir les applications par défaut Android."
            )
        }
    }

    fun startCall(number: String) {
        val target = number.trim()
        if (target.isBlank()) {
            onStatus("Saisis un numéro ou choisis un contact.")
            return
        }
        if (isDefaultDialer) {
            if (SenshinCallController.placeOutgoingCall(context, target)) {
                onStatus("Demande d'appel transmise à Android Telecom.")
            } else {
                onStatus("Android n'a pas accepté l'appel. Le numéro reste affiché : vérifie la SIM, le réseau et les autorisations.")
            }
            return
        }
        try {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", target, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            onStatus("Numéro transmis au téléphone Android. Appuie sur Appeler pour lancer la communication.")
        } catch (_: Exception) {
            onStatus("Le composeur Android n'a pas pu être ouvert.")
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070B13), SenshinPalette.background, Color(0xFF0C1726))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("SENSHIN IA · TÉLÉPHONE", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text("Téléphone", color = SenshinPalette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(42.dp).background(SenshinPalette.surface, CircleShape)
                        .border(1.dp, SenshinPalette.border, CircleShape).clickable(onClick = onOpenMessages),
                    contentAlignment = Alignment.Center
                ) { Text("▤", color = SenshinPalette.text, fontSize = 19.sp) }
                Box(
                    Modifier.size(42.dp).background(SenshinPalette.surface, CircleShape)
                        .border(1.dp, SenshinPalette.border, CircleShape)
                        .clickable {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_INSERT)
                                        .setType("vnd.android.cursor.dir/contact")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                                onStatus("Impossible d'ouvrir la création de contact.")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text("+", color = SenshinPalette.text, fontSize = 23.sp) }
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (isDefaultDialer) Color(0xFF102B29) else Color(0xFF241A25)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isDefaultDialer) SenshinPalette.success.copy(alpha = 0.5f) else SenshinPalette.accent.copy(alpha = 0.5f)
            )
        ) {
            Row(
                Modifier.fillMaxWidth().padding(13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(36.dp).background(if (isDefaultDialer) Color(0xFF1F5C4B) else Color(0xFF5C2939), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isDefaultDialer) "✓" else "☎", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (isDefaultDialer) "Composeur Senshinia actif" else "Composeur Android actuel",
                        color = SenshinPalette.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isDefaultDialer)
                            "Senshin IA reçoit les appels gérés par Telecom."
                        else
                            "Senshin IA n'est pas encore l'application Téléphone par défaut.",
                        color = SenshinPalette.muted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
                Button(
                    onClick = {
                        if (isDefaultDialer) {
                            openSystemSetting(
                                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                                "Impossible d'ouvrir la gestion des applications par défaut."
                            )
                        } else requestDefaultDialer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(if (isDefaultDialer) "Gérer" else "Définir", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(Color(0xFF0D1521), RoundedCornerShape(16.dp))
                .border(1.dp, SenshinPalette.border.copy(alpha = 0.8f), RoundedCornerShape(16.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PhoneHomeSection.values().forEach { item ->
                val selected = section == item
                Box(
                    Modifier.weight(1f)
                        .background(if (selected) Color(0xFF263448) else Color.Transparent, RoundedCornerShape(11.dp))
                        .clickable { section = item }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.symbol, color = if (selected) SenshinPalette.accentSoft else SenshinPalette.muted, fontSize = 15.sp)
                        Text(item.title, color = if (selected) SenshinPalette.text else SenshinPalette.muted, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }

        when (section) {
            PhoneHomeSection.RECENTS -> {
                SenshinRecentCallsPage(context = context, onDial = { number -> startCall(number) }, refreshToken = roleRefreshToken)
            }
            PhoneHomeSection.CONTACTS -> {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Rechercher un contact ou un numéro", color = SenshinPalette.muted) },
                    shape = RoundedCornerShape(15.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SenshinPalette.accent,
                        unfocusedBorderColor = SenshinPalette.border,
                        focusedTextColor = SenshinPalette.text,
                        unfocusedTextColor = SenshinPalette.text,
                        cursorColor = SenshinPalette.accent
                    )
                )
                val visible = contacts.filter { it.name.contains(search, true) || it.phone.contains(search) }
                if (visible.isEmpty()) {
                    SenshinPhoneEmptyState("Aucun contact trouvé", "Autorise l'accès aux contacts dans Senshin IA ou modifie ta recherche.")
                } else {
                    visible.take(100).forEach { contact ->
                        SenshinContactCard(
                            contact,
                            favoriteNumbers.contains(contact.phone),
                            { setFavorite(contact.phone) },
                            { startCall(contact.phone) }
                        )
                    }
                }
            }
            PhoneHomeSection.FAVORITES -> {
                val favorites = contacts.filter { it.phone in favoriteNumbers }
                Text("NUMÉROS FAVORIS", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                if (favorites.isEmpty()) {
                    SenshinPhoneEmptyState(
                        "Tes favoris apparaîtront ici",
                        "Ouvre Contacts, puis touche l'étoile à côté d'un numéro pour l'ajouter."
                    )
                } else {
                    favorites.forEach { contact ->
                        SenshinContactCard(contact, true, { setFavorite(contact.phone) }, { startCall(contact.phone) })
                    }
                }
                Button(
                    onClick = { startCall("112") },
                    modifier = Modifier.fillMaxWidth().height(49.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB52D45)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("☎  Appel d'urgence · 112", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = { section = PhoneHomeSection.KEYPAD },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("⌨  Composer un numéro", color = Color.White, fontWeight = FontWeight.Bold) }
                Text(
                    "Les appels récents et les appels manqués sont accessibles dans l'onglet Récents.",
                    color = SenshinPalette.muted,
                    fontSize = 10.sp
                )
            }
            PhoneHomeSection.KEYPAD -> {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border)
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color(0xFF172437), Color(0xFF0F1927))))
                            .padding(horizontal = 18.dp, vertical = 17.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("NOUVEL APPEL", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                        Text(
                            dialedNumber.ifBlank { "Saisir un numéro" },
                            color = if (dialedNumber.isBlank()) SenshinPalette.muted else SenshinPalette.text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
                        )
                        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")
                        keys.chunked(3).forEach { rowKeys ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                                rowKeys.forEach { key ->
                                    Box(
                                        Modifier.weight(1f).height(56.dp)
                                            .background(Color(0xFF202E40), CircleShape)
                                            .border(1.dp, Color(0xFF3A4B61).copy(alpha = 0.65f), CircleShape)
                                            .clickable { dialedNumber += key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(key, color = SenshinPalette.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { dialedNumber = if (dialedNumber.isEmpty()) "+" else "$dialedNumber+" }) {
                            Text("+  Ajouter l'indicatif international", color = SenshinPalette.accentSoft, fontSize = 11.sp)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { dialedNumber = dialedNumber.dropLast(1) },
                                modifier = Modifier.size(49.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263448)),
                                shape = CircleShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) { Text("⌫", color = SenshinPalette.text, fontSize = 19.sp) }
                            Button(
                                onClick = { startCall(dialedNumber) },
                                modifier = Modifier.weight(1f).height(55.dp),
                                enabled = dialedNumber.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SenshinPalette.accent,
                                    disabledContainerColor = Color(0xFF45313B)
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ) { Text("☎  Appeler", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { dialedNumber = "" },
                                modifier = Modifier.size(49.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263448)),
                                shape = CircleShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) { Text("C", color = SenshinPalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Text(
                    if (isDefaultDialer)
                        "Appels transmis directement à Android Telecom. Le réseau, la SIM et les services d'urgence restent gérés par Android et l'opérateur."
                    else
                        "Pour appeler, Senshinia transmet le numéro à ton application Téléphone actuelle.",
                    color = SenshinPalette.muted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            PhoneHomeSection.SETTINGS -> {
                Text("RÉGLAGES TÉLÉPHONIQUES", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                PhoneOptionCard(
                    "Application Téléphone par défaut",
                    if (isDefaultDialer) "Senshin IA est sélectionnée." else "Choisir Senshin IA dans le dialogue système Android.",
                    "Définir",
                    onClick = { requestDefaultDialer() }
                )
                PhoneOptionCard(
                    "Paramètres d'appel opérateur",
                    "Renvoi, double appel, messagerie et options disponibles selon la SIM et l'opérateur.",
                    "Ouvrir",
                    onClick = {
                        openSystemSetting("android.settings.CALL_SETTINGS", "Les paramètres d'appel ne sont pas disponibles sur cette version Android.")
                    }
                )
                PhoneOptionCard(
                    "SIM et réseau mobile",
                    "Gestion des cartes SIM, du réseau et de la SIM utilisée pour appeler.",
                    "Ouvrir",
                    onClick = {
                        openSystemSetting(Settings.ACTION_WIRELESS_SETTINGS, "Impossible d'ouvrir les paramètres réseau.")
                    }
                )
                PhoneOptionCard(
                    "Applications par défaut",
                    "Permet de revenir à ton ancien téléphone à tout moment.",
                    "Gérer",
                    onClick = {
                        openSystemSetting(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "Impossible d'ouvrir les applications par défaut.")
                    }
                )
                PhoneOptionCard(
                    "Messages",
                    "Ouvrir ton application SMS habituelle. Senshinia ne la remplace pas.",
                    "Ouvrir",
                    onClick = onOpenMessages
                )
                Text(
                    "Certaines fonctions (Wi-Fi Calling, renvoi, double appel, messagerie vocale visuelle, enregistrement) dépendent de l'opérateur ou du firmware. Senshinia ouvre leurs réglages système lorsqu'ils existent ; elle ne simule pas leur disponibilité.",
                    color = SenshinPalette.muted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun PhoneOptionCard(
    title: String,
    description: String,
    action: String,
    onClick: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(description, color = SenshinPalette.muted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            Text(action, color = SenshinPalette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SenshinPhoneEmptyState(title: String, subtitle: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border)
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = SenshinPalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = SenshinPalette.muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun SenshinContactCard(
    contact: SenshinContactRow,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onCall: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 7.dp),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border.copy(alpha = 0.7f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                Modifier.size(43.dp).background(Brush.linearGradient(listOf(Color(0xFF31445C), Color(0xFF1D2A3B))), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(contact.name.take(1).uppercase(), color = SenshinPalette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(contact.name, color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(contact.phone, color = SenshinPalette.muted, fontSize = 11.sp)
            }
            Box(Modifier.size(37.dp).background(Color(0xFF202E40), CircleShape).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                Text(if (favorite) "★" else "☆", color = SenshinPalette.accentSoft, fontSize = 19.sp)
            }
            Box(Modifier.size(39.dp).background(Color(0xFF1B3B35), CircleShape).clickable(onClick = onCall), contentAlignment = Alignment.Center) {
                Text("☎", color = SenshinPalette.success, fontSize = 18.sp)
            }
        }
    }
}

@Composable
internal fun SenshinActivityHub(
    roundsActive: Boolean,
    nextRoundTarget: Long,
    notesCount: Int,
    taskCount: Int,
    onOpenCalendar: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenRounds: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenRecordings: () -> Unit,
    onOpenTasks: () -> Unit
) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070B13), SenshinPalette.background, Color(0xFF0C1726))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ESPACE PERSONNEL", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Text("Activité", color = SenshinPalette.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Retrouve tes outils et ton organisation.", color = SenshinPalette.muted, fontSize = 12.sp)
        }
        Card(
            Modifier.fillMaxWidth().clickable(onClick = onOpenRounds),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF34445A))
        ) {
            Row(
                Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1A2B3F), Color(0xFF121D2C))))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(Modifier.size(46.dp).background(Color(0xFF293C50), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                    Text("⬡", color = Color(0xFF9FC7E8), fontSize = 25.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PLANNING DE RONDES", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(
                        when {
                            roundsActive && nextRoundTarget > 0L -> "Prochaine ronde · ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(java.util.Date(nextRoundTarget))}"
                            roundsActive -> "Planning actuellement actif"
                            else -> "Consulter et organiser les rondes"
                        },
                        color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
                Box(Modifier.size(8.dp).background(if (roundsActive) SenshinPalette.success else SenshinPalette.muted, CircleShape))
            }
        }
        Text("ORGANISATION", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        SenshinActivityRow("Agenda", "Événements et rendez-vous", "▦", onOpenCalendar)
        SenshinActivityRow("Rappels", "Rappels personnels et alertes", "◷", onOpenReminders)
        SenshinActivityRow("Tâches", "$taskCount tâche(s) enregistrée(s)", "✓", onOpenTasks)
        Text("OUTILS DE SERVICE", color = SenshinPalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        SenshinActivityRow("Notes de service", "$notesCount observation(s) enregistrée(s)", "▤", onOpenNotes)
        SenshinActivityRow("Enregistrements", "Audio et transcriptions", "◖", onOpenRecordings)
    }
}

@Composable
private fun SenshinActivityRow(title: String, subtitle: String, symbol: String, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border.copy(alpha = 0.65f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                Modifier.size(43.dp).background(Color(0xFF223449), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text(symbol, color = Color(0xFFD8E5F4), fontSize = 21.sp, fontWeight = FontWeight.Medium) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = SenshinPalette.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(subtitle, color = SenshinPalette.muted, fontSize = 10.sp)
            }
            Text("›", color = SenshinPalette.accentSoft, fontSize = 23.sp)
        }
    }
}

internal data class SenshinTaskRow(val id: Long, val label: String, val completed: Boolean)

@Composable
internal fun SenshinTasksPage(
    tasks: List<SenshinTaskRow>,
    onAdd: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(SenshinPalette.background).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tâches", color = SenshinPalette.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Ta liste personnelle, conservée localement.", color = SenshinPalette.muted, fontSize = 13.sp)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Ajouter une tâche…") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SenshinPalette.accent,
                unfocusedBorderColor = SenshinPalette.border,
                focusedTextColor = SenshinPalette.text,
                unfocusedTextColor = SenshinPalette.text,
                cursorColor = SenshinPalette.accent
            )
        )
        Button(
            onClick = {
                val text = draft.trim()
                if (text.isNotBlank()) {
                    onAdd(text)
                    draft = ""
                }
            },
            enabled = draft.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Ajouter à ma liste", fontWeight = FontWeight.Bold) }
        val pending = tasks.filterNot { it.completed }
        val completed = tasks.filter { it.completed }
        Text("À faire · ${pending.size}", color = SenshinPalette.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (pending.isEmpty()) Text("Aucune tâche en attente.", color = SenshinPalette.muted, fontSize = 13.sp)
        pending.forEach { task -> SenshinTaskItem(task, onToggle, onDelete) }
        if (completed.isNotEmpty()) {
            Text("Terminées · ${completed.size}", color = SenshinPalette.muted, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            completed.forEach { task -> SenshinTaskItem(task, onToggle, onDelete) }
        }
    }
}

@Composable
private fun SenshinTaskItem(task: SenshinTaskRow, onToggle: (Long) -> Unit, onDelete: (Long) -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.card),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (task.completed) "✓" else "○",
                color = if (task.completed) SenshinPalette.success else SenshinPalette.accentSoft,
                fontSize = 22.sp,
                modifier = Modifier.clickable { onToggle(task.id) }.padding(6.dp)
            )
            Text(
                task.label,
                color = if (task.completed) SenshinPalette.muted else SenshinPalette.text,
                modifier = Modifier.weight(1f).clickable { onToggle(task.id) },
                fontSize = 14.sp
            )
            TextButton(onClick = { onDelete(task.id) }) {
                Text("×", color = SenshinPalette.muted, fontSize = 20.sp)
            }
        }
    }
}


@Composable
internal fun SenshinAssistantPage(
    messages: List<Pair<Boolean, String>>,
    status: String,
    listening: Boolean,
    starting: Boolean,
    wakeWordActive: Boolean,
    microphoneMuted: Boolean,
    speaking: Boolean,
    onSendMessage: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var showConversation by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF080B14), SenshinPalette.background, Color(0xFF0D1726))
                )
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Assistant", color = SenshinPalette.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Conversation vocale et écrite", color = SenshinPalette.muted, fontSize = 12.sp)
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
            shape = RoundedCornerShape(15.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border.copy(alpha = 0.75f))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier.size(8.dp).background(
                        if (listening) SenshinPalette.accent else SenshinPalette.success,
                        CircleShape
                    )
                )
                Text(
                    status.ifBlank {
                        if (listening) "Micro actif — parle maintenant" else "Senshinia est prête"
                    },
                    Modifier.weight(1f),
                    color = SenshinPalette.muted,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (speaking) {
                    Text("Parle", color = SenshinPalette.accentSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().weight(if (showConversation) 0.46f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(if (showConversation) 142.dp else 178.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF47202F), Color(0xFF1A1D2B), Color(0xFF101725))
                        ),
                        CircleShape
                    )
                    .border(1.dp, SenshinPalette.accent.copy(alpha = 0.48f), CircleShape)
                    .clickable(onClick = onToggleVoice),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxSize(0.88f)
                        .border(1.dp, Color(0xFF713044).copy(alpha = 0.72f), CircleShape)
                )
                SenshinEyeOrb(Modifier.size(if (showConversation) 112.dp else 145.dp))
            }

            Spacer(Modifier.height(13.dp))
            Text(
                when {
                    starting -> "ACTIVATION DU MICRO…"
                    listening -> "MICRO ACTIF — TOUCHE POUR COUPER"
                    microphoneMuted -> "MICRO DÉSACTIVÉ — TOUCHE POUR ACTIVER"
                    wakeWordActive -> "VEILLE ACTIVE — TOUCHE POUR PARLER"
                    else -> "TOUCHE L’ŒIL POUR PARLER"
                },
                color = if (listening) SenshinPalette.success else SenshinPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showConversation = !showConversation },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SenshinPalette.text)
            ) {
                Text(
                    if (showConversation) "Masquer la conversation" else "Afficher la conversation",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (showConversation) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                messages.forEach { (fromUser, message) ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            Modifier.fillMaxWidth(0.88f),
                            colors = CardDefaults.cardColors(
                                containerColor = if (fromUser) Color(0xFF48202D) else SenshinPalette.card
                            ),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (fromUser) 16.dp else 5.dp,
                                bottomEnd = if (fromUser) 5.dp else 16.dp
                            )
                        ) {
                            Text(
                                message,
                                Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                color = SenshinPalette.text,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Écrire à Senshinia…", color = SenshinPalette.muted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SenshinPalette.accent,
                        unfocusedBorderColor = SenshinPalette.border,
                        focusedTextColor = SenshinPalette.text,
                        unfocusedTextColor = SenshinPalette.text,
                        cursorColor = SenshinPalette.accent
                    )
                )
                Button(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotBlank()) {
                            onSendMessage(text)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.size(49.dp),
                    shape = CircleShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SenshinPalette.accent,
                        contentColor = Color.White
                    )
                ) {
                    Text("➤", fontSize = 18.sp)
                }
            }
        }

        if (speaking) {
            OutlinedButton(onClick = onStopSpeaking, modifier = Modifier.fillMaxWidth()) {
                Text("Arrêter la réponse vocale", color = SenshinPalette.text)
            }
        }
    }
}

private data class SenshinRecentCallRow(
    val id: Long,
    val number: String,
    val cachedName: String,
    val date: Long,
    val durationSeconds: Long,
    val type: Int
)

private fun loadSenshinRecentCalls(context: Context, limit: Int = 60): List<SenshinRecentCallRow> {
    if (
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALL_LOG
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) return emptyList()

    val result = mutableListOf<SenshinRecentCallRow>()
    val projection = arrayOf(
        CallLog.Calls._ID,
        CallLog.Calls.NUMBER,
        CallLog.Calls.CACHED_NAME,
        CallLog.Calls.DATE,
        CallLog.Calls.DURATION,
        CallLog.Calls.TYPE
    )
    try {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val dateIndex = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durationIndex = cursor.getColumnIndex(CallLog.Calls.DURATION)
            val typeIndex = cursor.getColumnIndex(CallLog.Calls.TYPE)
            while (cursor.moveToNext() && result.size < limit) {
                result += SenshinRecentCallRow(
                    id = if (idIndex >= 0) cursor.getLong(idIndex) else result.size.toLong(),
                    number = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty() else "",
                    cachedName = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else "",
                    date = if (dateIndex >= 0) cursor.getLong(dateIndex) else 0L,
                    durationSeconds = if (durationIndex >= 0) cursor.getLong(durationIndex) else 0L,
                    type = if (typeIndex >= 0) cursor.getInt(typeIndex) else 0
                )
            }
        }
    } catch (error: SecurityException) {
        android.util.Log.w("SenshinCallLog", "Lecture du journal d'appels refusée.", error)
    } catch (error: Exception) {
        android.util.Log.e("SenshinCallLog", "Impossible de lire l'historique d'appels.", error)
    }
    return result
}

@Composable
private fun SenshinRecentCallsPage(
    context: Context,
    onDial: (String) -> Unit,
    refreshToken: Int = 0
) {
    var refresh by remember { mutableStateOf(0) }
    var calls by remember { mutableStateOf<List<SenshinRecentCallRow>>(emptyList()) }
    var selectedFilter by remember { mutableStateOf("Tout") }
    var search by remember { mutableStateOf("") }
    val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.READ_CALL_LOG
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) {
        refresh++
    }

    androidx.compose.runtime.LaunchedEffect(refresh, hasPermission, refreshToken) {
        calls = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadSenshinRecentCalls(context)
        }
    }

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Historique des appels", color = SenshinPalette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { refresh++ }, enabled = hasPermission) {
                Text("Actualiser", color = SenshinPalette.accentSoft, fontSize = 10.sp)
            }
        }
        if (!hasPermission) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SenshinPalette.border)
            ) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Autorisation nécessaire", color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Autorise l'accès au journal des appels pour afficher les appels entrants, sortants et manqués.",
                        color = SenshinPalette.muted,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = { permissionLauncher.launch(android.Manifest.permission.READ_CALL_LOG) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Autoriser l'historique", color = Color.White) }
                }
            }
        } else {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Rechercher un nom ou un numéro", color = SenshinPalette.muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SenshinPalette.accent,
                    unfocusedBorderColor = SenshinPalette.border,
                    focusedTextColor = SenshinPalette.text,
                    unfocusedTextColor = SenshinPalette.text,
                    cursorColor = SenshinPalette.accent
                )
            )
            val filters = listOf("Tout", "Manqués", "Entrants", "Sortants", "Refusés", "Bloqués")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                filters.forEach { option ->
                    val selected = selectedFilter == option
                    TextButton(
                        onClick = { selectedFilter = option },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            option,
                            color = if (selected) SenshinPalette.accentSoft else SenshinPalette.muted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            val visibleCalls = calls.filter { call ->
                val typeMatches = when (selectedFilter) {
                    "Manqués" -> call.type == CallLog.Calls.MISSED_TYPE
                    "Entrants" -> call.type == CallLog.Calls.INCOMING_TYPE
                    "Sortants" -> call.type == CallLog.Calls.OUTGOING_TYPE
                    "Refusés" -> call.type == CallLog.Calls.REJECTED_TYPE
                    "Bloqués" -> call.type == CallLog.Calls.BLOCKED_TYPE
                    else -> true
                }
                val searchMatches = search.isBlank() ||
                    call.cachedName.contains(search.trim(), ignoreCase = true) ||
                    call.number.contains(search.trim(), ignoreCase = true)
                typeMatches && searchMatches
            }

            if (visibleCalls.isEmpty()) {
                Text(
                    if (calls.isEmpty()) "Aucun appel récent à afficher."
                    else "Aucun appel ne correspond à ce filtre ou à cette recherche.",
                    color = SenshinPalette.muted,
                    fontSize = 12.sp
                )
            } else {
                visibleCalls.forEach { call ->
                    val typeLabel = when (call.type) {
                        CallLog.Calls.INCOMING_TYPE -> "Entrant"
                        CallLog.Calls.OUTGOING_TYPE -> "Sortant"
                        CallLog.Calls.MISSED_TYPE -> "Manqué"
                        CallLog.Calls.REJECTED_TYPE -> "Refusé"
                        CallLog.Calls.BLOCKED_TYPE -> "Bloqué"
                        else -> "Appel"
                    }
                    val title = call.cachedName.ifBlank { call.number.ifBlank { "Numéro privé" } }
                    val dateText = java.text.SimpleDateFormat("dd/MM · HH:mm", java.util.Locale.FRANCE)
                        .format(java.util.Date(call.date))
                    val durationText = if (call.durationSeconds > 0) {
                        val mins = call.durationSeconds / 60
                        val secs = call.durationSeconds % 60
                        if (mins > 0) mins.toString() + " min " + secs.toString() + "s" else secs.toString() + "s"
                    } else "—"
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SenshinPalette.card),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (call.type == CallLog.Calls.MISSED_TYPE) SenshinPalette.accent.copy(alpha = 0.55f) else SenshinPalette.border
                        )
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(title, color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$typeLabel · $dateText · $durationText", color = SenshinPalette.muted, fontSize = 9.sp)
                            }
                            if (call.number.isNotBlank()) {
                                TextButton(onClick = { onDial(call.number) }) {
                                    Text("Rappeler", color = SenshinPalette.accentSoft, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
