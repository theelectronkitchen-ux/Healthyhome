package com.example.data.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.model.PendingDocumentDraft
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object DeviceMediaHelper {
    private const val MAX_FILE_BYTES = 10L * 1024L * 1024L // 10 MB
    private const val MAX_PREVIEW_DIM = 560
    private const val MAX_BASE64_CHARS = 150_000

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "documents").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun extractDocumentDraft(
        context: Context,
        uri: Uri,
        category: String
    ): Result<PendingDocumentDraft> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var fileName = "document_${System.currentTimeMillis()}"
            var fileSize = 0L

            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) {
                        fileName = cursor.getString(nameIdx) ?: fileName
                    }
                    if (sizeIdx >= 0) {
                        fileSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            if (fileSize <= 0L) {
                resolver.openInputStream(uri)?.use { stream ->
                    fileSize = stream.readBytes().size.toLong()
                }
            }

            if (fileSize <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is empty"))
            }
            if (fileSize > MAX_FILE_BYTES) {
                return@withContext Result.failure(IllegalArgumentException("File exceeds 10 MB limit"))
            }

            val previewBase64 = if (mimeType.startsWith("image/")) {
                compressImageToBase64(context, uri)
            } else {
                ""
            }

            Result.success(
                PendingDocumentDraft(
                    localId = UUID.randomUUID().toString(),
                    category = category,
                    fileName = fileName.take(180),
                    mimeType = mimeType.take(90),
                    fileSizeBytes = fileSize,
                    localUri = uri.toString().take(480),
                    previewBase64 = previewBase64,
                    uploadState = "READY"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun compressImageToBase64(context: Context, uri: Uri): String {
        return try {
            val resolver = context.contentResolver
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }

            val maxSide = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_PREVIEW_DIM * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return ""

            val scale = minOf(
                1f,
                MAX_PREVIEW_DIM.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1)
            )
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 68
            var encoded = ""
            while (quality >= 25) {
                val out = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= MAX_BASE64_CHARS) {
                    encoded = b64
                    break
                }
                quality -= 15
            }
            if (resized !== decoded) resized.recycle()
            decoded.recycle()
            encoded
        } catch (_: Exception) {
            ""
        }
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun captureSingleMapsLink(context: Context): Result<String> {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val tokenSource = CancellationTokenSource()
            val location = client.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            ).await() ?: client.lastLocation.await()
            if (location != null) {
                val lat = "%.6f".format(location.latitude)
                val lng = "%.6f".format(location.longitude)
                Result.success("https://maps.google.com/?q=$lat,$lng")
            } else {
                Result.failure(IllegalStateException("Could not acquire GPS fix. You can enter a Google Maps link manually."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
