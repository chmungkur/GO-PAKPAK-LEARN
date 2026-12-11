package com.gopakpak.learn.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.data.content.VocabEntry
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState

@Composable
fun LessonDetailScreen(
    topicId: String,
    uiState: GplUiState,
    onToggleCompleted: (String, String) -> Unit,
    onMarkWordLearned: (String, String) -> Unit,
    onToggleFavorite: (key: String, type: String, title: String, subtitle: String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val topicMeta = PakpakContentRepository.lessonTopics.find { it.id == topicId }
    val title = topicMeta?.title ?: "Materi Belajar"
    val isCompleted = uiState.lessonProgress[topicId]?.completed == true
    val rewardClaimed = uiState.lessonProgress[topicId]?.rewardClaimed == true

    var searchQuery by rememberSaveable(topicId) { mutableStateOf("") }
    var selectedSentenceCat by rememberSaveable(topicId) { mutableStateOf("Semua") }
    var learnedFilter by rememberSaveable(topicId) { mutableStateOf("Semua") }
    var flashcardMode by rememberSaveable(topicId) { mutableStateOf(false) }

    val supportsFlashcard = topicId in setOf("kosakata", "salam", "hewan", "angka", "keluarga")

    val vocabEntries: List<VocabEntry> = remember(topicId) {
        when (topicId) {
            "kosakata" -> PakpakContentRepository.basicVocabulary
            "salam" -> PakpakContentRepository.greetings
            "hewan" -> PakpakContentRepository.animalVocabulary
            "angka" -> PakpakContentRepository.numbers.map { (num, word) ->
                VocabEntry(word, "Angka $num", "num:$num")
            }
            "keluarga" -> PakpakContentRepository.familyTerms.map { (term, desc) ->
                VocabEntry(term, desc, "fam:${term.lowercase()}")
            }
            else -> emptyList()
        }
    }

    val filteredVocab = remember(vocabEntries, searchQuery, learnedFilter, uiState.learnedWords) {
        vocabEntries.filter { entry ->
            val matchesQuery = searchQuery.isBlank() ||
                entry.pakpak.contains(searchQuery, ignoreCase = true) ||
                entry.indonesia.contains(searchQuery, ignoreCase = true)
            val isLearned = entry.pakpak.trim().lowercase() in uiState.learnedWords
            val matchesFilter = when (learnedFilter) {
                "Belum" -> !isLearned
                "Sudah" -> isLearned
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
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
                                text = "${topicMeta?.emoji ?: "📘"} $title",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = topicMeta?.subtitle ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                            if (supportsFlashcard && vocabEntries.isNotEmpty()) {
                                val topicLearnedCount = vocabEntries.count {
                                    it.pakpak.trim().lowercase() in uiState.learnedWords
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "$topicLearnedCount / ${vocabEntries.size} kata sudah ditandai dipelajari",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold
                                )
                            }
                        }
                    }
                }
            }

            if (topicId != "tatabahasa") {
                item {
                    GplCenteredContainer {
                        GplSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Cari kata atau arti dalam materi ini..."
                        )
                    }
                }
            }

            if (supportsFlashcard) {
                item {
                    GplCenteredContainer {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = !flashcardMode,
                                onClick = { flashcardMode = false },
                                label = { Text("Mode Daftar") },
                                modifier = Modifier.testTag("lesson_mode_list")
                            )
                            FilterChip(
                                selected = flashcardMode,
                                onClick = { flashcardMode = true },
                                label = { Text("Mode Kartu Flashcard") },
                                modifier = Modifier.testTag("lesson_mode_flashcard")
                            )
                            if (!flashcardMode) {
                                listOf("Semua", "Belum", "Sudah").forEach { f ->
                                    FilterChip(
                                        selected = learnedFilter == f,
                                        onClick = { learnedFilter = f },
                                        label = {
                                            Text(
                                                when (f) {
                                                    "Belum" -> "Belum Dipelajari"
                                                    "Sudah" -> "Sudah Dipelajari"
                                                    else -> "Semua"
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (topicId == "keluarga") {
                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Struktur Adat Sulang Silima",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.onGoldSoft
                                )
                                Spacer(Modifier.height(6.dp))
                                PakpakContentRepository.sulangSilima.forEach { element ->
                                    Text(
                                        text = element,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = gplColors.onGoldSoftSecondary,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when {
                supportsFlashcard && flashcardMode -> {
                    if (filteredVocab.isEmpty()) {
                        item {
                            GplCenteredContainer {
                                GplEmptyState(
                                    title = "Tidak ada kartu",
                                    message = "Tidak ada kosakata yang cocok dengan pencarianmu."
                                )
                            }
                        }
                    } else {
                        item {
                            GplCenteredContainer {
                                VocabFlashcardDeck(
                                    entries = filteredVocab,
                                    learnedWords = uiState.learnedWords,
                                    favoriteKeys = uiState.favoriteKeys,
                                    itemType = when (topicId) {
                                        "hewan" -> "Hewan"
                                        "angka" -> "Angka"
                                        "keluarga" -> "Keluarga"
                                        else -> "Kosakata"
                                    },
                                    onMarkLearned = onMarkWordLearned,
                                    onToggleFavorite = onToggleFavorite
                                )
                            }
                        }
                    }
                }

                supportsFlashcard -> {
                    if (filteredVocab.isEmpty()) {
                        item {
                            GplCenteredContainer {
                                GplEmptyState(
                                    title = "Tidak ditemukan",
                                    message = "Tidak ada kosakata yang cocok dengan filter atau pencarian."
                                )
                            }
                        }
                    } else {
                        val itemType = when (topicId) {
                            "hewan" -> "Hewan"
                            "angka" -> "Angka"
                            "keluarga" -> "Keluarga"
                            else -> "Kosakata"
                        }
                        items(filteredVocab, key = { "${it.favoriteKey}|${it.pakpak}|${it.indonesia}" }) { entry ->
                            val isLearned = entry.pakpak.trim().lowercase() in uiState.learnedWords
                            GplCenteredContainer {
                                VocabCard(
                                    entry = entry,
                                    isFavorite = entry.favoriteKey in uiState.favoriteKeys,
                                    isLearned = isLearned,
                                    onMarkLearned = { onMarkWordLearned(entry.pakpak, entry.indonesia) },
                                    onToggleFavorite = {
                                        onToggleFavorite(
                                            entry.favoriteKey,
                                            itemType,
                                            entry.pakpak,
                                            entry.indonesia
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                topicId == "tatabahasa" -> {
                    items(PakpakContentRepository.grammarSections, key = { it.title }) { section ->
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.dp, gplColors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = section.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = gplColors.textSecondary
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    section.rules.forEach { rule ->
                                        Text(
                                            text = "• $rule",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textPrimary,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    section.examples.forEach { (pakpak, indo) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = gplColors.surfaceAlt,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = pakpak,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = gplColors.textPrimary
                                                )
                                                Text(
                                                    text = indo,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontStyle = FontStyle.Italic,
                                                    color = gplColors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                topicId == "kalimat" -> {
                    val categories = listOf("Semua") +
                        PakpakContentRepository.simpleSentences.map { it.category }.distinct()
                    item {
                        GplCenteredContainer {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedSentenceCat == cat,
                                        onClick = { selectedSentenceCat = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }
                    val filtered = PakpakContentRepository.simpleSentences.filter { item ->
                        (selectedSentenceCat == "Semua" || item.category == selectedSentenceCat) &&
                            (searchQuery.isBlank() ||
                                item.pakpak.contains(searchQuery, ignoreCase = true) ||
                                item.indonesia.contains(searchQuery, ignoreCase = true))
                    }
                    if (filtered.isEmpty()) {
                        item {
                            GplCenteredContainer {
                                GplEmptyState(
                                    title = "Kalimat tidak ditemukan",
                                    message = "Tidak ada contoh kalimat yang cocok dengan filter atau kata kunci."
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { "${it.category}|${it.pakpak}" }) { sent ->
                            val favKey = "sent:${sent.pakpak.lowercase()}"
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.dp, gplColors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = gplColors.goldSoft
                                                ) {
                                                    Text(
                                                        text = "${sent.category} • ${sent.patternTag}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = gplColors.onGoldSoft,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = sent.pakpak,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = gplColors.textPrimary
                                            )
                                            Text(
                                                text = sent.indonesia,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontStyle = FontStyle.Italic,
                                                color = gplColors.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onToggleFavorite(favKey, "Kalimat", sent.pakpak, sent.indonesia)
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            val isFav = favKey in uiState.favoriteKeys
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = "Simpan kalimat favorit",
                                                tint = if (isFav) gplColors.gold else gplColors.textSecondary
                                            )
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
                    GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.PELAJARAN_DASAR)
                }
            }
        }

        Surface(
            color = gplColors.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, gplColors.border)
        ) {
            GplCenteredContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Button(
                    onClick = { onToggleCompleted(topicId, title) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCompleted) gplColors.success else gplColors.actionContainer,
                        contentColor = if (isCompleted) gplColors.onSuccess else gplColors.onActionContainer
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lesson_complete_button")
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isCompleted -> "Materi Selesai Dipelajari ✓"
                            rewardClaimed -> "Tandai Materi Selesai"
                            else -> "Tandai Materi Selesai (+45 XP)"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabFlashcardDeck(
    entries: List<VocabEntry>,
    learnedWords: Set<String>,
    favoriteKeys: Set<String>,
    itemType: String,
    onMarkLearned: (String, String) -> Unit,
    onToggleFavorite: (String, String, String, String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val entriesKey = remember(entries) { entries.joinToString("|") { it.favoriteKey } }
    var cardIndex by rememberSaveable(entriesKey) { mutableIntStateOf(0) }
    val safeIndex = cardIndex.coerceIn(0, entries.lastIndex)
    val entry = entries[safeIndex]
    var flipped by rememberSaveable(entriesKey) { mutableStateOf(false) }

    val isLearned = entry.pakpak.trim().lowercase() in learnedWords
    val isFav = entry.favoriteKey in favoriteKeys

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kartu ${safeIndex + 1} dari ${entries.size}",
                style = MaterialTheme.typography.labelLarge,
                color = gplColors.brandAccent
            )
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (flipped) gplColors.goldSoft else gplColors.surface
            ),
            border = BorderStroke(1.5.dp, if (flipped) gplColors.gold else gplColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { flipped = !flipped }
                .testTag("vocab_flashcard_card")
        ) {
            AnimatedContent(
                targetState = flipped,
                label = "flashcard_flip",
                modifier = Modifier.fillMaxSize()
            ) { isBack ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Text(
                        text = if (isBack) "ARTI BAHASA INDONESIA" else "KOSAKATA PAKPAK",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBack) gplColors.onGoldSoftSecondary else gplColors.brandAccent
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isBack) entry.indonesia else entry.pakpak,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isBack) gplColors.onGoldSoft else gplColors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = gplColors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ketuk kartu untuk membalik",
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.textSecondary
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    onToggleFavorite(entry.favoriteKey, itemType, entry.pakpak, entry.indonesia)
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = if (isFav) gplColors.gold else gplColors.textSecondary
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isFav) "Tersimpan" else "Simpan")
            }
            Button(
                onClick = { onMarkLearned(entry.pakpak, entry.indonesia) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLearned) gplColors.success else gplColors.actionContainer,
                    contentColor = if (isLearned) gplColors.onSuccess else gplColors.onActionContainer
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(
                    imageVector = if (isLearned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isLearned) "Dipelajari" else "Tandai (+3 XP)")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    flipped = false
                    cardIndex = if (safeIndex > 0) safeIndex - 1 else entries.lastIndex
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Sebelumnya")
            }
            Button(
                onClick = {
                    flipped = false
                    cardIndex = if (safeIndex + 1 < entries.size) safeIndex + 1 else 0
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = gplColors.actionContainer,
                    contentColor = gplColors.onActionContainer
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Berikutnya")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun VocabCard(
    entry: VocabEntry,
    isFavorite: Boolean,
    isLearned: Boolean,
    onMarkLearned: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLearned) gplColors.success.copy(alpha = 0.45f) else gplColors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onMarkLearned)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.pakpak,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gplColors.textPrimary
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.indonesia,
                    style = MaterialTheme.typography.bodyMedium,
                    color = gplColors.textSecondary
                )
            }
            IconButton(
                onClick = onMarkLearned,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isLearned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Tandai kata sudah dipelajari",
                    tint = if (isLearned) gplColors.success else gplColors.textSecondary
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Simpan ke favorit",
                    tint = if (isFavorite) gplColors.gold else gplColors.textSecondary
                )
            }
        }
    }
}
