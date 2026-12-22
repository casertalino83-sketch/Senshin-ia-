// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those docs, not here.
package fr.senshin.ia

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent

/**
 * Physical-key listener for phone Volume Up and Bluetooth media keys when Android
 * exposes them to the accessibility key filter. Returning false keeps normal controls.
 */
class EmergencyKeyAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "SenshinEmergencyKey"
        private const val HEADSET_HOLD_MS = 2_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var heldDownTime = 0L
    private var triggeredForThisHold = false
    private var pendingTrigger: Runnable? = null
    private var headsetDownTime = 0L
    private var headsetKeyCode = KeyEvent.KEYCODE_UNKNOWN
    private var headsetTriggeredForThisHold = false
    private var pendingHeadsetTrigger: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        Log.i("SenshinEmergencyKey", "Raccourci Volume + du téléphone prêt.")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0 && heldDownTime == 0L) {
                        heldDownTime = event.downTime
                        triggeredForThisHold = false
                        val expectedDownTime = heldDownTime
                        val trigger = Runnable {
                            if (heldDownTime == expectedDownTime && !triggeredForThisHold) {
                                triggeredForThisHold = true
                                Log.w(TAG, "Maintien Volume + de cinq secondes détecté.")
                                EmergencySupport.triggerSilentEmergency(this, "maintien Volume + du téléphone")
                            }
                        }
                        pendingTrigger = trigger
                        handler.postDelayed(trigger, 5_000L)
                    }
                }
                KeyEvent.ACTION_UP -> resetHold()
            }
            return false
        }
        if (!isHeadsetMediaKey(event.keyCode)) return false
        val label = if (event.action == KeyEvent.ACTION_DOWN) "DOWN"
            else if (event.action == KeyEvent.ACTION_UP) "UP" else event.action.toString()
        val heldFor = (event.eventTime - event.downTime).coerceAtLeast(0L)
        EmergencySupport.recordHeadsetEvent(
            this,
            "AccessibilityService KeyEvent ${KeyEvent.keyCodeToString(event.keyCode)} $label ; " +
                "durée visible=$heldFor ms ; répétition=${event.repeatCount} ; périphérique=${event.deviceId}"
        )
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (headsetDownTime != event.downTime) beginHeadsetHold(event)
                else if (heldFor >= HEADSET_HOLD_MS) triggerHeadsetHold(event.downTime, "répétition DOWN")
            }
            KeyEvent.ACTION_UP -> {
                if (event.downTime == headsetDownTime) {
                    if (heldFor >= HEADSET_HOLD_MS) triggerHeadsetHold(event.downTime, "durée mesurée à ACTION_UP")
                    resetHeadsetHold()
                }
            }
        }
        // Do not consume the key: Android/Spotify still receives media controls.
        return false
    }

    private fun isHeadsetMediaKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOICE_ASSIST ||
            keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
            keyCode == KeyEvent.KEYCODE_MEDIA_NEXT

    private fun beginHeadsetHold(event: KeyEvent) {
        resetHeadsetHold()
        val expectedDownTime = event.downTime
        headsetDownTime = expectedDownTime
        headsetKeyCode = event.keyCode
        headsetTriggeredForThisHold = false
        val trigger = Runnable { triggerHeadsetHold(expectedDownTime, "temporisation après ACTION_DOWN") }
        pendingHeadsetTrigger = trigger
        val elapsed = (event.eventTime - event.downTime).coerceAtLeast(0L)
        handler.postDelayed(trigger, (HEADSET_HOLD_MS - elapsed).coerceAtLeast(0L))
    }

    private fun triggerHeadsetHold(expectedDownTime: Long, detectionPath: String) {
        if (headsetDownTime != expectedDownTime || headsetTriggeredForThisHold) return
        headsetTriggeredForThisHold = true
        pendingHeadsetTrigger?.let(handler::removeCallbacks)
        pendingHeadsetTrigger = null
        EmergencySupport.recordHeadsetEvent(
            this,
            "AccessibilityService : maintien Bluetooth détecté après deux secondes " +
                "(${KeyEvent.keyCodeToString(headsetKeyCode)} ; $detectionPath)."
        )
        Log.w(TAG, "Maintien Bluetooth de deux secondes détecté ($detectionPath).")
        EmergencySupport.triggerSilentEmergency(this, "maintien deux secondes du bouton pause des écouteurs")
    }

    private fun resetHeadsetHold() {
        pendingHeadsetTrigger?.let(handler::removeCallbacks)
        pendingHeadsetTrigger = null
        headsetDownTime = 0L
        headsetKeyCode = KeyEvent.KEYCODE_UNKNOWN
        headsetTriggeredForThisHold = false
    }

    private fun resetHold() {
        pendingTrigger?.let(handler::removeCallbacks)
        pendingTrigger = null
        heldDownTime = 0L
        triggeredForThisHold = false
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit
    override fun onInterrupt() {
        resetHold()
        resetHeadsetHold()
    }

    override fun onDestroy() {
        resetHold()
        resetHeadsetHold()
        super.onDestroy()
    }
}
