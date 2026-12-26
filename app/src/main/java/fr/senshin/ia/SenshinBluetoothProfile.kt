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

/** Explicit allow-list prevents car kits and speakers from being treated as earbuds. */
internal object SenshinBluetoothProfile {
    private const val PREFS = "senshin_headset_profile"
    private const val KEY_NAME = "approved_headset_name"
    private const val KEY_ADDRESS_SHA256 = "approved_headset_address_sha256"

    private fun norm(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")

    private fun isBluetoothSink(device: AudioDeviceInfo): Boolean {
        if (!device.isSink) return false
        return device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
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
     * Resolve the active output name against the paired BluetoothDevice list
     * instead. Only the SHA-256 fingerprint is persisted; the hardware address
     * itself is never written to preferences or logs.
     *
     * When multiple paired devices share a name, fail closed. AudioDeviceInfo
     * cannot tell us which of those same-named devices is the active route.
     */
    private fun pairedDeviceFingerprintForName(context: Context, outputName: String): String? {
        if (outputName.isBlank()) return null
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
                norm(device.name.orEmpty()) == norm(outputName)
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

    /** Call while only the intended earbuds are connected. */
    fun registerCurrentBluetoothOutput(context: Context): String? {
        val outputs = readConnectedBluetoothOutputNames(context)
        if (outputs.size != 1) return null

        val name = outputs.single()
        val fingerprint = pairedDeviceFingerprintForName(context, name) ?: return null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, name)
            .putString(KEY_ADDRESS_SHA256, fingerprint)
            .apply()
        return name
    }

    fun approvedDeviceName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NAME, "").orEmpty()

    private fun approvedAddressFingerprint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ADDRESS_SHA256, "").orEmpty()

    fun clearApprovedDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_NAME)
            .remove(KEY_ADDRESS_SHA256)
            .apply()
    }

    fun isApprovedHeadsetConnected(context: Context): Boolean {
        val savedName = approvedDeviceName(context)
        if (norm(savedName).isBlank()) return false

        val connected = readConnectedBluetoothOutputNames(context)
        // If a car, speaker or other Bluetooth output is connected at the same
        // time, AudioDeviceInfo cannot prove which one receives the media.
        // Fail closed rather than pausing audio on an ambiguous route.
        if (connected.size != 1 || norm(connected.single()) != norm(savedName)) return false

        val currentFingerprint = pairedDeviceFingerprintForName(context, savedName) ?: return false
        val savedFingerprint = approvedAddressFingerprint(context)

        if (savedFingerprint.isBlank()) {
            // Migrate a legacy name-only profile only when Android resolves that
            // name to exactly one paired device.
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_ADDRESS_SHA256, currentFingerprint)
                .apply()
            return true
        }
        return currentFingerprint == savedFingerprint
    }

    /** Communication route for the approved paired headset only. */
    fun approvedCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (!isApprovedHeadsetConnected(context)) return null

        val savedName = norm(approvedDeviceName(context))
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            val candidates = audio.availableCommunicationDevices.filter { device ->
                (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) &&
                    device.isSink &&
                    norm(device.productName?.toString().orEmpty()) == savedName
            }
            candidates.singleOrNull()
        } catch (_: Exception) {
            null
        }
    }
}
