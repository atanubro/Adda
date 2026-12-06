package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Helper for camera capture URIs, compact Firestore-safe JPEG data URI encoding,
 * and Coil-compatible image model resolution.
 */
object MediaImageHelper {

    private const val MAX_BASE64_LENGTH = 240_000

    fun createTempCameraImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_images").apply { mkdirs() }
        val file = File(dir, "adda_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Reads an image URI (camera or gallery), downsamples safely without OOM,
     * and encodes it as a compact JPEG data URI suitable for cross-device Firestore media sync.
     */
    suspend fun encodeUriToDataUri(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = 720
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxEdgePx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scale = minOf(1f, maxEdgePx.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
            val finalBitmap = if (scale < 1f) {
                val scaledW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val scaledH = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, scaledW, scaledH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            var quality = 74
            var dataUri: String? = null
            while (quality >= 34) {
                val baos = ByteArrayOutputStream()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                val candidate = "data:image/jpeg;base64,$b64"
                if (candidate.length <= MAX_BASE64_LENGTH) {
                    dataUri = candidate
                    break
                }
                quality -= 12
            }
            finalBitmap.recycle()
            dataUri
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Converts a stored Firestore image media URI into a Coil-loadable model.
     * Decodes inline Base64 data URIs into ByteArray so Coil's built-in ByteBufferFetcher renders them natively.
     */
    fun resolveCoilImageModel(attachmentUri: String): Any? {
        if (attachmentUri.isBlank()) return null
        if (attachmentUri.startsWith("data:image/")) {
            val commaIndex = attachmentUri.indexOf(',')
            if (commaIndex <= 0 || commaIndex >= attachmentUri.lastIndex) return null
            val b64Payload = attachmentUri.substring(commaIndex + 1)
            return try {
                Base64.decode(b64Payload, Base64.DEFAULT)
            } catch (_: Exception) {
                null
            }
        }
        return attachmentUri
    }
}
