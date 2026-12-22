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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchResult
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchScope
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchTarget
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncyclopediaSearchScreen(
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onQueryChange: (String) -> Unit,
    onScopeChange: (EncyclopediaSearchScope) -> Unit,
    onSelectResult: (EncyclopediaSearchTarget) -> Unit
) {
    val gplColors = LocalGplColors.current
    val suggestedQueries = listOf(
        "Sulang Silima",
        "Pelleng",
        "Nantampuk Emmas",
        "Cikala Le Pongpong",
        "Simsim",
        "Mejan",
        "Lobat",
        "Kemenyan"
    )

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GplCenteredContainer {
                GplSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onQueryChange,
                    placeholder = "Cari artikel, cerita, lagu, marga, FAQ...",
                    modifier = Modifier.testTag("enc_search_input")
                )
            }

            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    EncyclopediaSearchScope.entries.forEach { scope ->
                        val selected = uiState.searchScope == scope
                        FilterChip(
                            selected = selected,
                            onClick = { onScopeChange(scope) },
                            label = { Text(scope.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = gplColors.navy,
                                selectedLabelColor = gplColors.gold
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("enc_scope_${scope.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.searchQuery.isBlank()) {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Kata Kunci Populer",
                                style = MaterialTheme.typography.titleSmall,
                                color = gplColors.textPrimary
                            )
                            Text(
                                text = "Pencarian berjalan 100% offline dan menjangkau seluruh artikel, Cerita Pakpak, Makna Lagu Pakpak, FAQ, Lima Suak, marga, timeline, glosarium, tradisi lisan, serta arsip.",
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                suggestedQueries.forEach { keyword ->
                                    SuggestionChip(
                                        onClick = { onQueryChange(keyword) },
                                        label = { Text(keyword) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (uiState.searchResults.isEmpty()) {
                GplCenteredContainer {
                    GplEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "Hasil Tidak Ditemukan",
                        message = "Tidak ada entri yang cocok untuk \"${uiState.searchQuery}\" pada cakupan ${uiState.searchScope.label}."
                    )
                }
            } else {
                GplCenteredContainer {
                    Text(
                        text = "${uiState.searchResults.size} hasil ditemukan",
                        style = MaterialTheme.typography.labelMedium,
                        color = gplColors.textSecondary
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("enc_search_list")
                ) {
                    items(uiState.searchResults, key = { it.key }) { result ->
                        GplCenteredContainer {
                            SearchResultCard(
                                result = result,
                                onClick = { onSelectResult(result.target) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: EncyclopediaSearchResult,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("enc_search_result_${result.key}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gplColors.goldSoft
                ) {
                    Text(
                        text = result.categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.onGoldSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = result.title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    color = gplColors.textPrimary
                )
                Text(
                    text = result.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Buka hasil",
                tint = gplColors.gold
            )
        }
    }
}
