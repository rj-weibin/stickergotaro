package com.stickergo.app.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageService @Inject constructor(@ApplicationContext private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "photos").also { it.mkdirs() }

    fun getPhotoFile(filename: String): File = File(photosDir, filename)

    /**
     * Takes a content URI, center-crops to 1:1, resizes to max 800px, saves as JPEG.
     */
    suspend fun processAndSave(uri: Uri): String = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open URI")

        // Decode with inSampleSize for memory efficiency
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val tempStream = context.contentResolver.openInputStream(uri)!!
        BitmapFactory.decodeStream(tempStream, null, options)
        tempStream.close()

        val maxDim = maxOf(options.outWidth, options.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1600) sampleSize *= 2

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val stream2 = context.contentResolver.openInputStream(uri)!!
        val original = BitmapFactory.decodeStream(stream2, null, decodeOpts)!!
        stream2.close()
        inputStream.close()

        // Handle EXIF rotation
        val rotated = handleExifRotation(uri, original)

        // Keep original aspect ratio, just scale down to max 800px on longest side
        val w = rotated.width
        val h = rotated.height
        val maxSize = 800
        val longest = maxOf(w, h)
        val scaled = if (longest > maxSize) {
            val ratio = maxSize.toFloat() / longest
            val newW = (w * ratio).toInt()
            val newH = (h * ratio).toInt()
            Bitmap.createScaledBitmap(rotated, newW, newH, true)
        } else rotated

        // Save to file
        val filename = "photo_${UUID.randomUUID()}.jpg"
        val file = File(photosDir, filename)
        FileOutputStream(file).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, fos)
        }

        // Cleanup
        if (rotated !== original) rotated.recycle()
        if (scaled !== rotated) scaled.recycle()
        original.recycle()

        file.absolutePath
    }

    fun deletePhoto(path: String) {
        File(path).delete()
    }

    private fun handleExifRotation(uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return bitmap
            val exif = ExifInterface(input)
            input.close()
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
            val rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> return bitmap
            }
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
