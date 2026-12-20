package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.puzzle.JigsawHintResult
import com.gopakpak.learn.puzzle.JigsawPuzzleAssets
import com.gopakpak.learn.puzzle.JigsawPuzzleEngine
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.theme.LocalGplColors

private val jigsawHintSaver = listSaver<JigsawHintResult?, Int>(
    save = { hint -> if (hint == null) emptyList() else listOf(hint.pieceId, hint.targetSlot) },
    restore = { list -> if (list.size == 2) JigsawHintResult(list[0], list[1]) else null }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JigsawPlayCard(
    cols: Int,
    rows: Int,
    slots: List<Int?>,
    tray: List<Int>,
    assets: JigsawPuzzleAssets?,
    showNumbers: Boolean,
    onToggleNumbers: () -> Unit,
    onShowPreview: () -> Unit,
    onReshuffle: () -> Unit,
    onPlaceResult: (pieceId: Int, slotIdx: Int, success: Boolean) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onEarnCoins: (Int, String) -> Unit,
    onPlaySfx: (GplSfx) -> Unit,
    onNotice: (String) -> Unit,
    solved: Boolean,
    sessionKey: Any = Unit,
    onHintActiveChanged: (Boolean) -> Unit = {},
    onHintActivated: () -> Unit = {},
    onHintUnavailable: () -> Unit = {},
    onInsufficientCoinsForHint: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    var selectedPieceId by rememberSaveable(sessionKey, cols, rows, tray.size) { mutableStateOf<Int?>(null) }
    var showGhostGuide by rememberSaveable { mutableStateOf(true) }
    var activeHint by rememberSaveable(
        sessionKey,
        slots,
        stateSaver = jigsawHintSaver
    ) { mutableStateOf<JigsawHintResult?>(null) }
    val validActiveHint = activeHint?.takeIf { hint ->
        hint.pieceId in tray && slots.getOrNull(hint.targetSlot) == null
    }
    LaunchedEffect(validActiveHint != null) {
        onHintActiveChanged(validActiveHint != null)
    }
    val hintGuard = remember(sessionKey) { CoinActionTransactionGuard() }
    val hintBusy by hintGuard.isInFlight.collectAsState()

    val latestSolved by rememberUpdatedState(solved)
    val latestSlots by rememberUpdatedState(slots)
    val latestTray by rememberUpdatedState(tray)

    // Keep selectedPieceId valid if tray shrinks
    val safeSelectedPieceId = selectedPieceId?.takeIf { it in tray }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.2.dp, gplColors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            JigsawPuzzleBoard(
                cols = cols,
                rows = rows,
                slots = slots,
                tray = tray,
                assets = assets,
                selectedPieceId = safeSelectedPieceId,
                hint = validActiveHint,
                showNumbers = showNumbers,
                showGhostGuide = showGhostGuide,
                onSelectPiece = { pieceId ->
                    if (hintBusy || solved) return@JigsawPuzzleBoard
                    onPlaySfx(GplSfx.TAP)
                    selectedPieceId = if (safeSelectedPieceId == pieceId) null else pieceId
                },
                onPlaceInSlot = { slotIdx ->
                    if (hintBusy || solved) return@JigsawPuzzleBoard
                    val piece = safeSelectedPieceId ?: return@JigsawPuzzleBoard
                    val ok = JigsawPuzzleEngine.canPlacePiece(slots, piece, slotIdx, cols, rows)
                    if (ok) {
                        selectedPieceId = null
                        activeHint = null
                    }
                    onPlaceResult(piece, slotIdx, ok)
                }
            )

            validActiveHint?.let { hint ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = gplColors.goldSoft,
                    border = BorderStroke(1.dp, gplColors.brandAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("jg_hint_banner")
                ) {
                    Text(
                        text = "💡 Pasangkan kepingan #${hint.pieceId + 1} ke kotak #${hint.targetSlot + 1}!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = gplColors.onGoldSoft,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = showNumbers,
                    onClick = onToggleNumbers,
                    label = { Text("Angka Bantu") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pz_toggle_numbers")
                )
                FilterChip(
                    selected = showGhostGuide,
                    onClick = { showGhostGuide = !showGhostGuide },
                    label = { Text("Bayangan") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("jg_toggle_ghost")
                )
                OutlinedButton(
                    onClick = onShowPreview,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pz_preview_btn")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Intip Asli")
                }
                OutlinedButton(
                    enabled = !hintBusy,
                    onClick = {
                        selectedPieceId = null
                        activeHint = null
                        onReshuffle()
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pz_reshuffle_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Acak Ulang")
                }
            }

            val scope = androidx.compose.runtime.rememberCoroutineScope()
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                enabled = assets != null && validActiveHint == null && !hintBusy && !solved && tray.isNotEmpty(),
                onClick = {
                    if (hintBusy || validActiveHint != null || solved) return@OutlinedButton
                    val found = JigsawPuzzleEngine.findBestHint(slots, tray, cols, rows)
                    if (found == null) {
                        onNotice("Semua kepingan sudah terpasang!")
                        onHintUnavailable()
                        return@OutlinedButton
                    }
                    hintGuard.launchExclusive(
                        scope = scope,
                        onFailure = {
                            onNotice("Transaksi koin gagal diproses.")
                        }
                    ) {
                        if (onSpendCoins(15, "Petunjuk Jigsaw")) {
                            val stillValid = !latestSolved &&
                                found.pieceId in latestTray &&
                                latestSlots.getOrNull(found.targetSlot) == null
                            if (stillValid) {
                                activeHint = found
                                selectedPieceId = found.pieceId
                                onPlaySfx(GplSfx.TAP)
                                onHintActivated()
                            } else {
                                onEarnCoins(15, "Pengembalian Hint Jigsaw")
                                onNotice("Papan berubah saat memproses petunjuk. Koin dikembalikan.")
                            }
                        } else {
                            onNotice("Koin tidak cukup (butuh 15 koin).")
                            onInsufficientCoinsForHint()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("pz_hint_btn")
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (validActiveHint != null) "Pasangan Sudah Disorot" else "Sorot Pasangan Cocok (15 Koin)")
            }
        }
    }
}
