package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentColor
import com.example.model.ThemeMode

/**
 * Precision Design Tokens resolved dynamically for the 3 ThemeModes (Light / Dark / Pure Black)
 * and 9 AccentColors. Engineered to match the uploaded UI reference:
 * - Soft cool lavender-white canvas (#F6F7FB) with borderless pure white (#FFFFFF) 20dp cards
 * - Large 34dp curved top header sheets and 34dp modal bottom sheets with deep slate scrim
 * - Diffuse colored glow shadows on active pills, primary CTAs, and 18dp squircle FABs
 */
data class HeroGradientColors(
    val start: Color,
    val mid: Color,
    val end: Color,
    val shade1: Color,
    val shade2: Color,
    val chartAccent: Color,
    val mintBadgeBg: Color,
    val mintBadgeInk: Color,
    val shade2BadgeBg: Color,
    val shade2BadgeInk: Color,
    val coralBadgeBg: Color,
    val coralBadgeInk: Color,
    val tooltipBg: Color,
    val tooltipInk: Color = SlateInk,
    val peachTileStart: Color = MockupPeachLight,
    val peachTileEnd: Color = MockupPeachSoft,
    val peachBar: Color = MockupPeachBar,
    val periwinkleBar: Color = MockupPeriwinkleBar,
    val cobaltPill: Color = MockupCobaltPill,
    val growthMintBg: Color = MockupMintPillBg,
    val growthMintInk: Color = MockupMintPillInk,
    val dockPeachCircle: Color = MockupDockPeachCircle,
    val glassBorder: Color = Color.White.copy(alpha = 0.88f),
    val sheetScrim: Color = MockupScrimColor.copy(alpha = 0.42f),
    val cardAmbientShadow: Color = Color(0xFF1F2A44).copy(alpha = 0.08f),
    val isDark: Boolean = false,
    val isAmoled: Boolean = false
)

val LocalHeroGradientColors = staticCompositionLocalOf {
    val spec = AccentColor.OBSIDIAN_BLACK.toSpec()
    HeroGradientColors(
        start = spec.lightBannerBg,
        mid = spec.lightBannerBg,
        end = spec.lightBannerBg,
        shade1 = spec.lightPrimary,
        shade2 = spec.lightSecondary,
        chartAccent = spec.lightPrimary,
        mintBadgeBg = spec.lightPrimaryContainer,
        mintBadgeInk = spec.lightOnPrimaryContainer,
        shade2BadgeBg = spec.lightSecondaryContainer,
        shade2BadgeInk = spec.lightOnSecondaryContainer,
        coralBadgeBg = ErrorContainerLight,
        coralBadgeInk = ErrorCrimson,
        tooltipBg = spec.tooltipLightBg,
        tooltipInk = SlateInk,
        peachTileStart = MockupPeachLight,
        peachTileEnd = MockupPeachSoft,
        peachBar = MockupPeachBar,
        periwinkleBar = MockupPeriwinkleBar,
        cobaltPill = MockupCobaltPill,
        growthMintBg = MockupMintPillBg,
        growthMintInk = MockupMintPillInk,
        dockPeachCircle = MockupDockPeachCircle,
        glassBorder = Color.White.copy(alpha = 0.88f),
        sheetScrim = MockupScrimColor.copy(alpha = 0.42f),
        cardAmbientShadow = Color(0xFF1F2A44).copy(alpha = 0.08f),
        isDark = false,
        isAmoled = false
    )
}

private fun buildLightColorScheme(spec: AccentColorSpec): ColorScheme = lightColorScheme(
    primary = spec.lightPrimary,
    onPrimary = spec.lightOnPrimary,
    primaryContainer = spec.lightPrimaryContainer,
    onPrimaryContainer = spec.lightOnPrimaryContainer,
    secondary = spec.lightSecondary,
    onSecondary = spec.lightOnSecondary,
    secondaryContainer = spec.lightSecondaryContainer,
    onSecondaryContainer = spec.lightOnSecondaryContainer,
    tertiary = spec.lightSecondary,
    onTertiary = spec.lightOnSecondary,
    tertiaryContainer = spec.lightSecondaryContainer,
    onTertiaryContainer = spec.lightOnSecondaryContainer,
    background = FintechLightBackground,
    onBackground = SlateInk,
    surface = FintechLightSurface,
    onSurface = SlateInk,
    surfaceVariant = FintechLightSurfaceVariant,
    onSurfaceVariant = MutedSlateInk,
    surfaceContainerLowest = FintechLightSurface,
    surfaceContainerLow = FintechLightSurfaceLow,
    surfaceContainer = FintechLightSurfaceContainer,
    surfaceContainerHigh = FintechLightSurfaceHigh,
    outline = CoolOutline,
    outlineVariant = HairlineGray,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight
)

private fun buildDarkColorScheme(spec: AccentColorSpec): ColorScheme = darkColorScheme(
    primary = spec.darkPrimary,
    onPrimary = spec.darkOnPrimary,
    primaryContainer = spec.darkPrimaryContainer,
    onPrimaryContainer = spec.darkOnPrimaryContainer,
    secondary = spec.darkSecondary,
    onSecondary = spec.darkOnSecondary,
    secondaryContainer = spec.darkSecondaryContainer,
    onSecondaryContainer = spec.darkOnSecondaryContainer,
    tertiary = spec.darkSecondary,
    onTertiary = spec.darkOnSecondary,
    tertiaryContainer = spec.darkSecondaryContainer,
    onTertiaryContainer = spec.darkOnSecondaryContainer,
    background = FintechDarkBackground,
    onBackground = SnowOnDark,
    surface = FintechDarkSurface,
    onSurface = SnowOnDark,
    surfaceVariant = FintechDarkSurfaceVariant,
    onSurfaceVariant = MutedGrayOnDark,
    surfaceContainerLowest = FintechDarkBackground,
    surfaceContainerLow = FintechDarkSurfaceLow,
    surfaceContainer = FintechDarkSurfaceContainer,
    surfaceContainerHigh = FintechDarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = FintechDarkBackground,
    errorContainer = ErrorContainerDark
)

private fun buildAmoledDarkColorScheme(spec: AccentColorSpec): ColorScheme = darkColorScheme(
    primary = spec.darkPrimary,
    onPrimary = spec.darkOnPrimary,
    primaryContainer = spec.darkPrimaryContainer,
    onPrimaryContainer = spec.darkOnPrimaryContainer,
    secondary = spec.darkSecondary,
    onSecondary = spec.darkOnSecondary,
    secondaryContainer = spec.darkSecondaryContainer,
    onSecondaryContainer = spec.darkOnSecondaryContainer,
    tertiary = spec.darkSecondary,
    onTertiary = spec.darkOnSecondary,
    tertiaryContainer = spec.darkSecondaryContainer,
    onTertiaryContainer = spec.darkOnSecondaryContainer,
    background = AmoledPureBlack,
    onBackground = SnowOnAmoled,
    surface = AmoledSurface,
    onSurface = SnowOnAmoled,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = MutedGrayOnAmoled,
    surfaceContainerLowest = AmoledPureBlack,
    surfaceContainerLow = AmoledSurfaceLow,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceHigh,
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
    error = ErrorRedDark,
    onError = AmoledPureBlack,
    errorContainer = ErrorContainerDark
)

// Mockup Glass Bento corner geometry:
// 8dp micro tags -> 16dp pill inputs -> 20dp nested bento tiles -> 26dp frosted glass cards -> 28dp sheets
val NerkhYarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NerkhYarTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentColor: AccentColor = AccentColor.OBSIDIAN_BLACK,
    content: @Composable () -> Unit
) {
    val spec = accentColor.toSpec()
    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> buildLightColorScheme(spec)
        ThemeMode.DARK -> buildDarkColorScheme(spec)
        ThemeMode.AMOLED_DARK -> buildAmoledDarkColorScheme(spec)
    }
    val isDark = themeMode != ThemeMode.LIGHT
    val isAmoled = themeMode == ThemeMode.AMOLED_DARK

    val solidBanner = when (themeMode) {
        ThemeMode.LIGHT -> spec.lightBannerBg
        ThemeMode.DARK -> spec.darkBannerBg
        ThemeMode.AMOLED_DARK -> spec.amoledBannerBg
    }
    val shade1 = if (isDark) spec.darkPrimary else spec.lightPrimary
    val shade2 = if (isDark) spec.darkSecondary else spec.lightSecondary

    val heroColors = HeroGradientColors(
        start = solidBanner,
        mid = solidBanner,
        end = solidBanner,
        shade1 = shade1,
        shade2 = shade2,
        chartAccent = shade1,
        mintBadgeBg = if (isDark) spec.darkPrimaryContainer else spec.lightPrimaryContainer,
        mintBadgeInk = if (isDark) spec.darkOnPrimaryContainer else spec.lightOnPrimaryContainer,
        shade2BadgeBg = if (isDark) spec.darkSecondaryContainer else spec.lightSecondaryContainer,
        shade2BadgeInk = if (isDark) spec.darkOnSecondaryContainer else spec.lightOnSecondaryContainer,
        coralBadgeBg = if (isDark) ErrorContainerDark else ErrorContainerLight,
        coralBadgeInk = if (isDark) ErrorRedDark else ErrorCrimson,
        tooltipBg = if (isDark) spec.tooltipDarkBg else spec.tooltipLightBg,
        tooltipInk = if (isDark) spec.tooltipDarkInk else if (accentColor == AccentColor.OBSIDIAN_BLACK) SlateInk else Color.White,
        peachTileStart = if (isAmoled) Color(0xFF281D18) else if (isDark) Color(0xFF33241D) else MockupPeachLight,
        peachTileEnd = if (isAmoled) Color(0xFF141112) else if (isDark) Color(0xFF1E1B24) else MockupPeachSoft,
        peachBar = if (isDark) Color(0xFFE7A984) else MockupPeachBar,
        periwinkleBar = if (isDark) Color(0xFF7B90DC) else MockupPeriwinkleBar,
        cobaltPill = if (isDark) Color(0xFF5476FF) else MockupCobaltPill,
        growthMintBg = if (isDark) Color(0xFF113525) else MockupMintPillBg,
        growthMintInk = if (isDark) Color(0xFF4ADE96) else MockupMintPillInk,
        dockPeachCircle = if (isDark) Color(0xFF4A3327) else MockupDockPeachCircle,
        glassBorder = when {
            isAmoled -> Color.White.copy(alpha = 0.14f)
            isDark -> Color.White.copy(alpha = 0.12f)
            else -> Color.White.copy(alpha = 0.90f)
        },
        sheetScrim = if (isAmoled) Color.Black.copy(alpha = 0.72f) else MockupScrimColor.copy(alpha = if (isDark) 0.58f else 0.36f),
        cardAmbientShadow = if (isDark) Color.Black.copy(alpha = 0.36f) else Color(0xFF1F2A44).copy(alpha = 0.08f),
        isDark = isDark,
        isAmoled = isAmoled
    )

    CompositionLocalProvider(LocalHeroGradientColors provides heroColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = NerkhYarShapes,
            content = content
        )
    }
}
