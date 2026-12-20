package com.gopakpak.learn.puzzle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

data class SavedCustomPhotoFiles(
    val photoId: String,
    val imagePath: String,
    val thumbPath: String
)

object CustomPuzzleStorage {

    private const val CUSTOM_PUZZLES_DIR = "custom_puzzles"
    private const val CAMERA_CACHE_DIR = "custom_puzzle_camera"
    private const val EDITOR_STAGING_DIR = "custom_puzzle_editor"

    fun createTempCameraCaptureUri(context: Context): Pair<File, Uri> {
        val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        // Clean stale temporary camera captures older than 2 hours
        val cutoff = System.currentTimeMillis() - 2L * 3600L * 1000L
        cacheDir.listFiles()?.forEach { old ->
            if (old.isFile && old.lastModified() < cutoff) {
                old.delete()
            }
        }
        val tempFile = File(cacheDir, "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return tempFile to uri
    }

    suspend fun decodeUriForEditor(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1440
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val orientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val rawMax = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (rawMax / (sampleSize * 2) >= maxDimensionPx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            applyExifOrientation(decoded, orientation)
        }.getOrNull()
    }

    /**
     * Decodes a picked or captured image URI with EXIF normalization and stages it into
     * app cache so the crop editor can safely reload across configuration changes without
     * holding or serializing a Bitmap inside SavedState.
     */
    suspend fun stageUriForEditor(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1440
    ): String? = withContext(Dispatchers.IO) {
        val decoded = decodeUriForEditor(context, uri, maxDimensionPx) ?: return@withContext null
        try {
            val dir = File(context.cacheDir, EDITOR_STAGING_DIR).apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 2L * 3600L * 1000L
            dir.listFiles()?.forEach { old ->
                if (old.isFile && old.lastModified() < cutoff) {
                    old.delete()
                }
            }
            val stagedFile = File(
                dir,
                "edit_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            )
            FileOutputStream(stagedFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            stagedFile.absolutePath
        } catch (_: Throwable) {
            null
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    suspend fun decodeStagedEditorBitmap(filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun deleteStagedEditorFile(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        runCatching { File(filePath).takeIf { it.exists() }?.delete() }
    }

    internal fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) {
            bitmap.recycle()
        }
        return transformed
    }

    /**
     * Computes exact crop rectangle inside [srcWidth] x [srcHeight] for interactive square crop.
     * [zoom] in 1f..4f; [panXFraction] and [panYFraction] in -1f..1f where positive shifts crop window opposite to drag.
     */
    fun computeSquareCropRect(
        srcWidth: Int,
        srcHeight: Int,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float
    ): Rect {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val safeZoom = zoom.coerceIn(1f, 4f)
        val baseSquare = min(safeW, safeH).toFloat()
        val cropSide = (baseSquare / safeZoom).coerceIn(16f, baseSquare)

        val maxOffsetX = ((safeW - cropSide) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((safeH - cropSide) / 2f).coerceAtLeast(0f)

        val centerX = (safeW / 2f) - panXFraction.coerceIn(-1f, 1f) * maxOffsetX
        val centerY = (safeH / 2f) - panYFraction.coerceIn(-1f, 1f) * maxOffsetY

        val left = (centerX - cropSide / 2f).roundToInt().coerceIn(0, (safeW - cropSide.roundToInt()).coerceAtLeast(0))
        val top = (centerY - cropSide / 2f).roundToInt().coerceIn(0, (safeH - cropSide.roundToInt()).coerceAtLeast(0))
        val sideInt = cropSide.roundToInt().coerceIn(1, min(safeW - left, safeH - top).coerceAtLeast(1))
        return Rect(left, top, (left + sideInt).coerceAtMost(safeW), (top + sideInt).coerceAtMost(safeH))
    }

    fun cropSquareBitmap(
        source: Bitmap,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float,
        outputSizePx: Int = 1080
    ): Bitmap {
        val srcRect = computeSquareCropRect(
            srcWidth = source.width,
            srcHeight = source.height,
            zoom = zoom,
            panXFraction = panXFraction,
            panYFraction = panYFraction
        )
        val outSize = outputSizePx.coerceIn(256, 1440)
        val output = createBitmap(outSize, outSize)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, srcRect, Rect(0, 0, outSize, outSize), paint)
        return output
    }

    suspend fun saveCroppedPhoto(
        context: Context,
        source: Bitmap,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float
    ): SavedCustomPhotoFiles? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, CUSTOM_PUZZLES_DIR).apply { mkdirs() }
            val photoId = UUID.randomUUID().toString()
            val imageFile = File(dir, "photo_$photoId.jpg")
            val thumbFile = File(dir, "thumb_$photoId.jpg")

            val cropped = cropSquareBitmap(source, zoom, panXFraction, panYFraction, outputSizePx = 1080)
            val thumb = cropped.scale(280, 280)
            try {
                FileOutputStream(imageFile).use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                FileOutputStream(thumbFile).use { out ->
                    thumb.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
            } finally {
                if (thumb !== cropped) thumb.recycle()
                cropped.recycle()
            }

            SavedCustomPhotoFiles(
                photoId = photoId,
                imagePath = imageFile.absolutePath,
                thumbPath = thumbFile.absolutePath
            )
        }.getOrNull()
    }

    suspend fun saveCroppedPhotoFromPath(
        context: Context,
        stagedFilePath: String,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float
    ): SavedCustomPhotoFiles? = withContext(Dispatchers.IO) {
        val source = decodeStagedEditorBitmap(stagedFilePath) ?: return@withContext null
        try {
            saveCroppedPhoto(
                context = context,
                source = source,
                zoom = zoom,
                panXFraction = panXFraction,
                panYFraction = panYFraction
            )
        } finally {
            if (!source.isRecycled) source.recycle()
        }
    }

    fun deletePhotoFiles(imagePath: String, thumbPath: String) {
        runCatching { File(imagePath).takeIf { it.exists() }?.delete() }
        runCatching { File(thumbPath).takeIf { it.exists() }?.delete() }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return if (mins > 0) "${mins}m ${secs.toString().padStart(2, '0')}d" else "${secs}d"
    }
}
