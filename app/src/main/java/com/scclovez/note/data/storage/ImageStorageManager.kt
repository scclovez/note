package com.scclovez.note.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

class ImageStorageManager(private val context: Context) {

    val imagesDir: File by lazy {
        File(context.filesDir, "note_images").apply { mkdirs() }
    }

    private val cameraTempDir: File by lazy {
        File(context.cacheDir, "camera_temp").apply { mkdirs() }
    }

    fun getImageFile(fileName: String): File = File(imagesDir, fileName)

    fun createCameraTempUri(): Pair<File, Uri> {
        val tempFile = File(cameraTempDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return tempFile to uri
    }

    suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        saveCompressedImage(bytes)
    }

    suspend fun importFromFile(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        val bytes = file.readBytes()
        val saved = saveCompressedImage(bytes)
        file.delete()
        saved
    }

    suspend fun saveRawStream(preferredName: String, inputStream: InputStream): String = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(preferredName)
        var target = File(imagesDir, safeName)
        if (target.exists()) {
            target = File(imagesDir, "${UUID.randomUUID()}_$safeName")
        }
        FileOutputStream(target).use { out ->
            inputStream.copyTo(out)
        }
        target.name
    }

    private fun saveCompressedImage(bytes: ByteArray): String? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        val maxDim = 2048
        var sampleSize = 1
        while (boundsOptions.outWidth / sampleSize > maxDim * 2 || boundsOptions.outHeight / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null

        val oriented = applyExifOrientation(decoded, bytes)
        val finalBitmap = downscaleIfNeeded(oriented, maxDim)
        if (oriented !== decoded) decoded.recycle()
        if (finalBitmap !== oriented) oriented.recycle()

        val fileName = "img_${UUID.randomUUID()}.jpg"
        val outFile = File(imagesDir, fileName)
        FileOutputStream(outFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        finalBitmap.recycle()
        return fileName
    }

    private fun applyExifOrientation(bitmap: Bitmap, bytes: ByteArray): Bitmap {
        val orientation = runCatching {
            ExifInterface(bytes.inputStream()).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    suspend fun deleteImage(fileName: String) = withContext(Dispatchers.IO) {
        val file = File(imagesDir, fileName)
        if (file.exists()) {
            file.delete()
        }
    }

    suspend fun deleteImages(fileNames: Collection<String>) = withContext(Dispatchers.IO) {
        fileNames.forEach { name ->
            val file = File(imagesDir, name)
            if (file.exists()) file.delete()
        }
    }

    suspend fun calculateTotalBytes(): Long = withContext(Dispatchers.IO) {
        imagesDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun sanitizeFileName(name: String): String {
        val base = File(name).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return base.ifBlank { "img_${UUID.randomUUID()}.jpg" }
    }
}
