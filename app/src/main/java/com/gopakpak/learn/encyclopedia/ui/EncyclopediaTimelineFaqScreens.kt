package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.FaqItem
import com.gopakpak.learn.encyclopedia.model.TimelineEvent
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

@Composable
fun EncyclopediaTimelineScreen(
    focusEventId: String? = null,
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit
) {
    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val supporting = uiState.supporting ?: return@EncyclopediaContentGate
        val listState = rememberLazyListState()

        LaunchedEffect(focusEventId, supporting.timelineEvents.size) {
            if (!focusEventId.isNullOrBlank()) {
                val idx = supporting.timelineEvents.indexOfFirst { it.id == focusEventId }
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
                .testTag("enc_timeline_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Catatan Metodologi Kronologi",
                        body = "Timeline membedakan secara tegas antara kisah tradisi lisan/legenda, artefak tanpa penanggalan absolut, perkiraan sejarah sekunder, dan tanggal hukum yang terverifikasi.",
                        isWarning = false
                    )
                }
            }
            items(supporting.timelineEvents, key = { it.id }) { event ->
                GplCenteredContainer {
                    TimelineEventCard(event = event)
                }
            }
        }
    }
}

@Composable
private fun TimelineEventCard(event: TimelineEvent) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_timeline_card_${event.id}")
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
                    color = gplColors.navy
                ) {
                    Text(
                        text = event.period,
                        style = MaterialTheme.typography.labelMedium,
                        color = gplColors.gold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = event.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.textSecondary
                )
            }
            VerificationBadgePill(status = event.certaintyType)
            Text(
                text = event.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Text(
                text = event.description,
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textPrimary
            )
            LabeledInfoRow("Tokoh / Pihak Terkait", event.relatedFigures)
            LabeledInfoRow("Sumber & Status Verifikasi", event.sourceAndStatus)
        }
    }
}

@Composable
fun EncyclopediaFaqScreen(
    focusFaqId: String? = null,
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val supporting = uiState.supporting ?: return@EncyclopediaContentGate
        val articlesById = remember(uiState.manifest) {
            uiState.manifest?.articles?.associateBy { it.id }.orEmpty()
        }
        val listState = rememberLazyListState()

        LaunchedEffect(focusFaqId, supporting.faqs.size) {
            if (!focusFaqId.isNullOrBlank()) {
                val idx = supporting.faqs.indexOfFirst { it.id == focusFaqId }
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
                .testTag("enc_faq_list")
        ) {
            item {
                GplCenteredContainer {
                    EncyclopediaEditorialNoteCard(
                        title = "Tanya Jawab Budaya Pakpak (FAQ)",
                        body = "Jawaban disusun berdasarkan rujukan penelitian dan korpus resmi GPL. Ketuk setiap pertanyaan untuk membuka penjelasan lengkap dan artikel terkait.",
                        isWarning = false
                    )
                }
            }
            items(supporting.faqs, key = { it.id }) { faq ->
                GplCenteredContainer {
                    FaqAccordionCard(
                        faq = faq,
                        initiallyExpanded = faq.id == (focusFaqId ?: "FAQ-01"),
                        articleTitleLookup = { artId -> articlesById[artId]?.title ?: artId },
                        onOpenArticle = onOpenArticle
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaqAccordionCard(
    faq: FaqItem,
    initiallyExpanded: Boolean,
    articleTitleLookup: (String) -> String,
    onOpenArticle: (String) -> Unit
) {
    val gplColors = LocalGplColors.current
    var expanded by remember(faq.id, initiallyExpanded) { mutableStateOf(initiallyExpanded) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, if (expanded) gplColors.gold else gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_faq_card_${faq.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { expanded = !expanded }
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = faq.id,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.brandAccent
                    )
                    Text(
                        text = faq.question,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleSmall,
                        color = gplColors.textPrimary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup jawaban" else "Buka jawaban",
                    tint = gplColors.gold
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = faq.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = gplColors.textPrimary
                    )
                    VerificationBadgePill(status = faq.verificationStatus)
                    LabeledInfoRow("Sumber Rujukan", faq.reference)
                    if (faq.relatedArticleIds.isNotEmpty()) {
                        Text(
                            text = "Baca Artikel Terkait:",
                            style = MaterialTheme.typography.labelSmall,
                            color = gplColors.brandAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            faq.relatedArticleIds.forEach { artId ->
                                AssistChip(
                                    onClick = { onOpenArticle(artId) },
                                    label = { Text("$artId • ${articleTitleLookup(artId)}") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("enc_faq_article_${faq.id}_$artId")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
