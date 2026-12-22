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
 * Optional phone Volume Up emergency shortcut.
 * Bluetooth pause holds are handled separately by HeadsetButtonService.
 */
class EmergencyKeyAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var heldDownTime = 0L
    private var triggeredForThisHold = false
    private var pendingTrigger: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        Log.i("SenshinEmergencyKey", "Raccourci Volume + du téléphone prêt.")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_VOLUME_UP) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0 && heldDownTime == 0L) {
                    heldDownTime = event.downTime
                    triggeredForThisHold = false
                    val expectedDownTime = heldDownTime
                    val trigger = Runnable {
                        if (heldDownTime == expectedDownTime && !triggeredForThisHold) {
                            triggeredForThisHold = true
                            Log.w("SenshinEmergencyKey", "Maintien Volume + de cinq secondes détecté.")
                            EmergencySupport.triggerSilentEmergency(this, "maintien Volume + du téléphone")
                        }
                    }
                    pendingTrigger = trigger
                    handler.postDelayed(trigger, 5_000L)
                }
            }
            KeyEvent.ACTION_UP -> resetHold()
        }
        // Do not swallow the volume key: the phone keeps its normal volume behaviour.
        return false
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
