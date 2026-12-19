package com.example.util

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
import java.io.FileOutputStream
import java.util.UUID

data class SavedPhotoResult(
    val localPath: String,
    val thumbnailBase64: String
)

object PhotoStorageHelper {

    private const val PHOTOS_DIR = "recipe_photos"
    private const val CAMERA_CACHE_DIR = "camera_cache"

    fun createCameraImageUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        val imageFile = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        return uri to imageFile
    }

    suspend fun saveBitmap(context: Context, bitmap: Bitmap): SavedPhotoResult =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }
            val targetFile = File(dir, "recipe_${UUID.randomUUID()}.jpg")
            val scaledFull = scaleDownBitmap(bitmap, maxDimension = 1280)
            FileOutputStream(targetFile).use { out ->
                scaledFull.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            val thumbnailBase64 = encodeThumbnailBase64(scaledFull)
            if (scaledFull !== bitmap) {
                scaledFull.recycle()
            }
            SavedPhotoResult(
                localPath = targetFile.absolutePath,
                thumbnailBase64 = thumbnailBase64
            )
        }

    suspend fun saveUri(context: Context, uri: Uri): SavedPhotoResult? =
        withContext(Dispatchers.IO) {
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null
            try {
                saveBitmap(context, decoded)
            } finally {
                decoded.recycle()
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

    private fun encodeThumbnailBase64(bitmap: Bitmap): String {
        val thumb = scaleDownBitmap(bitmap, maxDimension = 320)
        val baos = ByteArrayOutputStream()
        var quality = 65
        thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > 120_000 && quality > 30) {
            baos.reset()
            quality -= 10
            thumb.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        if (thumb !== bitmap) {
            thumb.recycle()
        }
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun scaleDownBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source
        val ratio = minOf(
            maxDimension.toFloat() / width.toFloat(),
            maxDimension.toFloat() / height.toFloat()
        )
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
