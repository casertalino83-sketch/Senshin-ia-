package fr.senshin.ia

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

/** Explicit allow-list prevents car kits and speakers from being treated as earbuds. */
internal object SenshinBluetoothProfile {
    private const val PREFS = "senshin_headset_profile"
    private const val KEY_NAME = "approved_headset_name"
    private const val KEY_ADDRESS_SHA256 = "approved_headset_address_sha256"

    private data class BluetoothOutput(
        val name: String,
        val addressSha256: String
    )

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

    /**
     * AudioDeviceInfo.address is available from API 28. Android can hide or
     * anonymize it when Bluetooth access is unavailable, so only a valid
     * Bluetooth address is fingerprinted. The raw address is never persisted.
     */
    private fun addressFingerprint(device: AudioDeviceInfo): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return ""
        val address = try {
            device.address.trim()
        } catch (_: Exception) {
            ""
        }
        if (!BluetoothAdapter.checkBluetoothAddress(address)) return ""

        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(address.uppercase(Locale.ROOT).toByteArray(Charsets.UTF_8))
            digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        } catch (_: Exception) {
            ""
        }
    }

    private fun connectedBluetoothOutputs(context: Context): List<BluetoothOutput> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        return try {
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter(::isBluetoothSink)
                .mapNotNull { device ->
                    val name = device.productName?.toString()?.trim().orEmpty()
                    if (name.isBlank()) null
                    else BluetoothOutput(name, addressFingerprint(device))
                }
                // A2DP/SCO can expose the same physical headset through more than
                // one audio route. Prefer its device fingerprint when available.
                .distinctBy { output ->
                    output.addressSha256.takeIf { it.isNotBlank() } ?: "name:${norm(output.name)}"
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun connectedBluetoothOutputNames(context: Context): List<String> =
        connectedBluetoothOutputs(context).map { it.name }.distinctBy(::norm)

    /** Call while only the intended earbuds are connected. */
    fun registerCurrentBluetoothOutput(context: Context): String? {
        val outputs = connectedBluetoothOutputs(context)
        if (outputs.size != 1) return null

        val approved = outputs.single()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, approved.name)
            .putString(KEY_ADDRESS_SHA256, approved.addressSha256)
            .apply()
        return approved.name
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
        val savedName = norm(approvedDeviceName(context))
        if (savedName.isBlank()) return false

        val outputs = connectedBluetoothOutputs(context)
        val savedAddress = approvedAddressFingerprint(context)

        // New registrations use the hardware address fingerprint so another
        // device with the same advertised name cannot trigger the voice pause.
        if (savedAddress.isNotBlank()) {
            return outputs.any { it.addressSha256 == savedAddress }
        }

        // Older registrations (or Android versions that hide the address) fall
        // back to the name, but only when that name identifies one output.
        return outputs.count { norm(it.name) == savedName } == 1
    }

    /** Communication route for the named headset only; unavailable routes are rejected. */
    fun approvedCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val savedName = norm(approvedDeviceName(context))
        if (savedName.isBlank()) return null
        val savedAddress = approvedAddressFingerprint(context)
        val audio = context.getSystemService(AudioManager::class.java) ?: return null

        return try {
            val candidates = audio.availableCommunicationDevices.filter { device ->
                (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) &&
                    device.isSink
            }
            if (savedAddress.isNotBlank()) {
                candidates.firstOrNull { addressFingerprint(it) == savedAddress }
            } else {
                val matching = candidates.filter { norm(it.productName?.toString().orEmpty()) == savedName }
                matching.singleOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }
}
