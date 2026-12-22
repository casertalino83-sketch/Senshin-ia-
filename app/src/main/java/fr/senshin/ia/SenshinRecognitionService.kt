// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * VoiceInteractionService requires a declared RecognitionService component.
 * Android 12+ ignores the XML attribute at runtime, but older Android releases use it.
 * This adapter forwards recognition to the configured external speech engine and avoids
 * resolving itself to prevent recursive recognition requests.
 */
class SenshinRecognitionService : RecognitionService() {
    private val delegates = ConcurrentHashMap<Callback, SpeechRecognizer>()

    override fun onStartListening(recognizerIntent: Intent, listener: Callback) {
        releaseDelegate(listener, cancel = true)
        val component = resolveExternalRecognitionService()
        if (component == null) {
            Log.e(TAG, "Aucun moteur de reconnaissance externe disponible.")
            listener.error(SpeechRecognizer.ERROR_CLIENT)
            return
        }

        val recognizer = try {
            SpeechRecognizer.createSpeechRecognizer(this, component)
        } catch (error: Exception) {
            Log.e(TAG, "Impossible de créer le moteur vocal $component.", error)
            listener.error(SpeechRecognizer.ERROR_CLIENT)
            return
        }
        delegates[listener] = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listener.readyForSpeech(params ?: Bundle()) }
            override fun onBeginningOfSpeech() { listener.beginningOfSpeech() }
            override fun onRmsChanged(rmsdB: Float) { listener.rmsChanged(rmsdB) }
            override fun onBufferReceived(buffer: ByteArray?) { if (buffer != null) listener.bufferReceived(buffer) }
            override fun onEndOfSpeech() { listener.endOfSpeech() }
            override fun onError(error: Int) {
                listener.error(error)
                releaseDelegate(listener, cancel = false)
            }
            override fun onResults(results: Bundle?) {
                listener.results(results ?: Bundle())
                releaseDelegate(listener, cancel = false)
            }
            override fun onPartialResults(partialResults: Bundle?) { listener.partialResults(partialResults ?: Bundle()) }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        try {
            recognizer.startListening(Intent(recognizerIntent))
        } catch (error: Exception) {
            Log.e(TAG, "Le moteur vocal externe a refusé la demande.", error)
            listener.error(SpeechRecognizer.ERROR_CLIENT)
            releaseDelegate(listener, cancel = true)
        }
    }

    override fun onStopListening(listener: Callback) {
        try { delegates[listener]?.stopListening() }
        catch (error: Exception) { Log.w(TAG, "Arrêt du moteur vocal délégué impossible.", error) }
    }

    override fun onCancel(listener: Callback) {
        releaseDelegate(listener, cancel = true)
    }

    private fun resolveExternalRecognitionService(): ComponentName? {
        val configured = Settings.Secure.getString(contentResolver, "voice_recognition_service")
            ?.let(ComponentName::unflattenFromString)
        if (configured != null && configured.packageName != packageName && isRecognitionServiceInstalled(configured)) {
            return configured
        }
        val candidates = try {
            packageManager.queryIntentServices(Intent("android.speech.RecognitionService"), PackageManager.MATCH_DEFAULT_ONLY)
        } catch (error: Exception) {
            Log.e(TAG, "Recherche du moteur vocal système impossible.", error)
            emptyList()
        }
        return candidates.asSequence()
            .mapNotNull { it.serviceInfo }
            .firstOrNull { it.packageName != packageName && it.enabled && it.exported }
            ?.let { ComponentName(it.packageName, it.name) }
    }

    private fun isRecognitionServiceInstalled(component: ComponentName): Boolean =
        try {
            val info = packageManager.getServiceInfo(component, 0)
            info.enabled && info.exported
        } catch (_: Exception) { false }

    private fun releaseDelegate(listener: Callback, cancel: Boolean) {
        val recognizer = delegates.remove(listener) ?: return
        try { if (cancel) recognizer.cancel() } catch (_: Exception) {}
        try { recognizer.destroy() } catch (_: Exception) {}
    }

    override fun onDestroy() {
        delegates.keys.toList().forEach { releaseDelegate(it, cancel = true) }
        super.onDestroy()
    }

    companion object { private const val TAG = "SenshinRecognition" }
}
