package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class BullPhotoSaveResult(
    val localPath: String,
    val savedSizeBytes: Long,
    val originalSizeBytes: Long
)

object BullPhotoStorage {
    private const val PHOTOS_DIR_NAME = "bull_photos"
    const val MAX_IMAGE_SIDE_PX = 960
    const val WEBP_QUALITY = 82

    fun photosDir(context: Context): File =
        File(context.applicationContext.filesDir, PHOTOS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun isValidLocalPhotoPath(context: Context, rawPath: String): Boolean {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            return false
        }
        return runCatching {
            val baseDir = photosDir(context).canonicalFile
            val candidate = File(trimmed).canonicalFile
            val insideBase = candidate.path.startsWith(baseDir.path + File.separator)
            insideBase && candidate.isFile && candidate.length() > 0L
        }.getOrDefault(false)
    }

    fun getPhotoFileSize(context: Context, path: String): Long {
        if (!isValidLocalPhotoPath(context, path)) return 0L
        return runCatching { File(path).length() }.getOrDefault(0L)
    }

    suspend fun saveCompressedPhoto(context: Context, uri: Uri): BullPhotoSaveResult? =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val originalSizeBytes = readOriginalSizeBytes(appContext, uri)
            val bitmap = decodeScaledBitmap(appContext, uri, MAX_IMAGE_SIDE_PX) ?: return@withContext null

            val targetDir = photosDir(appContext)
            val outputFile = File(targetDir, "bull_photo_${UUID.randomUUID()}.webp")
            var success = false
            try {
                FileOutputStream(outputFile).use { stream ->
                    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    success = bitmap.compress(format, WEBP_QUALITY, stream)
                    stream.flush()
                }
                if (!success || !outputFile.exists() || outputFile.length() <= 0L) {
                    outputFile.delete()
                    return@withContext null
                }
                BullPhotoSaveResult(
                    localPath = outputFile.absolutePath,
                    savedSizeBytes = outputFile.length(),
                    originalSizeBytes = originalSizeBytes
                )
            } catch (_: Throwable) {
                outputFile.delete()
                null
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }

    fun deletePhoto(context: Context, rawPath: String) {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return
        runCatching {
            val baseDir = photosDir(context).canonicalFile
            val candidate = File(trimmed).canonicalFile
            if (candidate.path.startsWith(baseDir.path + File.separator) && candidate.isFile) {
                candidate.delete()
            }
        }
    }

    fun clearAllPhotos(context: Context) {
        runCatching {
            val dir = photosDir(context)
            dir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    fun computeScaledDimensions(
        width: Int,
        height: Int,
        maxSide: Int = MAX_IMAGE_SIDE_PX
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0 || maxSide <= 0) return 1 to 1
        val longest = max(width, height)
        if (longest <= maxSide) return width to height
        val scale = maxSide.toFloat() / longest.toFloat()
        val scaledWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val scaledHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return scaledWidth to scaledHeight
    }

    fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxSide: Int = MAX_IMAGE_SIDE_PX
    ): Int {
        var sampleSize = 1
        if (width <= 0 || height <= 0 || maxSide <= 0) return sampleSize
        var currentLongest = max(width, height)
        while (currentLongest / 2 >= maxSide) {
            currentLongest /= 2
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            val roundedKb = kb.roundToInt().coerceAtLeast(1)
            "$roundedKb KB"
        } else {
            val mb = kb / 1024.0
            String.format(Locale.US, "%.1f MB", mb)
        }
    }

    private fun readOriginalSizeBytes(context: Context, uri: Uri): Long {
        val fromAfd = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
        if (fromAfd > 0L) return fromAfd

        val fromCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                } else -1L
            } ?: -1L
        }.getOrDefault(-1L)
        return fromCursor.coerceAtLeast(0L)
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val (targetW, targetH) = computeScaledDimensions(
                        width = info.size.width,
                        height = info.size.height,
                        maxSide = maxSide
                    )
                    decoder.setTargetSize(targetW, targetH)
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@runCatching null

            val (targetW, targetH) = computeScaledDimensions(rawBitmap.width, rawBitmap.height, maxSide)
            if (rawBitmap.width != targetW || rawBitmap.height != targetH) {
                val scaled = Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
                if (scaled !== rawBitmap) rawBitmap.recycle()
                scaled
            } else {
                rawBitmap
            }
        }.getOrNull()
    }
}
