package com.gopakpak.learn.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val color: Color,
    val rotationSpeed: Float,
    val initialRotation: Float
)

@Composable
fun GplConfettiBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val particles = remember(triggerKey) {
        val palette = listOf(
            Color(0xFFD4AF37),
            Color(0xFF10B981),
            Color(0xFF38BDF8),
            Color(0xFFF59E0B),
            Color(0xFFF43F5E),
            Color(0xFFFAF5E8)
        )
        val rng = Random(triggerKey * 9973 + 17)
        List(48) { idx ->
            val angle = (rng.nextFloat() * PI * 1.4 - PI * 1.2).toFloat()
            val speed = 0.35f + rng.nextFloat() * 0.75f
            ConfettiParticle(
                xFraction = 0.2f + rng.nextFloat() * 0.6f,
                startYFraction = 0.12f + rng.nextFloat() * 0.18f,
                vx = cos(angle) * speed * 0.45f,
                vy = sin(angle) * speed * 0.6f - 0.15f,
                sizeDp = 6f + rng.nextFloat() * 6f,
                color = palette[idx % palette.size],
                rotationSpeed = (rng.nextFloat() - 0.5f) * 360f,
                initialRotation = rng.nextFloat() * 360f
            )
        }
    }

    var elapsedMs by remember(triggerKey) { mutableLongStateOf(0L) }
    val durationMs = 1700L

    LaunchedEffect(triggerKey) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs = (now - startNanos) / 1_000_000L
            if (elapsedMs >= durationMs) break
        }
    }

    val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    if (progress < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = elapsedMs / 1000f
            val alpha = (1f - progress * progress).coerceIn(0f, 1f)
            val gravity = 1.25f
            particles.forEach { p ->
                val x = (p.xFraction + p.vx * t) * size.width
                val y = (p.startYFraction + p.vy * t + 0.5f * gravity * t * t) * size.height
                if (y <= size.height + 40f) {
                    val pxSize = p.sizeDp.dp.toPx()
                    val rot = p.initialRotation + p.rotationSpeed * t
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        drawRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(x - pxSize / 2f, y - pxSize / 3f),
                            size = Size(pxSize, pxSize * 0.65f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GplAnimatedScoreComboPill(
    score: Int,
    combo: Int,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 360),
        label = "score_ticker"
    )
    val comboScale by animateFloatAsState(
        targetValue = if (combo >= 2) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "combo_pop"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = gplColors.goldSoft,
            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.6f))
        ) {
            Text(
                text = "Skor $animatedScore",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = gplColors.onGoldSoft,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        AnimatedVisibility(
            visible = combo >= 2,
            enter = fadeIn() + scaleIn(initialScale = 0.7f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = gplColors.success.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, gplColors.success.copy(alpha = 0.6f)),
                modifier = Modifier.scale(comboScale)
            ) {
                Text(
                    text = "🔥 x$combo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = gplColors.success,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun GplShakeContainer(
    shakeKey: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0) {
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 0f)
            offsets.forEach { target ->
                offsetX.animateTo(target, animationSpec = tween(durationMillis = 45))
            }
        }
    }
    Box(
        modifier = modifier.offset { IntOffset(offsetX.value.roundToInt(), 0) }
    ) {
        content()
    }
}

@Composable
fun GplRewardBannerPill(
    xp: Int,
    coins: Int,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = gplColors.goldSoft,
        border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = "+$xp XP",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = gplColors.onGoldSoft
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "•",
                style = MaterialTheme.typography.labelLarge,
                color = gplColors.onGoldSoft.copy(alpha = 0.6f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "+$coins Koin 🪙",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = gplColors.onGoldSoft
            )
        }
    }
}
