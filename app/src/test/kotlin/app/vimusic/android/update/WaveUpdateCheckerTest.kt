package app.vimusic.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.URI

class WaveUpdateCheckerTest {
    private val productionPackage = "com.aleshalabs.wave"
    private val stable = "stable"
    private val valid = """
        {
          "schemaVersion": 1,
          "channel": "stable",
          "packageName": "com.aleshalabs.wave",
          "versionCode": 20,
          "versionName": "1.0.0",
          "artifactName": "ALESHA-WAVE-20.apk",
          "downloadUrl": "https://github.com/diyanwinner/aleshawave/releases/download/v1.0.0/ALESHA-WAVE-20.apk",
          "sha256": "${"a".repeat(64)}",
          "sizeBytes": 123456,
          "releaseNotes": "Maintenance release"
        }
    """.trimIndent()

    @Test fun validMetadataAndVersionCodes() {
        val parsed = parseWaveMetadata(valid, productionPackage, stable)
        assertEquals(20L, parsed?.versionCode)
        assertTrue(classifyRelease(parsed, 19) is UpdateCheckState.UpdateAvailable)
        assertTrue(classifyRelease(parsed, 20) is UpdateCheckState.UpToDate)
        assertEquals(UpdateCheckState.StaleMetadata, classifyRelease(parsed, 21))
    }

    @Test fun rejectsWrongIdentityAndSchema() {
        assertNull(parseWaveMetadata(valid.replace("\"stable\"", "\"debug\""), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace(productionPackage, "$productionPackage.debug"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"), productionPackage, stable))
    }

    @Test fun rejectsMalformedAndInvalidFields() {
        assertNull(parseWaveMetadata("{", productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("\"versionCode\": 20", "\"versionCode\": 0"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("${"a".repeat(64)}", "invalid"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("\"sizeBytes\": 123456", "\"sizeBytes\": -1"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("https://github.com/", "http://github.com/"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("diyanwinner/aleshawave", "haturatu/ViMusic"), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("\"artifactName\": \"ALESHA-WAVE-20.apk\"", "\"artifactName\": \"other.apk\""), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("/v1.0.0/ALESHA-WAVE-20.apk\"", "/v1.0.0/ALESHA-WAVE-20.apk?token=abc\""), productionPackage, stable))
        assertNull(parseWaveMetadata(valid.replace("\"versionCode\": 20", "\"versionCode\": 20.5"), productionPackage, stable))
    }

    @Test fun missingAndNetworkFailuresStayDistinct() {
        assertEquals(
            UpdateCheckState.ReleaseMetadataUnavailable,
            classifyResponse(MetadataResponse.Missing, productionPackage, stable, 20)
        )
        assertEquals(
            UpdateCheckState.NetworkError,
            classifyResponse(MetadataResponse.NetworkFailure, productionPackage, stable, 20)
        )
        assertEquals(
            UpdateCheckState.InvalidMetadata,
            classifyResponse(MetadataResponse.Found("{}"), productionPackage, stable, 20)
        )
    }

    @Test fun debugNeverSelectsProductionEndpoint() {
        assertEquals("local-fixture", metadataSource(true))
        assertEquals(STABLE_METADATA_URL, metadataSource(false))
        assertNull(parseWaveMetadata(valid, "com.aleshalabs.wave.debug", "debug"))
    }

    @Test fun rejectsDuplicateKeysAndTrailingContent() {
        assertNull(parseWaveMetadata(valid.replace("\"schemaVersion\": 1,", "\"schemaVersion\": 1, \"schemaVersion\": 1,"), productionPackage, stable))
        assertNull(parseWaveMetadata("$valid {}", productionPackage, stable))
        assertNull(parseWaveMetadata("$valid trailing", productionPackage, stable))
    }

    @Test fun redirectsStayOnTrustedHostsAndWithinLimit() {
        val start = URI(STABLE_METADATA_URL)
        val asset = "https://release-assets.githubusercontent.com/download/example?token=abc"
        assertEquals(URI(asset), nextMetadataRedirect(start, asset, 0))
        assertNull(nextMetadataRedirect(start, "http://release-assets.githubusercontent.com/download/example", 0))
        assertNull(nextMetadataRedirect(start, "https://evil.example/update.json", 0))
        assertNull(nextMetadataRedirect(start, "https://user@release-assets.githubusercontent.com/asset", 0))
        assertNull(nextMetadataRedirect(start, "https://[malformed", 0))
        assertNull(nextMetadataRedirect(start, asset, 3))
    }

    @Test fun oversizedMetadataAndExpiredDeadlineFailClosed() {
        val oversized = ByteArrayInputStream(ByteArray(64 * 1024 + 1) { 'x'.code.toByte() })
        assertNull(readBoundedMetadata(oversized, System.nanoTime() + 1_000_000_000L, {}, {}))
        assertFalse(hasUnambiguousJsonObject("x".repeat(64 * 1024 + 1)))
        assertNull(remainingTimeoutMillis(10, 10))
    }
}
