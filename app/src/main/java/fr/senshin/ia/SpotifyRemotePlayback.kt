package fr.senshin.ia

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Spotify's official App Remote bridge.
 *
 * SpotifyAppRemote.connect creates Android Handlers internally and must be called
 * from the main Looper. The whole connection path is marshalled to the UI thread.
 * A bounded timeout and a single-delivery guard prevent a voice request from
 * remaining forever in the "Je retrouve ta playlist" state.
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
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post {
                playPlaylist(context.applicationContext, clientId, playlistUri, callback)
            }
            return
        }

        val id = clientId.trim()
        if (id.isBlank()) {
            callback(false, "Le Client ID Spotify manque. Va dans Paramètres > Spotify pour le renseigner.")
            return
        }

        if (context.packageManager.getLaunchIntentForPackage("com.spotify.music") == null) {
            callback(false, "Spotify n'est pas installé sur ce téléphone. Installe Spotify puis réessaie.")
            return
        }

        val mainHandler = Handler(Looper.getMainLooper())
        val delivered = AtomicBoolean(false)
        var timeout: Runnable? = null
        var connectedRemote: SpotifyAppRemote? = null

        fun finish(success: Boolean, message: String) {
            if (!delivered.compareAndSet(false, true)) return
            timeout?.let(mainHandler::removeCallbacks)
            connectedRemote?.let { SpotifyAppRemote.disconnect(it) }
            callback(success, message)
        }

        timeout = Runnable {
            Log.e(TAG, "Timeout pendant la connexion/la commande Spotify.")
            finish(
                false,
                "Spotify n'a pas répondu après 25 secondes. Vérifie que l'application Spotify est ouverte, que ton compte est connecté et que SenshinIA est autorisée dans Spotify Developer."
            )
        }
        mainHandler.postDelayed(timeout!!, CONNECTION_TIMEOUT_MS)

        val params = ConnectionParams.Builder(id)
            .setRedirectUri(SpotifyPersonalLibrary.REDIRECT_URI)
            .showAuthView(true)
            .build()

        try {
            SpotifyAppRemote.connect(context.applicationContext, params, object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    if (delivered.get()) {
                        SpotifyAppRemote.disconnect(appRemote)
                        return
                    }
                    connectedRemote = appRemote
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
                        "Spotify n'a pas encore autorisé SenshinIA à contrôler la lecture. Ouvre Spotify, connecte ton compte, puis accepte l'autorisation demandée par SenshinIA."
                    } else {
                        "Connexion à Spotify impossible : $detail. Vérifie le Client ID, le package Android, le SHA-1 et le Redirect URI dans Spotify for Developers."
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
}
