package app.vimusic.android.update

internal enum class InstallerCallbackKind { PendingUserAction, Success, Failure }

internal fun classifyInstallerCallback(status: Int, pendingCode: Int, successCode: Int): InstallerCallbackKind =
    when (status) {
        pendingCode -> InstallerCallbackKind.PendingUserAction
        successCode -> InstallerCallbackKind.Success
        else -> InstallerCallbackKind.Failure
    }

internal fun canStageWaveInstall(debug: Boolean, packageName: String, permission: Boolean, active: Boolean): Boolean =
    !debug && packageName == "com.aleshalabs.wave" && permission && !active

internal fun mustAbandonSession(submitted: Boolean): Boolean = !submitted
