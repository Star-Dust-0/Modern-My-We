package com.stardust.modernmywe.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** One release, as the app needs it: the version, its notes, and the APK that goes with them. */
data class ReleaseInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
)

/** What the updater is doing, so the sheet can draw it instead of guessing. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(
        val latestVersion: String,
        val currentVersion: String,
        val releaseNotes: String,
        val apkUrl: String,
        val apkName: String,
        val apkSizeBytes: Long,
        val releasePageUrl: String,
    ) : UpdateState
    data class Downloading(
        val latestVersion: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateState
    data class ReadyToInstall(val latestVersion: String, val apkFile: File) : UpdateState
    data class Error(val message: String, val releasePageUrl: String = AppUpdater.RELEASES_URL) : UpdateState
}

/** How the launch of Android's installer ended, so the sheet can say what to do next. */
enum class InstallLaunchResult { Launched, PermissionRequired, Failed }

/**
 * Checks this repository's own GitHub releases, downloads the signed APK and hands it to Android's
 * installer.
 *
 * It is deliberately isolated from the portal: it talks to two addresses and nothing else - the
 * release API and the release download path of this one repository - and it holds no cookie, no
 * session and no portal state. No extra library is used: a plain HttpURLConnection and org.json are
 * enough for one small JSON document.
 */
object AppUpdater {
    const val LATEST_API_URL = "https://api.github.com/repos/Star-Dust-0/Modern-My-We/releases/latest"

    /** Only an APK from this repository's own releases is ever downloaded. */
    const val ALLOWED_APK_PREFIX = "https://github.com/Star-Dust-0/Modern-My-We/releases/download/"

    const val RELEASES_URL = "https://github.com/Star-Dust-0/Modern-My-We/releases"
    const val REPO_URL = "https://github.com/Star-Dust-0/Modern-My-We"

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000

    /**
     * Compares two dotted version numbers numerically, so 1.10.0 is newer than 1.2.0 and a leading
     * "v" changes nothing. A segment that is not a number counts as 0, so a tag like "v1.3.0-beta"
     * still orders by its numbers.
     */
    fun compareVersions(remote: String, current: String): Int {
        fun parts(v: String): List<Int> = v.trim()
            .removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split('.')
            .map { seg -> seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(remote)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return if (x > y) 1 else -1
        }
        return 0
    }

    /**
     * The release the app cares about, from the GitHub document. The first asset that is an APK, is
     * not a debug build and sits on this repository's own download path is the one; anything else
     * means there is no installable release here.
     */
    fun parseRelease(json: String): ReleaseInfo? = try {
        val root = JSONObject(json)
        val tag = root.optString("tag_name").removePrefix("v").removePrefix("V").takeIf { it.isNotBlank() }
        val page = root.optString("html_url").takeIf { it.startsWith("https://github.com/") } ?: RELEASES_URL
        val assets = root.optJSONArray("assets")
        var found: ReleaseInfo? = null
        if (tag != null && assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                val url = a.optString("browser_download_url")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                if (name.contains("debug", ignoreCase = true)) continue
                if (!url.startsWith(ALLOWED_APK_PREFIX)) continue
                found = ReleaseInfo(
                    latestVersion = tag,
                    releaseNotes = root.optString("body").orEmpty().trim(),
                    apkUrl = url,
                    apkName = name,
                    apkSizeBytes = a.optLong("size", 0L),
                    releasePageUrl = page,
                )
                break
            }
        }
        found
    } catch (e: Exception) {
        null
    }

    /** The latest release, or null when the repository has none. Network failures are thrown. */
    suspend fun checkLatest(currentVersion: String): ReleaseInfo? = withContext(Dispatchers.IO) {
        val conn = URL(LATEST_API_URL).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "Modern-My-We/" + currentVersion)
            if (conn.responseCode != 200) throw IllegalStateException("GitHub answered " + conn.responseCode)
            val text = conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            parseRelease(text)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Streams the APK into the app's own cache and reports progress as it goes. The download is
     * written to a .part file and only renamed when it is complete, so an interrupted download can
     * never be installed as a broken APK.
     */
    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Anything left from an earlier attempt goes: the app installs one file at a time.
        dir.listFiles()?.forEach { f -> if (f.name.endsWith(".apk") || f.name.endsWith(".part")) f.delete() }
        val target = File(dir, info.apkName)
        val part = File(dir, info.apkName + ".part")
        val conn = URL(info.apkUrl).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Modern-My-We")
            if (conn.responseCode != 200) throw IllegalStateException("GitHub answered " + conn.responseCode)
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
            var done = 0L
            var lastEmit = 0L
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        done += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 75L || (total > 0 && done >= total)) {
                            lastEmit = now
                            onProgress(done, total)
                        }
                    }
                    out.flush()
                }
            }
            onProgress(done, total)
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Hands the downloaded APK to Android's own installer. Android 8 and later requires the user to
     * allow installs from this app once; when that is missing the settings page for it is opened and
     * the caller is told, so the sheet can ask for one more tap instead of failing silently.
     */
    fun installApk(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) return InstallLaunchResult.Failed
        return try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                InstallLaunchResult.PermissionRequired
            } else {
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", apkFile)
                val install = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(install)
                InstallLaunchResult.Launched
            }
        } catch (e: Exception) {
            InstallLaunchResult.Failed
        }
    }
}
