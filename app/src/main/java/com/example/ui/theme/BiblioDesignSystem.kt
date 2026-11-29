package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.BiblioDesignTheme

// Strictly Cyan, Grey, White, and Black palette tokens
val PureWhite = Color(0xFFFFFFFF)
val PureBlack = Color(0xFF000000)
val CyberVoid = Color(0xFF060A0D)
val CyberSurface = Color(0xFF0E151B)
val CyberSurfaceHigh = Color(0xFF16212A)
val CyberCyan = Color(0xFF00F0FF)
val CyberCyanDim = Color(0xFF00A8B8)
val CyberGrey = Color(0xFF8FA3B0)
val CyberInk = Color(0xFFF2F8FA)

val AeroCanvas = Color(0xFFEAF6F8)
val AeroSurface = Color(0xFFFFFFFF)
val AeroCyan = Color(0xFF00B4D8)
val AeroCyanLight = Color(0xFFB8F0F9)
val AeroInk = Color(0xFF0F1D24)
val AeroGrey = Color(0xFF5A6D77)

val MinimalCanvas = Color(0xFFFFFFFF)
val MinimalSurface = Color(0xFFF5F7F8)
val MinimalCyan = Color(0xFF008B99)
val MinimalCyanSoft = Color(0xFFDDF3F6)
val MinimalInk = Color(0xFF0B0E11)
val MinimalGrey = Color(0xFF5A656E)
val MinimalBorder = Color(0xFFD5DDE2)

val RetroCanvas = Color(0xFFCDD4D9)
val RetroSurface = Color(0xFFFFFFFF)
val RetroSurfaceAlt = Color(0xFFE4E9EC)
val RetroCyan = Color(0xFF00CFE0)
val RetroGrey = Color(0xFF3A4248)

val MaterialCanvas = Color(0xFFF4F7F9)
val MaterialSurface = Color(0xFFFFFFFF)
val MaterialSurfaceVariant = Color(0xFFE6EEF1)
val MaterialCyan = Color(0xFF007C8C)
val MaterialCyanContainer = Color(0xFFB2EBF2)
val MaterialOnCyanContainer = Color(0xFF00262B)
val MaterialInk = Color(0xFF10171A)
val MaterialGrey = Color(0xFF4C5C63)

// Local bundled Google Fonts (via font-util)
val OrbitronFamily = FontFamily(Font(R.font.orbitron, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val QuicksandFamily = FontFamily(Font(R.font.quicksand, FontWeight.Normal))
val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val SilkscreenFamily = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))
val IbmPlexMonoFamily = FontFamily(Font(R.font.ibm_plex_mono, FontWeight.Normal))

private fun buildTypography(
    displayFont: FontFamily,
    bodyFont: FontFamily,
    labelFont: FontFamily,
    titleScale: Float = 1f
): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = displayFont,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * titleScale).sp,
        lineHeight = (34f * titleScale).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = displayFont,
        fontWeight = FontWeight.Bold,
        fontSize = (22f * titleScale).sp,
        lineHeight = (28f * titleScale).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = displayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = (19f * titleScale).sp,
        lineHeight = (25f * titleScale).sp
    ),
    titleLarge = TextStyle(
        fontFamily = displayFont,
        fontWeight = FontWeight.Bold,
        fontSize = (18f * titleScale).sp,
        lineHeight = (24f * titleScale).sp
    ),
    titleMedium = TextStyle(
        fontFamily = displayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * titleScale).sp,
        lineHeight = (21f * titleScale).sp
    ),
    titleSmall = TextStyle(
        fontFamily = labelFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = bodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = labelFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = labelFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = labelFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp
    )
)

@Immutable
data class BiblioThemeSpec(
    val designTheme: BiblioDesignTheme,
    val colorScheme: ColorScheme,
    val typography: Typography,
    val shapes: Shapes,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val borderWidth: Dp,
    val borderColor: Color,
    val cyanAccent: Color,
    val subtleGridColor: Color,
    val isDarkCanvas: Boolean,
    val useCyberGrid: Boolean,
    val useGlassSheen: Boolean,
    val useHardShadow: Boolean,
    val useEditorialHairline: Boolean,
    val monoFont: FontFamily
)

fun themeSpecFor(theme: BiblioDesignTheme): BiblioThemeSpec = when (theme) {
    BiblioDesignTheme.CYBER -> BiblioThemeSpec(
        designTheme = theme,
        colorScheme = darkColorScheme(
            primary = CyberCyan,
            onPrimary = PureBlack,
            primaryContainer = Color(0xFF0A323B),
            onPrimaryContainer = CyberCyan,
            secondary = CyberGrey,
            onSecondary = PureBlack,
            secondaryContainer = Color(0xFF1A2630),
            onSecondaryContainer = CyberInk,
            tertiary = PureWhite,
            onTertiary = PureBlack,
            background = CyberVoid,
            onBackground = CyberInk,
            surface = CyberSurface,
            onSurface = CyberInk,
            surfaceVariant = CyberSurfaceHigh,
            onSurfaceVariant = CyberGrey,
            outline = Color(0xFF28434E),
            outlineVariant = Color(0xFF192933),
            error = Color(0xFFFF6B6B),
            onError = PureBlack
        ),
        typography = buildTypography(OrbitronFamily, SpaceGroteskFamily, JetBrainsMonoFamily, titleScale = 0.92f),
        shapes = Shapes(
            small = RoundedCornerShape(2.dp),
            medium = RoundedCornerShape(4.dp),
            large = RoundedCornerShape(6.dp)
        ),
        cardCornerRadius = 4.dp,
        buttonCornerRadius = 3.dp,
        borderWidth = 1.dp,
        borderColor = Color(0xFF00E5FF).copy(alpha = 0.45f),
        cyanAccent = CyberCyan,
        subtleGridColor = Color(0xFF00E5FF).copy(alpha = 0.08f),
        isDarkCanvas = true,
        useCyberGrid = true,
        useGlassSheen = false,
        useHardShadow = false,
        useEditorialHairline = false,
        monoFont = JetBrainsMonoFamily
    )

    BiblioDesignTheme.FRUTIGER_AERO -> BiblioThemeSpec(
        designTheme = theme,
        colorScheme = lightColorScheme(
            primary = AeroCyan,
            onPrimary = PureWhite,
            primaryContainer = AeroCyanLight,
            onPrimaryContainer = AeroInk,
            secondary = AeroGrey,
            onSecondary = PureWhite,
            secondaryContainer = Color(0xFFDDECF0),
            onSecondaryContainer = AeroInk,
            tertiary = Color(0xFF008FA8),
            onTertiary = PureWhite,
            background = AeroCanvas,
            onBackground = AeroInk,
            surface = AeroSurface,
            onSurface = AeroInk,
            surfaceVariant = Color(0xFFDFF1F5),
            onSurfaceVariant = AeroGrey,
            outline = Color(0xFF9EDAE6),
            outlineVariant = Color(0xFFC9E7EE),
            error = Color(0xFFB3261E),
            onError = PureWhite
        ),
        typography = buildTypography(QuicksandFamily, PlusJakartaSansFamily, QuicksandFamily, titleScale = 1.02f),
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(26.dp)
        ),
        cardCornerRadius = 20.dp,
        buttonCornerRadius = 999.dp,
        borderWidth = 1.2.dp,
        borderColor = Color(0xFF7FDDF0).copy(alpha = 0.7f),
        cyanAccent = AeroCyan,
        subtleGridColor = Color(0xFF00C8E8).copy(alpha = 0.14f),
        isDarkCanvas = false,
        useCyberGrid = false,
        useGlassSheen = true,
        useHardShadow = false,
        useEditorialHairline = false,
        monoFont = PlusJakartaSansFamily
    )

    BiblioDesignTheme.MINIMALIST -> BiblioThemeSpec(
        designTheme = theme,
        colorScheme = lightColorScheme(
            primary = MinimalCyan,
            onPrimary = PureWhite,
            primaryContainer = MinimalCyanSoft,
            onPrimaryContainer = MinimalInk,
            secondary = MinimalGrey,
            onSecondary = PureWhite,
            secondaryContainer = Color(0xFFECEFF1),
            onSecondaryContainer = MinimalInk,
            tertiary = MinimalInk,
            onTertiary = PureWhite,
            background = MinimalCanvas,
            onBackground = MinimalInk,
            surface = MinimalSurface,
            onSurface = MinimalInk,
            surfaceVariant = Color(0xFFECEFF2),
            onSurfaceVariant = MinimalGrey,
            outline = MinimalBorder,
            outlineVariant = Color(0xFFE3E8EC),
            error = Color(0xFFB3261E),
            onError = PureWhite
        ),
        typography = buildTypography(PlayfairDisplayFamily, InterFamily, InterFamily, titleScale = 1.04f),
        shapes = Shapes(
            small = RoundedCornerShape(4.dp),
            medium = RoundedCornerShape(6.dp),
            large = RoundedCornerShape(8.dp)
        ),
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 4.dp,
        borderWidth = 1.dp,
        borderColor = MinimalBorder,
        cyanAccent = MinimalCyan,
        subtleGridColor = Color.Transparent,
        isDarkCanvas = false,
        useCyberGrid = false,
        useGlassSheen = false,
        useHardShadow = false,
        useEditorialHairline = true,
        monoFont = InterFamily
    )

    BiblioDesignTheme.RETRO -> BiblioThemeSpec(
        designTheme = theme,
        colorScheme = lightColorScheme(
            primary = RetroCyan,
            onPrimary = PureBlack,
            primaryContainer = Color(0xFF9DF0F8),
            onPrimaryContainer = PureBlack,
            secondary = RetroGrey,
            onSecondary = PureWhite,
            secondaryContainer = RetroSurfaceAlt,
            onSecondaryContainer = PureBlack,
            tertiary = PureBlack,
            onTertiary = PureWhite,
            background = RetroCanvas,
            onBackground = PureBlack,
            surface = RetroSurface,
            onSurface = PureBlack,
            surfaceVariant = RetroSurfaceAlt,
            onSurfaceVariant = RetroGrey,
            outline = PureBlack,
            outlineVariant = Color(0xFF7B858C),
            error = Color(0xFFB3261E),
            onError = PureWhite
        ),
        typography = buildTypography(SilkscreenFamily, IbmPlexMonoFamily, IbmPlexMonoFamily, titleScale = 0.85f),
        shapes = Shapes(
            small = RoundedCornerShape(0.dp),
            medium = RoundedCornerShape(0.dp),
            large = RoundedCornerShape(0.dp)
        ),
        cardCornerRadius = 0.dp,
        buttonCornerRadius = 0.dp,
        borderWidth = 2.dp,
        borderColor = PureBlack,
        cyanAccent = RetroCyan,
        subtleGridColor = PureBlack.copy(alpha = 0.09f),
        isDarkCanvas = false,
        useCyberGrid = false,
        useGlassSheen = false,
        useHardShadow = true,
        useEditorialHairline = false,
        monoFont = IbmPlexMonoFamily
    )

    BiblioDesignTheme.MATERIAL -> BiblioThemeSpec(
        designTheme = theme,
        colorScheme = lightColorScheme(
            primary = MaterialCyan,
            onPrimary = PureWhite,
            primaryContainer = MaterialCyanContainer,
            onPrimaryContainer = MaterialOnCyanContainer,
            secondary = MaterialGrey,
            onSecondary = PureWhite,
            secondaryContainer = MaterialSurfaceVariant,
            onSecondaryContainer = MaterialInk,
            tertiary = Color(0xFF263238),
            onTertiary = PureWhite,
            background = MaterialCanvas,
            onBackground = MaterialInk,
            surface = MaterialSurface,
            onSurface = MaterialInk,
            surfaceVariant = MaterialSurfaceVariant,
            onSurfaceVariant = MaterialGrey,
            outline = Color(0xFFB5C4CA),
            outlineVariant = Color(0xFFD6E1E5),
            error = Color(0xFFB3261E),
            onError = PureWhite
        ),
        typography = buildTypography(PlusJakartaSansFamily, InterFamily, PlusJakartaSansFamily, titleScale = 1.0f),
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        cardCornerRadius = 16.dp,
        buttonCornerRadius = 12.dp,
        borderWidth = 0.5.dp,
        borderColor = Color(0xFFD0DCE0),
        cyanAccent = MaterialCyan,
        subtleGridColor = Color.Transparent,
        isDarkCanvas = false,
        useCyberGrid = false,
        useGlassSheen = false,
        useHardShadow = false,
        useEditorialHairline = false,
        monoFont = InterFamily
    )
}

val LocalBiblioThemeSpec = staticCompositionLocalOf { themeSpecFor(BiblioDesignTheme.CYBER) }

@Composable
fun BiblioFileTheme(
    designTheme: BiblioDesignTheme,
    content: @Composable () -> Unit
) {
    val spec = themeSpecFor(designTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !spec.isDarkCanvas
                controller.isAppearanceLightNavigationBars = !spec.isDarkCanvas
            }
        }
    }

    CompositionLocalProvider(LocalBiblioThemeSpec provides spec) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            typography = spec.typography,
            shapes = spec.shapes,
            content = content
        )
    }
}
