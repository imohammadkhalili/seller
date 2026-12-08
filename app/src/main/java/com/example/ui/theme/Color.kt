package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.AccentColor

/**
 * Frosted Bento Glassmorphic Design Tokens calibrated to the uploaded UI reference:
 * - Cool icy alabaster-blue canvas (#EFF3FA Light / #0F1218 Dark / #000000 AMOLED)
 * - Diffused atmospheric peach & periwinkle ambient halos behind frosted white glass cards
 * - Warm peach blush featured KPI tile (#FCE1CE), periwinkle chart bars (#A9B8EC),
 *   cobalt delta pill (#3E63FF), mint growth pill (#DCF6E8 / #129E55), and obsidian active pills (#121316)
 */
data class AccentColorSpec(
    val swatchColor: Color,
    val swatchBorder: Color = Color.Transparent,
    // Light theme tokens
    val lightPrimary: Color,
    val lightOnPrimary: Color = Color.White,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightOnSecondary: Color = Color.White,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    // Dark & Pure Black theme tokens
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    // Hero banner surface & ink
    val lightBannerBg: Color,
    val darkBannerBg: Color,
    val amoledBannerBg: Color,
    // Chart tooltip pill surface & ink
    val tooltipLightBg: Color,
    val tooltipDarkBg: Color,
    val tooltipDarkInk: Color = Color.White
) {
    val heroStart: Color get() = swatchColor
    val heroMid: Color get() = swatchColor
    val heroEnd: Color get() = swatchColor
}

// --- 1. Mockup Icy Alabaster Glass Light Surfaces ---
val FintechLightBackground = Color(0xFFEFF3FA)
val FintechLightSurface = Color(0xFFFFFFFF)
val FintechLightSurfaceLow = Color(0xFFF6F8FC)
val FintechLightSurfaceContainer = Color(0xFFEAEEF6)
val FintechLightSurfaceHigh = Color(0xFFE1E6F0)
val FintechLightSurfaceVariant = Color(0xFFF2F5FB)

val SlateInk = Color(0xFF121316)
val MutedSlateInk = Color(0xFF6B7280)
val CoolOutline = Color(0xFFD3DBE8)
val HairlineGray = Color(0xFFE4E9F2)
val MockupScrimColor = Color(0xFF0F131C)

// Signature Mockup Atmospheric & Semantic Tokens
val MockupPeachLight = Color(0xFFFAD8C2)
val MockupPeachSoft = Color(0xFFFEF3EC)
val MockupPeachBar = Color(0xFFF7CBB0)
val MockupPeriwinkleBar = Color(0xFFA9B8EC)
val MockupPeriwinkleSoft = Color(0xFFD8E2FB)
val MockupCobaltPill = Color(0xFF3F65FF)
val MockupMintPillBg = Color(0xFFDCF6E8)
val MockupMintPillInk = Color(0xFF129E5B)
val MockupDockPeachCircle = Color(0xFFFADAC5)
val MockupPastelYellow = Color(0xFFFCE9AE)
val MockupPastelPink = Color(0xFFF6D6EE)
val MockupPastelApricot = Color(0xFFFCE0BF)

// Semantic Critical Alert Tokens (gateway fees, overdue debt, low-stock & delete)
val ErrorCrimson = Color(0xFFD93848)
val ErrorContainerLight = Color(0xFFFDE8EB)
val ErrorRedDark = Color(0xFFF87171)
val ErrorContainerDark = Color(0xFF3F1518)

// --- 2. Frosted Slate Dark Neutral Surfaces ---
val FintechDarkBackground = Color(0xFF0F1218)
val FintechDarkSurface = Color(0xFF1A1F29)
val FintechDarkSurfaceLow = Color(0xFF151922)
val FintechDarkSurfaceContainer = Color(0xFF232936)
val FintechDarkSurfaceHigh = Color(0xFF2D3445)
val FintechDarkSurfaceVariant = Color(0xFF1E2430)

val SnowOnDark = Color(0xFFF9FAFC)
val MutedGrayOnDark = Color(0xFFA3ACC0)
val DarkOutline = Color(0xFF434C61)
val DarkOutlineVariant = Color(0xFF2C3344)

// --- 3. Pure Black (True AMOLED #000000 Canvas) ---
val AmoledPureBlack = Color(0xFF000000)
val AmoledSurface = Color(0xFF0C0E12)
val AmoledSurfaceLow = Color(0xFF08090C)
val AmoledSurfaceContainer = Color(0xFF15181F)
val AmoledSurfaceHigh = Color(0xFF1E222B)
val AmoledSurfaceVariant = Color(0xFF111319)

val SnowOnAmoled = Color(0xFFFAFAFC)
val MutedGrayOnAmoled = Color(0xFF9EA3B0)
val AmoledOutline = Color(0xFF2E3340)
val AmoledOutlineVariant = Color(0xFF20242E)

fun AccentColor.toSpec(): AccentColorSpec = when (this) {
    // 1. Default Monochrome Obsidian Black (exact mockup dark pills & circular dock active button)
    AccentColor.OBSIDIAN_BLACK -> AccentColorSpec(
        swatchColor = Color(0xFF121316),
        swatchBorder = Color(0xFF3D424F),
        lightPrimary = Color(0xFF121316),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFEAF0FA),
        lightOnPrimaryContainer = Color(0xFF121316),
        lightSecondary = Color(0xFF3F65FF),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFFCE8DA),
        lightOnSecondaryContainer = Color(0xFF6B3A1E),
        darkPrimary = Color(0xFFF6F8FC),
        darkOnPrimary = Color(0xFF121316),
        darkPrimaryContainer = Color(0xFF282E3B),
        darkOnPrimaryContainer = Color(0xFFFFFFFF),
        darkSecondary = Color(0xFF7B96FF),
        darkOnSecondary = Color(0xFF0B1433),
        darkSecondaryContainer = Color(0xFF36251D),
        darkOnSecondaryContainer = Color(0xFFFAD8C2),
        lightBannerBg = Color(0xFF14171F),
        darkBannerBg = Color(0xFF1F2430),
        amoledBannerBg = Color(0xFF12151C),
        tooltipLightBg = Color(0xFFFAD9C4),
        tooltipDarkBg = Color(0xFF2B3242),
        tooltipDarkInk = Color(0xFFFFFFFF)
    )

    // 2. Pure White (crisp white in Dark/AMOLED; refined slate-ink in Light)
    AccentColor.PURE_WHITE -> AccentColorSpec(
        swatchColor = Color(0xFFFFFFFF),
        swatchBorder = Color(0xFFD3DBE8),
        lightPrimary = Color(0xFF232732),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFEEF2F8),
        lightOnPrimaryContainer = Color(0xFF181B22),
        lightSecondary = Color(0xFF5D6B82),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF5F7FB),
        lightOnSecondaryContainer = Color(0xFF353D4D),
        darkPrimary = Color(0xFFFFFFFF),
        darkOnPrimary = Color(0xFF0A0A0C),
        darkPrimaryContainer = Color(0xFF282C36),
        darkOnPrimaryContainer = Color(0xFFFFFFFF),
        darkSecondary = Color(0xFFD6DCE8),
        darkOnSecondary = Color(0xFF0A0A0C),
        darkSecondaryContainer = Color(0xFF1E222B),
        darkOnSecondaryContainer = Color(0xFFF5F7FC),
        lightBannerBg = Color(0xFF232732),
        darkBannerBg = Color(0xFF222632),
        amoledBannerBg = Color(0xFF14161D),
        tooltipLightBg = Color(0xFF232732),
        tooltipDarkBg = Color(0xFF323746),
        tooltipDarkInk = Color(0xFFFFFFFF)
    )

    // 3. Fluent 2 Communication Blue (#0F6CBD)
    AccentColor.ROYAL_BLUE -> AccentColorSpec(
        swatchColor = Color(0xFF0F6CBD),
        lightPrimary = Color(0xFF0F6CBD),
        lightPrimaryContainer = Color(0xFFEBF3FC),
        lightOnPrimaryContainer = Color(0xFF0C3B5E),
        lightSecondary = Color(0xFF2886DE),
        lightSecondaryContainer = Color(0xFFF3F8FE),
        lightOnSecondaryContainer = Color(0xFF115EA3),
        darkPrimary = Color(0xFF479EF5),
        darkOnPrimary = Color(0xFF062540),
        darkPrimaryContainer = Color(0xFF143554),
        darkOnPrimaryContainer = Color(0xFFD9ECFF),
        darkSecondary = Color(0xFF77B7F7),
        darkOnSecondary = Color(0xFF082D4F),
        darkSecondaryContainer = Color(0xFF194266),
        darkOnSecondaryContainer = Color(0xFFEBF3FC),
        lightBannerBg = Color(0xFF0F6CBD),
        darkBannerBg = Color(0xFF143554),
        amoledBannerBg = Color(0xFF0D2338),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF1B456B)
    )

    // 4. Fluent Emerald / Forest Teal (#0E7A5F)
    AccentColor.EMERALD -> AccentColorSpec(
        swatchColor = Color(0xFF107C5A),
        lightPrimary = Color(0xFF107C5A),
        lightPrimaryContainer = Color(0xFFE8F6F1),
        lightOnPrimaryContainer = Color(0xFF084230),
        lightSecondary = Color(0xFF269B75),
        lightSecondaryContainer = Color(0xFFF2FAF7),
        lightOnSecondaryContainer = Color(0xFF0C5C42),
        darkPrimary = Color(0xFF3DD19C),
        darkOnPrimary = Color(0xFF043022),
        darkPrimaryContainer = Color(0xFF0E3B2C),
        darkOnPrimaryContainer = Color(0xFFD4F8EB),
        darkSecondary = Color(0xFF6FE3B9),
        darkOnSecondary = Color(0xFF053828),
        darkSecondaryContainer = Color(0xFF134A38),
        darkOnSecondaryContainer = Color(0xFFE6FCF3),
        lightBannerBg = Color(0xFF0E7051),
        darkBannerBg = Color(0xFF0E3B2C),
        amoledBannerBg = Color(0xFF08241B),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF134D3A)
    )

    // 5. Fluent Cyan / Turquoise (#038387)
    AccentColor.TURQUOISE -> AccentColorSpec(
        swatchColor = Color(0xFF038387),
        lightPrimary = Color(0xFF038387),
        lightPrimaryContainer = Color(0xFFE6F6F7),
        lightOnPrimaryContainer = Color(0xFF034042),
        lightSecondary = Color(0xFF269FA3),
        lightSecondaryContainer = Color(0xFFF2FAFB),
        lightOnSecondaryContainer = Color(0xFF06595C),
        darkPrimary = Color(0xFF3CC7CC),
        darkOnPrimary = Color(0xFF022E30),
        darkPrimaryContainer = Color(0xFF0B383B),
        darkOnPrimaryContainer = Color(0xFFD2F7F8),
        darkSecondary = Color(0xFF70DBDF),
        darkOnSecondary = Color(0xFF04383A),
        darkSecondaryContainer = Color(0xFF11474B),
        darkOnSecondaryContainer = Color(0xFFE3FCFD),
        lightBannerBg = Color(0xFF037578),
        darkBannerBg = Color(0xFF0B383B),
        amoledBannerBg = Color(0xFF062325),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF114C50)
    )

    // 6. Fluent Violet / Plum (#7160E8)
    AccentColor.VIOLET -> AccentColorSpec(
        swatchColor = Color(0xFF7160E8),
        lightPrimary = Color(0xFF7160E8),
        lightPrimaryContainer = Color(0xFFF1EFFE),
        lightOnPrimaryContainer = Color(0xFF332785),
        lightSecondary = Color(0xFF8C7EF0),
        lightSecondaryContainer = Color(0xFFF8F6FF),
        lightOnSecondaryContainer = Color(0xFF4737B0),
        darkPrimary = Color(0xFFA094F7),
        darkOnPrimary = Color(0xFF211863),
        darkPrimaryContainer = Color(0xFF2A2161),
        darkOnPrimaryContainer = Color(0xFFEAE6FE),
        darkSecondary = Color(0xFFBDB4FA),
        darkOnSecondary = Color(0xFF2A1F75),
        darkSecondaryContainer = Color(0xFF362B7A),
        darkOnSecondaryContainer = Color(0xFFF4F2FF),
        lightBannerBg = Color(0xFF6251D9),
        darkBannerBg = Color(0xFF2A2161),
        amoledBannerBg = Color(0xFF1A143D),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF392D80)
    )

    // 7. Fluent Rose / Berry (#C4314B)
    AccentColor.ROSE -> AccentColorSpec(
        swatchColor = Color(0xFFC4314B),
        lightPrimary = Color(0xFFC4314B),
        lightPrimaryContainer = Color(0xFFFCECEF),
        lightOnPrimaryContainer = Color(0xFF5E1220),
        lightSecondary = Color(0xFFD9556C),
        lightSecondaryContainer = Color(0xFFFEF5F6),
        lightOnSecondaryContainer = Color(0xFF821C2E),
        darkPrimary = Color(0xFFF26D85),
        darkOnPrimary = Color(0xFF4A0A16),
        darkPrimaryContainer = Color(0xFF4F1722),
        darkOnPrimaryContainer = Color(0xFFFFE5EA),
        darkSecondary = Color(0xFFF794A6),
        darkOnSecondary = Color(0xFF540E1B),
        darkSecondaryContainer = Color(0xFF631F2C),
        darkOnSecondaryContainer = Color(0xFFFFF2F4),
        lightBannerBg = Color(0xFFB32840),
        darkBannerBg = Color(0xFF4F1722),
        amoledBannerBg = Color(0xFF300D14),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF691E2D)
    )

    // 8. Fluent Coral / Terracotta (#CA5010)
    AccentColor.CORAL -> AccentColorSpec(
        swatchColor = Color(0xFFCA5010),
        lightPrimary = Color(0xFFCA5010),
        lightPrimaryContainer = Color(0xFFFDF0E8),
        lightOnPrimaryContainer = Color(0xFF5C2105),
        lightSecondary = Color(0xFFDE7137),
        lightSecondaryContainer = Color(0xFFFFF8F3),
        lightOnSecondaryContainer = Color(0xFF7D2E08),
        darkPrimary = Color(0xFFF58B51),
        darkOnPrimary = Color(0xFF451903),
        darkPrimaryContainer = Color(0xFF4F230B),
        darkOnPrimaryContainer = Color(0xFFFFECDF),
        darkSecondary = Color(0xFFF9AB80),
        darkOnSecondary = Color(0xFF4D1D05),
        darkSecondaryContainer = Color(0xFF632D10),
        darkOnSecondaryContainer = Color(0xFFFFF6F0),
        lightBannerBg = Color(0xFFB8470C),
        darkBannerBg = Color(0xFF4F230B),
        amoledBannerBg = Color(0xFF301406),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF692E10)
    )

    // 9. Fluent Amber / Marigold (#C87D0A)
    AccentColor.AMBER -> AccentColorSpec(
        swatchColor = Color(0xFFC87D0A),
        lightPrimary = Color(0xFFC87D0A),
        lightPrimaryContainer = Color(0xFFFDF5E6),
        lightOnPrimaryContainer = Color(0xFF4D2E02),
        lightSecondary = Color(0xFFDE9A33),
        lightSecondaryContainer = Color(0xFFFFFAF0),
        lightOnSecondaryContainer = Color(0xFF704404),
        darkPrimary = Color(0xFFF7B948),
        darkOnPrimary = Color(0xFF382200),
        darkPrimaryContainer = Color(0xFF4A3108),
        darkOnPrimaryContainer = Color(0xFFFEF2D6),
        darkSecondary = Color(0xFFFACC78),
        darkOnSecondary = Color(0xFF402802),
        darkSecondaryContainer = Color(0xFF5E3F0C),
        darkOnSecondaryContainer = Color(0xFFFFFAEC),
        lightBannerBg = Color(0xFFB36E07),
        darkBannerBg = Color(0xFF4A3108),
        amoledBannerBg = Color(0xFF2B1D04),
        tooltipLightBg = Color(0xFF242424),
        tooltipDarkBg = Color(0xFF63420C)
    )
}
