package com.example.data.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class UploadedPaymentQr(
    val downloadUrl: String,
    val storagePath: String,
    val fileSizeBytes: Long
)

/**
 * Handles Admin upload/replacement of the official UPI Payment QR code image in Firebase Storage
 * (using lossless PNG so QR finder modules stay razor-sharp for scanners) and zero-permission
 * Save-to-Gallery / Share actions for patients paying from the same device.
 */
object PaymentQrStorageHelper {

    const val STORAGE_FOLDER = "services/company_payment_qr"
    const val MAX_UPLOAD_BYTES = 5L * 1024L * 1024L
    const val MAX_DIMENSION_PX = 1200

    fun buildStoragePath(timestampMs: Long = System.currentTimeMillis()): String {
        return "$STORAGE_FOLDER/upi_qr_$timestampMs.png"
    }

    fun isValidQrStoragePath(path: String): Boolean {
        val clean = path.trim()
        return clean.startsWith("$STORAGE_FOLDER/") && clean.length <= 300
    }

    suspend fun uploadAdminQrImage(
        context: Context,
        imageUri: Uri,
        previousStoragePath: String
    ): Result<UploadedPaymentQr> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected QR image."))

            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected image file is empty."))
            }

            // Decode with downsampling if huge, then save as crisp lossless PNG so QR modules stay scannable
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image."))
            }

            var inSample = 1
            while (
                (bounds.outWidth / inSample) > MAX_DIMENSION_PX * 2 ||
                (bounds.outHeight / inSample) > MAX_DIMENSION_PX * 2
            ) {
                inSample *= 2
            }

            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = inSample }
            ) ?: return@withContext Result.failure(IllegalArgumentException("Could not decode QR image."))

            val scaled = try {
                val maxEdge = maxOf(decoded.width, decoded.height)
                if (maxEdge > MAX_DIMENSION_PX) {
                    val ratio = MAX_DIMENSION_PX.toFloat() / maxEdge.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
            } catch (e: Exception) {
                decoded.recycle()
                throw e
            }

            val encodedBytes = try {
                val pngOut = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
                val pngBytes = pngOut.toByteArray()
                if (pngBytes.size <= MAX_UPLOAD_BYTES) {
                    pngBytes
                } else {
                    val jpgOut = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, jpgOut)
                    jpgOut.toByteArray()
                }
            } finally {
                scaled.recycle()
            }

            if (encodedBytes.size > MAX_UPLOAD_BYTES) {
                return@withContext Result.failure(IllegalArgumentException("QR image is too large (max 5 MB)."))
            }

            val isPng = encodedBytes.size >= 4 &&
                encodedBytes[0] == 0x89.toByte() &&
                encodedBytes[1] == 0x50.toByte()
            val contentType = if (isPng) "image/png" else "image/jpeg"
            val ext = if (isPng) "png" else "jpg"
            val storagePath = "$STORAGE_FOLDER/upi_qr_${System.currentTimeMillis()}.$ext"

            val storage = FirebaseStorage.getInstance()
            val ref = storage.reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(contentType)
                .setCacheControl("public, max-age=31536000, immutable")
                .build()

            ref.putBytes(encodedBytes, metadata).await()
            val downloadUrl = ref.downloadUrl.await().toString()

            // Best-effort cleanup of old QR image
            if (previousStoragePath.isNotBlank() && previousStoragePath != storagePath) {
                runCatching { storage.reference.child(previousStoragePath).delete().await() }
            }

            Result.success(
                UploadedPaymentQr(
                    downloadUrl = downloadUrl,
                    storagePath = storagePath,
                    fileSizeBytes = encodedBytes.size.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStorageQrBestEffort(storagePath: String) = withContext(Dispatchers.IO) {
        if (storagePath.isBlank()) return@withContext
        runCatching {
            FirebaseStorage.getInstance().reference.child(storagePath).delete().await()
        }
    }

    /**
     * Loads the remote QR code bitmap through Coil's cache so patients can save it to their
     * phone Gallery ("Scan from Gallery" in GPay/PhonePe/Paytm) or share it cleanly.
     */
    private suspend fun fetchQrBitmap(context: Context, imageUrl: String): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request)
        if (result is SuccessResult) {
            val drawable = result.drawable
            if (drawable is android.graphics.drawable.BitmapDrawable && drawable.bitmap != null) {
                return drawable.bitmap
            }
            val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 800
            val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 800
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            return bmp
        }
        throw IllegalStateException("QR image is still loading. Please wait a moment and try again.")
    }

    suspend fun saveQrToGallery(
        context: Context,
        imageUrl: String,
        payeeName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = fetchQrBitmap(context, imageUrl)
            val safeName = payeeName.replace(Regex("[^a-zA-Z0-9]"), "_").take(24).ifBlank { "HealthyHome" }
            val fileName = "${safeName}_UPI_QR_${System.currentTimeMillis() % 10000}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HealthyHome")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not save QR to Gallery."))
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to write QR image."))
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Pictures/HealthyHome/$fileName")
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "HealthyHome").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Result.success(file.absolutePath)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareQrImage(
        context: Context,
        imageUrl: String,
        upiId: String,
        payeeName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val bitmap = fetchQrBitmap(context, imageUrl)
            val cacheFolder = File(context.cacheDir, "documents/qr").apply { mkdirs() }
            val file = File(cacheFolder, "HealthyHome_UPI_QR.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    String.format(
                        Locale.US,
                        "Pay %s via UPI QR Code (UPI ID: %s). After payment, submit the 12-digit UTR in Healthy Home Healthcare app.",
                        payeeName.ifBlank { "Healthy Home Healthcare" },
                        upiId
                    )
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Official UPI QR Code").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
