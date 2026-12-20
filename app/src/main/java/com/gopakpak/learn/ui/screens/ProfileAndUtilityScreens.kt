package com.gopakpak.learn.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.BuildConfig
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.notifications.StudyReminderScheduler
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplEmptyState
import com.gopakpak.learn.ui.components.GplStatBadgeCard
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val avatarChoices = listOf("🌿", "🏔️", "📖", "🦁", "🌟")

@Composable
fun ProfileScreen(
    uiState: GplUiState,
    onUpdateIdentity: (String, String) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCoinHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val profile = uiState.profile
    val level = remember(profile.xp) { GplRepository.levelFromXp(profile.xp) }
    val levelTitle = remember(level) { GplRepository.titleForLevel(level) }
    val xpInto = remember(profile.xp) { GplRepository.xpIntoCurrentLevel(profile.xp) }
    val unlockedAchievements = remember(uiState.achievements) {
        uiState.achievements.count { it.unlocked }
    }

    var showEditDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(62.dp)
                                    .background(Color.White.copy(alpha = 0.14f), CircleShape)
                            ) {
                                Text(profile.avatarEmoji, style = MaterialTheme.typography.displaySmall)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Level $level • $levelTitle",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.gold
                                )
                                Text(
                                    text = "🔥 Streak ${profile.streakDays} hari berturut-turut",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah nama dan avatar",
                                    tint = gplColors.gold
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total ${profile.xp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = "$xpInto / ${GplRepository.XP_PER_LEVEL} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = gplColors.gold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        GplAnimatedProgressBar(
                            progress = xpInto.toFloat() / GplRepository.XP_PER_LEVEL.toFloat(),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            fillColor = gplColors.gold
                        )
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
                        emoji = "🏅",
                        label = "Lencana",
                        value = "$unlockedAchievements/${uiState.achievements.size}",
                        modifier = Modifier.weight(1f)
                    )
                    GplStatBadgeCard(
                        emoji = "🎯",
                        label = "Benar",
                        value = profile.totalCorrectAnswers.toString(),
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

        item {
            GplCenteredContainer {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileMenuRow(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "Prestasi & Lencana",
                        subtitle = "$unlockedAchievements pencapaian terbuka",
                        tag = "profile_menu_achievements",
                        onClick = onOpenAchievements
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Bookmark,
                        title = "Favorit Saya",
                        subtitle = "${uiState.favorites.size} kosakata, umpama & kalimat tersimpan",
                        tag = "profile_menu_favorites",
                        onClick = onOpenFavorites
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.History,
                        title = "Riwayat Belajar & Game",
                        subtitle = "${uiState.history.size} aktivitas terbaru tercatat",
                        tag = "profile_menu_history",
                        onClick = onOpenHistory
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.MonetizationOn,
                        title = "Riwayat Koin",
                        subtitle = "Saldo ${profile.coins} koin & buku kas transaksi",
                        tag = "profile_menu_coins",
                        onClick = onOpenCoinHistory
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Settings,
                        title = "Pengaturan Aplikasi",
                        subtitle = "Tema Gelap, Audio SFX/BGM, Ukuran Teks, Pengingat",
                        tag = "profile_menu_settings",
                        onClick = onOpenSettings
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Info,
                        title = "Tentang GO PAKPAK LEARN",
                        subtitle = "Versi ${BuildConfig.VERSION_NAME} • Privasi, Izin & Sumber Data",
                        tag = "profile_menu_about",
                        onClick = onOpenAbout
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by rememberSaveable { mutableStateOf(profile.displayName) }
        var avatarChoice by rememberSaveable { mutableStateOf(profile.avatarEmoji) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Ubah Profil Pelajar", color = gplColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val focusManager = LocalFocusManager.current
                    val keyboardController = LocalSoftwareKeyboardController.current
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    Text(
                        "Pilih Ikon Avatar",
                        style = MaterialTheme.typography.labelLarge,
                        color = gplColors.textPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        avatarChoices.forEach { emoji ->
                            val selected = emoji == avatarChoice
                            Surface(
                                shape = CircleShape,
                                color = if (selected) gplColors.goldSoft else gplColors.surfaceAlt,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) gplColors.gold else gplColors.border
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = "Pilih avatar $emoji" }
                                    .clickable { avatarChoice = emoji }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateIdentity(nameInput, avatarChoice)
                        showEditDialog = false
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_save_button")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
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
                    .size(42.dp)
                    .background(gplColors.goldSoft, CircleShape)
            ) {
                Icon(icon, contentDescription = title, tint = gplColors.onGoldSoft)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = gplColors.gold
            )
        }
    }
}

@Composable
fun FavoritesScreen(
    uiState: GplUiState,
    onRemoveFavorite: (key: String, type: String, title: String, subtitle: String) -> Unit
) {
    val gplColors = LocalGplColors.current
    var filterType by rememberSaveable { mutableStateOf("Semua") }
    val types = remember(uiState.favorites) {
        listOf("Semua") + uiState.favorites.map { it.type }.distinct()
    }
    val filtered = remember(uiState.favorites, filterType) {
        uiState.favorites.filter { filterType == "Semua" || it.type == filterType }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (types.size > 1) {
            item {
                GplCenteredContainer {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        types.forEach { t ->
                            FilterChip(
                                selected = filterType == t,
                                onClick = { filterType = t },
                                label = { Text(t) },
                                modifier = Modifier.testTag("favorites_filter_$t")
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GplCenteredContainer {
                    GplEmptyState(
                        icon = Icons.Rounded.Bookmark,
                        title = "Belum Ada Favorit",
                        message = "Ketuk ikon penanda di materi kosakata, percakapan, atau umpama untuk menyimpannya di sini."
                    )
                }
            }
        } else {
            items(filtered, key = { it.key }) { item ->
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(shape = RoundedCornerShape(6.dp), color = gplColors.goldSoft) {
                                    Text(
                                        text = item.type,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gplColors.onGoldSoft,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                if (item.subtitle.isNotBlank()) {
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                            }
                            IconButton(
                                onClick = {
                                    onRemoveFavorite(item.key, item.type, item.title, item.subtitle)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "Hapus dari favorit",
                                    tint = gplColors.gold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    uiState: GplUiState,
    onClearHistory: () -> Unit
) {
    val gplColors = LocalGplColors.current
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (uiState.history.isNotEmpty()) {
            item {
                GplCenteredContainer {
                    OutlinedButton(
                        onClick = { showConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Bersihkan Riwayat Belajar")
                    }
                }
            }
        }

        if (uiState.history.isEmpty()) {
            item {
                GplCenteredContainer {
                    GplEmptyState(
                        icon = Icons.Rounded.History,
                        title = "Riwayat Masih Kosong",
                        message = "Selesaikan materi, kuis, atau ronde game untuk melihat rekam belajarmu di sini."
                    )
                }
            }
        } else {
            items(uiState.history, key = { it.id }) { item ->
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.type, style = MaterialTheme.typography.labelMedium, color = gplColors.brandAccent)
                                Text(
                                    formatter.format(Date(item.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gplColors.textSecondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                            if (item.detail.isNotBlank()) {
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            if (item.xpEarned > 0 || item.coinsEarned > 0) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "+${item.xpEarned} XP  •  +${item.coinsEarned} Koin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gplColors.success
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Hapus Riwayat Belajar?", color = gplColors.textPrimary) },
            text = {
                Text(
                    "Daftar riwayat aktivitas akan dikosongkan. XP, koin, dan progres materi tetap aman.",
                    color = gplColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showConfirm = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Hapus", color = gplColors.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirm = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Batal") }
            }
        )
    }
}

@Composable
fun AchievementsScreen(uiState: GplUiState) {
    val gplColors = LocalGplColors.current
    val list = uiState.achievements
    val unlockedCount = list.count { it.unlocked }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "🏆 Koleksi Prestasi Pakpak",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$unlockedCount dari ${list.size} lencana berhasil diraih",
                            style = MaterialTheme.typography.bodyMedium,
                            color = gplColors.gold
                        )
                    }
                }
            }
        }

        items(list, key = { it.id }) { ach ->
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (ach.unlocked) gplColors.surface else gplColors.surfaceAlt
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (ach.unlocked) gplColors.gold else gplColors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (ach.unlocked) gplColors.goldSoft else gplColors.surface,
                                    CircleShape
                                )
                        ) {
                            Text(
                                text = if (ach.unlocked) ach.icon else "🔒",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ach.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = gplColors.textPrimary
                                )
                                Text(
                                    text = "${ach.progress}/${ach.target}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ach.unlocked) gplColors.success else gplColors.textSecondary
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = ach.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = gplColors.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            GplAnimatedProgressBar(
                                progress = ach.progress.toFloat() / ach.target.coerceAtLeast(1),
                                height = 6.dp,
                                fillColor = if (ach.unlocked) gplColors.success else gplColors.gold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoinHistoryScreen(
    uiState: GplUiState,
    onClearTransactions: () -> Unit
) {
    val gplColors = LocalGplColors.current
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Column {
                            Text("Saldo Koin Aktif", style = MaterialTheme.typography.labelMedium, color = gplColors.gold)
                            Text(
                                text = "🪙 ${uiState.profile.coins}",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                        if (uiState.coinTransactions.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showConfirm = true },
                                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.6f))
                            ) {
                                Text("Hapus Log", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.coinTransactions.isEmpty()) {
            item {
                GplCenteredContainer {
                    GplEmptyState(
                        icon = Icons.Rounded.MonetizationOn,
                        title = "Belum Ada Transaksi Koin",
                        message = "Mainkan Word Quest, Cocokkan Kata, Susun Kalimat, atau Kuis untuk mengumpulkan koin."
                    )
                }
            }
        } else {
            items(uiState.coinTransactions, key = { it.id }) { tx ->
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text(
                                    formatter.format(Date(tx.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gplColors.textSecondary
                                )
                            }
                            Text(
                                text = if (tx.amount >= 0) "+${tx.amount}" else "${tx.amount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.amount >= 0) gplColors.success else gplColors.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Hapus Riwayat Transaksi?", color = gplColors.textPrimary) },
            text = {
                Text(
                    "Catatan transaksi koin akan dihapus tanpa mengubah saldo koin aktif saat ini.",
                    color = gplColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearTransactions()
                        showConfirm = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Hapus", color = gplColors.error) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirm = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Batal") }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    uiState: GplUiState,
    onSetDarkMode: (Boolean) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetBgmEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetBgmVolume: (Float) -> Unit,
    onSetFontScalePreset: (Int) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onResetGameProgress: (String) -> Unit,
    onSetVoiceOverEnabled: (Boolean) -> Unit = {},
    onSetVoiceOverVolume: (Float) -> Unit = {}
) {
    val gplColors = LocalGplColors.current
    val settings = uiState.settings
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var resetTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val gameResetOptions = remember {
        listOf(
            "wordquest" to "Susun Kata (Word Quest)",
            "cocokkan_kata" to "Cocokkan Kata",
            "susun_kalimat" to "Susun Kalimat",
            "tebak_gambar" to "Tebak Gambar Budaya",
            "puzzle_gambar" to "Puzzle Gambar Pakpak",
            "teka_teki" to "Teka-Teki Pakpak"
        )
    }

    DisposableEffect(lifecycleOwner, settings.remindersEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (StudyReminderScheduler.hasNotificationPermission(context)) {
                    permissionMessage = null
                } else if (settings.remindersEnabled) {
                    onSetRemindersEnabled(false)
                    permissionMessage = "Izin notifikasi dinonaktifkan di Setelan Android. Aktifkan kembali untuk menerima pengingat harian."
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetRemindersEnabled(true)
            permissionMessage = null
        } else {
            onSetRemindersEnabled(false)
            permissionMessage = "Izin notifikasi ditolak. Aktifkan izin notifikasi di Setelan Android untuk menerima pengingat harian."
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Tampilan & Kenyamanan",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode Gelap", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text("Nyaman dibaca pada malam hari", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            Switch(
                                checked = settings.darkMode,
                                onCheckedChange = onSetDarkMode,
                                modifier = Modifier.testTag("settings_dark_mode_switch")
                            )
                        }

                        Text("Ukuran Teks", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Kecil", "Normal", "Besar").forEachIndexed { idx, label ->
                                val selected = settings.fontScalePreset == idx
                                Button(
                                    onClick = { onSetFontScalePreset(idx) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) gplColors.actionContainer else gplColors.surfaceAlt,
                                        contentColor = if (selected) gplColors.onActionContainer else gplColors.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_font_$idx")
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }
                }
            }

        GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Audio Permainan & Interaksi",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Efek Suara (SFX)", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text("Suara tombol, benar/salah, kombo, & menang", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            Switch(
                                checked = settings.soundEnabled,
                                onCheckedChange = onSetSoundEnabled,
                                modifier = Modifier.testTag("settings_sfx_switch")
                            )
                        }
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSetSfxVolume,
                            enabled = settings.soundEnabled,
                            colors = SliderDefaults.colors(thumbColor = gplColors.gold, activeTrackColor = gplColors.gold)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Musik Latar (BGM)", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text("Alunan pentatonik tenang selama aplikasi aktif", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            Switch(
                                checked = settings.bgmEnabled,
                                onCheckedChange = onSetBgmEnabled,
                                modifier = Modifier.testTag("settings_bgm_switch")
                            )
                        }
                        Slider(
                            value = settings.bgmVolume,
                            onValueChange = onSetBgmVolume,
                            enabled = settings.soundEnabled && settings.bgmEnabled,
                            colors = SliderDefaults.colors(thumbColor = gplColors.gold, activeTrackColor = gplColors.gold)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Narator Suara (Voice Over)", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text("Panduan dan respons suara interaktif di 7 arena game (terpisah dari SFX)", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            Switch(
                                checked = uiState.voiceOverEnabled,
                                onCheckedChange = onSetVoiceOverEnabled,
                                modifier = Modifier.testTag("settings_vo_switch")
                            )
                        }
                        Slider(
                            value = uiState.voiceOverVolume,
                            onValueChange = onSetVoiceOverVolume,
                            enabled = uiState.voiceOverEnabled,
                            colors = SliderDefaults.colors(thumbColor = gplColors.gold, activeTrackColor = gplColors.gold),
                            modifier = Modifier.testTag("settings_vo_slider")
                        )
                    }
                }
            }

        GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Pengingat Belajar",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pengingat Harian (19:00)", style = MaterialTheme.typography.titleSmall, color = gplColors.textPrimary)
                                Text("Pengingat ringan lokal tanpa koneksi internet", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                            }
                            Switch(
                                checked = settings.remindersEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        permissionMessage = null
                                        onSetRemindersEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !StudyReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        permissionMessage = null
                                        onSetRemindersEnabled(true)
                                    }
                                },
                                modifier = Modifier.testTag("settings_reminder_switch")
                            )
                        }
                        permissionMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = gplColors.warning)
                            OutlinedButton(
                                onClick = {
                                    val notificationSettingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    } else {
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                    }.apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    val launched = runCatching {
                                        context.startActivity(notificationSettingsIntent)
                                    }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null)
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_open_notification_settings")
                            ) {
                                Text("Buka Setelan Notifikasi")
                            }
                        }
                    }
                }
            }

        GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Kelola Progres Permainan",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        gameResetOptions.forEach { (id, label) ->
                            OutlinedButton(
                                onClick = { resetTargetId = id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_reset_$id")
                            ) {
                                Text("Reset Progres $label", color = gplColors.error)
                            }
                        }
                    }
                }
            }
    }

    val resetTarget = resetTargetId?.let { id -> gameResetOptions.find { it.first == id } }
    resetTarget?.let { (id, label) ->
        AlertDialog(
            onDismissRequest = { resetTargetId = null },
            title = { Text("Reset Progres $label?", color = gplColors.textPrimary) },
            text = {
                Text(
                    "Level terbuka dan skor terbaik untuk $label akan dikembalikan ke awal. Profil XP & Koin tidak hilang.",
                    color = gplColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetGameProgress(id)
                        resetTargetId = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Reset", color = gplColors.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { resetTargetId = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Batal") }
            }
        )
    }
}

@Composable
fun AboutScreen() {
    val gplColors = LocalGplColors.current
    val sections = listOf(
        "Profil Aplikasi" to "GO PAKPAK LEARN (GPL) versi ${BuildConfig.VERSION_NAME} adalah platform edukasi bahasa dan budaya Pakpak berbasis Android yang dirancang ringan, modern, dan dapat dipakai penuh secara offline.",
        "Integritas Data Bahasa Pakpak" to "Seluruh kosakata, angka, kekerabatan, tata bahasa, percakapan, budaya, dan umpama bahasa Pakpak telah diverifikasi serta dijaga konsistensinya sesuai sumber data aplikasi.",
        "Privasi & Penyimpanan Lokal" to "Profil pelajar, XP, koin, favorit, riwayat belajar, dan progres permainan disimpan sepenuhnya di perangkat Anda melalui database Room lokal tanpa kewajiban membuat akun.",
        "Syarat & Izin Aplikasi" to "Izin notifikasi bersifat opsional dan hanya diminta jika Anda mengaktifkan Pengingat Belajar Harian di menu Pengaturan.",
        "Dukungan & Pelaporan" to "Jika Anda menemukan masukan ejaan atau saran pengembangan bahasa Pakpak, silakan sampaikan melalui saluran pengembang GO PAKPAK LEARN."
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        Text("🌿", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(6.dp))
                        Text("GO PAKPAK LEARN", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text(
                            text = "Versi ${BuildConfig.VERSION_NAME} • Bahasa & Budaya Pakpak",
                            style = MaterialTheme.typography.labelLarge,
                            color = gplColors.gold
                        )
                    }
                }
            }
        }

        items(sections, key = { it.first }) { (title, body) ->
            GplCenteredContainer {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = gplColors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = gplColors.textSecondary)
                    }
                }
            }
        }
    }
}
