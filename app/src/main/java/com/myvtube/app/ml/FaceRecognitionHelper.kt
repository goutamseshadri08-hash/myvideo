package com.myvtube.app.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.myvtube.app.data.PersonEntity
import com.myvtube.app.data.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sqrt

data class DetectedFaceCandidate(
    val avatarPath: String,
    val signature: String,
    val suggestedPerson: PersonEntity?
)

object FaceRecognitionHelper {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val detector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.08f)
            .build()
        FaceDetection.getClient(options)
    }

    suspend fun detectFacesInVideo(
        context: Context,
        video: VideoItem,
        knownPeople: List<PersonEntity>
    ): List<DetectedFaceCandidate> = withContext(Dispatchers.IO) {
        val frames = mutableListOf<Bitmap>()

        // 1. Try thumbnail first
        if (!video.thumbnailUrl.isNullOrBlank()) {
            downloadBitmap(video.thumbnailUrl)?.let { frames.add(it) }
        }

        // 2. Try extracting video frames if direct stream or local content:// URI
        if (!video.isWebEmbed && (video.streamUrl.startsWith("http") || video.streamUrl.startsWith("content://"))) {
            extractVideoFrames(context, video.streamUrl, video.originalUrl).forEach { frames.add(it) }
        }

        if (frames.isEmpty()) return@withContext emptyList()

        val facesDir = File(context.filesDir, "faces").apply { mkdirs() }
        val results = mutableListOf<DetectedFaceCandidate>()

        for ((frameIdx, bitmap) in frames.withIndex()) {
            val detected = processBitmap(bitmap)
            for ((faceIdx, face) in detected.withIndex()) {
                val cropped = cropFaceBitmap(bitmap, face) ?: continue
                val file = File(facesDir, "face_${System.currentTimeMillis()}_${frameIdx}_${faceIdx}.jpg")
                FileOutputStream(file).use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                val signature = computeFaceSignature(face)
                val match = findBestMatchingPerson(signature, knownPeople)
                results.add(
                    DetectedFaceCandidate(
                        avatarPath = file.absolutePath,
                        signature = signature,
                        suggestedPerson = match
                    )
                )
            }
            if (results.size >= 6) break
        }

        results
    }

    private suspend fun processBitmap(bitmap: Bitmap): List<Face> =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (cont.isActive) cont.resume(faces)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    private fun downloadBitmap(url: String): Bitmap? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile Safari/537.36")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractVideoFrames(context: Context, streamUrl: String, refererUrl: String): List<Bitmap> {
        val frames = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            if (streamUrl.startsWith("content://")) {
                retriever.setDataSource(context, Uri.parse(streamUrl))
            } else {
                val headers = mutableMapOf(
                    "User-Agent" to "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                if (refererUrl.startsWith("http")) {
                    headers["Referer"] = refererUrl
                }
                retriever.setDataSource(streamUrl, headers)
            }
            listOf(2_000_000L, 6_000_000L).forEach { timeUs ->
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let {
                    frames.add(it)
                }
            }
        } catch (_: Exception) {
            // Some HLS or protected streams don't support MediaMetadataRetriever; thumbnail will be used instead
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        return frames
    }

    private fun cropFaceBitmap(source: Bitmap, face: Face): Bitmap? {
        val box = face.boundingBox
        val padX = (box.width() * 0.25f).toInt()
        val padY = (box.height() * 0.25f).toInt()
        val left = (box.left - padX).coerceAtLeast(0)
        val top = (box.top - padY).coerceAtLeast(0)
        val right = (box.right + padX).coerceAtMost(source.width)
        val bottom = (box.bottom + padY).coerceAtMost(source.height)
        val width = right - left
        val height = bottom - top
        if (width < 20 || height < 20) return null
        return Bitmap.createBitmap(source, left, top, width, height)
    }

    private fun computeFaceSignature(face: Face): String {
        val box = face.boundingBox
        val w = box.width().toFloat().coerceAtLeast(1f)
        val h = box.height().toFloat().coerceAtLeast(1f)

        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position

        if (leftEye == null || rightEye == null || nose == null || mouthLeft == null || mouthRight == null) {
            return ""
        }

        val eyeDist = dist(leftEye.x, leftEye.y, rightEye.x, rightEye.y) / w
        val eyeMidX = (leftEye.x + rightEye.x) / 2f
        val eyeMidY = (leftEye.y + rightEye.y) / 2f
        val eyeToNose = dist(eyeMidX, eyeMidY, nose.x, nose.y) / h
        val mouthMidX = (mouthLeft.x + mouthRight.x) / 2f
        val mouthMidY = (mouthLeft.y + mouthRight.y) / 2f
        val noseToMouth = dist(nose.x, nose.y, mouthMidX, mouthMidY) / h
        val mouthWidth = dist(mouthLeft.x, mouthLeft.y, mouthRight.x, mouthRight.y) / w
        val aspectRatio = w / h

        return listOf(eyeDist, eyeToNose, noseToMouth, mouthWidth, aspectRatio)
            .joinToString(",") { String.format("%.4f", it) }
    }

    private fun findBestMatchingPerson(signature: String, people: List<PersonEntity>): PersonEntity? {
        if (signature.isBlank() || people.isEmpty()) return null
        val target = parseSignature(signature) ?: return null
        var bestPerson: PersonEntity? = null
        var bestDist = Float.MAX_VALUE

        for (person in people) {
            val sig = parseSignature(person.faceSignature) ?: continue
            if (sig.size != target.size) continue
            var sumSq = 0f
            for (i in target.indices) {
                val d = abs(target[i] - sig[i])
                sumSq += d * d
            }
            val distance = sqrt(sumSq)
            if (distance < 0.14f && distance < bestDist) {
                bestDist = distance
                bestPerson = person
            }
        }
        return bestPerson
    }

    private fun parseSignature(sig: String): List<Float>? {
        if (sig.isBlank()) return null
        return try {
            sig.split(",").map { it.toFloat() }
        } catch (_: Exception) {
            null
        }
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt(dx * dx + dy * dy)
    }
}
