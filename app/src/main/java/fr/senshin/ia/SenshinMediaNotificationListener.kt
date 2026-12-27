package fr.senshin.ia

import android.service.notification.Notification
import android.service.notification.NotificationListenerService
import android.util.Log
import java.util.Locale

/**
 * Gives Senshinia access to media sessions and to the visible Stop action exposed by
 * the phone's own Recorder notification, after the user enables notification access.
 */
class SenshinMediaNotificationListener : NotificationListenerService() {
    companion object {
        private const val TAG = "SenshinRecorderControl"
        private val recorderPackages = setOf(
            "com.android.soundrecorder",
            "com.miui.soundrecorder"
        )

        @Volatile
        private var activeInstance: SenshinMediaNotificationListener? = null

        /**
         * Sends the exact Stop action advertised by the active Xiaomi/Android Recorder
         * notification. True means Android accepted the PendingIntent send, not that
         * the OEM app has completed saving the recording.
         */
        fun requestRecorderStop(): Boolean =
            activeInstance?.sendRecorderStopAction() ?: false
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        Log.i(TAG, "Notification listener connected.")
    }

    override fun onListenerDisconnected() {
        if (activeInstance === this) activeInstance = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        if (activeInstance === this) activeInstance = null
        super.onDestroy()
    }

    private fun sendRecorderStopAction(): Boolean {
        val notifications = try {
            activeNotifications?.filter { it.packageName in recorderPackages }.orEmpty()
        } catch (error: Exception) {
            Log.w(TAG, "Cannot inspect active Recorder notifications.", error)
            return false
        }

        for (entry in notifications) {
            val actions = entry.notification?.actions ?: continue
            val stopAction = actions.firstOrNull { action ->
                val label = action.title?.toString()
                    ?.lowercase(Locale.ROOT)
                    ?.replace('é', 'e')
                    ?.replace('è', 'e')
                    ?.replace('ê', 'e')
                    ?.trim()
                    .orEmpty()
                label == "stop" ||
                    label == "arreter" ||
                    label == "terminer" ||
                    label == "finish" ||
                    label == "stop recording" ||
                    label == "arreter l'enregistrement" ||
                    label == "arreter l enregistrement"
            } ?: continue

            return try {
                stopAction.actionIntent.send()
                Log.i(TAG, "Recorder Stop notification action dispatched.")
                true
            } catch (error: Exception) {
                Log.e(TAG, "Recorder Stop action could not be dispatched.", error)
                false
            }
        }
        Log.w(TAG, "No Stop action is available in an active Recorder notification.")
        return false
    }
}
