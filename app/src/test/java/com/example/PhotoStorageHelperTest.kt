package com.example

import com.example.util.PhotoStorageHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoStorageHelperTest {

    @Test
    fun computeInSampleSizeScalesLargePhotosWithoutOom() {
        assertEquals(1, PhotoStorageHelper.computeInSampleSize(1200, 900, 1280))
        assertEquals(1, PhotoStorageHelper.computeInSampleSize(2400, 1800, 1280))
        assertEquals(2, PhotoStorageHelper.computeInSampleSize(4000, 3000, 1280))
        assertEquals(4, PhotoStorageHelper.computeInSampleSize(8000, 6000, 1280))
        assertEquals(1, PhotoStorageHelper.computeInSampleSize(0, 0, 1280))
    }

    @Test
    fun computeTargetDimensionsPreservesAspectRatioAndClampsBounds() {
        assertEquals(1280 to 960, PhotoStorageHelper.computeTargetDimensions(4000, 3000, 1280))
        assertEquals(640 to 1280, PhotoStorageHelper.computeTargetDimensions(1500, 3000, 1280))
        assertEquals(800 to 600, PhotoStorageHelper.computeTargetDimensions(800, 600, 1280))
        assertEquals(1 to 1, PhotoStorageHelper.computeTargetDimensions(0, -5, 1280))
    }

    @Test
    fun parseJpegExifOrientationHandlesLittleAndBigEndianAndInvalidInputs() {
        // Orientation 6 (90 deg CW), little-endian ("II")
        val littleEndian90 = buildMinimalExifJpeg(littleEndian = true, orientation = 6)
        assertEquals(90, PhotoStorageHelper.parseJpegExifOrientationDegrees(littleEndian90))

        // Orientation 3 (180 deg), big-endian ("MM")
        val bigEndian180 = buildMinimalExifJpeg(littleEndian = false, orientation = 3)
        assertEquals(180, PhotoStorageHelper.parseJpegExifOrientationDegrees(bigEndian180))

        // Orientation 8 (270 deg), big-endian ("MM")
        val bigEndian270 = buildMinimalExifJpeg(littleEndian = false, orientation = 8)
        assertEquals(270, PhotoStorageHelper.parseJpegExifOrientationDegrees(bigEndian270))

        // Orientation 1 (normal)
        val normal = buildMinimalExifJpeg(littleEndian = true, orientation = 1)
        assertEquals(0, PhotoStorageHelper.parseJpegExifOrientationDegrees(normal))

        // Invalid / empty / truncated bytes
        assertEquals(0, PhotoStorageHelper.parseJpegExifOrientationDegrees(byteArrayOf()))
        assertEquals(0, PhotoStorageHelper.parseJpegExifOrientationDegrees(byteArrayOf(0x01, 0x02, 0x03, 0x04)))
        assertEquals(0, PhotoStorageHelper.parseJpegExifOrientationDegrees(littleEndian90.copyOf(16)))
    }

    private fun buildMinimalExifJpeg(littleEndian: Boolean, orientation: Int): ByteArray {
        fun u16(v: Int): List<Byte> = if (littleEndian) {
            listOf((v and 0xFF).toByte(), ((v ushr 8) and 0xFF).toByte())
        } else {
            listOf(((v ushr 8) and 0xFF).toByte(), (v and 0xFF).toByte())
        }

        fun u32(v: Int): List<Byte> = if (littleEndian) {
            listOf(
                (v and 0xFF).toByte(),
                ((v ushr 8) and 0xFF).toByte(),
                ((v ushr 16) and 0xFF).toByte(),
                ((v ushr 24) and 0xFF).toByte()
            )
        } else {
            listOf(
                ((v ushr 24) and 0xFF).toByte(),
                ((v ushr 16) and 0xFF).toByte(),
                ((v ushr 8) and 0xFF).toByte(),
                (v and 0xFF).toByte()
            )
        }

        val tiffHeader = mutableListOf<Byte>()
        if (littleEndian) {
            tiffHeader.add('I'.code.toByte())
            tiffHeader.add('I'.code.toByte())
        } else {
            tiffHeader.add('M'.code.toByte())
            tiffHeader.add('M'.code.toByte())
        }
        tiffHeader.addAll(u16(0x002A))
        tiffHeader.addAll(u32(8)) // IFD0 offset

        val ifd = mutableListOf<Byte>()
        ifd.addAll(u16(1)) // 1 entry
        ifd.addAll(u16(0x0112)) // Orientation tag
        ifd.addAll(u16(3)) // SHORT type
        ifd.addAll(u32(1)) // count
        ifd.addAll(u16(orientation)) // value
        ifd.addAll(u16(0)) // padding

        val app1Payload = mutableListOf<Byte>()
        app1Payload.addAll("Exif".toByteArray(Charsets.US_ASCII).toList())
        app1Payload.add(0)
        app1Payload.add(0)
        app1Payload.addAll(tiffHeader)
        app1Payload.addAll(ifd)

        val segmentLength = app1Payload.size + 2
        val jpeg = mutableListOf<Byte>()
        jpeg.add(0xFF.toByte())
        jpeg.add(0xD8.toByte()) // SOI
        jpeg.add(0xFF.toByte())
        jpeg.add(0xE1.toByte()) // APP1
        jpeg.add(((segmentLength ushr 8) and 0xFF).toByte())
        jpeg.add((segmentLength and 0xFF).toByte())
        jpeg.addAll(app1Payload)
        jpeg.add(0xFF.toByte())
        jpeg.add(0xD9.toByte()) // EOI
        return jpeg.toByteArray()
    }
}
