package com.gopakpak.learn.puzzle

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

data class SlicedPuzzleAssets(
    val previewBitmap: ImageBitmap,
    val tiles: List<ImageBitmap>
)

object PuzzleBitmapSlicer {

    /**
     * Decodes a small center-cropped square thumbnail off the main thread for stage lists.
     */
    suspend fun loadDrawableThumbnail(
        resources: Resources,
        @DrawableRes imageRes: Int,
        targetPx: Int = 192
    ): ImageBitmap? {
        val safeTarget = targetPx.coerceIn(64, 512)
        val cacheKey = "res:$imageRes:$safeTarget"
        PuzzleThumbnailCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.Default) {
            PuzzleThumbnailCache.get(cacheKey)?.let { return@withContext it }
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(resources, imageRes, bounds)
                val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (rawMin / (sampleSize * 2) >= safeTarget) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inScaled = false
                }
                val decoded = BitmapFactory.decodeResource(resources, imageRes, decodeOpts)
                    ?: return@withContext null
                try {
                    val cropSide = min(decoded.width, decoded.height).coerceAtLeast(1)
                    val left = (decoded.width - cropSide) / 2
                    val top = (decoded.height - cropSide) / 2
                    val thumb = createBitmap(safeTarget, safeTarget)
                    val canvas = Canvas(thumb)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(
                        decoded,
                        Rect(left, top, left + cropSide, top + cropSide),
                        Rect(0, 0, safeTarget, safeTarget),
                        paint
                    )
                    thumb.asImageBitmap().also { bmp ->
                        PuzzleThumbnailCache.put(cacheKey, bmp)
                    }
                } finally {
                    decoded.recycle()
                }
            }.getOrNull()
        }
    }

    /**
     * Decodes a stage artwork off the main thread with inSampleSize downsampling and caches it
     * in [PuzzleThumbnailCache] so screens avoid blocking the UI thread or inflating full 1600px bitmaps.
     */
    suspend fun loadDrawableStageImage(
        resources: Resources,
        @DrawableRes imageRes: Int,
        maxTargetPx: Int = 800
    ): ImageBitmap? {
        val safeMax = maxTargetPx.coerceIn(256, 1280)
        val cacheKey = "stage:$imageRes:$safeMax"
        PuzzleThumbnailCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.Default) {
            PuzzleThumbnailCache.get(cacheKey)?.let { return@withContext it }
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(resources, imageRes, bounds)
                val rawMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (rawMax / (sampleSize * 2) >= safeMax) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inScaled = false
                }
                BitmapFactory.decodeResource(resources, imageRes, decodeOpts)
                    ?.asImageBitmap()
                    ?.also { bmp -> PuzzleThumbnailCache.put(cacheKey, bmp) }
            }.getOrNull()
        }
    }

    /**
     * Decodes a local thumbnail file off the main thread and caches it in [PuzzleThumbnailCache].
     */
    suspend fun loadLocalThumbnail(
        filePath: String,
        targetPx: Int = 256
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return@withContext null
        val safeTarget = targetPx.coerceIn(64, 512)
        val cacheKey = "file:${file.absolutePath}:${file.lastModified()}:$safeTarget"
        PuzzleThumbnailCache.get(cacheKey)?.let { return@withContext it }

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (rawMin / (sampleSize * 2) >= safeTarget) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return@withContext null
            try {
                val cropSide = min(decoded.width, decoded.height).coerceAtLeast(1)
                val left = (decoded.width - cropSide) / 2
                val top = (decoded.height - cropSide) / 2
                val thumb = createBitmap(safeTarget, safeTarget)
                val canvas = Canvas(thumb)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(
                    decoded,
                    Rect(left, top, left + cropSide, top + cropSide),
                    Rect(0, 0, safeTarget, safeTarget),
                    paint
                )
                thumb.asImageBitmap().also { bmp ->
                    PuzzleThumbnailCache.put(cacheKey, bmp)
                }
            } finally {
                decoded.recycle()
            }
        }.getOrNull()
    }

    /**
     * Decodes a drawable resource and center-crops it to an exact 1:1 square
     * before slicing into [cols] x [rows] tiles so the reference preview ("Intip Asli"),
     * result image, and individual puzzle pieces match pixel-for-pixel.
     */
    suspend fun loadDrawablePuzzleAssets(
        resources: Resources,
        @DrawableRes imageRes: Int,
        cols: Int,
        rows: Int = cols,
        targetBoardPx: Int = 720
    ): SlicedPuzzleAssets? = withContext(Dispatchers.Default) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, imageRes, bounds)
            val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (rawMin / (sampleSize * 2) >= targetBoardPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inScaled = false
            }
            val decoded = BitmapFactory.decodeResource(resources, imageRes, decodeOpts)
                ?: return@withContext null
            try {
                sliceBitmapToGrid(decoded, cols, rows, targetBoardPx)
            } finally {
                decoded.recycle()
            }
        }.getOrNull()
    }

    /**
     * Loads a local cropped square photo file and slices it into [cols] x [rows] tiles.
     */
    suspend fun loadLocalFilePuzzleAssets(
        filePath: String,
        cols: Int,
        rows: Int = cols,
        targetBoardPx: Int = 840
    ): SlicedPuzzleAssets? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists() || !file.isFile) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (rawMin / (sampleSize * 2) >= targetBoardPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return@withContext null
            try {
                sliceBitmapToGrid(decoded, cols, rows, targetBoardPx)
            } finally {
                decoded.recycle()
            }
        }.getOrNull()
    }

    suspend fun loadDrawableJigsawAssets(
        resources: Resources,
        @DrawableRes imageRes: Int,
        cols: Int,
        rows: Int = cols,
        seed: Int,
        targetBoardPx: Int = 720
    ): JigsawPuzzleAssets? = withContext(Dispatchers.Default) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, imageRes, bounds)
            val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (rawMin / (sampleSize * 2) >= targetBoardPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inScaled = false
            }
            val decoded = BitmapFactory.decodeResource(resources, imageRes, decodeOpts)
                ?: return@withContext null
            try {
                JigsawPuzzleEngine.sliceBitmapToJigsaw(decoded, cols, rows, seed, targetBoardPx)
            } finally {
                decoded.recycle()
            }
        }.getOrNull()
    }

    suspend fun loadLocalFileJigsawAssets(
        filePath: String,
        cols: Int,
        rows: Int = cols,
        seed: Int,
        targetBoardPx: Int = 840
    ): JigsawPuzzleAssets? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists() || !file.isFile) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawMin = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (rawMin / (sampleSize * 2) >= targetBoardPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: return@withContext null
            try {
                JigsawPuzzleEngine.sliceBitmapToJigsaw(decoded, cols, rows, seed, targetBoardPx)
            } finally {
                decoded.recycle()
            }
        }.getOrNull()
    }

    internal fun sliceBitmapToGrid(
        source: Bitmap,
        cols: Int,
        rows: Int,
        targetBoardPx: Int
    ): SlicedPuzzleAssets {
        val safeCols = cols.coerceAtLeast(2)
        val safeRows = rows.coerceAtLeast(2)

        // Compute clean board dimensions divisible by cols and rows
        val maxDim = targetBoardPx.coerceAtLeast(maxOf(safeCols, safeRows) * 48)
        val tileW = (maxDim / safeCols).coerceAtLeast(32)
        val tileH = (maxDim / safeRows).coerceAtLeast(32)
        val tileSize = min(tileW, tileH)
        val boardW = tileSize * safeCols
        val boardH = tileSize * safeRows

        // Center-crop source to match boardW : boardH aspect ratio (1:1 for square boards)
        val targetAspect = boardW.toFloat() / boardH.toFloat()
        val srcAspect = source.width.toFloat() / source.height.toFloat()
        val srcRect = if (srcAspect > targetAspect) {
            val cropW = (source.height * targetAspect).toInt().coerceIn(1, source.width)
            val left = (source.width - cropW) / 2
            Rect(left, 0, left + cropW, source.height)
        } else {
            val cropH = (source.width / targetAspect).toInt().coerceIn(1, source.height)
            val top = (source.height - cropH) / 2
            Rect(0, top, source.width, top + cropH)
        }

        val normalizedBoard = createBitmap(boardW, boardH)
        val canvas = Canvas(normalizedBoard)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, srcRect, Rect(0, 0, boardW, boardH), paint)

        val previewBitmap = normalizedBoard.asImageBitmap()
        val tiles = buildList(safeCols * safeRows) {
            for (r in 0 until safeRows) {
                for (c in 0 until safeCols) {
                    add(
                        Bitmap.createBitmap(
                            normalizedBoard,
                            c * tileSize,
                            r * tileSize,
                            tileSize,
                            tileSize
                        ).asImageBitmap()
                    )
                }
            }
        }
        return SlicedPuzzleAssets(previewBitmap = previewBitmap, tiles = tiles)
    }
}
