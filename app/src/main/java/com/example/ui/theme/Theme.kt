package com.example.ui.theme

import androidx.compose.material3.MaterialTheme as MobileMaterialTheme
import androidx.compose.material3.Typography as MobileTypography
import androidx.compose.material3.darkColorScheme as mobileDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import com.example.R

val LocalIsTvMode = staticCompositionLocalOf { true }

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.Bold)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

object OeBoxPalette {
    val ObsidianBg = Color(0xFF0A0E17)
    val SurfaceDark = Color(0xFF121826)
    val SurfaceVariantDark = Color(0xFF1C2538)
    val SurfaceElevated = Color(0xFF232E45)
    val CyanPrimary = Color(0xFF38BDF8)
    val CyanContainer = Color(0xFF0C4A6E)
    val VioletSecondary = Color(0xFFA78BFA)
    val VioletContainer = Color(0xFF3B2873)
    val EmeraldTertiary = Color(0xFF34D399)
    val ErrorCoral = Color(0xFFF87171)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val BorderSubtle = Color(0xFF2A364F)
}

private val OeBoxTvColorScheme = darkColorScheme(
    primary = OeBoxPalette.CyanPrimary,
    onPrimary = Color(0xFF041B29),
    primaryContainer = OeBoxPalette.CyanContainer,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = OeBoxPalette.VioletSecondary,
    onSecondary = Color(0xFF1E1042),
    secondaryContainer = OeBoxPalette.VioletContainer,
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = OeBoxPalette.EmeraldTertiary,
    onTertiary = Color(0xFF052E1E),
    background = OeBoxPalette.ObsidianBg,
    onBackground = OeBoxPalette.TextPrimary,
    surface = OeBoxPalette.SurfaceDark,
    onSurface = OeBoxPalette.TextPrimary,
    surfaceVariant = OeBoxPalette.SurfaceVariantDark,
    onSurfaceVariant = OeBoxPalette.TextSecondary,
    error = OeBoxPalette.ErrorCoral,
    onError = Color(0xFF3B0A0A),
    border = OeBoxPalette.BorderSubtle
)

private val OeBoxMobileColorScheme = mobileDarkColorScheme(
    primary = OeBoxPalette.CyanPrimary,
    onPrimary = Color(0xFF041B29),
    primaryContainer = OeBoxPalette.CyanContainer,
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = OeBoxPalette.VioletSecondary,
    onSecondary = Color(0xFF1E1042),
    secondaryContainer = OeBoxPalette.VioletContainer,
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = OeBoxPalette.EmeraldTertiary,
    onTertiary = Color(0xFF052E1E),
    background = OeBoxPalette.ObsidianBg,
    onBackground = OeBoxPalette.TextPrimary,
    surface = OeBoxPalette.SurfaceDark,
    onSurface = OeBoxPalette.TextPrimary,
    surfaceVariant = OeBoxPalette.SurfaceVariantDark,
    onSurfaceVariant = OeBoxPalette.TextSecondary,
    error = OeBoxPalette.ErrorCoral,
    onError = Color(0xFF3B0A0A),
    outline = OeBoxPalette.BorderSubtle
)

private val OeBoxTvTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val OeBoxMobileTypography = MobileTypography(
    displayLarge = OeBoxTvTypography.displayLarge,
    headlineLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp
    ),
    titleLarge = OeBoxTvTypography.titleLarge,
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = OeBoxTvTypography.bodyLarge,
    bodyMedium = OeBoxTvTypography.bodyMedium,
    labelLarge = OeBoxTvTypography.labelLarge,
    labelMedium = OeBoxTvTypography.labelMedium
)

@Composable
fun OeBoxTvTheme(
    isArabic: Boolean = true,
    isTv: Boolean = true,
    content: @Composable () -> Unit
) {
    val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalIsTvMode provides isTv
    ) {
        MobileMaterialTheme(
            colorScheme = OeBoxMobileColorScheme,
            typography = OeBoxMobileTypography
        ) {
            MaterialTheme(
                colorScheme = OeBoxTvColorScheme,
                typography = OeBoxTvTypography,
                content = content
            )
        }
    }
}
