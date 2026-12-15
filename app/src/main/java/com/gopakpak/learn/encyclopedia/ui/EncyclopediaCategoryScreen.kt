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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaCategoryScreen(
    categoryId: String,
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
        val category = remember(manifest, categoryId) {
            manifest.categories.find { it.id == categoryId }
        }
        val articles = remember(manifest, categoryId) {
            manifest.articles.filter { it.categoryId == categoryId }
        }
        val bookmarkIds = remember(uiState.bookmarks) {
            uiState.bookmarks.map { it.articleId }.toSet()
        }
        val favoriteIds = remember(uiState.favorites) {
            uiState.favorites.map { it.articleId }.toSet()
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (category != null) {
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = gplColors.gold.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "KATEGORI ${category.order.toString().padStart(2, '0')} DARI 13",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gplColors.gold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = category.name,
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                                Text(
                                    text = category.shortDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                    }
                }
            }

            if (articles.isEmpty()) {
                item {
                    GplCenteredContainer {
                        GplEmptyState(
                            title = "Belum Ada Artikel",
                            message = "Kategori ini belum memiliki artikel tersimpan."
                        )
                    }
                }
            } else {
                items(articles, key = { it.id }) { article ->
                    val progress = uiState.progressMap[article.id]
                    val isBookmarked = article.id in bookmarkIds
                    val isFavorite = article.id in favoriteIds

                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.dp, gplColors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenArticle(article.id, false) }
                                .testTag("enc_article_card_${article.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${article.id} • ${article.subcategory}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gplColors.brandAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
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

                                if (progress != null && progress.progressPercent > 0) {
                                    Spacer(Modifier.height(2.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Progres baca: ${progress.progressPercent}% (${progress.lastSectionTitle})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        GplAnimatedProgressBar(
                                            progress = progress.progressPercent / 100f,
                                            height = 5.dp
                                        )
                                    }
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
                                            text = "~${article.estimatedMinutes} menit • ${article.sections.size} bagian",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Baca Artikel",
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
            }
        }
    }
}
