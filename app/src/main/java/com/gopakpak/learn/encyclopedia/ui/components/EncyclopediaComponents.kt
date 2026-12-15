package com.gopakpak.learn.encyclopedia.ui.components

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.R
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSection
import com.gopakpak.learn.ui.theme.LocalGplColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun mapEncyclopediaDrawable(drawableName: String): Int? = when (drawableName.trim()) {
    "img_budaya_runggu" -> R.drawable.img_budaya_runggu
    "img_budaya_kalondang" -> R.drawable.img_budaya_kalondang
    "img_budaya_gung" -> R.drawable.img_budaya_gung
    "img_budaya_busana_pakpak" -> R.drawable.img_budaya_busana_pakpak
    "img_budaya_oles" -> R.drawable.img_budaya_oles
    "img_budaya_borgot" -> R.drawable.img_budaya_borgot
    "img_budaya_sopo_mbelin" -> R.drawable.img_budaya_sopo_mbelin
    "img_hero_pakpak" -> R.drawable.img_hero_pakpak
    "img_budaya_gerga_beraspati" -> R.drawable.img_budaya_gerga_beraspati
    "img_budaya_mejan" -> R.drawable.img_budaya_mejan
    "img_budaya_pelleng" -> R.drawable.img_budaya_pelleng
    else -> null
}

fun formatEncyclopediaTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "-"
    return runCatching {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
        formatter.format(Date(epochMs))
    }.getOrDefault("-")
}

@Composable
fun VerificationBadgePill(
    status: String,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val upper = status.uppercase(Locale.ROOT)
    val (bg, fg, border) = when {
        upper.contains("PERBEDAAN") || upper.contains("DRAFT") -> Triple(
            gplColors.warning.copy(alpha = 0.14f),
            gplColors.warning,
            gplColors.warning.copy(alpha = 0.4f)
        )
        upper.contains("TERVERIFIKASI") && !upper.contains("DALAM VERIFIKASI") -> Triple(
            gplColors.success.copy(alpha = 0.14f),
            gplColors.success,
            gplColors.success.copy(alpha = 0.4f)
        )
        else -> Triple(
            gplColors.goldSoft,
            gplColors.onGoldSoft,
            gplColors.gold.copy(alpha = 0.55f)
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EncyclopediaFontSizeBar(
    fontScalePreset: Int,
    onSetFontScalePreset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val options = listOf(
        0 to "Kecil",
        1 to "Normal",
        2 to "Besar"
    )
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surfaceAlt),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Ukuran Teks",
                style = MaterialTheme.typography.labelLarge,
                color = gplColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (preset, label) ->
                    val selected = fontScalePreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSetFontScalePreset(preset) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = gplColors.navy,
                            selectedLabelColor = gplColors.gold
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_font_preset_$preset")
                    )
                }
            }
        }
    }
}

@Composable
fun EncyclopediaPlainTextReferenceCard(
    references: List<String>,
    modifier: Modifier = Modifier,
    title: String = "Referensi & Sumber Tertulis (Teks Biasa)"
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = title,
                    tint = gplColors.gold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = gplColors.textPrimary
                )
            }
            if (references.isEmpty()) {
                Text(
                    text = "Belum ada rujukan pustaka tercatat untuk entri ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = gplColors.textSecondary
                )
            } else {
                references.forEachIndexed { index, ref ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = gplColors.brandAccent
                        )
                        Text(
                            text = ref,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncyclopediaTocSheet(
    articleTitle: String,
    sections: List<EncyclopediaSection>,
    currentSectionId: String?,
    onSelectIntro: () -> Unit,
    onSelectSection: (EncyclopediaSection) -> Unit,
    onSelectReferences: () -> Unit,
    onDismiss: () -> Unit
) {
    val gplColors = LocalGplColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = gplColors.surface,
        contentColor = gplColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = "Daftar Isi",
                    tint = gplColors.gold
                )
                Text(
                    text = "Daftar Isi Artikel",
                    style = MaterialTheme.typography.titleMedium,
                    color = gplColors.textPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = articleTitle,
                style = MaterialTheme.typography.bodySmall,
                color = gplColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    TocEntryRow(
                        badge = "00",
                        title = "Pengantar & Ringkasan",
                        selected = currentSectionId == null || currentSectionId == "intro",
                        testTag = "toc_item_intro",
                        onClick = {
                            onDismiss()
                            onSelectIntro()
                        }
                    )
                }
                itemsIndexed(sections, key = { _, sec -> sec.id }) { index, section ->
                    val num = (index + 1).toString().padStart(2, '0')
                    TocEntryRow(
                        badge = num,
                        title = section.title,
                        selected = currentSectionId == section.id,
                        testTag = "toc_item_${section.id}",
                        onClick = {
                            onDismiss()
                            onSelectSection(section)
                        }
                    )
                }
                item {
                    TocEntryRow(
                        badge = "REF",
                        title = "Catatan Sumber & Pustaka",
                        selected = currentSectionId == "references",
                        testTag = "toc_item_references",
                        onClick = {
                            onDismiss()
                            onSelectReferences()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TocEntryRow(
    badge: String,
    title: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) gplColors.goldSoft else gplColors.surfaceAlt,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) gplColors.gold else gplColors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        if (selected) gplColors.navy else gplColors.surface,
                        CircleShape
                    )
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) gplColors.gold else gplColors.textSecondary
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) gplColors.onGoldSoft else gplColors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Bagian aktif",
                    tint = gplColors.gold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EncyclopediaContentGate(
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    val gplColors = LocalGplColors.current
    when {
        isLoading -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = gplColors.gold)
                    Text(
                        text = "Memuat Ensiklopedia Pakpak...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = gplColors.textSecondary
                    )
                }
            }
        }
        errorMessage != null -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                    border = BorderStroke(1.dp, gplColors.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Gagal memuat",
                            tint = gplColors.error,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Konten Belum Dapat Dimuat",
                            style = MaterialTheme.typography.titleMedium,
                            color = gplColors.textPrimary
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = gplColors.textSecondary
                        )
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gplColors.actionContainer,
                                contentColor = gplColors.onActionContainer
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Coba Muat Ulang")
                        }
                    }
                }
            }
        }
        else -> content()
    }
}

@Composable
fun EncyclopediaEditorialNoteCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val gplColors = LocalGplColors.current
    val bg = if (isWarning) gplColors.warning.copy(alpha = 0.12f) else gplColors.goldSoft
    val border = if (isWarning) gplColors.warning.copy(alpha = 0.45f) else gplColors.gold.copy(alpha = 0.5f)
    val iconColor = if (isWarning) gplColors.warning else gplColors.onGoldSoft
    val textColor = if (isWarning) gplColors.textPrimary else gplColors.onGoldSoftSecondary

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isWarning) gplColors.textPrimary else gplColors.onGoldSoft
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor
                )
            }
        }
    }
}
