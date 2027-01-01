package fr.senshin.ia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val SenshinBg = Color(0xFF070A11)
private val SenshinSurface = Color(0xFF111A27)
private val SenshinSurfaceRaised = Color(0xFF172334)
private val SenshinRed = Color(0xFFFF4058)
private val SenshinText = Color(0xFFF4F6FA)
private val SenshinMuted = Color(0xFF9AA8BA)
private val SenshinGreen = Color(0xFF48D6A0)

internal data class SenshiniaChatItem(val fromUser: Boolean, val text: String)
internal data class SenshiniaContactItem(val id: Long, val name: String, val phone: String)
internal data class SenshiniaTaskItem(val id: Long, val label: String, val completed: Boolean)

@Composable
internal fun SenshiniaBottomNavigation(
    selected: String,
    onSelect: (String) -> Unit
) {
    val items = listOf(
        Triple("HOME", "⌂", "Accueil"),
        Triple("ASSISTANT", "◉", "Assistant"),
        Triple("PHONE", "☎", "Téléphone"),
        Triple("ACTIVITY", "▤", "Activité"),
        Triple("SETTINGS", "⚙", "Réglages")
    )
    NavigationBar(
        containerColor = Color(0xFF0C121C),
        contentColor = SenshinText,
        tonalElevation = 0.dp
    ) {
        items.forEach { (key, symbol, label) ->
            NavigationBarItem(
                selected = selected == key,
                onClick = { onSelect(key) },
                icon = {
                    Text(
                        symbol,
                        color = if (selected == key) SenshinRed else SenshinMuted,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                label = {
                    Text(
                        label,
                        fontSize = 10.sp,
                        color = if (selected == key) SenshinText else SenshinMuted,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SenshinRed,
                    selectedTextColor = SenshinText,
                    indicatorColor = Color(0xFF2A1822),
                    unselectedIconColor = SenshinMuted,
                    unselectedTextColor = SenshinMuted
                )
            )
        }
    }
}

@Composable
internal fun SenshiniaHomeScreen(
    status: String,
    wakeWordEnabled: Boolean,
    listening: Boolean,
    voiceSessionActive: Boolean,
    microphoneDisabled: Boolean,
    assistantReply: String,
    onListen: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenEmergency: () -> Unit,
    onStopSpeaking: () -> Unit,
    assistantSpeaking: Boolean
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SenshinBg, Color(0xFF0C1420), SenshinBg)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SENSHIN", color = SenshinText, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("IA", color = SenshinRed, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(SenshinGreen, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text("Assistant personnel", color = SenshinMuted, fontSize = 11.sp)
                }
            }
            Surface(color = SenshinSurfaceRaised, shape = CircleShape, border = BorderStroke(1.dp, Color(0xFF33445A))) {
                Text("♧", Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = SenshinText, fontSize = 18.sp)
            }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SenshiniaEyeOrb(Modifier.size(188.dp))
            Text(
                when {
                    listening -> "MICRO ACTIF — PARLE MAINTENANT"
                    voiceSessionActive -> "OUVERTURE DU MICRO…"
                    microphoneDisabled -> "MICRO DÉSACTIVÉ"
                    wakeWordEnabled -> "VEILLE ACTIVE — DIS « SENSHIN »"
                    else -> "PRÊTE À ÉCOUTER"
                },
                color = SenshinText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.15.sp
            )
            Text(
                when {
                    microphoneDisabled -> "Réactive le microphone pour parler à Senshinia."
                    wakeWordEnabled -> "Ou double-appuie sur le bouton de tes écouteurs."
                    else -> "Touche l'œil pour commencer une conversation."
                },
                color = SenshinMuted,
                fontSize = 12.sp
            )
            Button(
                onClick = onListen,
                modifier = Modifier.fillMaxWidth(0.82f).height(48.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SenshinSurfaceRaised, contentColor = SenshinText),
                border = BorderStroke(1.dp, Color(0xFF3B4B60))
            ) {
                Text(if (listening || voiceSessionActive) "Arrêter l'écoute" else "Microphone  ·  Parler", fontWeight = FontWeight.SemiBold)
            }
        }

        SenshiniaInfoCard(
            title = "SENSHINIA",
            subtitle = "Réponse",
            text = assistantReply.ifBlank { "Je suis prête. Dis-moi ce dont tu as besoin." },
            accent = SenshinRed
        )
        SenshiniaInfoCard(
            title = "ÉTAT DU SYSTÈME",
            subtitle = "Diagnostic en direct",
            text = status.ifBlank { "Aucun nouvel état signalé." },
            accent = SenshinMuted
        )

        Text("ACCÈS RAPIDE", color = SenshinMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SenshiniaQuickAction("☎", "Appeler", Modifier.weight(1f), onOpenPhone)
            SenshiniaQuickAction("▣", "Messages", Modifier.weight(1f), onOpenMessages)
            SenshiniaQuickAction("▦", "Agenda", Modifier.weight(1f), onOpenCalendar)
            SenshiniaQuickAction("♫", "Musique", Modifier.weight(1f), onOpenMusic)
        }
        Card(
            Modifier.fillMaxWidth().clickable(onClick = onOpenEmergency),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF21131C)),
            border = BorderStroke(1.dp, Color(0xFF713044))
        ) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⛨", color = SenshinRed, fontSize = 27.sp)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Urgence & SOS", color = SenshinText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Contacts, sécurité, appel et message d'urgence", color = SenshinMuted, fontSize = 11.sp)
                }
                Text("›", color = SenshinRed, fontSize = 25.sp)
            }
        }
        OutlinedButton(onClick = onOpenActivity, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("Voir mon activité", color = SenshinText)
        }
        if (assistantSpeaking) {
            OutlinedButton(onClick = onStopSpeaking, modifier = Modifier.fillMaxWidth()) {
                Text("Arrêter la réponse vocale", color = SenshinText)
            }
        }
    }
}

@Composable
private fun SenshiniaEyeOrb(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.46f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF351522), Color(0xFF171522), Color(0xFF09101A)),
                center,
                radius
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            color = SenshinRed.copy(alpha = 0.75f),
            radius = radius * 0.94f,
            center = center,
            style = Stroke(width = size.minDimension * 0.012f)
        )
        drawCircle(
            color = Color(0xFF7E3447).copy(alpha = 0.7f),
            radius = radius * 0.80f,
            center = center,
            style = Stroke(width = size.minDimension * 0.006f)
        )
        val eye = Path().apply {
            moveTo(size.width * 0.16f, center.y)
            cubicTo(size.width * 0.34f, size.height * 0.31f, size.width * 0.66f, size.height * 0.31f, size.width * 0.84f, center.y)
            cubicTo(size.width * 0.66f, size.height * 0.69f, size.width * 0.34f, size.height * 0.69f, size.width * 0.16f, center.y)
            close()
        }
        drawPath(eye, brush = Brush.linearGradient(listOf(Color(0xFFFF9AAA), SenshinRed, Color(0xFF8F1D38))))
        drawCircle(Color(0xFF070A11), radius * 0.30f, center)
        drawCircle(brush = Brush.radialGradient(listOf(Color(0xFFFFB4C0), SenshinRed, Color(0xFF941A36)), center, radius * 0.25f), radius * 0.25f, center)
        drawCircle(Color(0xFF05070C), radius * 0.12f, center)
        drawCircle(Color.White.copy(alpha = 0.95f), radius * 0.04f, androidx.compose.ui.geometry.Offset(center.x - radius * 0.075f, center.y - radius * 0.07f))
    }
}

@Composable
private fun SenshiniaInfoCard(title: String, subtitle: String, text: String, accent: Color) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SenshinSurface),
        border = BorderStroke(1.dp, Color(0xFF243247))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text(subtitle, color = SenshinMuted, fontSize = 10.sp)
            }
            Text(text, color = SenshinText, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SenshiniaQuickAction(symbol: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SenshinSurfaceRaised),
        border = BorderStroke(1.dp, Color(0xFF2B3B50))
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(symbol, color = SenshinText, fontSize = 22.sp)
            Text(label, color = SenshinText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
internal fun SenshiniaAssistantScreen(
    messages: List<SenshiniaChatItem>,
    status: String,
    listening: Boolean,
    speaking: Boolean,
    onSend: (String) -> Unit,
    onToggleMicrophone: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    Column(
        Modifier.fillMaxSize().background(SenshinBg).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SenshiniaScreenHeader("Assistant", "Conversation vocale et écrite")
        Surface(color = SenshinSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFF2A3A4E))) {
            Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(if (listening) SenshinRed else SenshinGreen, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(status.ifBlank { if (listening) "Micro actif — parle maintenant" else "Assistant disponible" }, color = SenshinMuted, fontSize = 11.sp, maxLines = 2)
                Spacer(Modifier.weight(1f))
                if (speaking) Text("Parle", color = SenshinRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages) { message ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        color = if (message.fromUser) Color(0xFF4A1E2A) else SenshinSurfaceRaised,
                        shape = RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp,
                            bottomStart = if (message.fromUser) 16.dp else 5.dp,
                            bottomEnd = if (message.fromUser) 5.dp else 16.dp
                        ),
                        border = BorderStroke(1.dp, if (message.fromUser) Color(0xFF8C3349) else Color(0xFF2D3D51))
                    ) {
                        Text(message.text, Modifier.widthIn(max = 300.dp).padding(horizontal = 13.dp, vertical = 10.dp), color = SenshinText, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = SenshinSurface, shape = RoundedCornerShape(25.dp), border = BorderStroke(1.dp, Color(0xFF34445A)), modifier = Modifier.weight(1f)) {
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Écrire à Senshinia…", color = SenshinMuted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = SenshinText,
                        unfocusedTextColor = SenshinText,
                        cursorColor = SenshinRed
                    )
                )
            }
            Button(
                onClick = onToggleMicrophone,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (listening) SenshinRed else SenshinSurfaceRaised, contentColor = SenshinText)
            ) { Text("◉", fontSize = 19.sp) }
            Button(
                onClick = {
                    val message = draft.trim()
                    if (message.isNotEmpty()) {
                        onSend(message)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SenshinRed, contentColor = Color.White, disabledContainerColor = Color(0xFF3C2630))
            ) { Text("➤", fontSize = 19.sp) }
        }
        if (speaking) {
            OutlinedButton(onClick = onStopSpeaking, modifier = Modifier.fillMaxWidth()) {
                Text("Arrêter la réponse vocale", color = SenshinText)
            }
        }
    }
}

@Composable
internal fun SenshiniaPhoneScreen(
    contacts: List<SenshiniaContactItem>,
    onCallNumber: (String) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenCallHistory: () -> Unit
) {
    var selectedSection by remember { mutableStateOf("Clavier") }
    var number by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    val sections = listOf("Clavier", "Récents", "Contacts", "Messages")
    Column(
        Modifier.fillMaxSize().background(SenshinBg).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        SenshiniaScreenHeader("Téléphone", "Appels, contacts et messagerie")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            sections.forEach { section ->
                val selected = selectedSection == section
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                        selectedSection = section
                        if (section == "Messages") onOpenMessages()
                        if (section == "Contacts") onOpenContacts()
                        if (section == "Récents") onOpenCallHistory()
                    }.background(if (selected) Color(0xFF271722) else SenshinSurface).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(section, color = if (selected) SenshinRed else SenshinMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    if (selected) Box(Modifier.fillMaxWidth(0.55f).padding(top = 6.dp).height(2.dp).background(SenshinRed))
                }
            }
        }
        when (selectedSection) {
            "Clavier" -> {
                Surface(color = SenshinSurface, shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Color(0xFF2B3C51))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (number.isEmpty()) "Saisir un numéro" else number, Modifier.weight(1f), color = if (number.isEmpty()) SenshinMuted else SenshinText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                        Text("⌫", Modifier.clickable { number = number.dropLast(1) }.padding(5.dp), color = SenshinMuted, fontSize = 23.sp)
                    }
                }
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")
                for (row in 0..3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (column in 0..2) {
                            val key = keys[row * 3 + column]
                            Surface(
                                Modifier.weight(1f).height(60.dp).clickable { number += key },
                                color = SenshinSurfaceRaised,
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(1.dp, Color(0xFF2A3A4D))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, color = SenshinText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { if (number.isNotBlank()) onCallNumber(number) },
                        enabled = number.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SenshinRed, contentColor = Color.White)
                    ) { Text("☎", fontSize = 24.sp) }
                }
                Text("La ligne et la SIM restent gérées par Android.", Modifier.fillMaxWidth(), color = SenshinMuted, fontSize = 10.sp)
            }
            "Récents" -> {
                SenshiniaEmptyState("Historique des appels", "Le journal complet et les notifications d'appels manqués seront intégrés au service Télécom avant que Senshinia devienne ton téléphone principal.", "Ouvrir l'application Téléphone actuelle", onOpenCallHistory)
            }
            "Contacts" -> {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Rechercher un contact") },
                    singleLine = true
                )
                val filtered = contacts.filter { it.name.contains(search, true) || it.phone.contains(search, true) }
                if (filtered.isEmpty()) {
                    SenshiniaEmptyState("Aucun contact à afficher", "Autorise l'accès aux contacts Android ou ajoute un contact au répertoire.", "Ouvrir les contacts du téléphone", onOpenContacts)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(filtered) { contact ->
                            Surface(
                                Modifier.fillMaxWidth().clickable { if (contact.phone.isNotBlank()) onCallNumber(contact.phone) },
                                color = SenshinSurface,
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, Color(0xFF29394D))
                            ) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color(0xFF2B3547), shape = CircleShape, modifier = Modifier.size(39.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Text(contact.name.take(1).uppercase(), color = SenshinText, fontWeight = FontWeight.Bold) }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(contact.name, color = SenshinText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(contact.phone, color = SenshinMuted, fontSize = 11.sp)
                                    }
                                    Text("☎", color = SenshinRed, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
            "Messages" -> {
                SenshiniaEmptyState("Messages & SMS", "La boîte de réception, les notifications, l'envoi/réception SMS-MMS et la lecture vocale seront activés après l'intégration complète du rôle Android Messages. Aucun message n'est simulé ici.", "Ouvrir l'application Messages actuelle", onOpenMessages)
            }
        }
    }
}

@Composable
internal fun SenshiniaActivityScreen(
    tasks: List<SenshiniaTaskItem>,
    activeRounds: Boolean,
    nextRoundLabel: String,
    onOpenRounds: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenRecordings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onToggleTask: (Long) -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(SenshinBg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        SenshiniaScreenHeader("Activité", "Ton organisation et ton suivi")
        SenshiniaFeatureRow("▦", "Agenda", "Événements et rendez-vous", onOpenCalendar)
        SenshiniaFeatureRow("◷", "Rappels", "Rappels enregistrés sur le téléphone", onOpenCalendar)
        SenshiniaFeatureRow("⛨", "Rondes", if (activeRounds) nextRoundLabel else "Planning de ronde arrêté", onOpenRounds, activeRounds)
        SenshiniaFeatureRow("▤", "Notes de service", "Observations, recherche et export", onOpenNotes)
        SenshiniaFeatureRow("≋", "Enregistrements", "Audio, lecture et transcription", onOpenRecordings)
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(containerColor = SenshinSurface),
            border = BorderStroke(1.dp, Color(0xFF29394D))
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TÂCHES", color = SenshinText, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("${tasks.count { !it.completed }} en attente", color = SenshinMuted, fontSize = 10.sp)
                }
                if (tasks.isEmpty()) {
                    Text("Aucune tâche enregistrée.", color = SenshinMuted, fontSize = 12.sp)
                } else {
                    tasks.forEach { task ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onToggleTask(task.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (task.completed) "☑" else "□", color = if (task.completed) SenshinGreen else SenshinRed, fontSize = 20.sp)
                            Spacer(Modifier.width(9.dp))
                            Text(task.label, color = if (task.completed) SenshinMuted else SenshinText, fontSize = 12.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SenshiniaScreenHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = SenshinText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = SenshinMuted, fontSize = 11.sp)
    }
}

@Composable
private fun SenshiniaFeatureRow(symbol: String, title: String, subtitle: String, onClick: () -> Unit, active: Boolean = false) {
    Surface(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SenshinSurface,
        border = BorderStroke(1.dp, Color(0xFF29394D))
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(symbol, color = if (active) SenshinRed else SenshinText, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = SenshinText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = SenshinMuted, fontSize = 10.sp, maxLines = 2)
            }
            Text("›", color = SenshinMuted, fontSize = 22.sp)
        }
    }
}

@Composable
private fun SenshiniaEmptyState(title: String, message: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("◌", color = SenshinRed, fontSize = 38.sp)
        Text(title, color = SenshinText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(message, color = SenshinMuted, fontSize = 12.sp, lineHeight = 18.sp)
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
            Text(action, color = SenshinText)
        }
    }
}
