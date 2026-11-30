package com.silicondreams.send.core

import android.content.Context
import com.silicondreams.send.BuildConfig

/** Tiny settings store: whether the Terms were accepted and the relay URL to use. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("silicon_send", Context.MODE_PRIVATE)

    companion object {
        const val TERMS_VERSION = 1 // bump to re-prompt after a Terms change
    }

    var acceptedTermsVersion: Int
        get() = sp.getInt("terms_version", 0)
        set(v) = sp.edit().putInt("terms_version", v).apply()

    val termsAccepted: Boolean get() = acceptedTermsVersion >= TERMS_VERSION

    var relayUrl: String
        get() = sp.getString("relay_url", null) ?: BuildConfig.DEFAULT_RELAY_URL
        set(v) = sp.edit().putString("relay_url", v).apply()
}
