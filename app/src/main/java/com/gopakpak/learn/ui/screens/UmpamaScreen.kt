package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.R
import com.gopakpak.learn.UmpamaItem
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplNativeAd
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily
import com.gopakpak.learn.ui.viewmodel.GplUiState

@Composable
fun UmpamaScreen(
    dailyOnlyInitial: Boolean,
    uiState: GplUiState,
    onToggleFavorite: (key: String, type: String, title: String, subtitle: String) -> Unit,
    onLogUmpamaRead: (UmpamaItem) -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val allItems = remember(context) { PakpakContentRepository.getUmpamaList(context) }
    val todayItem = remember(context) { PakpakContentRepository.getTodayUmpama(context) }

    var showDailyOnly by rememberSaveable(dailyOnlyInitial) { mutableStateOf(dailyOnlyInitial) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedItem = remember(allItems, selectedItemId) {
        selectedItemId?.let { id -> allItems.find { it.id == id } }
    }

    val visibleList = remember(allItems, todayItem, showDailyOnly, searchQuery) {
        val base = if (showDailyOnly && todayItem != null) listOf(todayItem) else allItems
        if (searchQuery.isBlank()) base
        else base.filter {
            it.pakpak.contains(searchQuery, ignoreCase = true) ||
                it.artiIndonesia.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_culture_badge),
                            contentDescription = "Ilustrasi kearifan budaya Pakpak",
                            contentScale = ContentScale.Crop,
                            alpha = 0.25f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            gplColors.navy.copy(alpha = 0.65f),
                                            gplColors.navy.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "🌾 Khazanah Sastra Lisan Pakpak",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Umpama & Kearifan Leluhur",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${allItems.size} peribahasa tradisional penuh makna nasihat kehidupan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = !showDailyOnly,
                        onClick = { showDailyOnly = false },
                        label = { Text("Semua Umpama (${allItems.size})") },
                        modifier = Modifier.testTag("umpama_filter_all")
                    )
                    FilterChip(
                        selected = showDailyOnly,
                        onClick = { showDailyOnly = true },
                        label = { Text("Pilihan Hari Ini") },
                        modifier = Modifier.testTag("umpama_filter_daily")
                    )
                }
                if (!showDailyOnly) {
                    Spacer(Modifier.height(8.dp))
                    GplSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari umpama atau makna..."
                    )
                }
            }
        }

        if (visibleList.isEmpty()) {
            item {
                GplCenteredContainer {
                    GplEmptyState(
                        title = "Umpama tidak ditemukan",
                        message = "Coba kata kunci lain untuk menjelajahi khazanah umpama."
                    )
                }
            }
        } else {
            items(visibleList, key = { it.id }) { item ->
                val favKey = "umpama:${item.id}"
                val isFav = favKey in uiState.favoriteKeys
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(
                            1.dp,
                            if (todayItem?.id == item.id) gplColors.gold else gplColors.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedItemId = item.id }
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (todayItem?.id == item.id) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = gplColors.goldSoft
                                    ) {
                                        Text(
                                            text = "✨ Umpama Hari Ini",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.onGoldSoft,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    text = "“${item.pakpak}”",
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.textPrimary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = item.artiIndonesia,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = gplColors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    onToggleFavorite(favKey, "Umpama", item.pakpak, item.artiIndonesia)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Simpan umpama favorit",
                                    tint = if (isFav) gplColors.gold else gplColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (
            showDailyOnly &&
            todayItem != null &&
            searchQuery.isBlank() &&
            visibleList.size == 1 &&
            visibleList.first().id == todayItem.id
        ) {
            item(key = "umpama_daily_native_ad") {
                GplCenteredContainer {
                    GplNativeAd()
                }
            }
        }
    }

    selectedItem?.let { item ->
        val isCompleted = "umpama:${item.id}" in uiState.completedContentKeys
        AlertDialog(
            onDismissRequest = { selectedItemId = null },
            containerColor = gplColors.surface,
            title = {
                Text(
                    text = "Makna Umpama",
                    style = MaterialTheme.typography.titleLarge,
                    color = gplColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "“${item.pakpak}”",
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.titleMedium,
                        color = gplColors.textPrimary
                    )
                    Text(
                        text = item.artiIndonesia,
                        style = MaterialTheme.typography.bodyLarge,
                        color = gplColors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isCompleted,
                    onClick = {
                        onLogUmpamaRead(item)
                        selectedItemId = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(if (isCompleted) "Sudah Dipahami ✓" else "Tandai Dipahami (+10 XP)")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedItemId = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}
