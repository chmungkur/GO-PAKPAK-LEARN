package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.getValue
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
import com.gopakpak.learn.encyclopedia.model.EncyclopediaArticle
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaArticlesHubScreen(
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onOpenArticle: (articleId: String, resumeSaved: Boolean) -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val manifest = uiState.manifest ?: return@EncyclopediaContentGate
        val categories = remember(manifest) { manifest.categories.sortedBy { it.order } }
        var selectedCategoryId by rememberSaveable { mutableStateOf("ALL") }
        var query by rememberSaveable { mutableStateOf("") }

        val filteredArticles = remember(manifest, selectedCategoryId, query) {
            val q = query.trim().lowercase()
            manifest.articles.filter { article ->
                val matchesCat = selectedCategoryId == "ALL" || article.categoryId == selectedCategoryId
                val matchesQuery = q.isBlank() ||
                    article.title.lowercase().contains(q) ||
                    article.summary.lowercase().contains(q) ||
                    article.categoryName.lowercase().contains(q) ||
                    article.subcategory.lowercase().contains(q) ||
                    article.keyTerms.any { it.lowercase().contains(q) }
                matchesCat && matchesQuery
            }
        }

        val bookmarkIds = remember(uiState.bookmarks) { uiState.bookmarks.map { it.articleId }.toSet() }
        val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.articleId }.toSet() }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_articles_hub_list")
        ) {
            item {
                GplCenteredContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GplSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Cari judul artikel, topik, atau istilah...",
                            modifier = Modifier.testTag("enc_articles_search_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedCategoryId == "ALL",
                                onClick = { selectedCategoryId = "ALL" },
                                label = { Text("Semua (${manifest.articles.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = gplColors.navy,
                                    selectedLabelColor = gplColors.gold
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("enc_articles_filter_ALL")
                            )
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = {
                                        Text(
                                            text = cat.name.substringBefore(" dan ").substringBefore(","),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = gplColors.navy,
                                        selectedLabelColor = gplColors.gold
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("enc_articles_filter_${cat.id}")
                                )
                            }
                        }
                    }
                }
            }

            if (filteredArticles.isEmpty()) {
                item {
                    GplCenteredContainer {
                        GplEmptyState(
                            title = "Artikel Tidak Ditemukan",
                            message = "Tidak ada artikel yang cocok dengan pencarian \"$query\"."
                        )
                    }
                }
            } else {
                items(filteredArticles, key = { it.id }) { article ->
                    val progress = uiState.progressMap[article.id]
                    GplCenteredContainer {
                        ArticleHubCard(
                            article = article,
                            progressPercent = progress?.progressPercent ?: 0,
                            isBookmarked = article.id in bookmarkIds,
                            isFavorite = article.id in favoriteIds,
                            onClick = { onOpenArticle(article.id, false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleHubCard(
    article: EncyclopediaArticle,
    progressPercent: Int,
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
            .testTag("enc_hub_article_card_${article.id}")
    ) {
        Column {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gplColors.goldSoft
                    ) {
                        Text(
                            text = article.categoryName,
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
                    text = article.title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = gplColors.textPrimary
                )

                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                VerificationBadgePill(status = article.verificationStatus)

                if (progressPercent > 0) {
                    GplAnimatedProgressBar(progress = progressPercent / 100f, height = 4.dp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                            text = "~${article.estimatedMinutes} mnt • ${article.sections.size} bagian",
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Baca",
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
