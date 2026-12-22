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
 * Primary physical emergency shortcut: hold the phone's Volume Up key for five seconds.
 * Bluetooth headset long-press is deliberately not an emergency trigger because the
 * handset/earbud firmware has not consistently exposed its press duration.
 */
class EmergencyKeyAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "SenshinEmergencyKey"
        private const val VOLUME_UP_HOLD_MS = 5_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var heldDownTime = 0L
    private var triggeredForThisHold = false
    private var pendingTrigger: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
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

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit
    override fun onInterrupt() = resetHold()

    override fun onDestroy() {
        resetHold()
        super.onDestroy()
    }
}