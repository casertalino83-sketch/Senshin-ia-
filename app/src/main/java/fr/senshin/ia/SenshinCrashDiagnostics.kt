// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Update PROJECT_STATUS.md, .senshinia/CONTINUITY.md and .senshinia/CHANGE_LOG.md
// when changing crash diagnostics. Do not send reports automatically.
package fr.senshin.ia

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

class SenshiniaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val report = buildString {
                    appendLine("Senshinia crash report")
                    appendLine("Date: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.FRANCE).format(Date()))
                    appendLine("Package: " + packageName)
                    appendLine("Android API: " + Build.VERSION.SDK_INT)
                    appendLine("Manufacturer: " + Build.MANUFACTURER)
                    appendLine("Model: " + Build.MODEL)
                    appendLine("Thread: " + thread.name)
                    appendLine()
                    append(error.stackTraceToString())
                }.replace(
                    Regex("""(?<!\d)(?:\+33|0)[1-9](?:[\s.-]?\d{2}){4}(?!\d)"""),
                    "[numéro masqué]"
                )
                File(filesDir, "senshinia_last_crash.txt").writeText(report.take(80_000))
            } catch (_: Exception) {
                // Crash recording must never replace Android's normal crash handler.
            }
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }
}

internal object SenshinCrashDiagnostics {
    private const val REPORT_NAME = "senshinia_last_crash.txt"

    fun recordHandledCommandError(context: Context, error: Throwable) {
        try {
            val report = buildString {
                appendLine("Senshinia command error (caught)")
                appendLine("Date: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.FRANCE).format(Date()))
                appendLine("Package: " + context.packageName)
                appendLine("Android API: " + Build.VERSION.SDK_INT)
                appendLine("Manufacturer: " + Build.MANUFACTURER)
                appendLine("Model: " + Build.MODEL)
                appendLine("Source: voice command processing")
                appendLine()
                append(error.stackTraceToString())
            }
            File(context.filesDir, REPORT_NAME).writeText(report.take(80_000))
        } catch (writeError: Exception) {
            android.util.Log.e("SenshinDiagnostics", "Impossible d'enregistrer l'erreur de commande.", writeError)
        }
    }

    fun latestReport(context: Context): String? =
        runCatching { File(context.filesDir, REPORT_NAME).takeIf { it.exists() }?.readText() }.getOrNull()

    fun shareLatestReport(context: Context): Boolean {
        val report = latestReport(context) ?: return false
        return try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Rapport de plantage Senshinia")
                putExtra(Intent.EXTRA_TEXT, report)
            }
            context.startActivity(Intent.createChooser(send, "Partager le rapport Senshinia").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
internal fun SenshinCrashDiagnosticsCard(context: Context) {
    val hasReport = remember { mutableStateOf(SenshinCrashDiagnostics.latestReport(context) != null) }
    val status = remember { mutableStateOf("") }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("STABILITÉ DE SENSHINIA", style = MaterialTheme.typography.titleMedium)
            Text(
                if (hasReport.value) "Un incident précédent a été enregistré localement. Tu peux partager son rapport pour identifier l'erreur."
                else "Aucun incident non intercepté n'a encore été enregistré sur cette installation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    status.value = if (SenshinCrashDiagnostics.shareLatestReport(context)) {
                        "Choisis ChatGPT ou un autre moyen pour m'envoyer le rapport."
                    } else {
                        "Aucun rapport disponible, ou impossible d'ouvrir le partage."
                    }
                },
                enabled = hasReport.value,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Partager le dernier rapport d'erreur") }
            if (status.value.isNotBlank()) {
                Text(status.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "Ce rapport concerne uniquement Senshinia. Il ne peut pas récupérer les plantages de l'application ChatGPT.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
