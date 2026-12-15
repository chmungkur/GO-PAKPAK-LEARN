package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.MargaRecord
import com.gopakpak.learn.encyclopedia.model.SuakProfile
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplSearchBar
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaSuakScreen(
    focusSuakId: String? = null,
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
        val listState = rememberLazyListState()

        LaunchedEffect(focusSuakId, supporting.suakProfiles.size) {
            if (!focusSuakId.isNullOrBlank()) {
                val idx = supporting.suakProfiles.indexOfFirst { it.id == focusSuakId }
                if (idx >= 0) {
                    listState.scrollToItem(idx + 1)
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_suak_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Lima Suak Pakpak (Pakpak Silima Suak)",
                        body = supporting.suakEditorialNote,
                        isWarning = false
                    )
                }
            }
            itemsIndexed(supporting.suakProfiles, key = { _, item -> item.id }) { index, suak ->
                GplCenteredContainer {
                    SuakProfileCard(number = index + 1, suak = suak)
                }
            }
        }
    }
}

@Composable
private fun SuakProfileCard(number: Int, suak: SuakProfile) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_suak_card_${suak.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gplColors.navy
                ) {
                    Text(
                        text = "SUAK 0$number • ${suak.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.gold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                VerificationBadgePill(status = suak.verificationStatus)
            }

            Text(
                text = suak.name,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = gplColors.textPrimary
            )

            LabeledInfoRow("Wilayah & Komunitas", suak.regionAndCommunity)
            LabeledInfoRow("Marga Terkait", suak.associatedMarga)
            if (suak.languageAndCulture.isNotBlank()) {
                LabeledInfoRow("Bahasa, Dialek & Regulasi", suak.languageAndCulture)
            }
            if (suak.culinaryAndLocalKnowledge.isNotBlank()) {
                LabeledInfoRow("Kuliner & Pengetahuan Lokal", suak.culinaryAndLocalKnowledge)
            }
            if (suak.figuresAndHistory.isNotBlank()) {
                LabeledInfoRow("Tokoh & Catatan Sejarah", suak.figuresAndHistory)
            }
            if (suak.limitations.isNotBlank()) {
                LabeledInfoRow("Batasan Verifikasi", suak.limitations)
            }
        }
    }
}

@Composable
fun EncyclopediaMargaScreen(
    focusMargaId: String? = null,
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
        val filtered = remember(query, supporting.margaRecords) {
            val q = query.trim().lowercase()
            if (q.isBlank()) supporting.margaRecords
            else supporting.margaRecords.filter { rec ->
                rec.nameAndVariants.lowercase().contains(q) ||
                    rec.associatedSuak.lowercase().contains(q) ||
                    rec.mainRegion.lowercase().contains(q) ||
                    rec.documentedFigures.lowercase().contains(q)
            }
        }
        val listState = rememberLazyListState()

        LaunchedEffect(focusMargaId, filtered.size) {
            if (!focusMargaId.isNullOrBlank()) {
                val idx = filtered.indexOfFirst { it.id == focusMargaId }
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
                .testTag("enc_marga_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Catatan & Batasan Dokumentasi Marga",
                        body = supporting.margaEditorialWarning,
                        isWarning = true
                    )
                }
            }
            item {
                GplCenteredContainer {
                    GplSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Saring nama marga, Suak, atau wilayah..."
                    )
                }
            }
            if (filtered.isEmpty()) {
                item {
                    GplCenteredContainer {
                        GplEmptyState(
                            title = "Marga Tidak Ditemukan",
                            message = "Tidak ada entri marga yang cocok dengan filter \"$query\"."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { marga ->
                    GplCenteredContainer {
                        MargaRecordCard(marga = marga)
                    }
                }
            }
        }
    }
}

@Composable
private fun MargaRecordCard(marga: MargaRecord) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_marga_card_${marga.id}")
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
                Text(
                    text = marga.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.brandAccent
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gplColors.goldSoft
                ) {
                    Text(
                        text = "Suak: ${marga.associatedSuak}",
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.onGoldSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = marga.nameAndVariants,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            LabeledInfoRow("Wilayah Persebaran Utama", marga.mainRegion)
            LabeledInfoRow("Keterangan Kekerabatan", marga.kinshipAndDocumentation)
            LabeledInfoRow("Asal-Usul Menurut Sumber", marga.originAccordingToSource)
            LabeledInfoRow("Tokoh Terdokumentasi", marga.documentedFigures)
            LabeledInfoRow("Rujukan & Status", marga.referenceAndStatus)
        }
    }
}

@Composable
internal fun LabeledInfoRow(label: String, value: String) {
    val gplColors = LocalGplColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = gplColors.brandAccent
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = gplColors.textSecondary
        )
    }
}
