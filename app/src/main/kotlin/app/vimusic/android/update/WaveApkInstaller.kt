package app.vimusic.android.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import app.vimusic.android.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

sealed interface WaveInstallState {
    data object Idle : WaveInstallState
    data object Preparing : WaveInstallState
    data object PermissionRequired : WaveInstallState
    data object AwaitingSystem : WaveInstallState
    data class PendingUserAction(val intent: Intent) : WaveInstallState
    data object Success : WaveInstallState
    data object Cancelling : WaveInstallState
    data object Cancelled : WaveInstallState
    data object Failure : WaveInstallState
    data object Rejected : WaveInstallState
    data object Busy : WaveInstallState
}

internal object WaveApkInstaller {
    private const val PACKAGE_NAME = "com.aleshalabs.wave"
    private const val CALLBACK_ACTION = "com.aleshalabs.wave.OTA_INSTALL_RESULT"
    private val singleInstall = Mutex()
    private val mutableState = MutableStateFlow<WaveInstallState>(WaveInstallState.Idle)
    val state = mutableState.asStateFlow()

    @Volatile private var sessionId: Int? = null
    @Volatile private var cancelRequested = false
    @Volatile private var committed = false

    fun permissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || runCatching {
            context.packageManager.canRequestPackageInstalls()
        }.getOrDefault(false)

    fun resetTerminalForNewCheck() {
        if (sessionId == null && !singleInstall.isLocked) mutableState.value = WaveInstallState.Idle
    }

    suspend fun install(context: Context): WaveInstallState {
        val permission = if (BuildConfig.DEBUG || context.packageName != PACKAGE_NAME) false
            else permissionGranted(context)
        if (!canStageWaveInstall(BuildConfig.DEBUG, context.packageName, permission, sessionId != null)) {
            return when {
                BuildConfig.DEBUG || context.packageName != PACKAGE_NAME -> publish(WaveInstallState.Rejected)
                !permission -> publish(WaveInstallState.PermissionRequired)
                else -> WaveInstallState.Busy
            }
        }
        if (!singleInstall.tryLock()) return WaveInstallState.Busy
        if (sessionId != null) {
            singleInstall.unlock()
            return WaveInstallState.Busy
        }
        cancelRequested = false
        committed = false
        val app = context.applicationContext
        return try {
            mutableState.value = WaveInstallState.Preparing
            abandonOrphans(app)
            val prepared = WaveApkDownloader.withProtectedVerifiedApk(app) { file, release ->
                withContext(Dispatchers.IO) {
                    if (!isValidWaveMetadata(release, PACKAGE_NAME, "stable") || cancelRequested) {
                        return@withContext false
                    }
                    val installer = app.packageManager.packageInstaller
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                        setAppPackageName(PACKAGE_NAME)
                        setSize(release.sizeBytes)
                        if (Build.VERSION.SDK_INT >= 31) {
                            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                        }
                    }
                    val id = installer.createSession(params)
                    sessionId = id
                    var submitted = false
                    try {
                        installer.openSession(id).use { session ->
                            val sha = MessageDigest.getInstance("SHA-256")
                            var copied = 0L
                            FileInputStream(file).use { input ->
                                session.openWrite("base.apk", 0, release.sizeBytes).use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    while (true) {
                                        coroutineContext.ensureActive()
                                        if (cancelRequested) throw CancellationException("Install cancelled")
                                        val count = input.read(buffer)
                                        if (count < 0) break
                                        copied += count
                                        if (copied > release.sizeBytes || copied > MAX_WAVE_APK_BYTES) {
                                            throw IOException("APK grew during staging")
                                        }
                                        output.write(buffer, 0, count)
                                        sha.update(buffer, 0, count)
                                    }
                                    if (copied != release.sizeBytes || !MessageDigest.isEqual(
                                            sha.digest(), release.sha256.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                                        )
                                    ) throw IOException("Staged APK changed")
                                    session.fsync(output)
                                }
                            }
                            coroutineContext.ensureActive()
                            if (cancelRequested || !permissionGranted(app)) throw CancellationException("Install cancelled")
                            val callback = Intent(app, WaveInstallResultReceiver::class.java)
                                .setAction(CALLBACK_ACTION)
                                .setPackage(app.packageName)
                                .putExtra("wave_session_id", id)
                            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                            val sender = PendingIntent.getBroadcast(app, id, callback, flags).intentSender
                            mutableState.value = WaveInstallState.AwaitingSystem
                            session.commit(sender)
                            committed = true
                            submitted = true
                            if (cancelRequested) cancel(app)
                        }
                    } finally {
                        if (mustAbandonSession(submitted)) runCatching { installer.abandonSession(id) }
                    }
                    true
                }
            }
            when {
                prepared == null -> publish(when (WaveApkDownloader.state.value) {
                    is ApkDownloadState.Downloading, ApkDownloadState.Verifying -> WaveInstallState.Busy
                    else -> WaveInstallState.Rejected
                })
                !prepared -> publish(WaveInstallState.Cancelled)
                else -> mutableState.value
            }
        } catch (cancelled: CancellationException) {
            if (committed) mutableState.value else publish(WaveInstallState.Cancelled)
        } catch (_: Exception) {
            if (committed) mutableState.value else publish(WaveInstallState.Failure)
        } finally {
            if (!committed) sessionId = null
            singleInstall.unlock()
        }
    }

    fun cancel(context: Context) {
        val id = synchronized(this) {
            cancelRequested = true
            val active = sessionId ?: return
            if (!committed) return // The staging try/finally abandons it.
            if (mutableState.value == WaveInstallState.Success ||
                mutableState.value == WaveInstallState.Failure
            ) return
            publish(WaveInstallState.Cancelling)
            active
        }
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val abandoned = runCatching {
                context.applicationContext.packageManager.packageInstaller.abandonSession(id)
            }.isSuccess
            synchronized(this@WaveApkInstaller) {
                if (abandoned && sessionId == id && mutableState.value == WaveInstallState.Cancelling) {
                    sessionId = null
                    publish(WaveInstallState.Cancelled)
                }
            }
        }
    }

    fun takePendingUserAction(): Intent? = synchronized(this) {
        val pending = mutableState.value as? WaveInstallState.PendingUserAction ?: return null
        mutableState.value = WaveInstallState.AwaitingSystem
        pending.intent
    }

    fun onInstallerResult(context: Context, intent: Intent) {
        if (BuildConfig.DEBUG || context.packageName != PACKAGE_NAME || intent.action != CALLBACK_ACTION) return
        val id = intent.getIntExtra("wave_session_id", -1)
        val platformId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (id < 0 || (platformId != -1 && platformId != id)) return
        val kind = classifyInstallerCallback(
            intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE),
            PackageInstaller.STATUS_PENDING_USER_ACTION, PackageInstaller.STATUS_SUCCESS
        )
        synchronized(this) {
            if (id != sessionId) return
            when (kind) {
                InstallerCallbackKind.PendingUserAction -> {
                    if (cancelRequested) return
                    @Suppress("DEPRECATION")
                    val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    } else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                    if (confirmation != null) publish(WaveInstallState.PendingUserAction(confirmation))
                    else cancel(context)
                }
                InstallerCallbackKind.Success -> {
                    sessionId = null
                    publish(WaveInstallState.Success)
                }
                InstallerCallbackKind.Failure -> {
                    sessionId = null
                    publish(WaveInstallState.Failure)
                }
            }
        }
    }

    suspend fun abandonOrphans(context: Context) = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG || context.packageName != PACKAGE_NAME) return@withContext
        val installer = context.packageManager.packageInstaller
        installer.mySessions.filter { it.appPackageName == PACKAGE_NAME }.forEach {
            runCatching { installer.abandonSession(it.sessionId) }
        }
    }

    private fun publish(value: WaveInstallState): WaveInstallState = value.also { mutableState.value = it }
}

/** Private explicit callback target; a mutable token is needed for PackageInstaller status extras. */
class WaveInstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WaveApkInstaller.onInstallerResult(context, intent)
    }
}
