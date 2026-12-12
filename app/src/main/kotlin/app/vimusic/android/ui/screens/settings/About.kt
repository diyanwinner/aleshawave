package app.vimusic.android.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.vimusic.android.BuildConfig
import app.vimusic.android.R
import app.vimusic.android.ui.components.themed.DefaultDialog
import app.vimusic.android.ui.components.themed.DialogTextButton
import app.vimusic.android.ui.screens.Route
import app.vimusic.android.update.UpdateCheckState
import app.vimusic.android.update.ApkDownloadState
import app.vimusic.android.update.WaveApkDownloader
import app.vimusic.android.update.WaveApkInstaller
import app.vimusic.android.update.WaveInstallState
import app.vimusic.android.update.WaveUpdateChecker
import app.vimusic.android.utils.semiBold
import app.vimusic.core.ui.LocalAppearance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private const val REPO_OWNER = "haturatu"
private const val REPO_NAME = "ViMusic"
private const val BRAND_REPO_URL = "https://github.com/diyanwinner/aleshawave"

@Route
@Composable
fun About() {
    val context = LocalContext.current
    val checker = remember(context.applicationContext) { WaveUpdateChecker(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val (_, typography) = LocalAppearance.current
    val uriHandler = LocalUriHandler.current
    var state: UpdateCheckState by remember { mutableStateOf(UpdateCheckState.Idle) }
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    var explainPermission by remember { mutableStateOf(false) }
    val downloadState by WaveApkDownloader.state.collectAsStateWithLifecycle()
    val installState by WaveApkInstaller.state.collectAsStateWithLifecycle()
    val actionBusy = downloadState is ApkDownloadState.Downloading ||
        downloadState == ApkDownloadState.Verifying || installState == WaveInstallState.Preparing ||
        installState == WaveInstallState.AwaitingSystem || installState is WaveInstallState.PendingUserAction ||
        installState == WaveInstallState.Cancelling
    val currentInstallState by rememberUpdatedState(installState)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        explainPermission = runCatching { !WaveApkInstaller.permissionGranted(context) }.getOrDefault(true)
        // A fresh Install press is required even when permission was granted.
    }
    val confirmationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Only the PackageInstaller status callback may report success.
    }
    LaunchedEffect(installState, dialogOpen) {
        if (dialogOpen && installState is WaveInstallState.PendingUserAction) {
            WaveApkInstaller.takePendingUserAction()?.let { confirmationLauncher.launch(it) }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            WaveApkDownloader.cancel()
            if (currentInstallState == WaveInstallState.Preparing) WaveApkInstaller.cancel(context)
        }
    }

    SettingsCategoryScreen(
        title = stringResource(R.string.about),
        description = stringResource(R.string.brand_about_description, checker.installedVersionName)
    ) {
        SettingsGroup(title = stringResource(R.string.social)) {
            SettingsEntry(
                title = stringResource(R.string.github),
                text = stringResource(R.string.brand_source),
                onClick = { uriHandler.openUri(BRAND_REPO_URL) }
            )
        }
        SettingsGroup(title = stringResource(R.string.brand_credits)) {
            SettingsEntry(
                title = stringResource(R.string.brand_upstream),
                text = stringResource(R.string.format_version_credits, checker.installedVersionName),
                onClick = { uriHandler.openUri("https://github.com/$REPO_OWNER/$REPO_NAME") }
            )
            SettingsEntry(
                title = stringResource(R.string.brand_license),
                text = "GPL-3.0",
                onClick = { uriHandler.openUri("$BRAND_REPO_URL/blob/master/LICENSE") }
            )
        }
        SettingsGroup(title = stringResource(R.string.contact)) {
            SettingsEntry(
                title = stringResource(R.string.report_bug),
                text = stringResource(R.string.report_bug_description),
                onClick = {
                    uriHandler.openUri(
                        "https://github.com/$REPO_OWNER/$REPO_NAME/issues/new?assignees=&labels=bug&template=bug_report.yaml"
                    )
                }
            )
            SettingsEntry(
                title = stringResource(R.string.request_feature),
                text = stringResource(R.string.redirect_github),
                onClick = {
                    uriHandler.openUri(
                        "https://github.com/$REPO_OWNER/$REPO_NAME/issues/new?assignees=&labels=enhancement&template=feature_request.md"
                    )
                }
            )
        }
        SettingsGroup(title = stringResource(R.string.version)) {
            if (BuildConfig.DEBUG) SettingsEntry(
                title = stringResource(R.string.wave_update_simulation),
                text = stringResource(R.string.wave_update_simulation_detail),
                onClick = {}
            )
            SettingsEntry(
                title = stringResource(R.string.wave_installed_version),
                text = "${checker.installedVersionName} (${checker.installedVersionCode})",
                onClick = {}
            )
            SettingsEntry(
                title = stringResource(R.string.check_new_version),
                text = updateStateText(state),
                isEnabled = state != UpdateCheckState.Checking && !actionBusy,
                onClick = {
                    if (state != UpdateCheckState.Checking && !actionBusy) {
                        WaveApkInstaller.resetTerminalForNewCheck()
                        explainPermission = false
                        state = UpdateCheckState.Checking
                        dialogOpen = true
                        scope.launch {
                            state = try {
                                checker.check()
                            } catch (cancelled: CancellationException) {
                                state = UpdateCheckState.Idle
                                throw cancelled
                            }
                        }
                    }
                }
            )
            val release = when (val current = state) {
                is UpdateCheckState.UpdateAvailable -> current.release
                is UpdateCheckState.UpToDate -> current.release
                else -> null
            }
            if (release != null) SettingsEntry(
                title = stringResource(R.string.wave_latest_version),
                text = "${release.versionName} (${release.versionCode})",
                onClick = { dialogOpen = true }
            )
        }
        if (dialogOpen) DefaultDialog(onDismiss = {
            if (downloadState is ApkDownloadState.Downloading || downloadState == ApkDownloadState.Verifying) {
                WaveApkDownloader.cancel()
            }
            if (installState == WaveInstallState.Preparing) WaveApkInstaller.cancel(context)
            dialogOpen = false
        }, modifier = Modifier.verticalScroll(rememberScrollState())) {
            val release = when (val current = state) {
                is UpdateCheckState.UpdateAvailable -> current.release
                is UpdateCheckState.UpToDate -> current.release
                else -> null
            }
            BasicText(
                text = updateStateText(state) ?: stringResource(R.string.check_new_version),
                style = typography.xs.semiBold,
                modifier = Modifier.padding(16.dp)
            )
            BasicText(
                text = stringResource(R.string.wave_installed_version) +
                    ": ${checker.installedVersionName} (${checker.installedVersionCode})",
                style = typography.xs,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (release != null) {
                BasicText(
                    text = stringResource(R.string.wave_latest_version) + ": ${release.versionName} (${release.versionCode})",
                    style = typography.xs,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (release.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        text = stringResource(R.string.wave_release_notes) + "\n" + release.releaseNotes,
                        style = typography.xs,
                        modifier = Modifier
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    )
                }
                if (!BuildConfig.DEBUG && state is UpdateCheckState.UpdateAvailable) {
                    BasicText(
                        text = stringResource(R.string.wave_apk_size, release.sizeBytes),
                        style = typography.xs,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    val busy = downloadState is ApkDownloadState.Downloading ||
                        downloadState == ApkDownloadState.Verifying || installState == WaveInstallState.Preparing
                    val currentDownload = downloadState.takeIf {
                        it !is ApkDownloadState.Verified || it.release == release
                    } ?: ApkDownloadState.Idle
                    BasicText(
                        text = downloadStateText(currentDownload),
                        style = typography.xs,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    BasicText(
                        text = installStateText(installState),
                        style = typography.xs,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    if (explainPermission) BasicText(
                        text = stringResource(R.string.wave_install_permission_explain),
                        style = typography.xs,
                        modifier = Modifier.padding(16.dp)
                    )
                    Column {
                        if (downloadState is ApkDownloadState.Downloading || downloadState == ApkDownloadState.Verifying) {
                            DialogTextButton(stringResource(R.string.wave_cancel_download), WaveApkDownloader::cancel)
                        } else if (!busy && currentDownload !is ApkDownloadState.Verified) {
                            DialogTextButton(stringResource(R.string.wave_download_update), onClick = {
                                val available = state as? UpdateCheckState.UpdateAvailable ?: return@DialogTextButton
                                scope.launch { WaveApkDownloader.download(context, available) }
                            }, primary = true)
                        }
                        if (currentDownload is ApkDownloadState.Verified && !busy &&
                            installState != WaveInstallState.AwaitingSystem &&
                            installState !is WaveInstallState.PendingUserAction &&
                            installState != WaveInstallState.Success
                        ) DialogTextButton(stringResource(R.string.wave_install_update), onClick = {
                            if (Build.VERSION.SDK_INT >= 26 && !WaveApkInstaller.permissionGranted(context)) {
                                explainPermission = true
                            } else scope.launch { WaveApkInstaller.install(context) }
                        }, primary = true)
                    }
                    if (explainPermission && Build.VERSION.SDK_INT >= 26) DialogTextButton(
                        text = stringResource(R.string.wave_open_install_settings),
                        onClick = {
                            permissionLauncher.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:${context.packageName}")))
                        }
                    )
                    if (installState == WaveInstallState.AwaitingSystem ||
                        installState is WaveInstallState.PendingUserAction
                    ) DialogTextButton(stringResource(R.string.wave_cancel_install), onClick = {
                        WaveApkInstaller.cancel(context)
                    })
                }
            }
        }
    }
}

@Composable
private fun downloadStateText(state: ApkDownloadState): String = when (state) {
    ApkDownloadState.Idle -> stringResource(R.string.wave_download_ready)
    is ApkDownloadState.Downloading -> stringResource(R.string.wave_download_progress,
        state.receivedBytes, state.totalBytes, (state.receivedBytes * 100 / state.totalBytes).toInt())
    ApkDownloadState.Verifying -> stringResource(R.string.wave_verifying)
    is ApkDownloadState.Verified -> stringResource(R.string.wave_verified)
    ApkDownloadState.Cancelled -> stringResource(R.string.wave_download_cancelled)
    ApkDownloadState.NetworkFailure -> stringResource(R.string.wave_download_network_failure)
    ApkDownloadState.StorageFailure -> stringResource(R.string.wave_download_storage_failure)
    ApkDownloadState.IntegrityFailure -> stringResource(R.string.wave_download_integrity_failure)
    ApkDownloadState.PackageMismatch -> stringResource(R.string.wave_download_package_failure)
    ApkDownloadState.VersionMismatch -> stringResource(R.string.wave_download_version_failure)
    ApkDownloadState.SignatureMismatch -> stringResource(R.string.wave_download_signature_failure)
    ApkDownloadState.Rejected -> stringResource(R.string.wave_download_rejected)
    ApkDownloadState.Busy -> stringResource(R.string.wave_download_busy)
}

@Composable
private fun installStateText(state: WaveInstallState): String = when (state) {
    WaveInstallState.Idle -> ""
    WaveInstallState.Preparing -> stringResource(R.string.wave_install_preparing)
    WaveInstallState.PermissionRequired -> stringResource(R.string.wave_install_permission_explain)
    WaveInstallState.AwaitingSystem -> stringResource(R.string.wave_install_awaiting_system)
    is WaveInstallState.PendingUserAction -> stringResource(R.string.wave_install_awaiting_system)
    WaveInstallState.Success -> stringResource(R.string.wave_install_success)
    WaveInstallState.Cancelling -> stringResource(R.string.wave_install_cancelling)
    WaveInstallState.Cancelled -> stringResource(R.string.wave_install_cancelled)
    WaveInstallState.Failure -> stringResource(R.string.wave_install_failure)
    WaveInstallState.Rejected -> stringResource(R.string.wave_download_rejected)
    WaveInstallState.Busy -> stringResource(R.string.wave_download_busy)
}

@Composable
private fun updateStateText(state: UpdateCheckState): String? {
    val result = when (state) {
        UpdateCheckState.Idle -> return null
        UpdateCheckState.Checking -> stringResource(R.string.wave_checking_updates)
        is UpdateCheckState.UpdateAvailable -> stringResource(R.string.new_version_available)
        is UpdateCheckState.UpToDate -> stringResource(R.string.up_to_date)
        is UpdateCheckState.StaleMetadata -> stringResource(R.string.wave_stale_metadata)
        UpdateCheckState.ReleaseMetadataUnavailable -> stringResource(R.string.wave_metadata_unavailable)
        UpdateCheckState.NetworkError -> stringResource(R.string.wave_update_network_error)
        UpdateCheckState.InvalidMetadata -> stringResource(R.string.wave_invalid_metadata)
    }
    return if (BuildConfig.DEBUG) "${stringResource(R.string.wave_update_simulation)}: $result" else result
}
