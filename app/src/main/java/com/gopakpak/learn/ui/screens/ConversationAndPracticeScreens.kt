package com.gopakpak.learn.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.SusunKalimatData
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.content.Conversation
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.intListSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState

@Composable
fun ConversationHubScreen(
    onOpenCategory: (String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val categories = PakpakContentRepository.conversationsByCategory

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "💬 Percakapan Sehari-hari",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "25 dialog nyata lengkap dalam 5 situasi kehidupan masyarakat Pakpak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                }
            }
        }

        items(categories, key = { it.first }) { (category, list) ->
            val emoji = when {
                category.contains("Perkenalan") -> "🤝"
                category.contains("Keluarga") -> "👨‍👩‍👧"
                category.contains("Rumah") -> "🏠"
                category.contains("Pasar") -> "🧺"
                else -> "☀️"
            }
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenCategory(category) }
                        .testTag("conv_category_$category")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(emoji, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.titleMedium,
                                color = gplColors.textPrimary
                            )
                            Text(
                                text = "${list.size} dialog • ${list.firstOrNull()?.title.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Buka $category",
                            tint = gplColors.gold
                        )
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.PERCAKAPAN)
            }
        }
    }
}

@Composable
fun ConversationDetailScreen(
    category: String,
    uiState: GplUiState,
    onToggleFavorite: (key: String, type: String, title: String, subtitle: String) -> Unit,
    onFinishDialogue: (String, String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val list: List<Conversation> = remember(category) {
        PakpakContentRepository.conversationsByCategory
            .find { it.first == category }
            ?.second ?: emptyList()
    }
    var selectedIdx by rememberSaveable(category) { mutableIntStateOf(0) }
    val current = list.getOrNull(selectedIdx)
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIdx) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_detail_list")
    ) {
        item {
            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    list.forEachIndexed { idx, conv ->
                        val isConvDone = "chat:$category:${conv.title}" in uiState.completedContentKeys
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { selectedIdx = idx },
                            label = { Text(if (isConvDone) "${idx + 1}. ${conv.title} ✓" else "${idx + 1}. ${conv.title}") },
                            modifier = Modifier.testTag("chat_dialog_chip_$idx")
                        )
                    }
                }
            }
        }

        if (current != null) {
            item {
                GplCenteredContainer {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = gplColors.textPrimary
                    )
                }
            }

            items(
                items = current.lines.indices.toList(),
                key = { idx -> "${current.title}_$idx" }
            ) { idx ->
                val line = current.lines[idx]
                val favKey = "chat:${current.title}:${line.pakpak}"
                val isFav = favKey in uiState.favoriteKeys
                GplCenteredContainer {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (line.isLeft) Alignment.CenterStart else Alignment.CenterEnd
                    ) {
                        Card(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (line.isLeft) 4.dp else 18.dp,
                                bottomEnd = if (line.isLeft) 18.dp else 4.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (line.isLeft) gplColors.surface else gplColors.goldSoft
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (line.isLeft) gplColors.border else gplColors.gold.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = line.speaker,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (line.isLeft) gplColors.brandAccent else gplColors.onGoldSoft
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = line.pakpak,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (line.isLeft) gplColors.textPrimary else gplColors.onGoldSoft
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = line.indonesia,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = if (line.isLeft) gplColors.textSecondary else gplColors.onGoldSoftSecondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onToggleFavorite(
                                            favKey,
                                            "Percakapan",
                                            line.pakpak,
                                            line.indonesia
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Simpan kalimat dialog",
                                        tint = if (isFav) gplColors.gold else gplColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val isDialogueDone = "chat:$category:${current.title}" in uiState.completedContentKeys
                GplCenteredContainer {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        enabled = !isDialogueDone,
                        onClick = { onFinishDialogue(category, current.title) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDialogueDone) gplColors.success else gplColors.actionContainer,
                            contentColor = if (isDialogueDone) gplColors.onSuccess else gplColors.onActionContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("chat_finish_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isDialogueDone) "Dialog Sudah Dipelajari ✓" else "Selesai Mempelajari Dialog (+15 XP)")
                    }
                    if (list.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                enabled = selectedIdx > 0,
                                onClick = { if (selectedIdx > 0) selectedIdx-- },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chat_prev_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Dialog Sebelumnya")
                            }
                            OutlinedButton(
                                enabled = selectedIdx < list.lastIndex,
                                onClick = { if (selectedIdx < list.lastIndex) selectedIdx++ },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("chat_next_btn")
                            ) {
                                Text("Dialog Berikutnya")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.PERCAKAPAN)
            }
        }
    }
}

private sealed interface PracticePrompt {
    val prompt: String
    val helper: String
    val answer: String
    val options: List<String>

    data class MultipleChoice(
        override val prompt: String,
        override val helper: String,
        override val answer: String,
        override val options: List<String>
    ) : PracticePrompt

    data class CopyText(
        override val prompt: String,
        override val helper: String,
        override val answer: String,
        override val options: List<String> = emptyList()
    ) : PracticePrompt

    data class WordOrder(
        override val prompt: String,
        override val helper: String,
        override val answer: String,
        override val options: List<String>
    ) : PracticePrompt
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingWritingScreen(
    mode: String,
    onPlaySfx: (GplSfx) -> Unit,
    onCompleteSession: (title: String, score: Int, total: Int, correct: Int) -> Unit,
    onBack: () -> Unit
) {
    val gplColors = LocalGplColors.current

    val context = LocalContext.current
    val sentenceDataResult = remember(context) {
        runCatching { SusunKalimatData.load(context) }
    }
    val sentenceQuestions = sentenceDataResult.getOrNull().orEmpty()
    var currentMode by rememberSaveable(mode) { mutableStateOf(mode) }
    var sessionSeed by rememberSaveable { mutableIntStateOf(kotlin.random.Random.nextInt()) }

    val title = when (currentMode) {
        "membaca" -> "Membaca Kosakata"
        "menyalin" -> "Menyalin Kata Pakpak"
        "melengkapi" -> "Melengkapi Kalimat"
        else -> "Menyusun Kalimat"
    }

    val questions: List<PracticePrompt> =
        remember(currentMode, sessionSeed, sentenceQuestions) {
            when (currentMode) {
                "membaca" -> {
                    val pool = PakpakContentRepository.quizEligiblePairs
                        .filter { it.pakpak.length in 3..24 }
                    pool.shuffled(kotlin.random.Random(sessionSeed + 10)).take(8).map { target ->
                        val distractors = pool
                            .filter { !it.indonesia.equals(target.indonesia, true) }
                            .map { it.indonesia }
                            .distinct()
                            .shuffled(kotlin.random.Random(sessionSeed + target.pakpak.hashCode()))
                            .take(3)

                        PracticePrompt.MultipleChoice(
                            prompt = target.pakpak,
                            helper = "Pilih arti bahasa Indonesia yang tepat:",
                            answer = target.indonesia,
                            options = (distractors + target.indonesia).shuffled(kotlin.random.Random(sessionSeed + target.pakpak.hashCode() + 3000))
                        )
                    }
                }

                "menyalin" -> {
                    PakpakContentRepository.basicVocabulary
                        .filter { it.pakpak.length in 3..16 && !it.pakpak.contains(" ") }
                        .shuffled(kotlin.random.Random(sessionSeed + 20))
                        .take(8)
                        .map {
                            PracticePrompt.CopyText(
                                prompt = it.pakpak,
                                helper = "Arti: ${it.indonesia}",
                                answer = it.pakpak.trim()
                            )
                        }
                }

                "melengkapi" -> {
                    val allWords = sentenceQuestions
                        .flatMap { it.sentence.trim().split(Regex("\\s+")) }
                        .map { token ->
                            token.dropLast(token.takeLastWhile { it in ".,!?;:" }.length)
                        }
                        .filter { it.length >= 2 }
                        .distinctBy { it.lowercase() }

                    sentenceQuestions
                        .shuffled(kotlin.random.Random(sessionSeed))
                        .take(8)
                        .mapIndexed { questionIndex, q ->
                            val tokens = q.sentence.trim().split(Regex("\\s+"))
                            val idx = kotlin.random.Random(sessionSeed + questionIndex)
                                .nextInt(tokens.size)
                            val originalToken = tokens[idx]
                            val suffix = originalToken.takeLastWhile { it in ".,!?;:" }
                            val target = originalToken.dropLast(suffix.length)
                            val masked = tokens.mapIndexed { i, word ->
                                if (i == idx) "_____$suffix" else word
                            }.joinToString(" ")
                            val distractors = allWords
                                .filter { !it.equals(target, true) }
                                .shuffled(kotlin.random.Random(sessionSeed + questionIndex + 1000))
                                .take(3)

                            PracticePrompt.MultipleChoice(
                                prompt = masked,
                                helper = "Arti: ${q.meaning}",
                                answer = target,
                                options = (distractors + target).shuffled(kotlin.random.Random(sessionSeed + questionIndex + 2000))
                            )
                        }
                }

                else -> {
                    sentenceQuestions
                        .shuffled(kotlin.random.Random(sessionSeed))
                        .take(8)
                        .map { q ->
                            val words = q.sentence.trim().split(Regex("\\s+"))
                            PracticePrompt.WordOrder(
                                prompt = q.meaning,
                                helper = "Susun ${words.size} kata menjadi kalimat Pakpak:",
                                answer = q.sentence.trim(),
                                options = words.shuffled(kotlin.random.Random(sessionSeed + q.sentence.hashCode()))
                            )
                        }
                }
            }
        }

    var index by rememberSaveable(currentMode, sessionSeed) { mutableIntStateOf(0) }
    var correctCount by rememberSaveable(currentMode, sessionSeed) { mutableIntStateOf(0) }
    var selectedMcOption by rememberSaveable(currentMode, sessionSeed, index) { mutableStateOf<String?>(null) }
    var feedback by rememberSaveable(currentMode, sessionSeed, index) { mutableStateOf<String?>(null) }
    var isCurrentCorrect by rememberSaveable(currentMode, sessionSeed, index) { mutableStateOf<Boolean?>(null) }
    var typedInput by rememberSaveable(currentMode, sessionSeed, index) { mutableStateOf("") }
    var selectedIndices by rememberSaveable(currentMode, sessionSeed, index, stateSaver = intListSaver()) {
        mutableStateOf(listOf<Int>())
    }
    var finished by rememberSaveable(currentMode, sessionSeed) { mutableStateOf(false) }
    var resultRecorded by rememberSaveable(currentMode, sessionSeed) { mutableStateOf(false) }
    val rwListState = rememberLazyListState()

    LaunchedEffect(currentMode, sessionSeed, index, finished) {
        rwListState.scrollToItem(0)
    }

    LaunchedEffect(finished, currentMode, sessionSeed) {
        if (finished && questions.isNotEmpty() && !resultRecorded) {
            resultRecorded = true
            val pct = (correctCount * 100) / questions.size
            onPlaySfx(GplSfx.LEVEL_WIN)
            onCompleteSession(title, pct, questions.size, correctCount)
        }
    }

    LazyColumn(
        state = rwListState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "membaca" to "Membaca",
                        "menyalin" to "Menyalin",
                        "melengkapi" to "Melengkapi",
                        "menyusun" to "Menyusun"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = currentMode == id,
                            onClick = {
                                  if (currentMode != id) {
                                      sessionSeed = kotlin.random.Random.nextInt()
                                      currentMode = id
                                  }
                              },
                            label = { Text(label) },
                            modifier = Modifier.testTag("rw_mode_$id")
                        )
                    }
                }
            }
        }

        if (
            (currentMode == "melengkapi" || currentMode == "menyusun") &&
            sentenceDataResult.isFailure
        ) {
            item {
                GplCenteredContainer {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = gplColors.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Data kalimat gagal dimuat",
                                style = MaterialTheme.typography.titleLarge,
                                color = gplColors.textPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Periksa file susun_kalimat.json sebelum memulai latihan ini.",
                                color = gplColors.textSecondary
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onBack) {
                                Text("Kembali")
                            }
                        }
                    }
                }
            }
        } else if (finished || questions.isEmpty()) {
            item {
                val pct = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
                GplCenteredContainer {
                    SessionResultCard(
                        title = "Latihan $title Selesai!",
                        scorePercent = pct,
                        correct = correctCount,
                        total = questions.size,
                        onReplay = { sessionSeed = kotlin.random.Random.nextInt() },
                        onBack = onBack
                    )
                }
            }
        } else {
            val q = questions[index]
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Soal ${index + 1} / ${questions.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.brandAccent
                                )
                                Text(
                                    text = "Benar: $correctCount",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.success
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            GplAnimatedProgressBar(
                                progress = (index + 1f) / questions.size.toFloat()
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = q.helper,
                                style = MaterialTheme.typography.bodyMedium,
                                color = gplColors.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = q.prompt,
                                style = MaterialTheme.typography.headlineSmall,
                                color = gplColors.textPrimary
                            )
                            Spacer(Modifier.height(16.dp))

                            when (q) {
                                is PracticePrompt.MultipleChoice -> {
                                    q.options.forEachIndexed { optIdx, option ->
                                        val locked = feedback != null
                                        val isRightOption = option.equals(q.answer, ignoreCase = true)
                                        val isSelectedOption = option == selectedMcOption
                                        val bgColor = when {
                                            !locked -> gplColors.surfaceAlt
                                            isRightOption -> gplColors.success.copy(alpha = 0.16f)
                                            isSelectedOption -> gplColors.error.copy(alpha = 0.16f)
                                            else -> gplColors.surfaceAlt
                                        }
                                        val borderColor = when {
                                            !locked -> gplColors.border
                                            isRightOption -> gplColors.success
                                            isSelectedOption -> gplColors.error
                                            else -> gplColors.border
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = bgColor,
                                            border = BorderStroke(1.2.dp, borderColor),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !locked) {
                                                    selectedMcOption = option
                                                    val ok = option.equals(q.answer, ignoreCase = true)
                                                    isCurrentCorrect = ok
                                                    if (ok) {
                                                        correctCount++
                                                        onPlaySfx(GplSfx.CORRECT)
                                                        feedback = "Tepat! Jawaban: ${q.answer}"
                                                    } else {
                                                        onPlaySfx(GplSfx.WRONG)
                                                        feedback = "Belum tepat. Jawaban benar: ${q.answer}"
                                                    }
                                                }
                                                .testTag("rw_mc_option_$optIdx")
                                        ) {
                                            Text(
                                                text = option,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = gplColors.textPrimary,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                }

                                is PracticePrompt.CopyText -> {
                                    val focusManager = LocalFocusManager.current
                                    val keyboardController = LocalSoftwareKeyboardController.current
                                    OutlinedTextField(
                                        value = typedInput,
                                        onValueChange = { if (feedback == null) typedInput = it },
                                        label = { Text("Ketik ulang kata Pakpak di atas") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("rw_copy_input")
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    if (feedback == null) {
                                        Button(
                                            onClick = {
                                                val ok = typedInput.trim().equals(q.answer, ignoreCase = true)
                                                isCurrentCorrect = ok
                                                if (ok) {
                                                    correctCount++
                                                    onPlaySfx(GplSfx.CORRECT)
                                                    feedback = "Penulisan tepat: ${q.answer}"
                                                } else {
                                                    onPlaySfx(GplSfx.WRONG)
                                                    feedback = "Perhatikan ejaan: ${q.answer}"
                                                }
                                            },
                                            enabled = typedInput.isNotBlank(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("rw_copy_check_btn")
                                        ) {
                                            Text("Periksa Ejaan")
                                        }
                                    }
                                }

                                is PracticePrompt.WordOrder -> {
                                    val built = selectedIndices.joinToString(" ") { q.options[it] }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = gplColors.surfaceAlt,
                                        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = built.ifBlank { "Ketuk kata di bawah untuk menyusun kalimat..." },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (built.isBlank()) gplColors.textSecondary else gplColors.textPrimary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${selectedIndices.size}/${q.options.size} kata terpilih",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = gplColors.textSecondary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        q.options.forEachIndexed { optIdx, word ->
                                            val used = optIdx in selectedIndices
                                            FilterChip(
                                                selected = used,
                                                onClick = {
                                                    if (feedback != null) return@FilterChip
                                                    onPlaySfx(GplSfx.TAP)
                                                    selectedIndices = if (used) {
                                                        selectedIndices - optIdx
                                                    } else {
                                                        selectedIndices + optIdx
                                                    }
                                                },
                                                label = { Text(word) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("rw_word_chip_$optIdx")
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    if (feedback == null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (selectedIndices.isNotEmpty()) {
                                                        onPlaySfx(GplSfx.TAP)
                                                        selectedIndices = selectedIndices.dropLast(1)
                                                    }
                                                },
                                                enabled = selectedIndices.isNotEmpty(),
                                                modifier = Modifier.weight(0.9f).height(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                    contentDescription = "Hapus satu kata",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (selectedIndices.isNotEmpty()) {
                                                        onPlaySfx(GplSfx.TAP)
                                                        selectedIndices = emptyList()
                                                    }
                                                },
                                                enabled = selectedIndices.isNotEmpty(),
                                                modifier = Modifier.weight(1.1f).height(48.dp)
                                            ) {
                                                Text("Ulangi")
                                            }
                                            Button(
                                                onClick = {
                                                    val ok = built.trim().equals(q.answer, ignoreCase = true)
                                                    isCurrentCorrect = ok
                                                    if (ok) {
                                                        correctCount++
                                                        onPlaySfx(GplSfx.CORRECT)
                                                        feedback = "Kalimat tersusun benar!"
                                                    } else {
                                                        onPlaySfx(GplSfx.WRONG)
                                                        feedback = "Susunan benar: ${q.answer}"
                                                    }
                                                },
                                                enabled = selectedIndices.size == q.options.size,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = gplColors.actionContainer,
                                                    contentColor = gplColors.onActionContainer
                                                ),
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .height(48.dp)
                                                    .testTag("rw_check_btn")
                                            ) {
                                                Text("Periksa")
                                            }
                                        }
                                    }
                                }
                            }

                            feedback?.let { fb ->
                                Spacer(Modifier.height(14.dp))
                                val bg = if (isCurrentCorrect == true) gplColors.success else gplColors.error
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, bg.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("rw_feedback_banner")
                                ) {
                                    Text(
                                        text = fb,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = bg,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        if (index + 1 >= questions.size) {
                                            finished = true
                                        } else {
                                            index++
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gplColors.actionContainer,
                                        contentColor = gplColors.onActionContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("rw_next_btn")
                                ) {
                                    Text(if (index + 1 >= questions.size) "Lihat Hasil" else "Soal Berikutnya")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.BACA_TULIS)
            }
        }
    }
}

@Composable
fun QuizArenaScreen(
    mode: String,
    onPlaySfx: (GplSfx) -> Unit,
    onCompleteQuiz: (title: String, score: Int, total: Int, correct: Int) -> Unit,
    onBack: () -> Unit
) {
    val gplColors = LocalGplColors.current
    var activeMode by rememberSaveable(mode) { mutableStateOf(mode) }
    var seed by rememberSaveable { mutableIntStateOf(kotlin.random.Random.nextInt()) }

    val modeTitle = when (activeMode) {
        "latihan" -> "Latihan Pemahaman"
        "tebak_pakpak" -> "Tebak Arti (Pakpak → Indonesia)"
        "tebak_indo" -> "Tebak Arti (Indonesia → Pakpak)"
        else -> "Kuis Pilihan Ganda"
    }

    val questions = remember(activeMode, seed) {
        val pool = PakpakContentRepository.quizEligiblePairs
        val selected = pool.shuffled(kotlin.random.Random(seed)).take(10)
        selected.mapIndexed { idx, item ->
            val pakpakToIndo = when (activeMode) {
                "tebak_pakpak" -> true
                "tebak_indo" -> false
                else -> idx % 2 == 0
            }
            val prompt = if (pakpakToIndo) item.pakpak else item.indonesia
            val answer = if (pakpakToIndo) item.indonesia else item.pakpak
            val distractors = pool
                .map { if (pakpakToIndo) it.indonesia else it.pakpak }
                .distinct()
                .filter { !it.equals(answer, ignoreCase = true) }
                .shuffled(kotlin.random.Random(seed + idx + 1000))
                .take(3)
            Triple(
                if (pakpakToIndo) "Apa arti dari ungkapan/kata Pakpak ini?" else "Apa bahasa Pakpak dari kata/kalimat ini?",
                prompt,
                Pair(answer, (distractors + answer).shuffled(kotlin.random.Random(seed + idx + 2000)))
            )
        }
    }

    var qIndex by rememberSaveable(activeMode, seed) { mutableIntStateOf(0) }
    var correct by rememberSaveable(activeMode, seed) { mutableIntStateOf(0) }
    var streak by rememberSaveable(activeMode, seed) { mutableIntStateOf(0) }
    var selectedOption by rememberSaveable(activeMode, seed, qIndex) { mutableStateOf<String?>(null) }
    var finished by rememberSaveable(activeMode, seed) { mutableStateOf(false) }
    var resultRecorded by rememberSaveable(activeMode, seed) { mutableStateOf(false) }
    val quizListState = rememberLazyListState()

    LaunchedEffect(activeMode, seed, qIndex, finished) {
        quizListState.scrollToItem(0)
    }

    LaunchedEffect(finished, activeMode, seed) {
        if (finished && questions.isNotEmpty() && !resultRecorded) {
            resultRecorded = true
            val pct = (correct * 100) / questions.size
            onPlaySfx(GplSfx.LEVEL_WIN)
            onCompleteQuiz(modeTitle, pct, questions.size, correct)
        }
    }

    LazyColumn(
        state = quizListState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "kuis" to "Kuis Ganda",
                        "latihan" to "Pemahaman",
                        "tebak_pakpak" to "Pakpak → Indo",
                        "tebak_indo" to "Indo → Pakpak"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = activeMode == id,
                            onClick = {
                                if (activeMode != id) {
                                    activeMode = id
                                    seed = kotlin.random.Random.nextInt()
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("quiz_mode_$id")
                        )
                    }
                }
            }
        }

        if (finished || questions.isEmpty()) {
            val pct = if (questions.isEmpty()) 0 else (correct * 100) / questions.size
            item {
                GplCenteredContainer {
                    SessionResultCard(
                        title = "$modeTitle Selesai!",
                        scorePercent = pct,
                        correct = correct,
                        total = questions.size,
                        onReplay = { seed = kotlin.random.Random.nextInt() },
                        onBack = onBack
                    )
                }
            }
        } else {
            val (label, prompt, ansPair) = questions[qIndex]
            val (correctAns, options) = ansPair
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pertanyaan ${qIndex + 1}/${questions.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.brandAccent
                                )
                                Text(
                                    text = if (streak >= 2) "🔥 Kombo x$streak" else "Benar: $correct",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.success
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            GplAnimatedProgressBar(
                                progress = (qIndex + 1f) / questions.size.toFloat()
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = gplColors.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.headlineSmall,
                                color = gplColors.textPrimary
                            )
                            Spacer(Modifier.height(16.dp))

                            options.forEachIndexed { optIdx, option ->
                                val chosen = selectedOption != null
                                val isRightOption = option.equals(correctAns, ignoreCase = true)
                                val isChosenOption = option == selectedOption
                                val containerColor = when {
                                    !chosen -> gplColors.surfaceAlt
                                    isRightOption -> gplColors.success.copy(alpha = 0.16f)
                                    isChosenOption -> gplColors.error.copy(alpha = 0.16f)
                                    else -> gplColors.surfaceAlt
                                }
                                val borderColor = when {
                                    !chosen -> gplColors.border
                                    isRightOption -> gplColors.success
                                    isChosenOption -> gplColors.error
                                    else -> gplColors.border
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = containerColor,
                                    border = BorderStroke(1.2.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !chosen) {
                                            selectedOption = option
                                            if (isRightOption) {
                                                correct++
                                                streak++
                                                onPlaySfx(if (streak >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                            } else {
                                                streak = 0
                                                onPlaySfx(GplSfx.WRONG)
                                            }
                                        }
                                        .testTag("quiz_option_$optIdx")
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = gplColors.textPrimary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = selectedOption != null) {
                                val isRight = selectedOption.equals(correctAns, ignoreCase = true)
                                val fbColor = if (isRight) gplColors.success else gplColors.error
                                Column {
                                    Spacer(Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = fbColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, fbColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_feedback_banner")
                                    ) {
                                        Text(
                                            text = if (isRight) {
                                                "Tepat! $prompt = $correctAns"
                                            } else {
                                                "Belum tepat. Jawaban benar: $correctAns"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = fbColor,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            if (qIndex + 1 >= questions.size) {
                                                finished = true
                                            } else {
                                                qIndex++
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("quiz_next_btn")
                                    ) {
                                        Text(if (qIndex + 1 >= questions.size) "Selesai & Lihat Nilai" else "Lanjut")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(
                    placement = if (activeMode.startsWith("tebak")) {
                        GPLAdsManager.BannerPlacement.TEBAK_ARTI
                    } else {
                        GPLAdsManager.BannerPlacement.KUIS
                    }
                )
            }
        }
    }
}

@Composable
private fun SessionResultCard(
    title: String,
    scorePercent: Int,
    correct: Int,
    total: Int,
    onReplay: () -> Unit,
    onBack: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = if (scorePercent >= 70) "🏆" else "🌱",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = gplColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Nilai: $scorePercent% ($correct/$total benar)",
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.brandAccent
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "XP & Koin pembelajaran otomatis ditambahkan ke profilmu.",
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Kembali")
                }
                Button(
                    onClick = onReplay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gplColors.actionContainer,
                        contentColor = gplColors.onActionContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Main Lagi")
                }
            }
        }
    }
}
