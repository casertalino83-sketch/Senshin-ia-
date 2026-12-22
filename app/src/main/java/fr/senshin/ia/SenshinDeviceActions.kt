package fr.senshin.ia

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.KeyEvent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.text.Normalizer
import java.util.Locale

enum class SenshinMediaCommand { TOGGLE, PLAY, PAUSE, NEXT, PREVIOUS, NOW }

data class SenshinCalendarDraft(
    val title: String,
    val startMillis: Long,
    val endMillis: Long
)

object SenshinDeviceActions {
    private const val SPOTIFY_PACKAGE = "com.spotify.music"
    private const val MAPS_PACKAGE = "com.google.android.apps.maps"

    fun hasMediaAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it)?.packageName == context.packageName
        }
    }

    fun openMediaAccessSettings(context: Context): Boolean {
        return try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (error: Exception) {
            android.util.Log.e("SenshinMedia", "Impossible d'ouvrir l'autorisation de contrôle média.", error)
            false
        }
    }

    fun openSpotify(context: Context): String = launchPackage(context, SPOTIFY_PACKAGE, "Spotify")

    /**
     * Pause every active media session when Senshinia starts listening.
     * Notification access gives exact session control; the global media key is
     * used as a fallback on devices where that permission is unavailable.
     * Playback is never resumed automatically.
     */
    fun pauseAllActiveMedia(context: Context): Int {
        var pausedSessions = 0
        if (hasMediaAccess(context)) {
            try {
                val manager = context.getSystemService(MediaSessionManager::class.java)
                val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
                val sessions = manager?.getActiveSessions(listener).orEmpty()
                    .filter { it.packageName != context.packageName }
                sessions.forEach { controller ->
                    val playback = controller.playbackState?.state
                    if (playback == PlaybackState.STATE_PLAYING ||
                        playback == PlaybackState.STATE_BUFFERING
                    ) {
                        controller.transportControls.pause()
                        pausedSessions++
                    }
                }
            } catch (error: Exception) {
                android.util.Log.w("SenshinMedia", "Pause des sessions actives impossible ; tentative de la touche média globale.", error)
            }
        }

        if (pausedSessions == 0) {
            try {
                val audioManager = context.getSystemService(AudioManager::class.java)
                if (audioManager != null) {
                    HeadsetButtonService.suppressProgrammaticMediaCallbacks()
                    val downTime = SystemClock.uptimeMillis()
                    audioManager.dispatchMediaKeyEvent(
                        KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0)
                    )
                    audioManager.dispatchMediaKeyEvent(
                        KeyEvent(downTime, downTime + 40L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0)
                    )
                    pausedSessions = 1
                }
            } catch (error: Exception) {
                android.util.Log.w("SenshinMedia", "Touche média pause non transmise.", error)
            }
        }
        return pausedSessions
    }

    fun controlSpotify(context: Context, command: SenshinMediaCommand): String {
        if (!hasMediaAccess(context)) {
            openMediaAccessSettings(context)
            return "Autorise Senshinia dans « Accès aux notifications » pour contrôler Spotify. Reviens ensuite me dire lecture, pause ou morceau suivant."
        }
        return try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
                ?: return "Le contrôle média Android n'est pas disponible."
            val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
            val sessions = manager.getActiveSessions(listener)
            val controller = sessions.firstOrNull { it.packageName == SPOTIFY_PACKAGE }
            if (controller == null) {
                return if (command == SenshinMediaCommand.TOGGLE || command == SenshinMediaCommand.PLAY) openSpotify(context)
                else "Aucune lecture Spotify n'est active. Dis « ouvre Spotify » pour lancer l'application."
            }

            val controls = controller.transportControls
            when (command) {
                SenshinMediaCommand.TOGGLE -> {
                    if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                        controls.pause()
                        "Je mets la musique en pause."
                    } else {
                        controls.play()
                        "Je relance la musique."
                    }
                }
                SenshinMediaCommand.PLAY -> {
                    controls.play()
                    "Je relance Spotify."
                }
                SenshinMediaCommand.PAUSE -> {
                    controls.pause()
                    "Je mets Spotify en pause."
                }
                SenshinMediaCommand.NEXT -> {
                    controls.skipToNext()
                    "Je passe au morceau suivant."
                }
                SenshinMediaCommand.PREVIOUS -> {
                    controls.skipToPrevious()
                    "Je reviens au morceau précédent."
                }
                SenshinMediaCommand.NOW -> {
                    val metadata = controller.metadata
                    val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                    val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
                    if (title.isBlank()) "Je ne trouve pas le titre du morceau en cours."
                    else if (artist.isBlank()) "Le morceau en cours est $title."
                    else "Le morceau en cours est $title, de $artist."
                }
            }
        } catch (error: SecurityException) {
            android.util.Log.e("SenshinMedia", "Accès au contrôle média refusé.", error)
            "Android n'autorise pas encore le contrôle de la musique. Vérifie l'accès aux notifications de Senshinia."
        } catch (error: Exception) {
            android.util.Log.e("SenshinMedia", "Commande média impossible.", error)
            "Je n'arrive pas à contrôler Spotify pour le moment."
        }
    }

    fun openNavigation(context: Context, destination: String?): String {
        val query = destination?.trim().orEmpty()
        if (query.isBlank()) {
            return try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                "J'ouvre la carte GPS."
            } catch (_: Exception) {
                "Aucune application de navigation n'est disponible."
            }
        }

        val googleNavigation = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=" + Uri.encode(query) + "&mode=d")
        ).setPackage(MAPS_PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(googleNavigation)
            "J'ouvre l'itinéraire vers $query."
        } catch (_: Exception) {
            try {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(Intent.createChooser(geo, "Choisir une application de navigation"))
                "Je te propose d'ouvrir $query dans une application de navigation."
            } catch (error: Exception) {
                android.util.Log.e("SenshinMaps", "Navigation impossible.", error)
                "Aucune application de navigation compatible n'est disponible."
            }
        }
    }

    fun openCalendar(context: Context): String {
        return try {
            context.startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            "J'ouvre ton agenda."
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                "J'ouvre ton agenda."
            } catch (error: Exception) {
                android.util.Log.e("SenshinCalendar", "Agenda introuvable.", error)
                "Aucune application d'agenda n'est disponible."
            }
        }
    }

    fun insertCalendarEvent(context: Context, draft: SenshinCalendarDraft): String {
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, draft.title)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, draft.startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, draft.endMillis)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "J'ai préparé l'événement « ${draft.title} » dans ton agenda. Vérifie puis enregistre-le."
        } catch (error: Exception) {
            android.util.Log.e("SenshinCalendar", "Impossible d'ouvrir le formulaire d'événement.", error)
            "Je n'arrive pas à ouvrir ton agenda. Vérifie qu'une application d'agenda est installée."
        }
    }

    fun todayAgenda(context: Context): String {
        val zone = ZoneId.systemDefault()
        val date = LocalDate.now(zone)
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString())
            .appendPath(end.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION
        )
        return try {
            val rows = mutableListOf<String>()
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val titleIndex = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIndex = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIndex = cursor.getColumnIndex(CalendarContract.Instances.END)
                val locationIndex = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                while (cursor.moveToNext()) {
                    val title = if (titleIndex >= 0) cursor.getString(titleIndex).orEmpty() else ""
                    val begin = if (beginIndex >= 0) cursor.getLong(beginIndex) else 0L
                    val finish = if (endIndex >= 0) cursor.getLong(endIndex) else 0L
                    val location = if (locationIndex >= 0) cursor.getString(locationIndex).orEmpty() else ""
                    val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
                    val beginText = java.time.Instant.ofEpochMilli(begin).atZone(zone).format(timeFormat)
                    val finishText = java.time.Instant.ofEpochMilli(finish).atZone(zone).format(timeFormat)
                    rows += if (location.isBlank()) "$beginText - $finishText : $title"
                    else "$beginText - $finishText : $title, à $location"
                }
            }
            if (rows.isEmpty()) "Tu n'as aucun événement prévu aujourd'hui."
            else "Aujourd'hui, tu as ${rows.size} événement(s). " + rows.joinToString(". ")
        } catch (error: SecurityException) {
            android.util.Log.e("SenshinCalendar", "Permission agenda refusée.", error)
            "L'accès à ton agenda n'est pas autorisé."
        } catch (error: Exception) {
            android.util.Log.e("SenshinCalendar", "Lecture agenda impossible.", error)
            "Je n'arrive pas à lire ton agenda pour le moment."
        }
    }

    fun openInstalledApp(context: Context, alias: String): String {
        return when (normalize(alias)) {
            "spotify" -> openSpotify(context)
            "maps", "google maps", "gps", "navigation" -> openNavigation(context, null)
            "agenda", "calendrier", "calendar" -> openCalendar(context)
            "camera", "appareil photo", "photo" -> {
                try {
                    context.startActivity(
                        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    "J'ouvre l'appareil photo."
                } catch (_: Exception) { "Je ne trouve pas d'application appareil photo." }
            }
            "waze" -> launchPackage(context, "com.waze", "Waze")
            "youtube" -> launchPackage(context, "com.google.android.youtube", "YouTube")
            "whatsapp" -> launchPackage(context, "com.whatsapp", "WhatsApp")
            "chatgpt", "chat gpt" -> launchPackage(context, "com.openai.chatgpt", "ChatGPT")
            "horloge", "alarme" -> {
                try {
                    context.startActivity(
                        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    "J'ouvre tes alarmes."
                } catch (_: Exception) { "Je ne trouve pas l'application Horloge." }
            }
            else -> "Je ne connais pas encore cette application. Essaie Spotify, Maps, Agenda, Waze, YouTube, WhatsApp ou appareil photo."
        }
    }

    private fun launchPackage(context: Context, packageName: String, label: String): String {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return "$label n'est pas installé sur ce téléphone."
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            "J'ouvre $label."
        } catch (error: Exception) {
            android.util.Log.e("SenshinApps", "Ouverture de $label impossible.", error)
            "Je n'arrive pas à ouvrir $label."
        }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}

private fun normalizeFrenchPhrase(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.FRANCE), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9/: ]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")

fun parseFrenchDateTimeMillis(text: String, now: LocalDateTime = LocalDateTime.now()): Long? {
    val normalized = normalizeFrenchPhrase(text)
    val today = now.toLocalDate()
    val zone = ZoneId.systemDefault()

    val targetDate = when {
        Regex("\\baujourd hui\\b").containsMatchIn(normalized) -> today
        Regex("\\bapres demain\\b").containsMatchIn(normalized) -> today.plusDays(2)
        Regex("\\bdemain\\b").containsMatchIn(normalized) -> today.plusDays(1)
        else -> {
            val weekdayMap = mapOf(
                "lundi" to DayOfWeek.MONDAY,
                "mardi" to DayOfWeek.TUESDAY,
                "mercredi" to DayOfWeek.WEDNESDAY,
                "jeudi" to DayOfWeek.THURSDAY,
                "vendredi" to DayOfWeek.FRIDAY,
                "samedi" to DayOfWeek.SATURDAY,
                "dimanche" to DayOfWeek.SUNDAY
            )
            val weekday = weekdayMap.entries.firstOrNull {
                Regex("\\b${it.key}\\b").containsMatchIn(normalized)
            }?.value
            if (weekday != null) {
                var days = (weekday.value - today.dayOfWeek.value + 7) % 7
                if (days == 0) days = 7
                today.plusDays(days.toLong())
            } else {
                val monthMap = mapOf(
                    "janvier" to 1, "fevrier" to 2, "mars" to 3, "avril" to 4,
                    "mai" to 5, "juin" to 6, "juillet" to 7, "aout" to 8,
                    "septembre" to 9, "octobre" to 10, "novembre" to 11, "decembre" to 12
                )
                val named = Regex("\\b(?:le )?(\\d{1,2})(?:er)? (janvier|fevrier|mars|avril|mai|juin|juillet|aout|septembre|octobre|novembre|decembre)\\b")
                    .find(normalized)
                val numeric = Regex("\\b(?:le )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b").find(normalized)
                when {
                    named != null -> {
                        val day = named.groupValues[1].toIntOrNull() ?: return null
                        val month = monthMap[named.groupValues[2]] ?: return null
                        var date = try { LocalDate.of(today.year, month, day) } catch (_: Exception) { return null }
                        if (date.isBefore(today)) date = try { date.plusYears(1) } catch (_: Exception) { return null }
                        date
                    }
                    numeric != null -> {
                        val day = numeric.groupValues[1].toIntOrNull() ?: return null
                        val month = numeric.groupValues[2].toIntOrNull() ?: return null
                        var date = try {
                            LocalDate.of(numeric.groupValues[3].toIntOrNull() ?: today.year, month, day)
                        } catch (_: Exception) { return null }
                        if (numeric.groupValues[3].isBlank() && date.isBefore(today)) date = date.plusYears(1)
                        date
                    }
                    else -> return null
                }
            }
        }
    }

    val time = Regex("""(?:\b(?:a|vers)\s*)?\b([01]?\d|2[0-3])\s*(?:h|:|heures?)\s*([0-5]\d)?\b""")
        .find(normalized) ?: return null
    val hour = time.groupValues[1].toIntOrNull() ?: return null
    val minute = time.groupValues[2].takeIf { it.isNotBlank() }?.toIntOrNull() ?: 0
    val requested = try { targetDate.atTime(LocalTime.of(hour, minute)) } catch (_: Exception) { return null }
    return requested.atZone(zone).toInstant().toEpochMilli()
}

fun parseCalendarEventRequest(text: String): SenshinCalendarDraft? {
    val start = parseFrenchDateTimeMillis(text) ?: return null
    var title = text
        .replace(
            Regex("""(?i)^(?:ajoute|crée|cree|planifie|programme|inscris|mets)\s+(?:(?:moi|un|une)\s+)?(?:événement|evenement|rendez[- ]vous|rdv)?\s*"""),
            ""
        )
        .replace(Regex("""(?i)^(?:dans|à|a)\s+(?:mon|l')?\s*agenda\s*"""), "")
    val dateTimePatterns = listOf(
        Regex("""(?i)\b(?:aujourd'hui|aujourd hui|demain|après-demain|apres-demain|apres demain|lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\b"""),
        Regex("""(?i)\b(?:le )?\d{1,2}(?:er)?\s+(?:janvier|février|fevrier|mars|avril|mai|juin|juillet|août|aout|septembre|octobre|novembre|décembre|decembre)\b"""),
        Regex("""(?i)\b(?:le )?\d{1,2}/\d{1,2}(?:/\d{4})?\b"""),
        Regex("""(?i)(?:à|a|vers)?\s*\b(?:[01]?\d|2[0-3])\s*(?:h|:|heures?)\s*[0-5]?\d?\b""")
    )
    dateTimePatterns.forEach { pattern -> title = title.replace(pattern, " ") }
    title = title.replace(Regex("""(?i)\b(?:le|pour|à|a|vers|de)\b"""), " ")
        .replace(Regex("""[^\p{L}\p{N}' -]+"""), " ")
        .trim(' ', '-', ',', '.', ':')
        .replace(Regex("""\s+"""), " ")
    if (title.isBlank()) title = "Rendez-vous"
    return SenshinCalendarDraft(title, start, start + 60L * 60L * 1000L)
}

fun extractSpokenReminderLabel(text: String): String {
    return text
        .replace(Regex("""(?i)^rappelle(?:-moi)?\s*"""), "")
        .replace(Regex("""(?i)^préviens(?:-moi)?\s*"""), "")
        .replace(
            Regex("""(?i)\b(?:aujourd'hui|aujourd hui|demain|après-demain|apres-demain|apres demain|lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\b"""),
            " "
        )
        .replace(Regex("""(?i)\b(?:le )?\d{1,2}(?:er)?\s+(?:janvier|février|fevrier|mars|avril|mai|juin|juillet|août|aout|septembre|octobre|novembre|décembre|decembre)\b"""), " ")
        .replace(Regex("""(?i)(?:à|a|vers)?\s*\b(?:[01]?\d|2[0-3])\s*(?:h|:|heures?)\s*[0-5]?\d?\b"""), " ")
        .replace(Regex("""(?i)\b(?:de|pour|que)\b"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim(' ', '.', ',', ':', '-')
        .ifBlank { "Ton rappel Senshin" }
}
