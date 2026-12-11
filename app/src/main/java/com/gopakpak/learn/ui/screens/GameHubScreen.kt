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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.R
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplSectionTitle
import com.gopakpak.learn.ui.components.GplStatBadgeCard
import com.gopakpak.learn.ui.components.findActivity
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.launch

private data class BonusGameSpec(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val maxLevel: Int,
    val playTag: String,
    val lockedTag: String,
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
    onUnlockBonusGame: (gameId: String, viaAd: Boolean) -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val activity = context.findActivity()
    val rewardedAdReady by GPLAdsManager.rewardedAdReadyFlow.collectAsState()
    val rewardedSessionActive by GPLAdsManager.rewardedSessionActiveFlow.collectAsState()
    val scope = rememberCoroutineScope()

    var unlockDialogTarget by remember { mutableStateOf<BonusGameSpec?>(null) }
    var adStatusMessage by remember { mutableStateOf<String?>(null) }
    var adUnavailable by remember { mutableStateOf(false) }


    val wqCompleted = uiState.wordQuestLevels.values.count { it.completed }
    val wqStars = uiState.wordQuestLevels.values.sumOf { it.bestStars }
    val ckSummary = uiState.gameSummaries["cocokkan_kata"]
    val skSummary = uiState.gameSummaries["susun_kalimat"]
    val totalGamesPlayed = uiState.gameSummaries.values.sumOf { it.gamesPlayed }

    val bonusGames = listOf(
        BonusGameSpec(
            id = "tebak_gambar",
            emoji = "🖼️",
            title = "Tebak Gambar Budaya",
            description = "Kenali rumah adat, pakaian tradisional, dan objek budaya Pakpak dari gambar misteri.",
            maxLevel = 3,
            playTag = "game_play_tebakgambar",
            lockedTag = "game_locked_tebakgambar",
            onOpen = onOpenTebakGambar
        ),
        BonusGameSpec(
            id = "puzzle_gambar",
            emoji = "🧩",
            title = "Puzzle Gambar Pakpak",
            description = "Geser kepingan 3x3 untuk menyusun ilustrasi warisan budaya dan alam Pakpak.",
            maxLevel = 5,
            playTag = "game_play_puzzlegambar",
            lockedTag = "game_locked_puzzlegambar",
            onOpen = onOpenPuzzleGambar
        ),
        BonusGameSpec(
            id = "teka_teki",
            emoji = "❓",
            title = "Teka-Teki Pakpak",
            description = "Pecahkan teka-teki logika, kosakata, dan kearifan lokal Pakpak dengan 3 lapis petunjuk.",
            maxLevel = 3,
            playTag = "game_play_tekateki",
            lockedTag = "game_locked_tekateki",
            onOpen = onOpenTekaTeki
        )
    )

    val unlockedBonus = bonusGames.filter { it.id in uiState.unlockedBonusGames }
    val lockedBonus = bonusGames.filter { it.id !in uiState.unlockedBonusGames }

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
                GplSectionTitle(title = "Permainan Tersedia (${3 + unlockedBonus.size})")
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

                    unlockedBonus.forEach { spec ->
                        val summary = uiState.gameSummaries[spec.id]
                        PlayableGameCard(
                            emoji = spec.emoji,
                            title = spec.title,
                            description = spec.description,
                            badge = "Terbuka • Level ${summary?.unlockedLevel ?: 1}/${spec.maxLevel} • Terbaik: ${summary?.bestScore ?: 0}",
                            tag = spec.playTag,
                            onPlay = spec.onOpen
                        )
                    }
                }
            }
        }

        if (lockedBonus.isNotEmpty()) {
            item {
                GplCenteredContainer {
                    GplSectionTitle(title = "Game Bonus Budaya • Tonton Iklan Reward (${lockedBonus.size})")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        lockedBonus.forEach { spec ->
                            LockedGameCard(
                                emoji = spec.emoji,
                                title = spec.title,
                                description = spec.description,
                                tag = spec.lockedTag,
                                onClick = {
                                    adStatusMessage = null
                                    adUnavailable = false
                                    unlockDialogTarget = spec
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            GplCenteredContainer {
                GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.GAME)
            }
        }
    }

    unlockDialogTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { unlockDialogTarget = null },
            title = { Text("🔓 Buka ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tonton 1 iklan reward singkat untuk membuka permainan \"${target.title}\" secara permanen dan gratis!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = gplColors.goldSoft
                    ) {
                        Text(
                            text = "💡 Petunjuk: Ketuk tombol \"Tonton Iklan Reward\" di bawah ini agar game langsung terbuka selamanya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.navy,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    adStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.error
                        )
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        enabled = rewardedAdReady && !rewardedSessionActive && activity != null,
                        onClick = {
                            if (activity != null) {
                                GPLAdsManager.showRewarded(
                                    activity = activity,
                                    onRewardEarned = {
                                        onUnlockBonusGame(target.id, true)
                                        unlockDialogTarget = null
                                        target.onOpen()
                                    },
                                    onUnavailable = {
                                        adUnavailable = true
                                        adStatusMessage = "Iklan reward belum tersedia saat ini (periksa koneksi atau coba lagi)."
                                    }
                                )
                            } else {
                                adUnavailable = true
                                adStatusMessage = "Iklan reward belum siap di tampilan ini."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = gplColors.navy, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_ad_button_${target.id}")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tonton Iklan Reward")
                    }
                    Text(
                        text = when {
                            rewardedSessionActive -> "Iklan sedang berlangsung..."
                            activity == null -> "Iklan belum tersedia di tampilan ini."
                            !rewardedAdReady -> "Menyiapkan iklan..."
                            else -> "Iklan siap ditonton."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )

                    TextButton(
                        onClick = { unlockDialogTarget = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Nanti Saja")
                    }
                }
            }
        )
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
                        containerColor = gplColors.navy,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag(tag)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("MAINKAN")
                }
            }
        }
    }
}

@Composable
private fun LockedGameCard(
    emoji: String,
    title: String,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surfaceAlt),
        border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.95f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(gplColors.surface, CircleShape)
            ) {
                Text(emoji, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gplColors.goldSoft,
                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Terkunci",
                            tint = gplColors.navy,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "TERKUNCI • TONTON IKLAN UNTUK BUKA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = gplColors.navy
                        )
                    }
                }
            }
        }
    }
}
