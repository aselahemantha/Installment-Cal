package com.nebulatech.installmentpulse.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Material 3 Tokens from Design System
val MdPrimary = Color(0xFF4F378A)
val MdOnPrimary = Color(0xFFFFFFFF)
val MdPrimaryContainer = Color(0xFF6750A4)
val MdOnPrimaryContainer = Color(0xFFE0D2FF)

val MdSecondary = Color(0xFF625B71)
val MdOnSecondary = Color(0xFFFFFFFF)
val MdSecondaryContainer = Color(0xFFE8DEF9)
val MdOnSecondaryContainer = Color(0xFF686177)

val MdTertiary = Color(0xFF633B48)
val MdOnTertiary = Color(0xFFFFFFFF)
val MdTertiaryContainer = Color(0xFF7D5260)
val MdOnTertiaryContainer = Color(0xFFFFCBDA)

val MdBackground = Color(0xFFFEF7FF)
val MdOnBackground = Color(0xFF1D1A22)
val MdSurface = Color(0xFFFEF7FF)
val MdOnSurface = Color(0xFF1D1A22)
val MdSurfaceVariant = Color(0xFFE7E0EB)
val MdOnSurfaceVariant = Color(0xFF494551)

val MdSurfaceContainerLowest = Color(0xFFFFFFFF)
val MdSurfaceContainerLow = Color(0xFFF9F1FD)
val MdSurfaceContainer = Color(0xFFF3EBF7)
val MdSurfaceContainerHigh = Color(0xFFEDE6F1)
val MdSurfaceContainerHighest = Color(0xFFE7E0EB)

val MdOutline = Color(0xFF7A7582)
val MdOutlineVariant = Color(0xFFCBC4D2)
val MdError = Color(0xFFBA1A1A)
val MdOnError = Color(0xFFFFFFFF)
val MdErrorContainer = Color(0xFFFFDAD6)
val MdOnErrorContainer = Color(0xFF93000A)

val MdInverseSurface = Color(0xFF322F37)
val MdInverseOnSurface = Color(0xFFF6EEFA)
val MdInversePrimary = Color(0xFFCFBCFF)

// Dark Material 3 Tokens
val MdDarkPrimary = Color(0xFFCFBCFF)
val MdDarkOnPrimary = Color(0xFF381E72)
val MdDarkPrimaryContainer = Color(0xFF4F378A)
val MdDarkOnPrimaryContainer = Color(0xFFE9DDFF)

val MdDarkSecondary = Color(0xFFCCC2DC)
val MdDarkOnSecondary = Color(0xFF332D41)
val MdDarkSecondaryContainer = Color(0xFF4A4358)
val MdDarkOnSecondaryContainer = Color(0xFFE8DEF9)

val MdDarkTertiary = Color(0xFFEEB8C8)
val MdDarkOnTertiary = Color(0xFF492532)
val MdDarkTertiaryContainer = Color(0xFF633B48)
val MdDarkOnTertiaryContainer = Color(0xFFFFD9E3)

val MdDarkBackground = Color(0xFF141218)
val MdDarkOnBackground = Color(0xFFE6E0E9)
val MdDarkSurface = Color(0xFF141218)
val MdDarkOnSurface = Color(0xFFE6E0E9)
val MdDarkSurfaceVariant = Color(0xFF49454F)
val MdDarkOnSurfaceVariant = Color(0xFFCAC4D0)

val MdDarkSurfaceContainerLowest = Color(0xFF0F0D13)
val MdDarkSurfaceContainerLow = Color(0xFF1D1B20)
val MdDarkSurfaceContainer = Color(0xFF211F26)
val MdDarkSurfaceContainerHigh = Color(0xFF2B2930)
val MdDarkSurfaceContainerHighest = Color(0xFF36343B)

val MdDarkOutline = Color(0xFF938F99)
val MdDarkOutlineVariant = Color(0xFF49454F)
val MdDarkError = Color(0xFFFFB4AB)
val MdDarkOnError = Color(0xFF690005)
val MdDarkErrorContainer = Color(0xFF93000A)
val MdDarkOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class PulseExtendedColors(
    val primaryFixed: Color,
    val onPrimaryFixed: Color,
    val onPrimaryFixedVariant: Color,
    val primaryFixedDim: Color,
    val secondaryFixed: Color,
    val onSecondaryFixed: Color,
    val tertiaryFixed: Color,
    val onTertiaryFixed: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningAccent: Color,
    val warningBody: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val pendingContainer: Color,
    val onPendingContainer: Color,
    val fabContainer: Color,
    val onFabContainer: Color
)

val LightPulseColors = PulseExtendedColors(
    primaryFixed = Color(0xFFE9DDFF),
    onPrimaryFixed = Color(0xFF22005D),
    onPrimaryFixedVariant = Color(0xFF4F378A),
    primaryFixedDim = Color(0xFFCFBCFF),
    secondaryFixed = Color(0xFFE8DEF9),
    onSecondaryFixed = Color(0xFF1E192B),
    tertiaryFixed = Color(0xFFFFD9E3),
    onTertiaryFixed = Color(0xFF31111D),
    warningContainer = Color(0xFFFFDEA4),
    onWarningContainer = Color(0xFF2A1800),
    warningAccent = Color(0xFF5B3F00),
    warningBody = Color(0xFF4B3305),
    successContainer = Color(0xFFC4EED0),
    onSuccessContainer = Color(0xFF146C2E),
    pendingContainer = Color(0xFFFDE8C8),
    onPendingContainer = Color(0xFF5F370E),
    fabContainer = Color(0xFFEADDFF),
    onFabContainer = Color(0xFF22005D)
)

val DarkPulseColors = PulseExtendedColors(
    primaryFixed = Color(0xFF4F378A),
    onPrimaryFixed = Color(0xFFE9DDFF),
    onPrimaryFixedVariant = Color(0xFFCFBCFF),
    primaryFixedDim = Color(0xFFCFBCFF),
    secondaryFixed = Color(0xFF4A4358),
    onSecondaryFixed = Color(0xFFE8DEF9),
    tertiaryFixed = Color(0xFF633B48),
    onTertiaryFixed = Color(0xFFFFD9E3),
    warningContainer = Color(0xFF5B3F00),
    onWarningContainer = Color(0xFFFFDEA4),
    warningAccent = Color(0xFFF1BB6C),
    warningBody = Color(0xFFFFE5BA),
    successContainer = Color(0xFF146C2E),
    onSuccessContainer = Color(0xFFC4EED0),
    pendingContainer = Color(0xFF5F370E),
    onPendingContainer = Color(0xFFFDE8C8),
    fabContainer = Color(0xFF4F378A),
    onFabContainer = Color(0xFFE9DDFF)
)

val LocalPulseColors = staticCompositionLocalOf { LightPulseColors }

data class CardColorPreset(
    val name: String,
    val argb: Int,
    val gradientColors: List<Color>
)

object CardColorPresets {
    val DeepSapphire = CardColorPreset(
        name = "Deep Sapphire Blue",
        argb = 0xFF1A237E.toInt(),
        gradientColors = listOf(Color(0xFF131B2E), Color(0xFF1E2942), Color(0xFF302B54))
    )
    val DeepTeal = CardColorPreset(
        name = "Deep Teal",
        argb = 0xFF104B6B.toInt(),
        gradientColors = listOf(Color(0xFF0B304C), Color(0xFF104B6B), Color(0xFF147087))
    )
    val PlatinumGraphite = CardColorPreset(
        name = "Platinum Graphite",
        argb = 0xFF52565C.toInt(),
        gradientColors = listOf(Color(0xFF3B3C3E), Color(0xFF52565C), Color(0xFF7B7E84))
    )
    val RoyalViolet = CardColorPreset(
        name = "Royal Violet",
        argb = 0xFF4F378A.toInt(),
        gradientColors = listOf(Color(0xFF2E1E57), Color(0xFF4F378A), Color(0xFF6750A4))
    )
    val EmeraldForest = CardColorPreset(
        name = "Emerald Forest",
        argb = 0xFF1B5E20.toInt(),
        gradientColors = listOf(Color(0xFF0E3314), Color(0xFF1B5E20), Color(0xFF2E7D32))
    )
    val BurgundyRose = CardColorPreset(
        name = "Burgundy Rose",
        argb = 0xFF633B48.toInt(),
        gradientColors = listOf(Color(0xFF381E27), Color(0xFF633B48), Color(0xFF7D5260))
    )

    val all = listOf(
        DeepSapphire,
        DeepTeal,
        PlatinumGraphite,
        RoyalViolet,
        EmeraldForest,
        BurgundyRose
    )

    fun fromArgb(argb: Int): CardColorPreset =
        all.firstOrNull { it.argb == argb } ?: CardColorPreset(
            name = "Custom",
            argb = argb,
            gradientColors = listOf(Color(argb).copy(alpha = 0.85f), Color(argb), Color(argb))
        )
}
