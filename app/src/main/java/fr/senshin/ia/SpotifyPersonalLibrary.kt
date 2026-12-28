package fr.senshin.ia

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SpotifyPersonalPlaylist(
    val id: String,
    val name: String,
    val uri: String,
    val owner: String
)

data class SpotifyPlaylistMatch(
    val playlist: SpotifyPersonalPlaylist,
    val score: Double
)

data class SpotifyVoiceRequest(
    val query: String,
    val searchOnly: Boolean
)

/**
 * Personal Spotify library:
 * - OAuth Authorization Code + PKCE, with no client secret in the APK/repository.
 * - Reads only the user's saved/followed playlists using playlist-read-private.
 * - Encrypts tokens and the cached private playlist names with Android Keystore AES-GCM.
 *
 * The Spotify Client ID is a public application identifier and is stored in app preferences.
 * The redirect URI must be registered exactly in the Spotify Developer Dashboard.
 */
object SpotifyPersonalLibrary {
    const val REDIRECT_URI = "senshinia://spotify/callback"
    private const val AUTH_PREFS = "senshin_spotify_oauth"
    private const val STATE_KEY = "spotify_oauth_state"
    private const val VERIFIER_KEY = "spotify_oauth_verifier"
    private const val CACHE_KEY = "personal_playlist_cache"
    private const val TOKEN_KEY = "token_bundle"
    private const val KEY_ALIAS = "senshin_spotify_library_aes_v1"
    private const val API_PLAYLISTS = "https://api.spotify.com/v1/me/playlists"
    private val random = SecureRandom()

    fun beginAuthorization(context: Context, clientId: String): String {
        val id = clientId.trim()
        if (id.isBlank()) return "Renseigne d'abord le Client ID Spotify dans Paramètres > Spotify."
        val verifierBytes = ByteArray(48).also(random::nextBytes)
        val verifier = Base64.encodeToString(
            verifierBytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        val stateBytes = ByteArray(24).also(random::nextBytes)
        val state = Base64.encodeToString(
            stateBytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putString(STATE_KEY, state)
            .putString(VERIFIER_KEY, verifier)
            .apply()

        val uri = Uri.Builder()
            .scheme("https")
            .authority("accounts.spotify.com")
            .appendPath("authorize")
            .appendQueryParameter("client_id", id)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", "playlist-read-private playlist-read-collaborative")
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .build()
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            "Connexion Spotify ouverte. Autorise l'accès à ta bibliothèque pour synchroniser tes playlists."
        } catch (error: Exception) {
            android.util.Log.e("SenshinSpotify", "Impossible d'ouvrir l'autorisation Spotify.", error)
            "Impossible d'ouvrir Spotify pour l'autorisation. Vérifie le navigateur du téléphone."
        }
    }

    fun finishAuthorization(context: Context, callback: Uri): String {
        val prefs = context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
        val expectedState = prefs.getString(STATE_KEY, "").orEmpty()
        val verifier = prefs.getString(VERIFIER_KEY, "").orEmpty()
        val returnedState = callback.getQueryParameter("state").orEmpty()
        val code = callback.getQueryParameter("code").orEmpty()
        val error = callback.getQueryParameter("error")
        prefs.edit().remove(STATE_KEY).remove(VERIFIER_KEY).apply()

        if (!error.isNullOrBlank()) return "Spotify a refusé l'autorisation : $error."
        if (code.isBlank() || verifier.isBlank() || expectedState.isBlank() || returnedState != expectedState) {
            return "La réponse Spotify n'a pas pu être vérifiée. Relance la connexion depuis Paramètres."
        }

        return try {
            val clientId = context.getSharedPreferences("senshin_local_data", Context.MODE_PRIVATE)
                .getString("spotify_client_id", "").orEmpty()
            if (clientId.isBlank()) return "Le Client ID Spotify n'est plus enregistré. Renseigne-le dans Paramètres."
            val tokenResponse = postForm(
                "https://accounts.spotify.com/api/token",
                mapOf(
                    "client_id" to clientId,
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "redirect_uri" to REDIRECT_URI,
                    "code_verifier" to verifier
                )
            )
            val accessToken = tokenResponse.optString("access_token")
            val refreshToken = tokenResponse.optString("refresh_token")
            if (accessToken.isBlank() || refreshToken.isBlank()) {
                throw IllegalStateException("Spotify n'a pas renvoyé les jetons attendus.")
            }
            val bundle = JSONObject()
                .put("access_token", accessToken)
                .put("refresh_token", refreshToken)
                .put("expires_at", System.currentTimeMillis() + tokenResponse.optLong("expires_in", 3600L) * 1000L)
            SecureStore.write(context, TOKEN_KEY, bundle.toString())
            syncPlaylistCache(context, accessToken)
            val count = cachedPlaylistCount(context)
            "Spotify connecté. $count playlists personnelles synchronisées."
        } catch (error: Exception) {
            android.util.Log.e("SenshinSpotify", "Connexion ou synchronisation Spotify impossible.", error)
            context.getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE).edit()
                .putString("last_status", "Synchronisation Spotify impossible : ${error.message ?: "erreur réseau"}.")
                .apply()
            "La connexion Spotify a échoué : ${error.message ?: "erreur réseau"}. Vérifie que le Client ID et l'URI de redirection sont enregistrés."
        }
    }

    fun cachedPlaylistCount(context: Context): Int =
        context.getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE)
            .getInt("playlist_count", 0)

    fun lastSyncStatus(context: Context): String =
        context.getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE)
            .getString("last_status", "Bibliothèque Spotify non synchronisée.").orEmpty()

    /** Synchronise the authenticated user's own playlists, refreshing the OAuth token if needed. */
    fun syncLibrary(context: Context, clientId: String): String {
        return try {
            val accessToken = validAccessToken(context, clientId)
            syncPlaylistCache(context, accessToken)
            val count = cachedPlaylistCount(context)
            "Spotify synchronisé : $count playlists personnelles disponibles."
        } catch (error: Exception) {
            android.util.Log.e("SenshinSpotify", "Synchronisation manuelle impossible.", error)
            "Synchronisation Spotify impossible : ${error.message ?: "reconnecte ton compte depuis Paramètres"}."
        }
    }

    private fun validAccessToken(context: Context, clientId: String): String {
        val raw = SecureStore.read(context, TOKEN_KEY)
            ?: throw IllegalStateException("Connecte d'abord ton compte Spotify dans Paramètres.")
        val bundle = JSONObject(raw)
        val accessToken = bundle.optString("access_token")
        val refreshToken = bundle.optString("refresh_token")
        val expiresAt = bundle.optLong("expires_at", 0L)
        if (accessToken.isBlank() || refreshToken.isBlank()) {
            throw IllegalStateException("La session Spotify est incomplète. Reconnecte ton compte.")
        }
        if (expiresAt > System.currentTimeMillis() + 60_000L) return accessToken

        val refreshed = postForm(
            "https://accounts.spotify.com/api/token",
            mapOf(
                "client_id" to clientId,
                "grant_type" to "refresh_token",
                "refresh_token" to refreshToken
            )
        )
        val newAccessToken = refreshed.optString("access_token")
        if (newAccessToken.isBlank()) throw IllegalStateException("Spotify n'a pas renouvelé la session.")
        bundle.put("access_token", newAccessToken)
            .put("expires_at", System.currentTimeMillis() + refreshed.optLong("expires_in", 3600L) * 1000L)
        refreshed.optString("refresh_token").takeIf { it.isNotBlank() }?.let {
            bundle.put("refresh_token", it)
        }
        SecureStore.write(context, TOKEN_KEY, bundle.toString())
        return newAccessToken
    }

    private fun syncPlaylistCache(context: Context, accessToken: String) {
        val playlists = fetchAllPlaylists(accessToken)
        SecureStore.write(context, CACHE_KEY, playlists.toString())
        context.getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE).edit()
            .putLong("last_sync_at", System.currentTimeMillis())
            .putInt("playlist_count", playlists.length())
            .putString("last_status", "Spotify synchronisé : ${playlists.length()} playlists personnelles.")
            .apply()
    }

    fun parseVoiceRequest(raw: String): SpotifyVoiceRequest? {
        val command = normalize(raw)
        val prefixes = listOf(
            "cherche une playlist ", "cherche ma playlist ", "cherche playlist ",
            "recherche une playlist ", "recherche ma playlist ", "recherche playlist ",
            "trouve une playlist ", "trouve ma playlist ", "trouve playlist "
        )
        val searchPrefix = prefixes.firstOrNull { command.startsWith(it) }
        if (searchPrefix != null) {
            val query = command.removePrefix(searchPrefix).trim()
            return SpotifyVoiceRequest(query, true)
        }
        if (command in setOf("cherche une playlist", "cherche ma playlist", "recherche une playlist", "trouve une playlist")) {
            return SpotifyVoiceRequest("", true)
        }

        val launchPrefixes = listOf(
            "lance ma playlist ", "lance la playlist ", "lance playlist ",
            "mets ma playlist ", "mets la playlist ", "mets playlist ",
            "joue ma playlist ", "joue la playlist ", "joue playlist ",
            "ecoute ma playlist ", "ecoute la playlist ", "ecoute playlist ",
            "demarre ma playlist ", "demarre la playlist ",
            "lance spotify playlist ", "mets spotify playlist "
        )
        val launchPrefix = launchPrefixes.firstOrNull { command.startsWith(it) }
        if (launchPrefix != null) {
            val query = command.removePrefix(launchPrefix).trim()
            if (query in setOf("preferee", "favorite", "favoritee", "prefere")) {
                return SpotifyVoiceRequest("__favorite__", false)
            }
            return query.takeIf { it.isNotBlank() }?.let { SpotifyVoiceRequest(it, false) }
        }

        val semanticMappings = listOf(
            "mets de la musique calme" to "calme jack hanma",
            "mets une musique calme" to "calme jack hanma",
            "mets du son calme" to "calme jack hanma",
            "musique calme" to "calme jack hanma",
            "mets de la musique pour la voiture" to "voiture",
            "mets la musique pour la voiture" to "voiture",
            "musique pour la voiture" to "voiture",
            "mets de la musique pour le sport" to "sport 2026",
            "musique pour le sport" to "sport 2026",
            "mets les musiques du moment" to "musiques du moment",
            "mets de la musique dbz" to "dbz",
            "mets la musique dbz" to "dbz"
        )
        semanticMappings.firstOrNull { command == it.first }?.let {
            return SpotifyVoiceRequest(it.second, false)
        }
        if (command in setOf("lance ma playlist", "mets ma playlist", "joue ma playlist", "ecoute ma playlist")) {
            return SpotifyVoiceRequest("", false)
        }
        return null
    }

    fun findMatches(context: Context, query: String, maximum: Int = 3): List<SpotifyPlaylistMatch> {
        val json = SecureStore.read(context, CACHE_KEY).orEmpty()
        if (json.isBlank()) return emptyList()
        val entries = JSONArray(json)
        return (0 until entries.length()).mapNotNull { index ->
            val item = entries.optJSONObject(index) ?: return@mapNotNull null
            val playlist = SpotifyPersonalPlaylist(
                id = item.optString("id"),
                name = item.optString("name"),
                uri = item.optString("uri"),
                owner = item.optString("owner")
            )
            if (playlist.id.isBlank() || playlist.uri.isBlank() || playlist.name.isBlank()) null
            else SpotifyPlaylistMatch(playlist, similarity(query, playlist.name))
        }.sortedByDescending { it.score }.take(maximum)
    }

    fun searchAndPlay(
        context: Context,
        clientId: String,
        request: SpotifyVoiceRequest,
        callback: (String) -> Unit
    ) {
        Thread {
            val message = runCatching {
                if (request.query.isBlank()) {
                    throw IllegalArgumentException(
                        if (request.searchOnly) "Dis-moi le nom de la playlist que tu veux chercher."
                        else "Dis-moi le nom de la playlist que tu veux lancer."
                    )
                }
                if (request.query == "__favorite__") {
                    throw IllegalStateException(
                        "Aucune playlist préférée n'est encore définie. Donne-moi le nom de ta playlist préférée."
                    )
                }
                val state = context.getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE)
                val stale = System.currentTimeMillis() - state.getLong("last_sync_at", 0L) > 6L * 60L * 60L * 1000L
                if (cachedPlaylistCount(context) == 0 || stale) {
                    val syncMessage = syncLibrary(context, clientId)
                    if (cachedPlaylistCount(context) == 0) {
                        throw IllegalStateException(syncMessage)
                    }
                }
                val matches = findMatches(context, request.query, 3)
                when {
                    request.query == "__favorite__" ->
                        "Aucune playlist préférée n'est définie. Dis le nom d'une de tes playlists."
                    request.query.isBlank() ->
                        if (request.searchOnly) "Quel nom de playlist dois-je chercher dans ta bibliothèque ?"
                        else "Quelle playlist de ta bibliothèque veux-tu lancer ?"
                    matches.isEmpty() -> "Je n'ai pas encore ta bibliothèque Spotify. Connecte ton compte dans Paramètres."
                    request.searchOnly -> {
                        val useful = matches.filter { it.score >= 0.42 }
                        if (useful.isEmpty()) "Je ne trouve pas de playlist personnelle correspondant à « ${request.query} »."
                        else "Dans tes playlists, les correspondances sont : " +
                            useful.joinToString(", ") { it.playlist.name } +
                            ". Dis « lance ma playlist » suivi du titre exact pour démarrer."
                    }
                    matches.first().score < 0.56 ->
                        "Je ne trouve pas de playlist personnelle assez proche de « ${request.query} ». Je préfère ne pas lancer la mauvaise."
                    matches.size > 1 && matches[0].score - matches[1].score < 0.10 ->
                        "J'ai plusieurs playlists proches : " +
                            matches.take(3).joinToString(", ") { it.playlist.name } +
                            ". Précise le titre pour éviter une erreur."
                    clientId.isBlank() ->
                        "Le Client ID Spotify manque. Renseigne-le dans Paramètres, section Spotify, puis relance la commande."
                    else -> ""
                }
            }.getOrElse {
                android.util.Log.e("SenshinSpotify", "Recherche/lancement de playlist impossible.", it)
                when (it) {
                    is IllegalArgumentException -> it.message ?: "Le nom de la playlist manque."
                    is IllegalStateException -> it.message ?: "La bibliothèque Spotify n'est pas disponible."
                    else -> "Erreur de recherche Spotify : ${it.message ?: "erreur inconnue"}."
                }
            }

            if (message.isNotBlank()) {
                android.os.Handler(android.os.Looper.getMainLooper()).post { callback(message) }
                return@Thread
            }

            val best = findMatches(context, request.query, 3).firstOrNull()
            if (best == null) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    callback("Je ne retrouve pas cette playlist dans ta bibliothèque Spotify.")
                }
                return@Thread
            }
            SpotifyRemotePlayback.playPlaylist(context, clientId, best.playlist.uri) { success, result ->
                callback(if (success) "Je lance ta playlist ${best.playlist.name}." else result)
            }
        }.start()
    }

    private fun fetchAllPlaylists(accessToken: String): JSONArray {
        var offset = 0
        val output = JSONArray()
        while (offset <= 100_000) {
            // Build pagination from /me/playlists + offset rather than following
            // page.next blindly; Spotify's February 2026 changelog removed the
            // legacy /users/{id}/playlists endpoint that some next links referenced.
            val page = getJson("$API_PLAYLISTS?limit=50&offset=$offset", accessToken)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val owner = item.optJSONObject("owner")?.optString("display_name").orEmpty()
                output.put(
                    JSONObject()
                        .put("id", item.optString("id"))
                        .put("name", item.optString("name"))
                        .put("uri", item.optString("uri"))
                        .put("owner", owner)
                )
            }
            if (items.length() < 50 || page.isNull("next")) break
            offset += items.length()
        }
        return output
    }

    private fun normalize(value: String): String {
        var text = java.text.Normalizer.normalize(
            value.lowercase(Locale.FRANCE).replace("’", "'"),
            java.text.Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        text = text.replace("calme jack and ma", "calme jack hanma")
            .replace("calme jack and me", "calme jack hanma")
            .replace("calm jack and ma", "calme jack hanma")
            .replace("calme jack anma", "calme jack hanma")
            .replace("calme jack han ma", "calme jack hanma")
            .replace("calm jack anma", "calme jack hanma")
            .replace("jack anma", "jack hanma")
            .replace("jack han ma", "jack hanma")
            .replace("jack and ma", "jack hanma")
            .replace("jack and me", "jack hanma")
            .replace("jack an ma", "jack hanma")
            .replace("han ma", "hanma")
        return text
    }

    private fun similarity(query: String, title: String): Double {
        val q = normalize(query)
        val t = normalize(title)
        if (q.isBlank() || t.isBlank()) return 0.0
        if (q == t) return 1.0
        if (t.contains(q) || q.contains(t)) return 0.92
        val maxLength = maxOf(q.length, t.length).coerceAtLeast(1)
        val edit = 1.0 - levenshtein(q, t).toDouble() / maxLength
        val qTokens = q.split(" ").filter { it.length > 1 }.toSet()
        val tTokens = t.split(" ").filter { it.length > 1 }.toSet()
        val token = if (qTokens.isEmpty() || tTokens.isEmpty()) 0.0
        else qTokens.intersect(tTokens).size.toDouble() / qTokens.union(tTokens).size
        return maxOf(edit, token * 0.82)
    }

    private fun levenshtein(first: String, second: String): Int {
        var previous = IntArray(second.length + 1) { it }
        for (i in first.indices) {
            val current = IntArray(second.length + 1)
            current[0] = i + 1
            for (j in second.indices) {
                val cost = if (first[i] == second[j]) 0 else 1
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + cost
                )
            }
            previous = current
        }
        return previous[second.length]
    }

    private fun postForm(endpoint: String, values: Map<String, String>): JSONObject {
        val body = values.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 12_000
            connection.readTimeout = 18_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Spotify token HTTP $code: $text")
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(endpoint: String, token: String): JSONObject {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 18_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Spotify API HTTP $code: $text")
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private object SecureStore {
        fun read(context: Context, key: String): String? {
            val encoded = context.getSharedPreferences("senshin_spotify_secure", Context.MODE_PRIVATE)
                .getString(key, null) ?: return null
            return runCatching {
                val packed = Base64.decode(encoded, Base64.NO_WRAP)
                val ivLength = packed.first().toInt()
                val iv = packed.copyOfRange(1, 1 + ivLength)
                val cipherText = packed.copyOfRange(1 + ivLength, packed.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
                String(cipher.doFinal(cipherText), Charsets.UTF_8)
            }.onFailure {
                android.util.Log.e("SenshinSpotify", "Impossible de déchiffrer le cache Spotify.", it)
            }.getOrNull()
        }

        fun write(context: Context, key: String, value: String) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val packed = ByteArrayOutputStream().apply {
                write(cipher.iv.size)
                write(cipher.iv)
                write(encrypted)
            }.toByteArray()
            context.getSharedPreferences("senshin_spotify_secure", Context.MODE_PRIVATE).edit()
                .putString(key, Base64.encodeToString(packed, Base64.NO_WRAP))
                .apply()
        }

        private fun getOrCreateKey(): SecretKey {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = store.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            return generator.generateKey()
        }
    }
}

/**
 * The Spotify login callback is deliberately isolated from the voice recognition
 * activity so the wake-word and microphone flow never gets involved in OAuth.
 */
class SpotifyAuthCallbackActivity : android.app.Activity() {
    private var handled = false

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        handleCallback(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCallback(intent)
    }

    private fun handleCallback(intent: Intent?) {
        if (handled) return
        val callback = intent?.data ?: run { finish(); return }
        if (callback.scheme != "senshinia" || callback.host != "spotify" || callback.path != "/callback") {
            finish()
            return
        }
        handled = true
        Thread {
            val result = SpotifyPersonalLibrary.finishAuthorization(this, callback)
            getSharedPreferences("senshin_spotify_state", Context.MODE_PRIVATE).edit()
                .putString("last_status", result)
                .apply()
            runOnUiThread { finish() }
        }.start()
    }
}
