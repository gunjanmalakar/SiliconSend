package com.silicondreams.send.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.silicondreams.send.BuildConfig
import java.security.MessageDigest

/**
 * Anti-tamper check. If you paste your release certificate's SHA-256 into
 * BuildConfig.RELEASE_CERT_SHA256 (see SECURITY.md), the app refuses to run when it has been
 * re-signed — which is what a cloner must do to redistribute a modified copy.
 *
 * Honest note: this raises the cost of cloning; it does not make it impossible. A determined
 * attacker can patch the check out of a decompiled build. Combined with R8 obfuscation it stops
 * casual copying and resigned "mod" builds, which is the realistic goal.
 */
object SignatureGuard {

    fun isAuthentic(context: Context): Boolean {
        val expected = BuildConfig.RELEASE_CERT_SHA256.trim().replace(":", "").lowercase()
        if (expected.isEmpty()) return true // not configured (development) — allow

        return try {
            val certs: Array<android.content.pm.Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName, PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners ?: return false
            } else {
                @Suppress("DEPRECATION")
                val info = context.packageManager.getPackageInfo(
                    context.packageName, PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                info.signatures ?: return false
            }
            val md = MessageDigest.getInstance("SHA-256")
            certs.any { sig ->
                val hex = md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
                md.reset()
                hex == expected
            }
        } catch (_: Exception) {
            false
        }
    }
}
