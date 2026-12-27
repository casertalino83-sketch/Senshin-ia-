package fr.senshin.ia

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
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
    val endMillis: Long,
    val reminderMinutes: List<Int> = listOf(15)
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
     * Requests Spotify to play a spoken playlist name. Prefer Android's standard
     * media-search contract when Spotify declares a handler, then use Spotify's
     * own URI search, the official web search link, and finally its app launcher.
     */
    fun openSpotifyPlaylistOrSearch(context: Context, query: String): String {
        // An explicit playlist request invalidates delayed speech-pause callbacks.
        synchronized(this) { speechPauseRevision += 1L }
        val value = query.trim()
        if (value.isBlank()) return "Dis-moi le nom de la playlist à lancer."
        val playlistUrl = Regex(
            """^https?://open\.spotify\.com/playlist/([A-Za-z0-9]+)""",
            RegexOption.IGNORE_CASE
        ).find(value)
        val playlistUri = when {
            value.startsWith("spotify:playlist:") -> Uri.parse(value)
            playlistUrl != null -> Uri.parse("spotify:playlist:" + playlistUrl.groupValues[1])
            else -> null
        }
        if (playlistUri != null) {
            val spotifyIntent = Intent(Intent.ACTION_VIEW, playlistUri)
                .setPackage(SPOTIFY_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                if (spotifyIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(spotifyIntent)
                } else {
                    val webUri = if (playlistUrl != null) Uri.parse(value)
                    else Uri.parse("https://open.spotify.com/playlist/" + value.substringAfterLast(":"))
                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                "J'ouvre cette playlist dans Spotify. La lecture peut nécessiter un appui sur Lecture."
            } catch (error: Exception) {
                android.util.Log.e("SenshinMedia", "Ouverture de playlist Spotify impossible.", error)
                "Je n'arrive pas à ouvrir cette playlist. Vérifie que Spotify est installé et autorisé à ouvrir ses liens."
            }
        }

        val playSearch = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            setPackage(SPOTIFY_PACKAGE)
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE)
            putExtra("android.intent.extra.playlist", value)
            putExtra(android.app.SearchManager.QUERY, value)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (playSearch.resolveActivity(context.packageManager) != null) {
            return try {
                context.startActivity(playSearch)
                "J'ai transmis à Spotify une demande de recherche et de lecture pour « $value ». La lecture effective dépend de la prise en charge de cette demande par Spotify."
            } catch (error: Exception) {
                android.util.Log.w("SenshinMedia", "Spotify a refusé la commande de lecture par recherche.", error)
                openSpotifySearchFallback(context, value)
            }
        }
        return openSpotifySearchFallback(context, value)
    }

    private fun openSpotifySearchFallback(context: Context, query: String): String {
        val spotifyUriIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("spotify:search:" + Uri.encode(query))
        ).setPackage(SPOTIFY_PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (spotifyUriIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(spotifyUriIntent)
                return "J'ouvre Spotify sur la recherche « $query ». Choisis la playlist correspondante."
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinMedia", "Lien interne Spotify non disponible.", error)
        }

        val webSearchIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://open.spotify.com/search/" + Uri.encode(query))
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (webSearchIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(webSearchIntent)
                return "J'ouvre les résultats Spotify pour « $query ». Le lancement automatique n'a pas été confirmé."
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinMedia", "Recherche web Spotify non disponible.", error)
        }

        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(SPOTIFY_PACKAGE)
                ?: return "Spotify n'est pas installé sur ce téléphone."
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "J'ouvre Spotify, mais je n'ai pas pu sélectionner automatiquement la playlist « $query »."
        } catch (error: Exception) {
            android.util.Log.e("SenshinMedia", "Lancement de Spotify impossible.", error)
            "Je n'arrive pas à ouvrir Spotify. Vérifie que l'application est installée."
        }
    }

    private val mediaHandler = Handler(Looper.getMainLooper())
    private var speechPauseRevision = 0L

    private fun dispatchMediaKey(context: Context, keyCode: Int): Boolean =
        HeadsetButtonService.dispatchMediaKeyToExternalPlayer(context, keyCode)

    /**
     * Pause active players without toggling an already-paused player.
     * If notification access is enabled, an existing external session is authoritative:
     * when it is already paused, do not send a global key that could undo the pause.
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

                // If a session command succeeded, do not send a second global key.
                // Otherwise allow the idempotent MEDIA_PAUSE fallback only while
                // Android still reports an active music stream.
                if (pausedSessions > 0) return pausedSessions
            } catch (error: Exception) {
                android.util.Log.w(
                    "SenshinMedia",
                    "Pause par session impossible ; tentative de la touche média globale.",
                    error
                )
            }
        }

        val audioManager = context.getSystemService(AudioManager::class.java) ?: return pausedSessions
        // MEDIA_PAUSE is idempotent, but avoid sending it when no music is playing.
        if (audioManager.isMusicActive && dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)) {
            pausedSessions = 1
        }
        return pausedSessions
    }

    /**
     * Pause media as soon as the approved-headset voice detector fires.
     * Do not gate this on isMusicActive: several Bluetooth/OEM routes report false,
     * and MEDIA_PAUSE is idempotent (unlike PLAY_PAUSE).
     */
    fun pauseExternalMediaForVoice(context: Context): Boolean {
        var sessionPauseRequested = false
        var sessionSummary = "accès notifications désactivé"
        if (hasMediaAccess(context)) {
            try {
                val manager = context.getSystemService(MediaSessionManager::class.java)
                val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
                val sessions = manager?.getActiveSessions(listener).orEmpty()
                    .filter { it.packageName != context.packageName }
                sessionSummary = sessions.joinToString { controller ->
                    val state = controller.playbackState?.state
                    controller.packageName + ":" + (
                        when (state) {
                            PlaybackState.STATE_PLAYING -> "PLAYING"
                            PlaybackState.STATE_BUFFERING -> "BUFFERING"
                            PlaybackState.STATE_PAUSED -> "PAUSED"
                            PlaybackState.STATE_STOPPED -> "STOPPED"
                            PlaybackState.STATE_NONE -> "NONE"
                            else -> "OTHER"
                        }
                    )
                }.ifBlank { "aucune session média externe" }

                sessions.forEach { controller ->
                    val state = controller.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING ||
                        state == PlaybackState.STATE_BUFFERING
                    ) {
                        try {
                            controller.transportControls.pause()
                            sessionPauseRequested = true
                        } catch (error: Exception) {
                            android.util.Log.w("SenshinMedia", "Pause de session refusée ; repli sur MEDIA_PAUSE.", error)
                        }
                    }
                }
            } catch (error: Exception) {
                android.util.Log.w("SenshinMedia", "Sessions média inaccessibles ; repli sur MEDIA_PAUSE.", error)
                sessionSummary = "lecture des sessions refusée"
            }
        }

        // Always follow the session request with an explicit, idempotent PAUSE key.
        // Some players publish a session but do not honour transportControls.pause();
        // sending PAUSE as well cannot restart music (unlike PLAY_PAUSE/TOGGLE).
        val mediaKeyPauseSent = dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)
        val accepted = sessionPauseRequested || mediaKeyPauseSent
        android.util.Log.i(
            "SenshinHeadsetVoicePause",
            "Pause média demandée ; sessions=" + sessionSummary +
                " ; pauseSession=" + sessionPauseRequested +
                " ; MEDIA_PAUSE envoyé=" + mediaKeyPauseSent +
                " ; accepté=" + accepted + "."
        )
        return accepted
    }

    /**
     * Some players automatically resume after a transient speech/audio-focus loss.
     * Pause again after TTS finishes, including short delayed checks after Android
     * has restored the previous audio focus. An explicit music command invalidates
     * these delayed checks so a requested PLAY is never undone.
     */
    fun pauseMediaAfterAssistantSpeech(context: Context) {
        val revision = synchronized(this) {
            speechPauseRevision += 1L
            speechPauseRevision
        }
        pauseAllActiveMedia(context)
        listOf(350L, 900L, 1_600L).forEach { delayMs ->
            mediaHandler.postDelayed({
                val stillCurrent = synchronized(this) { speechPauseRevision == revision }
                if (stillCurrent) pauseAllActiveMedia(context)
            }, delayMs)
        }
    }

    /**
     * Voice-pause detection must not depend solely on AudioManager.isMusicActive:
     * some Bluetooth/OEM routes report false while a media session is clearly playing.
     * Prefer external MediaSession playback state, then use AudioManager as fallback.
     */
    fun isAnyExternalMediaPlaying(context: Context): Boolean {
        if (hasMediaAccess(context)) {
            try {
                val manager = context.getSystemService(MediaSessionManager::class.java)
                val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
                val sessions = manager?.getActiveSessions(listener).orEmpty()
                    .filter { it.packageName != context.packageName }
                if (sessions.any { controller ->
                        val state = controller.playbackState?.state
                        state == PlaybackState.STATE_PLAYING ||
                            state == PlaybackState.STATE_BUFFERING
                    }
                ) return true
            } catch (error: Exception) {
                android.util.Log.w(
                    "SenshinMedia",
                    "Lecture des sessions média impossible ; repli sur AudioManager.",
                    error
                )
            }
        }
        return context.getSystemService(AudioManager::class.java)?.isMusicActive == true
    }

    fun isSpotifyPlaying(context: Context): Boolean {
        if (hasMediaAccess(context)) {
            try {
                val manager = context.getSystemService(MediaSessionManager::class.java)
                val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
                val spotify = manager?.getActiveSessions(listener)
                    ?.firstOrNull { it.packageName == SPOTIFY_PACKAGE }
                if (spotify != null) {
                    val state = spotify.playbackState?.state
                    return state == PlaybackState.STATE_PLAYING ||
                        state == PlaybackState.STATE_BUFFERING
                }
            } catch (error: Exception) {
                android.util.Log.w("SenshinMedia", "État Spotify indisponible.", error)
            }
        }
        return context.getSystemService(AudioManager::class.java)?.isMusicActive == true
    }

    fun controlSpotify(context: Context, command: SenshinMediaCommand): String {
        // Any explicit media command supersedes delayed pause checks from the last reply.
        synchronized(this) { speechPauseRevision += 1L }

        if (!hasMediaAccess(context)) {
            if (command == SenshinMediaCommand.NOW) {
                openMediaAccessSettings(context)
                return "Pour identifier le titre exact, autorise Senshinia dans « Accès aux notifications ». Les commandes lecture/pause restent disponibles via le lecteur multimédia actif."
            }
            val keyCode = when (command) {
                SenshinMediaCommand.TOGGLE ->
                    if (isSpotifyPlaying(context)) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY
                SenshinMediaCommand.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
                SenshinMediaCommand.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
                SenshinMediaCommand.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
                SenshinMediaCommand.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                SenshinMediaCommand.NOW -> return "Le titre exact nécessite l'accès aux notifications Android."
            }
            return if (dispatchMediaKey(context, keyCode)) {
                when (command) {
                    SenshinMediaCommand.TOGGLE ->
                        if (keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) "Je mets le lecteur en pause."
                        else "J'envoie la commande lecture au lecteur actif."
                    SenshinMediaCommand.PLAY -> "J'envoie la commande lecture au lecteur actif."
                    SenshinMediaCommand.PAUSE -> "Je demande la pause au lecteur actif."
                    SenshinMediaCommand.NEXT -> "Je demande le morceau suivant."
                    SenshinMediaCommand.PREVIOUS -> "Je demande le morceau précédent."
                    SenshinMediaCommand.NOW -> ""
                } + " Pour cibler Spotify précisément, active l'accès aux notifications de Senshinia dans Paramètres."
            } else {
                if (command == SenshinMediaCommand.PLAY || command == SenshinMediaCommand.TOGGLE) {
                    openSpotify(context)
                } else {
                    "Aucun lecteur multimédia n'a reçu la commande."
                }
            }
        }

        return try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
                ?: return "Le contrôle média Android n'est pas disponible."
            val listener = ComponentName(context, SenshinMediaNotificationListener::class.java)
            val sessions = manager.getActiveSessions(listener)
            val controller = sessions.firstOrNull { it.packageName == SPOTIFY_PACKAGE }
            if (controller == null) {
                return if (command == SenshinMediaCommand.TOGGLE || command == SenshinMediaCommand.PLAY) {
                    openSpotify(context)
                } else {
                    "Aucune session Spotify active. Ouvre Spotify puis réessaie."
                }
            }

            val controls = controller.transportControls
            when (command) {
                SenshinMediaCommand.TOGGLE -> {
                    val state = controller.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                        controls.pause()
                        "Je mets Spotify en pause."
                    } else {
                        controls.play()
                        "Je relance Spotify."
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

    fun openWazeNavigation(context: Context, destination: String?): String {
        val query = destination?.trim().orEmpty()
        fun buildUri(scheme: String): Uri = Uri.parse(scheme).buildUpon().apply {
            when (query.lowercase(Locale.FRANCE)) {
                "maison", "chez moi", "domicile" -> appendQueryParameter("favorite", "home")
                "travail", "bureau" -> appendQueryParameter("favorite", "work")
                else -> if (query.isNotBlank()) appendQueryParameter("q", query)
            }
            if (query.isNotBlank()) appendQueryParameter("navigate", "yes")
            appendQueryParameter("utm_source", "senshinia")
        }.build()

        val httpsUri = buildUri("https://waze.com/ul")
        val appLinkIntent = Intent(Intent.ACTION_VIEW, httpsUri)
            .setPackage("com.waze")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (appLinkIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(appLinkIntent)
                return if (query.isBlank()) "J'ouvre Waze."
                else "J'envoie la destination $query à Waze pour préparer l'itinéraire."
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinWaze", "Lien profond HTTPS Waze non disponible.", error)
        }

        val schemeIntent = Intent(Intent.ACTION_VIEW, buildUri("waze://"))
            .setPackage("com.waze")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (schemeIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(schemeIntent)
                return if (query.isBlank()) "J'ouvre Waze."
                else "J'envoie la destination $query à Waze pour préparer l'itinéraire."
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinWaze", "Schéma Waze non disponible.", error)
        }

        return try {
            val browserIntent = Intent(Intent.ACTION_VIEW, httpsUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (browserIntent.resolveActivity(context.packageManager) == null) {
                "Je ne trouve ni Waze ni navigateur pour ouvrir cet itinéraire."
            } else {
                context.startActivity(browserIntent)
                if (query.isBlank()) "J'ouvre le lien Waze."
                else "J'ouvre le lien Waze vers $query."
            }
        } catch (error: Exception) {
            android.util.Log.e("SenshinWaze", "Ouverture du lien Waze impossible.", error)
            "Android n'a pas réussi à ouvrir l'itinéraire Waze. Vérifie que Waze est installé et autorisé à ouvrir ses liens."
        }
    }

    fun openNavigation(
        context: Context,
        destination: String?,
        preferWaze: Boolean = false
    ): String {
        if (preferWaze) return openWazeNavigation(context, destination)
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

    /**
     * Stores a user-selected writable Google calendar. This avoids silently choosing
     * the first primary calendar when several Google accounts are configured.
     */
    fun selectGoogleCalendar(context: Context, requestedName: String): String {
        if (context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return "Autorise d'abord l'accès à Google Agenda en créant un premier rappel. Ensuite, dis « liste mes agendas » pour choisir le bon calendrier."
        }
        return try {
            data class Option(val id: Long, val name: String, val account: String)
            val options = mutableListOf<Option>()
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.VISIBLE,
                CalendarContract.Calendars.SYNC_EVENTS
            )
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI, projection, null, null,
                CalendarContract.Calendars.IS_PRIMARY + " DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val accessColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
                val visibleColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
                val syncColumn = cursor.getColumnIndex(CalendarContract.Calendars.SYNC_EVENTS)
                while (cursor.moveToNext()) {
                    if (!cursor.getString(typeColumn).orEmpty().equals("com.google", true)) continue
                    if (cursor.getInt(accessColumn) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                    if (cursor.getInt(visibleColumn) == 0) continue
                    if (syncColumn >= 0 && cursor.getInt(syncColumn) == 0) continue
                    options += Option(
                        cursor.getLong(idColumn),
                        cursor.getString(nameColumn).orEmpty().ifBlank { "Agenda Google" },
                        cursor.getString(accountColumn).orEmpty()
                    )
                }
            }
            if (options.isEmpty()) {
                return "Je ne trouve aucun agenda Google visible, synchronisé et modifiable. Vérifie le compte Google ajouté dans Google Agenda."
            }
            val cleanQuery = normalizeCalendarLabel(requestedName)
            if (cleanQuery.isBlank()) {
                return "Agendas Google disponibles : " + options.joinToString(" ; ") {
                    it.name + " (" + it.account + ")"
                } + ". Pour en choisir un, dis « utilise l'agenda » suivi de son nom."
            }
            val matches = options.filter {
                normalizeCalendarLabel(it.name).contains(cleanQuery) ||
                    normalizeCalendarLabel(it.account).contains(cleanQuery)
            }
            if (matches.size != 1) {
                val list = options.joinToString(" ; ") { it.name + " (" + it.account + ")" }
                return if (matches.isEmpty()) {
                    "Je ne trouve pas un agenda correspondant à « $requestedName ». Agendas disponibles : $list."
                } else {
                    "Plusieurs agendas correspondent à « $requestedName ». Précise le nom du calendrier ou le compte : $list."
                }
            }
            val chosen = matches.single()
            context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE).edit()
                .putLong("preferred_google_calendar_id", chosen.id)
                .putString("preferred_google_calendar_name", chosen.name)
                .putString("preferred_google_calendar_account", chosen.account)
                .apply()
            "Agenda Google sélectionné : ${chosen.name} (${chosen.account}). Les prochains rendez-vous seront enregistrés dans ce calendrier."
        } catch (error: SecurityException) {
            android.util.Log.e("SenshinCalendar", "Lecture des calendriers Google refusée.", error)
            "Android refuse l'accès en lecture à l'agenda. Autorise-le dans les paramètres puis réessaie."
        } catch (error: Exception) {
            android.util.Log.e("SenshinCalendar", "Liste des calendriers Google indisponible.", error)
            "Je n'arrive pas à lire les calendriers Google. Vérifie la synchronisation du compte puis réessaie."
        }
    }

    private fun normalizeCalendarLabel(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9@.]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    /**
     * Creates an event and its requested alerts directly in the primary writable
     * calendar. The caller must first obtain READ_CALENDAR and WRITE_CALENDAR.
     */
    fun insertCalendarEventDirect(context: Context, draft: SenshinCalendarDraft): String {
        data class CalendarTarget(
            val id: Long,
            val name: String,
            val accountName: String,
            val accountType: String,
            val primary: Boolean,
            val syncEnabled: Boolean,
            val maxReminders: Int,
            val allowedReminderMethods: Set<Int>
        )

        if (draft.title.isBlank() || draft.endMillis <= draft.startMillis) {
            return "Le titre ou l'horaire du rendez-vous est invalide. Je n'ai rien enregistré."
        }
        if (context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return "Les autorisations de lecture et d'écriture de l'agenda sont nécessaires. Je n'ai rien enregistré."
        }

        return try {
            val projection = arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                CalendarContract.Calendars.VISIBLE,
                CalendarContract.Calendars.IS_PRIMARY,
                CalendarContract.Calendars.MAX_REMINDERS,
                CalendarContract.Calendars.ALLOWED_REMINDERS,
                CalendarContract.Calendars.SYNC_EVENTS
            )
            val candidates = mutableListOf<CalendarTarget>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                CalendarContract.Calendars.IS_PRIMARY + " DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountNameColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val accountTypeColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val accessColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
                val visibleColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
                val primaryColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)
                val maxColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.MAX_REMINDERS)
                val methodsColumn = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ALLOWED_REMINDERS)
                val syncColumn = cursor.getColumnIndex(CalendarContract.Calendars.SYNC_EVENTS)
                while (cursor.moveToNext()) {
                    val access = cursor.getInt(accessColumn)
                    val accountType = cursor.getString(accountTypeColumn).orEmpty()
                    if (!accountType.equals("com.google", ignoreCase = true) ||
                        access < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR ||
                        cursor.getInt(visibleColumn) == 0
                    ) continue
                    val syncEnabled = syncColumn < 0 || cursor.getInt(syncColumn) != 0
                    if (!syncEnabled) {
                        android.util.Log.d(
                            "SenshinCalendar",
                            "Calendrier Google ignoré car sa synchronisation est désactivée : " +
                                cursor.getString(nameColumn).orEmpty() + " / " +
                                cursor.getString(accountNameColumn).orEmpty() + "."
                        )
                        continue
                    }
                    val methods = cursor.getString(methodsColumn).orEmpty()
                        .split(',')
                        .mapNotNull { it.trim().toIntOrNull() }
                        .toSet()
                    candidates += CalendarTarget(
                        id = cursor.getLong(idColumn),
                        name = cursor.getString(nameColumn).orEmpty().ifBlank { "agenda Google" },
                        accountName = cursor.getString(accountNameColumn).orEmpty(),
                        accountType = accountType,
                        primary = cursor.getInt(primaryColumn) != 0,
                        syncEnabled = syncEnabled,
                        maxReminders = cursor.getInt(maxColumn).coerceAtLeast(0),
                        allowedReminderMethods = methods
                    )
                }
            }

            if (candidates.isEmpty()) {
                return "Aucun calendrier Google visible, synchronisé et modifiable n'est disponible. Je n'ai rien enregistré dans un calendrier local. Ajoute ou synchronise ton compte Google dans Google Agenda, puis réessaie."
            }
            val calendarPreferences = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
            val preferredCalendarId = calendarPreferences.getLong("preferred_google_calendar_id", -1L)
            val preferredCalendar = candidates.firstOrNull { it.id == preferredCalendarId }
            val primaryCandidates = candidates.filter { it.primary }
            val calendar = preferredCalendar ?: when {
                candidates.size == 1 -> candidates.single()
                primaryCandidates.size == 1 -> primaryCandidates.single()
                else -> {
                    val options = candidates.joinToString(" ; ") { it.name + " (" + it.accountName + ")" }
                    return "Plusieurs agendas Google sont disponibles et aucun choix unique n'est enregistré : $options. Dis « liste mes agendas », puis « utilise l'agenda » suivi du nom exact avant de refaire le rendez-vous."
                }
            }
            if (preferredCalendarId != -1L && preferredCalendar == null) {
                calendarPreferences.edit()
                    .remove("preferred_google_calendar_id")
                    .remove("preferred_google_calendar_name")
                    .remove("preferred_google_calendar_account")
                    .apply()
            }

            val reminderMethod = when {
                CalendarContract.Reminders.METHOD_ALERT in calendar.allowedReminderMethods ->
                    CalendarContract.Reminders.METHOD_ALERT
                CalendarContract.Reminders.METHOD_DEFAULT in calendar.allowedReminderMethods ->
                    CalendarContract.Reminders.METHOD_DEFAULT
                else -> null
            }
            val requestedReminders = draft.reminderMinutes.filter { it in 1..525_600 }.distinct()
            val remindersToInsert = if (reminderMethod != null) {
                requestedReminders.take(calendar.maxReminders)
            } else emptyList()

            val eventValues = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendar.id)
                put(CalendarContract.Events.TITLE, draft.title)
                put(CalendarContract.Events.DTSTART, draft.startMillis)
                put(CalendarContract.Events.DTEND, draft.endMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
                put(CalendarContract.Events.EVENT_END_TIMEZONE, ZoneId.systemDefault().id)
                put(CalendarContract.Events.ALL_DAY, 0)
                put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                put(CalendarContract.Events.HAS_ALARM, if (remindersToInsert.isNotEmpty()) 1 else 0)
            }
            val eventUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, eventValues)
                ?: return "Android n'a pas confirmé l'enregistrement de « " + draft.title + " ». Le rendez-vous n'est pas annoncé comme créé."
            val eventId = eventUri.lastPathSegment?.toLongOrNull()
                ?: return "L'agenda a reçu le rendez-vous, mais n'a pas renvoyé son identifiant. Vérifie qu'il apparaît dans ton agenda."

            // Do not announce success merely because insert() returned a URI.
            // Re-read the provider row and check the title, target calendar and times.
            val storedEvent = context.contentResolver.query(
                eventUri,
                arrayOf(
                    CalendarContract.Events._ID,
                    CalendarContract.Events.CALENDAR_ID,
                    CalendarContract.Events.TITLE,
                    CalendarContract.Events.DTSTART,
                    CalendarContract.Events.DTEND
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) false
                else {
                    cursor.getLong(cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)) == eventId &&
                        cursor.getLong(cursor.getColumnIndexOrThrow(CalendarContract.Events.CALENDAR_ID)) == calendar.id &&
                        cursor.getString(cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)).orEmpty() == draft.title &&
                        cursor.getLong(cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)) == draft.startMillis &&
                        cursor.getLong(cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)) == draft.endMillis
                }
            } ?: false
            if (!storedEvent) {
                android.util.Log.e(
                    "SenshinCalendar",
                    "Insertion non vérifiée : URI=" + eventUri + ", calendrier=" + calendar.id + "."
                )
                return "Android a renvoyé un identifiant, mais la relecture de Google Agenda n'a pas confirmé l'événement. Je ne t'annonce pas qu'il est enregistré ; vérifie Agenda avant de réessayer."
            }
            calendarPreferences.edit()
                .putLong("preferred_google_calendar_id", calendar.id)
                .putString("preferred_google_calendar_name", calendar.name)
                .putString("preferred_google_calendar_account", calendar.accountName)
                .apply()
            android.util.Log.i(
                "SenshinCalendar",
                "Événement relu et vérifié : id=" + eventId +
                    ", calendrier=" + calendar.name + " (" + calendar.id + ")" +
                    ", compte Google=" + calendar.accountName +
                    ", synchronisation=" + calendar.syncEnabled + "."
            )
            // Ask Android's Google calendar sync adapter to upload the new local row.
            if (calendar.accountName.isNotBlank()) {
                try {
                    android.content.ContentResolver.requestSync(
                        android.accounts.Account(calendar.accountName, calendar.accountType),
                        CalendarContract.AUTHORITY,
                        android.os.Bundle().apply {
                            putBoolean(android.content.ContentResolver.SYNC_EXTRAS_MANUAL, true)
                            putBoolean(android.content.ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
                        }
                    )
                    android.util.Log.i("SenshinCalendar", "Synchronisation demandée au compte Google " + calendar.accountName + ".")
                } catch (error: Exception) {
                    android.util.Log.w("SenshinCalendar", "Demande de synchronisation Google refusée.", error)
                }
            } else {
                android.util.Log.w(
                    "SenshinCalendar",
                    "Le calendrier Google retourné ne contient pas de nom de compte ; synchronisation automatique ignorée."
                )
            }

            // CalendarContract.Events confirms storage; Instances is the same
            // expanded view used by day/week calendar screens. Check the occurrence.
            fun hasExpandedInstance(): Boolean {
                val rangeStart = draft.startMillis - 60_000L
                val rangeEnd = draft.endMillis + 60_000L
                val instancesUri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .appendPath(rangeStart.toString())
                    .appendPath(rangeEnd.toString())
                    .build()
                return context.contentResolver.query(
                    instancesUri,
                    arrayOf(
                        CalendarContract.Instances.EVENT_ID,
                        CalendarContract.Instances.CALENDAR_ID,
                        CalendarContract.Instances.BEGIN
                    ),
                    CalendarContract.Instances.EVENT_ID + "=? AND " +
                        CalendarContract.Instances.CALENDAR_ID + "=?",
                    arrayOf(eventId.toString(), calendar.id.toString()),
                    null
                )?.use { cursor -> cursor.moveToFirst() } ?: false
            }

            var appearsInInstances = try { hasExpandedInstance() }
                catch (error: Exception) {
                    android.util.Log.w("SenshinCalendar", "Vérification de la vue Instances impossible.", error)
                    false
                }
            if (!appearsInInstances) {
                try { Thread.sleep(250L) } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
                appearsInInstances = try { hasExpandedInstance() }
                    catch (error: Exception) {
                        android.util.Log.w("SenshinCalendar", "Seconde vérification Instances impossible.", error)
                        false
                    }
            }
            if (!appearsInInstances) {
                android.util.Log.w(
                    "SenshinCalendar",
                    "L'événement existe dans Events mais aucune occurrence n'est renvoyée par Instances ; calendrier=" +
                        calendar.id + ", compte=" + calendar.accountName + "."
                )
            }

            val insertedReminders = mutableListOf<Int>()
            remindersToInsert.forEach { minutes ->
                val reminderValues = ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, eventId)
                    put(CalendarContract.Reminders.MINUTES, minutes)
                    put(CalendarContract.Reminders.METHOD, reminderMethod!!)
                }
                try {
                    if (context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues) != null) {
                        insertedReminders += minutes
                    }
                } catch (error: Exception) {
                    android.util.Log.e("SenshinCalendar", "Ajout d'un rappel impossible.", error)
                }
            }

            val dateLabel = java.time.Instant.ofEpochMilli(draft.startMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH:mm", Locale.FRANCE))
            val reminderLabels = insertedReminders.map { minutes ->
                when {
                    minutes % 10_080 == 0 -> "${minutes / 10_080} semaine(s) avant"
                    minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s) avant"
                    minutes % 60 == 0 -> "${minutes / 60} heure(s) avant"
                    else -> "$minutes minutes avant"
                }
            }
            // Google Calendar providers may cap native alerts (MAX_REMINDERS).
            // Keep as many native reminders as permitted and schedule the remainder
            // as independent Senshinia alarms instead of silently dropping them.
            val localResult = CalendarReminderScheduler.schedule(
                context, eventId, draft.title, draft.startMillis,
                requestedReminders.filterNot { it in insertedReminders }
            )
            val nativeLabels = insertedReminders.map { minutes ->
                when {
                    minutes % 10_080 == 0 -> "${minutes / 10_080} semaine(s) avant"
                    minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s) avant"
                    minutes % 60 == 0 -> "${minutes / 60} heure(s) avant"
                    else -> "$minutes minutes avant"
                }
            }
            val localLabels = localResult.scheduledOffsets.map { minutes ->
                when {
                    minutes % 10_080 == 0 -> "${minutes / 10_080} semaine(s) avant"
                    minutes % 1_440 == 0 -> "${minutes / 1_440} jour(s) avant"
                    minutes % 60 == 0 -> "${minutes / 60} heure(s) avant"
                    else -> "$minutes minutes avant"
                }
            }
            val allScheduled = (insertedReminders + localResult.scheduledOffsets).distinct().sorted()
            val summaryParts = mutableListOf<String>()
            if (nativeLabels.isNotEmpty()) {
                summaryParts += "Alertes Google Agenda : ${nativeLabels.joinToString(", ")}."
            }
            if (localLabels.isNotEmpty()) {
                summaryParts += "Alertes supplémentaires Senshinia : ${localLabels.joinToString(", ")}."
            }
            if (!calendar.syncEnabled) {
                summaryParts += "Attention : la synchronisation de ce calendrier Google est désactivée sur Android ; active-la dans les paramètres du compte Google pour retrouver le rendez-vous sur tes autres appareils."
            }
            if (localResult.approximate) {
                summaryParts += "Autorise « Alarmes et rappels » pour Senshinia afin d'améliorer la précision des alertes supplémentaires."
            }
            if (!localResult.notificationsEnabled && localResult.scheduledOffsets.isNotEmpty()) {
                summaryParts += "Attention : les notifications Senshinia sont désactivées dans Android ; les alertes locales ne seront pas visibles tant que tu ne les actives pas."
            }
            if (localResult.failedOffsets.isNotEmpty()) {
                summaryParts += "Préavis non programmés : ${localResult.failedOffsets.joinToString(", ")} minutes."
            }
            if (requestedReminders.isEmpty()) {
                summaryParts += "Aucune alerte n'a été demandée."
            } else if (allScheduled.size == requestedReminders.size) {
                summaryParts += "Tous les préavis demandés sont programmés."
            } else {
                summaryParts += "Certains préavis n'ont pas pu être programmés."
            }
            "Rendez-vous « " + draft.title + " » " +
                (if (appearsInInstances) "vérifié et visible" else "enregistré mais pas encore visible dans la vue agenda") +
                " dans " + calendar.name + " du compte Google " + calendar.accountName +
                " (identifiant " + eventId + "), le " + dateLabel + ". " + summaryParts.joinToString(" ")
        } catch (error: SecurityException) {
            android.util.Log.e("SenshinCalendar", "Accès au calendrier refusé.", error)
            "Android a refusé l'accès à ton agenda. L'enregistrement direct n'a pas été effectué."
        } catch (error: Exception) {
            android.util.Log.e("SenshinCalendar", "Création directe impossible.", error)
            "Je n'ai pas pu enregistrer directement ce rendez-vous. Vérifie ton application d'agenda."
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
    val normalized = normalizeFrenchPhrase(stripReminderLeadTime(text))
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

private fun spokenReminderAmount(value: String): Int? =
    value.toIntOrNull() ?: when (normalizeFrenchPhrase(value)) {
        "un", "une" -> 1
        "deux" -> 2
        "trois" -> 3
        "quatre" -> 4
        "cinq" -> 5
        "six" -> 6
        "sept" -> 7
        "huit" -> 8
        "neuf" -> 9
        "dix" -> 10
        "onze" -> 11
        "treize" -> 13
        "quatorze" -> 14
        "seize" -> 16
        "douze" -> 12
        "quinze" -> 15
        "vingt" -> 20
        "vingt cinq" -> 25
        "trente" -> 30
        "quarante" -> 40
        "quarante cinq" -> 45
        "cinquante" -> 50
        "soixante" -> 60
        "cent" -> 100
        else -> null
    }

private fun reminderLeadTimePattern(): Regex {
    val amount = """(?:\d+|un|une|deux|trois|cinq|sept|dix|douze|quinze|vingt(?: cinq)?|trente|quarante(?: cinq)?|cinquante|soixante|cent)"""
    val unit = """(?:minutes?|mins?|heures?|h|jours?|semaines?)"""
    val separator = """(?:\s*,\s*|\s+et\s+|\s+)"""
    return Regex(
        """(?i)(?:\b(?:rappel|alerte|rappelle(?:[- ]moi)?|pr[eé]viens(?:[- ]moi)?)\b\s*)?$amount\s*$unit(?:$separator$amount\s*$unit)*\s+avant\b.*$"""
    )
}

/** Remove only a genuine lead-time suffix; preserve the task after the word "rappel". */
private fun stripReminderLeadTime(text: String): String {
    val match = reminderLeadTimePattern().findAll(text).lastOrNull() ?: return text
    return text.substring(0, match.range.first).trim().ifBlank { text }
}

fun parseSpokenCalendarReminderOffsets(text: String): List<Int> {
    val normalized = normalizeFrenchPhrase(text)
    val amount = """(?:\d+|un|une|deux|trois|quatre|cinq|six|sept|huit|neuf|dix|onze|douze|treize|quatorze|quinze|seize|vingt(?: cinq)?|trente|quarante(?: cinq)?|cinquante|soixante|cent)"""
    val unit = """(?:minutes?|mins?|heures?|h|jours?|semaines?)"""
    val pattern = Regex("""($amount)\s*($unit)""")
    return pattern.findAll(normalized).mapNotNull { match ->
        val value = spokenReminderAmount(match.groupValues[1]) ?: return@mapNotNull null
        val unitValue = match.groupValues[2]
        val minutes = when {
            unitValue.startsWith("semaine") -> value * 10_080
            unitValue.startsWith("jour") -> value * 1_440
            unitValue == "h" || unitValue.startsWith("heure") -> value * 60
            else -> value
        }
        minutes.takeIf { it in 1..525_600 }
    }.distinct().toList()
}

fun parseCalendarReminderOffsets(text: String): List<Int> {
    val normalized = normalizeFrenchPhrase(text)
    if (Regex("""\b(?:sans rappel|pas de rappel|aucun rappel)\b""").containsMatchIn(normalized)) {
        return emptyList()
    }
    val suffix = reminderLeadTimePattern().findAll(normalized).lastOrNull()
        ?: return listOf(15)
    val amount = """(?:\d+|un|une|deux|trois|cinq|sept|dix|douze|quinze|vingt(?: cinq)?|trente|quarante(?: cinq)?|cinquante|soixante|cent)"""
    val unit = """(?:minutes?|mins?|heures?|h|jours?|semaines?)"""
    val pattern = Regex("""($amount)\s*($unit)""")
    val offsets = pattern.findAll(suffix.value).mapNotNull { match ->
        val value = spokenReminderAmount(match.groupValues[1]) ?: return@mapNotNull null
        val unitValue = match.groupValues[2]
        val minutes = when {
            unitValue.startsWith("semaine") -> value * 10_080
            unitValue.startsWith("jour") -> value * 1_440
            unitValue == "h" || unitValue.startsWith("heure") -> value * 60
            else -> value
        }
        minutes.takeIf { it in 1..525_600 }
    }.distinct().toList()
    return offsets.ifEmpty { listOf(15) }
}

fun parseCalendarEventRequest(text: String): SenshinCalendarDraft? {
    val cleanForDateTime = stripReminderLeadTime(text)
    val start = parseFrenchDateTimeMillis(cleanForDateTime) ?: return null
    val reminders = parseCalendarReminderOffsets(text)
    var title = cleanForDateTime
        .replace(
            Regex("""(?i)^(?:ajoute|crée|cree|planifie|programme|inscris|mets|met|rappelle)(?:-moi|\s+moi)?\s+(?:(?:un|une)\s+)?(?:événement|evenement|rendez[- ]vous|rdv|rappel)?\s*"""),
            ""
        )
        .replace(Regex("""(?i)^(?:dans|à|a)\s+(?:mon|l')?\s*agenda\s*"""), "")
        .replace(Regex("""(?i)\b(?:matin|matinee|soir|soiree|apres midi)\b"""), " ")
        .replace(Regex("""(?i)\s+(?:s'il te plaît|s il te plait|stp|svp)$"""), "")
    val dateTimePatterns = listOf(
        Regex("""(?i)\b(?:aujourd'hui|aujourd hui|demain|après-demain|apres-demain|apres demain|lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\b"""),
        Regex("""(?i)\b(?:le )?\d{1,2}(?:er)?\s+(?:janvier|février|fevrier|mars|avril|mai|juin|juillet|août|aout|septembre|octobre|novembre|décembre|decembre)\b"""),
        Regex("""(?i)\b(?:le )?\d{1,2}/\d{1,2}(?:/\d{4})?\b"""),
        Regex("""(?i)(?:à|a|vers)?\s*\b(?:[01]?\d|2[0-3])\s*(?:h|:|heures?)\s*[0-5]?\d?\b""")
    )
    dateTimePatterns.forEach { pattern -> title = title.replace(pattern, " ") }
    title = title.replace(Regex("""(?i)^\s*(?:pour|à|a|le|de)\s+"""), " ")
        .replace(Regex("""[^\p{L}\p{N}' -]+"""), " ")
        .trim(' ', '-', ',', '.', ':')
        .replace(Regex("""\s+"""), " ")
    if (title.isBlank()) title = "Rendez-vous"
    return SenshinCalendarDraft(title, start, start + 60L * 60L * 1000L, reminders)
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
