package com.noorwarahma.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.R
import com.noorwarahma.tv.domain.model.AppLanguage

/**
 * Exact Deep Forest Emerald, Warm Olive-Gold, Antique Gold, and Archival Ivory palette
 * anchored to the 6-screen reference design.
 */
object NoorColors {
    // Primary Reference Emerald Surfaces
    val EmeraldCanvas = Color(0xFF051611)
    val DeepEmerald = Color(0xFF071E17)
    val SidebarSurface = Color(0xFF04130F)
    val CardEmerald = Color(0xFF0B271F)
    val ElevatedEmerald = Color(0xFF12362B)
    val ActiveOliveFill = Color(0xFF393E26)

    // Warm Bronze-Gold Gradients & Antique Gold Accents
    val BronzeGoldStart = Color(0xFF8E6C32)
    val BronzeGoldEnd = Color(0xFF443318)
    val AntiqueGold = Color(0xFFD4AF63)
    val SoftGold = Color(0xFFE9D39D)
    val MutedGold = Color(0xFFA28A55)

    // Archival Ivory Parchment (Adhkar card & optional Mushaf Ivory mode)
    val IvoryPaper = Color(0xFFEFE6D2)
    val IvoryPaperBorder = Color(0xFFCBB891)
    val IvoryParchmentInk = Color(0xFF1C1917)
    val MushafManuscriptBg = Color(0xFF061913)

    // Typography & Hairline Borders
    val Ivory = Color(0xFFF5F1E6)
    val MutedText = Color(0xFF93ACA0)
    val HairlineBorder = Color(0x45D4AF63)
    val SubtleHairline = Color(0x332B594A)
    val EmeraldVerified = Color(0xFF63C292)
    val WarmAlert = Color(0xFFE49D62)

    // Backward-compatible semantic aliases mapping cleanly to the Emerald-Gold tokens
    val MidnightNavy = EmeraldCanvas
    val DeepNavy = CardEmerald
    val RoyalBlue = ActiveOliveFill
    val ElevatedNavy = ElevatedEmerald
    val NightPaper = MushafManuscriptBg

    val BronzeHighlightBrush: Brush
        get() = Brush.horizontalGradient(listOf(BronzeGoldStart, BronzeGoldEnd))
}

/**
 * Strictly isolated Quranic font family used exclusively for Mushaf Quran verses,
 * Surah ornaments, and Basmalah (never for buttons, menus, or general UI).
 */
val KfgqpcUthmaniFontFamily: FontFamily by lazy {
    FontFamily(Font(R.font.kfgqpc_uthmanic_hafs, FontWeight.Normal))
}

object TvSpacing {
    val SidebarWidth = 186.dp
    val SafeAreaHorizontal = 26.dp
    val SafeAreaVertical = 20.dp
    val CardRadius = RoundedCornerShape(14.dp)
    val ButtonRadius = RoundedCornerShape(10.dp)
    val PillRadius = RoundedCornerShape(24.dp)
    val FocusBorderWidth = 2.5.dp
}

private val NoorEmeraldColorScheme = darkColorScheme(
    primary = NoorColors.AntiqueGold,
    onPrimary = NoorColors.EmeraldCanvas,
    secondary = NoorColors.SoftGold,
    onSecondary = NoorColors.EmeraldCanvas,
    tertiary = NoorColors.ElevatedEmerald,
    background = NoorColors.EmeraldCanvas,
    onBackground = NoorColors.Ivory,
    surface = NoorColors.CardEmerald,
    onSurface = NoorColors.Ivory,
    surfaceVariant = NoorColors.ElevatedEmerald,
    onSurfaceVariant = NoorColors.MutedText,
    outline = NoorColors.SubtleHairline
)

val NoorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        color = NoorColors.Ivory,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        color = NoorColors.Ivory
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        color = NoorColors.Ivory
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        color = NoorColors.Ivory
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        color = NoorColors.Ivory
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        color = NoorColors.Ivory
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = NoorColors.MutedText
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = NoorColors.SoftGold
    )
)

@Composable
fun NoorWaRahmaTvTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val direction = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = NoorEmeraldColorScheme,
            typography = NoorTypography,
            content = content
        )
    }
}
