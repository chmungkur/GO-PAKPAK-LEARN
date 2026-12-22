package com.gopakpak.learn.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache

/**
 * Loads and downsamples a raster drawable off the main thread using [PuzzleBitmapSlicer.loadDrawableStageImage]
 * (with `inScaled = false` and `inSampleSize`) and caches it in [PuzzleThumbnailCache].
 * Prevents synchronous UI-thread JPEG decoding and avoids high-DPI upscaling OOM spikes on low-RAM devices.
 */
@Composable
fun AsyncSampledDrawableImage(
    @DrawableRes imageRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    maxTargetPx: Int = 800
) {
    val resources = LocalResources.current
    val safeMax = maxTargetPx.coerceIn(256, 1280)
    val cacheKey = "stage:$imageRes:$safeMax"
    val bitmap: ImageBitmap? by produceState(
        initialValue = PuzzleThumbnailCache.get(cacheKey),
        key1 = imageRes,
        key2 = safeMax
    ) {
        if (value == null) {
            value = PuzzleBitmapSlicer.loadDrawableStageImage(
                resources = resources,
                imageRes = imageRes,
                maxTargetPx = safeMax
            )
        }
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.semantics {
                this.contentDescription = contentDescription
            }
        )
    }
}
