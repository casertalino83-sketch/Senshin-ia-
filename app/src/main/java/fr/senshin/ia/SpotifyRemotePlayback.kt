// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Record each change/test in .senshinia/CHANGE_LOG.md and update PROJECT_STATUS.md
// plus .senshinia/CONTINUITY.md. This bridge must receive a foreground Activity.
package fr.senshin.ia

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.Lifecycle
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Spotify App Remote bridge for explicit, foreground voice requests.
 *
 * Spotify's built-in authorization view can be blocked by Android when the
 * Spotify client attempts to start it from the background. Keep the real
 * foreground Activity all the way to SpotifyAppRemote.connect(); never replace
 * it with applicationContext. Search itself may run on a worker, so this class
 * switches back to the main Looper before touching the SDK.
 */
object SpotifyRemotePlayback {
    private const val TAG = "SenshinSpotifyRemote"
    private const val CONNECTION_TIMEOUT_MS = 25_000L

    fun playPlaylist(
        context: Context,
        clientId: String,
        playlistUri: String,
        callback: (Boolean, String) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            deliverOnMain(callback, false,
                "Je ne peux pas ouvrir l'autorisation Spotify depuis ce contexte. Ouvre SenshinIA puis redis ta commande.")
            return
        }

        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post {
                playPlaylist(activity, clientId, playlistUri, callback)
            }
            return
        }

        if (activity.isFinishing || activity.isDestroyed ||
            !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            callback(false,
                "SenshinIA doit être affichée au premier plan pour autoriser Spotify. Rouvre SenshinIA puis redis ta commande.")
            return
        }

        val id = clientId.trim()
        if (id.isBlank()) {
            callback(false, "Le Client ID Spotify manque. Va dans Paramètres > Spotify pour le renseigner.")
            return
        }

        if (activity.packageManager.getLaunchIntentForPackage("com.spotify.music") == null) {
            callback(false, "Spotify n'est pas installé sur ce téléphone. Installe Spotify puis réessaie.")
            return
        }

        Log.i(TAG, "Connexion App Remote depuis ${activity.javaClass.simpleName}; état=${activity.lifecycle.currentState}; application=${activity.packageName}")

        val mainHandler = Handler(Looper.getMainLooper())
        val delivered = AtomicBoolean(false)
        var timeout: Runnable? = null
        var connectedRemote: SpotifyAppRemote? = null

        fun finish(success: Boolean, message: String) {
            if (!delivered.compareAndSet(false, true)) return
            timeout?.let(mainHandler::removeCallbacks)
            connectedRemote?.let {
                runCatching { SpotifyAppRemote.disconnect(it) }
                    .onFailure { error -> Log.w(TAG, "Déconnexion App Remote impossible.", error) }
            }
            Log.i(TAG, "Résultat App Remote: success=$success; message=$message")
            callback(success, message)
        }

        timeout = Runnable {
            Log.e(TAG, "Timeout pendant la connexion/la commande Spotify.")
            finish(
                false,
                "La connexion Spotify App Remote n'a pas répondu après 25 secondes. Ouvre Spotify une fois, vérifie que ton compte est connecté, reviens dans SenshinIA et réessaie."
            )
        }
        mainHandler.postDelayed(timeout!!, CONNECTION_TIMEOUT_MS)

        val params = ConnectionParams.Builder(id)
            .setRedirectUri(SpotifyPersonalLibrary.REDIRECT_URI)
            .showAuthView(true)
            .build()

        try {
            // Important: pass the resumed Activity, not applicationContext.
            // Spotify's built-in app-remote-control consent flow is launched
            // by the SDK and needs the visible Activity as its caller context.
            SpotifyAppRemote.connect(activity, params, object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    if (delivered.get()) {
                        SpotifyAppRemote.disconnect(appRemote)
                        return
                    }
                    connectedRemote = appRemote
                    Log.i(TAG, "Connexion App Remote établie; envoi de l'URI playlist.")
                    try {
                        appRemote.playerApi.play(playlistUri)
                            .setResultCallback {
                                finish(true, "Lecture Spotify démarrée.")
                            }
                            .setErrorCallback { error ->
                                Log.e(TAG, "Spotify a refusé la commande de lecture.", error)
                                finish(
                                    false,
                                    "Spotify est connecté, mais a refusé le lancement de cette playlist : ${error.message ?: "commande impossible"}."
                                )
                            }
                    } catch (error: Exception) {
                        Log.e(TAG, "Exception pendant playerApi.play.", error)
                        finish(
                            false,
                            "Spotify s'est ouvert, mais la lecture n'a pas démarré : ${error.message ?: "erreur inconnue"}."
                        )
                    }
                }

                override fun onFailure(error: Throwable) {
                    Log.e(TAG, "Connexion Spotify App Remote impossible.", error)
                    val detail = error.message ?: error.javaClass.simpleName
                    val message = if (
                        error.javaClass.simpleName.contains("UserNotAuthorized", ignoreCase = true) ||
                        detail.contains("not authorized", ignoreCase = true)
                    ) {
                        "Spotify n'a pas encore autorisé SenshinIA à contrôler la lecture. Accepte l'autorisation Spotify si elle apparaît, puis réessaie."
                    } else {
                        "Connexion à Spotify impossible : $detail."
                    }
                    finish(false, message)
                }
            })
        } catch (error: Exception) {
            Log.e(TAG, "SpotifyAppRemote.connect a échoué.", error)
            finish(
                false,
                "Impossible d'ouvrir la connexion Spotify : ${error.message ?: "erreur inconnue"}."
            )
        }
    }

    private fun Context.findActivity(): Activity? {
        var current: Context = this
        while (true) {
            if (current is Activity) return current
            if (current !is ContextWrapper) return null
            val next = current.baseContext
            if (next === current) return null
            current = next
        }
    }

    private fun deliverOnMain(
        callback: (Boolean, String) -> Unit,
        success: Boolean,
        message: String
    ) {
        if (Looper.myLooper() == Looper.getMainLooper()) callback(success, message)
        else Handler(Looper.getMainLooper()).post { callback(success, message) }
    }
}
