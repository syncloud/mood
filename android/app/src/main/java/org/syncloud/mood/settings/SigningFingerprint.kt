package org.syncloud.mood.settings

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.security.MessageDigest

object SigningFingerprint {

    fun sha1(context: Context): String {
        val signature = signatures(context).firstOrNull() ?: return ""
        return format(MessageDigest.getInstance("SHA-1").digest(signature.toByteArray()))
    }

    fun format(digest: ByteArray): String =
        digest.joinToString(":") { (it.toInt() and 0xFF).toString(16).padStart(2, '0').uppercase() }

    @Suppress("DEPRECATION")
    private fun signatures(context: Context): List<Signature> {
        val packages = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners?.toList().orEmpty()
        } else {
            packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures?.toList().orEmpty()
        }
    }
}
