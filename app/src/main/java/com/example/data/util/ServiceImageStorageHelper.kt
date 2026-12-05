package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.data.model.PendingServiceImageDraft
import com.example.data.model.ServiceImageConstraints
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class UploadedServiceImageAsset(
    val imageUrl: String,
    val storagePath: String,
    val fileName: String,
    val fileSizeBytes: Long
)

object ServiceImageStorageHelper {

    private fun resolveStorage(): FirebaseStorage = Firebase.storage

    fun isSupportedFormat(mimeType: String?, fileName: String?): Boolean {
        val normalizedMime = mimeType?.trim()?.lowercase(Locale.US)
        if (!normalizedMime.isNullOrBlank() && normalizedMime in ServiceImageConstraints.ALLOWED_MIME_TYPES) {
            return true
        }
        val ext = fileName?.substringAfterLast('.', "")?.trim()?.lowercase(Locale.US)
        return !ext.isNullOrBlank() && ext in ServiceImageConstraints.ALLOWED_EXTENSIONS
    }

    /**
     * Reads, validates (JPG, JPEG, PNG, WebP), applies EXIF orientation, and resizes/compresses
     * the selected service image while strictly preserving its original aspect ratio (no distortion).
     */
    suspend fun prepareServiceImageDraft(
        context: Context,
        uri: Uri
    ): Result<PendingServiceImageDraft> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val rawMime = resolver.getType(uri)?.lowercase(Locale.US)
            var originalName = "service_${System.currentTimeMillis()}.jpg"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) {
                    val found = cursor.getString(idx)
                    if (!found.isNullOrBlank()) originalName = found
                }
            }

            if (!isSupportedFormat(rawMime, originalName)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported image format. Please select a JPG, JPEG, PNG, or WebP image.")
                )
            }

            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Could not read selected image file.")
                )
            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected image file is empty."))
            }
            if (rawBytes.size.toLong() > ServiceImageConstraints.MAX_RAW_INPUT_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Image exceeds 10 MB maximum limit. Please pick a smaller file.")
                )
            }

            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Selected file is not a valid image.")
                )

            val targetMaxW = ServiceImageConstraints.MAX_WIDTH_PX.coerceAtMost(1080)
            val targetMaxH = ServiceImageConstraints.MAX_HEIGHT_PX.coerceAtMost(810)
            val rotated = applyExifOrientation(context, uri, decoded)
            val resized = resizePreservingAspectRatio(rotated, targetMaxW, targetMaxH)

            val outStream = ByteArrayOutputStream()
            val (finalMime, finalExt) = encodeOptimizedServiceBitmap(resized, outStream)

            val compressedBytes = outStream.toByteArray()
            if (resized !== rotated) resized.recycle()
            if (rotated !== decoded) rotated.recycle()
            decoded.recycle()

            if (compressedBytes.isEmpty() || compressedBytes.size.toLong() > ServiceImageConstraints.MAX_UPLOAD_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Processed image exceeds 5 MB limit. Please select a smaller image.")
                )
            }

            val baseName = originalName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(80)
                .ifBlank { "service_image" }

            Result.success(
                PendingServiceImageDraft(
                    bytes = compressedBytes,
                    mimeType = finalMime,
                    extension = finalExt,
                    fileName = "$baseName.$finalExt"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to process service image.", e))
        }
    }

    suspend fun uploadServiceImage(
        serviceId: String,
        draft: PendingServiceImageDraft,
        onProgress: (Float) -> Unit = {}
    ): Result<UploadedServiceImageAsset> = withContext(Dispatchers.IO) {
        try {
            val safeServiceId = serviceId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "svc" }
            val storagePath = "services/$safeServiceId/img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.${draft.extension}"
            val storageRef = resolveStorage().reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(draft.mimeType)
                .setCacheControl("public, max-age=31536000, immutable")
                .build()

            onProgress(0.08f)
            val task = storageRef.putBytes(draft.bytes, metadata)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount.coerceAtLeast(1L)
                val fraction = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.08f, 0.94f)
                onProgress(fraction)
            }
            task.await()

            val downloadUrl = storageRef.downloadUrl.await().toString()
            onProgress(1f)
            Result.success(
                UploadedServiceImageAsset(
                    imageUrl = downloadUrl,
                    storagePath = storagePath,
                    fileName = draft.fileName,
                    fileSizeBytes = draft.bytes.size.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            val friendly = when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Service image upload blocked by Firebase Storage rules. Publish updated storage.rules in Firebase Console."
                StorageException.ERROR_NOT_AUTHENTICATED ->
                    "Please sign in again with an authorized Admin Google account."
                StorageException.ERROR_BUCKET_NOT_FOUND, StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Storage bucket is not active. Enable Storage in Firebase Console and publish storage.rules."
                StorageException.ERROR_QUOTA_EXCEEDED ->
                    "Firebase Storage quota exceeded."
                else -> e.localizedMessage ?: "Firebase Storage upload failed."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload service image.", e))
        }
    }

    /**
     * Used ONLY to roll back a newly uploaded orphaned file when a Firestore save fails.
     * Historical published service images are intentionally retained so old booking records
     * never break their image references.
     */
    suspend fun deleteOrphanedUpload(storagePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (storagePath.isBlank()) return@withContext Result.success(Unit)
        try {
            resolveStorage().reference.child(storagePath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            if (e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) Result.success(Unit)
            else Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun resizePreservingAspectRatio(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxW && h <= maxH) return bitmap
        val scale = min(maxW.toFloat() / w.toFloat(), maxH.toFloat() / h.toFloat())
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    /**
     * Compresses service images to WebP (50-70% smaller than PNG/JPEG with high visual clarity),
     * falling back to JPEG if WebP encoding fails on a device.
     */
    private fun encodeOptimizedServiceBitmap(
        bitmap: Bitmap,
        outStream: ByteArrayOutputStream
    ): Pair<String, String> {
        val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val webpOk = runCatching {
            bitmap.compress(webpFormat, 80, outStream) && outStream.size() > 0
        }.getOrDefault(false)

        if (webpOk && outStream.size().toLong() <= ServiceImageConstraints.MAX_UPLOAD_BYTES) {
            return "image/webp" to "webp"
        }

        outStream.reset()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, outStream)
        return "image/jpeg" to "jpg"
    }
}
