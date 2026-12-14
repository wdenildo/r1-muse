package dev.cameronpak.muser1

import android.app.Application

class MuseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SystemTrust.install()   // phone port: filtered roots for HttpsURLConnection
    }
    val store by lazy { CredentialStore(this) }
    internal val displayHistory by lazy { DisplayHistory(this) }
}
