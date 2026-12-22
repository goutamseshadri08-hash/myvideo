package com.myvtube.app.network

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.util.concurrent.TimeUnit

data class ExtractedVideo(
    val title: String,
    val originalUrl: String,
    val streamUrl: String,
    val thumbnailUrl: String?,
    val sourceDomain: String,
    val mediaType: String,
    val isWebEmbed: Boolean = false
)

data class ExtractionResult(
    val candidates: List<ExtractedVideo> = emptyList(),
    val errorMessage: String? = null
)

object VideoLinkExtractor {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val DIRECT_VIDEO_EXTENSIONS = listOf(
        ".mp4", ".m3u8", ".mpd", ".webm", ".mkv", ".mov", ".m4v", ".avi", ".flv", ".ts"
    )

    private val URL_REGEX = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)
    private val MEDIA_URL_REGEX = Regex(
        """(https?:\\?/\\?/[^\s"'<>\\]+\.(?:mp4|m3u8|mpd|webm|mov)(?:\?[^\s"'<>\\]*)?)""",
        RegexOption.IGNORE_CASE
    )
    private val JSON_CONTENT_URL_REGEX = Regex(
        """"(?:contentUrl|streamUrl|videoUrl|file|src)"\s*:\s*"(https?:[^"]+)"""",
        RegexOption.IGNORE_CASE
    )

    fun extractUrlFromText(input: String): String {
        val trimmed = input.trim()
        val match = URL_REGEX.find(trimmed)
        if (match != null) return match.value
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    suspend fun extract(rawInput: String): ExtractionResult = withContext(Dispatchers.IO) {
        val url = extractUrlFromText(rawInput)
        val domain = extractDomain(url)

        // 1. Check single YouTube video links first
        val youtubeId = extractYouTubeId(url)
        if (youtubeId != null) {
            val title = fetchPageTitle(url) ?: "YouTube Video ($youtubeId)"
            return@withContext ExtractionResult(
                candidates = listOf(
                    ExtractedVideo(
                        title = title,
                        originalUrl = url,
                        streamUrl = "https://www.youtube.com/embed/$youtubeId?autoplay=1&playsinline=1&rel=0",
                        thumbnailUrl = "https://img.youtube.com/vi/$youtubeId/hqdefault.jpg",
                        sourceDomain = "youtube.com",
                        mediaType = "YOUTUBE",
                        isWebEmbed = true
                    )
                )
            )
        }

        // 1a. Check YouTube listing pages (homepage, channel, playlist, search)
        if (domain.contains("youtube.com")) {
            val ytList = extractYouTubeListingVideos(url)
            if (ytList.isNotEmpty()) {
                return@withContext ExtractionResult(candidates = ytList)
            }
        }

        // 1b. Check Google Drive links
        val driveId = extractGoogleDriveId(url)
        if (driveId != null) {
            val title = fetchPageTitle(url)?.removeSuffix(" - Google Drive") ?: "Google Drive Video"
            return@withContext ExtractionResult(
                candidates = listOf(
                    ExtractedVideo(
                        title = title,
                        originalUrl = url,
                        streamUrl = "https://drive.google.com/file/d/$driveId/preview",
                        thumbnailUrl = "https://drive.google.com/thumbnail?id=$driveId&sz=w640",
                        sourceDomain = "drive.google.com",
                        mediaType = "GDRIVE",
                        isWebEmbed = true
                    ),
                    ExtractedVideo(
                        title = "$title (Direct Stream)",
                        originalUrl = url,
                        streamUrl = "https://drive.google.com/uc?export=download&id=$driveId",
                        thumbnailUrl = "https://drive.google.com/thumbnail?id=$driveId&sz=w640",
                        sourceDomain = "drive.google.com",
                        mediaType = "GDRIVE",
                        isWebEmbed = false
                    )
                )
            )
        }

        // 2. Check direct video extension
        val lowerPath = Uri.parse(url).path?.lowercase().orEmpty()
        if (DIRECT_VIDEO_EXTENSIONS.any { lowerPath.endsWith(it) }) {
            val type = detectMediaType(url, null)
            val title = guessTitleFromUrl(url)
            return@withContext ExtractionResult(
                candidates = listOf(
                    ExtractedVideo(
                        title = title,
                        originalUrl = url,
                        streamUrl = url,
                        thumbnailUrl = null,
                        sourceDomain = domain,
                        mediaType = type,
                        isWebEmbed = false
                    )
                )
            )
        }

        // 3. Fetch URL to inspect Content-Type and/or HTML
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                val finalDomain = extractDomain(finalUrl)
                val contentType = response.header("Content-Type")?.lowercase().orEmpty()

                if (isDirectMediaContentType(contentType)) {
                    val type = detectMediaType(finalUrl, contentType)
                    return@withContext ExtractionResult(
                        candidates = listOf(
                            ExtractedVideo(
                                title = guessTitleFromUrl(finalUrl),
                                originalUrl = url,
                                streamUrl = finalUrl,
                                thumbnailUrl = null,
                                sourceDomain = finalDomain,
                                mediaType = type,
                                isWebEmbed = false
                            )
                        )
                    )
                }

                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext ExtractionResult(
                        errorMessage = "Empty response from $finalDomain"
                    )
                }

                val doc = Jsoup.parse(body, finalUrl)
                val pageTitle = doc.selectFirst("meta[property=og:title]")?.attr("content")?.takeIf { it.isNotBlank() }
                    ?: doc.selectFirst("meta[name=twitter:title]")?.attr("content")?.takeIf { it.isNotBlank() }
                    ?: doc.title().takeIf { it.isNotBlank() }
                    ?: guessTitleFromUrl(finalUrl)

                val thumbnail = doc.selectFirst("meta[property=og:image]")?.attr("abs:content")?.takeIf { it.isNotBlank() }
                    ?: doc.selectFirst("meta[name=twitter:image]")?.attr("abs:content")?.takeIf { it.isNotBlank() }

                val foundStreams = linkedMapOf<String, ExtractedVideo>()

                fun cleanUrl(rawUrl: String): String {
                    return rawUrl
                        .replace("\\/", "/")
                        .replace("\\u0026", "&")
                        .replace("\\u002F", "/")
                        .replace("\\u003d", "=")
                        .replace("&amp;", "&")
                        .trim()
                        .trimEnd('"', '\'', ',', ';', ')')
                }

                fun addDirectCandidate(candidateUrl: String, customTitle: String? = null) {
                    val cleaned = cleanUrl(candidateUrl)
                    if (!cleaned.startsWith("http")) return
                    if (foundStreams.containsKey(cleaned)) return
                    val type = detectMediaType(cleaned, null)
                    foundStreams[cleaned] = ExtractedVideo(
                        title = customTitle ?: pageTitle,
                        originalUrl = url,
                        streamUrl = cleaned,
                        thumbnailUrl = thumbnail,
                        sourceDomain = finalDomain,
                        mediaType = type,
                        isWebEmbed = false
                    )
                }

                // Meta tags (og:video, twitter:player:stream)
                listOf(
                    "meta[property=og:video:secure_url]",
                    "meta[property=og:video:url]",
                    "meta[property=og:video]",
                    "meta[name=twitter:player:stream]",
                    "meta[itemprop=contentUrl]"
                ).forEach { selector ->
                    doc.select(selector).forEach { el ->
                        val content = el.attr("abs:content").ifBlank { el.attr("content") }
                        if (content.startsWith("http") && !content.endsWith(".html")) {
                            if (DIRECT_VIDEO_EXTENSIONS.any { content.lowercase().contains(it) }) {
                                addDirectCandidate(content)
                            }
                        }
                    }
                }

                // <video> and <source> tags
                doc.select("video").forEachIndexed { idx, videoEl ->
                    val poster = videoEl.attr("abs:poster").takeIf { it.isNotBlank() } ?: thumbnail
                    val src = videoEl.attr("abs:src")
                    if (src.startsWith("http")) {
                        val suffix = if (idx > 0) " (${idx + 1})" else ""
                        foundStreams.putIfAbsent(
                            src,
                            ExtractedVideo(
                                title = "$pageTitle$suffix",
                                originalUrl = url,
                                streamUrl = src,
                                thumbnailUrl = poster,
                                sourceDomain = finalDomain,
                                mediaType = detectMediaType(src, null),
                                isWebEmbed = false
                            )
                        )
                    }
                    videoEl.select("source").forEach { sourceEl ->
                        val sourceSrc = sourceEl.attr("abs:src")
                        if (sourceSrc.startsWith("http")) {
                            addDirectCandidate(sourceSrc)
                        }
                    }
                }

                // <a href> links to video files
                doc.select("a[href]").forEach { linkEl ->
                    val href = linkEl.attr("abs:href")
                    val lowerHref = href.lowercase()
                    if (href.startsWith("http") && DIRECT_VIDEO_EXTENSIONS.any { lowerHref.contains(it) }) {
                        val linkTitle = linkEl.text().trim().takeIf { it.isNotBlank() }
                        addDirectCandidate(href, linkTitle)
                    }
                }

                // JSON-LD / inline script URLs
                JSON_CONTENT_URL_REGEX.findAll(body).forEach { match ->
                    val candidate = match.groupValues[1].replace("\\/", "/")
                    if (DIRECT_VIDEO_EXTENSIONS.any { candidate.lowercase().contains(it) }) {
                        addDirectCandidate(candidate)
                    }
                }

                // Regex scan for .m3u8 / .mp4 / .mpd / .webm in HTML/JS
                MEDIA_URL_REGEX.findAll(body).forEach { match ->
                    addDirectCandidate(match.groupValues[1])
                }

                // If no direct streams found, check embedded iframes (Vimeo, Dailymotion, etc.)
                if (foundStreams.isEmpty()) {
                    doc.select("iframe[src]").forEach { iframe ->
                        val iframeSrc = iframe.attr("abs:src")
                        if (iframeSrc.startsWith("http") && isLikelyVideoEmbed(iframeSrc)) {
                            foundStreams.putIfAbsent(
                                iframeSrc,
                                ExtractedVideo(
                                    title = pageTitle,
                                    originalUrl = url,
                                    streamUrl = iframeSrc,
                                    thumbnailUrl = thumbnail,
                                    sourceDomain = finalDomain,
                                    mediaType = "EMBED",
                                    isWebEmbed = true
                                )
                            )
                        }
                    }
                }

                // Final fallback: allow playing the webpage itself in the in-app WebView player
                if (foundStreams.isEmpty()) {
                    foundStreams[finalUrl] = ExtractedVideo(
                        title = pageTitle,
                        originalUrl = url,
                        streamUrl = finalUrl,
                        thumbnailUrl = thumbnail,
                        sourceDomain = finalDomain,
                        mediaType = "WEB",
                        isWebEmbed = true
                    )
                }

                ExtractionResult(candidates = foundStreams.values.take(50))
            }
        } catch (e: Exception) {
            ExtractionResult(
                errorMessage = e.localizedMessage ?: "Failed to scan link"
            )
        }
    }

    private fun extractYouTubeListingVideos(url: String): List<ExtractedVideo> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(request).execute().use { response ->
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) return emptyList()

                val results = linkedMapOf<String, ExtractedVideo>()
                val videoBlockRegex = Regex(
                    """"videoId"\s*:\s*"([A-Za-z0-9_-]{11})".{0,500}?"title"\s*:\s*\{\s*(?:"runs"\s*:\s*\[\s*\{\s*"text"\s*:\s*"([^"]+)"|"simpleText"\s*:\s*"([^"]+)")""",
                    RegexOption.DOT_MATCHES_ALL
                )
                videoBlockRegex.findAll(html).forEach { match ->
                    val vid = match.groupValues[1]
                    val rawTitle = match.groupValues[2].ifBlank { match.groupValues[3] }
                        .replace("\\u0026", "&")
                        .replace("\\\"", "\"")
                        .trim()
                    if (vid.isNotBlank() && !results.containsKey(vid)) {
                        results[vid] = ExtractedVideo(
                            title = rawTitle.ifBlank { "YouTube Video ($vid)" },
                            originalUrl = "https://www.youtube.com/watch?v=$vid",
                            streamUrl = "https://www.youtube.com/embed/$vid?autoplay=1&playsinline=1&rel=0",
                            thumbnailUrl = "https://img.youtube.com/vi/$vid/hqdefault.jpg",
                            sourceDomain = "youtube.com",
                            mediaType = "YOUTUBE",
                            isWebEmbed = true
                        )
                    }
                }
                results.values.take(50)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchPageTitle(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                val html = response.body?.string().orEmpty()
                val doc = Jsoup.parse(html, url)
                doc.selectFirst("meta[property=og:title]")?.attr("content")?.takeIf { it.isNotBlank() }
                    ?: doc.title().removeSuffix(" - YouTube").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractGoogleDriveId(url: String): String? {
        val patterns = listOf(
            Regex("""drive\.google\.com/file/d/([A-Za-z0-9_-]+)"""),
            Regex("""drive\.google\.com/open\?id=([A-Za-z0-9_-]+)"""),
            Regex("""drive\.google\.com/uc\?.*id=([A-Za-z0-9_-]+)""")
        )
        for (pattern in patterns) {
            val match = pattern.find(url)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    private fun extractYouTubeId(url: String): String? {
        val patterns = listOf(
            Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/shorts/|youtube\.com/embed/|youtube\.com/live/)([A-Za-z0-9_-]{11})""")
        )
        for (pattern in patterns) {
            val match = pattern.find(url)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    private fun isLikelyVideoEmbed(url: String): Boolean {
        val lower = url.lowercase()
        return listOf("youtube", "youtu.be", "vimeo", "dailymotion", "twitch", "player", "embed", "video", "stream")
            .any { lower.contains(it) }
    }

    private fun isDirectMediaContentType(contentType: String): Boolean {
        return contentType.startsWith("video/") ||
            contentType.contains("mpegurl") ||
            contentType.contains("dash+xml") ||
            contentType == "application/octet-stream"
    }

    private fun detectMediaType(url: String, contentType: String?): String {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || contentType?.contains("mpegurl") == true -> "HLS"
            lower.contains(".mpd") || contentType?.contains("dash") == true -> "DASH"
            lower.contains(".mp4") || contentType?.contains("mp4") == true -> "MP4"
            lower.contains(".webm") || contentType?.contains("webm") == true -> "WEBM"
            lower.contains(".mkv") -> "MKV"
            else -> "VIDEO"
        }
    }

    private fun extractDomain(url: String): String {
        return try {
            URI(url).host?.removePrefix("www.") ?: "web"
        } catch (_: Exception) {
            "web"
        }
    }

    private fun guessTitleFromUrl(url: String): String {
        return try {
            val path = Uri.parse(url).lastPathSegment
            if (!path.isNullOrBlank()) {
                path.substringBeforeLast('.')
                    .replace('-', ' ')
                    .replace('_', ' ')
                    .replaceFirstChar { it.uppercase() }
            } else {
                extractDomain(url)
            }
        } catch (_: Exception) {
            "Untitled Video"
        }
    }
}
