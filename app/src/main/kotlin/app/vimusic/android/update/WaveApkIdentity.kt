package app.vimusic.android.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File

/** Parses identities with the platform package manager; policy stays Android-free. */
@Suppress("DEPRECATION")
internal object WaveApkIdentity {
    fun installed(context: Context): ApkIdentity? = runCatching {
        val flags = signingFlags()
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(
                context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else context.packageManager.getPackageInfo(context.packageName, flags)
        info.toIdentity()
    }.getOrNull()

    fun archive(context: Context, file: File): ApkIdentity? = runCatching {
        val flags = signingFlags()
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
        info?.toIdentity()
    }.getOrNull()

    private fun signingFlags(): Int = if (Build.VERSION.SDK_INT >= 28) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else PackageManager.GET_SIGNATURES

    private fun PackageInfo.toIdentity(): ApkIdentity = ApkIdentity(
        packageName = packageName,
        versionCode = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong(),
        signerCertificate = singleSignerCertificate()
    )

    private fun PackageInfo.singleSignerCertificate(): ByteArray? {
        if (Build.VERSION.SDK_INT < 28) {
            val current = signatures ?: return null
            return current.singleOrNull()?.toByteArray()?.takeIf { it.isNotEmpty() }
        }
        val signing = signingInfo ?: return null
        // Both multiple signers and any signing lineage/rotation are out of scope.
        if (signing.hasMultipleSigners()) return null
        val current = signing.apkContentsSigners?.singleOrNull()?.toByteArray() ?: return null
        val history = signing.signingCertificateHistory?.singleOrNull()?.toByteArray() ?: return null
        return current.takeIf { it.isNotEmpty() && it.contentEquals(history) }
    }
}
