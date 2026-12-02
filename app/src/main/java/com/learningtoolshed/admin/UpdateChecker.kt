package com.learningtoolshed.admin

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/* ============================================================
   Update check against a public GitHub repo's releases.

   The repo (SwankyMcGee/toolshed-admin-releases) holds one
   release per app version, tagged "v1.1", "v1.2", etc. Each
   release's body contains a line like:

       versionCode: 2
       versionName: 1.1

   The app reads the latest release, parses the versionCode, and
   compares it to its own. If the remote is higher, it shows an
   update banner.

   No token, no auth: the repo is public, and the APK is just a
   download URL. The repo name is not linked from the site, so
   nobody stumbles on it.
   ============================================================ */

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String
)

object UpdateChecker {

    private const val REPO = "SwankyMcGee/toolshed-admin-releases"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"

    fun check(
        currentVersionCode: Int,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateInfo? {
        return try {
            val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ToolshedAdmin/$currentVersionCode")
            }
            val text = try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            parseRelease(JSONObject(text), currentVersionCode, currentVersionName)
        } catch (err: Exception) {
            null   // offline, rate-limited, no release yet — stay quiet
        }
    }

    /**
     * The decision, separated from the network so it can be tested.
     *
     * Newer means: the body's `versionCode:` is higher than ours, or —
     * when a release was published without that line — the tag's
     * version name is higher than ours, compared part by part.
     *
     * The old fallback turned the tag into a number (`v1.15` → 1015)
     * and compared that with the real versionCode (16), so a release
     * missing the line was "newer" forever and the banner offered the
     * same build on every launch. Names are compared with names now.
     */
    internal fun parseRelease(
        json: JSONObject,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateInfo? {
        val body = json.optString("body", "")
        val tagName = json.optString("tag_name", "")
        val tagVersion = tagName.removePrefix("v").trim()

        val remoteCode = Regex("""versionCode:\s*(\d+)""")
            .find(body)?.groupValues?.get(1)?.toIntOrNull()

        val newer = if (remoteCode != null) {
            remoteCode > currentVersionCode
        } else {
            compareVersionNames(tagVersion, currentVersionName) > 0
        }
        if (!newer) return null

        val downloadUrl = apkAssetUrl(json) ?: return null

        val remoteName = Regex("""versionName:\s*(\S+)""").find(body)?.groupValues?.get(1)
            ?: tagVersion

        return UpdateInfo(
            versionCode = remoteCode ?: 0,
            versionName = remoteName,
            downloadUrl = downloadUrl
        )
    }

    /** The first asset that is an APK. A release can carry other files
        (checksums, notes, a zip); downloading one of those and handing
        it to the installer only produces "problem parsing the package". */
    internal fun apkAssetUrl(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (url.isNotBlank() && name.endsWith(".apk", ignoreCase = true)) return url
        }
        return null
    }

    /** "1.15" vs "1.9" → positive (15 > 9, not "1.15" < "1.9" as text).
        Missing parts count as 0, so "1.2" equals "1.2.0". Anything that
        isn't a number in a part counts as 0 rather than throwing. */
    internal fun compareVersionNames(a: String, b: String): Int {
        val left = a.split('.', '-').map { it.toIntOrNull() ?: 0 }
        val right = b.split('.', '-').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(left.size, right.size)) {
            val diff = left.getOrElse(i) { 0 }.compareTo(right.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }
}