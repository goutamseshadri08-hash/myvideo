package com.myvtube.app.network

import android.content.Context
import android.net.Uri
import com.myvtube.app.data.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object OfflineVideoDownloader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun isSupportedForOffline(mediaType: String, isWebEmbed: Boolean, streamUrl: String): Boolean {
        if (isWebEmbed) return false
        if (mediaType in listOf("HLS", "DASH")) return false
        val lower = streamUrl.lowercase()
        if (lower.contains(".m3u8") || lower.contains(".mpd")) return false
        return streamUrl.startsWith("http://") || streamUrl.startsWith("https://")
    }

    suspend fun downloadVideo(
        context: Context,
        video: VideoItem
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!isSupportedForOffline(video.mediaType, video.isWebEmbed, video.streamUrl)) {
                return@withContext Result.failure(IllegalArgumentException("Offline download is only supported for direct video links"))
            }

            val dir = File(context.filesDir, "offline_videos").apply { mkdirs() }
            val ext = when {
                video.streamUrl.lowercase().contains(".webm") -> "webm"
                video.streamUrl.lowercase().contains(".mkv") -> "mkv"
                else -> "mp4"
            }
            val targetFile = File(dir, "video_${video.id}.$ext")
            val tempFile = File(dir, "video_${video.id}.$ext.tmp")
            if (tempFile.exists()) tempFile.delete()

            val requestBuilder = Request.Builder()
                .url(video.streamUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
            val referer = runCatching {
                val uri = Uri.parse(video.originalUrl)
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    "${uri.scheme}://${uri.host}/"
                } else null
            }.getOrNull()
            if (!referer.isNullOrBlank()) {
                requestBuilder.header("Referer", referer)
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
                }
                val body = response.body ?: return@withContext Result.failure(Exception("Empty response body"))
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                        }
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            Result.success(targetFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteOfflineFile(offlinePath: String?) {
        if (offlinePath.isNullOrBlank()) return
        runCatching {
            val file = File(offlinePath)
            if (file.exists()) file.delete()
        }
    }
}
