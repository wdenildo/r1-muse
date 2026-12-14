package dev.cameronpak.muser1

import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import okhttp3.OkHttpClient

/**
 * Phone port: the certificate roots that Meta's Muse Gadget SDK refuses or warns about
 * (muse-gadget-sdk, linux/src/musegadget/tls.py, DISTRUSTED_ROOTS) are refused here too.
 *
 * An older phone such as a Moto G7 Play no longer gets trust-store updates, so the app keeps its own copy of
 * Android's system roots without them and uses it for every HTTPS connection it opens itself: OkHttp clients
 * through [museTrust], HttpsURLConnection through [install]. User-added roots are left out, as Android's
 * default network security config does for apps that target API 24 and later. WebView keeps Android's store.
 */
internal object SystemTrust {
    /** (certificate SHA-256, SubjectPublicKeyInfo SHA-256). The key hash also catches a reissue of the same root. */
    private val DISTRUSTED = listOf(
        // emSign ECC Root CA - G3: compromised
        "86a1ecba089c4a8d3bbe2734c612ba341d813e043cf9e8a862cd5c57a36bbe6b" to
            "8d417db2dd8bf5e3084d1e3f196d583849d81bdd4c00c70b9d39369e96b8c782",
        // Comodo AAA Services root: cross-signed the compromised intermediates
        "d7a7a0fb5d7e2731d771e9484ebcdef71d5f0c3e0a2948782bc83ee0ea699ef4" to
            "bd153ed7b0434f6886b17bce8bbe84ed340c7132d702a8f4fa318f756ecbd6f3",
        // emSign Root CA - C1: retired by Mozilla
        "125609aa301da0a249b97a8239cb6a34216f44dcac9f3954b14292f2e8c8608f" to
            "b7408b4d2be0238ba37004dd34e276c6019bd2f24c9db7d4980f5f6c359a4bcc",
        // emSign ECC Root CA - C3: retired by Mozilla
        "bc4d809b15189d78db3e1d8cf4f9726a795da1643ca5f1358e1ddb0edc0d7eb3" to
            "eabc185c4e82d942b1a5978ba3c0181487d6b3b9974e5c49f72f6d0bd9637150",
    )

    /** True on Android. Unit tests run on a desktop JVM, which has no AndroidCAStore. */
    private val onAndroid = System.getProperty("java.vm.name").orEmpty().contains("Dalvik", ignoreCase = true)

    internal fun isDistrusted(certificate: X509Certificate): Boolean = isDistrusted(certificate.encoded, certificate.publicKey.encoded)

    internal fun isDistrusted(certificateDer: ByteArray, publicKeyDer: ByteArray): Boolean {
        val whole = sha256(certificateDer); val key = sha256(publicKeyDer)
        return DISTRUSTED.any { it.first == whole || it.second == key }
    }

    /** How many system roots were left out; for the log, so a device check can confirm the filter ran. */
    @Volatile var removed = 0
        private set

    val trustManager: X509TrustManager by lazy {
        val system = KeyStore.getInstance("AndroidCAStore").apply { load(null) }
        val kept = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
        var dropped = 0
        for (alias in system.aliases()) {
            if (!alias.startsWith("system:")) continue
            val certificate = system.getCertificate(alias) as? X509Certificate ?: continue
            if (isDistrusted(certificate)) dropped++ else kept.setCertificateEntry(alias, certificate)
        }
        check(kept.size() > 0) { "The system trust store is empty or unreadable." }
        removed = dropped
        android.util.Log.i("MuseR1", "trust store: ${kept.size()} system roots, $dropped distrusted roots left out")
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(kept) }
            .trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    val socketFactory: SSLSocketFactory by lazy {
        SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustManager), null) }.socketFactory
    }

    /** Called once at app start: every HttpsURLConnection the app opens uses the filtered roots. */
    fun install() {
        if (onAndroid) HttpsURLConnection.setDefaultSSLSocketFactory(socketFactory)
    }

    private fun sha256(data: ByteArray) = MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

/** Use the filtered system roots for this client. A no-op in unit tests on a desktop JVM. */
internal fun OkHttpClient.Builder.museTrust(): OkHttpClient.Builder =
    if (System.getProperty("java.vm.name").orEmpty().contains("Dalvik", ignoreCase = true))
        sslSocketFactory(SystemTrust.socketFactory, SystemTrust.trustManager)
    else this
