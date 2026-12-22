package fr.senshin.ia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Receives Bluetooth headset media buttons independently from the experimental wake-word
 * microphone service. A double tap (Android's MEDIA_NEXT mapping or two headset-hook events)
 * opens the ordinary Senshin activity, which then starts the in-app speech recognizer.
 */
class HeadsetButtonService : Service() {
    companion object {
        private const val TAG = "SenshinHeadset"
        private const val CHANNEL_ID = "senshin_headset_controls"
        private const val NOTIFICATION_ID = 2711
        private const val DOUBLE_TAP_WINDOW_MS = 500L
        private const val HEADSET_EMERGENCY_HOLD_MS = 2_000L
        @Volatile private var suppressMediaTapCallbacksUntil = 0L

        fun suppressProgrammaticMediaCallbacks(durationMs: Long = 1_200L) {
            suppressMediaTapCallbacksUntil = android.os.SystemClock.uptimeMillis() + durationMs
        }

        fun isProgrammaticMediaCallbackSuppressed(): Boolean =
            android.os.SystemClock.uptimeMillis() < suppressMediaTapCallbacksUntil

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, HeadsetButtonService::class.java).setAction(Intent.ACTION_RUN)
            )
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var mediaSession: MediaSession? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private val priorityAdjustedForPackages = mutableSetOf<String>()
    private var forwardingSingleTap = false
    private var pendingSingleTap: Runnable? = null
    private var lastWakeAt = 0L
    private var headsetHoldDownTime = 0L
    private var emergencyHoldTriggered = false
    private var lastEmergencyHandledDownTime = 0L
    private var pendingEmergencyHold: Runnable? = null
    @Volatile private var serviceDestroyed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            ensureMediaSession()
        } catch (error: Exception) {
            Log.e(TAG, "Impossible de démarrer la réception Bluetooth.", error)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun ensureMediaSession() {
        if (mediaSession != null) return
        val openApp = PendingIntent.getActivity(
            this,
            2711,
            Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val session = MediaSession(this, "SenshiniaHeadsetButtons")
        session.setSessionActivity(openApp)
        session.setFlags(
            MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        session.setCallback(object : MediaSession.Callback() {
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                if (mediaButtonIntent.action != Intent.ACTION_MEDIA_BUTTON) {
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }
                val event = if (Build.VERSION.SDK_INT >= 33) {
                    mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT) as? KeyEvent
                } ?: return super.onMediaButtonEvent(mediaButtonIntent)

                // Do not mistake Senshinia's own global MEDIA_PAUSE command for a
                // physical headset press or a two-second emergency hold.
                if (isProgrammaticMediaCallbackSuppressed()) return true

                val device = InputDevice.getDevice(event.deviceId)
                val actionLabel = if (event.action == KeyEvent.ACTION_DOWN) "DOWN" else if (event.action == KeyEvent.ACTION_UP) "UP" else event.action.toString()
                val eventHoldMs = (event.eventTime - event.downTime).coerceAtLeast(0L)
                EmergencySupport.recordHeadsetEvent(
                    this@HeadsetButtonService,
                    "KeyEvent " + KeyEvent.keyCodeToString(event.keyCode) +
                        " " + actionLabel + " ; durée visible=" + eventHoldMs +
                        " ms ; répétition=" + event.repeatCount +
                        " ; périphérique=" + (device?.name ?: "inconnu") +
                        " ; ID=" + event.deviceId
                )

                val handledKey = event.keyCode == KeyEvent.KEYCODE_VOICE_ASSIST ||
                    event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ||
                    event.keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                    event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                    event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
                    event.keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE
                if (event.action == KeyEvent.ACTION_UP) {
                    if (isEmergencyHoldKey(event.keyCode)) {
                        if (event.downTime == lastEmergencyHandledDownTime) {
                            cancelEmergencyHold()
                        } else {
                            finishEmergencyHold(event)
                        }
                    }
                    return handledKey
                }
                if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return handledKey

                if (isEmergencyHoldKey(event.keyCode)) beginEmergencyHold(event)
                when (event.keyCode) {
                    KeyEvent.KEYCODE_VOICE_ASSIST -> {
                        openSenshin("commande Assistant des écouteurs")
                        return true
                    }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        // Some earbuds emit MEDIA_NEXT when their multifunction
                        // button is held. Defer the single action until release.
                        return true
                    }
                    KeyEvent.KEYCODE_HEADSETHOOK,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        // Defer short-click handling until ACTION_UP so a two-second
                        // hold cannot also send an early Spotify play/pause command.
                        return true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        // Pause/play buttons can be reported with distinct key codes.
                        // Defer all single-tap behaviour to release.
                        return true
                    }
                }
                return super.onMediaButtonEvent(mediaButtonIntent)
            }

            override fun onPlay() {
                EmergencySupport.recordHeadsetEvent(this@HeadsetButtonService, "Callback MediaSession onPlay() reçu ; aucun temps de maintien disponible.")
                // Some headset/Android combinations deliver callbacks instead of raw key events.
                if (headsetHoldDownTime == 0L && !isProgrammaticMediaCallbackSuppressed()) {
                    registerPlayPauseTap(KeyEvent.KEYCODE_MEDIA_PLAY)
                }
            }

            override fun onPause() {
                EmergencySupport.recordHeadsetEvent(this@HeadsetButtonService, "Callback MediaSession onPause() reçu ; aucun temps de maintien disponible.")
                if (headsetHoldDownTime == 0L && !isProgrammaticMediaCallbackSuppressed()) {
                    registerPlayPauseTap(KeyEvent.KEYCODE_MEDIA_PAUSE)
                }
            }

            override fun onSkipToNext() {
                EmergencySupport.recordHeadsetEvent(this@HeadsetButtonService, "Callback MediaSession onSkipToNext() reçu ; aucun temps de maintien disponible.")
                cancelPendingSingleTap()
                if (headsetHoldDownTime == 0L) {
                    openSenshin("double appui Bluetooth")
                } else {
                    Log.i(TAG, "Action piste suivante différée pendant la détection d'un maintien long.")
                }
            }
        }, handler)

        val audioManager = getSystemService(AudioManager::class.java)
        val playing = audioManager?.isMusicActive == true
        session.setPlaybackState(
            PlaybackState.Builder()
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    0L,
                    if (playing) 1f else 0f
                )
                .setActions(
                    PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT
                )
                .build()
        )
        session.isActive = true
        mediaSession = session
        registerSessionPriorityMonitor()
        Log.i(TAG, "Session écouteurs active, indépendante du mot de réveil.")
    }

    /**
     * Spotify or another player can become the newest media session after Senshinia
     * starts. When a new external session begins playback, re-promote Senshinia's
     * button listener once for that player so raw DOWN/UP events (and their hold
     * duration) have a chance to reach this service. A single tap is still forwarded
     * to the player below. Some headset firmware bypasses Android media sessions;
     * that case remains visible in the diagnostic and cannot be fixed by app code.
     */
    private fun registerSessionPriorityMonitor() {
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        val listenerComponent = ComponentName(this, SenshinMediaNotificationListener::class.java)
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            if (serviceDestroyed || forwardingSingleTap) return@OnActiveSessionsChangedListener
            val sessions = controllers.orEmpty()
            val activeExternalPlayers = sessions
                .filter { it.packageName != packageName }
                .filter {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                        it.playbackState?.state == PlaybackState.STATE_BUFFERING
                }
                .map { it.packageName }
                .toSet()
            priorityAdjustedForPackages.retainAll(activeExternalPlayers)
            val ownIndex = sessions.indexOfFirst {
                it.packageName == packageName && it.tag == "SenshiniaHeadsetButtons"
            }
            val newlyActivePlayers = activeExternalPlayers - priorityAdjustedForPackages
            if (newlyActivePlayers.isNotEmpty()) {
                priorityAdjustedForPackages.addAll(newlyActivePlayers)
                promoteHeadsetSession()
            } else if (activeExternalPlayers.isNotEmpty() && ownIndex < 0) {
                Log.w(TAG, "Session Senshinia absente de la liste des sessions média actives.")
            }
        }
        try {
            manager.addOnActiveSessionsChangedListener(listener, listenerComponent, handler)
            activeSessionsListener = listener
            // Also handle a player that was already running before this service started.
            val current = manager.getActiveSessions(listenerComponent)
            if (current.any {
                    it.packageName != packageName &&
                        (it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                            it.playbackState?.state == PlaybackState.STATE_BUFFERING)
                }
            ) {
                promoteHeadsetSession()
            }
        } catch (error: SecurityException) {
            Log.w(TAG, "L'accès aux sessions média est requis pour donner la priorité au bouton des écouteurs.", error)
        } catch (error: Exception) {
            Log.w(TAG, "Surveillance des sessions média indisponible.", error)
        }
    }

    private fun promoteHeadsetSession() {
        if (forwardingSingleTap || serviceDestroyed) return
        val session = mediaSession ?: return
        try {
            session.isActive = false
            session.isActive = true
            Log.i(TAG, "Session Senshinia repassée prioritaire après l'activation d'un lecteur média.")
        } catch (error: Exception) {
            Log.w(TAG, "Impossible de réactiver la session écouteurs Senshinia.", error)
        }
    }

    private fun isEmergencyHoldKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
            keyCode == KeyEvent.KEYCODE_MEDIA_NEXT

    private fun beginEmergencyHold(event: KeyEvent) {
        cancelEmergencyHold()
        val downTime = event.downTime
        headsetHoldDownTime = downTime
        emergencyHoldTriggered = false
        val trigger = Runnable {
            if (headsetHoldDownTime == downTime && !emergencyHoldTriggered) {
                emergencyHoldTriggered = true
                cancelPendingSingleTap()
                lastEmergencyHandledDownTime = downTime
                Log.w(TAG, "Maintien de deux secondes du bouton pause/piste des écouteurs détecté.")
                EmergencySupport.triggerSilentEmergency(
                    this@HeadsetButtonService,
                    "maintien deux secondes du bouton pause des écouteurs"
                )
                // Some earbuds disconnect before Android sends ACTION_UP.
                // Clear the stuck hold after a short grace period, while keeping
                // its downTime guarded so a late ACTION_UP cannot trigger twice.
                handler.postDelayed({
                    if (headsetHoldDownTime == downTime && emergencyHoldTriggered) {
                        cancelEmergencyHold()
                    }
                }, 10_000L)
            }
        }
        pendingEmergencyHold = trigger
        val elapsed = (event.eventTime - downTime).coerceAtLeast(0L)
        handler.postDelayed(trigger, (HEADSET_EMERGENCY_HOLD_MS - elapsed).coerceAtLeast(0L))
    }

    private fun finishEmergencyHold(event: KeyEvent) {
        val heldFor = (event.eventTime - event.downTime).coerceAtLeast(0L)
        val wasAlreadyTriggered = emergencyHoldTriggered
        if (heldFor >= HEADSET_EMERGENCY_HOLD_MS && !wasAlreadyTriggered) {
            emergencyHoldTriggered = true
            lastEmergencyHandledDownTime = event.downTime
            cancelPendingSingleTap()
            Log.w(TAG, "Maintien de deux secondes détecté à la libération du bouton écouteur.")
            EmergencySupport.triggerSilentEmergency(
                this,
                "maintien deux secondes du bouton pause des écouteurs"
            )
        } else if (!wasAlreadyTriggered) {
            // A normal short press keeps media control; a single next-track key
            // retains its previous shortcut to open Senshinia.
            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
                openSenshin("appui sur piste suivante des écouteurs")
            } else {
                registerPlayPauseTap(event.keyCode)
            }
        }
        cancelEmergencyHold()
    }

    private fun cancelEmergencyHold() {
        pendingEmergencyHold?.let(handler::removeCallbacks)
        pendingEmergencyHold = null
        headsetHoldDownTime = 0L
        emergencyHoldTriggered = false
    }

    private fun registerPlayPauseTap(singleTapKeyCode: Int = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
        val existing = pendingSingleTap
        if (existing != null) {
            handler.removeCallbacks(existing)
            pendingSingleTap = null
            openSenshin("double appui Bluetooth")
            return
        }
        val singleTap = Runnable {
            pendingSingleTap = null
            // Delay the first play/pause callback briefly: a second tap opens Senshin instead.
            forwardSingleTap(singleTapKeyCode)
        }
        pendingSingleTap = singleTap
        handler.postDelayed(singleTap, DOUBLE_TAP_WINDOW_MS)
    }

    private fun cancelPendingSingleTap() {
        pendingSingleTap?.let(handler::removeCallbacks)
        pendingSingleTap = null
    }

    private fun forwardSingleTap(keyCode: Int) {
        val session = mediaSession ?: return
        forwardingSingleTap = true
        try {
            session.isActive = false
            val audioManager = getSystemService(AudioManager::class.java)
            if (audioManager != null) {
                val down = android.os.SystemClock.uptimeMillis()
                audioManager.dispatchMediaKeyEvent(KeyEvent(down, down, KeyEvent.ACTION_DOWN, keyCode, 0))
                audioManager.dispatchMediaKeyEvent(KeyEvent(down, down + 1L, KeyEvent.ACTION_UP, keyCode, 0))
            }
        } catch (error: Exception) {
            Log.w(TAG, "Impossible de transmettre l'appui simple au lecteur musical.", error)
        } finally {
            handler.postDelayed({
                if (!serviceDestroyed) {
                    session.isActive = true
                    val playing = getSystemService(AudioManager::class.java)?.isMusicActive == true
                    session.setPlaybackState(
                        PlaybackState.Builder()
                            .setState(
                                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                                0L,
                                if (playing) 1f else 0f
                            )
                            .setActions(
                                PlaybackState.ACTION_PLAY_PAUSE or
                                    PlaybackState.ACTION_PLAY or
                                    PlaybackState.ACTION_PAUSE or
                                    PlaybackState.ACTION_SKIP_TO_NEXT
                            )
                            .build()
                    )
                }
                forwardingSingleTap = false
            }, 250L)
        }
    }

    private fun openSenshin(source: String) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastWakeAt < 1_000L) return
        lastWakeAt = now
        cancelPendingSingleTap()
        Log.i(TAG, "Ouverture directe de Senshin depuis les écouteurs : $source")
        val launch = Intent(this, MainActivity::class.java).apply {
            // ACTION_MAIN is deliberate: do not invoke Android's assistant settings/session UI.
            action = MainActivity.ACTION_HEADSET_VOICE
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            startActivity(launch)
        } catch (error: Exception) {
            Log.e(TAG, "Android a bloqué l'ouverture directe de Senshin.", error)
            showLaunchNotification()
        }
    }

    private fun showLaunchNotification() {
        val pending = PendingIntent.getActivity(
            this,
            2712,
            Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_HEADSET_VOICE
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(MainActivity.EXTRA_START_VOICE, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Senshin IA")
            .setContentText("Appui des écouteurs détecté. Appuie ici pour ouvrir le microphone.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Commandes des écouteurs Senshin",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Maintient la réception du double appui des écouteurs Bluetooth."
                }
            )
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            2713,
            Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Senshin IA — écouteurs prêts")
            .setContentText("Double appui sur tes écouteurs pour ouvrir directement le micro.")
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onDestroy() {
        serviceDestroyed = true
        cancelPendingSingleTap()
        cancelEmergencyHold()
        activeSessionsListener?.let { listener ->
            try {
                getSystemService(MediaSessionManager::class.java)
                    ?.removeOnActiveSessionsChangedListener(listener)
            } catch (error: Exception) {
                Log.w(TAG, "Impossible de retirer l'écouteur des sessions média.", error)
            }
        }
        activeSessionsListener = null
        mediaSession?.let {
            try { it.isActive = false } catch (_: Exception) {}
            try { it.release() } catch (_: Exception) {}
        }
        mediaSession = null
        forwardingSingleTap = false
        super.onDestroy()
    }
}
