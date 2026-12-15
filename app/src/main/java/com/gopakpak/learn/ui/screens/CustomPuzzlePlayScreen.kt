package com.gopakpak.learn.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.JigsawPuzzleAssets
import com.gopakpak.learn.puzzle.JigsawPuzzleEngine
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleDifficultyPreset
import com.gopakpak.learn.puzzle.PuzzleHintResult
import com.gopakpak.learn.puzzle.PuzzleMoveDirection
import com.gopakpak.learn.puzzle.PuzzleShareHelper
import com.gopakpak.learn.puzzle.PuzzleShareSummary
import com.gopakpak.learn.puzzle.SlicedPuzzleAssets
import com.gopakpak.learn.puzzle.SlidingPuzzleEngine
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplRewardedCoinsButton
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.findActivity
import com.gopakpak.learn.ui.components.intListSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun PuzzleGambarSendiriScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit = { _, _ -> },
    onSpendCoins: suspend (Int, String) -> Boolean,
    onSavePhoto: (CustomPuzzlePhotoEntity) -> Unit = {},
    onRecordSession: suspend (
        photoId: String,
        photoTitle: String,
        mode: String,
        cols: Int,
        rows: Int,
        status: String,
        moves: Int,
        elapsedSeconds: Int,
        mistakes: Int
    ) -> Pair<Boolean, Boolean> = { _, _, _, _, _, _, _, _, _ -> false to false },
    onDeletePhoto: (String) -> Unit = {},
    onExitToBuiltIn: () -> Unit = {}
) {
    val gplColors = LocalGplColors.current
    val outerScope = rememberCoroutineScope()

    var activePhotoId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeModeName by rememberSaveable { mutableStateOf(PuzzlePlayMode.SLIDING.name) }
    var activeCols by rememberSaveable { mutableIntStateOf(3) }
    var activeRows by rememberSaveable { mutableIntStateOf(3) }
    var replaySeed by rememberSaveable { mutableIntStateOf(1) }
    var notice by remember { mutableStateOf<String?>(null) }

    val activePhoto = remember(uiState.customPuzzlePhotos, activePhotoId) {
        activePhotoId?.let { id -> uiState.customPuzzlePhotos.firstOrNull { it.photoId == id } }
    }
    val activeMode = remember(activeModeName) {
        runCatching { PuzzlePlayMode.valueOf(activeModeName) }.getOrDefault(PuzzlePlayMode.SLIDING)
    }

    // If active photo was deleted externally, exit arena safely
    LaunchedEffect(activePhotoId, uiState.customPuzzlePhotos) {
        if (activePhotoId != null && activePhoto == null) {
            activePhotoId = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activePhoto == null) {
            CustomPuzzleHubAndEditor(
                photos = uiState.customPuzzlePhotos,
                records = uiState.customPuzzleRecords,
                sessions = uiState.customPuzzleSessions,
                onPlaySfx = onPlaySfx,
                onSavePhoto = onSavePhoto,
                onDeletePhoto = onDeletePhoto,
                onStartPlay = { photo, mode, cols, rows ->
                    activePhotoId = photo.photoId
                    activeModeName = mode.name
                    activeCols = cols.coerceIn(2, 7)
                    activeRows = rows.coerceIn(2, 7)
                    replaySeed = Random.nextInt()
                },
                onNotice = { notice = it }
            )
        } else {
            CustomPuzzlePlayArena(
                photo = activePhoto,
                uiState = uiState,
                mode = activeMode,
                cols = activeCols,
                rows = activeRows,
                replaySeed = replaySeed,
                onPlaySfx = onPlaySfx,
                onEarnCoins = onEarnCoins,
                onSpendCoins = onSpendCoins,
                onRecordSession = onRecordSession,
                onChangeSize = { newCols, newRows ->
                    activeCols = newCols.coerceIn(2, 7)
                    activeRows = newRows.coerceIn(2, 7)
                    replaySeed = Random.nextInt()
                },
                onReshuffle = { replaySeed = Random.nextInt() },
                onBackToHub = { activePhotoId = null },
                onNotice = { notice = it },
                recordInOuterScope = { block ->
                    outerScope.launch(NonCancellable) { block() }
                }
            )
        }

        notice?.let { msg ->
            LaunchedEffect(msg) {
                delay(2400)
                notice = null
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gplColors.toastContainer,
                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomPuzzlePlayArena(
    photo: CustomPuzzlePhotoEntity,
    uiState: GplUiState,
    mode: PuzzlePlayMode,
    cols: Int,
    rows: Int,
    replaySeed: Int,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordSession: suspend (String, String, String, Int, Int, String, Int, Int, Int) -> Pair<Boolean, Boolean>,
    onChangeSize: (Int, Int) -> Unit,
    onReshuffle: () -> Unit,
    onBackToHub: () -> Unit,
    onNotice: (String) -> Unit,
    recordInOuterScope: (suspend () -> Unit) -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()

    val totalCells = cols * rows
    val shuffleSteps = (PuzzleDifficultyPreset.entries.firstOrNull { it.gridSize == maxOf(cols, rows) }?.shuffleMultiplier
        ?: (totalCells * 3))

    var slidingAssets by remember(photo.imagePath, cols, rows, mode) { mutableStateOf<SlicedPuzzleAssets?>(null) }
    var jigsawAssets by remember(photo.imagePath, cols, rows, replaySeed, mode) { mutableStateOf<JigsawPuzzleAssets?>(null) }
    var assetsFailed by remember(photo.imagePath, cols, rows, replaySeed, mode) { mutableStateOf(false) }

    LaunchedEffect(photo.imagePath, cols, rows, replaySeed, mode) {
        assetsFailed = false
        if (mode == PuzzlePlayMode.SLIDING) {
            jigsawAssets = null
            slidingAssets = null
            val loaded = PuzzleBitmapSlicer.loadLocalFilePuzzleAssets(
                filePath = photo.imagePath,
                cols = cols,
                rows = rows,
                targetBoardPx = if (maxOf(cols, rows) >= 6) 840 else 720
            )
            slidingAssets = loaded
            assetsFailed = loaded == null
        } else {
            slidingAssets = null
            jigsawAssets = null
            val loaded = PuzzleBitmapSlicer.loadLocalFileJigsawAssets(
                filePath = photo.imagePath,
                cols = cols,
                rows = rows,
                seed = replaySeed + cols * 31 + rows * 17,
                targetBoardPx = if (maxOf(cols, rows) >= 6) 840 else 720
            )
            jigsawAssets = loaded
            assetsFailed = loaded == null
        }
    }

    var slidingBoard by rememberSaveable(photo.photoId, replaySeed, cols, rows, stateSaver = intListSaver()) {
        mutableStateOf(
            SlidingPuzzleEngine.generateSolvablePuzzle(
                cols = cols,
                rows = rows,
                steps = shuffleSteps,
                seed = replaySeed + cols * 97 + rows * 31
            )
        )
    }
    var jigsawSlotValues by rememberSaveable(photo.photoId, replaySeed, cols, rows, stateSaver = intListSaver()) {
        mutableStateOf(List(totalCells) { -1 })
    }
    var jigsawTray by rememberSaveable(photo.photoId, replaySeed, cols, rows, stateSaver = intListSaver()) {
        mutableStateOf(JigsawPuzzleEngine.generateShuffledTray(cols, rows, replaySeed + 23))
    }
    var jigsawMistakes by rememberSaveable(photo.photoId, replaySeed, cols, rows) { mutableIntStateOf(0) }

    val initialBaselineMoves = remember(photo.photoId, replaySeed, cols, rows, mode) {
        if (mode == PuzzlePlayMode.SLIDING) {
            maxOf(shuffleSteps, (SlidingPuzzleEngine.manhattanDistance(slidingBoard, cols) * 1.35f).toInt())
        } else {
            totalCells
        }
    }

    var boardVersion by rememberSaveable(photo.photoId, replaySeed, cols, rows) { mutableIntStateOf(0) }
    var moves by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableIntStateOf(0) }
    var elapsedSeconds by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableIntStateOf(0) }
    var showNumbers by rememberSaveable { mutableStateOf(true) }
    var showPreview by rememberSaveable { mutableStateOf(false) }
    var showGridDialog by rememberSaveable { mutableStateOf(false) }

    var hintedTilePos by rememberSaveable(photo.photoId, replaySeed, cols, rows) { mutableStateOf<Int?>(null) }
    var hintedEmptyPos by rememberSaveable(photo.photoId, replaySeed, cols, rows) { mutableStateOf<Int?>(null) }
    var hintedDirName by rememberSaveable(photo.photoId, replaySeed, cols, rows) { mutableStateOf<String?>(null) }
    val hintGuard = remember(photo.photoId, replaySeed, cols, rows) { CoinActionTransactionGuard() }
    val hintSearching by hintGuard.isInFlight.collectAsState()

    val hintedMove: PuzzleHintResult.Move? = remember(hintedTilePos, hintedEmptyPos, hintedDirName, slidingBoard) {
        val tPos = hintedTilePos
        val ePos = hintedEmptyPos
        val dir = hintedDirName?.let { runCatching { PuzzleMoveDirection.valueOf(it) }.getOrNull() }
        if (tPos != null && ePos != null && dir != null &&
            SlidingPuzzleEngine.isLegalMove(slidingBoard, tPos, cols, rows) &&
            slidingBoard.indexOf(-1) == ePos
        ) {
            PuzzleHintResult.Move(tilePos = tPos, emptyPos = ePos, direction = dir)
        } else {
            null
        }
    }

    var solved by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableStateOf(false) }
    var resultRecorded by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableStateOf(false) }
    var isNewBestTime by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableStateOf(false) }
    var isNewBestMoves by rememberSaveable(photo.photoId, replaySeed, cols, rows, mode) { mutableStateOf(false) }
    var confettiTrigger by remember(photo.photoId, replaySeed, cols, rows, mode) { mutableIntStateOf(0) }
    var shareBusy by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME,
                Lifecycle.Event.ON_START -> isForeground = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val assetsReady = if (mode == PuzzlePlayMode.SLIDING) slidingAssets != null else jigsawAssets != null
    val isTimerRunning = !solved && assetsReady && isForeground && !showPreview && !showGridDialog
    LaunchedEffect(photo.photoId, replaySeed, cols, rows, mode, isTimerRunning) {
        while (isTimerRunning) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val jigsawSlots = remember(jigsawSlotValues) {
        jigsawSlotValues.map { if (it < 0) null else it }
    }
    val isCurrentSolved = if (mode == PuzzlePlayMode.SLIDING) {
        SlidingPuzzleEngine.isSolved(slidingBoard, cols, rows)
    } else {
        JigsawPuzzleEngine.isSolved(jigsawSlots, cols, rows)
    }

    fun exitSafely() {
        if (moves > 0 && !solved && !resultRecorded) {
            val m = moves
            val e = elapsedSeconds
            val mis = jigsawMistakes
            recordInOuterScope {
                onRecordSession(photo.photoId, photo.title, mode.name, cols, rows, "ABANDONED", m, e, mis)
            }
        }
        onBackToHub()
    }

    BackHandler(onBack = ::exitSafely)

    LaunchedEffect(isCurrentSolved, photo.photoId, replaySeed, cols, rows, mode) {
        if (isCurrentSolved) {
            if (!solved) solved = true
            hintedTilePos = null
            hintedEmptyPos = null
            hintedDirName = null
            if (!resultRecorded) {
                resultRecorded = true
                confettiTrigger++
                onPlaySfx(GplSfx.LEVEL_WIN)
                val (newTime, newMoves) = onRecordSession(
                    photo.photoId,
                    photo.title,
                    mode.name,
                    cols,
                    rows,
                    "COMPLETED",
                    moves,
                    elapsedSeconds,
                    jigsawMistakes
                )
                isNewBestTime = newTime
                isNewBestMoves = newMoves
                if (activity != null) {
                    delay(900)
                    GPLAdsManager.showInterstitialIfReady(activity)
                }
            }
        }
    }

    val progressFraction = if (mode == PuzzlePlayMode.SLIDING) {
        slidingBoard.withIndex().count { (i, v) -> v == i } / (totalCells - 1).coerceAtLeast(1).toFloat()
    } else {
        jigsawSlots.count { it != null } / totalCells.coerceAtLeast(1).toFloat()
    }

    val previewBmp = if (mode == PuzzlePlayMode.SLIDING) slidingAssets?.previewBitmap else jigsawAssets?.previewBitmap
    val currentRecord = remember(uiState.customPuzzleRecords, photo.photoId, mode, cols, rows) {
        uiState.customPuzzleRecords.firstOrNull {
            it.photoId == photo.photoId && it.mode == mode.name && it.cols == cols && it.rows == rows
        }
    }

    val arenaListState = rememberLazyListState()
    LaunchedEffect(photo.photoId, replaySeed, cols, rows, mode, solved) {
        arenaListState.scrollToItem(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (assetsFailed) {
            GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("Berkas Foto Tidak Ditemukan", style = MaterialTheme.typography.titleMedium, color = gplColors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Foto ini mungkin sudah dipindahkan atau rusak. Silakan pilih foto lain dari galeri atau kamera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onBackToHub, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("Kembali ke Koleksi")
                        }
                    }
                }
            }
            return@Box
        }

        LazyColumn(
            state = arenaListState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("cp_arena_list")
        ) {
            item {
                GplCenteredContainer {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = photo.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = gplColors.textPrimary
                            )
                            Text(
                                text = "${mode.label} ${cols}×${rows} • Langkah: $moves • Waktu: ${CustomPuzzleStorage.formatDuration(elapsedSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = ::exitSafely,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Koleksi")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    GplAnimatedProgressBar(progress = progressFraction)
                }
            }

            if (solved) {
                val maxDim = maxOf(cols, rows)
                val stars = if (mode == PuzzlePlayMode.SLIDING) {
                    when {
                        moves <= initialBaselineMoves + maxDim * 3 -> 3
                        moves <= initialBaselineMoves + maxDim * 10 -> 2
                        else -> 1
                    }
                } else {
                    when {
                        jigsawMistakes <= 1 -> 3
                        jigsawMistakes <= 4 -> 2
                        else -> 1
                    }
                }
                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.5.dp, gplColors.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cp_result_card")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                if (previewBmp != null) {
                                    Image(
                                        bitmap = previewBmp,
                                        contentDescription = photo.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(260.dp)
                                            .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Puzzle Foto Tersusun!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = gplColors.textPrimary
                                )
                                Spacer(Modifier.height(6.dp))
                                GplStarRatingRow(stars = stars, starSize = 30.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Waktu: ${CustomPuzzleStorage.formatDuration(elapsedSeconds)} • Langkah: $moves",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.brandAccent
                                )
                                if (isNewBestTime) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(shape = RoundedCornerShape(50), color = gplColors.success.copy(alpha = 0.14f)) {
                                        Text(
                                            text = "🏆 Rekor Waktu Terbaik Baru!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = gplColors.success,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (isNewBestMoves) {
                                    Spacer(Modifier.height(4.dp))
                                    Surface(shape = RoundedCornerShape(50), color = gplColors.goldSoft) {
                                        Text(
                                            text = "🏆 Rekor Langkah Terdikit Baru!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = gplColors.onGoldSoft,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                currentRecord?.let { rec ->
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Rekor ${cols}×${rows} (${mode.label}): Waktu ${rec.bestTimeSeconds?.let { CustomPuzzleStorage.formatDuration(it) } ?: "-"} • Langkah ${rec.bestMoves ?: "-"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    enabled = !shareBusy,
                                    onClick = {
                                        if (shareBusy) return@Button
                                        shareBusy = true
                                        scope.launch {
                                            try {
                                                val summary = PuzzleShareSummary(
                                                    photoTitle = photo.title,
                                                    imagePath = photo.imagePath,
                                                    modeLabel = mode.label,
                                                    gridLabel = "${cols}×${rows}",
                                                    elapsedSeconds = elapsedSeconds,
                                                    moves = moves,
                                                    stars = stars,
                                                    isNewBestTime = isNewBestTime,
                                                    isNewBestMoves = isNewBestMoves
                                                )
                                                val uri = PuzzleShareHelper.createShareCardImageUri(context, summary)
                                                if (uri == null) {
                                                    onNotice("Gagal menyiapkan kartu gambar untuk dibagikan.")
                                                    return@launch
                                                }
                                                val chooser = PuzzleShareHelper.buildShareChooserIntent(uri, summary)
                                                context.startActivity(chooser)
                                            } catch (_: ActivityNotFoundException) {
                                                onNotice("Tidak ada aplikasi berbagi yang tersedia di perangkat.")
                                            } catch (_: Exception) {
                                                onNotice("Tidak dapat membuka menu berbagi saat ini.")
                                            } finally {
                                                shareBusy = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gplColors.gold,
                                        contentColor = gplColors.navy
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("cp_share_btn")
                                ) {
                                    if (shareBusy) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = gplColors.navy, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bagikan Hasil")
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = onReshuffle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Main Lagi")
                                    }
                                    Button(
                                        onClick = onBackToHub,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Koleksi Foto")
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                GplRewardedCoinsButton(
                                    rewardSourceLabel = "Bonus Iklan Puzzle Foto",
                                    onCoinsEarned = onEarnCoins,
                                    onStatusMessage = onNotice
                                )
                            }
                        }
                    }
                }
            } else if (mode == PuzzlePlayMode.SLIDING) {
                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.2.dp, gplColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                SlidingPuzzleBoard(
                                    board = slidingBoard,
                                    cols = cols,
                                    rows = rows,
                                    tiles = slidingAssets?.tiles,
                                    showNumbers = showNumbers,
                                    hintedMove = hintedMove,
                                    onMoveTile = { tilePos ->
                                        val next = SlidingPuzzleEngine.applyMove(slidingBoard, tilePos, cols, rows)
                                        if (next != null) {
                                            slidingBoard = next
                                            boardVersion++
                                            moves++
                                            hintedTilePos = null
                                            hintedEmptyPos = null
                                            hintedDirName = null
                                            onPlaySfx(GplSfx.TAP)
                                        }
                                    }
                                )

                                if (hintedMove != null) {
                                    val tileNumber = slidingBoard[hintedMove.tilePos] + 1
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = gplColors.goldSoft,
                                        border = BorderStroke(1.dp, gplColors.brandAccent.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("pz_hint_banner")
                                    ) {
                                        Text(
                                            text = "💡 Petunjuk: Geser kepingan #$tileNumber (${hintedMove.direction.arrow} ${hintedMove.direction.labelId})",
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
                                        onClick = { showNumbers = !showNumbers },
                                        label = { Text("Angka Bantu") },
                                        leadingIcon = { Icon(Icons.Rounded.Numbers, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                    OutlinedButton(
                                        onClick = { showPreview = true },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Intip Asli")
                                    }
                                    OutlinedButton(
                                        onClick = { showGridDialog = true },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${cols}×${rows}")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (moves > 0 && !solved) {
                                                val m = moves
                                                val e = elapsedSeconds
                                                recordInOuterScope {
                                                    onRecordSession(photo.photoId, photo.title, mode.name, cols, rows, "RESTARTED", m, e, 0)
                                                }
                                            }
                                            onPlaySfx(GplSfx.TAP)
                                            onReshuffle()
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Acak Ulang")
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                val latestSolved by rememberUpdatedState(solved)
                                val latestCols by rememberUpdatedState(cols)
                                val latestRows by rememberUpdatedState(rows)
                                val latestSeed by rememberUpdatedState(replaySeed)
                                val latestPhotoId by rememberUpdatedState(photo.photoId)
                                OutlinedButton(
                                    enabled = slidingAssets != null && hintedMove == null && !hintSearching && !solved,
                                    onClick = {
                                        if (slidingAssets == null || hintSearching || hintedMove != null) return@OutlinedButton
                                        val snapPhotoId = photo.photoId
                                        val snapCols = cols
                                        val snapRows = rows
                                        val snapSeed = replaySeed
                                        val snapBoard = slidingBoard
                                        val snapVer = boardVersion
                                        hintGuard.launchExclusive(
                                            scope = scope,
                                            onFailure = {
                                                onNotice("Transaksi koin gagal diproses.")
                                            }
                                        ) {
                                            val result = withContext(Dispatchers.Default) {
                                                SlidingPuzzleEngine.solveBestNextMove(snapBoard, snapCols, snapRows)
                                            }
                                            fun boardStillMatches(): Boolean = !latestSolved &&
                                                latestPhotoId == snapPhotoId &&
                                                latestSeed == snapSeed &&
                                                latestCols == snapCols &&
                                                latestRows == snapRows &&
                                                boardVersion == snapVer &&
                                                slidingBoard == snapBoard
                                            if (!boardStillMatches()) {
                                                onNotice("Papan berubah saat mencari langkah. Koin tidak dipotong.")
                                                return@launchExclusive
                                            }
                                            when (result) {
                                                is PuzzleHintResult.Move -> {
                                                    if (onSpendCoins(15, "Petunjuk Puzzle Foto")) {
                                                        if (boardStillMatches()) {
                                                            hintedTilePos = result.tilePos
                                                            hintedEmptyPos = result.emptyPos
                                                            hintedDirName = result.direction.name
                                                            onPlaySfx(GplSfx.TAP)
                                                        } else {
                                                            onEarnCoins(15, "Pengembalian Hint Puzzle Foto")
                                                            onNotice("Papan berubah saat memproses petunjuk. Koin dikembalikan.")
                                                        }
                                                    } else {
                                                        onNotice("Koin tidak cukup (butuh 15 koin).")
                                                    }
                                                }
                                                else -> onNotice("Petunjuk tidak tersedia saat ini (koin tidak dipotong).")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pz_hint_btn")
                                ) {
                                    if (hintSearching) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = gplColors.brandAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Mencari Langkah Terbaik...")
                                    } else {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (hintedMove != null) "Langkah Sudah Disorot" else "Sorot Langkah Terbaik (15 Koin)")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                GplRewardedCoinsButton(
                                    rewardSourceLabel = "Bonus Iklan Puzzle Foto",
                                    onCoinsEarned = onEarnCoins,
                                    onStatusMessage = onNotice
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    GplCenteredContainer {
                        JigsawPlayCard(
                            cols = cols,
                            rows = rows,
                            slots = jigsawSlots,
                            tray = jigsawTray,
                            assets = jigsawAssets,
                            showNumbers = showNumbers,
                            onToggleNumbers = { showNumbers = !showNumbers },
                            onShowPreview = { showPreview = true },
                            onReshuffle = {
                                if (moves > 0 && !solved) {
                                    val m = moves
                                    val e = elapsedSeconds
                                    val mis = jigsawMistakes
                                    recordInOuterScope {
                                        onRecordSession(photo.photoId, photo.title, mode.name, cols, rows, "RESTARTED", m, e, mis)
                                    }
                                }
                                onPlaySfx(GplSfx.TAP)
                                onReshuffle()
                            },
                            onPlaceResult = { pieceId, slotIdx, ok ->
                                moves++
                                if (ok) {
                                    val next = jigsawSlotValues.toMutableList()
                                    next[slotIdx] = pieceId
                                    jigsawSlotValues = next
                                    jigsawTray = jigsawTray.filterNot { it == pieceId }
                                    onPlaySfx(GplSfx.CORRECT)
                                } else {
                                    jigsawMistakes++
                                    onPlaySfx(GplSfx.WRONG)
                                    onNotice("Kepingan #${pieceId + 1} belum cocok di kotak #${slotIdx + 1}.")
                                }
                            },
                            onSpendCoins = onSpendCoins,
                            onEarnCoins = onEarnCoins,
                            onPlaySfx = onPlaySfx,
                            onNotice = onNotice,
                            solved = solved,
                            rewardSourceLabel = "Bonus Iklan Puzzle Foto",
                            sessionKey = photo.photoId to replaySeed
                        )
                    }
                }
            }
        }

        GplConfettiBurstOverlay(triggerKey = confettiTrigger)

        if (showPreview && previewBmp != null) {
            AlertDialog(
                onDismissRequest = { showPreview = false },
                containerColor = gplColors.surface,
                title = { Text("🖼️ Foto Asli: ${photo.title}", color = gplColors.textPrimary) },
                text = {
                    Image(
                        bitmap = previewBmp,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                            .clip(RoundedCornerShape(14.dp))
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { showPreview = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Tutup") }
                }
            )
        }

        if (showGridDialog) {
            AlertDialog(
                onDismissRequest = { showGridDialog = false },
                containerColor = gplColors.surface,
                title = { Text("Ubah Ukuran Papan", color = gplColors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PuzzleDifficultyPreset.entries.forEach { preset ->
                            val selected = preset.gridSize == cols && preset.gridSize == rows
                            OutlinedButton(
                                onClick = {
                                    showGridDialog = false
                                    onChangeSize(preset.gridSize, preset.gridSize)
                                },
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) gplColors.gold else gplColors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (selected) "✓ ${preset.label}" else preset.label, color = gplColors.textPrimary)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showGridDialog = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Batal") }
                }
            )
        }
    }
}
