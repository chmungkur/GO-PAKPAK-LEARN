package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopakpak.learn.puzzle.JigsawHintResult
import com.gopakpak.learn.puzzle.JigsawPuzzleAssets
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlin.math.roundToInt

@Composable
fun JigsawPuzzleBoard(
    cols: Int,
    rows: Int,
    slots: List<Int?>,
    tray: List<Int>,
    assets: JigsawPuzzleAssets?,
    selectedPieceId: Int?,
    hint: JigsawHintResult?,
    showNumbers: Boolean,
    showGhostGuide: Boolean,
    onSelectPiece: (Int) -> Unit,
    onPlaceInSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val aspect = (cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f)

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(16.dp))
                .background(gplColors.navy.copy(alpha = 0.08f))
                .border(1.2.dp, gplColors.border, RoundedCornerShape(16.dp))
                .testTag("jg_board")
        ) {
            if (assets == null || slots.size != cols * rows) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator(color = gplColors.gold, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Memotong kepingan jigsaw...",
                        style = MaterialTheme.typography.bodySmall,
                        color = gplColors.textSecondary
                    )
                }
            } else {
                val cellW = maxWidth / cols
                val cellH = maxHeight / rows
                val tabExtraW = cellW * assets.tabRatio
                val tabExtraH = cellH * assets.tabRatio

                if (showGhostGuide) {
                    Image(
                        bitmap = assets.previewBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.16f)
                    )
                }

                // Slot grid hit targets + empty slot outlines
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val slotIdx = r * cols + c
                        val placedId = slots[slotIdx]
                        val isHintTarget = hint?.targetSlot == slotIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset(x = cellW * c, y = cellH * r)
                                .size(cellW, cellH)
                                .border(
                                    width = if (isHintTarget) 2.5.dp else 0.75.dp,
                                    color = when {
                                        isHintTarget -> gplColors.brandAccent
                                        placedId != null -> Color.Transparent
                                        selectedPieceId != null -> gplColors.gold.copy(alpha = 0.72f)
                                        else -> gplColors.border.copy(alpha = 0.65f)
                                    }
                                )
                                .clickable(enabled = placedId == null && selectedPieceId != null) {
                                    onPlaceInSlot(slotIdx)
                                }
                                .semantics {
                                    contentDescription = if (placedId != null) {
                                        "Kotak jigsaw ${slotIdx + 1} terisi"
                                    } else {
                                        "Kotak jigsaw ${slotIdx + 1} kosong"
                                    }
                                }
                                .testTag("jg_slot_$slotIdx")
                        ) {
                            if (placedId == null && showNumbers) {
                                Text(
                                    text = "${slotIdx + 1}",
                                    fontSize = if (cols >= 6) 10.sp else 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isHintTarget) gplColors.brandAccent else gplColors.textSecondary.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // Render placed interlocking pieces overlapping tabs seamlessly
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val slotIdx = r * cols + c
                        val placedId = slots[slotIdx] ?: continue
                        val visual = assets.pieces.getOrNull(placedId) ?: continue
                        Image(
                            bitmap = visual.bitmap,
                            contentDescription = "Kepingan jigsaw ${placedId + 1} terpasang",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = ((cellW * c) - tabExtraW).toPx().roundToInt(),
                                        y = ((cellH * r) - tabExtraH).toPx().roundToInt()
                                    )
                                }
                                .size(cellW + tabExtraW * 2, cellH + tabExtraH * 2)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Selection instruction bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = gplColors.surfaceAlt,
            border = BorderStroke(1.dp, gplColors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = when {
                    tray.isEmpty() -> "Semua kepingan jigsaw telah terpasang!"
                    selectedPieceId != null -> "Kepingan #${selectedPieceId + 1} dipilih. Ketuk kotak tujuan pada papan."
                    else -> "Pilih 1 kepingan di baki bawah, lalu ketuk kotak pasangannya di papan."
                },
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        if (assets != null && tray.isNotEmpty()) {
            val trayListState = androidx.compose.foundation.lazy.rememberLazyListState()
            androidx.compose.runtime.LaunchedEffect(hint?.pieceId) {
                val targetId = hint?.pieceId ?: return@LaunchedEffect
                val idx = tray.indexOf(targetId)
                if (idx >= 0) {
                    trayListState.animateScrollToItem(idx)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Baki Kepingan (${tray.size} tersisa)",
                style = MaterialTheme.typography.labelMedium,
                color = gplColors.textSecondary
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(
                state = trayListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jg_tray")
            ) {
                items(items = tray, key = { it }) { pieceId ->
                    val visual = assets.pieces.getOrNull(pieceId)
                    val isSelected = selectedPieceId == pieceId
                    val isHinted = hint?.pieceId == pieceId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) gplColors.goldSoft else gplColors.surface,
                        border = BorderStroke(
                            width = if (isSelected || isHinted) 2.5.dp else 1.dp,
                            color = when {
                                isSelected -> gplColors.gold
                                isHinted -> gplColors.brandAccent
                                else -> gplColors.border
                            }
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPiece(pieceId) }
                            .testTag("jg_tray_piece_$pieceId")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        ) {
                            if (visual != null) {
                                Image(
                                    bitmap = visual.bitmap,
                                    contentDescription = "Pilih kepingan jigsaw ${pieceId + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (showNumbers || isHinted) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (isHinted) gplColors.brandAccent else gplColors.navy.copy(alpha = 0.82f),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Text(
                                        text = "${pieceId + 1}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHinted) Color.White else gplColors.gold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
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
