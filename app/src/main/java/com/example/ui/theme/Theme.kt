package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val HappyHomeDarkScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = HHBackground,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlue,
    secondary = EmeraldBright,
    onSecondary = HHBackground,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldBright,
    tertiary = SoftNeonPink,
    onTertiary = HHBackground,
    tertiaryContainer = NeonPinkContainer,
    onTertiaryContainer = SoftNeonPink,
    background = HHBackground,
    onBackground = TextPrimaryDark,
    surface = HHSecondary,
    onSurface = TextPrimaryDark,
    surfaceVariant = HHCard,
    onSurfaceVariant = TextSecondaryDark, // Clean light lavender globally
    surfaceContainerLowest = HHBackground,
    surfaceContainerLow = HHSecondary,
    surfaceContainer = HHCard,
    surfaceContainerHigh = Color(0xFF1A2236),
    surfaceContainerHighest = Color(0xFF232D47),
    outline = NeonPinkBorder.copy(alpha = 0.45f),
    outlineVariant = HHBorderGlass,
    error = RoseAlert,
    onError = HHBackground,
    errorContainer = RoseContainer,
    onErrorContainer = RoseAlert
)

private val HappyHomeLightScheme = lightColorScheme(
    primary = ElectricBlueLightPrimary,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueLightContainer,
    onPrimaryContainer = ElectricBlueLightPrimary,
    secondary = EmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = EmeraldLightContainer,
    onSecondaryContainer = EmeraldDark,
    tertiary = PinkLightPrimary,
    onTertiary = Color.White,
    tertiaryContainer = PinkLightContainer,
    onTertiaryContainer = PinkLightPrimary,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSecondary,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightCard,
    surfaceContainerHigh = Color(0xFFEFF4FA),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = LightBorder,
    outlineVariant = Color(0x1F0F172A),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFFBE123C)
)

val HappyHomeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class HappyHomeExtras(
    val isDark: Boolean = true,
    val glassCard: Color = HHCardGlass,
    val glassBorder: Color = HHBorderGlass,
    val neonPink: Color = NeonPink,
    val neonPinkSoft: Color = SoftNeonPink,
    val brightPinkTitle: Color = BrightPinkTitle,
    val neonPinkGlow: Color = NeonPinkGlow,
    val neonPinkBorder: Color = NeonPinkBorder,
    val neonPinkContainer: Color = NeonPinkContainer,
    val priceGreen: Color = EmeraldBright,
    val subtitleIce: Color = SubtitleLightGray,
    val partYellow: Color = PartTitleYellow,
    val warning: Color = AmberWarning,
    val warningContainer: Color = AmberContainer,
    val success: Color = EmeraldGreen,
    val successContainer: Color = EmeraldContainer,
    val info: Color = ElectricBlue,
    val infoContainer: Color = ElectricBlueContainer
)

val LocalHappyHomeExtras = staticCompositionLocalOf { HappyHomeExtras() }

@Composable
fun HappyHomeTheme(
    darkTheme: Boolean = true,
    language: String = "en",
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HappyHomeDarkScheme else HappyHomeLightScheme
    val extras = if (darkTheme) {
        HappyHomeExtras(
            isDark = true,
            glassCard = HHCardGlass,
            glassBorder = HHBorderGlass,
            neonPink = NeonPink,
            neonPinkSoft = SoftNeonPink,
            brightPinkTitle = BrightPinkTitle,
            neonPinkGlow = NeonPinkGlow,
            neonPinkBorder = NeonPinkBorder,
            neonPinkContainer = NeonPinkContainer,
            priceGreen = EmeraldBright,
            subtitleIce = SubtitleLightGray,
            partYellow = PartTitleYellow,
            warning = AmberWarning,
            warningContainer = AmberContainer,
            success = EmeraldGreen,
            successContainer = EmeraldContainer,
            info = ElectricBlue,
            infoContainer = ElectricBlueContainer
        )
    } else {
        HappyHomeExtras(
            isDark = false,
            glassCard = Color(0xECFFFFFF),
            glassBorder = Color(0x33DB2777),
            neonPink = PinkLightPrimary,
            neonPinkSoft = PinkLightPrimary,
            brightPinkTitle = PinkLightPrimary,
            neonPinkGlow = Color(0x28DB2777),
            neonPinkBorder = Color(0x88DB2777),
            neonPinkContainer = PinkLightContainer,
            priceGreen = EmeraldDark,
            subtitleIce = TextSecondaryLight,
            partYellow = Color(0xFFB45309),
            warning = Color(0xFFD97706),
            warningContainer = Color(0xFFFEF3C7),
            success = EmeraldDark,
            successContainer = EmeraldLightContainer,
            info = ElectricBlueLightPrimary,
            infoContainer = ElectricBlueLightContainer
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalHappyHomeExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = happyHomeTypography(isTelugu = language == "te"),
            shapes = HappyHomeShapes,
            content = content
        )
    }
}
