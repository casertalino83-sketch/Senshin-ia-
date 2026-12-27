package fr.senshin.ia

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

/** Exact-name allow-list prevents car kits and speakers from being treated as earbuds. */
internal object SenshinBluetoothProfile {
    private const val PREFS = "senshin_headset_profile"
    private const val KEY_NAME = "approved_headset_name"
    private const val KEY_ADDRESS_SHA256 = "approved_headset_address_sha256"
    private const val KEY_PAUSE_DISABLED = "voice_pause_disabled"
    private const val KEY_POLICY_VERSION = "voice_pause_policy_version"
    private const val UNCONFIGURED_NAME = "__CONFIGURE_EXACT_HEADSET_NAME__"

    private fun configuredHeadsetName(context: Context): String =
        context.getString(R.string.senshin_approved_headset_name).trim()

    private fun isConfiguredNameReady(context: Context): Boolean {
        val name = configuredHeadsetName(context)
        return name.isNotBlank() && name != UNCONFIGURED_NAME
    }

    private fun norm(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")

    private fun isBluetoothSink(device: AudioDeviceInfo): Boolean {
        if (!device.isSink) return false
        return device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
    }

    private fun readConnectedBluetoothOutputNames(context: Context): List<String> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        return try {
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter(::isBluetoothSink)
                .map { it.productName?.toString()?.trim().orEmpty() }
                .filter { it.isNotBlank() }
                .distinctBy(::norm)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * AudioDeviceInfo.address is anonymized by Android's native audio server.
     * Resolve the exact configured output name against paired BluetoothDevice
     * entries instead. Only the SHA-256 fingerprint is persisted.
     */
    private fun pairedDeviceFingerprintForName(
        context: Context,
        outputName: String,
        expectedAlias: String
    ): String? {
        if (outputName.isBlank() || expectedAlias.isBlank()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) return null

        return try {
            val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
                ?: return null
            val matches = adapter.bondedDevices.filter { device ->
                // The label shown in Android's paired-device settings is a local alias
                // on modern Android, and may differ from the remote factory name.
                val localAlias = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    device.alias.orEmpty()
                } else {
                    device.name.orEmpty()
                }
                val outputMatchesDevice =
                    norm(device.name.orEmpty()) == norm(outputName) ||
                        norm(localAlias) == norm(outputName)
                outputMatchesDevice && norm(localAlias) == norm(expectedAlias)
            }
            if (matches.size != 1) return null

            val address = matches.single().address.trim().uppercase(Locale.ROOT)
            if (!BluetoothAdapter.checkBluetoothAddress(address)) return null

            val digest = MessageDigest.getInstance("SHA-256")
                .digest(address.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun connectedBluetoothOutputNames(context: Context): List<String> =
        readConnectedBluetoothOutputNames(context)

    /**
     * Optional explicit setup command. It can only bind the exact headphone
     * name configured for this build; other Bluetooth devices are rejected.
     */
    fun registerCurrentBluetoothOutput(context: Context): String? {
        migrateVoicePausePolicy(context)
        if (!isConfiguredNameReady(context)) return null
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val expectedName = configuredHeadsetName(context)
        val outputs = readConnectedBluetoothOutputNames(context)
        if (outputs.size != 1) return null

        val fingerprint = pairedDeviceFingerprintForName(context, outputs.single(), expectedName) ?: return null
        prefs.edit()
            .putString(KEY_NAME, expectedName)
            .putString(KEY_ADDRESS_SHA256, fingerprint)
            .putBoolean(KEY_PAUSE_DISABLED, false)
            .apply()
        return expectedName
    }

    fun approvedDeviceName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NAME, configuredHeadsetName(context)).orEmpty()

    private fun approvedAddressFingerprint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ADDRESS_SHA256, "").orEmpty()

    fun clearApprovedDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_NAME)
            .remove(KEY_ADDRESS_SHA256)
            .putBoolean(KEY_PAUSE_DISABLED, true)
            .apply()
    }

    private fun migrateVoicePausePolicy(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_POLICY_VERSION, 0) < 1) {
            // The user explicitly requested the configured headset-only pause again.
            // Clear a stale opt-out left by an earlier experimental version once.
            prefs.edit()
                .putBoolean(KEY_PAUSE_DISABLED, false)
                .putInt(KEY_POLICY_VERSION, 1)
                .apply()
        }
    }

    /**
     * Automatic allow-list check: no button or voice registration is required.
     * On the first unambiguous connection, save the paired-device fingerprint.
     * If a car/speaker/second Bluetooth output is also present, fail closed.
     */
    fun isApprovedHeadsetConnected(context: Context): Boolean {
        if (!isConfiguredNameReady(context)) return false
        migrateVoicePausePolicy(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_PAUSE_DISABLED, false)) return false

        val expectedName = configuredHeadsetName(context)
        val connected = readConnectedBluetoothOutputNames(context)
        if (connected.isEmpty()) return false

        // Android may expose A2DP, SCO and BLE endpoints simultaneously for one pair
        // of earbuds. Accept them only when every endpoint maps to the same paired
        // BluetoothDevice fingerprint. A car plus earbuds resolves to two fingerprints
        // and is therefore rejected.
        val fingerprints = connected.map { outputName ->
            pairedDeviceFingerprintForName(context, outputName, expectedName) ?: return false
        }.distinct()
        if (fingerprints.size != 1) return false
        val currentFingerprint = fingerprints.single()
        val savedName = prefs.getString(KEY_NAME, "").orEmpty()
        val savedFingerprint = prefs.getString(KEY_ADDRESS_SHA256, "").orEmpty()

        if (savedFingerprint.isBlank() || norm(savedName) != norm(expectedName)) {
            // Replace any legacy name-only/previously registered profile with the
            // exact user-approved headset configured in this build.
            prefs.edit()
                .putString(KEY_NAME, expectedName)
                .putString(KEY_ADDRESS_SHA256, currentFingerprint)
                .apply()
            return true
        }

        return currentFingerprint == savedFingerprint
    }

    /**
     * Return the microphone input exposed by Android for the exact approved earbuds.
     * This only selects an input that Android already makes available; it does not
     * start SCO or force communication mode, which could downgrade media playback.
     */
    fun approvedBluetoothInputDevice(context: Context): AudioDeviceInfo? {
        if (!isApprovedHeadsetConnected(context)) return null
        val savedName = approvedDeviceName(context)
        val savedFingerprint = approvedAddressFingerprint(context)
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            val candidates = audio.getDevices(AudioManager.GET_DEVICES_INPUTS).filter { device ->
                if (!device.isSource) return@filter false
                val bluetoothInput = device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        device.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                if (!bluetoothInput) return@filter false
                val inputName = device.productName?.toString().orEmpty()
                norm(inputName) == norm(savedName) ||
                    pairedDeviceFingerprintForName(context, inputName, savedName) == savedFingerprint
            }
            candidates.singleOrNull()
        } catch (error: Exception) {
            android.util.Log.w("SenshinBluetooth", "Micro Bluetooth des écouteurs indisponible.", error)
            null
        }
    }

    /** Communication route for the approved paired headset only. */
    fun approvedCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (!isApprovedHeadsetConnected(context)) return null

        val savedName = approvedDeviceName(context)
        val savedFingerprint = approvedAddressFingerprint(context)
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            val candidates = audio.availableCommunicationDevices.filter { device ->
                val outputName = device.productName?.toString().orEmpty()
                (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) &&
                    device.isSink &&
                    (norm(outputName) == norm(savedName) ||
                        pairedDeviceFingerprintForName(context, outputName, savedName) == savedFingerprint)
            }
            candidates.singleOrNull()
        } catch (_: Exception) {
            null
        }
    }
}
