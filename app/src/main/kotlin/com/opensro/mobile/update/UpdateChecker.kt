package com.opensro.mobile.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val sizeBytes: Long,
    val pageUrl: String,
    val publishedAtMs: Long = 0L,
    /** Expected SHA-256 of the APK, from the GitHub asset digest or a SHA256 line in the release notes. */
    val digest: String = "",
)

/** Reads the latest published release from GitHub and installs its APK. */
object UpdateChecker {
    const val RELEASE_API = "https://api.github.com/repos/Zeidev/opensro-mobile/releases/latest"
    private const val PUBLISH_SLACK_MS = 60_000L

    fun fetchLatest(currentVersion: String, installedAtMs: Long = 0L): UpdateInfo? {
        val body = runCatching { getText(RELEASE_API) }.getOrNull() ?: return null
        return runCatching { parseRelease(body, currentVersion, installedAtMs) }.getOrNull()
    }

    internal fun parseRelease(json: String, currentVersion: String, installedAtMs: Long = 0L): UpdateInfo? {
        val o = JSONObject(json)
        val tag = o.optString("tag_name").trim()
        val version = versionFromTag(tag) ?: return null
        val publishedAtMs = runCatching { java.time.Instant.parse(o.optString("published_at")).toEpochMilli() }
            .getOrDefault(0L)
        // Version numbering restarted at 1.0.1, so a release is also newer when it was published after this
        // build was installed (semver alone would keep old 2.10.x installs from ever seeing 1.0.x).
        val publishedAfterInstall = installedAtMs > 0L && publishedAtMs > installedAtMs + PUBLISH_SLACK_MS
        if (!isNewer(version, currentVersion) && !(version != currentVersion && publishedAfterInstall)) return null
        var apkUrl = ""
        var apkName = ""
        var size = 0L
        var assetDigest = ""
        val assets = o.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                val url = a.optString("browser_download_url")
                if (url.isBlank()) continue
                apkUrl = url
                apkName = name
                size = a.optLong("size")
                assetDigest = a.optString("digest")
                break
            }
        }
        if (apkUrl.isBlank()) return null
        val notes = o.optString("body").trim()
        return UpdateInfo(
            version = version,
            tag = tag,
            notes = notes,
            apkUrl = apkUrl,
            apkName = apkName,
            sizeBytes = size,
            pageUrl = o.optString("html_url"),
            publishedAtMs = publishedAtMs,
            digest = extractDigest(assetDigest, notes),
        )
    }

    fun versionFromTag(tag: String): String? {
        val t = tag.trim().removePrefix("v").removePrefix("V")
        return t.takeIf { it.isNotBlank() && it.first().isDigit() }
    }

    fun isNewer(remote: String, current: String): Boolean = compareVersions(remote, current) > 0

    fun compareVersions(a: String, b: String): Int {
        val pa = parts(a)
        val pb = parts(b)
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun parts(v: String): List<Int> =
        v.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.mapNotNull { it.toIntOrNull() }.take(4)

    private fun getText(url: String): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "OpenSRO-Mobile-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun extractDigest(assetDigest: String, notes: String): String {
        val digest = assetDigest.trim().lowercase()
        if (digest.startsWith("sha256:")) return digest.removePrefix("sha256:").trim()
        val match = Regex("(?i)SHA256:\\s*([a-f0-9]{64})").find(notes) ?: return ""
        return match.groupValues[1].lowercase()
    }

    private fun sha256(file: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                md.update(buffer, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun downloadApk(context: Context, info: UpdateInfo): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, info.apkName.ifBlank { "update.apk" })
        val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "OpenSRO-Mobile-Updater")
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
        } finally {
            conn.disconnect()
        }
        if (info.digest.isNotBlank()) {
            val actual = sha256(target)
            if (!actual.equals(info.digest, ignoreCase = true)) {
                target.delete()
                throw IOException("Update checksum mismatch; the download was discarded.")
            }
        }
        return target
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    /** Launches the system installer; returns false when the install permission screen was opened instead. */
    fun install(context: Context, apk: File): Boolean {
        if (!canInstall(context)) {
            openInstallPermission(context)
            return false
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
