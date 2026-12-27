// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md.
package fr.senshin.ia

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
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

/** Senshinia foreground recorder with real pause/resume and local save in Music/Senshinia. */
class SenshinRecorderService : Service() {
    companion object {
        const val ACTION_START = "fr.senshin.ia.recorder.START"
        const val ACTION_STOP = "fr.senshin.ia.recorder.STOP"
        const val ACTION_PAUSE = "fr.senshin.ia.recorder.PAUSE"
        const val ACTION_RESUME = "fr.senshin.ia.recorder.RESUME"
        private const val CHANNEL = "senshinia_recorder_v2"
        private const val NOTIFICATION_ID = 2730

        fun start(context: android.content.Context) {
            check(
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            ) { "L'autorisation du microphone n'est pas accordée." }
            ContextCompat.startForegroundService(
                context,
                Intent(context, SenshinRecorderService::class.java).setAction(ACTION_START)
            )
        }

        fun pause(context: android.content.Context) {
            context.startService(
                Intent(context, SenshinRecorderService::class.java).setAction(ACTION_PAUSE)
            )
        }

        fun resume(context: android.content.Context) {
            context.startService(
                Intent(context, SenshinRecorderService::class.java).setAction(ACTION_RESUME)
            )
        }

        fun stop(context: android.content.Context) {
            context.startService(
                Intent(context, SenshinRecorderService::class.java).setAction(ACTION_STOP)
            )
        }
    }

    private var recorder: MediaRecorder? = null
    private var outputUri: Uri? = null
    private var outputFile: File? = null
    private var descriptor: android.os.ParcelFileDescriptor? = null
    private var recordingStarted = false
    private var recordingPaused = false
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
        if (intent?.action == ACTION_PAUSE) {
            pauseRecording()
            return START_STICKY
        }
        if (intent?.action == ACTION_RESUME) {
            resumeRecording()
            return START_STICKY
        }
        if (recordingStarted) {
            updateNotification()
            return START_STICKY
        }
        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                throw SecurityException("Autorisation microphone manquante.")
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            startRecording()
            recordingPaused = false
            getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
                .putBoolean("recorder_active", true)
                .putBoolean("recorder_paused", false)
                .putString("recorder_start_state", "RECORDING")
                .putLong("recorder_started_at", System.currentTimeMillis())
                .putLong("recorder_total_pause_ms", 0L)
                .remove("recorder_pause_started_at")
                .apply()
            updateNotification()
            Log.i("SenshinRecorder", "Enregistrement Senshinia démarré avec MediaRecorder.")
        } catch (error: Exception) {
            Log.e("SenshinRecorder", "Démarrage d'enregistrement impossible.", error)
            getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
                .putBoolean("recorder_active", false)
                .putString("recorder_start_state", "FAILED")
                .apply()
            showFailure(error.message ?: "Le microphone ou le stockage est indisponible.")
            finished = true
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (recorder != null) return
        val filename = "Senshinia_" +
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.FRANCE).format(Date()) + ".m4a"
        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            // Required order: audio source, container, encoder, output destination.
            instance.setAudioSource(MediaRecorder.AudioSource.MIC)
            instance.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            instance.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            instance.setAudioEncodingBitRate(128_000)
            instance.setAudioSamplingRate(44_100)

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
                val base = getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                    ?: error("Le stockage audio n'est pas disponible.")
                val folder = File(base, "Senshinia")
                if (!folder.exists() && !folder.mkdirs()) error("Impossible de créer le dossier audio.")
                outputFile = File(folder, filename)
                instance.setOutputFile(outputFile!!.absolutePath)
            }
            instance.prepare()
            instance.start()
            recorder = instance
            recordingStarted = true
        } catch (error: Exception) {
            try { instance.reset() } catch (_: Exception) {}
            try { instance.release() } catch (_: Exception) {}
            try { descriptor?.close() } catch (_: Exception) {}
            descriptor = null
            deleteIncompleteOutput()
            throw error
        }
    }

    private fun pauseRecording() {
        if (!recordingStarted || recordingPaused || finished) return
        val active = recorder ?: return
        try {
            active.pause()
            recordingPaused = true
            getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
                .putBoolean("recorder_active", true)
                .putBoolean("recorder_paused", true)
                .putString("recorder_start_state", "PAUSED")
                .putLong("recorder_pause_started_at", System.currentTimeMillis())
                .apply()
            updateNotification()
            Log.i("SenshinRecorder", "Enregistrement mis en pause.")
        } catch (error: Exception) {
            Log.e("SenshinRecorder", "Mise en pause impossible.", error)
            showFailure("Impossible de mettre l'enregistrement en pause. Il continue peut-être en arrière-plan.")
        }
    }

    private fun resumeRecording() {
        if (!recordingStarted || !recordingPaused || finished) return
        val active = recorder ?: return
        try {
            active.resume()
            val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
            val pauseStarted = prefs.getLong("recorder_pause_started_at", System.currentTimeMillis())
            val pausedFor = (System.currentTimeMillis() - pauseStarted).coerceAtLeast(0L)
            val totalPaused = prefs.getLong("recorder_total_pause_ms", 0L) + pausedFor
            recordingPaused = false
            prefs.edit()
                .putBoolean("recorder_active", true)
                .putBoolean("recorder_paused", false)
                .putString("recorder_start_state", "RECORDING")
                .putLong("recorder_total_pause_ms", totalPaused)
                .remove("recorder_pause_started_at")
                .apply()
            updateNotification()
            Log.i("SenshinRecorder", "Enregistrement repris après une pause.")
        } catch (error: Exception) {
            Log.e("SenshinRecorder", "Reprise de l'enregistrement impossible.", error)
            showFailure("Impossible de reprendre. Arrête et sauvegarde l'enregistrement pour éviter de perdre l'audio.")
        }
    }

    private fun finishRecording() {
        if (finished) return
        finished = true
        val active = recorder
        recorder = null
        var saved = false
        if (active != null) {
            try {
                if (recordingStarted) active.stop()
                saved = recordingStarted
            } catch (error: Exception) {
                Log.w("SenshinRecorder", "Fichier trop court ou arrêt audio impossible.", error)
                deleteIncompleteOutput()
            } finally {
                try { active.reset() } catch (_: Exception) {}
                try { active.release() } catch (_: Exception) {}
            }
        }
        try { descriptor?.close() } catch (_: Exception) {}
        descriptor = null
        if (saved && outputUri != null) {
            try {
                val updated = contentResolver.update(
                    outputUri!!,
                    ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                    null,
                    null
                )
                saved = updated > 0
                if (saved) showSaved(outputUri)
            } catch (error: Exception) {
                Log.e("SenshinRecorder", "Finalisation du média impossible.", error)
                saved = false
            }
        } else if (saved && outputFile != null) {
            showSaved(null)
        }
        if (!saved) {
            deleteIncompleteOutput()
            if (recordingStarted) showFailure("L'enregistrement n'a pas pu être finalisé. Réessaie avec un enregistrement plus long.")
        }
        recordingStarted = false
        recordingPaused = false
        getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
            .putBoolean("recorder_active", false)
            .putBoolean("recorder_paused", false)
            .putString("recorder_start_state", if (saved) "SAVED" else "STOPPED")
            .remove("recorder_started_at")
            .remove("recorder_pause_started_at")
            .remove("recorder_total_pause_ms")
            .apply()
    }

    private fun deleteIncompleteOutput() {
        try { outputUri?.let { contentResolver.delete(it, null, null) } } catch (_: Exception) {}
        try { outputFile?.delete() } catch (_: Exception) {}
        outputUri = null
        outputFile = null
    }

    private fun buildNotification(): Notification {
        val toggle = PendingIntent.getService(
            this,
            if (recordingPaused) 2735 else 2736,
            Intent(this, SenshinRecorderService::class.java)
                .setAction(if (recordingPaused) ACTION_RESUME else ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 2731,
            Intent(this, SenshinRecorderService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val open = PendingIntent.getActivity(
            this, 2732,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(
                if (recordingPaused) "Senshinia — enregistrement en pause"
                else "Senshinia — enregistrement en cours"
            )
            .setContentText(
                if (recordingPaused) "En pause • appuie sur Reprendre pour continuer"
                else "Microphone actif • pause ou arrêt disponibles"
            )
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                if (recordingPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (recordingPaused) "Reprendre" else "Pause",
                toggle
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Arrêter", stop)
            .build()
    }

    private fun updateNotification() {
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {}
    }

    private fun showSaved(uri: Uri?) {
        val open = if (uri != null) {
            PendingIntent.getActivity(
                this, 2733,
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, "audio/mp4")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getActivity(
                this, 2734, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Enregistrement Senshinia sauvegardé")
            .setContentText("Musique / Senshinia")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification)
        } catch (_: Exception) {}
    }

    private fun showFailure(message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Senshinia — enregistrement non démarré")
            .setContentText(message.take(160))
            .setAutoCancel(true)
            .build()
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID + 1, notification)
        } catch (_: Exception) {}
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Dictaphone Senshinia", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Indique clairement quand le microphone enregistre." }
            )
        }
    }

    private fun resumeWakeWordIfEnabled() {
        val prefs = getSharedPreferences("senshin_local_data", MODE_PRIVATE)
        if (!prefs.getBoolean("recorder_active", false) &&
            prefs.getBoolean("wake_word_enabled", false) &&
            !prefs.getBoolean("microphone_manually_muted", false) &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED &&
            WakeWordModel.isReady(this)
        ) {
            try { WakeWordService.resume(this) } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        if (!finished) finishRecording()
        getSharedPreferences("senshin_local_data", MODE_PRIVATE).edit()
            .putBoolean("recorder_active", false)
            .putBoolean("recorder_paused", false)
            .remove("recorder_pause_started_at")
            .apply()
        super.onDestroy()
        resumeWakeWordIfEnabled()
    }
}
