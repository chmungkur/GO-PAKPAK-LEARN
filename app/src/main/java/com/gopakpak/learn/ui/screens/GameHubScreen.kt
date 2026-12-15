package com.gopakpak.learn.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.R
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplSectionTitle
import com.gopakpak.learn.ui.components.GplStatBadgeCard
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState

private data class BonusGameSpec(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val maxLevel: Int,
    val playTag: String,
    val onOpen: () -> Unit
)

@Composable
fun GameHubScreen(
    uiState: GplUiState,
    onOpenWordQuest: () -> Unit,
    onOpenCocokkanKata: () -> Unit,
    onOpenSusunKalimat: () -> Unit,
    onOpenTebakGambar: () -> Unit,
    onOpenPuzzleGambar: () -> Unit,
    onOpenTekaTeki: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onUnlockBonusGame: (gameId: String, viaAd: Boolean) -> Unit = { _, _ -> },
    @Suppress("UNUSED_PARAMETER") onSpendCoins: suspend (Int, String) -> Boolean = { _, _ -> false },
    onOpenCustomPhotoPuzzle: () -> Unit = {}
) {
    val gplColors = LocalGplColors.current

    val wqCompleted = remember(uiState.wordQuestLevels) {
        uiState.wordQuestLevels.values.count { it.completed }
    }
    val wqStars = remember(uiState.wordQuestLevels) {
        uiState.wordQuestLevels.values.sumOf { it.bestStars }
    }
    val ckSummary = uiState.gameSummaries["cocokkan_kata"]
    val skSummary = uiState.gameSummaries["susun_kalimat"]
    val totalGamesPlayed = remember(uiState.gameSummaries) {
        uiState.gameSummaries.values.sumOf { it.gamesPlayed }
    }

    val bonusGames = remember(onOpenTebakGambar, onOpenPuzzleGambar, onOpenTekaTeki) {
        listOf(
            BonusGameSpec(
                id = "tebak_gambar",
                emoji = "🖼️",
                title = "Tebak Gambar Budaya",
                description = "Kenali rumah adat, pakaian tradisional, dan objek budaya Pakpak dari gambar misteri.",
                maxLevel = 3,
                playTag = "game_play_tebakgambar",
                onOpen = onOpenTebakGambar
            ),
            BonusGameSpec(
                id = "puzzle_gambar",
                emoji = "🧩",
                title = "Puzzle Gambar Pakpak",
                description = "Susun kepingan Sliding 3×3–7×7 atau Jigsaw Klasik warisan budaya Pakpak.",
                maxLevel = 10,
                playTag = "game_play_puzzlegambar",
                onOpen = onOpenPuzzleGambar
            ),
            BonusGameSpec(
                id = "teka_teki",
                emoji = "❓",
                title = "Teka-Teki Pakpak",
                description = "Pecahkan teka-teki logika, kosakata, dan kearifan lokal Pakpak dengan 3 lapis petunjuk.",
                maxLevel = 3,
                playTag = "game_play_tekateki",
                onOpen = onOpenTekaTeki
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("game_hub_list")
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_game_arena_banner),
                            contentDescription = "Ilustrasi arena permainan Pakpak",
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
                                            gplColors.navy.copy(alpha = 0.6f),
                                            gplColors.navy.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "🎮 Arena Edukasi Pakpak • 6 Game",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.gold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Pusat Permainan Bahasa",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Asah kosakata, daya ingat, gambar budaya, puzzle, dan teka-teki Pakpak sambil mengumpulkan bintang dan koin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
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
                        emoji = "⭐",
                        label = "Bintang WQ",
                        value = "$wqStars/150",
                        modifier = Modifier.weight(1f)
                    )
                    GplStatBadgeCard(
                        emoji = "🕹️",
                        label = "Ronde Main",
                        value = totalGamesPlayed.toString(),
                        accent = gplColors.success,
                        modifier = Modifier.weight(1f)
                    )
                    GplStatBadgeCard(
                        emoji = "🪙",
                        label = "Koin",
                        value = uiState.profile.coins.toString(),
                        accent = gplColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            GplCenteredContainer {
                GplSectionTitle(title = "Permainan Tersedia (${3 + bonusGames.size})")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayableGameCard(
                        emoji = "🗺️",
                        title = "Susun Kata (Word Quest)",
                        description = "Petualangan 5 Dunia & 50 Level merangkai kosakata serta budaya Pakpak.",
                        badge = "Progres: $wqCompleted/50 Level • ⭐ $wqStars",
                        tag = "game_play_wordquest",
                        onPlay = onOpenWordQuest
                    )
                    PlayableGameCard(
                        emoji = "🃏",
                        title = "Cocokkan Kata",
                        description = "Latih ingatan dan pasangkan kata Pakpak dengan arti Indonesianya.",
                        badge = "Level Terbuka: ${ckSummary?.unlockedLevel ?: 1}/10 • Terbaik: ${ckSummary?.bestScore ?: 0}",
                        tag = "game_play_cocokkan",
                        onPlay = onOpenCocokkanKata
                    )
                    PlayableGameCard(
                        emoji = "✍️",
                        title = "Susun Kalimat",
                        description = "Lengkapi kalimat bahasa Pakpak dengan kata yang paling tepat.",
                        badge = "Level Terbuka: ${skSummary?.unlockedLevel ?: 1}/10 • Terbaik: ${skSummary?.bestScore ?: 0}",
                        tag = "game_play_susunkalimat",
                        onPlay = onOpenSusunKalimat
                    )

                    bonusGames.forEach { spec ->
                        val summary = uiState.gameSummaries[spec.id]
                        PlayableGameCard(
                            emoji = spec.emoji,
                            title = spec.title,
                            description = spec.description,
                            badge = "Level Terbuka: ${summary?.unlockedLevel ?: 1}/${spec.maxLevel} • Terbaik: ${summary?.bestScore ?: 0}",
                            tag = spec.playTag,
                            onPlay = spec.onOpen
                        )
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.GAME)
            }
        }

        item {
            GplCenteredContainer {
                PlayableGameCard(
                    emoji = "📷",
                    title = "Puzzle Gambar Sendiri",
                    description = "Gunakan foto pribadi dari galeri atau kamera (offline lokal) dalam mode Sliding maupun Jigsaw.",
                    badge = "Koleksi Foto: ${uiState.customPuzzlePhotos.size} • Offline Privat",
                    tag = "game_play_custompuzzle",
                    onPlay = onOpenCustomPhotoPuzzle
                )
            }
        }
    }
}

@Composable
private fun PlayableGameCard(
    emoji: String,
    title: String,
    description: String,
    badge: String,
    tag: String,
    onPlay: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(gplColors.goldSoft, CircleShape)
                ) {
                    Text(emoji, style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = gplColors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(description, style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(shape = RoundedCornerShape(50), color = gplColors.surfaceAlt, modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gplColors.actionContainer,
                        contentColor = gplColors.onActionContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(tag)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("MAINKAN")
                }
            }
        }
    }
}

