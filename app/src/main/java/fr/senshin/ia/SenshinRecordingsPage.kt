package fr.senshin.ia

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sin

private data class SenshinRecording(
    val id: Long,
    val name: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val legacyFile: File? = null
)

private fun loadSenshinRecordings(context: Context): List<SenshinRecording> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        val folder = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Senshinia")
        return folder.listFiles().orEmpty()
            .filter { it.isFile && it.extension.equals("m4a", true) }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                SenshinRecording(
                    file.lastModified(),
                    file.name,
                    Uri.fromFile(file),
                    0L,
                    file.length(),
                    file.lastModified() / 1000L,
                    file
                )
            }
    }

    val result = mutableListOf<SenshinRecording>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.DATE_ADDED
    )
    context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        MediaStore.Audio.Media.RELATIVE_PATH + " LIKE ?",
        arrayOf(Environment.DIRECTORY_MUSIC + "/Senshinia/%"),
        MediaStore.Audio.Media.DATE_ADDED + " DESC"
    )?.use { cursor ->
        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idIndex)
            result += SenshinRecording(
                id,
                cursor.getString(nameIndex).orEmpty(),
                Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString()),
                cursor.getLong(durationIndex).coerceAtLeast(0L),
                cursor.getLong(sizeIndex).coerceAtLeast(0L),
                cursor.getLong(dateIndex).coerceAtLeast(0L)
            )
        }
    }
    return result
}

private fun transcriptToken(item: SenshinRecording): String =
    item.id.toString() + "_" + Integer.toHexString(item.name.hashCode())

private fun transcriptFile(context: Context, item: SenshinRecording): File =
    File(File(context.filesDir, "recording_transcripts"), transcriptToken(item) + ".txt")

private fun readSavedTranscript(context: Context, item: SenshinRecording): String =
    try { transcriptFile(context, item).takeIf { it.isFile }?.readText().orEmpty() }
    catch (_: Exception) { "" }

private fun saveTranscript(context: Context, item: SenshinRecording, text: String) {
    val directory = File(context.filesDir, "recording_transcripts")
    if (!directory.exists() && !directory.mkdirs()) {
        error("Impossible de créer le dossier des transcriptions.")
    }
    transcriptFile(context, item).writeText(text)
}

private fun formatAudioTime(milliseconds: Long): String {
    val seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds.coerceAtLeast(0L))
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    val remainder = seconds % 60L
    return if (hours > 0L) {
        "%02d:%02d:%02d".format(hours, minutes, remainder)
    } else {
        "%02d:%02d".format(minutes, remainder)
    }
}

@Composable
fun SenshinRecordingsPage(
    context: Context,
    modifier: Modifier = Modifier,
    onStatus: (String) -> Unit
) {
    val items = remember { mutableStateListOf<SenshinRecording>() }
    val prefs = remember { context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val transcriptMap = remember { mutableStateMapOf<String, String>() }
    val expandedTranscripts = remember { mutableStateMapOf<String, Boolean>() }

    var recording by remember { mutableStateOf(prefs.getBoolean("recorder_active", false)) }
    var recordingPaused by remember { mutableStateOf(prefs.getBoolean("recorder_paused", false)) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var loadingId by remember { mutableStateOf<Long?>(null) }
    var playbackPaused by remember { mutableStateOf(false) }
    var playbackPositionMs by remember { mutableLongStateOf(0L) }
    var playbackDurationMs by remember { mutableLongStateOf(0L) }
    var transcribingToken by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SenshinRecording?>(null) }

    fun stopPlayer() {
        val old = player
        player = null
        playingId = null
        loadingId = null
        playbackPaused = false
        playbackPositionMs = 0L
        playbackDurationMs = 0L
        try { old?.release() } catch (_: Exception) {}
    }

    fun startRecording() {
        try {
            if (prefs.getBoolean("wake_word_enabled", false) &&
                !prefs.getBoolean("microphone_manually_muted", false)
            ) {
                WakeWordService.pause(context)
            }
            SenshinRecorderService.start(context)
            recording = true
            recordingPaused = false
            message = "Enregistrement lancé. Le compteur et la forme d'onde indiquent la capture."
            onStatus(message)
        } catch (error: Exception) {
            recording = prefs.getBoolean("recorder_active", false)
            recordingPaused = prefs.getBoolean("recorder_paused", false)
            message = "L'enregistrement n'a pas démarré : " +
                (error.message ?: "microphone indisponible") + "."
            onStatus(message)
            WakeWordService.resume(context)
        }
    }

    fun pauseOrResumeRecording() {
        try {
            if (recordingPaused) {
                SenshinRecorderService.resume(context)
                message = "Reprise de l'enregistrement demandée."
            } else {
                SenshinRecorderService.pause(context)
                message = "Pause de l'enregistrement demandée. Le fichier reste ouvert."
            }
            onStatus(message)
        } catch (error: Exception) {
            message = "Commande impossible : " + (error.message ?: "service indisponible") + "."
            onStatus(message)
        }
    }

    fun stopRecording() {
        try {
            SenshinRecorderService.stop(context)
            message = "Arrêt demandé. Senshinia finalise et sauvegarde le fichier."
            onStatus(message)
        } catch (error: Exception) {
            message = "Impossible d'arrêter : " + (error.message ?: "service indisponible") + "."
            onStatus(message)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else {
            message = "L'autorisation du microphone est nécessaire pour enregistrer."
            onStatus(message)
        }
    }

    fun play(item: SenshinRecording) {
        stopPlayer()
        try {
            val next = MediaPlayer()
            player = next
            loadingId = item.id
            next.setOnPreparedListener { prepared ->
                prepared.start()
                loadingId = null
                playingId = item.id
                playbackPaused = false
                playbackPositionMs = 0L
                playbackDurationMs = prepared.duration.toLong().coerceAtLeast(0L)
            }
            next.setOnCompletionListener { completed ->
                try { completed.release() } catch (_: Exception) {}
                if (player === completed) {
                    player = null
                    playingId = null
                    loadingId = null
                    playbackPaused = false
                    playbackPositionMs = 0L
                    playbackDurationMs = 0L
                }
            }
            next.setOnErrorListener { failed, what, extra ->
                try { failed.release() } catch (_: Exception) {}
                if (player === failed) {
                    player = null
                    playingId = null
                    loadingId = null
                    playbackPaused = false
                }
                message = "Lecture impossible (erreur " + what + "/" + extra + ")."
                onStatus(message)
                true
            }
            if (item.legacyFile != null) {
                next.setDataSource(item.legacyFile.absolutePath)
            } else {
                next.setDataSource(context, item.uri)
            }
            next.prepareAsync()
        } catch (error: Exception) {
            stopPlayer()
            message = "Lecture impossible : " +
                (error.message ?: "fichier audio indisponible") + "."
            onStatus(message)
        }
    }

    fun togglePlayback(item: SenshinRecording) {
        if (playingId != item.id || player == null || loadingId == item.id) {
            play(item)
            return
        }
        try {
            val current = player ?: return
            if (current.isPlaying) {
                current.pause()
                playbackPaused = true
                message = "Lecture mise en pause."
            } else {
                current.start()
                playbackPaused = false
                message = "Lecture reprise."
            }
        } catch (error: Exception) {
            message = "Commande de lecture impossible : " +
                (error.message ?: "lecteur audio indisponible") + "."
            onStatus(message)
        }
    }

    fun startTranscription(item: SenshinRecording) {
        val token = transcriptToken(item)
        if (transcribingToken != null) return
        transcribingToken = token
        message = "Transcription française hors ligne en cours…"
        onStatus(message)
        scope.launch {
            val shouldResumeWake = prefs.getBoolean("wake_word_enabled", false) &&
                !prefs.getBoolean("microphone_manually_muted", false)
            try {
                if (shouldResumeWake) WakeWordService.pause(context)
                val transcript = withContext(Dispatchers.IO) {
                    transcribeSenshinAudio(context, item.uri, item.legacyFile)
                }
                withContext(Dispatchers.IO) { saveTranscript(context, item, transcript) }
                transcriptMap[token] = transcript
                expandedTranscripts[token] = true
                message = "Transcription terminée. Le texte est enregistré localement sur le téléphone."
                onStatus(message)
            } catch (error: Exception) {
                message = "Transcription impossible : " +
                    (error.message ?: "modèle ou fichier audio indisponible") + "."
                onStatus(message)
            } finally {
                transcribingToken = null
                if (shouldResumeWake && !prefs.getBoolean("recorder_active", false)) {
                    WakeWordService.resume(context)
                }
            }
        }
    }

    fun delete(item: SenshinRecording) {
        if (playingId == item.id || loadingId == item.id) stopPlayer()
        try {
            val deleted = if (item.legacyFile != null) {
                item.legacyFile.delete()
            } else {
                context.contentResolver.delete(item.uri, null, null) > 0
            }
            if (deleted) {
                try { transcriptFile(context, item).delete() } catch (_: Exception) {}
                transcriptMap.remove(transcriptToken(item))
                expandedTranscripts.remove(transcriptToken(item))
                message = "Enregistrement supprimé."
            } else {
                message = "Android n'a pas supprimé ce fichier."
            }
            onStatus(message)
            refresh++
        } catch (error: Exception) {
            message = "Suppression impossible : " +
                (error.message ?: "accès refusé") + "."
            onStatus(message)
        }
    }

    LaunchedEffect(refresh) {
        while (true) {
            recording = prefs.getBoolean("recorder_active", false)
            recordingPaused = prefs.getBoolean("recorder_paused", false)
            val startedAt = prefs.getLong("recorder_started_at", 0L)
            val pauseStartedAt = prefs.getLong("recorder_pause_started_at", 0L)
            val totalPausedMs = prefs.getLong("recorder_total_pause_ms", 0L)
            val currentPauseMs = if (recordingPaused && pauseStartedAt > 0L) {
                (System.currentTimeMillis() - pauseStartedAt).coerceAtLeast(0L)
            } else 0L
            recordingElapsedMs = if (recording && startedAt > 0L) {
                (System.currentTimeMillis() - startedAt - totalPausedMs - currentPauseMs)
                    .coerceAtLeast(0L)
            } else 0L

            val latest = withContext(Dispatchers.IO) {
                try { loadSenshinRecordings(context) } catch (_: Exception) { emptyList() }
            }
            items.clear()
            items.addAll(latest)
            for (item in latest) {
                val token = transcriptToken(item)
                if (!transcriptMap.containsKey(token)) {
                    val saved = withContext(Dispatchers.IO) { readSavedTranscript(context, item) }
                    if (saved.isNotBlank()) transcriptMap[token] = saved
                }
            }

            val activePlayer = player
            if (activePlayer != null && loadingId == null && playingId != null) {
                try {
                    playbackPositionMs = activePlayer.currentPosition.toLong().coerceAtLeast(0L)
                    if (playbackDurationMs <= 0L) {
                        playbackDurationMs = activePlayer.duration.toLong().coerceAtLeast(0L)
                    }
                } catch (_: Exception) {}
            }
            delay(500L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPlayer() }
    }

    Column(
        modifier.fillMaxSize()
            .background(Color(0xFF080B12))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "AUDIO",
                    color = Color(0xFFEF7185),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.5.sp
                )
                Text(
                    "Mon dictaphone",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Enregistrements et transcriptions locales",
                    color = Color(0xFF91A0B4),
                    fontSize = 12.sp
                )
            }
            Surface(
                color = if (recording) Color(0xFF4A1D2A) else Color(0xFF172535),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(7.dp)
                            .background(if (recording) Color(0xFFFF7185) else Color(0xFF68C9AD), CircleShape)
                    )
                    Text(
                        when {
                            recording && recordingPaused -> "EN PAUSE"
                            recording -> "EN DIRECT"
                            else -> "PRÊT"
                        },
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        RecorderWaveform(active = recording && !recordingPaused)

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF172333)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            when {
                                recording && recordingPaused -> "CAPTURE EN PAUSE"
                                recording -> "CAPTURE EN COURS"
                                else -> "NOUVEL ENREGISTREMENT"
                            },
                            color = if (recording) Color(0xFFFF9AAA) else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            if (recording) "Le fichier reste ouvert jusqu'à Arrêter."
                            else "Le son est enregistré sur ce téléphone.",
                            color = Color(0xFF9EADBF),
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        formatAudioTime(recordingElapsedMs),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (recording) {
                        Button(
                            onClick = { pauseOrResumeRecording() },
                            modifier = Modifier.weight(1f).height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (recordingPaused) Color(0xFF267A68) else Color(0xFF3B4D65),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(15.dp)
                        ) {
                            Text(
                                if (recordingPaused) "▶  REPRENDRE" else "Ⅱ  PAUSE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = { stopRecording() },
                            modifier = Modifier.weight(1f).height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFAE4057),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(15.dp)
                        ) {
                            Text("■  ARRÊTER", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    startRecording()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB94761),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("●  DÉMARRER UN ENREGISTREMENT", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(
                    if (recordingPaused) {
                        "Le compteur est arrêté. Appuie sur Reprendre pour continuer dans le même fichier."
                    } else if (recording) {
                        "La capture continue même lorsque tu changes d'écran."
                    } else {
                        "Pause, reprise et sauvegarde seront disponibles pendant la capture."
                    },
                    color = Color(0xFF8F9FB2),
                    fontSize = 11.sp
                )
            }
        }

        if (message.isNotBlank()) {
            Text(
                message,
                color = Color(0xFF9DB0C6),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "MES FICHIERS",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    items.size.toString() + " enregistrement(s) • Musique / Senshinia",
                    color = Color(0xFF8393A9),
                    fontSize = 11.sp
                )
            }
            TextButton(onClick = { refresh++ }) {
                Text("ACTUALISER", color = Color(0xFF78C9B2), fontSize = 10.sp)
            }
        }

        if (items.isEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111B28)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("♫", color = Color(0xFFEF7185), fontSize = 30.sp)
                    Text(
                        "Aucun enregistrement pour le moment",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Tes fichiers apparaîtront ici après leur sauvegarde.",
                        color = Color(0xFF8999AC),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items.forEach { item ->
                RecordingCard(
                    item = item,
                    transcript = transcriptMap[transcriptToken(item)].orEmpty(),
                    transcriptExpanded = expandedTranscripts[transcriptToken(item)] == true,
                    transcribing = transcribingToken == transcriptToken(item),
                    playing = playingId == item.id,
                    playbackLoading = loadingId == item.id,
                    playbackPaused = playbackPaused,
                    playbackPositionMs = if (playingId == item.id) playbackPositionMs else 0L,
                    playbackDurationMs = if (playingId == item.id) playbackDurationMs else item.durationMs,
                    onTogglePlay = { togglePlayback(item) },
                    onStopPlayback = { stopPlayer() },
                    onTranscribe = { startTranscription(item) },
                    onToggleTranscript = {
                        val token = transcriptToken(item)
                        expandedTranscripts[token] = expandedTranscripts[token] != true
                    },
                    onCopyTranscript = {
                        val text = transcriptMap[transcriptToken(item)].orEmpty()
                        if (text.isNotBlank()) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Transcription Senshinia", text))
                            Toast.makeText(context, "Transcription copiée.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDelete = { deleteTarget = item }
                )
            }
        }

        Text(
            "Les transcriptions sont calculées hors ligne avec le modèle français installé. Elles restent stockées dans les données de Senshinia.",
            color = Color(0xFF73849A),
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(Modifier.height(10.dp))
    }

    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Supprimer cet enregistrement ?") },
            text = { Text("Le fichier audio et sa transcription locale seront supprimés.") },
            confirmButton = {
                TextButton(onClick = {
                    delete(target)
                    deleteTarget = null
                }) {
                    Text("SUPPRIMER", color = Color(0xFFE36D85))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("ANNULER")
                }
            }
        )
    }
}

@Composable
private fun RecorderWaveform(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "senshin-recorder-wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 950 else 2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "senshin-recorder-wave-phase"
    )
    Canvas(
        Modifier.fillMaxWidth()
            .height(56.dp)
            .background(Color(0xFF0F1824), RoundedCornerShape(16.dp))
    ) {
        val count = 42
        val slot = size.width / count.toFloat()
        for (index in 0 until count) {
            val wave = abs(sin(index * 0.47 + if (active) phase.toDouble() else 0.0))
            val envelope = 0.18 + 0.78 * wave
            val barHeight = (size.height * envelope * if (active) 0.88 else 0.34).toFloat()
                .coerceAtLeast(4f)
            val barWidth = (slot * 0.42f).coerceAtLeast(2f)
            drawRoundRect(
                color = if (active) Color(0xFFE66B82) else Color(0xFF527286),
                topLeft = Offset(index * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun RecordingCard(
    item: SenshinRecording,
    transcript: String,
    transcriptExpanded: Boolean,
    transcribing: Boolean,
    playing: Boolean,
    playbackLoading: Boolean,
    playbackPaused: Boolean,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    onTogglePlay: () -> Unit,
    onStopPlayback: () -> Unit,
    onTranscribe: () -> Unit,
    onToggleTranscript: () -> Unit,
    onCopyTranscript: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeMb = item.sizeBytes / (1024.0 * 1024.0)
    val sizeText = if (sizeMb >= 1.0) {
        String.format(Locale.FRANCE, "%.1f Mo", sizeMb)
    } else {
        (item.sizeBytes / 1024L).coerceAtLeast(1L).toString() + " Ko"
    }
    val duration = if (item.durationMs > 0L) formatAudioTime(item.durationMs) else "Durée inconnue"
    val date = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.FRANCE)
        .format(Date(item.dateAddedSeconds * 1000L))
    val totalDuration = playbackDurationMs.takeIf { it > 0L } ?: item.durationMs
    val playbackFraction = if (totalDuration > 0L) {
        (playbackPositionMs.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121D2B)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(0xFF26394D),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.size(43.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("♫", color = Color(0xFFEF8194), fontSize = 22.sp)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        item.name.removeSuffix(".m4a"),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        date + " • " + duration + " • " + sizeText,
                        color = Color(0xFF8394A9),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (playing || playbackLoading) {
                LinearProgressIndicator(
                    progress = playbackFraction,
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = Color(0xFF77C8B2),
                    trackColor = Color(0xFF2A3849)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatAudioTime(playbackPositionMs), color = Color(0xFF91A3B8), fontSize = 10.sp)
                    Text(
                        if (playbackLoading) "Chargement…" else formatAudioTime(totalDuration),
                        color = Color(0xFF91A3B8),
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        when {
                            playbackLoading -> "CHARGEMENT"
                            playing && !playbackPaused -> "Ⅱ  PAUSE"
                            playing && playbackPaused -> "▶  REPRENDRE"
                            else -> "▶  ÉCOUTER"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (playing || playbackLoading) {
                    OutlinedButton(
                        onClick = onStopPlayback,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF98A7))
                    ) {
                        Text("■  STOP", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTranscribe,
                    enabled = !transcribing,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF203F4A),
                        contentColor = Color(0xFF9DE0CD)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (transcribing) "TRANSCRIPTION…" else if (transcript.isNotBlank()) "REFaire LE TEXTE" else "TRANSCRIRE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onDelete) {
                    Text("SUPPRIMER", color = Color(0xFFE98295), fontSize = 10.sp)
                }
            }

            if (transcript.isNotBlank()) {
                HorizontalDivider(color = Color(0xFF29394C))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TRANSCRIPTION",
                        color = Color(0xFF91D8C4),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onCopyTranscript, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text("COPIER", color = Color(0xFF9EB4C8), fontSize = 9.sp)
                        }
                        TextButton(onClick = onToggleTranscript, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(
                                if (transcriptExpanded) "RÉDUIRE" else "LIRE",
                                color = Color(0xFF9DE0CD),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
                if (transcriptExpanded) {
                    Text(
                        transcript,
                        color = Color(0xFFD8E1EA),
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                } else {
                    Text(
                        transcript,
                        color = Color(0xFFADBAC8),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
