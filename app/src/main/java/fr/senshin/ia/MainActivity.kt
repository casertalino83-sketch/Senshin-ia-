package fr.senshin.ia

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit

private const val CHANNEL_ID = "senshin_rounds"
private const val PREFS = "senshin_round_settings"
private const val KEY_INTERVAL = "interval_minutes"
private const val KEY_ADVANCE = "advance_minutes"
private const val KEY_ACTIVE = "rounds_active"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
        setContent { SenshinScreen(this) }
    }
}

@Composable
private fun SenshinScreen(context: Context) {
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var interval by remember { mutableIntStateOf(prefs.getInt(KEY_INTERVAL, 90)) }
    var advance by remember { mutableIntStateOf(prefs.getInt(KEY_ADVANCE, 5)) }
    var active by remember { mutableStateOf(prefs.getBoolean(KEY_ACTIVE, false)) }
    var status by remember { mutableStateOf(if (active) "Rappels de ronde activés" else "Aucun rappel programmé") }
    var custom by remember(interval) { mutableStateOf(interval.toString()) }
    MaterialTheme {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("SENSHIN IA", style = MaterialTheme.typography.headlineMedium)
            Text("Assistant de service — version de démarrage")
            HorizontalDivider()
            Text("Rappels de ronde", style = MaterialTheme.typography.titleLarge)
            Text("Intervalle : $interval minutes")
            OutlinedTextField(value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(4) }, label = { Text("Intervalle personnalisé en minutes") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(45, 60, 90, 120, 180).forEach { value ->
                    OutlinedButton(onClick = { interval = value; custom = value.toString() }) { Text("$value min") }
                }
            }
            Text("Rappel avant la ronde")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15).forEach { value ->
                    FilterChip(selected = advance == value, onClick = { advance = value }, label = { Text(if (value == 0) "À l'heure" else "$value min") })
                }
            }
            Button(onClick = {
                val parsed = custom.toIntOrNull()
                if (parsed == null || parsed !in 1..1440) {
                    status = "Entre 1 et 1 440 minutes."
                } else {
                    interval = parsed
                    prefs.edit().putInt(KEY_INTERVAL, interval).putInt(KEY_ADVANCE, advance).putBoolean(KEY_ACTIVE, true).apply()
                    scheduleNext(context, interval, advance)
                    active = true
                    status = "Rappels activés : toutes les $interval minutes."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Démarrer les rappels") }
            OutlinedButton(onClick = {
                cancelAlarm(context)
                active = false
                prefs.edit().putBoolean(KEY_ACTIVE, false).apply()
                status = "Rappels arrêtés."
            }, modifier = Modifier.fillMaxWidth()) { Text("Arrêter les rappels") }
            Text(status, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider()
            Text("Étapes suivantes", style = MaterialTheme.typography.titleMedium)
            Text("• Assistant vocal français et réponses parlées\n• Main courante horodatée\n• Contacts et appels avec confirmation\n• Mode urgence et accès GPS\n• Notes rapides et diagnostics")
            Text("Les rappels dépendent des autorisations Android et des réglages d'économie d'énergie. Vérifie toujours les rondes selon les consignes de ton site.")
        }
    }
}

private fun scheduleNext(context: Context, intervalMinutes: Int, advanceMinutes: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, RoundAlarmReceiver::class.java)
    val pending = PendingIntent.getBroadcast(context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val delay = (intervalMinutes - advanceMinutes).coerceAtLeast(1)
    val triggerAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(delay.toLong())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
}

private fun cancelAlarm(context: Context) {
    val pending = PendingIntent.getBroadcast(context, 1, Intent(context, RoundAlarmReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (pending != null) (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
}

private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Rappels de ronde", NotificationManager.IMPORTANCE_HIGH))
    }
}

class RoundAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        createNotificationChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Senshin IA — ronde")
            .setContentText("C'est bientôt l'heure de ta ronde.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            context.getSystemService(NotificationManager::class.java).notify(1001, notification)
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ACTIVE, false)) scheduleNext(context, prefs.getInt(KEY_INTERVAL, 90), prefs.getInt(KEY_ADVANCE, 5))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_ACTIVE, false)) scheduleNext(context, prefs.getInt(KEY_INTERVAL, 90), prefs.getInt(KEY_ADVANCE, 5))
        }
    }
}
