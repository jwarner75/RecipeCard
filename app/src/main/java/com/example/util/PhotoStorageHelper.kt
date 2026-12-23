package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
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
    private const val MAX_FULL_DIMENSION = 1280
    private const val MAX_THUMB_DIMENSION = 320
    private const val STALE_CACHE_MS = 24L * 60L * 60L * 1000L
    private const val EXIF_SCAN_LIMIT_BYTES = 256 * 1024

    fun createCameraImageUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        cleanupStaleCameraFiles(cacheDir)
        val imageFile = File(cacheDir, "cam_${UUID.randomUUID()}.jpg")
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
            val scaledFull = scaleDownBitmap(bitmap, maxDimension = MAX_FULL_DIMENSION)
            FileOutputStream(targetFile).use { out ->
                val saved = scaledFull.compress(Bitmap.CompressFormat.JPEG, 88, out)
                if (!saved) {
                    throw IllegalStateException("Failed to encode recipe photo.")
                }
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
            val decoded = decodeUriSafely(context, uri) ?: return@withContext null
            try {
                saveBitmap(context, decoded)
            } catch (_: OutOfMemoryError) {
                null
            } catch (_: Exception) {
                null
            } finally {
                if (!decoded.isRecycled) {
                    decoded.recycle()
                }
            }
        }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    internal fun computeInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        maxDimension: Int
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || maxDimension <= 0) return 1
        var inSampleSize = 1
        var halfWidth = rawWidth / 2
        var halfHeight = rawHeight / 2
        while (halfWidth >= maxDimension || halfHeight >= maxDimension) {
            inSampleSize *= 2
            halfWidth /= 2
            halfHeight /= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    internal fun computeTargetDimensions(
        width: Int,
        height: Int,
        maxDimension: Int
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0 || (width <= maxDimension && height <= maxDimension)) {
            return width.coerceAtLeast(1) to height.coerceAtLeast(1)
        }
        val ratio = minOf(
            maxDimension.toFloat() / width.toFloat(),
            maxDimension.toFloat() / height.toFloat()
        )
        return (width * ratio).toInt().coerceAtLeast(1) to (height * ratio).toInt().coerceAtLeast(1)
    }

    /**
     * Reads JPEG EXIF orientation tag (0x0112) and returns rotation degrees (0, 90, 180, 270).
     * Pure-Kotlin implementation so Android 7.0-8.1 phones stay upright without extra dependencies.
     */
    internal fun parseJpegExifOrientationDegrees(data: ByteArray): Int {
        if (data.size < 4 || (data[0].toInt() and 0xFF) != 0xFF || (data[1].toInt() and 0xFF) != 0xD8) {
            return 0
        }
        var offset = 2
        while (offset + 4 <= data.size) {
            if ((data[offset].toInt() and 0xFF) != 0xFF) return 0
            val marker = data[offset + 1].toInt() and 0xFF
            offset += 2
            if (marker == 0xD9 || marker == 0xDA) return 0 // EOI or SOS
            if (marker == 0x01 || marker in 0xD0..0xD7) continue
            if (offset + 2 > data.size) return 0
            val segmentLength = ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
            if (segmentLength < 2 || offset + segmentLength > data.size) return 0
            if (marker == 0xE1 && segmentLength >= 10) {
                val app1Start = offset + 2
                if (data[app1Start] == 'E'.code.toByte() &&
                    data[app1Start + 1] == 'x'.code.toByte() &&
                    data[app1Start + 2] == 'i'.code.toByte() &&
                    data[app1Start + 3] == 'f'.code.toByte() &&
                    data[app1Start + 4] == 0.toByte() &&
                    data[app1Start + 5] == 0.toByte()
                ) {
                    val tiffStart = app1Start + 6
                    val tiffEnd = offset + segmentLength
                    return parseTiffOrientationDegrees(data, tiffStart, tiffEnd)
                }
            }
            offset += segmentLength
        }
        return 0
    }

    private fun parseTiffOrientationDegrees(data: ByteArray, tiffStart: Int, tiffEnd: Int): Int {
        if (tiffStart + 8 > tiffEnd) return 0
        val littleEndian = when {
            data[tiffStart] == 'I'.code.toByte() && data[tiffStart + 1] == 'I'.code.toByte() -> true
            data[tiffStart] == 'M'.code.toByte() && data[tiffStart + 1] == 'M'.code.toByte() -> false
            else -> return 0
        }
        fun readU16(pos: Int): Int {
            if (pos + 2 > tiffEnd) return 0
            val b0 = data[pos].toInt() and 0xFF
            val b1 = data[pos + 1].toInt() and 0xFF
            return if (littleEndian) (b1 shl 8) or b0 else (b0 shl 8) or b1
        }
        fun readU32(pos: Int): Int {
            if (pos + 4 > tiffEnd) return 0
            val b0 = data[pos].toInt() and 0xFF
            val b1 = data[pos + 1].toInt() and 0xFF
            val b2 = data[pos + 2].toInt() and 0xFF
            val b3 = data[pos + 3].toInt() and 0xFF
            return if (littleEndian) {
                (b3 shl 24) or (b2 shl 16) or (b1 shl 8) or b0
            } else {
                (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
            }
        }

        if (readU16(tiffStart + 2) != 0x002A) return 0
        val ifdOffset = readU32(tiffStart + 4)
        val ifdPos = tiffStart + ifdOffset
        if (ifdPos + 2 > tiffEnd || ifdPos < tiffStart) return 0
        val entryCount = readU16(ifdPos)
        for (i in 0 until entryCount) {
            val entryPos = ifdPos + 2 + i * 12
            if (entryPos + 12 > tiffEnd) break
            val tag = readU16(entryPos)
            if (tag == 0x0112) {
                return when (readU16(entryPos + 8)) {
                    3 -> 180
                    6 -> 90
                    8 -> 270
                    else -> 0
                }
            }
        }
        return 0
    }

    private fun decodeUriSafely(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    // Hardware bitmaps cannot be compressed to JPEG or scaled on some devices.
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val (targetW, targetH) = computeTargetDimensions(
                        width = info.size.width,
                        height = info.size.height,
                        maxDimension = MAX_FULL_DIMENSION
                    )
                    decoder.setTargetSize(targetW, targetH)
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: return null

            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            val sampleOpts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(
                    rawWidth = boundsOpts.outWidth,
                    rawHeight = boundsOpts.outHeight,
                    maxDimension = MAX_FULL_DIMENSION
                )
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, sampleOpts)
            } ?: return null

            val rotationDegrees = readExifRotationDegrees(context, uri)
            if (rotationDegrees != 0) {
                rotateBitmap(bitmap, rotationDegrees)
            } else {
                bitmap
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotationDegrees(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(EXIF_SCAN_LIMIT_BYTES)
                var totalRead = 0
                while (totalRead < buffer.size) {
                    val read = stream.read(buffer, totalRead, buffer.size - totalRead)
                    if (read <= 0) break
                    totalRead += read
                }
                if (totalRead > 0) {
                    parseJpegExifOrientationDegrees(buffer.copyOf(totalRead))
                } else 0
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        return try {
            val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
            val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            if (rotated !== source) {
                source.recycle()
            }
            rotated
        } catch (_: OutOfMemoryError) {
            source
        }
    }

    private fun cleanupStaleCameraFiles(cacheDir: File) {
        runCatching {
            val cutoff = System.currentTimeMillis() - STALE_CACHE_MS
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }

    private fun encodeThumbnailBase64(bitmap: Bitmap): String {
        val thumb = scaleDownBitmap(bitmap, maxDimension = MAX_THUMB_DIMENSION)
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
        val (targetW, targetH) = computeTargetDimensions(width, height, maxDimension)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
