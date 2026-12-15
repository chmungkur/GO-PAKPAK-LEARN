package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.R
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.puzzle.JigsawPuzzleAssets
import com.gopakpak.learn.puzzle.JigsawPuzzleEngine
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleDifficultyPreset
import com.gopakpak.learn.puzzle.PuzzleHintResult
import com.gopakpak.learn.puzzle.PuzzleMoveDirection
import com.gopakpak.learn.puzzle.SlicedPuzzleAssets
import com.gopakpak.learn.puzzle.SlidingPuzzleEngine
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplGameProgressSummaryPill
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplRewardedCoinsButton
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.findActivity
import com.gopakpak.learn.ui.components.intListSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class PuzzlePlayMode(val label: String) {
    SLIDING("Sliding Puzzle"),
    JIGSAW("Jigsaw Klasik")
}

internal data class PuzzleStage(
    val level: Int,
    val title: String,
    @param:DrawableRes val imageRes: Int,
    val shuffleSteps: Int,
    val cultureNote: String
)

internal val puzzleStages: List<PuzzleStage> = listOf(
    PuzzleStage(
        level = 1,
        title = "Sopo Mbelin",
        imageRes = R.drawable.img_budaya_sopo_mbelin,
        shuffleSteps = 8,
        cultureNote = "Rumah adat Sopo Mbelin berdiri di atas tiang Binangun dan dihiasi ornamen Gerga sebagai pusat runggu masyarakat Pakpak."
    ),
    PuzzleStage(
        level = 2,
        title = "Busana Adat Pakpak",
        imageRes = R.drawable.img_budaya_busana_pakpak,
        shuffleSteps = 10,
        cultureNote = "Merapi-api, kain tenun Oles, Saong, dan kalung Borgot merupakan lambang kehormatan dalam upacara Kerja Baik."
    ),
    PuzzleStage(
        level = 3,
        title = "Kuliner Pelleng",
        imageRes = R.drawable.img_budaya_pelleng,
        shuffleSteps = 12,
        cultureNote = "Pelleng adalah hidangan nasi kuning rempah khas Pakpak yang disajikan sebagai bentuk doa dan penyemangat hidup."
    ),
    PuzzleStage(
        level = 4,
        title = "Kalondang & Gung",
        imageRes = R.drawable.img_budaya_kalondang,
        shuffleSteps = 14,
        cultureNote = "Kalondang dan Gung adalah seperangkat alat musik tradisional pengiring tarian adat Tatak Mamuro dan Tatak Moccak."
    ),
    PuzzleStage(
        level = 5,
        title = "Arca Batu Mejan",
        imageRes = R.drawable.img_budaya_mejan,
        shuffleSteps = 16,
        cultureNote = "Mejan merupakan peninggalan megalitik pahatan batu Pakpak yang menjadi saksi sejarah peradaban leluhur di tanah Pakpak."
    ),
    PuzzleStage(
        level = 6,
        title = "Gerga Beraspati",
        imageRes = R.drawable.img_budaya_gerga_beraspati,
        shuffleSteps = 18,
        cultureNote = "Gerga Beraspati merupakan salah satu ornamen budaya Pakpak."
    ),
    PuzzleStage(
        level = 7,
        title = "Gung Pakpak",
        imageRes = R.drawable.img_budaya_gung,
        shuffleSteps = 20,
        cultureNote = "Gung merupakan alat musik tradisional yang digunakan dalam kesenian Pakpak."
    ),
    PuzzleStage(
        level = 8,
        title = "Oles Pakpak",
        imageRes = R.drawable.img_budaya_oles,
        shuffleSteps = 22,
        cultureNote = "Oles merupakan kain tradisional yang memiliki nilai budaya bagi masyarakat Pakpak."
    ),
    PuzzleStage(
        level = 9,
        title = "Borgot Pakpak",
        imageRes = R.drawable.img_budaya_borgot,
        shuffleSteps = 24,
        cultureNote = "Borgot merupakan bagian dari perhiasan tradisional Pakpak."
    ),
    PuzzleStage(
        level = 10,
        title = "Runggu Pakpak",
        imageRes = R.drawable.img_budaya_runggu,
        shuffleSteps = 26,
        cultureNote = "Runggu merupakan bagian dari tradisi musyawarah dalam kehidupan masyarakat Pakpak."
    )
)

private fun effectiveShuffleSteps(stage: PuzzleStage, cols: Int, rows: Int): Int {
    if (cols == 3 && rows == 3) return stage.shuffleSteps
    val maxDim = maxOf(cols, rows)
    val presetSteps = PuzzleDifficultyPreset.entries.firstOrNull { it.gridSize == maxDim }?.shuffleMultiplier
        ?: (cols * rows * 3)
    return presetSteps + (stage.level - 1) * 4
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PuzzleGambarScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit = { _, _ -> },
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, correctCount: Int, mistakes: Int, passed: Boolean) -> Unit,
    onExitToHub: () -> Unit,
    onOpenCustomPhotoPuzzle: () -> Unit = {}
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()

    val gameSummary = uiState.gameSummaries["puzzle_gambar"]
    val unlockedLevel = (gameSummary?.unlockedLevel ?: 1).coerceIn(1, puzzleStages.size)
    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedModeName by rememberSaveable { mutableStateOf(PuzzlePlayMode.SLIDING.name) }
    val selectedMode = remember(selectedModeName) {
        runCatching { PuzzlePlayMode.valueOf(selectedModeName) }.getOrDefault(PuzzlePlayMode.SLIDING)
    }
    var selectedCols by rememberSaveable { mutableIntStateOf(3) }
    var selectedRows by rememberSaveable { mutableIntStateOf(3) }
    var showCustomDimDialog by rememberSaveable { mutableStateOf(false) }
    var replaySeed by rememberSaveable { mutableIntStateOf(1) }
    var notice by remember { mutableStateOf<String?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeLevel == null) {
            BackHandler(enabled = showCustomDimDialog) {
                showCustomDimDialog = false
            }
            val listResources = LocalResources.current
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pz_level_list")
            ) {
                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("🧩 Puzzle Gambar Pakpak", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (selectedMode == PuzzlePlayMode.SLIDING) {
                                        "Geser kepingan gambar hingga membentuk karya warisan budaya Pakpak secara utuh!"
                                    } else {
                                        "Mode Jigsaw Klasik: pasangkan kepingan saling mengunci tanpa ruang kosong!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                                Spacer(Modifier.height(10.dp))
                                GplGameProgressSummaryPill(
                                    unlockedLevel = unlockedLevel,
                                    maxLevel = puzzleStages.size,
                                    bestScore = gameSummary?.bestScore ?: 0
                                )

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Mode Permainan:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PuzzlePlayMode.entries.forEach { mode ->
                                        val isModeSelected = selectedMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isModeSelected) gplColors.gold else Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isModeSelected) gplColors.gold else Color.White.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    onPlaySfx(GplSfx.TAP)
                                                    selectedModeName = mode.name
                                                }
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag(if (mode == PuzzlePlayMode.SLIDING) "pz_mode_sliding" else "pz_mode_jigsaw")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isModeSelected) gplColors.navy else Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Ukuran Papan (${selectedCols}×${selectedRows}):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PuzzleDifficultyPreset.entries.forEach { preset ->
                                        val isSelected = selectedCols == preset.gridSize && selectedRows == preset.gridSize
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) gplColors.gold else Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) gplColors.gold else Color.White.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    onPlaySfx(GplSfx.TAP)
                                                    selectedCols = preset.gridSize
                                                    selectedRows = preset.gridSize
                                                }
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("pz_grid_${preset.gridSize}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "${preset.gridSize}×${preset.gridSize}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) gplColors.navy else Color.White
                                                )
                                            }
                                        }
                                    }
                                    val isCustom = selectedCols != selectedRows
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isCustom) gplColors.gold else Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCustom) gplColors.gold else Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                onPlaySfx(GplSfx.TAP)
                                                showCustomDimDialog = true
                                            }
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("pz_grid_custom")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = if (isCustom) gplColors.navy else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isCustom) "Kustom ${selectedCols}×${selectedRows}" else "Kustom",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCustom) gplColors.navy else Color.White
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onPlaySfx(GplSfx.TAP)
                                        onOpenCustomPhotoPuzzle()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gplColors.gold,
                                        contentColor = gplColors.navy
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pz_open_custom_btn")
                                ) {
                                    Text(
                                        text = "📷 Puzzle Gambar Sendiri (${uiState.customPuzzlePhotos.size} Foto)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                items(puzzleStages.size, key = { puzzleStages[it].level }) { idx ->
                    val stage = puzzleStages[idx]
                    val unlocked = stage.level <= unlockedLevel
                    val completedKey = GplRepository.bonusGameLevelKey("puzzle_gambar", stage.level)
                    val completed = (completedKey in uiState.completedContentKeys) || (stage.level < unlockedLevel)
                    val stageSteps = effectiveShuffleSteps(stage, selectedCols, selectedRows)
                    val totalPieces = if (selectedMode == PuzzlePlayMode.SLIDING) {
                        selectedCols * selectedRows - 1
                    } else {
                        selectedCols * selectedRows
                    }
                    val thumbBitmap by produceState<ImageBitmap?>(initialValue = null, stage.imageRes) {
                        value = PuzzleBitmapSlicer.loadDrawableThumbnail(
                            resources = listResources,
                            imageRes = stage.imageRes,
                            targetPx = 192
                        )
                    }
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (unlocked) gplColors.surface else gplColors.surfaceAlt
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                when {
                                    completed -> gplColors.success
                                    unlocked -> gplColors.gold
                                    else -> gplColors.border
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = unlocked) {
                                    onPlaySfx(GplSfx.TAP)
                                    replaySeed = Random.nextInt()
                                    activeLevel = stage.level
                                }
                                .testTag("pz_level_${stage.level}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap!!,
                                        contentDescription = stage.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(gplColors.navy.copy(alpha = 0.12f))
                                            .semantics { contentDescription = stage.title }
                                    ) {
                                        Text("🧩", style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (completed) "Tahap ${stage.level}: ${stage.title} ✓" else "Tahap ${stage.level}: ${stage.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (completed) gplColors.success else gplColors.textPrimary
                                    )
                                    Text(
                                        text = if (selectedMode == PuzzlePlayMode.SLIDING) {
                                            "Sliding ${selectedCols}×${selectedRows} ($totalPieces keping) • $stageSteps acakan"
                                        } else {
                                            "Jigsaw ${selectedCols}×${selectedRows} ($totalPieces keping utuh)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.textSecondary
                                    )
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            replaySeed = Random.nextInt()
                                            activeLevel = stage.level
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(if (completed) "Ulangi" else "Susun")
                                    }
                                } else {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Tahap ${stage.level} terkunci", tint = gplColors.textSecondary)
                                }
                            }
                        }
                    }
                }

                item {
                    GplCenteredContainer {
                        GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.GAME)
                    }
                }

                item {
                    GplCenteredContainer {
                        GameDevelopmentNote()
                    }
                }
            }
        } else {
            val stage = puzzleStages.first { it.level == activeLevel }
            val cols = selectedCols.coerceIn(3, 7)
            val rows = selectedRows.coerceIn(3, 7)
            val totalCells = cols * rows
            val stageShuffleSteps = effectiveShuffleSteps(stage, cols, rows)

            // Sliding assets & state
            var slicedAssets by remember(stage.imageRes, cols, rows, selectedMode) {
                mutableStateOf<SlicedPuzzleAssets?>(null)
            }
            // Jigsaw assets & state (strictly separated)
            var jigsawAssets by remember(stage.imageRes, cols, rows, replaySeed, selectedMode) {
                mutableStateOf<JigsawPuzzleAssets?>(null)
            }

            val resources = LocalResources.current
            LaunchedEffect(stage.imageRes, cols, rows, replaySeed, selectedMode) {
                if (selectedMode == PuzzlePlayMode.SLIDING) {
                    jigsawAssets = null
                    slicedAssets = null
                    slicedAssets = PuzzleBitmapSlicer.loadDrawablePuzzleAssets(
                        resources = resources,
                        imageRes = stage.imageRes,
                        cols = cols,
                        rows = rows,
                        targetBoardPx = if (maxOf(cols, rows) >= 6) 840 else 720
                    )
                } else {
                    slicedAssets = null
                    jigsawAssets = null
                    jigsawAssets = PuzzleBitmapSlicer.loadDrawableJigsawAssets(
                        resources = resources,
                        imageRes = stage.imageRes,
                        cols = cols,
                        rows = rows,
                        seed = replaySeed + stage.level * 17,
                        targetBoardPx = if (maxOf(cols, rows) >= 6) 840 else 720
                    )
                }
            }

            var slidingBoard by rememberSaveable(stage.level, replaySeed, cols, rows, stateSaver = intListSaver()) {
                mutableStateOf(
                    SlidingPuzzleEngine.generateSolvablePuzzle(
                        cols = cols,
                        rows = rows,
                        steps = stageShuffleSteps,
                        seed = replaySeed + stage.level * 13 + cols * 97 + rows * 31
                    )
                )
            }
            var jigsawSlotValues by rememberSaveable(stage.level, replaySeed, cols, rows, stateSaver = intListSaver()) {
                mutableStateOf(List(totalCells) { -1 })
            }
            var jigsawTray by rememberSaveable(stage.level, replaySeed, cols, rows, stateSaver = intListSaver()) {
                mutableStateOf(JigsawPuzzleEngine.generateShuffledTray(cols, rows, replaySeed + stage.level * 23))
            }
            var jigsawMistakes by rememberSaveable(stage.level, replaySeed, cols, rows) { mutableIntStateOf(0) }

            val initialBaselineMoves = remember(stage.level, replaySeed, cols, rows, selectedMode) {
                if (selectedMode == PuzzlePlayMode.SLIDING) {
                    val initManhattan = SlidingPuzzleEngine.manhattanDistance(slidingBoard, cols)
                    maxOf(stageShuffleSteps, (initManhattan * 1.35f).toInt())
                } else {
                    totalCells
                }
            }

            var boardVersion by rememberSaveable(stage.level, replaySeed, cols, rows) { mutableIntStateOf(0) }
            var moves by rememberSaveable(stage.level, replaySeed, cols, rows, selectedMode) { mutableIntStateOf(0) }
            var elapsedSeconds by rememberSaveable(stage.level, replaySeed, cols, rows, selectedMode) { mutableIntStateOf(0) }
            var showNumbers by rememberSaveable { mutableStateOf(true) }
            var showPreview by rememberSaveable { mutableStateOf(false) }
            var showGridDialog by rememberSaveable { mutableStateOf(false) }

            var hintedTilePos by rememberSaveable(stage.level, replaySeed, cols, rows) { mutableStateOf<Int?>(null) }
            var hintedEmptyPos by rememberSaveable(stage.level, replaySeed, cols, rows) { mutableStateOf<Int?>(null) }
            var hintedDirName by rememberSaveable(stage.level, replaySeed, cols, rows) { mutableStateOf<String?>(null) }
            val hintGuard = remember(stage.level, replaySeed, cols, rows) { CoinActionTransactionGuard() }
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

            var solved by rememberSaveable(stage.level, replaySeed, cols, rows, selectedMode) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(stage.level, replaySeed, cols, rows, selectedMode) { mutableStateOf(false) }
            var confettiTrigger by remember(stage.level, replaySeed, cols, rows, selectedMode) { mutableIntStateOf(0) }
            var showExitConfirm by rememberSaveable(stage.level, replaySeed, cols, rows, selectedMode) { mutableStateOf(false) }

            fun requestExitStage() {
                if (moves > 0 && !solved) {
                    showExitConfirm = true
                } else {
                    activeLevel = null
                }
            }

            BackHandler(enabled = true) {
                when {
                    showPreview -> showPreview = false
                    showGridDialog -> showGridDialog = false
                    showCustomDimDialog -> showCustomDimDialog = false
                    showExitConfirm -> showExitConfirm = false
                    else -> requestExitStage()
                }
            }

            val assetsReady = if (selectedMode == PuzzlePlayMode.SLIDING) slicedAssets != null else jigsawAssets != null
            val isTimerRunning = !solved && assetsReady && isForeground &&
                !showPreview && !showGridDialog && !showCustomDimDialog && !showExitConfirm
            LaunchedEffect(stage.level, replaySeed, cols, rows, selectedMode, isTimerRunning) {
                while (isTimerRunning) {
                    delay(1000)
                    elapsedSeconds++
                }
            }

            val jigsawSlots = remember(jigsawSlotValues) {
                jigsawSlotValues.map { if (it < 0) null else it }
            }
            val isCurrentSolved = if (selectedMode == PuzzlePlayMode.SLIDING) {
                SlidingPuzzleEngine.isSolved(slidingBoard, cols, rows)
            } else {
                JigsawPuzzleEngine.isSolved(jigsawSlots, cols, rows)
            }

            LaunchedEffect(isCurrentSolved, stage.level, replaySeed, cols, rows, selectedMode) {
                if (isCurrentSolved) {
                    if (!solved) solved = true
                    hintedTilePos = null
                    hintedEmptyPos = null
                    hintedDirName = null
                    if (!resultRecorded) {
                        resultRecorded = true
                        confettiTrigger++
                        val maxDim = maxOf(cols, rows)
                        val stars = if (selectedMode == PuzzlePlayMode.SLIDING) {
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
                        val extraPenalty = if (selectedMode == PuzzlePlayMode.SLIDING) moves * 4 else jigsawMistakes * 18
                        val finalScore = (500 + totalCells * 25 - extraPenalty - elapsedSeconds * 2).coerceAtLeast(120)
                        val recordedMistakes = if (selectedMode == PuzzlePlayMode.SLIDING) {
                            (moves - initialBaselineMoves).coerceAtLeast(0)
                        } else {
                            jigsawMistakes
                        }
                        onPlaySfx(GplSfx.LEVEL_WIN)
                        onRecordResult(stage.level, finalScore, stars, totalCells, recordedMistakes, true)
                        if (stage.level >= 2 && activity != null) {
                            delay(900)
                            GPLAdsManager.showInterstitialIfReady(activity)
                        }
                    }
                }
            }

            val progressFraction = if (selectedMode == PuzzlePlayMode.SLIDING) {
                val correct = slidingBoard.withIndex().count { (i, v) -> v == i }
                correct / (totalCells - 1).coerceAtLeast(1).toFloat()
            } else {
                val placed = jigsawSlots.count { it != null }
                placed / totalCells.coerceAtLeast(1).toFloat()
            }

            val arenaListState = rememberLazyListState()
            LaunchedEffect(stage.level, replaySeed, cols, rows, selectedMode, solved) {
                arenaListState.scrollToItem(0)
            }

            val previewBmp = if (selectedMode == PuzzlePlayMode.SLIDING) slicedAssets?.previewBitmap else jigsawAssets?.previewBitmap

            LazyColumn(
                state = arenaListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pz_arena_list")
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
                                    text = "Puzzle ${stage.level}: ${stage.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.textPrimary
                                )
                                Text(
                                    text = "${selectedMode.label} ${cols}×${rows} • Langkah: $moves • Waktu: ${elapsedSeconds}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gplColors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { requestExitStage() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pz_exit_stage_btn")
                            ) {
                                Text("Tahap")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        GplAnimatedProgressBar(progress = progressFraction)
                    }
                }

                if (solved) {
                    val maxDim = maxOf(cols, rows)
                    val stars = if (selectedMode == PuzzlePlayMode.SLIDING) {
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
                    val extraPenalty = if (selectedMode == PuzzlePlayMode.SLIDING) moves * 4 else jigsawMistakes * 18
                    val finalScore = (500 + totalCells * 25 - extraPenalty - elapsedSeconds * 2).coerceAtLeast(120)
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.5.dp, gplColors.gold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pz_result_card")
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
                                            contentDescription = stage.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = stage.imageRes),
                                            contentDescription = stage.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Puzzle Tersusun Sempurna!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    GplStarRatingRow(stars = stars, starSize = 30.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Skor: $finalScore • $moves Langkah • ${elapsedSeconds}s",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = gplColors.brandAccent
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardBannerPill(xp = 40 + stars * 15, coins = 12 + stars * 6)
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = gplColors.surfaceAlt,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stage.cultureNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textPrimary,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { replaySeed = Random.nextInt() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Acak Lagi")
                                        }
                                        Button(
                                            onClick = {
                                                if (stage.level < puzzleStages.size) {
                                                    replaySeed = Random.nextInt()
                                                    activeLevel = stage.level + 1
                                                } else {
                                                    activeLevel = null
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = gplColors.actionContainer,
                                                contentColor = gplColors.onActionContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(if (stage.level < puzzleStages.size) "Tahap ${stage.level + 1}" else "Daftar Tahap")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedMode == PuzzlePlayMode.SLIDING) {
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
                                        tiles = slicedAssets?.tiles,
                                        showNumbers = showNumbers,
                                        hintedMove = hintedMove,
                                        onMoveTile = { tilePos ->
                                            val next = SlidingPuzzleEngine.applyMove(
                                                board = slidingBoard,
                                                tilePos = tilePos,
                                                cols = cols,
                                                rows = rows
                                            )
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
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("pz_toggle_numbers")
                                        )
                                        OutlinedButton(
                                            onClick = { showPreview = true },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("pz_preview_btn")
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Intip Asli")
                                        }
                                        OutlinedButton(
                                            onClick = { showGridDialog = true },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("pz_change_grid_btn")
                                        ) {
                                            Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${cols}×${rows}")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onPlaySfx(GplSfx.TAP)
                                                replaySeed = Random.nextInt()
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

                                    Spacer(Modifier.height(8.dp))
                                    val latestSolved by rememberUpdatedState(solved)
                                    val latestCols by rememberUpdatedState(cols)
                                    val latestRows by rememberUpdatedState(rows)
                                    OutlinedButton(
                                        enabled = slicedAssets != null && hintedMove == null && !hintSearching && !solved,
                                        onClick = {
                                            if (slicedAssets == null) {
                                                notice = "Menyiapkan kepingan puzzle..."
                                                return@OutlinedButton
                                            }
                                            if (hintSearching) return@OutlinedButton
                                            if (hintedMove != null) {
                                                notice = "Langkah terbaik sudah disorot. Geser kepingan sesuai panah!"
                                                return@OutlinedButton
                                            }
                                            val snapshotLevel = stage.level
                                            val snapshotSeed = replaySeed
                                            val snapshotBoard = slidingBoard
                                            val snapshotVersion = boardVersion
                                            val snapshotCols = cols
                                            val snapshotRows = rows
                                            hintGuard.launchExclusive(
                                                scope = scope,
                                                onFailure = {
                                                    notice = "Transaksi koin gagal diproses."
                                                }
                                            ) {
                                                val result = withContext(Dispatchers.Default) {
                                                    SlidingPuzzleEngine.solveBestNextMove(
                                                        board = snapshotBoard,
                                                        cols = snapshotCols,
                                                        rows = snapshotRows
                                                    )
                                                }
                                                fun boardStillMatches(): Boolean = !latestSolved &&
                                                    activeLevel == snapshotLevel &&
                                                    replaySeed == snapshotSeed &&
                                                    boardVersion == snapshotVersion &&
                                                    latestCols == snapshotCols &&
                                                    latestRows == snapshotRows &&
                                                    slidingBoard == snapshotBoard
                                                if (!boardStillMatches()) {
                                                    notice = "Papan berubah saat mencari langkah. Koin tidak dipotong."
                                                    return@launchExclusive
                                                }
                                                when (result) {
                                                    PuzzleHintResult.AlreadySolved -> {
                                                        notice = "Puzzle sudah selesai!"
                                                    }
                                                    PuzzleHintResult.InvalidOrUnsolvable,
                                                    PuzzleHintResult.Unavailable -> {
                                                        notice = "Petunjuk tidak tersedia saat ini (koin tidak dipotong)."
                                                    }
                                                    is PuzzleHintResult.Move -> {
                                                        if (onSpendCoins(15, "Petunjuk Langkah Puzzle")) {
                                                            if (boardStillMatches()) {
                                                                hintedTilePos = result.tilePos
                                                                hintedEmptyPos = result.emptyPos
                                                                hintedDirName = result.direction.name
                                                                onPlaySfx(GplSfx.TAP)
                                                            } else {
                                                                onEarnCoins(15, "Pengembalian Hint Puzzle")
                                                                notice = "Papan berubah saat memproses petunjuk. Koin dikembalikan."
                                                            }
                                                        } else {
                                                            notice = "Koin tidak cukup (butuh 15 koin)."
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("pz_hint_btn")
                                    ) {
                                        if (hintSearching) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = gplColors.brandAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Mencari Langkah Terbaik...")
                                        } else {
                                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (hintedMove != null) {
                                                    "Langkah Sudah Disorot"
                                                } else {
                                                    "Sorot Langkah Terbaik (15 Koin)"
                                                }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardedCoinsButton(
                                        rewardSourceLabel = "Bonus Iklan Puzzle Gambar",
                                        onCoinsEarned = onEarnCoins,
                                        onStatusMessage = { notice = it }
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
                                    onPlaySfx(GplSfx.TAP)
                                    replaySeed = Random.nextInt()
                                },
                                onPlaceResult = { pieceId, slotIdx, ok ->
                                    moves++
                                    if (ok) {
                                        val nextSlots = jigsawSlotValues.toMutableList()
                                        nextSlots[slotIdx] = pieceId
                                        jigsawSlotValues = nextSlots
                                        jigsawTray = jigsawTray.filterNot { it == pieceId }
                                        onPlaySfx(GplSfx.CORRECT)
                                    } else {
                                        jigsawMistakes++
                                        onPlaySfx(GplSfx.WRONG)
                                        notice = "Kepingan #${pieceId + 1} belum cocok di kotak #${slotIdx + 1}."
                                    }
                                },
                                onSpendCoins = onSpendCoins,
                                onEarnCoins = onEarnCoins,
                                onPlaySfx = onPlaySfx,
                                onNotice = { notice = it },
                                solved = solved,
                                rewardSourceLabel = "Bonus Iklan Puzzle Gambar",
                                sessionKey = stage.level to replaySeed
                            )
                        }
                    }
                }
            }

            GplConfettiBurstOverlay(triggerKey = confettiTrigger)

            if (showPreview) {
                AlertDialog(
                    onDismissRequest = { showPreview = false },
                    containerColor = gplColors.surface,
                    titleContentColor = gplColors.textPrimary,
                    textContentColor = gplColors.textSecondary,
                    title = {
                        Text(
                            text = "🖼️ Contoh: ${stage.title}",
                            color = gplColors.textPrimary
                        )
                    },
                    text = {
                        Column {
                            if (previewBmp != null) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = stage.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = stage.imageRes),
                                    contentDescription = stage.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio((cols.toFloat() / rows.toFloat()).coerceIn(0.65f, 1.5f))
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stage.cultureNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { showPreview = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Tutup")
                        }
                    }
                )
            }

            if (showGridDialog) {
                AlertDialog(
                    onDismissRequest = { showGridDialog = false },
                    containerColor = gplColors.surface,
                    title = { Text("Pilih Ukuran Papan", color = gplColors.textPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Mengubah ukuran papan akan mengacak ulang permainan saat ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                            PuzzleDifficultyPreset.entries.forEach { preset ->
                                val selected = preset.gridSize == cols && preset.gridSize == rows
                                OutlinedButton(
                                    onClick = {
                                        selectedCols = preset.gridSize
                                        selectedRows = preset.gridSize
                                        replaySeed = Random.nextInt()
                                        showGridDialog = false
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) gplColors.gold else gplColors.border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pz_dialog_grid_${preset.gridSize}")
                                ) {
                                    Text(
                                        text = if (selected) "✓ ${preset.label}" else preset.label,
                                        color = gplColors.textPrimary
                                    )
                                }
                            }
                            val isCustomDims = cols != rows
                            OutlinedButton(
                                onClick = {
                                    showGridDialog = false
                                    showCustomDimDialog = true
                                },
                                border = BorderStroke(
                                    width = if (isCustomDims) 2.dp else 1.dp,
                                    color = if (isCustomDims) gplColors.gold else gplColors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pz_dialog_grid_custom")
                            ) {
                                Text(
                                    text = if (isCustomDims) "✓ Ukuran Kustom (${cols}×${rows})..." else "Atur Ukuran Kustom (3–7)...",
                                    color = gplColors.textPrimary
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { showGridDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Batal")
                        }
                    }
                )
            }

            if (showExitConfirm) {
                AlertDialog(
                    onDismissRequest = { showExitConfirm = false },
                    containerColor = gplColors.surface,
                    title = {
                        Text(
                            text = "Keluar dari Tahap ${stage.level}?",
                            color = gplColors.textPrimary,
                            modifier = Modifier.testTag("pz_exit_confirm_dialog")
                        )
                    },
                    text = {
                        Text(
                            text = "Kamu sudah melakukan $moves langkah (${elapsedSeconds}s). Jika keluar sekarang, progres ronde ini akan direset.",
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showExitConfirm = false
                                activeLevel = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gplColors.actionContainer,
                                contentColor = gplColors.onActionContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pz_exit_confirm_leave")
                        ) {
                            Text("Keluar")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showExitConfirm = false },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pz_exit_confirm_stay")
                        ) {
                            Text("Lanjutkan")
                        }
                    }
                )
            }
        }

        if (showCustomDimDialog) {
            var draftCols by remember(showCustomDimDialog, selectedCols) { mutableIntStateOf(selectedCols.coerceIn(3, 7)) }
            var draftRows by remember(showCustomDimDialog, selectedRows) { mutableIntStateOf(selectedRows.coerceIn(3, 7)) }
            AlertDialog(
                onDismissRequest = { showCustomDimDialog = false },
                containerColor = gplColors.surface,
                title = { Text("Ukuran Kustom Puzzle", color = gplColors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Atur jumlah kolom dan baris (3 hingga 7). Total kepingan: ${draftCols * draftRows}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kolom: $draftCols", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    enabled = draftCols > 3,
                                    onClick = { draftCols-- },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pz_custom_cols_dec")
                                ) { Text("-") }
                                OutlinedButton(
                                    enabled = draftCols < 7,
                                    onClick = { draftCols++ },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pz_custom_cols_inc")
                                ) { Text("+") }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Baris: $draftRows", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    enabled = draftRows > 3,
                                    onClick = { draftRows-- },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pz_custom_rows_dec")
                                ) { Text("-") }
                                OutlinedButton(
                                    enabled = draftRows < 7,
                                    onClick = { draftRows++ },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("pz_custom_rows_inc")
                                ) { Text("+") }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val changed = selectedCols != draftCols || selectedRows != draftRows
                            selectedCols = draftCols
                            selectedRows = draftRows
                            if (changed && activeLevel != null) {
                                replaySeed = Random.nextInt()
                            }
                            showCustomDimDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gplColors.actionContainer,
                            contentColor = gplColors.onActionContainer
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pz_custom_dim_apply")
                    ) {
                        Text("Terapkan ${draftCols}×${draftRows}")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showCustomDimDialog = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Batal")
                    }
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
