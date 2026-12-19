package fr.senshin.ia

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object WakeWordModel {
    private const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-fr-0.22.zip"
    private const val MODEL_DIRECTORY = "vosk-model-fr"
    private const val ZIP_NAME = "vosk-model-small-fr-0.22.zip"

    fun directory(context: Context): File = File(context.filesDir, MODEL_DIRECTORY)

    fun isReady(context: Context): Boolean {
        val root = directory(context)
        return File(root, "am/final.mdl").isFile &&
            File(root, "conf/model.conf").isFile &&
            File(root, "graph/Gr.fst").isFile
    }

    fun downloadAndInstall(context: Context, onProgress: (String) -> Unit) {
        val appContext = context.applicationContext
        val main = Handler(Looper.getMainLooper())
        Thread {
            var connection: HttpURLConnection? = null
            val archive = File(appContext.filesDir, ZIP_NAME)
            val temporary = File(appContext.filesDir, "$MODEL_DIRECTORY.tmp")
            try {
                main.post { onProgress("Téléchargement du modèle français…") }
                connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                }
                connection.connect()
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("Téléchargement refusé (HTTP ${connection.responseCode}).")
                }
                val total = connection.contentLengthLong
                var received = 0L
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(archive).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var read: Int
                        var lastPercent = -1
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            received += read
                            if (total > 0) {
                                val percent = ((received * 100) / total).toInt().coerceIn(0, 100)
                                if (percent != lastPercent && (percent % 5 == 0 || percent == 100)) {
                                    lastPercent = percent
                                    main.post { onProgress("Téléchargement du modèle français : $percent %") }
                                }
                            }
                        }
                    }
                }

                main.post { onProgress("Installation du modèle vocal…") }
                if (temporary.exists()) temporary.deleteRecursively()
                temporary.mkdirs()
                val base = temporary.canonicalFile
                ZipInputStream(BufferedInputStream(FileInputStream(archive))).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val safeName = entry.name.replace('\\\\', '/').trimStart('/')
                        val prefix = "vosk-model-small-fr-0.22/"
                        val relative = if (safeName.startsWith(prefix)) safeName.removePrefix(prefix) else safeName
                        if (relative.isNotBlank()) {
                            val outputFile = File(temporary, relative).canonicalFile
                            if (!outputFile.path.startsWith(base.path + File.separator) && outputFile != base) {
                                throw SecurityException("Archive de modèle invalide.")
                            }
                            if (entry.isDirectory) {
                                outputFile.mkdirs()
                            } else {
                                outputFile.parentFile?.mkdirs()
                                FileOutputStream(outputFile).use { output ->
                                    val buffer = ByteArray(32 * 1024)
                                    var read: Int
                                    while (zip.read(buffer).also { read = it } != -1) {
                                        output.write(buffer, 0, read)
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }

                if (!File(temporary, "am/final.mdl").isFile ||
                    !File(temporary, "conf/model.conf").isFile ||
                    !File(temporary, "graph/Gr.fst").isFile
                ) {
                    throw IllegalStateException("Le modèle téléchargé est incomplet.")
                }

                val destination = directory(appContext)
                if (destination.exists()) destination.deleteRecursively()
                if (!temporary.renameTo(destination)) {
                    throw IllegalStateException("Impossible de finaliser l'installation du modèle.")
                }
                archive.delete()
                main.post { onProgress("Modèle français prêt. Le mode réveil peut être activé.") }
            } catch (error: Exception) {
                temporary.deleteRecursively()
                main.post { onProgress("Échec du modèle vocal : ${error.message ?: "erreur inconnue"}") }
            } finally {
                connection?.disconnect()
            }
        }.start()
    }
}
