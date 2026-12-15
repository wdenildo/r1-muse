package dev.cameronpak.muser1

import android.Manifest
import org.junit.Assert.*
import org.junit.Test

class PhoneCompatTest {
    @Test fun android10NeedsNoNewBluetoothPermissions() {
        assertEquals(emptyList<String>(),
            PhoneCompat.bluetoothFor(29, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE))
    }
    @Test fun android10ScansWithLocation() {
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION),
            PhoneCompat.bluetoothFor(29, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN))
    }
    @Test fun android12AsksForTheNewPermissions() {
        assertEquals(listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE),
            PhoneCompat.bluetoothFor(31, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE))
    }
    @Test fun readUpToStopsAtTheLimit() {
        val data = ByteArray(100_000) { (it % 251).toByte() }
        assertArrayEquals(data.copyOf(70_000), PhoneCompat.readUpTo(data.inputStream(), 70_000))
        assertArrayEquals(data, PhoneCompat.readUpTo(data.inputStream(), 6 * 1024 * 1024))
        assertEquals(0, PhoneCompat.readUpTo(ByteArray(0).inputStream(), 10).size)
    }
    @Test fun aPastedTokenIsOneWordAndNotALink() {
        assertTrue(PhoneCompat.looksLikeSdkToken("mgst_" + "a1B2c3D4e5F6g7H8"))
        assertFalse(PhoneCompat.looksLikeSdkToken("mgst_short"))
        assertFalse(PhoneCompat.looksLikeSdkToken("mgst_a1B2c3D4 e5F6g7H8"))
        assertFalse(PhoneCompat.looksLikeSdkToken("https://gadgets.muse.ai/settings/sdk-tokens"))
        assertFalse(PhoneCompat.looksLikeSdkToken(""))
    }
    @Test fun ordinaryKeysAreTrusted() {
        assertFalse(SystemTrust.isDistrusted(ByteArray(32) { 1 }, ByteArray(32) { 2 }))
    }
}
