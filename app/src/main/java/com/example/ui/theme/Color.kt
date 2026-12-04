package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// Healthy Home Healthcare — Official Brand Color Palette
// Derived strictly from the official company logo:
//   Royal Blue   #0876C9
//   Magenta Pink #E60073
//   Logo Red     #E92318
// ============================================================================

// Brand Core — Light Mode
val BrandRoyalBlue = Color(0xFF0876C9)
val BrandRoyalBlueDeep = Color(0xFF055494)
val BrandOnPrimary = Color(0xFFFFFFFF)
val BrandPrimaryContainerLight = Color(0xFFDCEEFF)
val BrandOnPrimaryContainerLight = Color(0xFF032A4B)

val BrandMagentaPink = Color(0xFFE60073)
val BrandOnSecondary = Color(0xFFFFFFFF)
val BrandSecondaryContainerLight = Color(0xFFFFD9EA)
val BrandOnSecondaryContainerLight = Color(0xFF4A0025)

val BrandTertiaryLight = Color(0xFF1E4E79)
val BrandOnTertiary = Color(0xFFFFFFFF)
val BrandTertiaryContainerLight = Color(0xFFDCEBF8)
val BrandOnTertiaryContainerLight = Color(0xFF0A2742)

val BrandLogoRed = Color(0xFFE92318)
val BrandOnError = Color(0xFFFFFFFF)
val BrandErrorContainerLight = Color(0xFFFFE1DF)
val BrandOnErrorContainerLight = Color(0xFF5A0904)

// Supporting Neutral Surfaces & Text — Light Mode
val BrandLightBackground = Color(0xFFF5F8FC)
val BrandLightSurface = Color(0xFFFFFFFF)
val BrandLightSurfaceContainer = Color(0xFFEDF3FA)
val BrandLightSurfaceVariant = Color(0xFFE2ECF6)
val BrandLightTextPrimary = Color(0xFF172B43)
val BrandLightTextSecondary = Color(0xFF718096)
val BrandLightOutline = Color(0xFF8FA3BA)
val BrandLightOutlineVariant = Color(0xFFD2DFED)

// Brand Core — Dark Mode (WCAG-accessible lifted accents on deep navy surfaces)
val BrandRoyalBlueDark = Color(0xFF4DA6F0)
val BrandOnPrimaryDark = Color(0xFF04223B)
val BrandPrimaryContainerDark = Color(0xFF0B3F6E)
val BrandOnPrimaryContainerDark = Color(0xFFDCEEFF)

val BrandMagentaPinkDark = Color(0xFFFF5CA8)
val BrandOnSecondaryDark = Color(0xFF4A0025)
val BrandSecondaryContainerDark = Color(0xFF6B0036)
val BrandOnSecondaryContainerDark = Color(0xFFFFD9EA)

val BrandTertiaryDark = Color(0xFF8CC4F5)
val BrandOnTertiaryDark = Color(0xFF082640)
val BrandTertiaryContainerDark = Color(0xFF183D5E)
val BrandOnTertiaryContainerDark = Color(0xFFDCEBF8)

val BrandLogoRedDark = Color(0xFFFF6B63)
val BrandOnErrorDark = Color(0xFF4F0703)
val BrandErrorContainerDark = Color(0xFF69120D)
val BrandOnErrorContainerDark = Color(0xFFFFE1DF)

// Supporting Neutral Surfaces & Text — Dark Mode
val BrandDarkBackground = Color(0xFF101722)
val BrandDarkSurface = Color(0xFF1C2938)
val BrandDarkSurfaceContainer = Color(0xFF233244)
val BrandDarkSurfaceVariant = Color(0xFF2A3B4F)
val BrandDarkTextPrimary = Color(0xFFF4F7FC)
val BrandDarkTextSecondary = Color(0xFFAAB8C8)
val BrandDarkOutline = Color(0xFF566B82)
val BrandDarkBorder = Color(0xFF344457)

// Semantic Healthcare Status Colors (Light Mode defaults kept for compatibility)
val StatusVerifiedBg = Color(0xFFDCFCE7)
val StatusVerifiedFg = Color(0xFF166534)
val StatusPendingBg = Color(0xFFFEF3C7)
val StatusPendingFg = Color(0xFF92400E)
val StatusReviewBg = Color(0xFFDCEEFF)
val StatusReviewFg = Color(0xFF055494)
val StatusRejectedBg = Color(0xFFFFE1DF)
val StatusRejectedFg = Color(0xFFB3160E)
val StatusActiveBg = Color(0xFFFFE0EF)
val StatusActiveFg = Color(0xFFA80054)

// Dark Mode Semantic Healthcare Status Colors
val StatusVerifiedBgDark = Color(0xFF113826)
val StatusVerifiedFgDark = Color(0xFF6EE7B7)
val StatusPendingBgDark = Color(0xFF3F2A0B)
val StatusPendingFgDark = Color(0xFFFCD34D)
val StatusReviewBgDark = Color(0xFF0F3459)
val StatusReviewFgDark = Color(0xFF7CC4FA)
val StatusRejectedBgDark = Color(0xFF4E120F)
val StatusRejectedFgDark = Color(0xFFFF8A84)
val StatusActiveBgDark = Color(0xFF4D0D2E)
val StatusActiveFgDark = Color(0xFFFF8BC2)

// Hero & Accent Overlays
val HeroNavyDarkOverlay = Color(0xE6053563)
val HeroRoyalBlueMidOverlay = Color(0xB8085B9E)
val HeroDeepRoyalEndOverlay = Color(0x66042240)
val HeroFallbackEndMagenta = Color(0x7A9E0050)
val AuthHeroTopOverlay = Color(0xCC04284B)
val AuthHeroMidOverlay = Color(0xE0085FA3)
val AuthHeroBottomOverlay = Color(0xF2063663)
val HeroTaglineSoftPink = Color(0xFFFFD6EA)
val HeroProgressHighlight = Color(0xFFFF70B8)

val BrandWarningLight = Color(0xFFB45309)
val BrandWarningDark = Color(0xFFFBBF24)
val BrandStarAmberLight = Color(0xFFF59E0B)
val BrandStarAmberDark = Color(0xFFFBBF24)

@Immutable
data class HealthyHomeExtendedColors(
    val statusVerifiedBg: Color,
    val statusVerifiedFg: Color,
    val statusPendingBg: Color,
    val statusPendingFg: Color,
    val statusReviewBg: Color,
    val statusReviewFg: Color,
    val statusRejectedBg: Color,
    val statusRejectedFg: Color,
    val statusActiveBg: Color,
    val statusActiveFg: Color,
    val heroWallpaperOverlay: List<Color>,
    val heroFallbackOverlay: List<Color>,
    val authHeroOverlay: List<Color>,
    val heroTaglineAccent: Color,
    val heroProgressAccent: Color,
    val warningAccent: Color,
    val starAmber: Color,
    val brandMagenta: Color,
    val brandLogoRed: Color
)

val LightExtendedColors = HealthyHomeExtendedColors(
    statusVerifiedBg = StatusVerifiedBg,
    statusVerifiedFg = StatusVerifiedFg,
    statusPendingBg = StatusPendingBg,
    statusPendingFg = StatusPendingFg,
    statusReviewBg = StatusReviewBg,
    statusReviewFg = StatusReviewFg,
    statusRejectedBg = StatusRejectedBg,
    statusRejectedFg = StatusRejectedFg,
    statusActiveBg = StatusActiveBg,
    statusActiveFg = StatusActiveFg,
    heroWallpaperOverlay = listOf(HeroNavyDarkOverlay, HeroRoyalBlueMidOverlay, HeroDeepRoyalEndOverlay),
    heroFallbackOverlay = listOf(HeroNavyDarkOverlay, Color(0xCC0876C9), HeroFallbackEndMagenta),
    authHeroOverlay = listOf(AuthHeroTopOverlay, AuthHeroMidOverlay, AuthHeroBottomOverlay),
    heroTaglineAccent = HeroTaglineSoftPink,
    heroProgressAccent = HeroProgressHighlight,
    warningAccent = BrandWarningLight,
    starAmber = BrandStarAmberLight,
    brandMagenta = BrandMagentaPink,
    brandLogoRed = BrandLogoRed
)

val DarkExtendedColors = HealthyHomeExtendedColors(
    statusVerifiedBg = StatusVerifiedBgDark,
    statusVerifiedFg = StatusVerifiedFgDark,
    statusPendingBg = StatusPendingBgDark,
    statusPendingFg = StatusPendingFgDark,
    statusReviewBg = StatusReviewBgDark,
    statusReviewFg = StatusReviewFgDark,
    statusRejectedBg = StatusRejectedBgDark,
    statusRejectedFg = StatusRejectedFgDark,
    statusActiveBg = StatusActiveBgDark,
    statusActiveFg = StatusActiveFgDark,
    heroWallpaperOverlay = listOf(Color(0xEC042342), Color(0xC207467A), Color(0x78031930)),
    heroFallbackOverlay = listOf(Color(0xF2042342), Color(0xD2075391), Color(0x887A003E)),
    authHeroOverlay = listOf(Color(0xD8041E38), Color(0xE6074A82), Color(0xF505284A)),
    heroTaglineAccent = HeroTaglineSoftPink,
    heroProgressAccent = HeroProgressHighlight,
    warningAccent = BrandWarningDark,
    starAmber = BrandStarAmberDark,
    brandMagenta = BrandMagentaPinkDark,
    brandLogoRed = BrandLogoRedDark
)
