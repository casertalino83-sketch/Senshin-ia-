package fr.senshin.ia

import android.app.AlarmManager
import android.app.BroadcastReceiver
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject

/**
 * Extra agenda alerts for Google calendars whose MAX_REMINDERS limit is lower
 * than the user's requested list. Native Google Calendar reminders are retained;
 * only the remaining offsets are scheduled as local Senshinia notifications.
 */
object CalendarReminderScheduler {
    private const val PREFS = "senshin_calendar_reminders"
    private const val KEY_ENTRIES = "scheduled_entries"
    private const val ACTION_REMIND = "fr.senshin.ia.CALENDAR_REMINDER"
    private const val EXTRA_ID = "calendar_reminder_id"
    private const val CHANNEL_ID = "senshin_calendar_alerts"

    data class Result(
        val scheduledOffsets: List<Int>,
        val approximate: Boolean,
        val notificationsEnabled: Boolean,
        val failedOffsets: List<Int>
    )

    private data class Entry(
        val id: String,
        val eventId: Long,
        val title: String,
        val eventStart: Long,
        val triggerAt: Long,
        val minutesBefore: Int
    )

    fun schedule(
        context: Context,
        eventId: Long,
        title: String,
        eventStartMillis: Long,
        offsets: List<Int>
    ): Result {
        val normalized = offsets.filter { it in 1..525_600 }.distinct().sorted()
        if (normalized.isEmpty()) {
            cancelForEvent(context, eventId)
            return Result(emptyList(), approximate = false,
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                failedOffsets = emptyList())
        }

        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = load(preferences)
        val manager = context.getSystemService(AlarmManager::class.java)
            ?: return Result(emptyList(), approximate = true,
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                failedOffsets = normalized)

        existing.filter { it.eventId == eventId }.forEach { cancelAlarm(context, it) }
        val retained = existing.filterNot { it.eventId == eventId }.toMutableList()
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        val now = System.currentTimeMillis()
        val scheduled = mutableListOf<Int>()
        val failed = mutableListOf<Int>()

        normalized.forEach { minutes ->
            val triggerAt = eventStartMillis - minutes * 60_000L
            if (triggerAt <= now) {
                failed += minutes
                return@forEach
            }
            val id = "$eventId:$minutes:$eventStartMillis"
            val entry = Entry(id, eventId, title, eventStartMillis, triggerAt, minutes)
            try {
                scheduleAlarm(context, manager, entry, exactAllowed)
                retained += entry
                scheduled += minutes
            } catch (error: Exception) {
                android.util.Log.e("SenshinCalendarReminder",
                    "Programmation du préavis de $minutes minutes impossible.", error)
                failed += minutes
            }
        }

        save(preferences, retained)
        return Result(
            scheduledOffsets = scheduled,
            approximate = !exactAllowed && scheduled.isNotEmpty(),
            notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            failedOffsets = failed
        )
    }

    fun restore(context: Context) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val entries = load(preferences)
        val valid = entries.filter { it.triggerAt > now }
        save(preferences, valid)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        valid.forEach { entry ->
            try {
                scheduleAlarm(context, manager, entry, exactAllowed)
            } catch (error: Exception) {
                android.util.Log.e("SenshinCalendarReminder",
                    "Restauration d'un rappel d'agenda impossible.", error)
            }
        }
    }

    fun cancelForEvent(context: Context, eventId: Long) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entries = load(preferences)
        entries.filter { it.eventId == eventId }.forEach { cancelAlarm(context, it) }
        save(preferences, entries.filterNot { it.eventId == eventId })
    }

    private fun scheduleAlarm(
        context: Context,
        manager: AlarmManager,
        entry: Entry,
        exactAllowed: Boolean
    ) {
        val pending = pendingIntent(context, entry, PendingIntent.FLAG_UPDATE_CURRENT)
            ?: throw IllegalStateException("Impossible de créer le PendingIntent du préavis.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAllowed) {
            // Keep the alert scheduled even when exact-alarm special access is off.
            // Android may defer delivery while the device is idle.
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.triggerAt, pending)
        } else {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.triggerAt, pending)
        }
    }

    private fun cancelAlarm(context: Context, entry: Entry) {
        val pending = pendingIntent(context, entry, PendingIntent.FLAG_NO_CREATE) ?: return
        try {
            context.getSystemService(AlarmManager::class.java)?.cancel(pending)
        } catch (_: Exception) {}
        pending.cancel()
    }

    private fun pendingIntent(context: Context, entry: Entry, flag: Int): PendingIntent? {
        val alarmIntent = Intent(context, CalendarReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .setData(Uri.parse("senshinia://calendar-reminder/" + Uri.encode(entry.id)))
            .putExtra(EXTRA_ID, entry.id)
        val requestCode = (entry.id.hashCode() and 0x7fffffff).coerceAtLeast(1)
        return PendingIntent.getBroadcast(
            context, requestCode, alarmIntent,
            flag or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun load(preferences: android.content.SharedPreferences): List<Entry> {
        val raw = preferences.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                Entry(
                    id = item.optString("id"),
                    eventId = item.optLong("eventId"),
                    title = item.optString("title"),
                    eventStart = item.optLong("eventStart"),
                    triggerAt = item.optLong("triggerAt"),
                    minutesBefore = item.optInt("minutesBefore")
                ).takeIf { it.id.isNotBlank() && it.eventId > 0L && it.triggerAt > 0L }
            }
        } catch (error: Exception) {
            android.util.Log.e("SenshinCalendarReminder", "Liste de rappels locaux illisible.", error)
            emptyList()
        }
    }

    private fun save(preferences: android.content.SharedPreferences, entries: List<Entry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject()
                .put("id", entry.id)
                .put("eventId", entry.eventId)
                .put("title", entry.title)
                .put("eventStart", entry.eventStart)
                .put("triggerAt", entry.triggerAt)
                .put("minutesBefore", entry.minutesBefore))
        }
        preferences.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    internal fun consume(context: Context, id: String): EntrySummary? {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entries = load(preferences)
        val entry = entries.firstOrNull { it.id == id } ?: return null
        save(preferences, entries.filterNot { it.id == id })
        val timeLabel = when {
            entry.minutesBefore >= 10_080 && entry.minutesBefore % 10_080 == 0 ->
                "${entry.minutesBefore / 10_080} semaine(s)"
            entry.minutesBefore >= 1_440 && entry.minutesBefore % 1_440 == 0 ->
                "${entry.minutesBefore / 1_440} jour(s)"
            entry.minutesBefore >= 60 && entry.minutesBefore % 60 == 0 ->
                "${entry.minutesBefore / 60} heure(s)"
            else -> "${entry.minutesBefore} minute(s)"
        }
        return EntrySummary(entry.title, timeLabel, entry.eventStart, entry.minutesBefore)
    }

    internal data class EntrySummary(
        val title: String,
        val timeLabel: String,
        val eventStart: Long,
        val minutesBefore: Int
    )
}

class CalendarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("calendar_reminder_id").orEmpty()
        if (id.isBlank()) return
        val entry = CalendarReminderScheduler.consume(context, id) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    "senshin_calendar_alerts",
                    "Rappels supplémentaires Google Agenda",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Préavis supplémentaires Senshinia pour les événements Google Agenda."
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
            )
        }
        val openIntent = PendingIntent.getActivity(
            context,
            (id.hashCode() and 0x7fffffff).coerceAtLeast(1),
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val eventTime = java.time.Instant.ofEpochMilli(entry.eventStart)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.FRANCE))
        val notification = NotificationCompat.Builder(context, "senshin_calendar_alerts")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Senshinia — rendez-vous à venir")
            .setContentText("« ${entry.title} » à $eventTime — préavis de ${entry.timeLabel}.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Ton rendez-vous « ${entry.title} » est prévu à $eventTime. Préavis : ${entry.timeLabel}."
            ))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        if (Build.VERSION.SDK_INT < 33 ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val notificationId = (id.hashCode() and 0x7fffffff).coerceAtLeast(1)
            context.getSystemService(NotificationManager::class.java).notify(notificationId, notification)
        }
    }
}
