package com.gopakpak.learn.puzzle

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PuzzleShareSummary(
    val photoTitle: String,
    val imagePath: String,
    val modeLabel: String,
    val gridLabel: String,
    val elapsedSeconds: Int,
    val moves: Int,
    val stars: Int,
    val isNewBestTime: Boolean,
    val isNewBestMoves: Boolean
)

object PuzzleShareHelper {

    private const val SHARES_CACHE_DIR = "custom_puzzle_shares"

    suspend fun createShareCardImageUri(
        context: Context,
        summary: PuzzleShareSummary
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = File(context.cacheDir, SHARES_CACHE_DIR).apply { mkdirs() }
            // Keep only recent share files cleanly
            val cutoff = System.currentTimeMillis() - 3600L * 1000L
            cacheDir.listFiles()?.forEach { old ->
                if (old.isFile && old.lastModified() < cutoff) old.delete()
            }

            val outFile = File(cacheDir, "gpl_puzzle_share_${System.currentTimeMillis()}.png")
            val cardBitmap = renderShareCardBitmap(summary)
            try {
                FileOutputStream(outFile).use { out ->
                    cardBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            } finally {
                cardBitmap.recycle()
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }.getOrNull()
    }

    internal fun renderShareCardBitmap(summary: PuzzleShareSummary): Bitmap {
        val width = 1080
        val height = 1320
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)

        val navy = Color.rgb(10, 27, 61)
        val cream = Color.rgb(248, 246, 237)
        val gold = Color.rgb(205, 164, 76)
        val success = Color.rgb(16, 185, 129)
        val textMuted = Color.rgb(75, 85, 99)

        canvas.drawColor(cream)

        // Header strip
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navy }
        canvas.drawRect(0f, 0f, width.toFloat(), 170f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("GO PAKPAK LEARN", 60f, 76f, brandPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
        }
        canvas.drawText("Puzzle Gambar Sendiri • Selesai!", 60f, 126f, subPaint)

        // Completed photo frame
        val frameRect = RectF(90f, 210f, 990f, 910f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        val sourceBmp = runCatching { decodeBoundedBitmap(summary.imagePath, reqSizePx = 900) }.getOrNull()
        if (sourceBmp != null) {
            try {
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                val side = minOf(sourceBmp.width, sourceBmp.height)
                val sx = (sourceBmp.width - side) / 2
                val sy = (sourceBmp.height - side) / 2
                canvas.drawBitmap(
                    sourceBmp,
                    Rect(sx, sy, sx + side, sy + side),
                    frameRect,
                    imgPaint
                )
            } finally {
                sourceBmp.recycle()
            }
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 224, 210) }
            canvas.drawRoundRect(frameRect, 28f, 28f, fallbackPaint)
        }
        canvas.drawRect(frameRect, borderPaint)

        // Title & details
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(summary.photoTitle.take(30), 60f, 985f, titlePaint)

        val starText = "★".repeat(summary.stars.coerceIn(1, 3)) + "☆".repeat(3 - summary.stars.coerceIn(1, 3))
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            textSize = 46f
        }
        canvas.drawText(starText, 60f, 1045f, starPaint)

        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 34f
        }
        canvas.drawText(
            "${summary.modeLabel} • Ukuran ${summary.gridLabel}",
            60f,
            1105f,
            infoPaint
        )

        val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val formattedTime = CustomPuzzleStorage.formatDuration(summary.elapsedSeconds)
        canvas.drawText(
            "Waktu: $formattedTime   •   Langkah: ${summary.moves}",
            60f,
            1165f,
            metricPaint
        )

        val badgeParts = buildList {
            if (summary.isNewBestTime) add("Rekor Waktu Terbaik")
            if (summary.isNewBestMoves) add("Rekor Langkah Terdikit")
        }
        if (badgeParts.isNotEmpty()) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = success
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("🏆 ${badgeParts.joinToString(" • ")}", 60f, 1225f, badgePaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 24f
        }
        canvas.drawText("Disusun offline di aplikasi GO PAKPAK LEARN", 60f, 1280f, footerPaint)

        return bitmap
    }

    internal const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.gopakpak.learn"

    internal fun buildShareCaption(summary: PuzzleShareSummary): String = buildString {
        append("Saya baru menyelesaikan Puzzle \"${summary.photoTitle}\" ")
        append("(${summary.modeLabel} ${summary.gridLabel}) ")
        append("dalam ${CustomPuzzleStorage.formatDuration(summary.elapsedSeconds)} ")
        append("dengan ${summary.moves} langkah di GO PAKPAK LEARN!\n\n")
        append("Mainkan sendiri dan rasakan sensasinya! Download sekarang di Play Store:\n")
        append(PLAY_STORE_URL)
    }

    fun buildShareChooserIntent(uri: Uri, summary: PuzzleShareSummary): Intent {
        val shareText = buildShareCaption(summary)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Bagikan Hasil Puzzle")
    }

    internal fun decodeBoundedBitmap(path: String, reqSizePx: Int = 900): Bitmap? {
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        val safeReq = reqSizePx.coerceIn(128, 1200)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawMin = minOf(bounds.outWidth, bounds.outHeight)
        if (rawMin <= 0) return null
        var sampleSize = 1
        while (rawMin / (sampleSize * 2) >= safeReq) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }
}
