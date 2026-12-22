package fr.senshin.ia

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent

/**
 * Optional global hardware-key shortcut for emergency mode.
 *
 * Volume Up remains usable normally while a five-second hold is observed.
 * On external devices, dedicated next/previous-track keys are also watched.
 * Pause/play and power keys are deliberately excluded because some earbuds
 * power off when those controls are held.
 */
class EmergencyKeyAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var heldDownTime = 0L
    private var heldKeyCode = KeyEvent.KEYCODE_UNKNOWN
    private var heldDeviceId = -1
    private var heldSource = ""
    private var triggeredForThisHold = false
    private var pendingTrigger: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        Log.i("SenshinEmergencyKey", "Raccourcis physiques prêts : Volume + et touches de piste externes compatibles.")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val externalDevice = InputDevice.getDevice(event.deviceId)?.isExternal == true
        val source = when {
            event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ->
                if (externalDevice) "maintien Volume + des écouteurs" else "maintien Volume + du téléphone"
            externalDevice && event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ->
                "maintien du bouton Piste suivante des écouteurs"
            externalDevice && event.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS ->
                "maintien du bouton Piste précédente des écouteurs"
            else -> return false
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0 && heldDownTime == 0L) {
                    heldDownTime = event.downTime
                    heldKeyCode = event.keyCode
                    heldDeviceId = event.deviceId
                    heldSource = source
                    triggeredForThisHold = false
                    val expectedDownTime = heldDownTime
                    val expectedKeyCode = heldKeyCode
                    val expectedDeviceId = heldDeviceId
                    val trigger = Runnable {
                        if (heldDownTime == expectedDownTime &&
                            heldKeyCode == expectedKeyCode &&
                            heldDeviceId == expectedDeviceId &&
                            !triggeredForThisHold
                        ) {
                            triggeredForThisHold = true
                            Log.w("SenshinEmergencyKey", "Maintien de cinq secondes détecté : $heldSource.")
                            EmergencySupport.triggerSilentEmergency(this, heldSource)
                        }
                    }
                    pendingTrigger = trigger
                    handler.postDelayed(trigger, 5_000L)
                }
            }
            KeyEvent.ACTION_UP -> {
                if (event.keyCode == heldKeyCode &&
                    event.deviceId == heldDeviceId &&
                    event.downTime == heldDownTime
                ) {
                    resetHold()
                }
            }
        }
        // Never swallow the hardware key: standard volume/media behaviour remains available.
        return false
    }

    private fun resetHold() {
        pendingTrigger?.let(handler::removeCallbacks)
        pendingTrigger = null
        heldDownTime = 0L
        heldKeyCode = KeyEvent.KEYCODE_UNKNOWN
        heldDeviceId = -1
        heldSource = ""
        triggeredForThisHold = false
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit
    override fun onInterrupt() = resetHold()

    override fun onDestroy() {
        resetHold()
        super.onDestroy()
    }
}
