// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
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
        @Volatile private var runningInstance: HeadsetButtonService? = null

        fun suppressProgrammaticMediaCallbacks(durationMs: Long = 1_800L) {
            suppressMediaTapCallbacksUntil = android.os.SystemClock.uptimeMillis() + durationMs
        }

        /**
         * Sends a media command to the external player, temporarily yielding
         * Senshinia's own media session so the synthetic key cannot be swallowed
         * by Senshinia's headset listener.
         */
        fun dispatchMediaKeyToExternalPlayer(context: Context, keyCode: Int): Boolean {
            val service = runningInstance
            if (service != null && !service.serviceDestroyed) {
                return service.dispatchMediaKeyToExternalPlayer(keyCode)
            }
            return try {
                val audioManager = context.getSystemService(AudioManager::class.java) ?: return false
                suppressProgrammaticMediaCallbacks()
                val now = android.os.SystemClock.uptimeMillis()
                audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                audioManager.dispatchMediaKeyEvent(KeyEvent(now, now + 20L, KeyEvent.ACTION_UP, keyCode, 0))
                true
            } catch (error: Exception) {
                Log.w(TAG, "Impossible d'envoyer la commande au lecteur externe.", error)
                false
            }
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
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var mediaKeySessionListener: MediaSessionManager.OnMediaKeyEventSessionChangedListener? = null
    private var forwardingSingleTap = false
    private var promotionInProgress = false
    private var lastSessionPromotionAt = 0L
    private var pendingSingleTap: Runnable? = null
    private var lastWakeAt = 0L
    private var headsetHoldDownTime = 0L
    private var emergencyHoldTriggered = false
    private var lastEmergencyHandledDownTime = 0L
    private var pendingEmergencyHold: Runnable? = null
    @Volatile private var serviceDestroyed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        runningInstance = this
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
                if (event.action != KeyEvent.ACTION_DOWN) return handledKey
                if (isEmergencyHoldKey(event.keyCode)) {
                    // Android may repeat ACTION_DOWN while the physical button is held.
                    // Keep the first downTime and evaluate elapsed duration on each repeat.
                    if (headsetHoldDownTime != event.downTime) {
                        beginEmergencyHold(event)
                    } else if (event.eventTime - event.downTime >= HEADSET_EMERGENCY_HOLD_MS) {
                        triggerEmergencyHold(event.downTime, "répétition DOWN après deux secondes")
                    }
                }
                if (event.repeatCount != 0) return handledKey
                when (event.keyCode) {
                    KeyEvent.KEYCODE_VOICE_ASSIST -> {
                        // Defer this key until release too: some Bluetooth firmwares
                        // report the Assistant mapping instead of PLAY_PAUSE on a hold.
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
                if (isProgrammaticMediaCallbackSuppressed()) return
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
        registerMediaSessionPriorityMonitor()
        Log.i(TAG, "Session écouteurs active, indépendante du mot de réveil.")
    }

    /**
     * Android routes headset keys to one media-key session. When Spotify takes
     * that role, Senshinia re-promotes its listener so it can distinguish a short
     * click from a held button, then forwards short clicks to the external player.
     * This requires Senshinia's notification-listener access on stock Android.
     */
    private fun registerMediaSessionPriorityMonitor() {
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        mediaSessionManager = manager
        val listenerComponent = ComponentName(this, SenshinMediaNotificationListener::class.java)

        val activeListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            if (serviceDestroyed || forwardingSingleTap) return@OnActiveSessionsChangedListener
            val externalPlaying = controllers.orEmpty().any { controller ->
                controller.packageName != packageName &&
                    (controller.playbackState?.state == PlaybackState.STATE_PLAYING ||
                        controller.playbackState?.state == PlaybackState.STATE_BUFFERING)
            }
            if (externalPlaying) {
                handler.postDelayed({
                    ensureSenshinMediaKeyPriority("lecteur externe actif")
                }, 120L)
            }
        }

        try {
            manager.addOnActiveSessionsChangedListener(activeListener, listenerComponent, handler)
            activeSessionsListener = activeListener
            val current = manager.getActiveSessions(listenerComponent)
            if (current.any {
                    it.packageName != packageName &&
                        (it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                            it.playbackState?.state == PlaybackState.STATE_BUFFERING)
                }
            ) {
                handler.postDelayed({ ensureSenshinMediaKeyPriority("lecteur déjà actif") }, 120L)
            }
        } catch (error: SecurityException) {
            EmergencySupport.recordHeadsetEvent(
                this,
                "Accès aux sessions média manquant : autorise Senshinia dans Accès aux notifications."
            )
            Log.w(TAG, "Accès aux sessions média requis pour recevoir les boutons avant Spotify.", error)
        } catch (error: Exception) {
            Log.w(TAG, "Surveillance des sessions média indisponible.", error)
        }

        if (Build.VERSION.SDK_INT >= 33) {
            val keyListener = MediaSessionManager.OnMediaKeyEventSessionChangedListener { ownerPackage, _ ->
                if (serviceDestroyed) return@OnMediaKeyEventSessionChangedListener
                EmergencySupport.recordHeadsetEvent(
                    this,
                    "Session propriétaire des boutons média Android : ${ownerPackage.ifBlank { "aucune" }}."
                )
                if (ownerPackage.isNotBlank() && ownerPackage != packageName && !forwardingSingleTap) {
                    handler.postDelayed({
                        ensureSenshinMediaKeyPriority("Android a confié les boutons à $ownerPackage")
                    }, 120L)
                }
            }
            try {
                manager.addOnMediaKeyEventSessionChangedListener(mainExecutor, keyListener)
                mediaKeySessionListener = keyListener
                val currentOwner = manager.mediaKeyEventSessionPackageName
                if (currentOwner.isNotBlank() && currentOwner != packageName) {
                    handler.postDelayed({
                        ensureSenshinMediaKeyPriority("session média initiale : $currentOwner")
                    }, 120L)
                }
            } catch (error: SecurityException) {
                EmergencySupport.recordHeadsetEvent(
                    this,
                    "Android refuse la lecture du propriétaire des boutons média : accès notifications à activer."
                )
                Log.w(TAG, "Accès notification requis pour suivre le propriétaire des touches média.", error)
            } catch (error: Exception) {
                Log.w(TAG, "Impossible de suivre le propriétaire des boutons média.", error)
            }
        }
    }

    private fun ensureSenshinMediaKeyPriority(reason: String) {
        if (serviceDestroyed || forwardingSingleTap || promotionInProgress) return
        val session = mediaSession ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastSessionPromotionAt < 1_000L) return

        val manager = mediaSessionManager ?: getSystemService(MediaSessionManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (manager.mediaKeyEventSessionPackageName == packageName) return
            } catch (error: SecurityException) {
                Log.w(TAG, "Impossible de vérifier le propriétaire actuel des boutons média.", error)
            }
        }

        promotionInProgress = true
        lastSessionPromotionAt = now
        try {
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
            session.isActive = false
            session.isActive = true
            Log.i(TAG, "Session Senshinia repassée prioritaire : $reason")
            EmergencySupport.recordHeadsetEvent(this, "Senshinia a repris la priorité des boutons média après : $reason.")
        } catch (error: Exception) {
            Log.w(TAG, "Impossible de reprendre la priorité des boutons média.", error)
        } finally {
            handler.postDelayed({ promotionInProgress = false }, 250L)
        }
    }

    private fun dispatchMediaKeyToExternalPlayer(keyCode: Int): Boolean {
        val audioManager = getSystemService(AudioManager::class.java) ?: return false
        val session = mediaSession
        forwardingSingleTap = true
        suppressProgrammaticMediaCallbacks(1_800L)
        try {
            // Yield the current media-key role before sending the synthetic event.
            session?.isActive = false
            val now = android.os.SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now + 20L, KeyEvent.ACTION_UP, keyCode, 0))
            handler.postDelayed({
                if (!serviceDestroyed) {
                    try {
                        session?.isActive = true
                    } catch (error: Exception) {
                        Log.w(TAG, "Impossible de réactiver la session écouteurs.", error)
                    }
                    forwardingSingleTap = false
                    ensureSenshinMediaKeyPriority("après transmission d'une commande média")
                } else {
                    forwardingSingleTap = false
                }
            }, 350L)
            return true
        } catch (error: Exception) {
            forwardingSingleTap = false
            try { session?.isActive = true } catch (_: Exception) { }
            Log.w(TAG, "Impossible d'envoyer la commande au lecteur externe.", error)
            return false
        }
    }

    private fun isEmergencyHoldKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOICE_ASSIST ||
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
        val trigger = Runnable { triggerEmergencyHold(downTime, "temporisation après ACTION_DOWN") }
        pendingEmergencyHold = trigger
        val elapsed = (event.eventTime - downTime).coerceAtLeast(0L)
        handler.postDelayed(trigger, (HEADSET_EMERGENCY_HOLD_MS - elapsed).coerceAtLeast(0L))
    }

    private fun triggerEmergencyHold(downTime: Long, detectionPath: String) {
        if (headsetHoldDownTime != downTime || emergencyHoldTriggered) return
        emergencyHoldTriggered = true
        cancelPendingSingleTap()
        lastEmergencyHandledDownTime = downTime
        EmergencySupport.recordHeadsetEvent(
            this,
            "HeadsetButtonService : maintien détecté après deux secondes ($detectionPath)."
        )
        Log.w(TAG, "Maintien de deux secondes du bouton des écouteurs détecté ($detectionPath).")
        EmergencySupport.triggerSilentEmergency(
            this,
            "maintien deux secondes du bouton pause des écouteurs"
        )
        handler.postDelayed({
            if (headsetHoldDownTime == downTime && emergencyHoldTriggered) cancelEmergencyHold()
        }, 10_000L)
    }

    private fun finishEmergencyHold(event: KeyEvent) {
        val heldFor = (event.eventTime - event.downTime).coerceAtLeast(0L)
        val wasAlreadyTriggered = emergencyHoldTriggered
        if (heldFor >= HEADSET_EMERGENCY_HOLD_MS && !wasAlreadyTriggered) {
            triggerEmergencyHold(event.downTime, "durée mesurée à ACTION_UP")
        } else if (!wasAlreadyTriggered) {
            // A normal short press keeps media control; a single next-track key
            // retains its previous shortcut to open Senshinia.
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT ->
                    openSenshin("appui sur piste suivante des écouteurs")
                KeyEvent.KEYCODE_VOICE_ASSIST ->
                    openSenshin("appui court sur le raccourci Assistant des écouteurs")
                else -> registerPlayPauseTap(event.keyCode)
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
        dispatchMediaKeyToExternalPlayer(keyCode)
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
            try { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) } catch (_: Exception) { }
        }
        mediaKeySessionListener?.let { listener ->
            if (Build.VERSION.SDK_INT >= 33) {
                try { mediaSessionManager?.removeOnMediaKeyEventSessionChangedListener(listener) } catch (_: Exception) { }
            }
        }
        activeSessionsListener = null
        mediaKeySessionListener = null
        mediaSessionManager = null
        mediaSession?.let {
            try { it.isActive = false } catch (_: Exception) {}
            try { it.release() } catch (_: Exception) {}
        }
        mediaSession = null
        forwardingSingleTap = false
        if (runningInstance === this) runningInstance = null
        super.onDestroy()
    }
}
