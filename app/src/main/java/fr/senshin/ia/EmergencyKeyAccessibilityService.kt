// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
package fr.senshin.ia

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Primary physical emergency shortcut: hold the phone's Volume Up key for five seconds.
 *
 * While the phone's own Recorder is open, this service also performs one bounded attempt
 * to press its visible Record button. The same accessibility channel can press the visible
 * Stop button as a fallback when a notification action is unavailable.
 */
class EmergencyKeyAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "SenshinEmergencyKey"
        private const val VOLUME_UP_HOLD_MS = 5_000L
        private val recorderPackages = setOf(
            "com.android.soundrecorder",
            "com.miui.soundrecorder"
        )

        @Volatile
        private var activeInstance: EmergencyKeyAccessibilityService? = null

        /**
         * Fallback for an explicit voice stop command. The normal path first uses the
         * Recorder's notification action; this path only clicks a visible Stop control.
         */
        fun requestRecorderStopFromVisibleUi(): Boolean {
            val service = activeInstance ?: return false
            if (Looper.myLooper() == Looper.getMainLooper()) {
                return service.clickVisibleRecorderStop()
            }
            val result = AtomicBoolean(false)
            val latch = CountDownLatch(1)
            service.handler.post {
                try {
                    result.set(service.clickVisibleRecorderStop())
                } finally {
                    latch.countDown()
                }
            }
            return try {
                latch.await(800L, TimeUnit.MILLISECONDS) && result.get()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var heldDownTime = 0L
    private var triggeredForThisHold = false
    private var pendingTrigger: Runnable? = null
    private var recorderStartAttempted = false
    private var recorderStartAttempts = 0
    private var pendingRecorderStart: Runnable? = null
    private var lastRecorderStartAttemptAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        serviceInfo = serviceInfo.apply {
            flags = flags or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        EmergencySupport.recordHeadsetEvent(
            this,
            "Filtre d'accessibilité connecté : raccourci d'urgence Volume + cinq secondes prêt."
        )
        Log.i(TAG, "Raccourci d'urgence Volume + cinq secondes prêt.")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_VOLUME_UP) return false

        val actionLabel = when (event.action) {
            KeyEvent.ACTION_DOWN -> "DOWN"
            KeyEvent.ACTION_UP -> "UP"
            else -> event.action.toString()
        }
        val heldFor = (event.eventTime - event.downTime).coerceAtLeast(0L)
        EmergencySupport.recordHeadsetEvent(
            this,
            "Touche téléphone VOLUME_UP " + actionLabel +
                " ; durée visible=" + heldFor + " ms ; répétition=" +
                event.repeatCount + " ; périphérique=" + event.deviceId + "."
        )

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (heldDownTime != event.downTime) {
                    beginVolumeHold(event)
                } else if (heldFor >= VOLUME_UP_HOLD_MS) {
                    triggerVolumeHold(event.downTime, "répétition DOWN après cinq secondes")
                }
            }
            KeyEvent.ACTION_UP -> {
                if (event.downTime == heldDownTime) {
                    if (heldFor >= VOLUME_UP_HOLD_MS) {
                        triggerVolumeHold(event.downTime, "durée mesurée à ACTION_UP")
                    }
                    resetHold()
                }
            }
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (tryHandlePendingDialerCall(event)) return
        val recordingActive = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
            .getBoolean("recorder_active", false)
        if (!recordingActive) {
            resetRecorderAutomation()
            return
        }
        val packageName = event.packageName?.toString() ?: return
        val expectedPackage = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
            .getString("recorder_package", "").orEmpty()
        if (expectedPackage.isNotBlank()) {
            if (packageName != expectedPackage) return
        } else if (packageName !in recorderPackages) {
            return
        }
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return
        if (recorderStartAttempted || recorderStartAttempts >= 12 ||
            pendingRecorderStart != null
        ) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastRecorderStartAttemptAt < 500L) return
        val retry = Runnable {
            pendingRecorderStart = null
            attemptRecorderAutoStart()
        }
        pendingRecorderStart = retry
        handler.postDelayed(retry, 350L)
    }


    private var dialerClickAttempts = 0
    private var pendingDialerClick: Runnable? = null

    /**
     * Click only in the selected default Phone app, after the exact armed
     * number and a recognizable visible Call button are both exposed.
     * No coordinate-based blind taps are used.
     */
    private fun tryHandlePendingDialerCall(event: AccessibilityEvent): Boolean {
        val expectedNumber = EmergencySupport.pendingDialerAutoCallNumber(this) ?: run {
            resetDialerClickAutomation()
            return false
        }
        val packageName = event.packageName?.toString() ?: return false
        val defaultDialer = try {
            getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage
        } catch (_: Exception) { null }
        if (defaultDialer.isNullOrBlank() || packageName != defaultDialer) return false
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return false
        if (pendingDialerClick != null) return true
        val retry = Runnable {
            pendingDialerClick = null
            attemptDialerCallClick(expectedNumber)
        }
        pendingDialerClick = retry
        handler.postDelayed(retry, 250L)
        return true
    }

    private fun attemptDialerCallClick(expectedNumber: String) {
        if (EmergencySupport.pendingDialerAutoCallNumber(this) != expectedNumber) {
            resetDialerClickAutomation()
            return
        }
        dialerClickAttempts++
        val root = rootInActiveWindow ?: run {
            scheduleDialerClickRetry(expectedNumber, "fenêtre du composeur inaccessible")
            return
        }
        val numberVisible = findNode(root, 0) { node ->
            if (!node.isVisibleToUser) return@findNode false
            listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                .any { visibleText -> visibleText.filter(Char::isDigit) == expectedNumber.filter(Char::isDigit) }
        } != null
        if (!numberVisible) {
            scheduleDialerClickRetry(expectedNumber, "numéro exact non visible dans le composeur")
            return
        }
        val callButton = findNode(root, 0) { node ->
            if (!node.isVisibleToUser || !(node.isClickable || node.isFocusable ||
                    node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK })) return@findNode false
            val label = nodeLabel(node)
            val id = resourceLabel(node)
            label in setOf(
                "appeler", "appel", "call", "make call", "call now",
                "lancer appel", "lancer l appel", "passer appel", "passer l appel"
            ) || label.startsWith("appeler ") ||
                id.contains("dialpad_floating_action_button") ||
                id.endsWith("dial_button") ||
                id.contains("call_button") ||
                id.contains("button_call") ||
                id.contains("btn_call") ||
                id.contains("fab_call") ||
                id.contains("call_action")
        }
        if (callButton != null && clickNodeOrClickableParent(callButton)) {
            EmergencySupport.completeDialerAutoCall(
                this,
                clicked = true,
                detail = "bouton Appeler reconnu dans l'application Téléphone par défaut"
            )
            resetDialerClickAutomation()
            Log.i(TAG, "Default Phone app Call button clicked after exact number match.")
            return
        }
        scheduleDialerClickRetry(expectedNumber, "bouton Appeler non reconnu ou non cliquable")
    }

    private fun scheduleDialerClickRetry(expectedNumber: String, reason: String) {
        if (dialerClickAttempts >= 30) {
            EmergencySupport.completeDialerAutoCall(this, clicked = false, detail = reason)
            resetDialerClickAutomation()
            return
        }
        if (pendingDialerClick != null) return
        val retry = Runnable {
            pendingDialerClick = null
            attemptDialerCallClick(expectedNumber)
        }
        pendingDialerClick = retry
        handler.postDelayed(retry, 500L)
    }

    private fun resetDialerClickAutomation() {
        pendingDialerClick?.let(handler::removeCallbacks)
        pendingDialerClick = null
        dialerClickAttempts = 0
    }

    private fun attemptRecorderAutoStart() {
        if (!getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .getBoolean("recorder_active", false)
        ) {
            resetRecorderAutomation()
            return
        }
        recorderStartAttempts++
        lastRecorderStartAttemptAt = SystemClock.elapsedRealtime()
        val root = rootInActiveWindow ?: run {
            scheduleRecorderRetry()
            return
        }

        // If a Stop/Pause control is already visible, the recorder has started; do not tap again.
        val recordingControl = findNode(root, 0) { node ->
            node.isVisibleToUser && isRecordingControl(node)
        }
        if (recordingControl != null) {
            recorderStartAttempted = true
            getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .edit().putString("recorder_start_state", "RECORDING_CONTROL_VISIBLE").apply()
            updateRecorderStatus("Le Dictaphone expose son contrôle Pause/Arrêter. L'enregistrement semble démarré.")
            Log.i(TAG, "Recorder exposes a Pause/Stop control; auto-start confirmed.")
            return
        }

        val startNode = findNode(root, 0) { node ->
            node.isVisibleToUser && isStartControl(node)
        }
        if (startNode != null && clickNodeOrClickableParent(startNode)) {
            recorderStartAttempted = true
            getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                .edit().putString("recorder_start_state", "RECORD_BUTTON_CLICK_SENT").apply()
            updateRecorderStatus("Senshinia a appuyé sur le bouton Enregistrer du Dictaphone. Vérifie que le compteur avance.")
            Log.i(
                TAG,
                "Recorder Start control clicked through accessibility; id=" +
                    (startNode.viewIdResourceName ?: "sans identifiant") +
                    " ; label=" + nodeLabel(startNode) + "."
            )
            return
        }
        scheduleRecorderRetry()
    }

    private fun scheduleRecorderRetry() {
        if (recorderStartAttempts >= 12 || pendingRecorderStart != null) {
            if (recorderStartAttempts >= 12) {
                getSharedPreferences("senshin_local_data", MODE_PRIVATE)
                    .edit().putString("recorder_start_state", "MANUAL_ACTION_REQUIRED").apply()
                updateRecorderStatus(
                    "Le Dictaphone est ouvert mais son bouton Enregistrer n'est pas accessible. Appuie une fois sur le bouton rouge."
                )
                Log.w(TAG, "Recorder start control not exposed after twelve accessibility attempts.")
            }
            return
        }
        val retry = Runnable {
            pendingRecorderStart = null
            attemptRecorderAutoStart()
        }
        pendingRecorderStart = retry
        handler.postDelayed(retry, 700L)
    }

    private fun clickVisibleRecorderStop(): Boolean {
        val root = rootInActiveWindow ?: return false
        val stopNode = findNode(root, 0) { node ->
            val label = nodeLabel(node)
            node.isVisibleToUser && isStopLabel(label) &&
                (node.isClickable || node.className?.toString()?.endsWith("Button") == true)
        } ?: return false
        val clicked = clickNodeOrClickableParent(stopNode)
        if (clicked) Log.i(TAG, "Visible Recorder Stop button clicked through accessibility.")
        return clicked
    }

    private fun findNode(
        node: AccessibilityNodeInfo,
        depth: Int,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (depth > 12) return null
        if (predicate(node)) return node
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            val match = findNode(child, depth + 1, predicate)
            if (match != null) return match
        }
        return null
    }

    private fun nodeLabel(node: AccessibilityNodeInfo): String {
        val raw = listOfNotNull(
            node.text?.toString(),
            node.contentDescription?.toString()
        ).joinToString(" ").lowercase(java.util.Locale.FRANCE)
        return java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    private fun resourceLabel(node: AccessibilityNodeInfo): String =
        (node.viewIdResourceName ?: "").lowercase(java.util.Locale.ROOT)

    private fun isStartLabel(label: String): Boolean =
        label == "record" ||
            label == "enregistrer" ||
            label == "start" ||
            label == "demarrer" ||
            label == "start recording" ||
            label == "start record" ||
            label == "demarrer l enregistrement" ||
            label == "commencer l enregistrement" ||
            label == "nouvel enregistrement" ||
            label.contains("start recording") ||
            label.contains("enregistrer")

    private fun isStopLabel(label: String): Boolean =
        label == "stop" ||
            label == "arreter" ||
            label == "terminer" ||
            label == "stop recording" ||
            label == "arreter l enregistrement" ||
            label.contains("stop recording")

    private fun isRecordingControl(node: AccessibilityNodeInfo): Boolean {
        val label = nodeLabel(node)
        val id = resourceLabel(node)
        return isStopLabel(label) ||
            label == "pause" ||
            label == "mettre en pause" ||
            id.contains("pause") ||
            id.contains("stop_record") ||
            id.contains("stoprecord")
    }

    private fun isStartControl(node: AccessibilityNodeInfo): Boolean {
        val label = nodeLabel(node)
        val id = resourceLabel(node)
        val clickable = node.isClickable || node.isFocusable ||
            node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK }
        if (!clickable) return false
        if (isRecordingControl(node)) return false
        val recordId = id.contains("record") || id.contains("recorder") ||
            id.contains("recording") || id.contains("btn_rec")
        return isStartLabel(label) || recordId
    }

    private fun updateRecorderStatus(message: String) {
        try {
            val channelId = "senshin_recorder_automation"
            val manager = getSystemService(android.app.NotificationManager::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    android.app.NotificationChannel(
                        channelId,
                        "Démarrage du Dictaphone",
                        android.app.NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
            val notification = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                android.app.Notification.Builder(this, channelId)
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(this)
            }
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Senshinia — Dictaphone")
                .setContentText(message.take(180))
                .setAutoCancel(true)
                .build()
            manager.notify(2736, notification)
        } catch (error: Exception) {
            Log.w(TAG, "Impossible d'afficher l'état du démarrage Dictaphone.", error)
        }
    }

    private fun clickNodeOrClickableParent(node: AccessibilityNodeInfo): Boolean {
        var candidate: AccessibilityNodeInfo? = node
        repeat(5) {
            val current = candidate ?: return false
            if ((current.isClickable || current.isFocusable) &&
                current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            ) {
                return true
            }
            candidate = current.parent
        }
        return false
    }

    private fun resetRecorderAutomation() {
        pendingRecorderStart?.let(handler::removeCallbacks)
        pendingRecorderStart = null
        recorderStartAttempted = false
        recorderStartAttempts = 0
        lastRecorderStartAttemptAt = 0L
    }

    private fun beginVolumeHold(event: KeyEvent) {
        resetHold()
        val expectedDownTime = event.downTime
        heldDownTime = expectedDownTime
        triggeredForThisHold = false
        val trigger = Runnable {
            triggerVolumeHold(expectedDownTime, "temporisation après ACTION_DOWN")
        }
        pendingTrigger = trigger
        val elapsed = (event.eventTime - event.downTime).coerceAtLeast(0L)
        handler.postDelayed(trigger, (VOLUME_UP_HOLD_MS - elapsed).coerceAtLeast(0L))
    }

    private fun triggerVolumeHold(expectedDownTime: Long, detectionPath: String) {
        if (heldDownTime != expectedDownTime || triggeredForThisHold) return
        triggeredForThisHold = true
        pendingTrigger?.let(handler::removeCallbacks)
        pendingTrigger = null
        EmergencySupport.recordHeadsetEvent(
            this,
            "URGENCE : maintien de Volume + du téléphone détecté après cinq secondes (" +
                detectionPath + ")."
        )
        Log.w(TAG, "Maintien de Volume + du téléphone détecté après cinq secondes (" + detectionPath + ").")
        EmergencySupport.triggerSilentEmergency(
            this,
            "maintien cinq secondes Volume + du téléphone"
        )
        handler.postDelayed({
            if (heldDownTime == expectedDownTime && triggeredForThisHold) resetHold()
        }, 10_000L)
    }

    private fun resetHold() {
        pendingTrigger?.let(handler::removeCallbacks)
        pendingTrigger = null
        heldDownTime = 0L
        triggeredForThisHold = false
    }

    override fun onInterrupt() {
        resetHold()
        resetRecorderAutomation()
    }

    override fun onDestroy() {
        resetHold()
        resetRecorderAutomation()
        resetDialerClickAutomation()
        if (activeInstance === this) activeInstance = null
        super.onDestroy()
    }
}
