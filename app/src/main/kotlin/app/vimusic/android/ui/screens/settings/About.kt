package app.vimusic.android.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import app.vimusic.android.ui.screens.Route
import app.vimusic.android.update.UpdateCheckState
import app.vimusic.android.update.WaveUpdateChecker
import app.vimusic.android.utils.semiBold
import app.vimusic.core.ui.LocalAppearance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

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
                isEnabled = state != UpdateCheckState.Checking,
                onClick = {
                    if (state != UpdateCheckState.Checking) {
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
        if (dialogOpen) DefaultDialog(onDismiss = { dialogOpen = false }) {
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
            }
        }
    }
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
