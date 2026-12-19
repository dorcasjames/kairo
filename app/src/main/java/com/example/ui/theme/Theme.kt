package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Calendar

enum class ThemeModeOption(val label: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("Follow System Default"),
    AUTO_TIME("Automatic Switching")
}

enum class AccentColorOption(val label: String) {
    CYAN("Electric Cyan"),
    VIOLET("Intelligent Violet"),
    EMERALD("Emerald Green"),
    AMBER("Warm Amber")
}

enum class BackgroundStyleOption(val label: String) {
    MIDNIGHT_NAVY("Midnight Navy"),
    TRUE_OBSIDIAN("Deep Obsidian"),
    SLATE_NAVY("Slate Blue")
}

enum class TextSizeOption(val label: String, val scale: Float) {
    COMPACT("Compact", 0.92f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f),
    ACCESSIBLE_XL("Accessible XL", 1.24f)
}

enum class AnimationPreferenceOption(val label: String) {
    FULL("Smooth Animations"),
    REDUCED("Reduced Motion")
}

enum class UiDensityOption(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact")
}

data class KairoAppearanceConfig(
    val reducedMotion: Boolean = false,
    val compactDensity: Boolean = false
)

val LocalKairoAppearance = staticCompositionLocalOf { KairoAppearanceConfig() }

val KairoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KairoTheme(
    themeMode: ThemeModeOption = ThemeModeOption.DARK,
    accentOption: AccentColorOption = AccentColorOption.CYAN,
    backgroundStyle: BackgroundStyleOption = BackgroundStyleOption.MIDNIGHT_NAVY,
    textSizeOption: TextSizeOption = TextSizeOption.STANDARD,
    animationPreference: AnimationPreferenceOption = AnimationPreferenceOption.FULL,
    uiDensityOption: UiDensityOption = UiDensityOption.COMFORTABLE,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.DARK -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
        ThemeModeOption.AUTO_TIME -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            hour < 6 || hour >= 18
        }
    }

    val darkBg = when (backgroundStyle) {
        BackgroundStyleOption.MIDNIGHT_NAVY -> MidnightNavy
        BackgroundStyleOption.TRUE_OBSIDIAN -> TrueObsidian
        BackgroundStyleOption.SLATE_NAVY -> SlateNavy
    }

    val (darkPrimary, darkPrimaryContainer, darkOnPrimary, darkOnPrimaryContainer) = when (accentOption) {
        AccentColorOption.CYAN -> listOf(ElectricCyan, ElectricCyanContainer, OnElectricCyan, OnElectricCyanContainer)
        AccentColorOption.VIOLET -> listOf(IntelligentViolet, VioletContainer, SoftWhite, OnVioletContainer)
        AccentColorOption.EMERALD -> listOf(EmeraldGreen, EmeraldContainer, OnElectricCyan, OnEmeraldContainer)
        AccentColorOption.AMBER -> listOf(WarmAmber, WarmAmberContainer, OnWarmAmber, OnWarmAmberContainer)
    }

    val (lightPrimary, lightPrimaryContainer) = when (accentOption) {
        AccentColorOption.CYAN -> DeepCyanLight to DeepCyanLightContainer
        AccentColorOption.VIOLET -> DeepVioletLight to DeepVioletLightContainer
        AccentColorOption.EMERALD -> DeepEmeraldLight to OnEmeraldContainer
        AccentColorOption.AMBER -> DeepAmber to OnWarmAmberContainer
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = darkOnPrimary,
            primaryContainer = darkPrimaryContainer,
            onPrimaryContainer = darkOnPrimaryContainer,
            secondary = if (accentOption == AccentColorOption.VIOLET) ElectricCyan else IntelligentViolet,
            onSecondary = SoftWhite,
            secondaryContainer = VioletContainer,
            onSecondaryContainer = OnVioletContainer,
            tertiary = EmeraldGreen,
            onTertiary = OnElectricCyan,
            tertiaryContainer = EmeraldContainer,
            onTertiaryContainer = OnEmeraldContainer,
            background = darkBg,
            onBackground = SoftWhite,
            surface = DeepNavy,
            onSurface = SoftWhite,
            surfaceVariant = DeepNavyVariant,
            onSurfaceVariant = SlateGrey,
            outline = NavyOutline,
            error = CoralError,
            errorContainer = CoralErrorContainer,
            onErrorContainer = OnCoralErrorContainer
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lightPrimaryContainer,
            onPrimaryContainer = InkDeepNavy,
            secondary = if (accentOption == AccentColorOption.VIOLET) DeepCyanLight else DeepVioletLight,
            onSecondary = Color.White,
            secondaryContainer = DeepVioletLightContainer,
            onSecondaryContainer = InkDeepNavy,
            tertiary = DeepEmeraldLight,
            onTertiary = Color.White,
            tertiaryContainer = OnEmeraldContainer,
            onTertiaryContainer = EmeraldContainer,
            background = LightBlueGreyBg,
            onBackground = InkDeepNavy,
            surface = LightCleanWhite,
            onSurface = InkDeepNavy,
            surfaceVariant = LightBlueGreySurface,
            onSurfaceVariant = InkSlateMuted,
            outline = LightOutline,
            error = CoralError,
            errorContainer = OnCoralErrorContainer,
            onErrorContainer = CoralErrorContainer
        )
    }

    val appearanceConfig = KairoAppearanceConfig(
        reducedMotion = animationPreference == AnimationPreferenceOption.REDUCED,
        compactDensity = uiDensityOption == UiDensityOption.COMPACT
    )

    CompositionLocalProvider(LocalKairoAppearance provides appearanceConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildKairoTypography(textSizeOption.scale),
            shapes = KairoShapes,
            content = content
        )
    }
}
