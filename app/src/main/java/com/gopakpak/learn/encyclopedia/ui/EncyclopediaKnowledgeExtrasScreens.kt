package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.ArchiveItem
import com.gopakpak.learn.encyclopedia.model.GlossaryTerm
import com.gopakpak.learn.encyclopedia.model.OralTraditionItem
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaGlossaryScreen(
    focusTermId: String? = null,
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit
) {
    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val supporting = uiState.supporting ?: return@EncyclopediaContentGate
        var query by rememberSaveable { mutableStateOf("") }
        val filtered = remember(query, supporting.glossaryTerms) {
            val sorted = supporting.glossaryTerms.sortedBy { it.term.lowercase() }
            val q = query.trim().lowercase()
            if (q.isBlank()) sorted
            else sorted.filter {
                it.term.lowercase().contains(q) ||
                    it.meaning.lowercase().contains(q) ||
                    it.usageExplanation.lowercase().contains(q) ||
                    it.examplesOrVariants.lowercase().contains(q)
            }
        }
        val listState = rememberLazyListState()

        LaunchedEffect(focusTermId, filtered.size) {
            if (!focusTermId.isNullOrBlank()) {
                val idx = filtered.indexOfFirst { it.id == focusTermId }
                if (idx >= 0) {
                    listState.scrollToItem(idx + 1)
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_glossary_list")
        ) {
            item {
                GplCenteredContainer {
                    GplSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Cari istilah atau arti dalam Glosarium..."
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    GplCenteredContainer {
                        GplEmptyState(
                            title = "Istilah Tidak Ditemukan",
                            message = "Tidak ada istilah glosarium yang cocok dengan \"$query\"."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { term ->
                    GplCenteredContainer {
                        GlossaryTermCard(term = term)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossaryTermCard(term: GlossaryTerm) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_glossary_card_${term.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = term.term,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = gplColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = term.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.textSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = gplColors.goldSoft
            ) {
                Text(
                    text = term.meaning,
                    style = MaterialTheme.typography.labelLarge,
                    color = gplColors.onGoldSoft,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = term.usageExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textPrimary
            )
            LabeledInfoRow("Contoh / Variasi", term.examplesOrVariants)
            LabeledInfoRow("Referensi", term.reference)
        }
    }
}

@Composable
fun EncyclopediaOralTraditionsScreen(
    focusItemId: String? = null,
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit
) {
    val gplColors = LocalGplColors.current
    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val supporting = uiState.supporting ?: return@EncyclopediaContentGate
        val kinds = remember(supporting.oralTraditions) {
            listOf("Semua") + supporting.oralTraditions.map { it.kind }.distinct()
        }
        var selectedKind by rememberSaveable { mutableStateOf("Semua") }
        val filtered = remember(selectedKind, supporting.oralTraditions) {
            if (selectedKind == "Semua") supporting.oralTraditions
            else supporting.oralTraditions.filter { it.kind == selectedKind }
        }
        val listState = rememberLazyListState()

        LaunchedEffect(focusItemId, filtered.size) {
            if (!focusItemId.isNullOrBlank()) {
                val idx = filtered.indexOfFirst { it.id == focusItemId }
                if (idx >= 0) {
                    listState.scrollToItem(idx + 2)
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_oral_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Cerita Rakyat & Tradisi Lisan",
                        body = "Entri membedakan jelas antara cerita tutur/legenda, antologi Balai Bahasa yang baru terverifikasi judulnya, dan tradisi lisan yang telah tervalidasi.",
                        isWarning = false
                    )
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
                        kinds.forEach { kind ->
                            FilterChip(
                                selected = selectedKind == kind,
                                onClick = { selectedKind = kind },
                                label = { Text(kind) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = gplColors.navy,
                                    selectedLabelColor = gplColors.gold
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
            items(filtered, key = { it.id }) { item ->
                GplCenteredContainer {
                    OralTraditionCard(item = item)
                }
            }
        }
    }
}

@Composable
private fun OralTraditionCard(item: OralTraditionItem) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_oral_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gplColors.goldSoft
                ) {
                    Text(
                        text = item.kind,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.onGoldSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = item.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.textSecondary
                )
            }
            Text(
                text = item.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textPrimary
            )
            LabeledInfoRow("Wilayah & Sumber Pencatatan", item.regionAndSource)
            VerificationBadgePill(status = item.verificationStatus)
        }
    }
}

@Composable
fun EncyclopediaArchivesReferencesScreen(
    initialTab: Int = 0,
    focusId: String? = null,
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit
) {
    val gplColors = LocalGplColors.current
    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val supporting = uiState.supporting ?: return@EncyclopediaContentGate
        var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
        val tabs = listOf(
            "Arsip Sejarah (${supporting.archives.size})",
            "Pusat Referensi (${supporting.references.size})"
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = gplColors.surface,
                contentColor = gplColors.brandAccent
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("enc_archive_ref_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0) {
                val archiveListState = rememberLazyListState()
                LaunchedEffect(focusId, selectedTab, supporting.archives.size) {
                    if (selectedTab == 0 && !focusId.isNullOrBlank()) {
                        val idx = supporting.archives.indexOfFirst { it.id == focusId }
                        if (idx >= 0) {
                            archiveListState.scrollToItem(idx)
                        }
                    }
                }
                LazyColumn(
                    state = archiveListState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("enc_archive_list")
                ) {
                    items(supporting.archives, key = { it.id }) { archive ->
                        GplCenteredContainer {
                            ArchiveCard(archive = archive)
                        }
                    }
                }
            } else {
                val refListState = rememberLazyListState()
                LaunchedEffect(focusId, selectedTab, supporting.references.size) {
                    if (selectedTab == 1 && !focusId.isNullOrBlank()) {
                        val idx = supporting.references.indexOfFirst { it.id == focusId }
                        if (idx >= 0) {
                            refListState.scrollToItem(idx + 2)
                        }
                    }
                }
                LazyColumn(
                    state = refListState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("enc_reference_list")
                ) {
                    item {
                        GplCenteredContainer {
                            EncyclopediaEditorialNoteCard(
                                title = "Pusat Referensi • Sumber: Google.com",
                                body = "Pada halaman baca utama, sumber ditulis ringkas sebagai Sumber: Google.com. Arsip bibliografi teks biasa bebas tautan di bawah ini dipertahankan untuk dokumentasi offline.",
                                isWarning = false
                            )
                        }
                    }
                    item {
                        GplCenteredContainer {
                            Text(
                                text = "${supporting.references.size} Sumber Terinventarisasi",
                                style = MaterialTheme.typography.titleMedium,
                                color = gplColors.textPrimary
                            )
                        }
                    }
                    itemsIndexed(supporting.references, key = { _, ref -> ref.id }) { index, ref ->
                        GplCenteredContainer {
                            val isFocused = ref.id == focusId
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(
                                    width = if (isFocused) 1.5.dp else 1.dp,
                                    color = if (isFocused) gplColors.gold else gplColors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("enc_reference_card_${ref.id}")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = gplColors.brandAccent
                                    )
                                    Text(
                                        text = "[${ref.id}] ${ref.citation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.textSecondary,
                                        modifier = Modifier.weight(1f)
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

@Composable
private fun ArchiveCard(archive: ArchiveItem) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_archive_card_${archive.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = archive.id,
                style = MaterialTheme.typography.labelSmall,
                color = gplColors.brandAccent
            )
            Text(
                text = archive.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Text(
                text = archive.description,
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textPrimary
            )
            VerificationBadgePill(status = archive.verificationStatus)
        }
    }
}
