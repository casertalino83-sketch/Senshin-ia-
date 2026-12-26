package fr.senshin.ia

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import java.text.Normalizer
import java.util.Locale

/** Explicit allow-list prevents car kits and speakers from being treated as earbuds. */
internal object SenshinBluetoothProfile {
    private const val PREFS = "senshin_headset_profile"
    private const val KEY_NAME = "approved_headset_name"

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

    fun connectedBluetoothOutputNames(context: Context): List<String> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        return try {
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter(::isBluetoothSink)
                .map { it.productName?.toString()?.trim().orEmpty() }
                .filter { it.isNotBlank() }
                .distinctBy(::norm)
        } catch (_: Exception) { emptyList() }
    }

    /** Call while only the intended earbuds are connected. */
    fun registerCurrentBluetoothOutput(context: Context): String? {
        val names = connectedBluetoothOutputNames(context)
        if (names.size != 1) return null
        val name = names.single()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_NAME, name).apply()
        return name
    }

    fun approvedDeviceName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NAME, "").orEmpty()

    fun clearApprovedDevice(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_NAME).apply()
    }

    fun isApprovedHeadsetConnected(context: Context): Boolean {
        val saved = norm(approvedDeviceName(context))
        return saved.isNotBlank() && connectedBluetoothOutputNames(context).any { norm(it) == saved }
    }

    /** Communication route for the named headset only; unavailable routes are rejected. */
    fun approvedCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val saved = norm(approvedDeviceName(context))
        if (saved.isBlank()) return null
        val audio = context.getSystemService(AudioManager::class.java) ?: return null
        return try {
            audio.availableCommunicationDevices.firstOrNull { device ->
                (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET) &&
                    norm(device.productName?.toString().orEmpty()) == saved
            }
        } catch (_: Exception) { null }
    }
}
