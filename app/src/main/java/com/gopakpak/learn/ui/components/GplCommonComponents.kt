package com.gopakpak.learn.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.GPLBannerAd
import com.gopakpak.learn.GPLRewardLimitManager
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlinx.coroutines.delay

fun intListSaver(): Saver<List<Int>, Any> = listSaver<List<Int>, Int>(
    save = { it.toList() },
    restore = { it }
)

fun intSetSaver(): Saver<Set<Int>, Any> = listSaver<Set<Int>, Int>(
    save = { it.toList() },
    restore = { it.toSet() }
)

fun stringSetSaver(): Saver<Set<String>, Any> = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() }
)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GplTopAppBar(
    title: String,
    subtitle: String? = null,
    canNavigateBack: Boolean = true,
    onBack: () -> Unit = {},
    coins: Int,
    onCoinsClick: () -> Unit,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit
) {
    val gplColors = LocalGplColors.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = gplColors.navy,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = gplColors.gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCoinsClick)
                    .minimumInteractiveComponentSize()
                    .testTag("top_coin_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("🪙", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = coins.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = gplColors.gold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_sound_toggle")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = if (soundEnabled) "Matikan efek suara" else "Nyalakan efek suara",
                    tint = if (soundEnabled) gplColors.gold else Color.White.copy(alpha = 0.65f)
                )
            }
        }
    )
}

@Composable
fun GplCenteredContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 760.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}

@Composable
fun GplSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textSecondary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari",
                tint = gplColors.gold
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = gplColors.textSecondary
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = gplColors.surface,
            unfocusedContainerColor = gplColors.surface,
            focusedBorderColor = gplColors.gold,
            unfocusedBorderColor = gplColors.border,
            focusedTextColor = gplColors.textPrimary,
            unfocusedTextColor = gplColors.textPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_input")
    )
}

@Composable
fun GplSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val gplColors = LocalGplColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = gplColors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (actionLabel != null && onActionClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = gplColors.brandAccent
                )
            }
        }
    }
}

@Composable
fun GplStatBadgeCard(
    emoji: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalGplColors.current.gold
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape)
            ) {
                Text(emoji, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = gplColors.textPrimary,
                maxLines = 1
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
fun GplEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Verified
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.dp, gplColors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                gplColors.navy.copy(alpha = 0.10f),
                                gplColors.gold.copy(alpha = 0.22f)
                            )
                        ),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = gplColors.gold,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = gplColors.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textSecondary
            )
        }
    }
}

@Composable
fun GplAnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = LocalGplColors.current.surfaceAlt,
    fillColor: Color = LocalGplColors.current.gold
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "progress_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(fillColor)
        )
    }
}

@Composable
fun GplAdaptiveBannerSlot(
    placement: GPLAdsManager.BannerPlacement,
    modifier: Modifier = Modifier
) {
    val adsServingEnabled = GPLAdsManager.isAdsServingEnabled()
    val adsReady by GPLAdsManager.initializedFlow.collectAsState()
    val context = LocalContext.current
    val activity = context.findActivity()
    val lifecycleOwner = LocalLifecycleOwner.current

    AnimatedVisibility(visible = adsServingEnabled && adsReady && activity != null) {
        if (activity != null) {
            val container = remember(context) {
                FrameLayout(context).apply {
                    foregroundGravity = Gravity.CENTER
                }
            }
            DisposableEffect(container, placement, adsReady) {
                GPLBannerAd.load(
                    activity = activity,
                    container = container,
                    adUnitId = GPLAdsManager.bannerAdUnitId(placement),
                    lifecycleOwner = lifecycleOwner
                )
                onDispose {
                    GPLBannerAd.destroy(container)
                }
            }
            AndroidView(
                factory = { container },
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
fun GplStarRatingRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 30.dp
) {
    val gplColors = LocalGplColors.current
    val clamped = stars.coerceIn(0, 3)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Perolehan $clamped dari 3 bintang"
        }
    ) {
        repeat(3) { s ->
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (s < clamped) gplColors.gold else gplColors.border,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun GplGameProgressSummaryPill(
    unlockedLevel: Int,
    maxLevel: Int,
    bestScore: Int,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = "Level Terbuka: ${unlockedLevel.coerceIn(1, maxLevel)}/$maxLevel • Skor Terbaik: $bestScore",
            style = MaterialTheme.typography.labelMedium,
            color = gplColors.gold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun GplRewardedCoinsButton(
    rewardSourceLabel: String,
    onCoinsEarned: (Int, String) -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonLabel: String = "Tonton Video Hadiah (+30 Koin)"
) {
    if (!GPLAdsManager.isAdsServingEnabled()) return
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val activity = context.findActivity()

    val rewardedAdReady by GPLAdsManager.rewardedAdReadyFlow.collectAsState()
    val rewardedSessionActive by GPLAdsManager.rewardedSessionActiveFlow.collectAsState()
    var rewardCooldownRemaining by remember {
        mutableLongStateOf(GPLRewardLimitManager.cooldownRemaining(context))
    }
    var rewardGateRevision by remember { mutableIntStateOf(0) }

    LaunchedEffect(rewardGateRevision) {
        while (true) {
            val remaining = GPLRewardLimitManager.cooldownRemaining(context)
            rewardCooldownRemaining = remaining
            if (remaining <= 0L) break
            delay(minOf(remaining, 1_000L))
        }
    }

    val rewardCount = GPLRewardLimitManager.rewardCount(context)
    val remainingQuota = (GPLRewardLimitManager.DAILY_LIMIT - rewardCount).coerceAtLeast(0)
    val rewardButtonEnabled =
        activity != null &&
            rewardedAdReady &&
            !rewardedSessionActive &&
            rewardCooldownRemaining <= 0L &&
            rewardCount < GPLRewardLimitManager.DAILY_LIMIT &&
            GPLRewardLimitManager.canReceiveReward(context)

    val rewardButtonStatus = when {
        rewardedSessionActive -> "Iklan sedang berlangsung..."
        rewardCount >= GPLRewardLimitManager.DAILY_LIMIT ->
            "Batas hadiah harian tercapai (${GPLRewardLimitManager.DAILY_LIMIT}/${GPLRewardLimitManager.DAILY_LIMIT})."
        rewardCooldownRemaining > 0L ->
            "Tunggu ${((rewardCooldownRemaining + 999L) / 1_000L)} detik (kuota hari ini: $remainingQuota/${GPLRewardLimitManager.DAILY_LIMIT})."
        !rewardedAdReady -> "Menyiapkan iklan... (kuota hari ini: $remainingQuota/${GPLRewardLimitManager.DAILY_LIMIT})"
        activity == null -> "Iklan belum tersedia di tampilan ini."
        else -> "Siap mendapatkan 30 koin (sisa kuota hari ini: $remainingQuota/${GPLRewardLimitManager.DAILY_LIMIT})."
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {
                if (rewardButtonEnabled) {
                    GPLAdsManager.showRewarded(
                        activity = activity,
                        onRewardEarned = {
                            if (GPLRewardLimitManager.recordSuccessfulReward(context)) {
                                rewardGateRevision++
                                onCoinsEarned(30, rewardSourceLabel)
                                onStatusMessage("+30 Koin berhasil ditambahkan!")
                            } else {
                                rewardGateRevision++
                                onStatusMessage(rewardButtonStatus)
                            }
                        },
                        onUnavailable = {
                            onStatusMessage("Iklan hadiah belum tersedia saat ini.")
                        }
                    )
                } else {
                    onStatusMessage(rewardButtonStatus)
                }
            },
            enabled = rewardButtonEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("rewarded_ad_coins_button")
        ) {
            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(buttonLabel)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = rewardButtonStatus,
            style = MaterialTheme.typography.bodySmall,
            color = gplColors.textSecondary
        )
    }
}

