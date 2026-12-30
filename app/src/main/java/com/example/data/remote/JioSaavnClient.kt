package com.example.data.remote

import com.example.data.local.SettingsStore
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class JioSaavnClient(
    private val okHttpClient: OkHttpClient = defaultClient()
) {
    suspend fun searchSongs(
        baseUrl: String,
        query: String,
        limit: Int = 20
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = SettingsStore.normalizeBaseUrl(baseUrl)
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "$cleanBase/api/search/songs?query=$encoded&limit=$limit"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("API returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    throw IllegalStateException("Empty response from music API")
                }
                parseSongsResponse(body)
            }
        }
    }

    suspend fun testConnection(baseUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        searchSongs(baseUrl = baseUrl, query = "hindi", limit = 5).map { it.size }
    }

    suspend fun downloadAudioFile(
        url: String,
        destFile: File,
        onProgress: (Float) -> Unit
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            destFile.parentFile?.mkdirs()
            val tmpFile = File(destFile.parentFile, "${destFile.name}.part")
            val request = Request.Builder().url(url).build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("Empty audio stream")
                val totalLength = body.contentLength()
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalLength > 0L) {
                                onProgress((downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }

                if (destFile.exists()) destFile.delete()
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }
                onProgress(1f)
                destFile.length()
            }
        }
    }

    private fun parseSongsResponse(rawJson: String): List<Track> {
        val root = JSONObject(rawJson)
        val resultsArray = extractResultsArray(root) ?: return emptyList()
        val tracks = mutableListOf<Track>()

        for (i in 0 until resultsArray.length()) {
            val item = resultsArray.optJSONObject(i) ?: continue
            val track = parseSingleTrack(item)
            if (track != null && track.streamUrl.isNotBlank()) {
                tracks.add(track)
            }
        }
        return tracks
    }

    private fun extractResultsArray(root: JSONObject): JSONArray? {
        root.optJSONObject("data")?.let { dataObj ->
            dataObj.optJSONArray("results")?.let { return it }
            dataObj.optJSONArray("songs")?.let { return it }
        }
        root.optJSONArray("data")?.let { return it }
        root.optJSONArray("results")?.let { return it }
        root.optJSONArray("songs")?.let { return it }
        return null
    }

    private fun parseSingleTrack(obj: JSONObject): Track? {
        val id = obj.optString("id").ifBlank { return null }
        val title = decodeHtml(obj.optString("name").ifBlank { obj.optString("title") })
        if (title.isBlank()) return null

        val artist = decodeHtml(extractArtist(obj))
        val album = decodeHtml(extractAlbum(obj))
        val artworkUrl = normalizeArtworkUrl(
            extractArtworkUrl(obj)
        )

        val (streamUrl, qualityLabel) = extractBestAudioUrl(obj)
        val durationSec = parseDurationSeconds(obj.opt("duration"))
        val year = obj.optString("year").takeIf { it != "null" }.orEmpty()
        val language = obj.optString("language").ifBlank { "hindi" }

        return Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            artworkUrl = artworkUrl,
            streamUrl = streamUrl,
            durationSec = durationSec,
            year = year,
            language = language,
            isLocal = false,
            qualityLabel = qualityLabel
        )
    }

    private fun extractArtist(obj: JSONObject): String {
        obj.optJSONObject("artists")?.optJSONArray("primary")?.let { primary ->
            val names = (0 until primary.length()).mapNotNull { idx ->
                primary.optJSONObject(idx)?.optString("name")?.takeIf { it.isNotBlank() }
            }
            if (names.isNotEmpty()) return names.joinToString(", ")
        }
        obj.optString("primaryArtists").takeIf { it.isNotBlank() && it != "null" }?.let { return it }
        obj.optString("singers").takeIf { it.isNotBlank() && it != "null" }?.let { return it }
        obj.optString("artist").takeIf { it.isNotBlank() && it != "null" }?.let { return it }
        obj.optJSONObject("more_info")?.optJSONObject("artistMap")?.optJSONArray("primary_artists")?.let { arr ->
            val names = (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.optString("name")?.takeIf { it.isNotBlank() }
            }
            if (names.isNotEmpty()) return names.joinToString(", ")
        }
        return "Unknown Artist"
    }

    private fun extractAlbum(obj: JSONObject): String {
        obj.optJSONObject("album")?.optString("name")?.takeIf { it.isNotBlank() && it != "null" }?.let { return it }
        obj.optString("album").takeIf { it.isNotBlank() && it != "null" && !it.startsWith("{") }?.let { return it }
        return ""
    }

    private fun extractBestAudioUrl(obj: JSONObject): Pair<String, String> {
        val arr = obj.optJSONArray("downloadUrl") ?: obj.optJSONArray("download_url")
        if (arr != null && arr.length() > 0) {
            val priority = listOf("320kbps", "160kbps", "96kbps", "48kbps", "12kbps")
            for (target in priority) {
                for (i in 0 until arr.length()) {
                    val entry = arr.optJSONObject(i) ?: continue
                    val quality = entry.optString("quality")
                    val candidate = entry.optString("url").ifBlank { entry.optString("link") }
                    if (quality.equals(target, ignoreCase = true) && candidate.startsWith("http")) {
                        return candidate to target
                    }
                }
            }
            val lastObj = arr.optJSONObject(arr.length() - 1)
            val fallback = lastObj?.optString("url").orEmpty().ifBlank { lastObj?.optString("link").orEmpty() }
            val fallbackQuality = lastObj?.optString("quality").orEmpty()
            if (fallback.startsWith("http")) return fallback to fallbackQuality
        }
        val direct = obj.optString("url").ifBlank { obj.optString("media_url") }
        return if (direct.startsWith("http")) direct to "" else "" to ""
    }

    private fun extractArtworkUrl(obj: JSONObject): String {
        val preferred = listOf("500x500", "480x480", "150x150", "50x50")
        extractBestUrl(obj.optJSONArray("image"), preferred).takeIf { it.isNotBlank() }?.let { return it }
        extractBestUrl(obj.optJSONArray("images"), preferred).takeIf { it.isNotBlank() }?.let { return it }
        extractBestUrl(obj.optJSONObject("album")?.optJSONArray("image"), preferred).takeIf { it.isNotBlank() }?.let { return it }
        listOf("image", "artwork", "thumbnail", "cover").forEach { key ->
            val raw = obj.optString(key)
            if (raw.startsWith("http", ignoreCase = true) || raw.startsWith("//")) {
                return raw
            }
        }
        obj.optJSONObject("album")?.optString("image")
            ?.takeIf { it.startsWith("http", ignoreCase = true) || it.startsWith("//") }
            ?.let { return it }
        return ""
    }

    private fun extractBestUrl(arr: JSONArray?, preferredTokens: List<String>): String {
        if (arr == null || arr.length() == 0) return ""
        for (token in preferredTokens) {
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val quality = entry.optString("quality")
                val url = entry.optString("url")
                    .ifBlank { entry.optString("link") }
                    .ifBlank { entry.optString("src") }
                if (quality.contains(token, ignoreCase = true) && (url.startsWith("http", ignoreCase = true) || url.startsWith("//"))) {
                    return url
                }
            }
        }
        // Fallback: pick the last string or object entry in the array
        val lastObj = arr.optJSONObject(arr.length() - 1)
        if (lastObj != null) {
            val u = lastObj.optString("url")
                .ifBlank { lastObj.optString("link") }
                .ifBlank { lastObj.optString("src") }
            if (u.startsWith("http", ignoreCase = true) || u.startsWith("//")) return u
        }
        val lastStr = arr.optString(arr.length() - 1)
        return if (lastStr.startsWith("http", ignoreCase = true) || lastStr.startsWith("//")) lastStr else ""
    }

    private fun normalizeArtworkUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val httpsUrl = when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            else -> trimmed
        }
        return httpsUrl
            .replace("-50x50.", "-500x500.")
            .replace("-150x150.", "-500x500.")
            .replace("_50x50.", "_500x500.")
            .replace("_150x150.", "_500x500.")
    }

    private fun parseDurationSeconds(raw: Any?): Int {
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is Double -> raw.toInt()
            is String -> raw.toIntOrNull() ?: 0
            else -> 0
        }.coerceAtLeast(0)
    }

    companion object {
        fun decodeHtml(input: String): String {
            return input
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&apos;", "'")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#x27;", "'")
                .trim()
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
