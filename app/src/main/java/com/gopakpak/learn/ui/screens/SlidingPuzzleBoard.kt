package com.gopakpak.learn.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopakpak.learn.puzzle.PuzzleHintResult
import com.gopakpak.learn.puzzle.PuzzleMoveDirection
import com.gopakpak.learn.puzzle.SlidingPuzzleEngine
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlin.math.abs

@Composable
fun SlidingPuzzleBoard(
    board: List<Int>,
    cols: Int,
    rows: Int,
    tiles: List<ImageBitmap>?,
    showNumbers: Boolean,
    hintedMove: PuzzleHintResult.Move?,
    onMoveTile: (tilePos: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val emptyIdx = board.indexOf(-1)
    val movableSet = remember(emptyIdx, cols, rows) {
        SlidingPuzzleEngine.adjacentIndices(emptyIdx, cols, rows).toSet()
    }
    val cellGap = if (cols >= 6 || rows >= 6) 2.dp else if (cols >= 4 || rows >= 4) 3.dp else 4.dp
    val cornerRadius = if (cols >= 6 || rows >= 6) 6.dp else if (cols >= 4 || rows >= 4) 8.dp else 10.dp
    val dragThresholdPx = with(LocalDensity.current) { 16.dp.toPx() }

    val pulseScale = if (hintedMove != null) {
        val pulseTransition = rememberInfiniteTransition(label = "hint_pulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.035f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hint_pulse_scale"
        )
        animated
    } else {
        1f
    }

    val aspect = (cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(16.dp))
            .background(gplColors.navy.copy(alpha = 0.08f))
            .padding(4.dp)
            .testTag("pz_board")
    ) {
        if (tiles == null || board.size != cols * rows) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                CircularProgressIndicator(
                    color = gplColors.gold,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Menyiapkan kepingan puzzle...",
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(cellGap),
                modifier = Modifier.fillMaxSize()
            ) {
                for (row in 0 until rows) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(cellGap),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (col in 0 until cols) {
                            val pos = row * cols + col
                            val tileId = board[pos]
                            val isMovable = pos in movableSet
                            val activeHint = hintedMove?.takeIf { it.tilePos == pos }
                            val isHinted = activeHint != null
                            val isCorrectSpot = tileId == pos

                            if (tileId < 0) {
                                Surface(
                                    shape = RoundedCornerShape(cornerRadius),
                                    color = if (hintedMove != null) {
                                        gplColors.brandAccent.copy(alpha = 0.12f)
                                    } else {
                                        gplColors.goldSoft.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (hintedMove != null) 1.5.dp else 1.dp,
                                        color = if (hintedMove != null) {
                                            gplColors.brandAccent.copy(alpha = 0.65f)
                                        } else {
                                            gplColors.gold.copy(alpha = 0.45f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .semantics {
                                            contentDescription = "Ruang kosong puzzle"
                                        }
                                        .testTag("pz_tile_$pos")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (hintedMove != null) "◎" else "•",
                                            color = if (hintedMove != null) gplColors.brandAccent else gplColors.onGoldSoft,
                                            style = if (cols >= 6) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge
                                        )
                                    }
                                }
                            } else {
                                val bmp = tiles.getOrNull(tileId)
                                val borderColor by animateColorAsState(
                                    targetValue = when {
                                        isHinted -> gplColors.brandAccent
                                        isMovable -> gplColors.gold
                                        isCorrectSpot -> gplColors.success.copy(alpha = 0.72f)
                                        else -> gplColors.border
                                    },
                                    animationSpec = tween(220),
                                    label = "tile_border_color"
                                )
                                val tileScale by animateFloatAsState(
                                    targetValue = when {
                                        isHinted -> pulseScale
                                        isCorrectSpot -> 1.0f
                                        else -> 0.992f
                                    },
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
                                    label = "tile_scale"
                                )

                                var dragTotalX by remember(pos, tileId) { mutableFloatStateOf(0f) }
                                var dragTotalY by remember(pos, tileId) { mutableFloatStateOf(0f) }
                                val expectedDir = remember(pos, emptyIdx, cols, rows, isMovable) {
                                    if (isMovable) SlidingPuzzleEngine.moveDirection(pos, emptyIdx, cols) else null
                                }
                                val activeHintLabel = activeHint?.direction?.labelId
                                val tileSemantics = remember(tileId, isMovable, expectedDir, activeHintLabel) {
                                    buildString {
                                        append("Kepingan ${tileId + 1}")
                                        if (isMovable && expectedDir != null) {
                                            append(", dapat digeser ${expectedDir.labelId.lowercase()}")
                                        }
                                        if (activeHintLabel != null) {
                                            append(", disorot: $activeHintLabel")
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(cornerRadius),
                                    border = BorderStroke(
                                        width = when {
                                            isHinted -> 3.dp
                                            isMovable -> 1.6.dp
                                            isCorrectSpot -> 1.4.dp
                                            else -> 0.8.dp
                                        },
                                        color = borderColor
                                    ),
                                    shadowElevation = if (isHinted) 4.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = tileScale
                                            scaleY = tileScale
                                        }
                                        .clip(RoundedCornerShape(cornerRadius))
                                        .semantics(mergeDescendants = false) {
                                            contentDescription = tileSemantics
                                        }
                                        .pointerInput(pos, emptyIdx, cols, rows, isMovable, dragThresholdPx) {
                                            if (!isMovable) return@pointerInput
                                            detectDragGestures(
                                                onDragStart = {
                                                    dragTotalX = 0f
                                                    dragTotalY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragTotalX += dragAmount.x
                                                    dragTotalY += dragAmount.y
                                                },
                                                onDragEnd = {
                                                    val threshold = dragThresholdPx
                                                    val swipeMatches = when (expectedDir) {
                                                        PuzzleMoveDirection.UP -> dragTotalY < -threshold && abs(dragTotalY) >= abs(dragTotalX)
                                                        PuzzleMoveDirection.DOWN -> dragTotalY > threshold && abs(dragTotalY) >= abs(dragTotalX)
                                                        PuzzleMoveDirection.LEFT -> dragTotalX < -threshold && abs(dragTotalX) >= abs(dragTotalY)
                                                        PuzzleMoveDirection.RIGHT -> dragTotalX > threshold && abs(dragTotalX) >= abs(dragTotalY)
                                                        null -> false
                                                    }
                                                    if (swipeMatches) {
                                                        onMoveTile(pos)
                                                    }
                                                }
                                            )
                                        }
                                        .clickable(enabled = isMovable) {
                                            onMoveTile(pos)
                                        }
                                        .testTag("pz_tile_$pos")
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(gplColors.tileContainer)
                                            )
                                        }

                                        if (activeHint != null) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(gplColors.brandAccent.copy(alpha = 0.24f))
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = gplColors.brandAccent,
                                                shadowElevation = 3.dp,
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .testTag("pz_hint_arrow")
                                            ) {
                                                Text(
                                                    text = activeHint.direction.arrow,
                                                    fontSize = if (cols >= 6) 16.sp else 22.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(
                                                        horizontal = if (cols >= 6) 5.dp else 9.dp,
                                                        vertical = if (cols >= 6) 2.dp else 4.dp
                                                    )
                                                )
                                            }
                                        }

                                        if (showNumbers || bmp == null) {
                                            val badgePadding = if (cols >= 6) 2.dp else if (cols >= 4) 4.dp else 6.dp
                                            val badgeFont = if (cols >= 6) 9.sp else if (cols >= 5) 10.sp else 12.sp
                                            Surface(
                                                shape = RoundedCornerShape(if (cols >= 6) 4.dp else 6.dp),
                                                color = gplColors.navy.copy(alpha = 0.80f),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(badgePadding)
                                            ) {
                                                Text(
                                                    text = "${tileId + 1}",
                                                    fontSize = badgeFont,
                                                    lineHeight = badgeFont,
                                                    fontWeight = FontWeight.Bold,
                                                    color = gplColors.gold,
                                                    modifier = Modifier.padding(
                                                        horizontal = if (cols >= 6) 4.dp else 6.dp,
                                                        vertical = if (cols >= 6) 1.dp else 2.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
