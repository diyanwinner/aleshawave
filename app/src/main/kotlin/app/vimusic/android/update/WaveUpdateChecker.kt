package app.vimusic.android.update

import android.content.Context
import android.os.Build
import app.vimusic.android.BuildConfig
import com.grack.nanojson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.SocketTimeoutException
import java.net.URL
import java.util.Timer
import java.util.TimerTask
import kotlin.coroutines.coroutineContext

/** OTA-01A only reads release metadata. It never downloads or installs an APK. */
data class WaveReleaseMetadata(
    val schemaVersion: Int,
    val channel: String,
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val artifactName: String,
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val releaseNotes: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val release: WaveReleaseMetadata) : UpdateCheckState
    data class UpdateAvailable(val release: WaveReleaseMetadata) : UpdateCheckState
    data object StaleMetadata : UpdateCheckState
    data object ReleaseMetadataUnavailable : UpdateCheckState
    data object NetworkError : UpdateCheckState
    data object InvalidMetadata : UpdateCheckState
}

internal const val STABLE_METADATA_URL =
    "https://github.com/diyanwinner/aleshawave/releases/download/wave-stable/update.json"
private const val RELEASE_PREFIX =
    "https://github.com/diyanwinner/aleshawave/releases/download/"
private const val MAX_METADATA_BYTES = 64 * 1024
internal const val MAX_RELEASE_REDIRECTS = 3
internal const val MAX_WAVE_APK_BYTES = 1_073_741_824L
private const val TOTAL_REQUEST_NANOS = 12_000_000_000L

internal fun parseWaveMetadata(json: String, expectedPackage: String, expectedChannel: String): WaveReleaseMetadata? =
    runCatching {
        if (!hasUnambiguousJsonObject(json)) return null
        val data = JsonParser.`object`().from(json)
        val required = setOf(
            "schemaVersion", "channel", "packageName", "versionCode", "versionName",
            "artifactName", "downloadUrl", "sha256", "sizeBytes", "releaseNotes"
        )
        if (data.keys != required) return null
        fun integer(key: String) = (data[key] as? Number)?.toString()?.toLongOrNull()
        fun string(key: String) = data[key] as? String
        val schema = integer("schemaVersion") ?: return null
        val channel = string("channel") ?: return null
        val packageName = string("packageName") ?: return null
        val code = integer("versionCode") ?: return null
        val name = string("versionName") ?: return null
        val artifact = string("artifactName") ?: return null
        val url = string("downloadUrl") ?: return null
        val checksum = string("sha256") ?: return null
        val size = integer("sizeBytes") ?: return null
        val notes = string("releaseNotes") ?: return null
        if (schema != 1L) return null
        WaveReleaseMetadata(
            1, channel, packageName, code, name, artifact, url, checksum.lowercase(), size, notes
        ).takeIf { isValidWaveMetadata(it, expectedPackage, expectedChannel) }
    }.getOrNull()

internal fun isValidWaveMetadata(
    release: WaveReleaseMetadata, expectedPackage: String, expectedChannel: String
): Boolean = release.schemaVersion == 1 && release.channel == expectedChannel &&
    release.packageName == expectedPackage && release.versionCode in 1..Int.MAX_VALUE.toLong() &&
    release.sizeBytes in 1..MAX_WAVE_APK_BYTES && release.versionName.isNotBlank() &&
    release.versionName.length <= 100 && release.releaseNotes.length <= 16_000 &&
    Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,127}\\.apk").matches(release.artifactName) &&
    Regex("[a-fA-F0-9]{64}").matches(release.sha256) &&
    isTrustedArtifactUrl(release.downloadUrl, release.artifactName)

/** The contract is a flat object of strings and integer literals only. This rejects
 * duplicate keys and trailing JSON before NanoJSON maps keys to their last value. */
internal fun hasUnambiguousJsonObject(json: String): Boolean {
    if (json.length > MAX_METADATA_BYTES) return false
    var position = 0
    fun whitespace() {
        while (position < json.length && json[position] in " \t\r\n") position++
    }
    fun stringToken(): String? {
        if (position >= json.length || json[position++] != '"') return null
        val start = position
        while (position < json.length) {
            val c = json[position++]
            if (c == '"') return json.substring(start, position - 1)
            if (c < ' ') return null
            if (c == '\\') {
                if (position >= json.length) return null
                val escaped = json[position++]
                if (escaped == 'u') {
                    repeat(4) {
                        if (position >= json.length || !json[position++].isHexDigit()) return null
                    }
                } else if (escaped !in "\"\\/bfnrt") return null
            }
        }
        return null
    }
    fun integerToken(): Boolean {
        if (position < json.length && json[position] == '-') position++
        if (position >= json.length || !json[position].isDigit()) return false
        if (json[position] == '0') position++
        else while (position < json.length && json[position] in '0'..'9') position++
        return true
    }

    whitespace()
    if (position >= json.length || json[position++] != '{') return false
    whitespace()
    val seen = mutableSetOf<String>()
    if (position < json.length && json[position] == '}') {
        position++
        whitespace()
        return position == json.length
    }
    while (position < json.length) {
        val key = stringToken() ?: return false
        if ('\\' in key || !seen.add(key)) return false
        whitespace()
        if (position >= json.length || json[position++] != ':') return false
        whitespace()
        if (position >= json.length) return false
        if (json[position] == '"') {
            if (stringToken() == null) return false
        } else if (!integerToken()) return false
        whitespace()
        if (position >= json.length) return false
        when (json[position++]) {
            '}' -> {
                whitespace()
                return position == json.length
            }
            ',' -> whitespace()
            else -> return false
        }
    }
    return false
}

private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

internal fun isTrustedArtifactUrl(url: String, artifact: String): Boolean = runCatching {
    val uri = URI(url)
    uri.scheme == "https" && uri.host == "github.com" && uri.port == -1 &&
        uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
        url.startsWith(RELEASE_PREFIX) &&
        uri.rawPath.substringAfter("/releases/download/").split('/').let {
            it.size == 2 && it[0].matches(Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")) && it[1] == artifact
        }
}.getOrDefault(false)

internal fun classifyRelease(
    metadata: WaveReleaseMetadata?, installedCode: Long
): UpdateCheckState = when {
    metadata == null -> UpdateCheckState.InvalidMetadata
    metadata.versionCode > installedCode -> UpdateCheckState.UpdateAvailable(metadata)
    metadata.versionCode == installedCode -> UpdateCheckState.UpToDate(metadata)
    else -> UpdateCheckState.StaleMetadata
}

internal sealed interface MetadataResponse {
    data class Found(val body: String) : MetadataResponse
    data object Missing : MetadataResponse
    data object NetworkFailure : MetadataResponse
    data object Invalid : MetadataResponse
}

internal fun classifyResponse(
    response: MetadataResponse, expectedPackage: String, expectedChannel: String, installedCode: Long
): UpdateCheckState = when (response) {
    is MetadataResponse.Found -> classifyRelease(
        parseWaveMetadata(response.body, expectedPackage, expectedChannel), installedCode
    )
    MetadataResponse.Missing -> UpdateCheckState.ReleaseMetadataUnavailable
    MetadataResponse.NetworkFailure -> UpdateCheckState.NetworkError
    MetadataResponse.Invalid -> UpdateCheckState.InvalidMetadata
}

internal fun metadataSource(debug: Boolean): String = if (debug) "local-fixture" else STABLE_METADATA_URL

internal fun trustedReleaseTransport(uri: URI): Boolean =
    uri.scheme == "https" && uri.port == -1 && uri.rawUserInfo == null && uri.rawFragment == null

internal fun trustedReleaseCdn(uri: URI): Boolean = trustedReleaseTransport(uri) &&
    uri.host in setOf("release-assets.githubusercontent.com", "objects.githubusercontent.com")

internal fun trustedMetadataRedirect(uri: URI): Boolean = trustedReleaseCdn(uri) ||
    (trustedReleaseTransport(uri) && uri.toString() == STABLE_METADATA_URL)

internal fun nextMetadataRedirect(current: URI, location: String, redirectsFollowed: Int): URI? =
    runCatching {
        if (redirectsFollowed >= MAX_RELEASE_REDIRECTS) return null
        current.resolve(location).takeIf(::trustedMetadataRedirect)
    }.getOrNull()

internal fun remainingTimeoutMillis(deadlineNanos: Long, nowNanos: Long): Int? {
    val remaining = deadlineNanos - nowNanos
    if (remaining <= 0) return null
    return ((remaining + 999_999L) / 1_000_000L).coerceIn(1, 5_000).toInt()
}

internal fun readBoundedMetadata(
    input: InputStream,
    deadlineNanos: Long,
    checkCancelled: () -> Unit,
    setReadTimeout: (Int) -> Unit
): String? {
    val bytes = ByteArray(MAX_METADATA_BYTES + 1)
    var total = 0
    while (total < bytes.size) {
        checkCancelled()
        val timeout = remainingTimeoutMillis(deadlineNanos, System.nanoTime())
            ?: throw SocketTimeoutException("Metadata request deadline exceeded")
        setReadTimeout(timeout)
        val count = input.read(bytes, total, bytes.size - total)
        if (count < 0) break
        total += count
    }
    checkCancelled()
    if (remainingTimeoutMillis(deadlineNanos, System.nanoTime()) == null) {
        throw SocketTimeoutException("Metadata request deadline exceeded")
    }
    return if (total > MAX_METADATA_BYTES) null else String(bytes, 0, total, Charsets.UTF_8)
}

private suspend fun fetchMetadata(): MetadataResponse = withContext(Dispatchers.IO) {
    var current = URI(STABLE_METADATA_URL)
    val deadline = System.nanoTime() + TOTAL_REQUEST_NANOS
    val currentJob = coroutineContext
    try {
        repeat(MAX_RELEASE_REDIRECTS + 1) { redirectsFollowed ->
            currentJob.ensureActive()
            if (!trustedMetadataRedirect(current)) return@withContext MetadataResponse.Invalid
            val timeout = remainingTimeoutMillis(deadline, System.nanoTime())
                ?: return@withContext MetadataResponse.NetworkFailure
            val connection = (URL(current.toString()).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = timeout
                readTimeout = timeout
                setRequestProperty("Accept", "application/json")
            }
            // A socket can keep delivering tiny chunks before each read timeout.
            // Disconnect at the shared deadline even while a blocking read is active.
            val watchdog = Timer("wave-metadata-deadline", true)
            val remainingNanos = deadline - System.nanoTime()
            if (remainingNanos <= 0) {
                watchdog.cancel()
                connection.disconnect()
                return@withContext MetadataResponse.NetworkFailure
            }
            watchdog.schedule(object : TimerTask() {
                override fun run() = connection.disconnect()
            }, ((remainingNanos + 999_999L) / 1_000_000L).coerceAtLeast(1))
            try {
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        if (connection.contentLengthLong > MAX_METADATA_BYTES) return@withContext MetadataResponse.Invalid
                        val body = connection.inputStream.use { input ->
                            readBoundedMetadata(input, deadline, { currentJob.ensureActive() }) {
                                connection.readTimeout = it
                            }
                        } ?: return@withContext MetadataResponse.Invalid
                        return@withContext MetadataResponse.Found(body)
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> return@withContext MetadataResponse.Missing
                    HttpURLConnection.HTTP_MOVED_PERM, HttpURLConnection.HTTP_MOVED_TEMP,
                    307, 308 -> {
                        val location = connection.getHeaderField("Location") ?: return@withContext MetadataResponse.Invalid
                        current = nextMetadataRedirect(current, location, redirectsFollowed)
                            ?: return@withContext MetadataResponse.Invalid
                    }
                    else -> return@withContext MetadataResponse.NetworkFailure
                }
            } finally {
                watchdog.cancel()
                connection.disconnect()
            }
        }
        MetadataResponse.Invalid
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IOException) {
        currentJob.ensureActive()
        MetadataResponse.NetworkFailure
    } catch (_: IllegalArgumentException) {
        currentJob.ensureActive()
        MetadataResponse.Invalid
    }
}

@Suppress("DEPRECATION")
class WaveUpdateChecker(private val context: Context) {
    val installedVersionName: String
    val installedVersionCode: Long

    init {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        installedVersionName = info.versionName.orEmpty()
        installedVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else info.versionCode.toLong()
    }

    suspend fun check(): UpdateCheckState {
        if (BuildConfig.DEBUG && context.packageName != "com.aleshalabs.wave.debug" ||
            !BuildConfig.DEBUG && context.packageName != "com.aleshalabs.wave"
        ) return UpdateCheckState.InvalidMetadata
        val response = if (metadataSource(BuildConfig.DEBUG) == "local-fixture") {
            // Debug always uses a packaged fixture; it never contacts the stable endpoint.
            withContext(Dispatchers.IO) {
                coroutineContext.ensureActive()
                try {
                    val body = context.assets.open("wave_update_debug.json").bufferedReader().use { it.readText() }
                    coroutineContext.ensureActive()
                    MetadataResponse.Found(body)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IOException) {
                    MetadataResponse.Invalid
                }
            }
        } else fetchMetadata()
        return classifyResponse(
            response, context.packageName, if (BuildConfig.DEBUG) "debug" else "stable", installedVersionCode
        )
    }
}
