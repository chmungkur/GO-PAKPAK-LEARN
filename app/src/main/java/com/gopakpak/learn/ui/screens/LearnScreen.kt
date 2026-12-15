package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState

@Composable
fun LearnScreen(
    uiState: GplUiState,
    onOpenTopic: (String) -> Unit,
    onOpenUmpama: () -> Unit,
    onOpenConversationCategory: (String) -> Unit,
    onOpenReadingWriting: (String) -> Unit,
    onOpenQuizMode: (String) -> Unit
) {
    val gplColors = LocalGplColors.current
    val tabs = listOf("Materi Dasar", "Percakapan", "Baca & Tulis", "Evaluasi")
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val topics = PakpakContentRepository.lessonTopics
    val completedCount = remember(uiState.lessonProgress) {
        topics.count { uiState.lessonProgress[it.id]?.completed == true }
    }
    val umpamaReadCount = remember(uiState.completedContentKeys) {
        uiState.completedContentKeys.count { it.startsWith("umpama:") }
    }
    val conversationCategories = PakpakContentRepository.conversationsByCategory
    val totalDialogs = remember(conversationCategories) {
        conversationCategories.sumOf { (_, list) -> list.size }
    }
    val completedDialogs = remember(uiState.completedContentKeys, conversationCategories) {
        conversationCategories.sumOf { (cat, list) ->
            list.count { "chat:$cat:${it.title}" in uiState.completedContentKeys }
        }
    }
    val quizSummary = uiState.gameSummaries["quiz"]

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = gplColors.surface,
            contentColor = gplColors.brandAccent,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier.testTag("learn_tab_$index"),
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) gplColors.brandAccent else gplColors.textSecondary
                        )
                    }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Progres Materi Dasar",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "$completedCount dari ${topics.size} topik selesai dipelajari",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.gold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    GplAnimatedProgressBar(
                                        progress = completedCount.toFloat() / topics.size.coerceAtLeast(1),
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        fillColor = gplColors.gold
                                    )
                                }
                            }
                        }
                    }

                    items(topics, key = { it.id }) { topic ->
                        val isDone = uiState.lessonProgress[topic.id]?.completed == true
                        GplCenteredContainer {
                            LearnTopicRowCard(
                                emoji = topic.emoji,
                                title = topic.title,
                                subtitle = topic.subtitle,
                                badge = topic.itemCountLabel,
                                completed = isDone,
                                tag = "learn_topic_${topic.id}",
                                onClick = { onOpenTopic(topic.id) }
                            )
                        }
                    }

                    item {
                        GplCenteredContainer {
                            LearnTopicRowCard(
                                emoji = "🌾",
                                title = "Umpama & Kearifan Pakpak",
                                subtitle = "Koleksi peribahasa dan petuah tradisional Pakpak.",
                                badge = if (umpamaReadCount > 0) "$umpamaReadCount Dibaca" else "Koleksi Budaya",
                                completed = false,
                                tag = "learn_topic_umpama",
                                onClick = onOpenUmpama
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Progres Percakapan Sehari-hari",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "$completedDialogs dari $totalDialogs dialog selesai dipelajari",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.gold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    GplAnimatedProgressBar(
                                        progress = completedDialogs.toFloat() / totalDialogs.coerceAtLeast(1),
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        fillColor = gplColors.gold
                                    )
                                }
                            }
                        }
                    }

                    items(conversationCategories, key = { it.first }) { (category, list) ->
                        val emoji = when {
                            category.contains("Perkenalan") -> "🤝"
                            category.contains("Keluarga") -> "👨‍👩‍👧"
                            category.contains("Rumah") -> "🏠"
                            category.contains("Pasar") -> "🧺"
                            else -> "☀️"
                        }
                        val catDone = list.count { "chat:$category:${it.title}" in uiState.completedContentKeys }
                        val isCatComplete = list.isNotEmpty() && catDone == list.size
                        GplCenteredContainer {
                            LearnTopicRowCard(
                                emoji = emoji,
                                title = category,
                                subtitle = list.take(2).joinToString(" • ") { it.title },
                                badge = if (catDone > 0) "$catDone/${list.size} Dialog" else "${list.size} Dialog",
                                completed = isCatComplete,
                                tag = "learn_chat_$category",
                                onClick = { onOpenConversationCategory(category) }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Latihan Membaca & Menulis",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pilih 1 dari 4 mode interaktif untuk melatih kosakata, ejaan, dan susunan kalimat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.84f)
                                    )
                                }
                            }
                        }
                    }

                    val rwModes = listOf(
                        Triple("membaca", "Membaca Kosakata", "Cocokkan ejaan kata Pakpak dengan maknanya secara cepat."),
                        Triple("menyalin", "Menyalin Kata", "Latih ketelitian menulis ulang kosakata Pakpak dengan benar."),
                        Triple("melengkapi", "Melengkapi Kalimat", "Pilih kata Pakpak yang tepat untuk melengkapi kalimat rumpang."),
                        Triple("menyusun", "Menyusun Kalimat", "Susun potongan kata menjadi kalimat bahasa Pakpak yang utuh.")
                    )
                    items(rwModes, key = { it.first }) { (mode, title, desc) ->
                        GplCenteredContainer {
                            LearnTopicRowCard(
                                emoji = when (mode) {
                                    "membaca" -> "👀"
                                    "menyalin" -> "⌨️"
                                    "melengkapi" -> "🧩"
                                    else -> "✍️"
                                },
                                title = title,
                                subtitle = desc,
                                badge = "8 Soal",
                                completed = false,
                                tag = "learn_rw_$mode",
                                onClick = { onOpenReadingWriting(mode) }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Evaluasi & Kuis Pemahaman",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Sesi Selesai: ${quizSummary?.gamesPlayed ?: 0} • Nilai Terbaik: ${quizSummary?.bestScore ?: 0}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = gplColors.gold
                                    )
                                }
                            }
                        }
                    }

                    val quizModes = listOf(
                        Triple("kuis", "Kuis Pilihan Ganda", "Evaluasi campuran kosakata, salam, dan ungkapan harian."),
                        Triple("latihan", "Latihan Pemahaman", "Uji kemampuan memahami arti kalimat dalam konteks percakapan."),
                        Triple("tebak_pakpak", "Tebak Arti: Pakpak → Indonesia", "Tebak terjemahan Indonesia dari istilah bahasa Pakpak."),
                        Triple("tebak_indo", "Tebak Arti: Indonesia → Pakpak", "Pilih padanan bahasa Pakpak untuk setiap kata Indonesia.")
                    )
                    items(quizModes, key = { it.first }) { (mode, title, desc) ->
                        GplCenteredContainer {
                            LearnTopicRowCard(
                                emoji = when (mode) {
                                    "kuis" -> "📝"
                                    "latihan" -> "🎯"
                                    "tebak_pakpak" -> "🔎"
                                    else -> "🔄"
                                },
                                title = title,
                                subtitle = desc,
                                badge = "10 Soal + Koin",
                                completed = false,
                                tag = "learn_quiz_$mode",
                                onClick = { onOpenQuizMode(mode) }
                            )
                        }
                    }
                }
            }

            item {
                GplCenteredContainer {
                    GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.PELAJARAN_DASAR)
                }
            }
        }
    }
}

@Composable
private fun LearnTopicRowCard(
    emoji: String,
    title: String,
    subtitle: String,
    badge: String,
    completed: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) gplColors.success.copy(alpha = 0.5f) else gplColors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(gplColors.goldSoft, CircleShape)
            ) {
                Text(emoji, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = gplColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (completed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Materi selesai",
                            tint = gplColors.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (completed) gplColors.success.copy(alpha = 0.14f) else gplColors.surfaceAlt
                ) {
                    Text(
                        text = if (completed) "$badge • Selesai" else badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completed) gplColors.success else gplColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Buka $title",
                tint = gplColors.brandAccent
            )
        }
    }
}
