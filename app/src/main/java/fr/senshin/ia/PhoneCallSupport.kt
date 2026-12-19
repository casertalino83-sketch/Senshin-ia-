package fr.senshin.ia

import android.Manifest
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.Call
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.Locale

private val PhoneBackground = Color(0xFF101820)
private val PhonePanel = Color(0xFF1B2732)
private val PhoneMuted = Color(0xFF9EADB8)
private val PhoneGreen = Color(0xFF20B66A)
private val PhoneRed = Color(0xFFE44848)
private val PhoneBlue = Color(0xFF69A9F5)

internal object SenshinCallUi {
    var currentCall: Call? by mutableStateOf(null)
    var callState: Int by mutableStateOf(Call.STATE_DISCONNECTED)
    var callerLabel: String by mutableStateOf("Appel")
    var callerNumber: String by mutableStateOf("")
    var connectedAt: Long by mutableLongStateOf(0L)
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
        } catch (error: Exception) {
            android.util.Log.e("SenshinPhone", "Impossible d'ouvrir l'interface d'appel Senshin.", error)
        }
    }

    override fun onCallRemoved(call: Call) {
        if (dtmfCall === call) stopCurrentDtmfTone()
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (SenshinCallUi.currentCall === call) {
            SenshinCallUi.currentCall = null
            SenshinCallUi.callState = Call.STATE_DISCONNECTED
            SenshinCallUi.callerLabel = "Appel terminé"
            SenshinCallUi.callerNumber = ""
            SenshinCallUi.connectedAt = 0L
            SenshinCallUi.muted = false
            SenshinCallUi.speaker = false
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

    fun toggleHold() {
        val call = SenshinCallUi.currentCall ?: return
        try {
            if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
        } catch (error: Exception) {
            android.util.Log.w("SenshinPhone", "Mise en attente indisponible.", error)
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
                var contactsPermissionGranted by remember {
                    mutableStateOf(ContextCompat.checkSelfPermission(this@SenshinDialerActivity, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
                }
                var phoneContacts by remember { mutableStateOf(emptyList<DialerPhoneContact>()) }
                var contactSearch by remember { mutableStateOf("") }
                val roleManager = if (Build.VERSION.SDK_INT >= 29) getSystemService(RoleManager::class.java) else null
                var isDefaultDialer by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true) }
                val dialerRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                    isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
                }
                val contactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    contactsPermissionGranted = granted
                    phoneContacts = if (granted) loadDialerPhoneContacts(this@SenshinDialerActivity) else emptyList()
                }
                val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    if (granted && callWhenPermissionGranted) {
                        callWhenPermissionGranted = false
                        placeCall(number)
                    } else if (!granted) {
                        callWhenPermissionGranted = false
                    }
                }
                LaunchedEffect(contactsPermissionGranted) {
                    phoneContacts = if (contactsPermissionGranted) loadDialerPhoneContacts(this@SenshinDialerActivity) else emptyList()
                }
                LaunchedEffect(number, phoneContacts) {
                    val digits = number.filter(Char::isDigit).takeLast(10)
                    matchedName = phoneContacts.firstOrNull {
                        it.number.filter(Char::isDigit).takeLast(10) == digits && digits.length >= 6
                    }?.name ?: lookupContactName(this@SenshinDialerActivity, number).orEmpty()
                }
                val filteredContacts = remember(phoneContacts, contactSearch) {
                    val query = contactSearch.trim()
                    if (query.isBlank()) phoneContacts else phoneContacts.filter {
                        it.name.contains(query, ignoreCase = true) || it.number.contains(query)
                    }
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
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PhonePanel),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Contacts", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.weight(1f))
                                    if (!contactsPermissionGranted) {
                                        OutlinedButton(onClick = {
                                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }) { Text("Autoriser") }
                                    } else {
                                        Text("${phoneContacts.size}", color = PhoneMuted, fontSize = 12.sp)
                                    }
                                }
                                if (contactsPermissionGranted) {
                                    OutlinedTextField(
                                        value = contactSearch,
                                        onValueChange = { contactSearch = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Rechercher par nom ou numéro") },
                                        singleLine = true
                                    )
                                    if (filteredContacts.isEmpty()) {
                                        Text("Aucun contact trouvé.", color = PhoneMuted, fontSize = 13.sp)
                                    } else {
                                        filteredContacts.take(35).forEach { contact ->
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(contact.name, color = Color.White, fontWeight = FontWeight.Medium)
                                                    Text(contact.number, color = PhoneMuted, fontSize = 12.sp)
                                                }
                                                Button(
                                                    onClick = { number = contact.number; contactSearch = "" },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen, contentColor = Color.White),
                                                    shape = RoundedCornerShape(18.dp)
                                                ) { Text("Choisir") }
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        "Autorise le répertoire pour afficher les noms et retrouver les contacts pendant les appels.",
                                        color = PhoneMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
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
                    if (state == Call.STATE_ACTIVE && SenshinCallUi.connectedAt > 0L) {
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
                        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SENSHIN • TÉLÉPHONE", color = PhoneGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Spacer(Modifier.height(26.dp))
                            Box(
                                Modifier.size(112.dp).background(PhonePanel, CircleShape).border(1.dp, PhoneMuted.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label.take(1).uppercase(Locale.FRANCE), color = PhoneGreen, fontSize = 42.sp, fontWeight = FontWeight.Bold)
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
                                    Call.STATE_HOLDING -> "Appel en attente"
                                    Call.STATE_DISCONNECTED -> "Appel terminé"
                                    else -> "Téléphone"
                                },
                                color = PhoneGreen,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (call != null && state == Call.STATE_RINGING) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CallAction("Refuser", "×", PhoneRed) { service?.rejectCurrentCall() }
                                CallAction("Répondre", "☎", PhoneGreen) { service?.answerCurrentCall() }
                            }
                        } else if (call != null && state != Call.STATE_DISCONNECTED) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    CallAction(if (SenshinCallUi.muted) "Micro actif" else "Muet", "♩", if (SenshinCallUi.muted) PhoneGreen else PhonePanel) { service?.toggleMute() }
                                    CallAction(if (SenshinCallUi.speaker) "Écouteur" else "HP", "◖", if (SenshinCallUi.speaker) PhoneGreen else PhonePanel) { service?.toggleSpeaker() }
                                    CallAction(if (state == Call.STATE_HOLDING) "Reprendre" else "Pause", "Ⅱ", PhonePanel) { service?.toggleHold() }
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

private data class DialerPhoneContact(val name: String, val number: String)

private fun loadDialerPhoneContacts(context: android.content.Context): List<DialerPhoneContact> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    return try {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val result = mutableListOf<DialerPhoneContact>()
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameColumn)?.trim().orEmpty()
                val phone = cursor.getString(numberColumn)?.trim().orEmpty()
                if (name.isNotBlank() && phone.isNotBlank()) result.add(DialerPhoneContact(name, phone))
            }
            result.distinctBy { it.number.filter(Char::isDigit).takeLast(10) }
        } ?: emptyList()
    } catch (error: Exception) {
        android.util.Log.w("SenshinPhone", "Lecture du répertoire impossible.", error)
        emptyList()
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
    try {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
        telecomManager.placeCall(Uri.fromParts("tel", number, null), Bundle())
    } catch (error: SecurityException) {
        android.util.Log.e("SenshinPhone", "Android a refusé le lancement de l'appel.", error)
        openDialer(context, number)
    } catch (error: Exception) {
        android.util.Log.e("SenshinPhone", "Impossible de lancer l'appel.", error)
        openDialer(context, number)
    }
}

private fun formatCallDuration(seconds: Long): String {
    val minutes = seconds / 60L
    val remainingSeconds = seconds % 60L
    return String.format(Locale.FRANCE, "%02d:%02d", minutes, remainingSeconds)
}
