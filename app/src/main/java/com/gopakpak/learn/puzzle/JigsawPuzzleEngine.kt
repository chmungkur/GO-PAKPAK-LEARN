package com.gopakpak.learn.puzzle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.random.Random

enum class JigsawEdge {
    FLAT,
    OUT,
    IN;

    fun opposite(): JigsawEdge = when (this) {
        FLAT -> FLAT
        OUT -> IN
        IN -> OUT
    }
}

data class JigsawPieceShape(
    val top: JigsawEdge,
    val right: JigsawEdge,
    val bottom: JigsawEdge,
    val left: JigsawEdge
)

data class JigsawPieceVisual(
    val pieceId: Int,
    val shape: JigsawPieceShape,
    val bitmap: ImageBitmap
)

data class JigsawPuzzleAssets(
    val previewBitmap: ImageBitmap,
    val pieces: List<JigsawPieceVisual>,
    val tabRatio: Float
)

data class JigsawHintResult(
    val pieceId: Int,
    val targetSlot: Int
)

object JigsawPuzzleEngine {

    const val TAB_RATIO = 0.22f

    fun buildTopology(cols: Int, rows: Int, seed: Int): List<JigsawPieceShape> {
        require(cols in 2..8 && rows in 2..8) { "Ukuran jigsaw harus 2..8" }
        val rng = Random(seed.toLong() * 65537L + cols * 97L + rows * 31L)
        val horizEdges = Array(rows - 1) {
            Array(cols) { if (rng.nextBoolean()) JigsawEdge.OUT else JigsawEdge.IN }
        }
        val vertEdges = Array(rows) {
            Array(cols - 1) { if (rng.nextBoolean()) JigsawEdge.OUT else JigsawEdge.IN }
        }

        return buildList(cols * rows) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val top = if (r == 0) JigsawEdge.FLAT else horizEdges[r - 1][c].opposite()
                    val bottom = if (r == rows - 1) JigsawEdge.FLAT else horizEdges[r][c]
                    val left = if (c == 0) JigsawEdge.FLAT else vertEdges[r][c - 1].opposite()
                    val right = if (c == cols - 1) JigsawEdge.FLAT else vertEdges[r][c]
                    add(JigsawPieceShape(top = top, right = right, bottom = bottom, left = left))
                }
            }
        }
    }

    fun generateShuffledTray(cols: Int, rows: Int, seed: Int): List<Int> {
        val total = cols * rows
        val rng = Random(seed.toLong() * 31337L + cols * 19L + rows * 53L)
        val list = (0 until total).toMutableList()
        list.shuffle(rng)
        // Ensure tray isn't in sorted 0..total-1 order
        if (list.indices.all { list[it] == it } && list.size >= 2) {
            val tmp = list[0]
            list[0] = list[1]
            list[1] = tmp
        }
        return list
    }

    fun isSolved(slots: List<Int?>, cols: Int, rows: Int): Boolean {
        val total = cols * rows
        if (slots.size != total) return false
        for (i in 0 until total) {
            if (slots[i] != i) return false
        }
        return true
    }

    fun canPlacePiece(slots: List<Int?>, pieceId: Int, targetSlot: Int, cols: Int, rows: Int): Boolean {
        val total = cols * rows
        if (slots.size != total) return false
        if (targetSlot !in 0 until total || pieceId !in 0 until total) return false
        if (slots[targetSlot] != null) return false
        return pieceId == targetSlot
    }

    fun findBestHint(slots: List<Int?>, tray: List<Int>, cols: Int, rows: Int): JigsawHintResult? {
        val total = cols * rows
        if (slots.size != total || isSolved(slots, cols, rows)) return null
        // Prefer corner or edge piece still in tray for satisfying Classic Jigsaw play
        val prioritized = tray.firstOrNull { id ->
            val r = id / cols
            val c = id % cols
            slots[id] == null && ((r == 0 || r == rows - 1) && (c == 0 || c == cols - 1))
        } ?: tray.firstOrNull { id ->
            val r = id / cols
            val c = id % cols
            slots[id] == null && (r == 0 || r == rows - 1 || c == 0 || c == cols - 1)
        } ?: tray.firstOrNull { id -> slots[id] == null }
        return prioritized?.let { JigsawHintResult(pieceId = it, targetSlot = it) }
    }

    fun buildPiecePath(
        cellW: Float,
        cellH: Float,
        offsetX: Float,
        offsetY: Float,
        tabDepth: Float,
        shape: JigsawPieceShape
    ): Path {
        val x0 = offsetX
        val y0 = offsetY
        val x1 = offsetX + cellW
        val y1 = offsetY + cellH
        val path = Path()
        path.moveTo(x0, y0)

        // Top edge (x0 -> x1 at y0)
        when (shape.top) {
            JigsawEdge.FLAT -> path.lineTo(x1, y0)
            JigsawEdge.OUT -> addHorizontalTab(path, x0, x1, y0, -tabDepth)
            JigsawEdge.IN -> addHorizontalTab(path, x0, x1, y0, tabDepth)
        }

        // Right edge (y0 -> y1 at x1)
        when (shape.right) {
            JigsawEdge.FLAT -> path.lineTo(x1, y1)
            JigsawEdge.OUT -> addVerticalTab(path, y0, y1, x1, tabDepth)
            JigsawEdge.IN -> addVerticalTab(path, y0, y1, x1, -tabDepth)
        }

        // Bottom edge (x1 -> x0 at y1)
        when (shape.bottom) {
            JigsawEdge.FLAT -> path.lineTo(x0, y1)
            JigsawEdge.OUT -> addHorizontalTab(path, x1, x0, y1, tabDepth)
            JigsawEdge.IN -> addHorizontalTab(path, x1, x0, y1, -tabDepth)
        }

        // Left edge (y1 -> y0 at x0)
        when (shape.left) {
            JigsawEdge.FLAT -> path.lineTo(x0, y0)
            JigsawEdge.OUT -> addVerticalTab(path, y1, y0, x0, -tabDepth)
            JigsawEdge.IN -> addVerticalTab(path, y1, y0, x0, tabDepth)
        }

        path.close()
        return path
    }

    private fun addHorizontalTab(
        path: Path,
        startX: Float,
        endX: Float,
        y: Float,
        signedDepth: Float
    ) {
        val dx = endX - startX
        val neck1 = startX + dx * 0.36f
        val neck2 = startX + dx * 0.64f
        val midX = startX + dx * 0.50f
        val shoulderY = y + signedDepth * 0.16f
        val peakY = y + signedDepth

        path.lineTo(neck1, y)
        path.cubicTo(
            neck1 + dx * 0.04f, shoulderY,
            startX + dx * 0.30f, peakY,
            midX, peakY
        )
        path.cubicTo(
            startX + dx * 0.70f, peakY,
            neck2 - dx * 0.04f, shoulderY,
            neck2, y
        )
        path.lineTo(endX, y)
    }

    private fun addVerticalTab(
        path: Path,
        startY: Float,
        endY: Float,
        x: Float,
        signedDepth: Float
    ) {
        val dy = endY - startY
        val neck1 = startY + dy * 0.36f
        val neck2 = startY + dy * 0.64f
        val midY = startY + dy * 0.50f
        val shoulderX = x + signedDepth * 0.16f
        val peakX = x + signedDepth

        path.lineTo(x, neck1)
        path.cubicTo(
            shoulderX, neck1 + dy * 0.04f,
            peakX, startY + dy * 0.30f,
            peakX, midY
        )
        path.cubicTo(
            peakX, startY + dy * 0.70f,
            shoulderX, neck2 - dy * 0.04f,
            x, neck2
        )
        path.lineTo(x, endY)
    }

    suspend fun sliceBitmapToJigsaw(
        source: Bitmap,
        cols: Int,
        rows: Int,
        seed: Int,
        targetBoardPx: Int = 720
    ): JigsawPuzzleAssets = withContext(Dispatchers.Default) {
        val safeCols = cols.coerceIn(2, 8)
        val safeRows = rows.coerceIn(2, 8)
        val maxDim = targetBoardPx.coerceAtLeast(maxOf(safeCols, safeRows) * 56)
        val cellSize = min(maxDim / safeCols, maxDim / safeRows).coerceAtLeast(36)
        val boardW = cellSize * safeCols
        val boardH = cellSize * safeRows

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

        val normalized = Bitmap.createBitmap(boardW, boardH, Bitmap.Config.ARGB_8888)
        val boardCanvas = Canvas(normalized)
        val copyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        boardCanvas.drawBitmap(source, srcRect, Rect(0, 0, boardW, boardH), copyPaint)

        val previewBitmap = normalized.asImageBitmap()
        val topology = buildTopology(safeCols, safeRows, seed)
        val tabDepthPx = (cellSize * TAB_RATIO).toInt().coerceAtLeast(6)
        val pieceOutSize = cellSize + tabDepthPx * 2

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val srcInPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.025f).coerceIn(1.5f, 3.5f)
            color = android.graphics.Color.argb(145, 255, 255, 255)
        }

        val pieces = buildList(safeCols * safeRows) {
            for (r in 0 until safeRows) {
                for (c in 0 until safeCols) {
                    val pieceId = r * safeCols + c
                    val shape = topology[pieceId]
                    val outBmp = Bitmap.createBitmap(pieceOutSize, pieceOutSize, Bitmap.Config.ARGB_8888)
                    val pCanvas = Canvas(outBmp)

                    val path = buildPiecePath(
                        cellW = cellSize.toFloat(),
                        cellH = cellSize.toFloat(),
                        offsetX = tabDepthPx.toFloat(),
                        offsetY = tabDepthPx.toFloat(),
                        tabDepth = tabDepthPx.toFloat(),
                        shape = shape
                    )
                    pCanvas.drawPath(path, maskPaint)

                    val cellLeft = c * cellSize
                    val cellTop = r * cellSize
                    val srcLeft = (cellLeft - tabDepthPx).coerceAtLeast(0)
                    val srcTop = (cellTop - tabDepthPx).coerceAtLeast(0)
                    val srcRight = (cellLeft + cellSize + tabDepthPx).coerceAtMost(boardW)
                    val srcBottom = (cellTop + cellSize + tabDepthPx).coerceAtMost(boardH)

                    val dstLeft = tabDepthPx - (cellLeft - srcLeft)
                    val dstTop = tabDepthPx - (cellTop - srcTop)
                    val dstRight = dstLeft + (srcRight - srcLeft)
                    val dstBottom = dstTop + (srcBottom - srcTop)

                    pCanvas.drawBitmap(
                        normalized,
                        Rect(srcLeft, srcTop, srcRight, srcBottom),
                        Rect(dstLeft, dstTop, dstRight, dstBottom),
                        srcInPaint
                    )
                    pCanvas.drawPath(path, strokePaint)

                    add(
                        JigsawPieceVisual(
                            pieceId = pieceId,
                            shape = shape,
                            bitmap = outBmp.asImageBitmap()
                        )
                    )
                }
            }
        }
        JigsawPuzzleAssets(previewBitmap = previewBitmap, pieces = pieces, tabRatio = TAB_RATIO)
    }
}
