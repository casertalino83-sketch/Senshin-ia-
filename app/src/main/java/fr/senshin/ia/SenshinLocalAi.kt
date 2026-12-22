package fr.senshin.ia

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.flow.collect

sealed class SenshinAiResult {
    data class Answer(val text: String) : SenshinAiResult()
    data class Info(val message: String) : SenshinAiResult()
}

class SenshinLocalAi(context: Context) {
    private val appContext = context.applicationContext
    private val model = Generation.getClient()

    suspend fun prepare(onStatus: (String) -> Unit = {}): String? {
        return try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> null
                FeatureStatus.UNAVAILABLE ->
                    "Gemini Nano n'est pas encore disponible dans AICore sur ce téléphone. Vérifie les mises à jour Android et AICore."
                FeatureStatus.DOWNLOADING ->
                    "Le modèle IA est déjà en cours de téléchargement. Réessaie dans un instant."
                FeatureStatus.DOWNLOADABLE -> {
                    if (!hasUnmeteredNetwork()) {
                        return "Pour ne pas consommer ton forfait mobile, connecte-toi au Wi-Fi puis dis « prépare l'IA »."
                    }
                    onStatus("Téléchargement de Gemini Nano sur le téléphone…")
                    var failed = false
                    var lastReportedMb = -1L
                    model.download().collect { progress ->
                        when (progress) {
                            is DownloadStatus.DownloadStarted ->
                                onStatus("Téléchargement de l'IA locale commencé…")
                            is DownloadStatus.DownloadProgress -> {
                                val mb = progress.totalBytesDownloaded / (1024L * 1024L)
                                if (mb > lastReportedMb) {
                                    lastReportedMb = mb
                                    onStatus("Préparation de l'IA locale : $mb Mo téléchargés…")
                                }
                            }
                            DownloadStatus.DownloadCompleted ->
                                onStatus("Modèle IA téléchargé. Initialisation…")
                            is DownloadStatus.DownloadFailed -> {
                                failed = true
                                onStatus("Le téléchargement de l'IA a échoué. Vérifie le Wi-Fi et AICore.")
                            }
                        }
                    }
                    if (failed || model.checkStatus() != FeatureStatus.AVAILABLE) {
                        "Le modèle IA n'est pas prêt. Vérifie AICore et réessaie avec « prépare l'IA »."
                    } else null
                }
                else -> "AICore indique un état inconnu. Vérifie les mises à jour Android et réessaie."
            }
        } catch (error: Exception) {
            android.util.Log.e("SenshinAI", "Préparation Gemini Nano impossible.", error)
            "Je n'arrive pas à préparer l'IA locale. Vérifie Android et AICore."
        }
    }

    suspend fun answer(
        question: String,
        history: List<Pair<Boolean, String>>,
        onStatus: (String) -> Unit = {}
    ): SenshinAiResult {
        val unavailable = prepare(onStatus)
        if (unavailable != null) return SenshinAiResult.Info(unavailable)
        return try {
            val prompt = buildString {
                appendLine("Tu es Senshinia, l’assistante vocale personnelle créée par Caserta Lino. Tu parles toujours en français, avec un ton naturel, clair, direct et concis.")
                appendLine("Si l’on te demande qui est ton créateur, réponds exactement : « Mon créateur est Caserta Lino. »")
                appendLine("Tu réponds aux questions générales, expliques les notions et aides à organiser le travail.")
                appendLine("Les actions d'appel, de ronde, de rappel et de note sont exécutées uniquement par les fonctions explicites de l'application. Ne prétends jamais avoir effectué une action.")
                appendLine("N'invente jamais un contact, un numéro, une note privée, une heure ou un fait de service.")
                appendLine("Tu fonctionnes localement et ne disposes pas d'informations en temps réel sur Internet. Signale cette limite pour les actualités, horaires, prix ou informations récentes.")
                appendLine("Historique récent :")
                history.takeLast(8).forEach { (fromUser, message) ->
                    append(if (fromUser) "Utilisateur : " else "Senshin : ")
                    appendLine(message.take(400))
                }
                appendLine("Nouvelle demande :")
                appendLine(question.take(1_200))
                append("Réponds oralement de manière concise. Si la demande est ambiguë, pose une seule question courte.")
            }
            onStatus("Je réfléchis avec l'IA locale…")
            val response = model.generateContent(prompt)
            val answer = response.candidates.firstOrNull()?.text?.trim().orEmpty()
            if (answer.isBlank()) SenshinAiResult.Info("Je n'ai pas trouvé de réponse. Reformule ta question.")
            else SenshinAiResult.Answer(answer.take(1_500))
        } catch (error: Exception) {
            android.util.Log.e("SenshinAI", "Génération locale impossible.", error)
            SenshinAiResult.Info("L'IA locale n'a pas répondu. Vérifie que Gemini Nano est installé et réessaie.")
        }
    }

    fun close() {
        try { model.close() } catch (_: Exception) { }
    }

    private fun hasUnmeteredNetwork(): Boolean {
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            !manager.isActiveNetworkMetered
    }
}
