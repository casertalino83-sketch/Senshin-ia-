package fr.senshin.ia

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class SenshinSmsMessage(
    val id: String,
    val address: String,
    val body: String,
    val timestamp: Long,
    val outgoing: Boolean,
    val status: String,
    val threadId: Long = 0L
)

internal data class SenshinSmsSendResult(val accepted: Boolean, val message: String)

internal object SenshinMessagesRepository {
    private const val TAG = "SenshinMessages"
    private const val SECURE_PREFS = "senshin_secure_local"
    private const val KEY_SENT_SMS = "sent_sms_local_gcm"
    const val ACTION_SENT = "fr.senshin.ia.action.SMS_SENT"
    const val EXTRA_MESSAGE_ID = "fr.senshin.ia.extra.SMS_MESSAGE_ID"
    const val EXTRA_PART_INDEX = "fr.senshin.ia.extra.SMS_PART_INDEX"
    const val EXTRA_PART_COUNT = "fr.senshin.ia.extra.SMS_PART_COUNT"

    fun canRead(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun canSend(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    fun loadMessages(context: Context, limit: Int = 150): List<SenshinSmsMessage> {
        val messages = mutableListOf<SenshinSmsMessage>()
        if (canRead(context)) {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
                Telephony.Sms.THREAD_ID
            )
            try {
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(Telephony.Sms._ID)
                    val addressCol = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyCol = cursor.getColumnIndex(Telephony.Sms.BODY)
                    val dateCol = cursor.getColumnIndex(Telephony.Sms.DATE)
                    val typeCol = cursor.getColumnIndex(Telephony.Sms.TYPE)
                    val threadCol = cursor.getColumnIndex(Telephony.Sms.THREAD_ID)
                    while (cursor.moveToNext() && messages.size < limit) {
                        val address = if (addressCol >= 0) cursor.getString(addressCol).orEmpty() else ""
                        val body = if (bodyCol >= 0) cursor.getString(bodyCol).orEmpty() else ""
                        val date = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        val type = if (typeCol >= 0) cursor.getInt(typeCol) else Telephony.Sms.MESSAGE_TYPE_INBOX
                        val id = if (idCol >= 0) cursor.getString(idCol).orEmpty() else "${date}_${messages.size}"
                        val threadId = if (threadCol >= 0) cursor.getLong(threadCol) else 0L
                        if (address.isNotBlank() && body.isNotBlank()) {
                            messages += SenshinSmsMessage(
                                id = "provider:$id",
                                address = address,
                                body = body,
                                timestamp = date,
                                outgoing = type == Telephony.Sms.MESSAGE_TYPE_SENT || type == Telephony.Sms.MESSAGE_TYPE_OUTBOX,
                                status = if (type == Telephony.Sms.MESSAGE_TYPE_FAILED) "Échec d'envoi" else "",
                                threadId = threadId
                            )
                        }
                    }
                }
            } catch (error: SecurityException) {
                Log.w(TAG, "Lecture SMS refusée par Android.", error)
            } catch (error: Exception) {
                Log.e(TAG, "Lecture des SMS impossible.", error)
            }
        }

        val providerMessages = messages.toList()
        val localMessages = loadLocalSent(context)
        localMessages.forEach { local ->
            val existsInProvider = providerMessages.any { saved ->
                saved.address == local.address &&
                    saved.body == local.body &&
                    kotlin.math.abs(saved.timestamp - local.timestamp) < 30_000L
            }
            if (!existsInProvider) messages += local
        }
        return messages.sortedByDescending { it.timestamp }.take(limit)
    }

    fun sendText(context: Context, destination: String, text: String): SenshinSmsSendResult {
        val number = destination.trim()
        val body = text.trim()
        if (number.isBlank()) return SenshinSmsSendResult(false, "Indique le numéro ou le destinataire.")
        if (body.isBlank()) return SenshinSmsSendResult(false, "Écris le contenu du SMS.")
        if (!canSend(context)) return SenshinSmsSendResult(false, "L'autorisation d'envoi de SMS n'est pas accordée.")
        val id = System.currentTimeMillis()
        return try {
            val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = manager.divideMessage(body)
            persistLocalSent(
                context,
                SenshinSmsMessage(
                    id = "local:$id",
                    address = number,
                    body = body,
                    timestamp = id,
                    outgoing = true,
                    status = "Envoi en cours"
                ),
                totalParts = parts.size
            )
            val sentIntents = ArrayList<PendingIntent>()
            parts.indices.forEach { index ->
                val broadcast = Intent(context, SenshinSmsSentReceiver::class.java).apply {
                    action = ACTION_SENT
                    putExtra(EXTRA_MESSAGE_ID, id)
                    putExtra(EXTRA_PART_INDEX, index)
                    putExtra(EXTRA_PART_COUNT, parts.size)
                }
                sentIntents += PendingIntent.getBroadcast(
                    context,
                    (id * 31L + index).toInt(),
                    broadcast,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            if (parts.size > 1) {
                manager.sendMultipartTextMessage(number, null, parts, sentIntents, null)
            } else {
                manager.sendTextMessage(number, null, body, sentIntents.firstOrNull(), null)
            }
            SenshinSmsSendResult(true, "Demande d'envoi transmise à Android. Le résultat du réseau sera mis à jour si Android le confirme.")
        } catch (error: SecurityException) {
            Log.e(TAG, "Permission SMS refusée au moment de l'envoi.", error)
            SenshinSmsSendResult(false, "Android a refusé l'envoi : autorisation SMS manquante.")
        } catch (error: Exception) {
            Log.e(TAG, "Envoi SMS impossible.", error)
            SenshinSmsSendResult(false, "Envoi impossible : ${error.message.orEmpty()}")
        }
    }

    internal fun recordPartResult(context: Context, messageId: Long, partIndex: Int, partCount: Int, resultCode: Int) {
        val all = loadLocalSent(context).toMutableList()
        val index = all.indexOfFirst { it.id == "local:$messageId" }
        if (index < 0) return
        val old = all[index]
        val prefs = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
        val raw = decryptLocalValue(prefs.getString(KEY_SENT_SMS, "").orEmpty()) ?: return
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return
        val row = (0 until array.length()).mapNotNull { array.optJSONObject(it) }
            .firstOrNull { it.optLong("id") == messageId } ?: return
        val sent = row.optInt("sentParts", 0)
        val failed = row.optInt("failedParts", 0)
        val alreadyHandled = row.optJSONArray("completedParts")?.let { parts ->
            (0 until parts.length()).any { parts.optInt(it, -1) == partIndex }
        } ?: false
        if (alreadyHandled) return
        val completed = row.optJSONArray("completedParts") ?: JSONArray()
        completed.put(partIndex)
        val succeeded = if (resultCode == Activity.RESULT_OK) sent + 1 else sent
        val failedCount = if (resultCode == Activity.RESULT_OK) failed else failed + 1
        val completedCount = succeeded + failedCount
        val status = when {
            failedCount > 0 && completedCount >= partCount -> "Échec d'envoi"
            completedCount >= partCount -> "Envoyé au réseau"
            failedCount > 0 -> "Envoi partiel — vérification nécessaire"
            else -> "Envoi en cours"
        }
        row.put("sentParts", succeeded)
        row.put("failedParts", failedCount)
        row.put("completedParts", completed)
        row.put("status", status)
        val rewritten = JSONArray()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            rewritten.put(if (item.optLong("id") == messageId) row else item)
        }
        prefs.edit().putString(KEY_SENT_SMS, encryptLocalValue(rewritten.toString())).apply()
    }

    private fun loadLocalSent(context: Context): List<SenshinSmsMessage> {
        return try {
            val prefs = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
            val payload = prefs.getString(KEY_SENT_SMS, "").orEmpty()
            if (payload.isBlank()) return emptyList()
            val raw = decryptLocalValue(payload) ?: return emptyList()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val row = array.optJSONObject(index) ?: return@mapNotNull null
                SenshinSmsMessage(
                    id = "local:${row.optLong("id")}",
                    address = row.optString("address"),
                    body = row.optString("body"),
                    timestamp = row.optLong("date"),
                    outgoing = true,
                    status = row.optString("status", "Envoyé depuis Senshinia")
                )
            }
        } catch (error: Exception) {
            Log.w(TAG, "Historique local des SMS illisible.", error)
            emptyList()
        }
    }

    private fun persistLocalSent(context: Context, message: SenshinSmsMessage, totalParts: Int) {
        try {
            val prefs = context.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
            val raw = decryptLocalValue(prefs.getString(KEY_SENT_SMS, "").orEmpty())
            val array = if (raw.isNullOrBlank()) JSONArray() else JSONArray(raw)
            val item = JSONObject().apply {
                put("id", message.id.substringAfter(':').toLongOrNull() ?: message.timestamp)
                put("address", message.address)
                put("body", message.body)
                put("date", message.timestamp)
                put("status", message.status)
                put("sentParts", 0)
                put("failedParts", 0)
                put("completedParts", JSONArray())
                put("totalParts", totalParts)
            }
            array.put(item)
            while (array.length() > 200) {
                val trimmed = JSONArray()
                for (i in 1 until array.length()) trimmed.put(array.getJSONObject(i))
                for (i in 0 until trimmed.length()) {
                    // Rebuild below so the stored array can be bounded without mutating its backing list.
                }
                val rebuilt = JSONArray()
                for (i in 0 until trimmed.length()) rebuilt.put(trimmed.getJSONObject(i))
                val encrypted = encryptLocalValue(rebuilt.toString()) ?: return
                prefs.edit().putString(KEY_SENT_SMS, encrypted).apply()
                return
            }
            val encrypted = encryptLocalValue(array.toString()) ?: return
            prefs.edit().putString(KEY_SENT_SMS, encrypted).apply()
        } catch (error: Exception) {
            Log.e(TAG, "Stockage local chiffré du SMS impossible.", error)
        }
    }
}

class SenshinSmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SenshinMessagesRepository.ACTION_SENT) return
        val id = intent.getLongExtra(SenshinMessagesRepository.EXTRA_MESSAGE_ID, 0L)
        val index = intent.getIntExtra(SenshinMessagesRepository.EXTRA_PART_INDEX, -1)
        val count = intent.getIntExtra(SenshinMessagesRepository.EXTRA_PART_COUNT, 1)
        if (id > 0L && index >= 0) {
            SenshinMessagesRepository.recordPartResult(context, id, index, count, resultCode)
        }
    }
}

@Composable
internal fun SenshinMessagesDashboard(
    context: Context,
    contacts: List<SenshinContactRow>,
    onStatus: (String) -> Unit,
    onOpenSystemMessages: () -> Unit,
    onReadAloud: (String) -> Unit,
    initialRecipient: String? = null,
    onInitialRecipientConsumed: () -> Unit = {}
) {
    var permissionRevision by remember { mutableIntStateOf(0) }
    var messages by remember { mutableStateOf<List<SenshinSmsMessage>>(emptyList()) }
    var recipient by remember { mutableStateOf(initialRecipient.orEmpty()) }
    var body by remember { mutableStateOf("") }
    var selectedAddress by remember { mutableStateOf<String?>(null) }
    var composing by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRevision++
    }
    LaunchedEffect(initialRecipient) {
        if (initialRecipient != null) {
            recipient = initialRecipient
            composing = true
            onInitialRecipientConsumed()
        }
    }
    val hasRead = SenshinMessagesRepository.canRead(context)
    val hasSend = SenshinMessagesRepository.canSend(context)

    LaunchedEffect(permissionRevision, selectedAddress) {
        messages = withContext(Dispatchers.IO) {
            SenshinMessagesRepository.loadMessages(context)
        }
    }

    val visibleMessages = messages
        .filter { selectedAddress == null || it.address == selectedAddress }
        .sortedByDescending { it.timestamp }
    val latestByAddress = messages
        .groupBy { it.address }
        .values
        .mapNotNull { thread -> thread.maxByOrNull { it.timestamp } }
        .sortedByDescending { it.timestamp }

    Column(
        Modifier.fillMaxSize().background(SenshinPalette.background).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Messages", color = SenshinPalette.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (hasRead) "SMS locaux · accès assistant Android" else "Accès SMS à configurer",
                    color = SenshinPalette.muted,
                    fontSize = 11.sp
                )
            }
            TextButton(onClick = onOpenSystemMessages) {
                Text("Messages Android", color = SenshinPalette.accentSoft, fontSize = 11.sp)
            }
        }

        if (!hasRead || !hasSend) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF211A22)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF6D3C4B))
            ) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Autorisations nécessaires", color = SenshinPalette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Senshinia utilise le rôle Assistant Android pour lire les SMS autorisés, et l'autorisation SMS pour envoyer. Les MMS/RCS et les notifications natives restent gérés par Messages Android.",
                        color = SenshinPalette.muted,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Vérifier / autoriser les SMS", color = Color.White) }
                }
            }
        }

        if (selectedAddress != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedAddress = null; composing = false }) {
                    Text("‹ Conversations", color = SenshinPalette.accentSoft)
                }
                Spacer(Modifier.weight(1f))
                Text(selectedAddress.orEmpty(), color = SenshinPalette.muted, fontSize = 11.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Conversations", color = SenshinPalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { composing = !composing; selectedAddress = null },
                    colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(if (composing) "Annuler" else "Nouveau SMS", color = Color.White, fontSize = 11.sp) }
            }
        }

        if (composing) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SenshinPalette.surface),
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, SenshinPalette.border)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Numéro du destinataire") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SenshinPalette.accent,
                            unfocusedBorderColor = SenshinPalette.border,
                            focusedTextColor = SenshinPalette.text,
                            unfocusedTextColor = SenshinPalette.text,
                            cursorColor = SenshinPalette.accent
                        )
                    )
                    if (contacts.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            contacts.take(4).forEach { contact ->
                                OutlinedButton(
                                    onClick = { recipient = contact.phone },
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(contact.name.take(9), color = SenshinPalette.text, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5,
                        label = { Text("Message") },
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
                            val result = SenshinMessagesRepository.sendText(context, recipient, body)
                            onStatus(result.message)
                            if (result.accepted) {
                                body = ""
                                composing = false
                                selectedAddress = null
                                permissionRevision++
                            }
                        },
                        enabled = recipient.isNotBlank() && body.isNotBlank() && hasSend,
                        modifier = Modifier.fillMaxWidth().height(47.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Envoyer le SMS", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(if (selectedAddress == null) latestByAddress else visibleMessages, key = { it.id }) { message ->
                    SenshinSmsRow(
                        message = message,
                        onClick = {
                            selectedAddress = message.address
                            recipient = message.address
                            composing = false
                        },
                        onReadAloud = { onReadAloud(message.body) }
                    )
                }
            }
            if (messages.isEmpty() && hasRead) {
                Text("Aucun SMS à afficher pour le moment.", color = SenshinPalette.muted, fontSize = 12.sp)
            }
            if (!hasRead) {
                Text("La lecture des SMS n'est pas autorisée. Les conversations restent dans Messages Android.", color = SenshinPalette.muted, fontSize = 11.sp)
            }
        }
        if (selectedAddress != null && !composing) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Répondre…") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SenshinPalette.accent,
                        unfocusedBorderColor = SenshinPalette.border,
                        focusedTextColor = SenshinPalette.text,
                        unfocusedTextColor = SenshinPalette.text,
                        cursorColor = SenshinPalette.accent
                    )
                )
                Spacer(Modifier.width(7.dp))
                Button(
                    onClick = {
                        val result = SenshinMessagesRepository.sendText(context, selectedAddress.orEmpty(), body)
                        onStatus(result.message)
                        if (result.accepted) {
                            body = ""
                            permissionRevision++
                        }
                    },
                    enabled = body.isNotBlank() && hasSend,
                    shape = CircleShape,
                    modifier = Modifier.size(49.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SenshinPalette.accent)
                ) { Text("➤", color = Color.White, fontSize = 19.sp) }
            }
        }
    }
}

@Composable
private fun SenshinSmsRow(
    message: SenshinSmsMessage,
    onClick: () -> Unit,
    onReadAloud: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SenshinPalette.card),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, SenshinPalette.border)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(message.address, color = SenshinPalette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    SimpleDateFormat("dd/MM · HH:mm", Locale.FRANCE).format(Date(message.timestamp)),
                    color = SenshinPalette.muted,
                    fontSize = 9.sp
                )
            }
            Text(message.body, color = SenshinPalette.text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    when {
                        message.status.isNotBlank() -> message.status
                        message.outgoing -> "Envoyé"
                        else -> "Reçu"
                    },
                    color = if (message.status.contains("Échec")) SenshinPalette.warning else SenshinPalette.muted,
                    fontSize = 9.sp
                )
                TextButton(onClick = onReadAloud) { Text("Lire", color = SenshinPalette.accentSoft, fontSize = 10.sp) }
            }
        }
    }
}
