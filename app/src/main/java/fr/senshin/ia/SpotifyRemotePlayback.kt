package fr.senshin.ia

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote

/**
 * Spotify's official App Remote bridge. It opens the Spotify client and starts the
 * selected playlist URI instead of only displaying search results.
 */
object SpotifyRemotePlayback {
    fun playPlaylist(
        context: Context,
        clientId: String,
        playlistUri: String,
        callback: (Boolean, String) -> Unit
    ) {
        // Spotify App Remote creates Android Handlers internally and must only be
        // connected from a thread with the main Looper. Playlist matching runs on
        // a worker thread, so marshal the complete SDK connection onto the UI thread.
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post {
                playPlaylist(context.applicationContext, clientId, playlistUri, callback)
            }
            return
        }

        val id = clientId.trim()
        if (id.isBlank()) {
            callback(false, "Renseigne le Client ID Spotify dans Paramètres > Spotify.")
            return
        }
        val params = ConnectionParams.Builder(id)
            .setRedirectUri(SpotifyPersonalLibrary.REDIRECT_URI)
            .showAuthView(true)
            .build()

        SpotifyAppRemote.connect(context, params, object : Connector.ConnectionListener {
            override fun onConnected(appRemote: SpotifyAppRemote) {
                try {
                    appRemote.playerApi.play(playlistUri)
                        .setResultCallback {
                            SpotifyAppRemote.disconnect(appRemote)
                            Handler(Looper.getMainLooper()).post {
                                callback(true, "Lecture Spotify démarrée.")
                            }
                        }
                        .setErrorCallback { error ->
                            SpotifyAppRemote.disconnect(appRemote)
                            Handler(Looper.getMainLooper()).post {
                                callback(false, "Spotify a refusé la lecture : ${error.message ?: "commande impossible"}.")
                            }
                        }
                } catch (error: Exception) {
                    SpotifyAppRemote.disconnect(appRemote)
                    Handler(Looper.getMainLooper()).post {
                        callback(false, "Impossible de démarrer la playlist : ${error.message ?: "erreur Spotify"}.")
                    }
                }
            }

            override fun onFailure(error: Throwable) {
                Handler(Looper.getMainLooper()).post {
                    callback(
                        false,
                        "Connexion Spotify impossible. Vérifie que Spotify est installé, que le Client ID est correct et que Senshinia est autorisée dans Spotify. Détail : ${error.message ?: "non disponible"}."
                    )
                }
            }
        })
    }
}
