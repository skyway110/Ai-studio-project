package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val HafezDarkColorScheme = darkColorScheme(
    primary = AntiqueGoldLight,
    onPrimary = MidnightNavy,
    primaryContainer = AntiqueGoldDark,
    onPrimaryContainer = WarmIvory,
    secondary = PersianTurquoiseLight,
    onSecondary = MidnightNavy,
    secondaryContainer = PersianTurquoiseDeep,
    onSecondaryContainer = WarmIvory,
    tertiary = DamaskRose,
    onTertiary = WarmIvory,
    tertiaryContainer = DeepEmerald,
    onTertiaryContainer = WarmIvory,
    background = MidnightNavy,
    onBackground = WarmIvory,
    surface = MidnightNavyElevated,
    onSurface = WarmIvory,
    surfaceVariant = MidnightNavyCard,
    onSurfaceVariant = Color(0xFFD0C7B4),
    outline = AntiqueGold.copy(alpha = 0.45f),
    outlineVariant = MidnightNavyBorder,
    error = SoftErrorDark,
    onError = MidnightNavy
)

private val HafezLightColorScheme = lightColorScheme(
    primary = AntiqueGoldDark,
    onPrimary = WarmIvory,
    primaryContainer = Color(0xFFF3E2B8),
    onPrimaryContainer = InkNavy,
    secondary = PersianTurquoiseDeep,
    onSecondary = WarmIvory,
    secondaryContainer = Color(0xFFD0ECEC),
    onSecondaryContainer = InkNavy,
    tertiary = DeepEmerald,
    onTertiary = WarmIvory,
    tertiaryContainer = Color(0xFFD5E9E2),
    onTertiaryContainer = InkNavy,
    background = WarmIvory,
    onBackground = InkNavy,
    surface = Color(0xFFFCF7EC),
    onSurface = InkNavy,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = InkMuted,
    outline = AntiqueGoldDark.copy(alpha = 0.45f),
    outlineVariant = WarmParchmentBorder,
    error = SoftErrorLight,
    onError = WarmIvory
)

private val HafezShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FalHafezTheme(
    darkTheme: Boolean = true,
    poemFontChoice: PersianFontChoice = PersianFontChoice.AMIRI,
    textScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HafezDarkColorScheme else HafezLightColorScheme
    val typography = buildHafezTypography(poemFont = poemFontChoice.family, scale = textScale)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = HafezShapes,
            content = content
        )
    }
}
