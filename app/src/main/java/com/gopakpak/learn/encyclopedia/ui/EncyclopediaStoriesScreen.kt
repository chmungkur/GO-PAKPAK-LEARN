package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.EncyclopediaArticle
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStory
import com.gopakpak.learn.encyclopedia.ui.components.ENCYCLOPEDIA_PUBLIC_SOURCE
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaFontSizeBar
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaPlainTextReferenceCard
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun EncyclopediaStoriesListScreen(
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onOpenStory: (storyId: String, resumeSaved: Boolean) -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val catalog = uiState.storiesCatalog ?: return@EncyclopediaContentGate
        var query by rememberSaveable { mutableStateOf("") }
        var selectedFilter by rememberSaveable { mutableStateOf("Semua") }

        val filters = listOf("Semua", "Legenda", "Cerita Rakyat", "Tradisi Lisan", "Catatan Sejarah")
        val filtered = remember(catalog.stories, query, selectedFilter) {
            val q = query.trim().lowercase()
            catalog.stories.filter { story ->
                val matchesFilter = selectedFilter == "Semua" ||
                    story.classification.lowercase().contains(selectedFilter.lowercase())
                val matchesQuery = q.isBlank() ||
                    story.title.lowercase().contains(q) ||
                    story.summary.lowercase().contains(q) ||
                    story.originAndSetting.lowercase().contains(q) ||
                    story.characters.any { it.lowercase().contains(q) }
                matchesFilter && matchesQuery
            }
        }
        val bookmarkIds = remember(uiState.bookmarks) { uiState.bookmarks.map { it.articleId }.toSet() }
        val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.articleId }.toSet() }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_stories_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Tentang Cerita Pakpak (Sukut-sukuten)",
                        body = catalog.editorialNote,
                        isWarning = false
                    )
                }
            }
            item {
                GplCenteredContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GplSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Cari judul cerita, tokoh, atau daerah...",
                            modifier = Modifier.testTag("enc_stories_search_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            filters.forEach { label ->
                                FilterChip(
                                    selected = selectedFilter == label,
                                    onClick = { selectedFilter = label },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = gplColors.navy,
                                        selectedLabelColor = gplColors.gold
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("enc_story_filter_${label.lowercase().replace(" ", "_")}")
                                )
                            }
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    GplCenteredContainer {
                        GplEmptyState(
                            title = "Cerita Tidak Ditemukan",
                            message = "Coba ubah kata kunci atau pilih kategori cerita lainnya."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { story ->
                    GplCenteredContainer {
                        StoryListCard(
                            story = story,
                            isBookmarked = story.id in bookmarkIds,
                            isFavorite = story.id in favoriteIds,
                            onClick = { onOpenStory(story.id, false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryListCard(
    story: EncyclopediaStory,
    isBookmarked: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("enc_story_card_${story.id}")
    ) {
        Column {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gplColors.goldSoft
                    ) {
                        Text(
                            text = story.classification,
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.onGoldSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isBookmarked) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "Tersimpan",
                                tint = gplColors.gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Favorit",
                                tint = gplColors.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Text(
                    text = story.title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = gplColors.textPrimary
                )
                Text(
                    text = story.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = gplColors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "~${story.estimatedMinutes} mnt baca",
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Baca Cerita",
                            style = MaterialTheme.typography.labelLarge,
                            color = gplColors.brandAccent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = gplColors.brandAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(FlowPreview::class, ExperimentalLayoutApi::class)
@Composable
fun EncyclopediaStoryReaderScreen(
    storyId: String,
    resumeFromSaved: Boolean = false,
    uiState: EncyclopediaUiState,
    fontScalePreset: Int,
    onSetFontScalePreset: (Int) -> Unit,
    onRetryLoad: () -> Unit,
    onToggleBookmark: (EncyclopediaArticle) -> Unit,
    onToggleFavorite: (EncyclopediaArticle) -> Unit,
    onRecordOpened: (EncyclopediaArticle) -> Unit,
    onSaveReadingProgress: (EncyclopediaArticle, String, String, Int, Int, Int) -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val story = uiState.storiesCatalog?.stories?.find { it.id == storyId }
        if (story == null) {
            GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                GplEmptyState(
                    title = "Cerita Tidak Ditemukan",
                    message = "Cerita dengan kode $storyId tidak tersedia."
                )
            }
            return@EncyclopediaContentGate
        }

        val recordEntry = remember(story) { story.toBookmarkRecord() }
        val isBookmarked = uiState.bookmarks.any { it.articleId == story.id }
        val isFavorite = uiState.favorites.any { it.articleId == story.id }
        val savedProgress = uiState.progressMap[story.id]
        val listState = rememberLazyListState()
        var showFontSizeBar by rememberSaveable { mutableStateOf(false) }

        val currentSave by rememberUpdatedState(onSaveReadingProgress)
        val currentRecord by rememberUpdatedState(recordEntry)

        LaunchedEffect(story.id) {
            onRecordOpened(recordEntry)
        }

        LaunchedEffect(story.id, resumeFromSaved, savedProgress?.updatedAt) {
            if (resumeFromSaved && savedProgress != null && savedProgress.scrollItemIndex > 0) {
                listState.scrollToItem(savedProgress.scrollItemIndex, savedProgress.scrollItemOffset)
            }
        }

        LaunchedEffect(story.id) {
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .debounce(350L)
                .collect { (idx, offset) ->
                    if (idx > 0 || offset > 40) {
                        val total = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
                        val pct = (((idx + 1).toFloat() / total) * 100f).toInt().coerceIn(5, 100)
                        currentSave(currentRecord, "story_body", "Isi Cerita", idx, offset, pct)
                    }
                }
        }

        DisposableEffect(story.id) {
            onDispose {
                val idx = listState.firstVisibleItemIndex
                val offset = listState.firstVisibleItemScrollOffset
                if (idx > 0 || offset > 40) {
                    val total = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
                    val pct = (((idx + 1).toFloat() / total) * 100f).toInt().coerceIn(5, 100)
                    currentSave(currentRecord, "story_body", "Isi Cerita", idx, offset, pct)
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            if (showFontSizeBar) {
                GplCenteredContainer(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    EncyclopediaFontSizeBar(
                        fontScalePreset = fontScalePreset,
                        onSetFontScalePreset = onSetFontScalePreset
                    )
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("enc_story_reader_list")
            ) {
                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "CERITA PAKPAK • ${story.classification}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold
                                )
                                Text(
                                    text = story.title,
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    modifier = Modifier.testTag("enc_story_reader_title")
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = gplColors.gold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = story.originAndSetting,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.86f)
                                    )
                                }
                                VerificationBadgePill(status = story.verificationStatus)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactReaderChip(
                                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        label = if (isBookmarked) "Tersimpan" else "Simpan",
                                        active = isBookmarked,
                                        tag = "story_bookmark_button",
                                        onClick = { onToggleBookmark(recordEntry) }
                                    )
                                    CompactReaderChip(
                                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        label = if (isFavorite) "Favorit" else "Suka",
                                        active = isFavorite,
                                        tag = "story_favorite_button",
                                        onClick = { onToggleFavorite(recordEntry) }
                                    )
                                    CompactReaderChip(
                                        icon = Icons.Rounded.TextFields,
                                        label = "Teks",
                                        active = showFontSizeBar,
                                        tag = "story_font_size_button",
                                        onClick = { showFontSizeBar = !showFontSizeBar }
                                    )
                                }
                            }
                        }
                    }
                }

                if (story.characters.isNotEmpty()) {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.dp, gplColors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = "Tokoh Cerita",
                                            tint = gplColors.gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Tokoh-Tokoh dalam Kisah",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = gplColors.textPrimary
                                        )
                                    }
                                    story.characters.forEach { character ->
                                        Text(
                                            text = "• $character",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.dp, gplColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Kisah & Penuturan",
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.brandAccent
                                )
                                story.narrative.forEach { paragraph ->
                                    Text(
                                        text = paragraph,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = gplColors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (story.culturalMeaning.isNotEmpty()) {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = "Makna dan Nilai",
                                            tint = gplColors.onGoldSoft,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Makna & Nilai Budaya",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = gplColors.onGoldSoft
                                        )
                                    }
                                    story.culturalMeaning.forEach { meaning ->
                                        Text(
                                            text = "• $meaning",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.onGoldSoftSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (story.statusNote.isNotBlank()) {
                    item {
                        GplCenteredContainer {
                            EncyclopediaEditorialNoteCard(
                                title = "Klasifikasi & Catatan Tradisi Lisan",
                                body = story.statusNote,
                                isWarning = true
                            )
                        }
                    }
                }

                item {
                    GplCenteredContainer {
                        EncyclopediaPlainTextReferenceCard(
                            references = listOf(story.sourceLabel.ifBlank { ENCYCLOPEDIA_PUBLIC_SOURCE })
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactReaderChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) gplColors.gold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) gplColors.gold else Color.White.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .testTag(tag)
    ) {
        OutlinedButton(
            onClick = onClick,
            border = null,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) gplColors.gold else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}
