package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.ui.components.formatEncyclopediaTimestamp
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaLibraryScreen(
    initialTab: Int = 0,
    uiState: EncyclopediaUiState,
    onOpenArticle: (articleId: String, resumeSaved: Boolean) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val gplColors = LocalGplColors.current
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showClearDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "Tersimpan (${uiState.bookmarks.size})",
        "Favorit (${uiState.favorites.size})",
        "Riwayat (${uiState.history.size})"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = gplColors.surface,
            contentColor = gplColors.brandAccent
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("enc_library_tab_$index")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (uiState.bookmarks.isEmpty()) {
                    GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                        GplEmptyState(
                            title = "Belum Ada Bookmark",
                            message = "Simpan artikel saat membaca agar Anda dapat melanjutkan langsung dari bagian terakhir."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.bookmarks, key = { it.articleId }) { item ->
                            val progress = uiState.progressMap[item.articleId]
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.dp, gplColors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenArticle(item.articleId, true) }
                                        .testTag("enc_bookmark_card_${item.articleId}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.categoryName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.brandAccent
                                                )
                                                Text(
                                                    text = item.title,
                                                    fontFamily = LoraFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = gplColors.textPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveBookmark(item.articleId) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("enc_remove_bookmark_${item.articleId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.BookmarkRemove,
                                                    contentDescription = "Hapus bookmark",
                                                    tint = gplColors.textSecondary
                                                )
                                            }
                                        }
                                        if (progress != null && progress.progressPercent > 0) {
                                            Text(
                                                text = "Lanjutkan di: ${progress.lastSectionTitle} (${progress.progressPercent}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = gplColors.textSecondary
                                            )
                                            GplAnimatedProgressBar(
                                                progress = progress.progressPercent / 100f,
                                                height = 5.dp
                                            )
                                        }
                                        Text(
                                            text = "Disimpan: ${formatEncyclopediaTimestamp(item.savedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (uiState.favorites.isEmpty()) {
                    GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                        GplEmptyState(
                            icon = Icons.Rounded.Favorite,
                            title = "Belum Ada Artikel Favorit",
                            message = "Tandai artikel favorit Anda dengan ikon hati untuk akses cepat topik yang disukai."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.favorites, key = { it.articleId }) { item ->
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.dp, gplColors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenArticle(item.articleId, false) }
                                        .testTag("enc_favorite_card_${item.articleId}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.categoryName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.brandAccent
                                                )
                                                Text(
                                                    text = item.title,
                                                    fontFamily = LoraFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = gplColors.textPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveFavorite(item.articleId) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("enc_remove_favorite_${item.articleId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Favorite,
                                                    contentDescription = "Hapus dari favorit",
                                                    tint = gplColors.error
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Difavoritkan: ${formatEncyclopediaTimestamp(item.favoritedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (uiState.history.isEmpty()) {
                    GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                        GplEmptyState(
                            icon = Icons.Rounded.History,
                            title = "Riwayat Bacaan Kosong",
                            message = "Artikel Ensiklopedia yang Anda buka dan baca akan tercatat di sini."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            GplCenteredContainer {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${uiState.history.size} artikel terakhir dibaca",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = gplColors.textSecondary
                                    )
                                    TextButton(
                                        onClick = { showClearDialog = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("enc_clear_history_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = "Hapus semua riwayat",
                                            tint = gplColors.error
                                        )
                                        Text(" Hapus Semua", color = gplColors.error)
                                    }
                                }
                            }
                        }

                        items(uiState.history, key = { it.articleId }) { item ->
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.dp, gplColors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenArticle(item.articleId, true) }
                                        .testTag("enc_history_card_${item.articleId}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.categoryName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.brandAccent
                                                )
                                                Text(
                                                    text = item.title,
                                                    fontFamily = LoraFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = gplColors.textPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteHistoryItem(item.articleId) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("enc_delete_history_${item.articleId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Hapus item riwayat",
                                                    tint = gplColors.textSecondary
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Posisi terakhir: ${item.lastSectionTitle} • ${item.progressPercent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textSecondary
                                        )
                                        GplAnimatedProgressBar(
                                            progress = item.progressPercent / 100f,
                                            height = 4.dp
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Terakhir dibaca: ${formatEncyclopediaTimestamp(item.lastReadAt)}",
                                            style = MaterialTheme.typography.labelSmall,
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
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus Semua Riwayat Bacaan?") },
            text = {
                Text("Daftar riwayat bacaan Ensiklopedia akan dikosongkan. Bookmark dan artikel favorit Anda tetap tersimpan.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("enc_confirm_clear_history")
                ) {
                    Text("Hapus", color = gplColors.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Batal")
                }
            }
        )
    }
}
