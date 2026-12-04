package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.ProfilePictureConstraints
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

data class LoadedProfilePhotoSource(
    val bitmap: Bitmap,
    val mimeType: String,
    val extension: String,
    val fileName: String
)

/**
 * Result metadata returned after uploading a cropped profile picture to Firebase Storage.
 */
data class UploadedProfilePhotoAsset(
    val photoUrl: String,
    val storagePath: String
)

/**
 * Handles JPG/JPEG/PNG validation, crop rendering, upload, and cleanup in Firebase Storage
 * under /profile_pictures/{role}/{uid}/... (separate from verification documents).
 */
object ProfilePictureStorageHelper {

    private fun resolveStorage(): FirebaseStorage = Firebase.storage

    fun isSupportedFormat(mimeType: String?, fileName: String?): Boolean {
        val normMime = mimeType?.lowercase(Locale.US)?.trim().orEmpty()
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.US)?.trim().orEmpty()
        if (normMime in ProfilePictureConstraints.ALLOWED_MIME_TYPES) return true
        if (ext in ProfilePictureConstraints.ALLOWED_EXTENSIONS) return true
        return false
    }

    /**
     * Validates that the selected file is JPG, JPEG, or PNG and decodes a memory-safe bitmap
     * for preview and interactive crop adjustment before upload.
     */
    suspend fun loadPhotoForCropPreview(
        context: Context,
        uri: Uri
    ): Result<LoadedProfilePhotoSource> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "profile_${System.currentTimeMillis()}.jpg"
            var reportedSize = 0L
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) {
                        val found = cursor.getString(nameIdx)
                        if (!found.isNullOrBlank()) displayName = found
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            val rawMime = resolver.getType(uri)?.lowercase(Locale.US)?.trim()
            if (!isSupportedFormat(rawMime, displayName)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Only JPG, JPEG, and PNG images are supported for profile pictures.")
                )
            }
            if (reportedSize > 25L * 1024L * 1024L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Selected image is too large. Please pick a JPG or PNG under 25 MB.")
                )
            }

            val ext = when {
                rawMime == "image/png" || displayName.lowercase(Locale.US).endsWith(".png") -> "png"
                else -> "jpg"
            }
            val normalizedMime = if (ext == "png") "image/png" else "image/jpeg"

            // Measure bounds first to avoid OOM on high-resolution phone photos
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext Result.failure(
                    IllegalArgumentException("Could not decode the selected image. Please select a valid JPG or PNG.")
                )
            }

            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > 1440) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Unable to read image pixels. Please try another JPG or PNG.")
            )

            Result.success(
                LoadedProfilePhotoSource(
                    bitmap = bitmap,
                    mimeType = normalizedMime,
                    extension = ext,
                    fileName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(100)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to load selected image.", e))
        }
    }

    /**
     * Renders the user's cropped, zoomed, panned, and rotated square avatar into a compact
     * JPG or PNG ByteArray ready for Firebase Storage upload.
     */
    suspend fun renderCroppedAvatarDraft(
        source: LoadedProfilePhotoSource,
        zoom: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        rotationDegrees: Float
    ): Result<PendingProfilePhotoDraft> = withContext(Dispatchers.Default) {
        try {
            val rotated = if (rotationDegrees % 360f != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(
                    source.bitmap,
                    0,
                    0,
                    source.bitmap.width,
                    source.bitmap.height,
                    matrix,
                    true
                )
            } else {
                source.bitmap
            }

            val outSize = ProfilePictureConstraints.OUTPUT_DIMENSION_PX
            val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val srcW = rotated.width.toFloat().coerceAtLeast(1f)
            val srcH = rotated.height.toFloat().coerceAtLeast(1f)
            val baseScale = outSize.toFloat() / min(srcW, srcH)
            val clampedZoom = zoom.coerceIn(1f, 3f)
            val totalScale = baseScale * clampedZoom

            val scaledW = srcW * totalScale
            val scaledH = srcH * totalScale
            val maxPanX = ((scaledW - outSize) / 2f).coerceAtLeast(0f)
            val maxPanY = ((scaledH - outSize) / 2f).coerceAtLeast(0f)
            val dx = (offsetXFraction.coerceIn(-1f, 1f) * maxPanX)
            val dy = (offsetYFraction.coerceIn(-1f, 1f) * maxPanY)

            val drawMatrix = Matrix().apply {
                postTranslate(-srcW / 2f, -srcH / 2f)
                postScale(totalScale, totalScale)
                postTranslate(outSize / 2f + dx, outSize / 2f + dy)
            }
            canvas.drawBitmap(rotated, drawMatrix, paint)

            val outStream = ByteArrayOutputStream()
            var finalMime = source.mimeType
            var finalExt = source.extension
            if (source.extension == "png") {
                output.compress(Bitmap.CompressFormat.PNG, 100, outStream)
                // If PNG exceeds 5 MB (unlikely at 512x512, but safe fallback), encode high-quality JPEG
                if (outStream.size() > ProfilePictureConstraints.MAX_IMAGE_BYTES) {
                    outStream.reset()
                    output.compress(Bitmap.CompressFormat.JPEG, 90, outStream)
                    finalMime = "image/jpeg"
                    finalExt = "jpg"
                }
            } else {
                output.compress(Bitmap.CompressFormat.JPEG, 88, outStream)
                finalMime = "image/jpeg"
                finalExt = "jpg"
            }

            val bytes = outStream.toByteArray()
            if (rotated !== source.bitmap) {
                rotated.recycle()
            }
            output.recycle()

            if (bytes.isEmpty() || bytes.size.toLong() > ProfilePictureConstraints.MAX_IMAGE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Processed profile picture exceeds 5 MB limit.")
                )
            }

            Result.success(
                PendingProfilePhotoDraft(
                    bytes = bytes,
                    mimeType = finalMime,
                    extension = finalExt,
                    fileName = "avatar_${System.currentTimeMillis()}.$finalExt"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to crop profile picture.", e))
        }
    }

    /**
     * Uploads a cropped profile picture to Firebase Storage under /profile_pictures/{role}/{uid}/...,
     * completely separate from verification documents.
     */
    suspend fun uploadProfilePicture(
        role: String,
        uid: String,
        draft: PendingProfilePhotoDraft,
        onProgress: (Float) -> Unit = {}
    ): Result<UploadedProfilePhotoAsset> = withContext(Dispatchers.IO) {
        try {
            val safeRole = if (role.equals("NURSE", ignoreCase = true) || role.equals("nurse", ignoreCase = true)) {
                "nurse"
            } else {
                "patient"
            }
            if (draft.bytes.isEmpty() || draft.bytes.size.toLong() > ProfilePictureConstraints.MAX_IMAGE_BYTES) {
                return@withContext Result.failure(IllegalArgumentException("Profile image must be between 1 B and 5 MB."))
            }
            if (draft.mimeType.lowercase(Locale.US) !in ProfilePictureConstraints.ALLOWED_MIME_TYPES) {
                return@withContext Result.failure(IllegalArgumentException("Only JPG, JPEG, and PNG images are allowed."))
            }

            val ext = if (draft.extension.lowercase(Locale.US) == "png") "png" else "jpg"
            val storagePath = "profile_pictures/$safeRole/$uid/avatar_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
            val storageRef = resolveStorage().reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(draft.mimeType)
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
                UploadedProfilePhotoAsset(
                    photoUrl = downloadUrl,
                    storagePath = storagePath
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            val friendly = when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Profile photo upload blocked by Firebase Storage rules. Please publish updated storage.rules in Firebase Console."
                StorageException.ERROR_NOT_AUTHENTICATED ->
                    "Please sign in again to upload your profile picture."
                StorageException.ERROR_BUCKET_NOT_FOUND, StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Storage is not activated yet. Enable Storage in Firebase Console and publish storage.rules."
                else -> e.localizedMessage ?: "Profile picture upload failed."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload profile picture.", e))
        }
    }

    suspend fun deleteProfilePicture(storagePath: String): Result<Unit> = withContext(Dispatchers.IO) {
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
}
