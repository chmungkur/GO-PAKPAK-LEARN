package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import com.gopakpak.learn.ui.components.AsyncSampledDrawableImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.EncyclopediaArticle
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSection
import com.gopakpak.learn.encyclopedia.model.EncyclopediaVisualAsset
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaEditorialNoteCard
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaFontSizeBar
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaPlainTextReferenceCard
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaTocSheet
import com.gopakpak.learn.encyclopedia.ui.components.VerificationBadgePill
import com.gopakpak.learn.encyclopedia.ui.components.mapVerifiedEncyclopediaDrawable
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalLayoutApi::class)
@Composable
fun EncyclopediaArticleReaderScreen(
    articleId: String,
    focusSectionId: String? = null,
    resumeFromSaved: Boolean = false,
    uiState: EncyclopediaUiState,
    fontScalePreset: Int,
    onSetFontScalePreset: (Int) -> Unit,
    onRetryLoad: () -> Unit,
    onToggleBookmark: (EncyclopediaArticle) -> Unit,
    onToggleFavorite: (EncyclopediaArticle) -> Unit,
    onArticleOpened: (EncyclopediaArticle) -> Unit,
    onSaveReadingProgress: (
        article: EncyclopediaArticle,
        lastSectionId: String,
        lastSectionTitle: String,
        scrollItemIndex: Int,
        scrollItemOffset: Int,
        progressPercent: Int
    ) -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val article = uiState.manifest?.articles?.find { it.id == articleId }
        if (article == null) {
            GplCenteredContainer(modifier = Modifier.padding(16.dp)) {
                GplEmptyState(
                    title = "Artikel Tidak Ditemukan",
                    message = "Artikel dengan ID $articleId tidak tersedia di basis data lokal."
                )
            }
            return@EncyclopediaContentGate
        }

        val isBookmarked = uiState.bookmarks.any { it.articleId == article.id }
        val isFavorite = uiState.favorites.any { it.articleId == article.id }
        val savedProgress = uiState.progressMap[article.id]

        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        var showTocSheet by rememberSaveable { mutableStateOf(false) }
        var showFontSizeBar by rememberSaveable { mutableStateOf(false) }
        var resumeBannerDismissed by remember(article.id) { mutableStateOf(false) }
        var initialScrollApplied by remember(article.id, focusSectionId, resumeFromSaved) {
            mutableStateOf(false)
        }

        // Compute deterministic item indices inside LazyColumn so TOC jumps & saved scroll stay invariant.
        val activeResumeProgress = savedProgress?.takeIf {
            (it.scrollItemIndex > 0 || it.progressPercent > 0) &&
                !resumeBannerDismissed &&
                !resumeFromSaved
        }
        var cursor = 0
        val headerIndex = cursor++
        val galleryIndex = if (article.images.isNotEmpty()) cursor++ else -1
        val introIndex = if (article.introduction.isNotBlank()) cursor++ else -1
        val sectionIndices = article.sections.associate { it.id to cursor++ }
        val conclusionIndex = if (article.conclusion.isNotBlank()) cursor++ else -1
        val keyTermsIndex = if (article.keyTerms.isNotEmpty()) cursor++ else -1
        val variationsIndex = if (article.sourceVariationsNote.isNotBlank()) cursor++ else -1
        val limitationsIndex = if (article.limitationsNote.isNotBlank()) cursor++ else -1
        val referencesIndex = cursor++
        val footerIndex = cursor++
        val totalItemsCount = cursor

        fun sectionForItemIndex(idx: Int): Pair<String, String> {
            val matched = sectionIndices.entries
                .filter { it.value <= idx }
                .maxByOrNull { it.value }
            return if (matched != null) {
                val sec = article.sections.find { it.id == matched.key }
                matched.key to (sec?.title ?: "Bagian Artikel")
            } else if (idx >= referencesIndex) {
                "references" to "Catatan Sumber & Pustaka"
            } else {
                "intro" to "Pengantar"
            }
        }

        fun computeProgressPercent(firstVisible: Int, layoutTotal: Int): Int {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVisible
            if (layoutTotal <= 1) return 100
            if (lastVisible >= layoutTotal - 1) return 100
            return (((firstVisible + 1).toFloat() / layoutTotal.toFloat()) * 100f)
                .toInt()
                .coerceIn(5, 99)
        }

        LaunchedEffect(article.id) {
            onArticleOpened(article)
        }

        // Handle explicit focusSectionId or resumeFromSaved once content is laid out.
        LaunchedEffect(article.id, focusSectionId, resumeFromSaved, savedProgress?.updatedAt) {
            if (initialScrollApplied) return@LaunchedEffect
            if (!focusSectionId.isNullOrBlank()) {
                val targetIdx = sectionIndices[focusSectionId]
                if (targetIdx != null) {
                    initialScrollApplied = true
                    listState.scrollToItem(targetIdx)
                }
            } else if (resumeFromSaved && savedProgress != null && savedProgress.scrollItemIndex > 0) {
                initialScrollApplied = true
                listState.scrollToItem(
                    savedProgress.scrollItemIndex.coerceIn(0, (totalItemsCount - 1).coerceAtLeast(0)),
                    savedProgress.scrollItemOffset.coerceAtLeast(0)
                )
            }
        }

        val currentSaveCallback by rememberUpdatedState(onSaveReadingProgress)
        val currentArticle by rememberUpdatedState(article)

        // Track reading scroll position cleanly with debounce.
        LaunchedEffect(article.id) {
            snapshotFlow {
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
            }
                .distinctUntilChanged()
                .debounce(350L)
                .collect { (idx, offset) ->
                    if (idx > 0 || offset > 40) {
                        val (secId, secTitle) = sectionForItemIndex(idx)
                        val pct = computeProgressPercent(idx, totalItemsCount)
                        currentSaveCallback(currentArticle, secId, secTitle, idx, offset, pct)
                    }
                }
        }

        // Save final scroll position on leaving the reader.
        DisposableEffect(article.id) {
            onDispose {
                val idx = listState.firstVisibleItemIndex
                val offset = listState.firstVisibleItemScrollOffset
                if (idx > 0 || offset > 40) {
                    val (secId, secTitle) = sectionForItemIndex(idx)
                    val pct = computeProgressPercent(idx, totalItemsCount)
                    currentSaveCallback(currentArticle, secId, secTitle, idx, offset, pct)
                }
            }
        }

        val (activeSecId, _) = sectionForItemIndex(listState.firstVisibleItemIndex)

        Column(modifier = Modifier.fillMaxSize()) {
            if (activeResumeProgress != null) {
                GplCenteredContainer(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reader_resume_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Posisi Baca Tersimpan (${activeResumeProgress.progressPercent}%)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = gplColors.onGoldSoft
                                )
                                Text(
                                    text = "Terakhir di: ${activeResumeProgress.lastSectionTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gplColors.onGoldSoftSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    resumeBannerDismissed = true
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(
                                            activeResumeProgress.scrollItemIndex.coerceIn(0, (totalItemsCount - 1).coerceAtLeast(0)),
                                            activeResumeProgress.scrollItemOffset.coerceAtLeast(0)
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = gplColors.navy,
                                    contentColor = gplColors.gold
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reader_resume_button")
                            ) {
                                Text("Lanjutkan")
                            }
                            TextButton(
                                onClick = { resumeBannerDismissed = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Tutup", color = gplColors.onGoldSoftSecondary)
                            }
                        }
                    }
                }
            }

            if (showFontSizeBar) {
                GplCenteredContainer(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
                ) {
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
                    .testTag("enc_reader_list")
            ) {
            item(key = "header_$headerIndex") {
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
                                text = "${article.categoryName} • ${article.subcategory}",
                                style = MaterialTheme.typography.labelMedium,
                                color = gplColors.gold
                            )
                            Text(
                                text = article.title,
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                modifier = Modifier.testTag("enc_reader_title")
                            )
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VerificationBadgePill(status = article.verificationStatus)
                                Text(
                                    text = "~${article.estimatedMinutes} mnt baca",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }

                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ReaderActionChip(
                                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    label = if (isBookmarked) "Tersimpan" else "Simpan",
                                    active = isBookmarked,
                                    activeColor = gplColors.gold,
                                    tag = "reader_bookmark_button",
                                    onClick = { onToggleBookmark(article) }
                                )
                                ReaderActionChip(
                                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    label = if (isFavorite) "Favorit" else "Suka",
                                    active = isFavorite,
                                    activeColor = Color(0xFFEF746B),
                                    tag = "reader_favorite_button",
                                    onClick = { onToggleFavorite(article) }
                                )
                                ReaderActionChip(
                                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    label = "Daftar Isi (${article.sections.size})",
                                    active = showTocSheet,
                                    activeColor = gplColors.gold,
                                    tag = "reader_toc_button",
                                    onClick = { showTocSheet = true }
                                )
                                ReaderActionChip(
                                    icon = Icons.Rounded.TextFields,
                                    label = "Teks",
                                    active = showFontSizeBar,
                                    activeColor = gplColors.gold,
                                    tag = "reader_font_size_button",
                                    onClick = { showFontSizeBar = !showFontSizeBar }
                                )
                            }
                        }
                    }
                }
            }

            if (article.images.isNotEmpty()) {
                item(key = "gallery_$galleryIndex") {
                    GplCenteredContainer {
                        ArticleVisualGallery(images = article.images)
                    }
                }
            }

            if (article.introduction.isNotBlank()) {
                item(key = "intro_$introIndex") {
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
                                    text = "Pengantar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.brandAccent
                                )
                                Text(
                                    text = article.introduction,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = gplColors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            article.sections.forEachIndexed { idx, section ->
                item(key = "section_${section.id}") {
                    GplCenteredContainer {
                        ArticleSectionCard(
                            number = idx + 1,
                            section = section
                        )
                    }
                }
            }

            if (article.conclusion.isNotBlank()) {
                item(key = "conclusion_$conclusionIndex") {
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enc_article_conclusion")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Kesimpulan",
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.onGoldSoft
                                )
                                Text(
                                    text = article.conclusion,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = gplColors.onGoldSoftSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (article.keyTerms.isNotEmpty()) {
                item(key = "terms_$keyTermsIndex") {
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
                                    text = "Istilah Kunci Terkait",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = gplColors.textPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    article.keyTerms.forEach { term ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = gplColors.goldSoft,
                                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = term,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = gplColors.onGoldSoft,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (article.sourceVariationsNote.isNotBlank()) {
                item(key = "variations_$variationsIndex") {
                    GplCenteredContainer {
                        EncyclopediaEditorialNoteCard(
                            title = "Variasi & Perbedaan Antar-Sumber",
                            body = article.sourceVariationsNote,
                            isWarning = false
                        )
                    }
                }
            }

            if (article.limitationsNote.isNotBlank()) {
                item(key = "limitations_$limitationsIndex") {
                    GplCenteredContainer {
                        EncyclopediaEditorialNoteCard(
                            title = "Keterbatasan Bukti & Catatan Verifikasi",
                            body = article.limitationsNote,
                            isWarning = true
                        )
                    }
                }
            }

            item(key = "references_$referencesIndex") {
                GplCenteredContainer {
                    EncyclopediaPlainTextReferenceCard(references = article.references)
                }
            }

            item(key = "footer_$footerIndex") {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surfaceAlt),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Status Editorial: ${article.verificationStatus}",
                                style = MaterialTheme.typography.labelMedium,
                                color = gplColors.textPrimary
                            )
                            if (article.verificationDetail.isNotBlank()) {
                                Text(
                                    text = article.verificationDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gplColors.textSecondary
                                )
                            }
                            Text(
                                text = "Pembaruan: ${article.updatedAt} • ${article.revisionInfo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = gplColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
        }

        if (showTocSheet) {
            EncyclopediaTocSheet(
                articleTitle = article.title,
                sections = article.sections,
                currentSectionId = activeSecId,
                onSelectIntro = {
                    val idx = if (introIndex >= 0) introIndex else headerIndex
                    coroutineScope.launch { listState.animateScrollToItem(idx) }
                },
                onSelectSection = { sec ->
                    val idx = sectionIndices[sec.id]
                    if (idx != null) {
                        coroutineScope.launch { listState.animateScrollToItem(idx) }
                    }
                },
                onSelectReferences = {
                    coroutineScope.launch { listState.animateScrollToItem(referencesIndex) }
                },
                onDismiss = { showTocSheet = false }
            )
        }
    }
}

@Composable
private fun ReaderActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor else Color.White.copy(alpha = 0.28f)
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
                tint = if (active) activeColor else Color.White,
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

@Composable
private fun ArticleVisualGallery(images: List<EncyclopediaVisualAsset>) {
    val gplColors = LocalGplColors.current
    val resolved = images.mapNotNull { asset ->
        mapVerifiedEncyclopediaDrawable(asset.drawableName)?.let { resId -> asset to resId }
    }
    if (resolved.isEmpty()) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        resolved.forEach { (asset, resId) ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                border = BorderStroke(1.dp, gplColors.border),
                modifier = Modifier.width(260.dp)
            ) {
                Column {
                    AsyncSampledDrawableImage(
                        imageRes = resId,
                        contentDescription = asset.title,
                        contentScale = ContentScale.Crop,
                        maxTargetPx = 800,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    )
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ilustrasi Kurasi Internal",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = gplColors.gold
                        )
                        Text(
                            text = asset.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = gplColors.textPrimary
                        )
                        Text(
                            text = asset.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                        if (asset.sourceNote.isNotBlank()) {
                            Text(
                                text = asset.sourceNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = gplColors.brandAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleSectionCard(
    number: Int,
    section: EncyclopediaSection
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("enc_section_${section.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = gplColors.navy
                ) {
                    Text(
                        text = number.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium,
                        color = gplColors.gold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = section.title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = gplColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            section.paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodyLarge,
                    color = gplColors.textPrimary
                )
            }

            if (section.bulletPoints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    section.bulletPoints.forEach { point ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = gplColors.gold
                            )
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodyMedium,
                                color = gplColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (section.tableHeaders.isNotEmpty() && section.tableRows.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(gplColors.surfaceAlt, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    section.tableRows.forEach { row ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.dp, gplColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                row.forEachIndexed { colIdx, cell ->
                                    val header = section.tableHeaders.getOrNull(colIdx).orEmpty()
                                    if (colIdx == 0) {
                                        Text(
                                            text = if (header.isNotBlank()) "$header: $cell" else cell,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = gplColors.brandAccent
                                        )
                                    } else {
                                        Text(
                                            text = if (header.isNotBlank()) "$header: $cell" else cell,
                                            style = MaterialTheme.typography.bodySmall,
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
}
