package fr.senshin.ia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Visible, voice-triggered recorder. Audio is saved locally in Music/Senshinia. */
class SenshinRecorderService : Service() {
    companion object {
        const val ACTION_START = "fr.senshin.ia.recorder.START"
        const val ACTION_STOP = "fr.senshin.ia.recorder.STOP"
        private const val CHANNEL = "senshinia_recorder"
        private const val NOTIFICATION_ID = 2730
        fun start(context: android.content.Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, SenshinRecorderService::class.java).setAction(ACTION_START)
            )
        }
    }

    private var recorder: MediaRecorder? = null
    private var outputUri: Uri? = null
    private var outputFile: File? = null
    private var descriptor: android.os.ParcelFileDescriptor? = null
    private var recordingStarted = false
    private var finished = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        if (intent?.action == ACTION_STOP) {
            finishRecording()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            startRecording()
        } catch (error: Exception) {
            Log.e("SenshinRecorder", "Démarrage d'enregistrement impossible.", error)
            showFailure(error.message ?: "Le microphone ou le stockage est indisponible.")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (recorder != null) return
        val filename = "Senshinia_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.FRANCE).format(Date()) + ".m4a"
        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Senshinia")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                outputUri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Android n'a pas créé le fichier audio.")
                descriptor = contentResolver.openFileDescriptor(outputUri!!, "w")
                    ?: error("Impossible d'ouvrir le fichier audio.")
                instance.setOutputFile(descriptor!!.fileDescriptor)
            } else {
                val folder = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Senshinia")
                if (!folder.exists() && !folder.mkdirs()) error("Impossible de créer le dossier audio.")
                outputFile = File(folder, filename)
                instance.setOutputFile(outputFile!!.absolutePath)
            }
            instance.setAudioSource(MediaRecorder.AudioSource.MIC)
            instance.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            instance.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            instance.setAudioEncodingBitRate(128_000)
            instance.setAudioSamplingRate(44_100)
            instance.prepare()
            instance.start()
            recorder = instance
            recordingStarted = true
            updateNotification()
        } catch (error: Exception) {
            try { instance.reset() } catch (_: Exception) {}
            try { instance.release() } catch (_: Exception) {}
            deleteIncompleteOutput()
            throw error
        }
    }

    private fun finishRecording() {
        if (finished) return
        finished = true
        val active = recorder
        recorder = null
        if (active != null) {
            try { if (recordingStarted) active.stop() }
            catch (error: Exception) {
                Log.w("SenshinRecorder", "Fichier trop court ou arrêt audio impossible.", error)
                deleteIncompleteOutput()
            } finally {
                try { active.reset() } catch (_: Exception) {}
                try { active.release() } catch (_: Exception) {}
            }
        }
        try { descriptor?.close() } catch (_: Exception) {}
        descriptor = null
        if (recordingStarted && outputUri != null) {
            try {
                contentResolver.update(outputUri!!,
                    ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                showSaved(outputUri)
            } catch (error: Exception) { Log.e("SenshinRecorder", "Finalisation du média impossible.", error) }
        } else if (recordingStarted && outputFile != null) showSaved(null)
        recordingStarted = false
    }

    private fun deleteIncompleteOutput() {
        try { outputUri?.let { contentResolver.delete(it, null, null) } } catch (_: Exception) {}
        try { outputFile?.delete() } catch (_: Exception) {}
        outputUri = null
        outputFile = null
    }

    private fun buildNotification(): Notification {
        val stop = PendingIntent.getService(this, 2731,
            Intent(this, SenshinRecorderService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 2732,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Senshinia — enregistrement en cours")
            .setContentText("Le microphone enregistre. Appuie sur Arrêter pour sauvegarder.")
            .setContentIntent(open).setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_media_pause, "Arrêter", stop).build()
    }

    private fun updateNotification() {
        try { getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification()) }
        catch (_: Exception) {}
    }

    private fun showSaved(uri: Uri?) {
        val open = if (uri != null) PendingIntent.getActivity(this, 2733,
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "audio/mp4")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        else PendingIntent.getActivity(this, 2734, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Enregistrement Senshinia sauvegardé")
            .setContentText("Musique / Senshinia").setContentIntent(open).setAutoCancel(true).build()
        try { getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification) }
        catch (_: Exception) {}
    }

    private fun showFailure(message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Senshinia — enregistrement non démarré")
            .setContentText(message.take(160)).setAutoCancel(true).build()
        try { getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification) }
        catch (_: Exception) {}
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Dictaphone Senshinia", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Indique clairement quand le microphone enregistre." })
        }
    }

    private fun resumeWakeWordIfEnabled() {
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        if (prefs.getBoolean("wake_word_enabled", false) &&
            !prefs.getBoolean("microphone_manually_muted", false) && WakeWordModel.isReady(this)) {
            try { WakeWordService.resume(this) } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        if (!finished) finishRecording()
        getSharedPreferences("senshin_local_data", MODE_PRIVATE)
            .edit().putBoolean("recorder_active", false).apply()
        super.onDestroy()
        resumeWakeWordIfEnabled()
    }
}
