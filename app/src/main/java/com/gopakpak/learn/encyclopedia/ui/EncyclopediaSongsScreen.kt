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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSong
import com.gopakpak.learn.encyclopedia.ui.components.ENCYCLOPEDIA_PUBLIC_SOURCE
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaFontSizeBar
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaPlainTextReferenceCard
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun EncyclopediaSongsListScreen(
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onOpenSong: (songId: String, resumeSaved: Boolean) -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val catalog = uiState.songsCatalog ?: return@EncyclopediaContentGate
        var query by rememberSaveable { mutableStateOf("") }
        var selectedFilter by rememberSaveable { mutableStateOf("Semua") }

        val filters = listOf("Semua", "Legendaris", "Populer", "Festival", "Marga", "Folk Song")
        val filtered = remember(catalog.songs, query, selectedFilter) {
            val q = query.trim().lowercase()
            catalog.songs.filter { song ->
                val matchesFilter = selectedFilter == "Semua" ||
                    song.category.lowercase().contains(selectedFilter.lowercase())
                val matchesQuery = q.isBlank() ||
                    song.title.lowercase().contains(q) ||
                    song.songwriter.lowercase().contains(q) ||
                    song.performer.lowercase().contains(q) ||
                    song.origin.lowercase().contains(q) ||
                    song.summary.lowercase().contains(q)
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
                .testTag("enc_songs_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Catatan Hak Cipta Lagu",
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
                            placeholder = "Cari judul lagu, pencipta, atau penyanyi...",
                            modifier = Modifier.testTag("enc_songs_search_input")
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
                                        .testTag("enc_song_filter_${label.lowercase().replace(" ", "_")}")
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
                            title = "Lagu Tidak Ditemukan",
                            message = "Coba kata kunci atau kategori lagu lainnya."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { song ->
                    GplCenteredContainer {
                        SongListCard(
                            song = song,
                            isBookmarked = song.id in bookmarkIds,
                            isFavorite = song.id in favoriteIds,
                            onClick = { onOpenSong(song.id, false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SongListCard(
    song: EncyclopediaSong,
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
            .testTag("enc_song_card_${song.id}")
    ) {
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
                        text = song.category,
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
                text = song.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = gplColors.brandAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Ciptaan: ${song.songwriter}",
                    style = MaterialTheme.typography.labelMedium,
                    color = gplColors.brandAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = song.summary,
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (song.lyricsAvailable) "Lirik & makna tersedia" else "Info, latar & makna lagu",
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.textSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Buka Lagu",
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

@OptIn(FlowPreview::class, ExperimentalLayoutApi::class)
@Composable
fun EncyclopediaSongReaderScreen(
    songId: String,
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
        val song = uiState.songsCatalog?.songs?.find { it.id == songId }
        if (song == null) {
            GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                GplEmptyState(
                    title = "Lagu Tidak Ditemukan",
                    message = "Entri lagu dengan kode $songId tidak tersedia."
                )
            }
            return@EncyclopediaContentGate
        }

        val recordEntry = remember(song) { song.toBookmarkRecord() }
        val isBookmarked = uiState.bookmarks.any { it.articleId == song.id }
        val isFavorite = uiState.favorites.any { it.articleId == song.id }
        val savedProgress = uiState.progressMap[song.id]
        val listState = rememberLazyListState()
        var showFontSizeBar by rememberSaveable { mutableStateOf(false) }

        val currentSave by rememberUpdatedState(onSaveReadingProgress)
        val currentRecord by rememberUpdatedState(recordEntry)

        LaunchedEffect(song.id) {
            onRecordOpened(recordEntry)
        }

        LaunchedEffect(song.id, resumeFromSaved, savedProgress?.updatedAt) {
            if (resumeFromSaved && savedProgress != null && savedProgress.scrollItemIndex > 0) {
                listState.scrollToItem(savedProgress.scrollItemIndex, savedProgress.scrollItemOffset)
            }
        }

        LaunchedEffect(song.id) {
            snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                .distinctUntilChanged()
                .debounce(350L)
                .collect { (idx, offset) ->
                    if (idx > 0 || offset > 40) {
                        val total = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
                        val pct = (((idx + 1).toFloat() / total) * 100f).toInt().coerceIn(5, 100)
                        currentSave(currentRecord, "song_meaning", "Makna Lagu", idx, offset, pct)
                    }
                }
        }

        DisposableEffect(song.id) {
            onDispose {
                val idx = listState.firstVisibleItemIndex
                val offset = listState.firstVisibleItemScrollOffset
                if (idx > 0 || offset > 40) {
                    val total = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
                    val pct = (((idx + 1).toFloat() / total) * 100f).toInt().coerceIn(5, 100)
                    currentSave(currentRecord, "song_meaning", "Makna Lagu", idx, offset, pct)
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
                    .testTag("enc_song_reader_list")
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
                                    text = "MAKNA LAGU PAKPAK • ${song.category}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold
                                )
                                Text(
                                    text = song.title,
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    modifier = Modifier.testTag("enc_song_reader_title")
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = gplColors.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Pencipta: ${song.songwriter}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = gplColors.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Penyanyi/Grup: ${song.performer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.86f)
                                        )
                                    }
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
                                            text = song.origin,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.86f)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactReaderChip(
                                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        label = if (isBookmarked) "Tersimpan" else "Simpan",
                                        active = isBookmarked,
                                        tag = "song_bookmark_button",
                                        onClick = { onToggleBookmark(recordEntry) }
                                    )
                                    CompactReaderChip(
                                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        label = if (isFavorite) "Favorit" else "Suka",
                                        active = isFavorite,
                                        tag = "song_favorite_button",
                                        onClick = { onToggleFavorite(recordEntry) }
                                    )
                                    CompactReaderChip(
                                        icon = Icons.Rounded.TextFields,
                                        label = "Teks",
                                        active = showFontSizeBar,
                                        tag = "song_font_size_button",
                                        onClick = { showFontSizeBar = !showFontSizeBar }
                                    )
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
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Latar Belakang Lagu",
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.brandAccent
                                )
                                if (song.yearOrEvent.isNotBlank()) {
                                    Text(
                                        text = song.yearOrEvent,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = gplColors.gold
                                    )
                                }
                                song.background.forEach { para ->
                                    Text(
                                        text = para,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = gplColors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (song.lyricsAvailable && song.lyricsText.isNotBlank()) {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surfaceAlt),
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
                                            imageVector = Icons.Rounded.Lyrics,
                                            contentDescription = "Teks Lagu",
                                            tint = gplColors.gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Teks Lagu & Terjemahan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = gplColors.textPrimary
                                        )
                                    }
                                    Text(
                                        text = song.lyricsText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = gplColors.textPrimary
                                    )
                                    if (song.translationText.isNotBlank()) {
                                        Text(
                                            text = "Terjemahan Bahasa Indonesia",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = gplColors.brandAccent
                                        )
                                        Text(
                                            text = song.translationText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        GplCenteredContainer {
                            EncyclopediaEditorialNoteCard(
                                title = "Status Lirik & Perlindungan Hak Cipta",
                                body = song.copyrightNotice.ifBlank {
                                    "Lirik penuh tidak ditampilkan demi menghormati hak cipta pencipta. Halaman ini menyajikan latar belakang, penjelasan isi, istilah Pakpak, dan makna lagu."
                                },
                                isWarning = true
                            )
                        }
                    }
                    if (song.translationText.isNotBlank()) {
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
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Terjemahan & Penjelasan Istilah Pakpak",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = gplColors.brandAccent
                                        )
                                        Text(
                                            text = song.translationText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (song.stanzaHighlights.isNotEmpty()) {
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
                                    Text(
                                        text = "Sorotan Isi & Terjemahan Makna",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = gplColors.brandAccent
                                    )
                                    song.stanzaHighlights.forEach { highlight ->
                                        Text(
                                            text = "• $highlight",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (song.meaningAndMessage.isNotEmpty()) {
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
                                    Text(
                                        text = "Makna & Pesan Lagu",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = gplColors.onGoldSoft
                                    )
                                    song.meaningAndMessage.forEach { msg ->
                                        Text(
                                            text = "• $msg",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.onGoldSoftSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    GplCenteredContainer {
                        EncyclopediaPlainTextReferenceCard(
                            references = listOf(song.sourceLabel.ifBlank { ENCYCLOPEDIA_PUBLIC_SOURCE })
                        )
                    }
                }
            }
        }
    }
}
