package app.vimusic.android.update

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.security.MessageDigest
import kotlinx.coroutines.sync.Mutex

/** A download cannot prune this file until staging has finished or failed. */
internal suspend fun <T> withProtectedApkLease(lock: Mutex, block: suspend () -> T): T? {
    if (!lock.tryLock()) return null
    return try { block() } finally { lock.unlock() }
}

/** Android-free checks used after streaming and by JVM tests. */
internal data class ApkIdentity(
    val packageName: String,
    val versionCode: Long,
    val signerCertificate: ByteArray?
)

internal enum class ApkVerificationFailure {
    Integrity,
    Package,
    Version,
    Signature
}

/** Cancellation is accepted only until the replacement's publication commit. */
internal class ApkPublicationGate {
    @Volatile var cancelled = false
        private set
    @Volatile var committed = false
        private set

    @Synchronized fun cancel(): Boolean {
        if (committed) return false
        cancelled = true
        return true
    }

    @Synchronized fun commit(): Boolean {
        if (cancelled) return false
        committed = true
        return true
    }
}

internal fun acceptsApkChunk(received: Long, chunkSize: Int, expectedSize: Long): Boolean =
    chunkSize >= 0 && received >= 0 && expectedSize in 1..MAX_WAVE_APK_BYTES &&
        received <= expectedSize && chunkSize.toLong() <= expectedSize - received

internal sealed class ApkCopyFailure : IOException() {
    class Network : ApkCopyFailure()
    class Storage : ApkCopyFailure()
    class Integrity : ApkCopyFailure()
}

internal fun copyBoundedApk(
    source: InputStream,
    sink: OutputStream,
    expectedSize: Long,
    deadlineNanos: Long,
    checkStopped: () -> Unit,
    setReadTimeout: (Int) -> Unit,
    onProgress: (Long) -> Unit,
    nowNanos: () -> Long = System::nanoTime
): ByteArray {
    if (expectedSize !in 1..MAX_WAVE_APK_BYTES) throw ApkCopyFailure.Integrity()
    val sha256 = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    var received = 0L
    while (true) {
        checkStopped()
        setReadTimeout(remainingTimeoutMillis(deadlineNanos, nowNanos())
            ?: throw ApkCopyFailure.Network())
        val count = try { source.read(buffer) } catch (_: IOException) { throw ApkCopyFailure.Network() }
        if (remainingTimeoutMillis(deadlineNanos, nowNanos()) == null) throw ApkCopyFailure.Network()
        if (count < 0) break
        if (!acceptsApkChunk(received, count, expectedSize)) throw ApkCopyFailure.Integrity()
        try { sink.write(buffer, 0, count) } catch (_: IOException) { throw ApkCopyFailure.Storage() }
        sha256.update(buffer, 0, count)
        received += count
        onProgress(received)
    }
    checkStopped()
    if (remainingTimeoutMillis(deadlineNanos, nowNanos()) == null) throw ApkCopyFailure.Network()
    if (received != expectedSize) throw ApkCopyFailure.Integrity()
    return sha256.digest()
}

/** The final path becomes ours only after a no-replace link succeeds. */
internal class OwnedApkFiles(val partial: File, val finalFile: File) {
    private var ownsFinal = false

    fun publish(linkWithoutReplace: (File, File) -> Unit, checkCancelled: () -> Unit) {
        checkCancelled()
        linkWithoutReplace(partial, finalFile)
        ownsFinal = true
        checkCancelled()
        if (!partial.delete()) throw IOException("Could not remove APK staging link")
        checkCancelled()
    }

    fun cleanup(): Boolean {
        val partialRemoved = !partial.exists() || partial.delete()
        val finalRemoved = !ownsFinal || !finalFile.exists() || finalFile.delete()
        return partialRemoved && finalRemoved
    }
}

/** Called only after the replacement passes all checks; unknown APKs are never exposed. */
internal fun retainOnlyCurrentApk(directory: File, current: File): Boolean {
    val files = directory.listFiles { file ->
        file.isFile && file.name.startsWith("wave-") && file.name.endsWith(".apk")
    } ?: return false
    if (current !in files) return false
    return files.filter { it != current }.all { it.delete() }
}

/** Process restart has no trusted in-memory handle; keep one private cache file only. */
internal fun retainAtMostOneOrphanApk(directory: File, preferred: File? = null): Boolean {
    val files = directory.listFiles { file ->
        file.isFile && file.name.startsWith("wave-") && file.name.endsWith(".apk")
    } ?: return false
    val keeper = preferred?.takeIf { it in files } ?: files.minWithOrNull(
        compareBy<File> { it.lastModified() }.thenBy { it.name }
    )
    return files.filter { it != keeper }.all { it.delete() }
}

internal fun verifyApkPolicy(
    release: WaveReleaseMetadata,
    installed: ApkIdentity,
    archive: ApkIdentity?,
    actualSize: Long,
    actualSha256: ByteArray
): ApkVerificationFailure? {
    if (actualSize != release.sizeBytes || actualSize !in 1..MAX_WAVE_APK_BYTES ||
        !Regex("[a-fA-F0-9]{64}").matches(release.sha256)
    ) return ApkVerificationFailure.Integrity
    val expectedSha256 = release.sha256.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    if (!MessageDigest.isEqual(actualSha256, expectedSha256)) return ApkVerificationFailure.Integrity
    if (installed.packageName != "com.aleshalabs.wave" || archive == null ||
        archive.packageName != installed.packageName || archive.packageName != release.packageName
    ) return ApkVerificationFailure.Package
    if (archive.versionCode != release.versionCode || archive.versionCode <= installed.versionCode) {
        return ApkVerificationFailure.Version
    }
    val installedSigner = installed.signerCertificate ?: return ApkVerificationFailure.Signature
    val archiveSigner = archive.signerCertificate ?: return ApkVerificationFailure.Signature
    if (installedSigner.isEmpty() || archiveSigner.isEmpty()) return ApkVerificationFailure.Signature
    if (!MessageDigest.isEqual(installedSigner, archiveSigner)) return ApkVerificationFailure.Signature
    return null
}

internal fun trustedApkLocation(uri: URI, root: URI): Boolean =
    isTrustedArtifactUrl(root.toString(), root.path.substringAfterLast('/')) &&
        (uri == root || trustedReleaseCdn(uri) && !uri.rawPath.isNullOrBlank() && uri.rawPath != "/")

internal fun nextApkRedirect(root: URI, current: URI, location: String, redirectsFollowed: Int): URI? =
    runCatching {
        if (redirectsFollowed >= MAX_RELEASE_REDIRECTS || !trustedApkLocation(current, root)) return null
        current.resolve(location).takeIf { trustedApkLocation(it, root) }
    }.getOrNull()
