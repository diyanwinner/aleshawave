package app.vimusic.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex

class WaveApkPolicyTest {
    private val bytes = "verified apk bytes".toByteArray()
    private val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    private val shaHex = digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    private val release = WaveReleaseMetadata(
        1, "stable", "com.aleshalabs.wave", 20, "1.0.0", "wave-20.apk",
        "https://github.com/diyanwinner/aleshawave/releases/download/v20/wave-20.apk",
        shaHex, bytes.size.toLong(), "Notes"
    )
    private val installed = ApkIdentity("com.aleshalabs.wave", 19, byteArrayOf(1, 2, 3))
    private val archive = ApkIdentity("com.aleshalabs.wave", 20, byteArrayOf(1, 2, 3))

    @Test fun cancellationBeforeCommitRejectsPublication() {
        val gate = ApkPublicationGate()
        assertTrue(gate.cancel())
        assertFalse(gate.commit())
        assertTrue(gate.cancelled)
        assertFalse(gate.committed)
    }

    @Test fun cancellationAfterCommitDoesNotRevokePublishedApk() {
        val gate = ApkPublicationGate()
        assertTrue(gate.commit())
        assertFalse(gate.cancel())
        assertFalse(gate.cancelled)
        assertTrue(gate.committed)
    }

    @Test fun protectedLeaseExcludesCleanupUntilCopyCompletes() = runBlocking {
        val lock = Mutex()
        val entered = CompletableDeferred<Unit>()
        val finishCopy = CompletableDeferred<Unit>()
        val staging = launch {
            withProtectedApkLease(lock) {
                entered.complete(Unit)
                finishCopy.await()
            }
        }
        entered.await()
        try {
            val acquired = lock.tryLock()
            if (acquired) lock.unlock()
            assertFalse(acquired)
            assertNull(withProtectedApkLease(lock) { "cleanup" })
        } finally {
            finishCopy.complete(Unit)
            staging.join()
        }
        assertEquals("cleanup", withProtectedApkLease(lock) { "cleanup" })
    }

    @Test fun validIdentityAndDigest() {
        assertNull(verifyApkPolicy(release, installed, archive, bytes.size.toLong(), digest))
    }

    @Test fun enforcesSizeAndTruncation() {
        assertFalse(acceptsApkChunk(0, 1, MAX_WAVE_APK_BYTES + 1))
        assertFalse(acceptsApkChunk(10, 1, 10))
        assertEquals(ApkVerificationFailure.Integrity,
            verifyApkPolicy(release, installed, archive, bytes.size.toLong() - 1, digest))
        val output = ByteArrayOutputStream()
        val failure = runCatching {
            copyBoundedApk(ByteArrayInputStream(bytes), output, bytes.size.toLong() + 1,
                System.nanoTime() + 1_000_000_000L, {}, {}, {})
        }.exceptionOrNull()
        assertTrue(failure is ApkCopyFailure.Integrity)
    }

    @Test fun rejectsChecksumAndIdentityMismatches() {
        assertEquals(ApkVerificationFailure.Integrity,
            verifyApkPolicy(release, installed, archive, bytes.size.toLong(), ByteArray(32)))
        assertEquals(ApkVerificationFailure.Package,
            verifyApkPolicy(release, installed, archive.copy(packageName = "other.package"), bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Version,
            verifyApkPolicy(release, installed, archive.copy(versionCode = 19), bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Version,
            verifyApkPolicy(release, installed.copy(versionCode = 20), archive, bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Signature,
            verifyApkPolicy(release, installed, archive.copy(signerCertificate = byteArrayOf(9)), bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Signature,
            verifyApkPolicy(release, installed, archive.copy(signerCertificate = null), bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Signature,
            verifyApkPolicy(release, installed.copy(signerCertificate = byteArrayOf()), archive, bytes.size.toLong(), digest))
        assertEquals(ApkVerificationFailure.Signature,
            verifyApkPolicy(release, installed, archive.copy(signerCertificate = byteArrayOf()), bytes.size.toLong(), digest))
    }

    @Test fun rejectsUntrustedRedirectsAndLimit() {
        val root = URI(release.downloadUrl)
        val cdn = "https://release-assets.githubusercontent.com/download/asset?token=abc"
        assertEquals(URI(cdn), nextApkRedirect(root, root, cdn, 0))
        assertNull(nextApkRedirect(root, root, "http://release-assets.githubusercontent.com/asset", 0))
        assertNull(nextApkRedirect(root, root, "https://evil.example/asset", 0))
        assertNull(nextApkRedirect(root, root, "https://[malformed", 0))
        assertNull(nextApkRedirect(root, root, cdn, MAX_RELEASE_REDIRECTS))
    }

    @Test fun cancellationAndCleanupRemoveOnlyOwnedFiles() {
        val directory = Files.createTempDirectory("wave-test-").toFile()
        val partial = File(directory, "wave-current.part")
        val final = File(directory, "wave-current.apk")
        try {
            val output = ByteArrayOutputStream()
            var checks = 0
            val failure = runCatching {
                copyBoundedApk(ByteArrayInputStream(ByteArray(128 * 1024)), output, 128 * 1024L,
                    System.nanoTime() + 1_000_000_000L,
                    { if (++checks > 1) throw CancellationException() }, {}, {})
            }.exceptionOrNull()
            assertTrue(failure is CancellationException)
            partial.writeBytes(output.toByteArray())
            final.writeText("pre-existing verified APK")
            assertTrue(OwnedApkFiles(partial, final).cleanup())
            assertFalse(partial.exists())
            assertEquals("pre-existing verified APK", final.readText())
        } finally {
            partial.delete()
            final.delete()
            directory.delete()
        }
    }

    @Test fun collisionAndFailedReplacementPreservePreviousApk() {
        val directory = Files.createTempDirectory("wave-test-").toFile()
        val previous = File(directory, "wave-previous.apk")
        val partial = File(directory, "wave-next.part")
        val collision = File(directory, "wave-next.apk")
        try {
            previous.writeText("previous")
            partial.writeText("candidate")
            collision.writeText("existing")
            val files = OwnedApkFiles(partial, collision)
            val failure = runCatching { files.publish(::linkWithoutReplace, {}) }.exceptionOrNull()
            assertTrue(failure is IOException)
            assertTrue(files.cleanup())
            assertEquals("existing", collision.readText())
            assertEquals("previous", previous.readText())
        } finally {
            previous.delete()
            partial.delete()
            collision.delete()
            directory.delete()
        }
    }

    @Test fun cancellationAfterLinkRemovesOnlyNewApk() {
        val directory = Files.createTempDirectory("wave-test-").toFile()
        val previous = File(directory, "wave-previous.apk")
        val partial = File(directory, "wave-next.part")
        val next = File(directory, "wave-next.apk")
        try {
            previous.writeText("previous")
            partial.writeText("candidate")
            val files = OwnedApkFiles(partial, next)
            var checks = 0
            val failure = runCatching {
                files.publish(::linkWithoutReplace) { if (++checks == 2) throw CancellationException() }
            }.exceptionOrNull()
            assertTrue(failure is CancellationException)
            assertTrue(files.cleanup())
            assertFalse(next.exists())
            assertEquals("previous", previous.readText())
        } finally {
            previous.delete()
            partial.delete()
            next.delete()
            directory.delete()
        }
    }

    @Test fun retentionKeepsOnlyCurrentAfterSuccessfulReplacement() {
        val directory = Files.createTempDirectory("wave-test-").toFile()
        try {
            File(directory, "wave-old.apk").writeText("old")
            File(directory, "wave-orphan.apk").writeText("orphan")
            val newest = File(directory, "wave-new.apk").apply { writeText("new") }
            assertTrue(retainAtMostOneOrphanApk(directory, newest))
            File(directory, "wave-old.apk").writeText("old")
            assertTrue(retainOnlyCurrentApk(directory, newest))
            assertEquals(listOf("wave-new.apk"), directory.listFiles()?.map { it.name })
        } finally {
            directory.listFiles()?.forEach { it.delete() }
            directory.delete()
        }
    }

    @Test fun expiredDeadlineAtEofRejectsCompleteBytes() {
        var now = 0L
        val source = object : InputStream() {
            private val delegate = ByteArrayInputStream(bytes)
            override fun read(): Int = delegate.read()
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                delegate.read(buffer, offset, length).also { if (it == -1) now = 11L }
        }
        val failure = runCatching {
            copyBoundedApk(source, ByteArrayOutputStream(), bytes.size.toLong(), 10L,
                {}, {}, {}, { now })
        }.exceptionOrNull()
        assertTrue(failure is ApkCopyFailure.Network)
    }

    @Test fun oversizedStreamRejectsExtraBytes() {
        val output = ByteArrayOutputStream()
        val source = object : InputStream() {
            private var readCount = 0
            override fun read(): Int = -1
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int = when (readCount++) {
                0 -> bytes.size.also { bytes.copyInto(buffer, offset) }
                1 -> 1.also { buffer[offset] = 1 }
                else -> -1
            }
        }
        val failure = runCatching {
            copyBoundedApk(source, output, bytes.size.toLong(), 10L,
                {}, {}, {}, { 0L })
        }.exceptionOrNull()
        assertTrue(failure is ApkCopyFailure.Integrity)
        assertEquals(bytes.size, output.size())
    }

    private fun linkWithoutReplace(source: File, target: File) {
        try { Files.createLink(target.toPath(), source.toPath()) }
        catch (failure: Exception) { throw IOException(failure) }
    }
}
