package com.example.data.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.WallpaperConstraints
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class UploadedWallpaperAsset(
    val imageUrl: String,
    val storagePath: String,
    val fileName: String,
    val fileSizeBytes: Long
)

object WallpaperStorageHelper {

    private fun resolveStorage(): FirebaseStorage = Firebase.storage

    suspend fun uploadWallpaperImage(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<UploadedWallpaperAsset> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase(Locale.US) ?: "image/jpeg"
            if (!mimeType.startsWith("image/")) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please select a valid image file (JPG, PNG, or WEBP).")
                )
            }

            var originalName = "wallpaper_${System.currentTimeMillis()}.jpg"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIdx >= 0) {
                    val found = cursor.getString(nameIdx)
                    if (!found.isNullOrBlank()) {
                        originalName = found
                    }
                }
            }

            val imageBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Could not read selected image file.")
                )

            if (imageBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected image file is empty."))
            }
            if (imageBytes.size.toLong() > WallpaperConstraints.MAX_IMAGE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Image exceeds 10 MB size limit. Please pick a smaller image.")
                )
            }

            val ext = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }
            val safeFileName = originalName
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(120)
                .ifBlank { "wallpaper_${System.currentTimeMillis()}.$ext" }
            val storagePath = "wallpapers/wp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"

            val storageRef = resolveStorage().reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(mimeType)
                .build()

            onProgress(0.05f)
            val uploadTask = storageRef.putBytes(imageBytes, metadata)
            uploadTask.addOnProgressListener { snap ->
                val total = snap.totalByteCount.coerceAtLeast(1L)
                val fraction = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)
                onProgress(fraction)
            }
            uploadTask.await()

            val downloadUrl = storageRef.downloadUrl.await().toString()
            onProgress(1f)

            Result.success(
                UploadedWallpaperAsset(
                    imageUrl = downloadUrl,
                    storagePath = storagePath,
                    fileName = safeFileName,
                    fileSizeBytes = imageBytes.size.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            val friendly = when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Storage upload blocked by Firebase Storage rules. Deploy storage.rules in Firebase Console for Admin access."
                StorageException.ERROR_NOT_AUTHENTICATED ->
                    "Please sign in again with an authorized Admin Google account."
                StorageException.ERROR_BUCKET_NOT_FOUND, StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Storage bucket is not activated yet. Open Firebase Console -> Storage -> Get started, then publish storage.rules."
                StorageException.ERROR_QUOTA_EXCEEDED ->
                    "Firebase Storage quota exceeded."
                else -> e.localizedMessage ?: "Firebase Storage upload failed."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload wallpaper image.", e))
        }
    }

    suspend fun deleteWallpaperFile(storagePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (storagePath.isBlank()) return@withContext Result.success(Unit)
        try {
            resolveStorage().reference.child(storagePath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            if (e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) {
                Result.success(Unit)
            } else {
                Result.failure(e)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
