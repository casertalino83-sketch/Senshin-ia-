// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings

/** Audible alert channels follow Android's notification volume, not media playback. */
internal object SenshinNotificationAudio {
    fun channel(
        channelId: String,
        name: String,
        description: String,
        importance: Int = NotificationManager.IMPORTANCE_HIGH,
        vibrationPattern: LongArray? = null
    ): NotificationChannel {
        val sound: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        return NotificationChannel(channelId, name, importance).apply {
            this.description = description
            setSound(sound, attributes)
            enableVibration(vibrationPattern != null)
            if (vibrationPattern != null) this.vibrationPattern = vibrationPattern
        }
    }
}
