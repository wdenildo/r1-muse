package dev.cameronpak.muser1

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.InputStream

/**
 * Phone port: what the app needs to run on Android 10 (API 29), the minSdk it declares. The R1 runs Android 13
 * or 15, so these paths were never reached there.
 */
internal object PhoneCompat {
    /**
     * The runtime permissions still missing for these Bluetooth permissions. Android 12 (API 31) introduced
     * BLUETOOTH_CONNECT, BLUETOOTH_ADVERTISE and BLUETOOTH_SCAN. Before it, connecting and advertising need only
     * the install-time BLUETOOTH and BLUETOOTH_ADMIN (declared with maxSdkVersion 30), and scanning needs location.
     * Asking an older Android for the new names never succeeds, so pairing would never start.
     */
    fun missingBluetooth(context: Context, vararg permissions: String): List<String> =
        bluetoothFor(Build.VERSION.SDK_INT, *permissions)
            .filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }

    internal fun bluetoothFor(sdk: Int, vararg permissions: String): List<String> =
        if (sdk >= 31) permissions.distinct()
        else permissions.mapNotNull {
            when (it) {
                Manifest.permission.BLUETOOTH_SCAN -> Manifest.permission.ACCESS_FINE_LOCATION
                Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE -> null
                else -> it
            }
        }.distinct()

    /**
     * A pasted SDK token, before it is stored: one word, a sensible length, not a link. Tokens start with mgst_,
     * but the check does not insist on it, so a change of prefix on Muse's side does not lock the owner out.
     */
    fun looksLikeSdkToken(value: String): Boolean =
        value.length in 16..16384 && value.none { it.isWhitespace() } && !value.startsWith("http", ignoreCase = true)

    /** At most [limit] bytes. InputStream.readNBytes(int) only exists from Android 13 (API 33). */
    fun readUpTo(input: InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(minOf(limit, 64 * 1024))
        val buffer = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val n = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
}
