package com.rs.ecomerceapp.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val imagesDir = File(context.filesDir, "images").also { it.mkdirs() }
    private val thumbsDir = File(context.filesDir, "thumbnails").also { it.mkdirs() }
    private val cameraDir = File(context.cacheDir, "images").also { it.mkdirs() }

    /** Creates a temp URI backed by FileProvider for the camera intent. */
    fun createCameraTempUri(): Uri {
        val tempFile = File(cameraDir, "camera_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    /**
     * Copies the image at [sourceUri] to permanent internal storage and generates
     * a 200×200 thumbnail. Returns a pair of (fullResPath, thumbnailPath).
     */
    suspend fun saveImage(sourceUri: Uri): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString()
            val destFile = File(imagesDir, "$id.jpg")
            val thumbFile = File(thumbsDir, "${id}_thumb.jpg")

            // Copy original (possibly full camera res)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            } ?: error("Cannot open source URI")

            // Decode with subsampling to keep memory low
            val bitmap = decodeSampledBitmap(destFile.absolutePath, 1024, 1024)

            // Save full-res (re-compressed to JPEG 85% to save space)
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            // Generate 200×200 thumbnail
            val thumb = createThumbnail(bitmap, 200)
            FileOutputStream(thumbFile).use { out ->
                thumb.compress(Bitmap.CompressFormat.JPEG, 75, out)
            }

            bitmap.recycle()
            thumb.recycle()

            destFile.absolutePath to thumbFile.absolutePath
        }
    }

    /** Deletes the full-res image and its thumbnail for a listing. */
    suspend fun deleteImages(fullResPath: String?, thumbnailPath: String?) = withContext(Dispatchers.IO) {
        fullResPath?.let { File(it).delete() }
        thumbnailPath?.let { File(it).delete() }
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, options)
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun createThumbnail(source: Bitmap, size: Int): Bitmap {
        val scale = size.toFloat() / minOf(source.width, source.height)
        val scaledWidth = (source.width * scale).toInt()
        val scaledHeight = (source.height * scale).toInt()
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)

        // Center-crop to exact square
        val x = (scaledWidth - size) / 2
        val y = (scaledHeight - size) / 2
        val cropped = Bitmap.createBitmap(scaled, x, y, size, size)
        if (scaled != source) scaled.recycle()
        return cropped
    }
}
