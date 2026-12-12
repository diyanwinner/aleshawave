package app.vimusic.android.update

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import app.vimusic.android.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Timer
import java.util.TimerTask
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(val receivedBytes: Long, val totalBytes: Long) : ApkDownloadState
    data object Cancelled : ApkDownloadState
    data object Verifying : ApkDownloadState
    data class Verified(val release: WaveReleaseMetadata) : ApkDownloadState
    data object NetworkFailure : ApkDownloadState
    data object StorageFailure : ApkDownloadState
    data object IntegrityFailure : ApkDownloadState
    data object PackageMismatch : ApkDownloadState
    data object VersionMismatch : ApkDownloadState
    data object SignatureMismatch : ApkDownloadState
    data object Rejected : ApkDownloadState
    data object Busy : ApkDownloadState
}

/** OTA-01B1 has no scheduler or installer. Only an explicit caller starts a transfer. */
internal object WaveApkDownloader {
    private const val TOTAL_DOWNLOAD_NANOS = 15L * 60 * 1_000_000_000
    private val singleDownload = Mutex()
    private val mutableState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state = mutableState.asStateFlow()

    private class TransferSession {
        val publication = ApkPublicationGate()
        @Volatile var connection: HttpURLConnection? = null
        @Volatile var ownedFiles: OwnedApkFiles? = null
        var previousVerified: File? = null
    }
    private data class VerifiedRecord(val file: File, val release: WaveReleaseMetadata)

    @Volatile private var activeSession: TransferSession? = null
    @Volatile private var currentVerified: VerifiedRecord? = null

    /** The caller can cancel without disconnecting a socket on the UI thread. */
    fun cancel() {
        val session = activeSession ?: return
        val connection = synchronized(session) {
            if (!session.publication.cancel()) return
            session.connection
        }
        if (connection != null) CoroutineScope(Dispatchers.IO).launch { connection.disconnect() }
    }

    /** Keeps the verified file protected until the installer owns a fully staged copy. */
    suspend fun <T> withProtectedVerifiedApk(
        context: Context,
        block: suspend (File, WaveReleaseMetadata) -> T
    ): T? = withProtectedApkLease(singleDownload) {
            withContext(Dispatchers.IO) {
                val file = revalidateOnIo(context.applicationContext, coroutineContext)
                    ?: return@withContext null
                val release = currentVerified?.release ?: return@withContext null
                block(file, release)
            }
        }

    private fun revalidateOnIo(context: Context, jobContext: CoroutineContext): File? {
        val record = currentVerified ?: return null
        if (mutableState.value != ApkDownloadState.Verified(record.release) ||
            BuildConfig.DEBUG || context.packageName != "com.aleshalabs.wave" ||
            !isValidWaveMetadata(record.release, "com.aleshalabs.wave", "stable")
        ) return null
        val directory = File(context.noBackupFilesDir, "wave-updates")
        val file = record.file
        val contained = try { file.canonicalFile.parentFile == directory.canonicalFile }
        catch (_: IOException) { false }
        catch (_: SecurityException) { false }
        if (!contained || !file.isFile || file.length() != record.release.sizeBytes) return null
        val digest = try {
            val sha256 = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(64 * 1024)
                var size = 0L
                while (true) {
                    jobContext.ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    size += count
                    if (size > record.release.sizeBytes || size > MAX_WAVE_APK_BYTES) return null
                    sha256.update(buffer, 0, count)
                }
                if (size != record.release.sizeBytes) return null
            }
            sha256.digest()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            return null
        } catch (_: SecurityException) {
            return null
        }
        val installed = WaveApkIdentity.installed(context) ?: return null
        val archive = WaveApkIdentity.archive(context, file)
        if (verifyApkPolicy(record.release, installed, archive, file.length(), digest) != null) {
            return null
        }
        jobContext.ensureActive()
        return file
    }

    suspend fun download(
        context: Context,
        available: UpdateCheckState.UpdateAvailable
    ): ApkDownloadState {
        if (!singleDownload.tryLock()) return ApkDownloadState.Busy
        val session = TransferSession()
        session.previousVerified = currentVerified?.file
        activeSession = session
        try {
            currentVerified = null
            mutableState.value = ApkDownloadState.Idle
            val result = withContext(Dispatchers.IO) {
                downloadOnIo(context.applicationContext, available.release, coroutineContext, session)
            }
            coroutineContext.ensureActive()
            val committed = synchronized(session) {
                if (!session.publication.commit()) null else {
                    val published = if (result is ApkDownloadState.Verified) {
                        val file = session.ownedFiles?.finalFile
                        if (file == null) ApkDownloadState.StorageFailure
                        else result.also { currentVerified = VerifiedRecord(file, it.release) }
                    } else result
                    published
                }
            }
            if (committed != null) {
                if (committed is ApkDownloadState.Verified) {
                    val file = session.ownedFiles?.finalFile
                    val retained = withContext(NonCancellable + Dispatchers.IO) {
                        file != null && runCatching {
                            retainOnlyCurrentApk(file.parentFile!!, file)
                        }.getOrDefault(false)
                    }
                    return publish(if (retained) committed else ApkDownloadState.StorageFailure)
                }
                return publish(committed)
            }
            val cleaned = withContext(NonCancellable + Dispatchers.IO) {
                session.ownedFiles?.cleanup() ?: true
            }
            return publish(if (cleaned) ApkDownloadState.Cancelled else ApkDownloadState.StorageFailure)
        } catch (cancelled: CancellationException) {
            val committedFile = session.ownedFiles?.finalFile
            val committedRelease = currentVerified?.takeIf { it.file == committedFile }?.release
            if (session.publication.committed && committedFile != null && committedRelease != null) {
                val retained = withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { retainOnlyCurrentApk(committedFile.parentFile!!, committedFile) }
                        .getOrDefault(false)
                }
                return publish(if (retained) ApkDownloadState.Verified(committedRelease)
                    else ApkDownloadState.StorageFailure)
            }
            val cleaned = withContext(NonCancellable + Dispatchers.IO) {
                session.ownedFiles?.cleanup() ?: true
            }
            publish(if (cleaned) ApkDownloadState.Cancelled else ApkDownloadState.StorageFailure)
            throw cancelled
        } catch (_: Exception) {
            withContext(NonCancellable + Dispatchers.IO) { session.ownedFiles?.cleanup() }
            return publish(ApkDownloadState.StorageFailure)
        } finally {
            activeSession = null
            singleDownload.unlock()
        }
    }

    private fun downloadOnIo(
        context: Context,
        release: WaveReleaseMetadata,
        jobContext: CoroutineContext,
        session: TransferSession
    ): ApkDownloadState {
        // The debug fixture is display-only and can never reach the network or disk path.
        if (BuildConfig.DEBUG || context.packageName != "com.aleshalabs.wave" ||
            !isValidWaveMetadata(release, "com.aleshalabs.wave", "stable")
        ) return ApkDownloadState.Rejected

        val installedBefore = WaveApkIdentity.installed(context)
            ?: return ApkDownloadState.PackageMismatch
        if (installedBefore.packageName != context.packageName) return ApkDownloadState.PackageMismatch
        if (release.versionCode <= installedBefore.versionCode) return ApkDownloadState.VersionMismatch
        if (installedBefore.signerCertificate?.isEmpty() != false) return ApkDownloadState.SignatureMismatch

        val directory = try {
            File(context.noBackupFilesDir, "wave-updates").also { folder ->
                if (!folder.isDirectory && !folder.mkdirs()) return ApkDownloadState.StorageFailure
                val oldParts = folder.listFiles { file -> file.isFile &&
                    file.name.startsWith("wave-") && file.name.endsWith(".part")
                } ?: return ApkDownloadState.StorageFailure
                if (oldParts.any { !it.delete() }) return ApkDownloadState.StorageFailure
                if (!retainAtMostOneOrphanApk(folder, session.previousVerified)) {
                    return ApkDownloadState.StorageFailure
                }
            }
        } catch (_: SecurityException) {
            return ApkDownloadState.StorageFailure
        }

        var cleanupFailed = false
        var verifiedForCaller = false
        var result: ApkDownloadState
        try {
            val temp = File.createTempFile("wave-", ".part", directory)
            val finalFile = File(directory, temp.name.removeSuffix(".part") + ".apk")
            val files = OwnedApkFiles(temp, finalFile)
            session.ownedFiles = files
            mutableState.value = ApkDownloadState.Downloading(0, release.sizeBytes)
            val digest = transfer(release, temp, jobContext, session)
            checkStopped(jobContext, session)
            mutableState.value = ApkDownloadState.Verifying
            val installedNow = WaveApkIdentity.installed(context)
                ?: throw DownloadProblem.Package()
            val archive = WaveApkIdentity.archive(context, temp)
            when (verifyApkPolicy(release, installedNow, archive, temp.length(), digest)) {
                ApkVerificationFailure.Integrity -> throw DownloadProblem.Integrity()
                ApkVerificationFailure.Package -> throw DownloadProblem.Package()
                ApkVerificationFailure.Version -> throw DownloadProblem.Version()
                ApkVerificationFailure.Signature -> throw DownloadProblem.Signature()
                null -> Unit
            }
            files.publish(
                linkWithoutReplace = { source, target ->
                    try { Os.link(source.absolutePath, target.absolutePath) }
                    catch (_: ErrnoException) { throw DownloadProblem.Storage() }
                },
                checkCancelled = { checkStopped(jobContext, session) }
            )
            checkStopped(jobContext, session)
            verifiedForCaller = true
            result = ApkDownloadState.Verified(release)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: DownloadProblem.Stopped) {
            result = ApkDownloadState.Cancelled
        } catch (_: ApkCopyFailure.Network) {
            result = if (session.publication.cancelled) ApkDownloadState.Cancelled else ApkDownloadState.NetworkFailure
        } catch (_: ApkCopyFailure.Storage) {
            result = ApkDownloadState.StorageFailure
        } catch (_: ApkCopyFailure.Integrity) {
            result = ApkDownloadState.IntegrityFailure
        } catch (_: DownloadProblem.Network) {
            result = if (session.publication.cancelled) ApkDownloadState.Cancelled else ApkDownloadState.NetworkFailure
        } catch (_: DownloadProblem.Storage) {
            result = ApkDownloadState.StorageFailure
        } catch (_: DownloadProblem.Integrity) {
            result = ApkDownloadState.IntegrityFailure
        } catch (_: DownloadProblem.Package) {
            result = ApkDownloadState.PackageMismatch
        } catch (_: DownloadProblem.Version) {
            result = ApkDownloadState.VersionMismatch
        } catch (_: DownloadProblem.Signature) {
            result = ApkDownloadState.SignatureMismatch
        } catch (_: IOException) {
            result = if (session.publication.cancelled) ApkDownloadState.Cancelled else ApkDownloadState.StorageFailure
        } catch (_: SecurityException) {
            result = ApkDownloadState.StorageFailure
        } finally {
            session.connection?.disconnect()
            session.connection = null
            if (!verifiedForCaller && session.ownedFiles?.cleanup() == false) cleanupFailed = true
        }
        // A failed cleanup is a storage failure even if another check failed first.
        if (cleanupFailed) result = ApkDownloadState.StorageFailure
        return result
    }

    private fun transfer(
        release: WaveReleaseMetadata,
        partial: File,
        jobContext: CoroutineContext,
        session: TransferSession
    ): ByteArray {
        val root = URI(release.downloadUrl)
        var current = root
        val deadline = System.nanoTime() + TOTAL_DOWNLOAD_NANOS
        repeat(MAX_RELEASE_REDIRECTS + 1) { redirectsFollowed ->
            checkStopped(jobContext, session)
            if (!trustedApkLocation(current, root)) throw DownloadProblem.Integrity()
            val timeout = remainingTimeoutMillis(deadline, System.nanoTime()) ?: throw DownloadProblem.Network()
            val connection = try {
                (URL(current.toString()).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = timeout
                    readTimeout = timeout
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive")
                }
            } catch (_: IOException) {
                throw DownloadProblem.Network()
            } catch (_: SecurityException) {
                throw DownloadProblem.Network()
            }
            session.connection = connection
            var watchdog: Timer? = null
            try {
                val remaining = deadline - System.nanoTime()
                if (remaining <= 0) throw DownloadProblem.Network()
                watchdog = Timer("wave-apk-deadline", true)
                watchdog.schedule(object : TimerTask() {
                    override fun run() = connection.disconnect()
                }, ((remaining + 999_999L) / 1_000_000L).coerceAtLeast(1))
                checkStopped(jobContext, session)
                when (try { connection.responseCode } catch (_: IOException) { throw DownloadProblem.Network() }) {
                    HttpURLConnection.HTTP_OK -> return streamApk(connection, partial, release, deadline, jobContext, session)
                    HttpURLConnection.HTTP_MOVED_PERM, HttpURLConnection.HTTP_MOVED_TEMP, 303, 307, 308 -> {
                        val location = connection.getHeaderField("Location") ?: throw DownloadProblem.Integrity()
                        current = nextApkRedirect(root, current, location, redirectsFollowed)
                            ?: throw DownloadProblem.Integrity()
                    }
                    else -> throw DownloadProblem.Network()
                }
            } finally {
                watchdog?.cancel()
                connection.disconnect()
                session.connection = null
            }
        }
        throw DownloadProblem.Integrity()
    }

    private fun streamApk(
        connection: HttpURLConnection,
        partial: File,
        release: WaveReleaseMetadata,
        deadline: Long,
        jobContext: CoroutineContext,
        session: TransferSession
    ): ByteArray {
        val encoding = connection.getHeaderField("Content-Encoding")
        if (encoding != null && !encoding.equals("identity", ignoreCase = true)) throw DownloadProblem.Integrity()
        val mime = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
        if (mime != "application/octet-stream" && mime != "application/vnd.android.package-archive") {
            throw DownloadProblem.Integrity()
        }
        val reportedSize = connection.contentLengthLong
        if (reportedSize > MAX_WAVE_APK_BYTES || reportedSize >= 0 && reportedSize != release.sizeBytes) {
            throw DownloadProblem.Integrity()
        }
        var lastProgress = System.nanoTime()
        val input = try { connection.inputStream } catch (_: IOException) { throw DownloadProblem.Network() }
        input.use { source ->
            val output = try { FileOutputStream(partial) } catch (_: IOException) { throw DownloadProblem.Storage() }
            output.use { sink ->
                val digest = copyBoundedApk(
                    source = source,
                    sink = sink,
                    expectedSize = release.sizeBytes,
                    deadlineNanos = deadline,
                    checkStopped = { checkStopped(jobContext, session) },
                    setReadTimeout = { connection.readTimeout = it },
                    onProgress = { received ->
                        val now = System.nanoTime()
                        if (now - lastProgress >= 100_000_000L || received == release.sizeBytes) {
                            mutableState.value = ApkDownloadState.Downloading(received, release.sizeBytes)
                            lastProgress = now
                        }
                    }
                )
                try { sink.fd.sync() } catch (_: IOException) { throw DownloadProblem.Storage() }
                return digest
            }
        }
    }

    private fun checkStopped(jobContext: CoroutineContext, session: TransferSession) {
        jobContext.ensureActive()
        if (session.publication.cancelled) throw DownloadProblem.Stopped()
    }

    private fun publish(result: ApkDownloadState): ApkDownloadState = result.also { mutableState.value = it }

    private sealed class DownloadProblem : IOException() {
        class Stopped : DownloadProblem()
        class Network : DownloadProblem()
        class Storage : DownloadProblem()
        class Integrity : DownloadProblem()
        class Package : DownloadProblem()
        class Version : DownloadProblem()
        class Signature : DownloadProblem()
    }
}
