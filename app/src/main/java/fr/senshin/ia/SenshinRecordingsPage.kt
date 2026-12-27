package fr.senshin.ia

import android.Manifest
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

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
                SenshinRecording(file.lastModified(), file.name, Uri.fromFile(file), 0L,
                    file.length(), file.lastModified() / 1000L, file)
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
                id, cursor.getString(nameIndex).orEmpty(),
                Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString()),
                cursor.getLong(durationIndex).coerceAtLeast(0L),
                cursor.getLong(sizeIndex).coerceAtLeast(0L),
                cursor.getLong(dateIndex).coerceAtLeast(0L)
            )
        }
    }
    return result
}

@Composable
fun SenshinRecordingsPage(
    context: Context,
    modifier: Modifier = Modifier,
    onStatus: (String) -> Unit
) {
    val items = remember { mutableStateListOf<SenshinRecording>() }
    val prefs = remember { context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE) }
    var recording by remember { mutableStateOf(prefs.getBoolean("recorder_active", false)) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var loadingId by remember { mutableStateOf<Long?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }

    fun stopPlayer() {
        val old = player
        player = null
        playingId = null
        loadingId = null
        try { old?.release() } catch (_: Exception) {}
    }

    fun startRecording() {
        try {
            WakeWordService.pause(context)
            SenshinRecorderService.start(context)
            recording = true
            message = "Démarrage demandé. La notification Senshinia confirmera que le microphone enregistre."
            onStatus(message)
        } catch (error: Exception) {
            recording = prefs.getBoolean("recorder_active", false)
            message = "L'enregistrement n'a pas démarré : " + (error.message ?: "microphone indisponible") + "."
            onStatus(message)
            WakeWordService.resume(context)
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
            next.setOnPreparedListener {
                it.start()
                loadingId = null
                playingId = item.id
            }
            next.setOnCompletionListener {
                try { it.release() } catch (_: Exception) {}
                if (player === it) {
                    player = null
                    playingId = null
                    loadingId = null
                }
            }
            next.setOnErrorListener { failed, what, extra ->
                try { failed.release() } catch (_: Exception) {}
                if (player === failed) {
                    player = null
                    playingId = null
                    loadingId = null
                }
                message = "Lecture impossible (erreur $what/$extra)."
                onStatus(message)
                true
            }
            if (item.legacyFile != null) next.setDataSource(item.legacyFile.absolutePath)
            else next.setDataSource(context, item.uri)
            next.prepareAsync()
        } catch (error: Exception) {
            stopPlayer()
            message = "Lecture impossible : " + (error.message ?: "fichier audio indisponible") + "."
            onStatus(message)
        }
    }

    fun delete(item: SenshinRecording) {
        if (playingId == item.id || loadingId == item.id) stopPlayer()
        try {
            val deleted = if (item.legacyFile != null) item.legacyFile.delete()
                else context.contentResolver.delete(item.uri, null, null) > 0
            message = if (deleted) "Enregistrement supprimé." else "Android n'a pas supprimé ce fichier."
            onStatus(message)
            refresh++
        } catch (error: Exception) {
            message = "Suppression impossible : " + (error.message ?: "accès refusé") + "."
            onStatus(message)
        }
    }

    LaunchedEffect(refresh) {
        while (true) {
            recording = prefs.getBoolean("recorder_active", false)
            val latest = withContext(Dispatchers.IO) {
                try { loadSenshinRecordings(context) } catch (_: Exception) { emptyList() }
            }
            items.clear()
            items.addAll(latest)
            delay(2_000L)
        }
    }
    DisposableEffect(Unit) { onDispose { stopPlayer() } }

    Column(
        modifier.fillMaxSize().background(Color(0xFF080B12))
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("MES ENREGISTREMENTS", color = Color.White, fontSize = 22.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(items.size.toString() + " fichier(s) • dossier Musique / Senshinia",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)

        Card(Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141D2A)),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (recording) "ENREGISTREMENT EN COURS" else "DICTAPHONE SENSHINIA",
                    color = if (recording) Color(0xFFFF8290) else Color.White,
                    fontWeight = FontWeight.Bold)
                Text(if (recording) "Le microphone enregistre. Tu peux arrêter et sauvegarder ici."
                    else "Les nouveaux fichiers sont enregistrés directement dans Senshinia.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                if (recording) {
                    Button(onClick = {
                        try {
                            SenshinRecorderService.stop(context)
                            message = "Arrêt demandé. Le fichier sera ajouté à la liste après sauvegarde."
                            onStatus(message)
                        } catch (error: Exception) {
                            message = "Impossible d'arrêter : " + (error.message ?: "service indisponible") + "."
                            onStatus(message)
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("ARRÊTER ET SAUVEGARDER")
                    }
                } else {
                    Button(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) startRecording()
                        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("NOUVEL ENREGISTREMENT")
                    }
                }
            }
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        if (items.isEmpty()) {
            Card(Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111824)),
                shape = RoundedCornerShape(16.dp)) {
                Text("Aucun enregistrement pour le moment. Lance le dictaphone : tes fichiers apparaîtront ici.",
                    Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            items.forEach { item ->
                Card(Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111824)),
                    shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                        val durationText = if (item.durationMs > 0L) {
                            val seconds = TimeUnit.MILLISECONDS.toSeconds(item.durationMs)
                            val hours = seconds / 3600L
                            val minutes = (seconds % 3600L) / 60L
                            val remainder = seconds % 60L
                            if (hours > 0L) "%02d:%02d:%02d".format(hours, minutes, remainder)
                            else "%02d:%02d".format(minutes, remainder)
                        } else "Durée inconnue"
                        val sizeMb = item.sizeBytes / (1024.0 * 1024.0)
                        val sizeText = if (sizeMb >= 1.0) String.format(Locale.FRANCE, "%.1f Mo", sizeMb)
                            else (item.sizeBytes / 1024L).coerceAtLeast(1L).toString() + " Ko"
                        Text(durationText + " • " + sizeText + " • " +
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
                                .format(Date(item.dateAddedSeconds * 1000L)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                if (playingId == item.id || loadingId == item.id) stopPlayer() else play(item)
                            }, modifier = Modifier.weight(1f)) {
                                Text(when {
                                    loadingId == item.id -> "CHARGEMENT…"
                                    playingId == item.id -> "ARRÊTER"
                                    else -> "ÉCOUTER"
                                })
                            }
                            TextButton(onClick = { delete(item) }) {
                                Text("SUPPRIMER", color = Color(0xFFFF8290))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
