package com.gopakpak.learn.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopakpak.learn.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val JakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

data class GplSemanticColors(
    val isDark: Boolean,
    val navy: Color,
    val navyElevated: Color,
    val gold: Color,
    val goldSoft: Color,
    val onGoldSoft: Color,
    val onGoldSoftSecondary: Color,
    val actionContainer: Color,
    val onActionContainer: Color,
    val tileContainer: Color,
    val onTileContainer: Color,
    val brandAccent: Color,
    val toastContainer: Color,
    val cream: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val onSuccess: Color,
    val error: Color,
    val warning: Color
)

private val LightSemanticColors = GplSemanticColors(
    isDark = false,
    navy = Color(0xFF0A1B3D),
    navyElevated = Color(0xFF152C5B),
    gold = Color(0xFFCDA44C),
    goldSoft = Color(0xFFF6EBD1),
    onGoldSoft = Color(0xFF0A1B3D),
    onGoldSoftSecondary = Color(0xFF152C5B),
    actionContainer = Color(0xFF0A1B3D),
    onActionContainer = Color.White,
    tileContainer = Color(0xFF0A1B3D),
    onTileContainer = Color.White,
    brandAccent = Color(0xFF0A1B3D),
    toastContainer = Color(0xFF0A1B3D),
    cream = Color(0xFFF8F6ED),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF1ECE0),
    border = Color(0xFFE4DAC2),
    textPrimary = Color(0xFF162238),
    textSecondary = Color(0xFF5A657A),
    success = Color(0xFF2E7D52),
    onSuccess = Color.White,
    error = Color(0xFFC83E3B),
    warning = Color(0xFFD9822B)
)

private val DarkSemanticColors = GplSemanticColors(
    isDark = true,
    navy = Color(0xFF081226),
    navyElevated = Color(0xFF182C54),
    gold = Color(0xFFE7C16B),
    goldSoft = Color(0xFF332A14),
    onGoldSoft = Color(0xFFFFE7A3),
    onGoldSoftSecondary = Color(0xFFE4D198),
    actionContainer = Color(0xFFE7C16B),
    onActionContainer = Color(0xFF0A1224),
    tileContainer = Color(0xFF1C3463),
    onTileContainer = Color.White,
    brandAccent = Color(0xFFE7C16B),
    toastContainer = Color(0xFF182C54),
    cream = Color(0xFF0A1224),
    surface = Color(0xFF101D38),
    surfaceAlt = Color(0xFF182A4E),
    border = Color(0xFF283D69),
    textPrimary = Color(0xFFF5F1E6),
    textSecondary = Color(0xFFAAB7D0),
    success = Color(0xFF56C285),
    onSuccess = Color(0xFF062112),
    error = Color(0xFFEF746B),
    warning = Color(0xFFF0A74B)
)

val LocalGplColors = staticCompositionLocalOf { LightSemanticColors }

private val GplLightScheme = lightColorScheme(
    primary = Color(0xFF0A1B3D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6EBD1),
    onPrimaryContainer = Color(0xFF0A1B3D),
    secondary = Color(0xFFCDA44C),
    onSecondary = Color(0xFF0A1B3D),
    secondaryContainer = Color(0xFFF1ECE0),
    onSecondaryContainer = Color(0xFF162238),
    tertiary = Color(0xFF2E7D52),
    onTertiary = Color.White,
    background = Color(0xFFF8F6ED),
    onBackground = Color(0xFF162238),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF162238),
    surfaceVariant = Color(0xFFF1ECE0),
    onSurfaceVariant = Color(0xFF5A657A),
    outline = Color(0xFFE4DAC2),
    error = Color(0xFFC83E3B),
    onError = Color.White
)

private val GplDarkScheme = darkColorScheme(
    primary = Color(0xFFE7C16B),
    onPrimary = Color(0xFF0A1224),
    primaryContainer = Color(0xFF1B2E56),
    onPrimaryContainer = Color(0xFFF5F1E6),
    secondary = Color(0xFFE7C16B),
    onSecondary = Color(0xFF0A1224),
    secondaryContainer = Color(0xFF182A4E),
    onSecondaryContainer = Color(0xFFF5F1E6),
    tertiary = Color(0xFF56C285),
    onTertiary = Color(0xFF062112),
    background = Color(0xFF0A1224),
    onBackground = Color(0xFFF5F1E6),
    surface = Color(0xFF101D38),
    onSurface = Color(0xFFF5F1E6),
    surfaceVariant = Color(0xFF182A4E),
    onSurfaceVariant = Color(0xFFAAB7D0),
    outline = Color(0xFF283D69),
    error = Color(0xFFEF746B),
    onError = Color(0xFF2A0908)
)

private fun buildTypography(scale: Float): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (34f * scale).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (23f * scale).sp,
        lineHeight = (29f * scale).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (19f * scale).sp,
        lineHeight = (25f * scale).sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (18f * scale).sp,
        lineHeight = (24f * scale).sp
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (15.5f * scale).sp,
        lineHeight = (21f * scale).sp
    ),
    titleSmall = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13.5f * scale).sp,
        lineHeight = (19f * scale).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13.5f * scale).sp,
        lineHeight = (20f * scale).sp
    ),
    bodySmall = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (17f * scale).sp
    ),
    labelLarge = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (13.5f * scale).sp,
        lineHeight = (18f * scale).sp
    ),
    labelMedium = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (11.5f * scale).sp,
        lineHeight = (15f * scale).sp
    ),
    labelSmall = TextStyle(
        fontFamily = JakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (10.5f * scale).sp,
        lineHeight = (14f * scale).sp
    )
)

private val GplShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GplAppTheme(
    darkTheme: Boolean,
    fontScalePreset: Int = 1,
    content: @Composable () -> Unit
) {
    val scale = when (fontScalePreset) {
        0 -> 0.90f
        2 -> 1.14f
        else -> 1.0f
    }
    val semantics = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val colorScheme = if (darkTheme) GplDarkScheme else GplLightScheme

    CompositionLocalProvider(LocalGplColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(scale),
            shapes = GplShapes,
            content = content
        )
    }
}
