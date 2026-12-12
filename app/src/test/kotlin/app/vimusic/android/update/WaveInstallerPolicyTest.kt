package app.vimusic.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveInstallerPolicyTest {
    @Test fun debugAndDuplicateSessionsAreRejected() {
        assertFalse(canStageWaveInstall(true, "com.aleshalabs.wave", true, false))
        assertFalse(canStageWaveInstall(false, "com.aleshalabs.wave.debug", true, false))
        assertFalse(canStageWaveInstall(false, "com.aleshalabs.wave", false, false))
        assertFalse(canStageWaveInstall(false, "com.aleshalabs.wave", true, true))
        assertTrue(canStageWaveInstall(false, "com.aleshalabs.wave", true, false))
    }

    @Test fun callbackStatusDoesNotTreatCommitAsSuccess() {
        assertEquals(InstallerCallbackKind.PendingUserAction, classifyInstallerCallback(2, 2, 0))
        assertEquals(InstallerCallbackKind.Success, classifyInstallerCallback(0, 2, 0))
        assertEquals(InstallerCallbackKind.Failure, classifyInstallerCallback(-1, 2, 0))
    }

    @Test fun incompleteSessionMustBeAbandoned() {
        assertTrue(mustAbandonSession(false))
        assertFalse(mustAbandonSession(true))
    }
}
