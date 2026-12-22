package com.gopakpak.learn.encyclopedia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.encyclopedia.model.EncyclopediaCategory
import com.gopakpak.learn.encyclopedia.ui.components.EncyclopediaContentGate
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplSectionTitle
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily

private data class SupportingShortcut(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun EncyclopediaHomeScreen(
    uiState: EncyclopediaUiState,
    onRetryLoad: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenArticlesHub: () -> Unit = {},
    onOpenStories: () -> Unit = {},
    onOpenStory: (storyId: String, resumeSaved: Boolean) -> Unit = { _, _ -> },
    onOpenSongs: () -> Unit = {},
    onOpenSong: (songId: String, resumeSaved: Boolean) -> Unit = { _, _ -> },
    onOpenCategory: (String) -> Unit,
    onOpenArticle: (articleId: String, resumeSaved: Boolean) -> Unit,
    onOpenLibraryTab: (tabIndex: Int) -> Unit,
    onOpenSuak: () -> Unit,
    onOpenMarga: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenGlossary: () -> Unit,
    onOpenOralTraditions: () -> Unit,
    onOpenArchivesReferences: () -> Unit
) {
    val gplColors = LocalGplColors.current

    EncyclopediaContentGate(
        isLoading = uiState.isLoading,
        errorMessage = uiState.errorMessage,
        onRetry = onRetryLoad
    ) {
        val manifest = uiState.manifest ?: return@EncyclopediaContentGate
        val supporting = uiState.supporting
        val storiesCount = uiState.storiesCatalog?.stories?.size ?: 0
        val songsCount = uiState.songsCatalog?.songs?.size ?: 0
        val faqCount = supporting?.faqs?.size ?: 0
        val categories = remember(manifest) { manifest.categories.sortedBy { it.order } }
        val articlesByCat = remember(manifest) { manifest.articles.groupBy { it.categoryId } }
        val latestHistory = uiState.history.firstOrNull()
        val featuredArticle = remember(manifest) {
            manifest.articles.find { it.id == "ART-04-01" } ?: manifest.articles.firstOrNull()
        }
        val featuredStory = remember(uiState.storiesCatalog) {
            uiState.storiesCatalog?.stories?.find { it.id == "STORY-01" } ?: uiState.storiesCatalog?.stories?.firstOrNull()
        }
        val featuredSong = remember(uiState.songsCatalog) {
            uiState.songsCatalog?.songs?.find { it.id == "SONG-01" } ?: uiState.songsCatalog?.songs?.firstOrNull()
        }

        val mainMenus = listOf(
            SupportingShortcut(
                tag = "enc_menu_articles",
                title = "Artikel",
                subtitle = "${manifest.articles.size} topik tematik",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                onClick = onOpenArticlesHub
            ),
            SupportingShortcut(
                tag = "enc_menu_stories",
                title = "Cerita Pakpak",
                subtitle = "$storiesCount legenda & tutur",
                icon = Icons.Rounded.AutoStories,
                onClick = onOpenStories
            ),
            SupportingShortcut(
                tag = "enc_menu_songs",
                title = "Makna Lagu Pakpak",
                subtitle = "$songsCount lagu & makna",
                icon = Icons.Rounded.MusicNote,
                onClick = onOpenSongs
            ),
            SupportingShortcut(
                tag = "enc_menu_faq",
                title = "FAQ",
                subtitle = "$faqCount tanya jawab",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                onClick = onOpenFaq
            )
        )

        val shortcuts = listOf(
            SupportingShortcut(
                tag = "enc_shortcut_suak",
                title = "Lima Suak",
                subtitle = "${supporting?.suakProfiles?.size ?: 5} wilayah adat",
                icon = Icons.Rounded.Map,
                onClick = onOpenSuak
            ),
            SupportingShortcut(
                tag = "enc_shortcut_marga",
                title = "Marga Pakpak",
                subtitle = "${supporting?.margaRecords?.size ?: 13} dokumentasi",
                icon = Icons.Rounded.AccountTree,
                onClick = onOpenMarga
            ),
            SupportingShortcut(
                tag = "enc_shortcut_timeline",
                title = "Timeline Sejarah",
                subtitle = "${supporting?.timelineEvents?.size ?: 11} tonggak",
                icon = Icons.Rounded.Timeline,
                onClick = onOpenTimeline
            ),
            SupportingShortcut(
                tag = "enc_shortcut_faq",
                title = "FAQ Budaya",
                subtitle = "${supporting?.faqs?.size ?: 0} tanya jawab",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                onClick = onOpenFaq
            ),
            SupportingShortcut(
                tag = "enc_shortcut_glossary",
                title = "Glosarium",
                subtitle = "${supporting?.glossaryTerms?.size ?: 28} istilah",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                onClick = onOpenGlossary
            ),
            SupportingShortcut(
                tag = "enc_shortcut_oral",
                title = "Tradisi Lisan",
                subtitle = "${supporting?.oralTraditions?.size ?: 8} cerita & tutur",
                icon = Icons.Rounded.RecordVoiceOver,
                onClick = onOpenOralTraditions
            ),
            SupportingShortcut(
                tag = "enc_shortcut_archives",
                title = "Arsip & Pustaka",
                subtitle = "${supporting?.archives?.size ?: 7} arsip • ${supporting?.references?.size ?: 23} pustaka",
                icon = Icons.Rounded.Archive,
                onClick = onOpenArchivesReferences
            )
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("enc_home_list")
        ) {
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(gplColors.navyElevated, gplColors.navy)
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = gplColors.gold.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "OFFLINE • 4 MENU UTAMA • ${manifest.articles.size} ARTIKEL",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.gold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "v${manifest.version}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }

                                Text(
                                    text = manifest.title,
                                    fontFamily = LoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = manifest.subtitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = gplColors.gold
                                )
                                Text(
                                    text = "Pusat literasi budaya Pakpak berisi artikel mendalam, cerita rakyat, lagu daerah, serta tanya jawab lengkap yang dapat dibaca 100% offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenSearch)
                                        .testTag("enc_open_search_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Cari Ensiklopedia",
                                            tint = gplColors.gold
                                        )
                                        Text(
                                            text = "Cari artikel, cerita, lagu, marga, FAQ...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.82f),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                GplCenteredContainer {
                    GplSectionTitle(title = "Menu Utama")
                    Spacer(Modifier.height(8.dp))
                    val menuRows = mainMenus.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        menuRows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                rowItems.forEach { menu ->
                                    MainMenuPortalCard(
                                        shortcut = menu,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (featuredArticle != null || featuredStory != null || featuredSong != null) {
                item {
                    GplCenteredContainer {
                        GplSectionTitle(title = "Pilihan Redaksi")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            featuredArticle?.let { art ->
                                FeaturedPickCard(
                                    badge = "Artikel Pilihan",
                                    title = art.title,
                                    subtitle = art.summary,
                                    tag = "enc_featured_article",
                                    onClick = { onOpenArticle(art.id, false) }
                                )
                            }
                            featuredStory?.let { st ->
                                FeaturedPickCard(
                                    badge = "Cerita Pakpak • ${st.classification}",
                                    title = st.title,
                                    subtitle = st.summary,
                                    tag = "enc_featured_story",
                                    onClick = { onOpenStory(st.id, false) }
                                )
                            }
                            featuredSong?.let { sg ->
                                FeaturedPickCard(
                                    badge = "Lagu Daerah • Cipt. ${sg.songwriter}",
                                    title = sg.title,
                                    subtitle = sg.summary,
                                    tag = "enc_featured_song",
                                    onClick = { onOpenSong(sg.id, false) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                GplCenteredContainer {
                    GplSectionTitle(title = "Koleksi & Jejak Baca")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        LibraryQuickPill(
                            tag = "enc_library_bookmarks",
                            icon = Icons.Rounded.Bookmark,
                            label = "Tersimpan",
                            count = uiState.bookmarks.size,
                            accent = gplColors.gold,
                            onClick = { onOpenLibraryTab(0) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        LibraryQuickPill(
                            tag = "enc_library_favorites",
                            icon = Icons.Rounded.Favorite,
                            label = "Favorit",
                            count = uiState.favorites.size,
                            accent = gplColors.error,
                            onClick = { onOpenLibraryTab(1) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        LibraryQuickPill(
                            tag = "enc_library_history",
                            icon = Icons.Rounded.History,
                            label = "Riwayat",
                            count = uiState.history.size,
                            accent = gplColors.success,
                            onClick = { onOpenLibraryTab(2) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    if (latestHistory != null) {
                        Spacer(Modifier.height(10.dp))
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    when {
                                        latestHistory.articleId.startsWith("STORY-") -> onOpenStory(latestHistory.articleId, true)
                                        latestHistory.articleId.startsWith("SONG-") -> onOpenSong(latestHistory.articleId, true)
                                        else -> onOpenArticle(latestHistory.articleId, true)
                                    }
                                }
                                .testTag("enc_resume_latest_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lanjutkan Bacaan Terakhir • ${latestHistory.progressPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = gplColors.onGoldSoft
                                    )
                                    Text(
                                        text = latestHistory.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = gplColors.onGoldSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Bagian: ${latestHistory.lastSectionTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.onGoldSoftSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Lanjutkan membaca",
                                    tint = gplColors.onGoldSoft
                                )
                            }
                        }
                    }
                }
            }

            item {
                GplCenteredContainer {
                    GplSectionTitle(title = "Khazanah & Rujukan Khusus")
                    Spacer(Modifier.height(8.dp))
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 600.dp) 3 else 2
                        val rows = shortcuts.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    rowItems.forEach { item ->
                                        SupportingShortcutCard(
                                            shortcut = item,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                GplCenteredContainer {
                    GplSectionTitle(title = "13 Kategori Utama Ensiklopedia")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Disusun terstruktur sesuai Dokumen Basis Pengetahuan Pakpak dengan status verifikasi transparan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = gplColors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categories.forEach { category ->
                            val count = articlesByCat[category.id]?.size ?: 0
                            CategoryPortalCard(
                                category = category,
                                articleCount = count,
                                onClick = { onOpenCategory(category.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryQuickPill(
    tag: String,
    icon: ImageVector,
    label: String,
    count: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = gplColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SupportingShortcutCard(
    shortcut: SupportingShortcut,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = shortcut.onClick)
            .testTag(shortcut.tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(gplColors.goldSoft, CircleShape)
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = shortcut.title,
                    tint = gplColors.onGoldSoft,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = gplColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = shortcut.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryPortalCard(
    category: EncyclopediaCategory,
    articleCount: Int,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val numText = category.order.toString().padStart(2, '0')
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("enc_category_card_${category.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(gplColors.navy, CircleShape)
            ) {
                Text(
                    text = numText,
                    style = MaterialTheme.typography.labelLarge,
                    color = gplColors.gold
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = gplColors.textPrimary
                )
                Text(
                    text = category.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$articleCount artikel tersedia",
                    style = MaterialTheme.typography.labelSmall,
                    color = gplColors.brandAccent
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Buka ${category.name}",
                tint = gplColors.gold
            )
        }
    }
}

@Composable
private fun MainMenuPortalCard(
    shortcut: SupportingShortcut,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.5.dp, gplColors.gold.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = shortcut.onClick)
            .testTag(shortcut.tag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(gplColors.navy, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = shortcut.title,
                    tint = gplColors.gold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = shortcut.title,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = shortcut.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.brandAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedPickCard(
    badge: String,
    title: String,
    subtitle: String,
    tag: String,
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
            .testTag(tag)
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
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.onGoldSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = title,
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = gplColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Buka $title",
                tint = gplColors.gold
            )
        }
    }
}

