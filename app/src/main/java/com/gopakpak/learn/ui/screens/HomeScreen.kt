package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.R
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplSectionTitle
import com.gopakpak.learn.ui.components.GplStatBadgeCard
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.theme.LoraFontFamily
import com.gopakpak.learn.ui.viewmodel.GplUiState

private data class HomeQuickAction(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val emoji: String,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    uiState: GplUiState,
    onOpenLearn: () -> Unit,
    onOpenFirstLesson: () -> Unit = onOpenLearn,
    onDismissOnboarding: () -> Unit = {},
    onOpenConversations: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenReadingWriting: () -> Unit,
    onOpenUmpama: () -> Unit,
    onOpenUmpamaDaily: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEncyclopedia: () -> Unit = {}
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val todayUmpama = remember(context) { PakpakContentRepository.getTodayUmpama(context) }

    val profile = uiState.profile
    val level = remember(profile.xp) { GplRepository.levelFromXp(profile.xp) }
    val levelTitle = remember(level) { GplRepository.titleForLevel(level) }
    val xpInto = remember(profile.xp) { GplRepository.xpIntoCurrentLevel(profile.xp) }
    val xpProgress = remember(xpInto) { xpInto.toFloat() / GplRepository.XP_PER_LEVEL.toFloat() }
    val completedLessons = remember(uiState.lessonProgress) {
        uiState.lessonProgress.values.count { it.completed }
    }
    val totalTopics = PakpakContentRepository.lessonTopics.size

    val isDark = gplColors.isDark
    val quickActions = remember(
        isDark,
        onOpenLearn,
        onOpenConversations,
        onOpenGames,
        onOpenQuiz,
        onOpenReadingWriting,
        onOpenUmpama
    ) {
        listOf(
            HomeQuickAction(
                tag = "home_action_learn",
                title = "Belajar Materi",
                subtitle = "7 topik kosakata & tata bahasa",
                icon = Icons.Rounded.AutoStories,
                emoji = "📖",
                tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF1E56A0),
                onClick = onOpenLearn
            ),
            HomeQuickAction(
                tag = "home_action_chat",
                title = "Percakapan",
                subtitle = "25 dialog sehari-hari Pakpak",
                icon = Icons.Rounded.ChatBubbleOutline,
                emoji = "💬",
                tint = if (isDark) Color(0xFF56C285) else Color(0xFF2E7D52),
                onClick = onOpenConversations
            ),
            HomeQuickAction(
                tag = "home_action_games",
                title = "Pusat Game",
                subtitle = "Word Quest, Cocokkan & Kalimat",
                icon = Icons.Rounded.SportsEsports,
                emoji = "🎮",
                tint = if (isDark) Color(0xFFE7C16B) else Color(0xFFCDA44C),
                onClick = onOpenGames
            ),
            HomeQuickAction(
                tag = "home_action_quiz",
                title = "Kuis & Tebak Arti",
                subtitle = "Uji cepat Pakpak ↔ Indonesia",
                icon = Icons.Rounded.Psychology,
                emoji = "🧠",
                tint = if (isDark) Color(0xFFC084FC) else Color(0xFF8B4C9E),
                onClick = onOpenQuiz
            ),
            HomeQuickAction(
                tag = "home_action_read_write",
                title = "Membaca & Menulis",
                subtitle = "4 mode latihan interaktif",
                icon = Icons.Rounded.EditNote,
                emoji = "✍️",
                tint = if (isDark) Color(0xFFFB923C) else Color(0xFFD9722B),
                onClick = onOpenReadingWriting
            ),
            HomeQuickAction(
                tag = "home_action_umpama",
                title = "Umpama Pakpak",
                subtitle = "Kearifan & peribahasa leluhur",
                icon = Icons.Rounded.FormatQuote,
                emoji = "🌾",
                tint = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490),
                onClick = onOpenUmpama
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_lazy_list")
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_pakpak),
                            contentDescription = "Ilustrasi Sapo Jojong Pakpak",
                            contentScale = ContentScale.Crop,
                            alpha = 0.28f,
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onOpenProfile)
                                        .testTag("home_profile_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(profile.avatarEmoji, style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Lv.$level • $levelTitle",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = gplColors.gold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFD9822B).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(0xFFF0A74B).copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "🔥 ${profile.streakDays} Hari",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFFD18A),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Njuah-njuah, ${profile.displayName}!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Jelajahi bahasa, adat, dan kearifan masyarakat Pakpak secara menyenangkan dan bebas offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pengalaman (XP)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "$xpInto / ${GplRepository.XP_PER_LEVEL} XP menuju Lv.${level + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gplColors.gold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            GplAnimatedProgressBar(
                                progress = xpProgress,
                                height = 8.dp,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                fillColor = gplColors.gold
                            )

                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onOpenLearn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = gplColors.gold,
                                    contentColor = gplColors.navy
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_continue_learn_button")
                            ) {
                                Text(
                                    text = "Lanjutkan Belajar",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GplStatBadgeCard(
                        emoji = "📚",
                        label = "Kosakata",
                        value = uiState.learnedCount.toString(),
                        accent = gplColors.brandAccent,
                        modifier = Modifier.weight(1f)
                    )
                    GplStatBadgeCard(
                        emoji = "✅",
                        label = "Materi",
                        value = "$completedLessons/$totalTopics",
                        accent = gplColors.success,
                        modifier = Modifier.weight(1f)
                    )
                    GplStatBadgeCard(
                        emoji = "🪙",
                        label = "Koin",
                        value = profile.coins.toString(),
                        accent = gplColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val showBeginnerGuide = !uiState.onboardingDismissed &&
            uiState.lessonProgress.values.none { it.completed } &&
            uiState.profile.totalSessions == 0

        item {
            AnimatedVisibility(visible = showBeginnerGuide) {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.goldSoft),
                        border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_onboarding_card")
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
                                    text = "🧭 Panduan Mulai Cepat",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.onGoldSoft
                                )
                                TextButton(
                                    onClick = onDismissOnboarding,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_onboarding_dismiss")
                                ) {
                                    Text("Tutup", color = gplColors.onGoldSoftSecondary)
                                }
                            }
                            Text(
                                text = "1. Pelajari Kosakata Dasar & Flashcard → 2. Praktikkan lewat Percakapan & Baca-Tulis → 3. Uji ketangkasan di 6 Permainan untuk meraih XP & Koin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.onGoldSoftSecondary
                            )
                            Button(
                                onClick = onOpenFirstLesson,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = gplColors.actionContainer,
                                    contentColor = gplColors.onActionContainer
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_onboarding_start")
                            ) {
                                Text("Mulai Topik Pertama: Kosakata Dasar")
                            }
                        }
                    }
                }
            }
        }

        if (todayUmpama != null) {
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenUmpamaDaily)
                            .testTag("home_today_umpama_card")
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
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
                                        text = "✨ Umpama Hari Ini",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = gplColors.onGoldSoft,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "Lihat semua →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.brandAccent
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "“${todayUmpama.pakpak}”",
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                style = MaterialTheme.typography.titleMedium,
                                color = gplColors.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = todayUmpama.artiIndonesia,
                                style = MaterialTheme.typography.bodyMedium,
                                color = gplColors.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenEncyclopedia)
                        .testTag("home_encyclopedia_portal_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(gplColors.navyElevated, gplColors.navy)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .background(gplColors.gold.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "Ensiklopedia Pakpak",
                                tint = gplColors.gold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = gplColors.gold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "FITUR PENGETAHUAN • OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gplColors.gold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "ENSIKLOPEDIA PAKPAK",
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Pusat Pengetahuan dan Warisan Budaya Pakpak",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Buka Ensiklopedia Pakpak",
                            tint = gplColors.gold
                        )
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplSectionTitle(
                    title = "Menu Utama Pembelajaran",
                    actionLabel = "Semua",
                    onActionClick = onOpenLearn
                )
                Spacer(Modifier.height(10.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 600.dp) 3 else 2
                    val rows = quickActions.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                rowItems.forEach { action ->
                                    QuickActionCard(
                                        action = action,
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
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.MAIN)
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    action: HomeQuickAction,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = action.onClick)
            .testTag(action.tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .background(action.tint.copy(alpha = 0.14f), CircleShape)
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.title,
                        tint = action.tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(action.emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleSmall,
                color = gplColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = action.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
