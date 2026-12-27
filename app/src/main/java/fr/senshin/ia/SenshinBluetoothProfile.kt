package fr.senshin.ia

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

/**
 * Exact-name allow-list for the user's earbuds. The active connected-device list
 * comes from Android's Bluetooth profiles, not from AudioDeviceInfo.productName,
 * which OEM audio HALs may expose under a different label.
 */
internal object SenshinBluetoothProfile {
    private const val PREFS = "senshin_headset_profile"
    private const val KEY_NAME = "approved_headset_name"
    private const val KEY_ADDRESS_SHA256 = "approved_headset_address_sha256"
    private const val KEY_PAUSE_DISABLED = "voice_pause_disabled"
    private const val KEY_POLICY_VERSION = "voice_pause_policy_version"
    private const val UNCONFIGURED_NAME = "__CONFIGURE_EXACT_HEADSET_NAME__"

    private val profileLock = Any()
    private var profileAdapter: BluetoothAdapter? = null
    private val profileProxies = mutableMapOf<Int, BluetoothProfile>()
    private val profileRequests = mutableSetOf<Int>()
    private val resolvedProfiles = mutableSetOf<Int>()

    private fun configuredHeadsetName(context: Context): String =
        context.getString(R.string.senshin_approved_headset_name).trim()

    private fun isConfiguredNameReady(context: Context): Boolean {
        val name = configuredHeadsetName(context)
        return name.isNotBlank() && name != UNCONFIGURED_NAME
    }

    private fun norm(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun localName(device: BluetoothDevice): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            device.alias?.takeIf { it.isNotBlank() } ?: device.name.orEmpty()
        } else {
            device.name.orEmpty()
        }

    // A2DP and HEADSET are the classic media/call profiles used by ordinary earbuds.
    // Hearing-aid and LE Audio proxies are optional; some HyperOS builds never deliver
    // callbacks for an unsupported optional profile, which must not block all detection.
    private fun requiredProfileIds(): List<Int> =
        listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)

    private fun optionalProfileIds(): List<Int> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(BluetoothProfile.HEARING_AID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(BluetoothProfile.LE_AUDIO)
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            synchronized(profileLock) {
                profileProxies[profile] = proxy
                profileRequests.remove(profile)
                resolvedProfiles.add(profile)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            synchronized(profileLock) {
                profileProxies.remove(profile)
                profileRequests.remove(profile)
                resolvedProfiles.remove(profile)
            }
        }
    }

    private fun ensureProfileProxies(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) return false

        val adapter = try {
            context.getSystemService(BluetoothManager::class.java)?.adapter
        } catch (_: SecurityException) {
            null
        } ?: return false

        val toRequest = synchronized(profileLock) {
            if (profileAdapter !== adapter) {
                profileAdapter = adapter
                profileProxies.clear()
                profileRequests.clear()
                resolvedProfiles.clear()
            }
            (requiredProfileIds() + optionalProfileIds()).filter { profile ->
                profile !in profileProxies &&
                    profile !in profileRequests &&
                    profile !in resolvedProfiles
            }.also { profileRequests.addAll(it) }
        }

        toRequest.forEach { profile ->
            val accepted = try {
                adapter.getProfileProxy(context.applicationContext, profileListener, profile)
            } catch (error: Exception) {
                android.util.Log.w("SenshinBluetooth", "Impossible de demander le profil Bluetooth " + profile + ".", error)
                false
            }
            if (!accepted) {
                synchronized(profileLock) {
                    profileRequests.remove(profile)
                    resolvedProfiles.add(profile)
                }
            }
        }

        return synchronized(profileLock) {
            // Wait only for the two classic core profiles. Optional profiles never
            // hold the whole headset allow-list in a permanent "not ready" state.
            requiredProfileIds().all { it in resolvedProfiles || it in profileProxies }
        }
    }

    private fun activeProfileDevices(context: Context): List<BluetoothDevice>? {
        if (!ensureProfileProxies(context)) return null
        val proxies = synchronized(profileLock) { profileProxies.values.toList() }
        return try {
            proxies.flatMap { proxy -> proxy.connectedDevices }
                .distinctBy { device -> device.address.uppercase(Locale.ROOT) }
        } catch (error: SecurityException) {
            android.util.Log.w("SenshinBluetooth", "Accès à la liste des appareils Bluetooth refusé.", error)
            null
        } catch (error: Exception) {
            android.util.Log.w("SenshinBluetooth", "Lecture des appareils Bluetooth connectés impossible.", error)
            null
        }
    }

    private fun readConnectedBluetoothOutputNames(context: Context): List<String> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        return try {
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter { device ->
                    device.isSink && (
                        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                        )
                }
                .map { it.productName?.toString()?.trim().orEmpty() }
                .filter { it.isNotBlank() }
                .distinctBy(::norm)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fingerprintForAddress(address: String): String? {
        val normalizedAddress = address.trim().uppercase(Locale.ROOT)
        if (!BluetoothAdapter.checkBluetoothAddress(normalizedAddress)) return null
        return MessageDigest.getInstance("SHA-256")
            .digest(normalizedAddress.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    private fun migrateVoicePausePolicy(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_POLICY_VERSION, 0) < 2) {
            prefs.edit()
                .putBoolean(KEY_PAUSE_DISABLED, false)
                .putInt(KEY_POLICY_VERSION, 2)
                .apply()
        }
    }

    fun connectedBluetoothOutputNames(context: Context): List<String> =
        readConnectedBluetoothOutputNames(context)

    fun initialize(context: Context) {
        ensureProfileProxies(context.applicationContext)
    }

    fun diagnosticSummary(context: Context): String {
        val outputs = readConnectedBluetoothOutputNames(context)
        val devices = activeProfileDevices(context)
            ?: return "profils Bluetooth en initialisation"
        if (devices.isEmpty()) return "aucun profil audio connecté ; sorties=$outputs"
        val names = devices.mapNotNull { device ->
            try { localName(device).takeIf { it.isNotBlank() } }
            catch (_: SecurityException) { null }
        }
        val approved = names.size == 1 && norm(names.single()) == norm(configuredHeadsetName(context))
        return if (approved) {
            "écouteurs sport connectés ; sorties audio=$outputs"
        } else {
            "appareils Bluetooth connectés=$names ; sorties audio=$outputs"
        }
    }

    /**
     * The only accepted device must be the one physically connected to an audio
     * Bluetooth profile, and its Android paired-device alias must exactly match
     * "écouteurs sport". A connected car or second headset makes the check fail.
     */
    /**
     * HyperOS sometimes exposes the selected Bluetooth audio route to AudioManager
     * but does not deliver a BluetoothProfile proxy callback to third-party apps.
     * Permit a fallback only when there is exactly one BT audio output, its exposed
     * route name is the exact configured alias, and exactly one paired device has
     * that alias. A car or a generically named route never passes this fallback.
     */
    private fun isApprovedByExactUniqueAudioRoute(
        context: Context,
        expectedName: String,
        outputs: List<String>,
        prefs: android.content.SharedPreferences
    ): Boolean {
        if (outputs.size != 1 || norm(outputs.single()) != norm(expectedName)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) return false

        val adapter = try {
            context.getSystemService(BluetoothManager::class.java)?.adapter
        } catch (_: SecurityException) {
            null
        } ?: return false
        val matching = try {
            adapter.bondedDevices.filter { device ->
                try { norm(localName(device)) == norm(expectedName) }
                catch (_: SecurityException) { false }
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinBluetooth", "Liste des écouteurs appairés indisponible.", error)
            return false
        }
        if (matching.size != 1) return false
        val fingerprint = fingerprintForAddress(matching.single().address) ?: return false
        val savedName = prefs.getString(KEY_NAME, "").orEmpty()
        val savedFingerprint = prefs.getString(KEY_ADDRESS_SHA256, "").orEmpty()
        if (savedFingerprint.isBlank() || norm(savedName) != norm(expectedName)) {
            prefs.edit()
                .putString(KEY_NAME, expectedName)
                .putString(KEY_ADDRESS_SHA256, fingerprint)
                .apply()
            android.util.Log.i(
                "SenshinBluetooth",
                "Écouteurs confirmés via route audio et appairage uniques : " + expectedName + "."
            )
            return true
        }
        return fingerprint == savedFingerprint
    }

    fun isApprovedHeadsetConnected(context: Context): Boolean {
        if (!isConfiguredNameReady(context)) return false
        migrateVoicePausePolicy(context)

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_PAUSE_DISABLED, false)) return false

        val expectedName = configuredHeadsetName(context)
        val outputs = readConnectedBluetoothOutputNames(context)
        // Some HyperOS builds omit the selected A2DP sink from AudioManager while the
        // Bluetooth profile proxy still exposes the one connected headset.
        // Multiple distinct outputs remain a hard safety block.
        if (outputs.size > 1) {
            android.util.Log.d("SenshinBluetooth", "Pause refusée : plusieurs sorties Bluetooth actives : " + outputs + ".")
            return false
        }

        val activeDevices = activeProfileDevices(context)
        if (activeDevices == null || activeDevices.isEmpty()) {
            if (outputs.isEmpty()) return false
            val fallbackApproved = isApprovedByExactUniqueAudioRoute(
                context, expectedName, outputs, prefs
            )
            if (!fallbackApproved) {
                android.util.Log.d(
                    "SenshinBluetooth",
                    "Pause refusée : profils Bluetooth non exposés et route audio non suffisamment identifiée ; sorties=" + outputs + "."
                )
            }
            return fallbackApproved
        }
        if (activeDevices.size != 1) {
            android.util.Log.d(
                "SenshinBluetooth",
                "Pause refusée : " + activeDevices.size + " appareils Bluetooth audio connectés ; sorties=" + outputs + "."
            )
            return false
        }

        val device = activeDevices.single()
        val actualName = try { localName(device) } catch (_: SecurityException) { return false }
        if (norm(actualName) != norm(expectedName)) {
            android.util.Log.d(
                "SenshinBluetooth",
                "Pause refusée : appareil connecté « " + actualName + " » différent de « " + expectedName + " » ; sorties=" + outputs + "."
            )
            return false
        }

        val fingerprint = try { fingerprintForAddress(device.address) } catch (_: Exception) { null } ?: return false
        val savedName = prefs.getString(KEY_NAME, "").orEmpty()
        val savedFingerprint = prefs.getString(KEY_ADDRESS_SHA256, "").orEmpty()

        if (savedFingerprint.isBlank() || norm(savedName) != norm(expectedName)) {
            prefs.edit()
                .putString(KEY_NAME, expectedName)
                .putString(KEY_ADDRESS_SHA256, fingerprint)
                .apply()
            android.util.Log.i(
                "SenshinBluetooth",
                "Écouteurs autorisés reconnus via profil Bluetooth actif : " + expectedName + " ; sorties=" + outputs + "."
            )
            return true
        }

        val approved = fingerprint == savedFingerprint
        if (!approved) {
            android.util.Log.w(
                "SenshinBluetooth",
                "Pause refusée : l'alias est correct mais l'empreinte Bluetooth diffère."
            )
        }
        return approved
    }

    fun registerCurrentBluetoothOutput(context: Context): String? {
        if (!isConfiguredNameReady(context)) return null
        val expectedName = configuredHeadsetName(context)
        val outputs = readConnectedBluetoothOutputNames(context)
        if (outputs.isEmpty()) return null
        val devices = activeProfileDevices(context) ?: return null
        if (devices.size != 1) return null
        val device = devices.single()
        if (norm(localName(device)) != norm(expectedName)) return null
        val fingerprint = fingerprintForAddress(device.address) ?: return null

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, expectedName)
            .putString(KEY_ADDRESS_SHA256, fingerprint)
            .putBoolean(KEY_PAUSE_DISABLED, false)
            .apply()
        migrateVoicePausePolicy(context)
        return expectedName
    }

    fun approvedDeviceName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NAME, configuredHeadsetName(context)).orEmpty()

    fun clearApprovedDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_NAME)
            .remove(KEY_ADDRESS_SHA256)
            .putBoolean(KEY_PAUSE_DISABLED, true)
            .apply()
    }

    /** Return the approved earbud microphone only if Android exposes a matching input. */
    fun approvedBluetoothInputDevice(context: Context): AudioDeviceInfo? {
        if (!isApprovedHeadsetConnected(context)) return null
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            audio.getDevices(AudioManager.GET_DEVICES_INPUTS).firstOrNull { device ->
                device.isSource && (
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            device.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                    )
            }
        } catch (error: Exception) {
            android.util.Log.w("SenshinBluetooth", "Micro Bluetooth des écouteurs indisponible.", error)
            null
        }
    }

    /** Communication route for the approved paired headset only. */
    fun approvedCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !isApprovedHeadsetConnected(context)
        ) return null
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            audio.availableCommunicationDevices.firstOrNull { device ->
                device.isSink && (
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                    )
            }
        } catch (_: Exception) {
            null
        }
    }
}
