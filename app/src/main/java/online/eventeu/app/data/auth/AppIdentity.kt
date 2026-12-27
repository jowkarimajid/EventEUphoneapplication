package online.eventeu.app.data.auth

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.security.MessageDigest

/**
 * SHA-1 of the certificates this installed copy is signed with, oldest first. Google compares them
 * and the package name with the Android OAuth client; Google Play signs with a key of its own.
 */
@Suppress("DEPRECATION")
fun installedSigningSha1(context: Context): List<String> = runCatching {
    val packages = context.packageManager
    val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.let {
            if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory
        }
    } else {
        packages.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
    }
    signatures.orEmpty().map { sha1Fingerprint(it.toByteArray()) }.distinct()
}.getOrDefault(emptyList())

internal fun sha1Fingerprint(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-1").digest(bytes).joinToString(":") { "%02X".format(it) }
