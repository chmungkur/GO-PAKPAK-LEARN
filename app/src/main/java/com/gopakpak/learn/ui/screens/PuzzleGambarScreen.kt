package com.gopakpak.learn.ui.screens

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.R
import com.gopakpak.learn.audio.GplSfx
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
import kotlin.math.abs
import kotlin.random.Random

private data class PuzzleStage(
    val level: Int,
    val title: String,
    @DrawableRes val imageRes: Int,
    val shuffleSteps: Int,
    val cultureNote: String
)

private val puzzleStages: List<PuzzleStage> = listOf(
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

private val SOLVED_BOARD: List<Int> = listOf(0, 1, 2, 3, 4, 5, 6, 7, -1)

private fun adjacentIndices(pos: Int): List<Int> {
    val r = pos / 3
    val c = pos % 3
    return buildList {
        if (r > 0) add((r - 1) * 3 + c)
        if (r < 2) add((r + 1) * 3 + c)
        if (c > 0) add(r * 3 + (c - 1))
        if (c < 2) add(r * 3 + (c + 1))
    }
}

private fun generateSolvablePuzzle(steps: Int, seed: Int): List<Int> {
    val board = SOLVED_BOARD.toMutableList()
    val rng = Random(seed * 7919 + steps)
    var emptyIdx = 8
    var prevEmpty = -1
    repeat(steps) {
        val neighbors = adjacentIndices(emptyIdx).filter { it != prevEmpty }
        val next = neighbors[rng.nextInt(neighbors.size)]
        board[emptyIdx] = board[next]
        board[next] = -1
        prevEmpty = emptyIdx
        emptyIdx = next
    }
    if (board == SOLVED_BOARD) {
        val swapPos = 7
        board[8] = board[swapPos]
        board[swapPos] = -1
    }
    return board.toList()
}

private data class PuzzleSearchNode(
    val f: Int,
    val g: Int,
    val emptyIdx: Int,
    val firstMovePos: Int,
    val board: List<Int>,
    val packed: Long
)

private fun packPuzzleBoard(board: List<Int>): Long {
    var acc = 0L
    for (i in board.indices) {
        val v = if (board[i] < 0) 8 else board[i]
        acc = acc or ((v.toLong() and 0xFL) shl (i * 4))
    }
    return acc
}

private fun manhattanDistance(board: List<Int>): Int =
    board.withIndex().sumOf { (idx, v) ->
        if (v < 0) 0 else abs(idx / 3 - v / 3) + abs(idx % 3 - v % 3)
    }

private fun pickManhattanFallbackMove(board: List<Int>): Int? {
    val emptyIdx = board.indexOf(-1)
    if (emptyIdx < 0) return null
    return adjacentIndices(emptyIdx).minByOrNull { neighborPos ->
        val tileId = board[neighborPos]
        val simulatedBoard = board.toMutableList().apply {
            this[emptyIdx] = tileId
            this[neighborPos] = -1
        }
        manhattanDistance(simulatedBoard)
    }
}

internal fun solvePuzzleBestHintPosition(board: List<Int>): Int? {
    if (board.size != 9 || board == SOLVED_BOARD) return null
    val emptyIdx = board.indexOf(-1)
    if (emptyIdx < 0) return null

    val goalPacked = packPuzzleBoard(SOLVED_BOARD)
    val pq = java.util.PriorityQueue<PuzzleSearchNode>(compareBy { it.f })
    val bestG = HashMap<Long, Int>(1024)
    bestG[packPuzzleBoard(board)] = 0

    for (neighborPos in adjacentIndices(emptyIdx)) {
        val nextBoard = board.toMutableList().apply {
            this[emptyIdx] = this[neighborPos]
            this[neighborPos] = -1
        }
        val nextPacked = packPuzzleBoard(nextBoard)
        if (nextPacked == goalPacked) return neighborPos
        bestG[nextPacked] = 1
        pq.add(
            PuzzleSearchNode(
                f = 1 + manhattanDistance(nextBoard),
                g = 1,
                emptyIdx = neighborPos,
                firstMovePos = neighborPos,
                board = nextBoard,
                packed = nextPacked
            )
        )
    }

    var expansions = 0
    while (pq.isNotEmpty() && expansions < 60_000) {
        val cur = pq.poll() ?: break
        if (cur.g > (bestG[cur.packed] ?: Int.MAX_VALUE)) continue
        if (cur.packed == goalPacked) return cur.firstMovePos
        expansions++

        for (neighborPos in adjacentIndices(cur.emptyIdx)) {
            val nextBoard = cur.board.toMutableList().apply {
                this[cur.emptyIdx] = this[neighborPos]
                this[neighborPos] = -1
            }
            val nextPacked = packPuzzleBoard(nextBoard)
            if (nextPacked == goalPacked) return cur.firstMovePos
            val nextG = cur.g + 1
            if (nextG < (bestG[nextPacked] ?: Int.MAX_VALUE)) {
                bestG[nextPacked] = nextG
                pq.add(
                    PuzzleSearchNode(
                        f = nextG + manhattanDistance(nextBoard),
                        g = nextG,
                        emptyIdx = neighborPos,
                        firstMovePos = cur.firstMovePos,
                        board = nextBoard,
                        packed = nextPacked
                    )
                )
            }
        }
    }

    return pickManhattanFallbackMove(board)
}

private suspend fun loadPuzzleTilesAsync(
    resources: Resources,
    @DrawableRes imageRes: Int,
    targetSizePx: Int = 720
): List<ImageBitmap?> = withContext(Dispatchers.Default) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, imageRes, bounds)
        val rawMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (rawMax / (sampleSize * 2) >= targetSizePx) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeResource(resources, imageRes, decodeOpts)
            ?: return@withContext List(9) { null }
        var square: Bitmap? = null
        try {
            val maxDimension = maxOf(decoded.width, decoded.height).coerceAtMost(targetSizePx)
            val size = (((maxDimension + 2) / 3) * 3).coerceAtLeast(3)
            val createdSquare = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            square = createdSquare

            val canvas = android.graphics.Canvas(createdSquare)
            canvas.drawColor(android.graphics.Color.rgb(248, 246, 237))

            val scale = minOf(
                size.toFloat() / decoded.width,
                size.toFloat() / decoded.height
            )
            val drawWidth = decoded.width * scale
            val drawHeight = decoded.height * scale
            val left = (size - drawWidth) / 2f
            val top = (size - drawHeight) / 2f
            val paint = android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG or
                    android.graphics.Paint.FILTER_BITMAP_FLAG
            )
            canvas.drawBitmap(
                decoded,
                null,
                android.graphics.RectF(left, top, left + drawWidth, top + drawHeight),
                paint
            )

            val tileW = size / 3
            List(9) { idx ->
                val r = idx / 3
                val c = idx % 3
                Bitmap.createBitmap(
                    createdSquare,
                    c * tileW,
                    r * tileW,
                    tileW,
                    tileW
                ).asImageBitmap()
            }
        } finally {
            decoded.recycle()
            square?.recycle()
        }
    }.getOrDefault(List(9) { null })
}

@Composable
fun PuzzleGambarScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit = { _, _ -> },
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, correctCount: Int, mistakes: Int, passed: Boolean) -> Unit,
    onExitToHub: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()

    val gameSummary = uiState.gameSummaries["puzzle_gambar"]
    val unlockedLevel = (gameSummary?.unlockedLevel ?: 1).coerceIn(1, puzzleStages.size)
    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    var replaySeed by rememberSaveable { mutableIntStateOf(1) }
    var notice by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeLevel != null) {
        activeLevel = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeLevel == null) {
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
                                    text = "Geser kepingan gambar 3x3 hingga membentuk karya warisan budaya Pakpak secara utuh!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                                Spacer(Modifier.height(10.dp))
                                GplGameProgressSummaryPill(
                                    unlockedLevel = unlockedLevel,
                                    maxLevel = puzzleStages.size,
                                    bestScore = gameSummary?.bestScore ?: 0
                                )
                            }
                        }
                    }
                }

                items(puzzleStages.size) { idx ->
                    val stage = puzzleStages[idx]
                    val unlocked = stage.level <= unlockedLevel
                    val completed = stage.level < unlockedLevel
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
                                    replaySeed = kotlin.random.Random.nextInt()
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
                                Image(
                                    painter = painterResource(id = stage.imageRes),
                                    contentDescription = stage.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (completed) "Tahap ${stage.level}: ${stage.title} ✓" else "Tahap ${stage.level}: ${stage.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (completed) gplColors.success else gplColors.textPrimary
                                    )
                                    Text("Grid 3x3 • ${stage.shuffleSteps} acakan", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            replaySeed = kotlin.random.Random.nextInt()
                                            activeLevel = stage.level
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        )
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
            var slicedTiles by remember(stage.imageRes) { mutableStateOf<List<ImageBitmap?>?>(null) }
            LaunchedEffect(stage.imageRes) {
                slicedTiles = loadPuzzleTilesAsync(context.resources, stage.imageRes)
            }

            var board by rememberSaveable(stage.level, replaySeed, stateSaver = intListSaver()) {
                mutableStateOf(generateSolvablePuzzle(stage.shuffleSteps, replaySeed + stage.level * 13))
            }
            var moves by rememberSaveable(stage.level, replaySeed) { mutableIntStateOf(0) }
            var elapsedSeconds by rememberSaveable(stage.level, replaySeed) { mutableIntStateOf(0) }
            var showNumbers by rememberSaveable { mutableStateOf(true) }
            var showPreview by rememberSaveable { mutableStateOf(false) }
            var hintedPos by rememberSaveable(stage.level, replaySeed) { mutableStateOf<Int?>(null) }
            var solved by rememberSaveable(stage.level, replaySeed) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(stage.level, replaySeed) { mutableStateOf(false) }
            var confettiTrigger by remember(stage.level, replaySeed) { mutableIntStateOf(0) }

            val isTimerRunning = !solved && slicedTiles != null && !showPreview
            LaunchedEffect(stage.level, replaySeed, isTimerRunning) {
                while (isTimerRunning) {
                    delay(1000)
                    elapsedSeconds++
                }
            }

            LaunchedEffect(board, stage.level, replaySeed) {
                if (board == SOLVED_BOARD) {
                    if (!solved) solved = true
                    if (!resultRecorded) {
                        resultRecorded = true
                        confettiTrigger++
                        val stars = when {
                            moves <= stage.shuffleSteps + 8 -> 3
                            moves <= stage.shuffleSteps + 20 -> 2
                            else -> 1
                        }
                        val finalScore = (600 - moves * 6 - elapsedSeconds * 2).coerceAtLeast(120)
                        onPlaySfx(GplSfx.LEVEL_WIN)
                        onRecordResult(stage.level, finalScore, stars, 9, (moves - stage.shuffleSteps).coerceAtLeast(0), true)
                        if (stage.level >= 2 && activity != null) {
                            delay(900)
                            GPLAdsManager.showInterstitialIfReady(activity)
                        }
                    }
                }
            }

            val correctInPlace = board.withIndex().count { (i, v) -> v == i }
            val emptyIdx = board.indexOf(-1)
            val movableSet = remember(emptyIdx) { adjacentIndices(emptyIdx).toSet() }

            val arenaListState = rememberLazyListState()

            LaunchedEffect(stage.level, replaySeed, solved) {
                arenaListState.scrollToItem(0)
            }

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
                            Column {
                                Text(
                                    text = "Puzzle ${stage.level}: ${stage.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.textPrimary
                                )
                                Text("Langkah: $moves • Waktu: ${elapsedSeconds}s", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            OutlinedButton(onClick = { activeLevel = null }) { Text("Tahap") }
                        }
                        Spacer(Modifier.height(8.dp))
                        GplAnimatedProgressBar(progress = correctInPlace / 8f)
                    }
                }

                if (solved) {
                    val stars = when {
                        moves <= stage.shuffleSteps + 8 -> 3
                        moves <= stage.shuffleSteps + 20 -> 2
                        else -> 1
                    }
                    val finalScore = (600 - moves * 6 - elapsedSeconds * 2).coerceAtLeast(120)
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
                                    Image(
                                        painter = painterResource(id = stage.imageRes),
                                        contentDescription = stage.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Puzzle Tersusun Sempurna!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    GplStarRatingRow(stars = stars, starSize = 30.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Skor: $finalScore • $moves Langkah", style = MaterialTheme.typography.titleMedium, color = gplColors.brandAccent)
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
                                        OutlinedButton(onClick = { replaySeed = kotlin.random.Random.nextInt() }, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Acak Lagi")
                                        }
                                        Button(
                                            onClick = {
                                                if (stage.level < puzzleStages.size) {
                                                    replaySeed = kotlin.random.Random.nextInt()
                                                    activeLevel = stage.level + 1
                                                } else {
                                                    activeLevel = null
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = gplColors.actionContainer,
                                                contentColor = gplColors.onActionContainer
                                            ),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (stage.level < puzzleStages.size) "Tahap ${stage.level + 1}" else "Daftar Tahap")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.2.dp, gplColors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(gplColors.navy.copy(alpha = 0.08f))
                                            .padding(4.dp)
                                            .testTag("pz_board")
                                    ) {
                                        val loadedTiles = slicedTiles
                                        if (loadedTiles == null) {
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
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                for (row in 0..2) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxWidth()
                                                    ) {
                                                        for (col in 0..2) {
                                                            val pos = row * 3 + col
                                                            val tileId = board[pos]
                                                            val isMovable = pos in movableSet
                                                            val isHinted = hintedPos == pos
                                                            val isCorrectSpot = tileId == pos
                                                            if (tileId < 0) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = gplColors.goldSoft.copy(alpha = 0.45f),
                                                                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .fillMaxSize()
                                                                        .testTag("pz_tile_$pos")
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Text("•", color = gplColors.onGoldSoft, style = MaterialTheme.typography.titleLarge)
                                                                    }
                                                                }
                                                            } else {
                                                                val bmp = loadedTiles.getOrNull(tileId)
                                                                Surface(
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    border = BorderStroke(
                                                                        width = if (isHinted) 2.5.dp else if (isMovable) 1.5.dp else 0.8.dp,
                                                                        color = when {
                                                                            isHinted -> gplColors.success
                                                                            isMovable -> gplColors.gold
                                                                            isCorrectSpot -> gplColors.success.copy(alpha = 0.6f)
                                                                            else -> gplColors.border
                                                                        }
                                                                    ),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .fillMaxSize()
                                                                        .clip(RoundedCornerShape(10.dp))
                                                                        .clickable(enabled = isMovable) {
                                                                            val next = board.toMutableList()
                                                                            next[emptyIdx] = tileId
                                                                            next[pos] = -1
                                                                            board = next
                                                                            moves++
                                                                            hintedPos = null
                                                                            onPlaySfx(GplSfx.TAP)
                                                                        }
                                                                        .testTag("pz_tile_$pos")
                                                                ) {
                                                                    Box(modifier = Modifier.fillMaxSize()) {
                                                                        if (bmp != null) {
                                                                            Image(
                                                                                bitmap = bmp,
                                                                                contentDescription = "Potongan puzzle ${tileId + 1}",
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
                                                                        if (showNumbers || bmp == null) {
                                                                            Surface(
                                                                                shape = RoundedCornerShape(6.dp),
                                                                                color = gplColors.navy.copy(alpha = 0.78f),
                                                                                modifier = Modifier
                                                                                    .align(Alignment.TopStart)
                                                                                    .padding(6.dp)
                                                                            ) {
                                                                                Text(
                                                                                    text = "${tileId + 1}",
                                                                                    style = MaterialTheme.typography.labelMedium,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    color = gplColors.gold,
                                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        FilterChip(
                                            selected = showNumbers,
                                            onClick = { showNumbers = !showNumbers },
                                            label = { Text("Angka Bantu") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                                            },
                                            modifier = Modifier.testTag("pz_toggle_numbers")
                                        )
                                        OutlinedButton(
                                            onClick = { showPreview = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("pz_preview_btn")
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Intip Asli")
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        enabled = slicedTiles != null && hintedPos == null && !solved,
                                        onClick = {
                                            if (slicedTiles == null) {
                                                notice = "Menyiapkan kepingan puzzle..."
                                                return@OutlinedButton
                                            }
                                            if (hintedPos != null) {
                                                notice = "Langkah terbaik sudah disorot. Geser kepingan hijau!"
                                                return@OutlinedButton
                                            }
                                            scope.launch {
                                                val bestMove = withContext(Dispatchers.Default) {
                                                    solvePuzzleBestHintPosition(board)
                                                }
                                                if (bestMove == null) {
                                                    notice = "Puzzle sudah selesai!"
                                                } else if (onSpendCoins(15, "Petunjuk Langkah Puzzle")) {
                                                    hintedPos = bestMove
                                                    onPlaySfx(GplSfx.TAP)
                                                } else {
                                                    notice = "Koin tidak cukup (butuh 15 koin)."
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pz_hint_btn")
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (hintedPos != null) "Langkah Sudah Disorot" else "Sorot Langkah Terbaik (15 Koin)")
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
                            Image(
                                painter = painterResource(id = stage.imageRes),
                                contentDescription = stage.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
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
        }

        notice?.let { msg ->
            LaunchedEffect(msg) {
                delay(2200)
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
