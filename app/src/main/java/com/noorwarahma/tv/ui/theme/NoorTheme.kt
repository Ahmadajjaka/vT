package com.noorwarahma.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.domain.model.AppLanguage

object NoorColors {
    val MidnightNavy = Color(0xFF071526)
    val DeepNavy = Color(0xFF0B1C30)
    val RoyalBlue = Color(0xFF173957)
    val ElevatedNavy = Color(0xFF102740)
    val NightPaper = Color(0xFF040B14)
    val AntiqueGold = Color(0xFFD8B56D)
    val SoftGold = Color(0xFFE9D39D)
    val Ivory = Color(0xFFF6F0E4)
    val MutedText = Color(0xFFB8C4D2)
    val HairlineBorder = Color(0x33D8B56D)
    val SubtleHairline = Color(0x26B8C4D2)
    val EmeraldVerified = Color(0xFF5FB88A)
    val WarmAlert = Color(0xFFE49D62)
}

object TvSpacing {
    val SafeAreaHorizontal = 44.dp
    val SafeAreaVertical = 24.dp
    val CardRadius = RoundedCornerShape(16.dp)
    val ButtonRadius = RoundedCornerShape(12.dp)
    val FocusBorderWidth = 3.dp
}

private val NoorDarkColorScheme = darkColorScheme(
    primary = NoorColors.AntiqueGold,
    onPrimary = NoorColors.MidnightNavy,
    secondary = NoorColors.SoftGold,
    onSecondary = NoorColors.MidnightNavy,
    tertiary = NoorColors.RoyalBlue,
    background = NoorColors.MidnightNavy,
    onBackground = NoorColors.Ivory,
    surface = NoorColors.DeepNavy,
    onSurface = NoorColors.Ivory,
    surfaceVariant = NoorColors.RoyalBlue,
    onSurfaceVariant = NoorColors.MutedText,
    outline = NoorColors.HairlineBorder
)

val NoorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 50.sp,
        color = NoorColors.Ivory,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        color = NoorColors.Ivory
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = NoorColors.Ivory
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = NoorColors.Ivory
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 25.sp,
        color = NoorColors.Ivory
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        color = NoorColors.Ivory
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = NoorColors.MutedText
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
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
            colorScheme = NoorDarkColorScheme,
            typography = NoorTypography,
            content = content
        )
    }
}
