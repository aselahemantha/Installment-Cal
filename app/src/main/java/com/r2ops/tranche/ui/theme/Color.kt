package com.r2ops.tranche.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warm Tactile Indie Logic — Light Color Scheme
val MdPrimary = Color(0xFF755B00)
val MdOnPrimary = Color(0xFFFFFFFF)
val MdPrimaryContainer = Color(0xFFF6D55C)
val MdOnPrimaryContainer = Color(0xFF231F1C)

val MdSecondary = Color(0xFFA23C3E)
val MdOnSecondary = Color(0xFFFFFFFF)
val MdSecondaryContainer = Color(0xFFFBF1CC)
val MdOnSecondaryContainer = Color(0xFF231F1C)

val MdTertiary = Color(0xFF405F8E)
val MdOnTertiary = Color(0xFFFFFFFF)
val MdTertiaryContainer = Color(0xFFD5E3FF)
val MdOnTertiaryContainer = Color(0xFF231F1C)

val MdBackground = Color(0xFFF5EFE6)
val MdOnBackground = Color(0xFF231F1C)
val MdSurface = Color(0xFFF5EFE6)
val MdOnSurface = Color(0xFF231F1C)
val MdSurfaceVariant = Color(0xFFEDE6DA)
val MdOnSurfaceVariant = Color(0xFF68615A)

val MdSurfaceContainerLowest = Color(0xFFFFFFFF)
val MdSurfaceContainerLow = Color(0xFFFFFDF9)
val MdSurfaceContainer = Color(0xFFFAF4E8)
val MdSurfaceContainerHigh = Color(0xFFEDE6DA)
val MdSurfaceContainerHighest = Color(0xFFE8DFC8)

val MdOutline = Color(0xFF2D2926)
val MdOutlineVariant = Color(0xFFD1C5AD)
val MdError = Color(0xFFBA1A1A)
val MdOnError = Color(0xFFFFFFFF)
val MdErrorContainer = Color(0xFFFCE5E5)
val MdOnErrorContainer = Color(0xFF73191F)

val MdInverseSurface = Color(0xFF2D2926)
val MdInverseOnSurface = Color(0xFFF7F3EB)
val MdInversePrimary = Color(0xFFF6D55C)

// Warm Tactile Indie Logic — Dark Color Scheme
val MdDarkPrimary = Color(0xFFF6D55C)
val MdDarkOnPrimary = Color(0xFF231F1C)
val MdDarkPrimaryContainer = Color(0xFF584400)
val MdDarkOnPrimaryContainer = Color(0xFFFFF4D4)

val MdDarkSecondary = Color(0xFFF28585)
val MdDarkOnSecondary = Color(0xFF231F1C)
val MdDarkSecondaryContainer = Color(0xFF3E352D)
val MdDarkOnSecondaryContainer = Color(0xFFF5EFE6)

val MdDarkTertiary = Color(0xFF9BC4F3)
val MdDarkOnTertiary = Color(0xFF1A2230)
val MdDarkTertiaryContainer = Color(0xFF2A3A4E)
val MdDarkOnTertiaryContainer = Color(0xFFE4ECF7)

val MdDarkBackground = Color(0xFF181513)
val MdDarkOnBackground = Color(0xFFF5EFE6)
val MdDarkSurface = Color(0xFF181513)
val MdDarkOnSurface = Color(0xFFF5EFE6)
val MdDarkSurfaceVariant = Color(0xFF2E2925)
val MdDarkOnSurfaceVariant = Color(0xFFC2B9AE)

val MdDarkSurfaceContainerLowest = Color(0xFF231F1C)
val MdDarkSurfaceContainerLow = Color(0xFF27221E)
val MdDarkSurfaceContainer = Color(0xFF2E2925)
val MdDarkSurfaceContainerHigh = Color(0xFF38322D)
val MdDarkSurfaceContainerHighest = Color(0xFF443D37)

val MdDarkOutline = Color(0xFF524942)
val MdDarkOutlineVariant = Color(0xFF3E3731)
val MdDarkError = Color(0xFFFFB4AB)
val MdDarkOnError = Color(0xFF690005)
val MdDarkErrorContainer = Color(0xFF73191F)
val MdDarkOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class PulseExtendedColors(
    val borderInk: Color,
    val canvas: Color,
    val cardSurface: Color,
    val puttyWell: Color,
    val creamCard: Color,
    val yellow: Color,
    val yellowSoft: Color,
    val yellowHighlight: Color,
    val coral: Color,
    val coralSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val lavender: Color,
    val lavenderSoft: Color,
    val sage: Color,
    val sageSoft: Color,
    val peach: Color,
    val peachSoft: Color,
    // Semantic aliases kept compatible across screens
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
    borderInk = Color(0xFF2D2926),
    canvas = Color(0xFFF5EFE6),
    cardSurface = Color(0xFFFFFDF9),
    puttyWell = Color(0xFFEDE6DA),
    creamCard = Color(0xFFFAF4E8),
    yellow = Color(0xFFF6D55C),
    yellowSoft = Color(0xFFFBF1CC),
    yellowHighlight = Color(0xFFFFF4D4),
    coral = Color(0xFFF28585),
    coralSoft = Color(0xFFFCE5E5),
    blue = Color(0xFF8DB4E2),
    blueSoft = Color(0xFFE4ECF7),
    lavender = Color(0xFFC4B5E0),
    lavenderSoft = Color(0xFFF2EDFA),
    sage = Color(0xFFA8D8B9),
    sageSoft = Color(0xFFE8F5EB),
    peach = Color(0xFFF8A967),
    peachSoft = Color(0xFFFDEDE0),
    primaryFixed = Color(0xFFFBF1CC),
    onPrimaryFixed = Color(0xFF231F1C),
    onPrimaryFixedVariant = Color(0xFF5A544A),
    primaryFixedDim = Color(0xFFF6D55C),
    secondaryFixed = Color(0xFFF2EDFA),
    onSecondaryFixed = Color(0xFF231F1C),
    tertiaryFixed = Color(0xFFD6C7F7),
    onTertiaryFixed = Color(0xFF231F1C),
    warningContainer = Color(0xFFF6D55C),
    onWarningContainer = Color(0xFF231F1C),
    warningAccent = Color(0xFF2D2926),
    warningBody = Color(0xFF3B352F),
    successContainer = Color(0xFFA8D8B9),
    onSuccessContainer = Color(0xFF231F1C),
    pendingContainer = Color(0xFFFDEDE0),
    onPendingContainer = Color(0xFF2D2926),
    fabContainer = Color(0xFFF6D55C),
    onFabContainer = Color(0xFF2D2926)
)

val DarkPulseColors = PulseExtendedColors(
    borderInk = Color(0xFF524942),
    canvas = Color(0xFF181513),
    cardSurface = Color(0xFF231F1C),
    puttyWell = Color(0xFF2E2925),
    creamCard = Color(0xFF28231F),
    yellow = Color(0xFFE5C14A),
    yellowSoft = Color(0xFF3E341A),
    yellowHighlight = Color(0xFF3A3119),
    coral = Color(0xFFD97272),
    coralSoft = Color(0xFF422727),
    blue = Color(0xFF7298C4),
    blueSoft = Color(0xFF243242),
    lavender = Color(0xFFA695C7),
    lavenderSoft = Color(0xFF302A3D),
    sage = Color(0xFF7FB390),
    sageSoft = Color(0xFF233629),
    peach = Color(0xFFD98F55),
    peachSoft = Color(0xFF3E2C1E),
    primaryFixed = Color(0xFF3E341A),
    onPrimaryFixed = Color(0xFFF5EFE6),
    onPrimaryFixedVariant = Color(0xFFC2B9AE),
    primaryFixedDim = Color(0xFFE5C14A),
    secondaryFixed = Color(0xFF302A3D),
    onSecondaryFixed = Color(0xFFF5EFE6),
    tertiaryFixed = Color(0xFF302A3D),
    onTertiaryFixed = Color(0xFFF5EFE6),
    warningContainer = Color(0xFF4A3D18),
    onWarningContainer = Color(0xFFFFF4D4),
    warningAccent = Color(0xFFF6D55C),
    warningBody = Color(0xFFE6DEC8),
    successContainer = Color(0xFF233629),
    onSuccessContainer = Color(0xFFA8D8B9),
    pendingContainer = Color(0xFF3E2C1E),
    onPendingContainer = Color(0xFFF8A967),
    fabContainer = Color(0xFFE5C14A),
    onFabContainer = Color(0xFF181513)
)

val LocalPulseColors = staticCompositionLocalOf { LightPulseColors }

data class CardColorPreset(
    val name: String,
    val argb: Int,
    val gradientColors: List<Color>
)

object CardColorPresets {
    val DeepSapphire = CardColorPreset(
        name = "Deep Sapphire",
        argb = 0xFF182238.toInt(),
        gradientColors = listOf(Color(0xFF141C2E), Color(0xFF182238), Color(0xFF22304E))
    )
    val CharcoalPlatinum = CardColorPreset(
        name = "Charcoal Platinum",
        argb = 0xFF3E434D.toInt(),
        gradientColors = listOf(Color(0xFF32363E), Color(0xFF3E434D), Color(0xFF525864))
    )
    val TealSlate = CardColorPreset(
        name = "Teal Slate",
        argb = 0xFF134252.toInt(),
        gradientColors = listOf(Color(0xFF0E3340), Color(0xFF134252), Color(0xFF1B576B))
    )
    val EspressoInk = CardColorPreset(
        name = "Espresso Ink",
        argb = 0xFF2D2520.toInt(),
        gradientColors = listOf(Color(0xFF231C18), Color(0xFF2D2520), Color(0xFF40352E))
    )
    val ForestSlate = CardColorPreset(
        name = "Forest Slate",
        argb = 0xFF1E3A2F.toInt(),
        gradientColors = listOf(Color(0xFF152A22), Color(0xFF1E3A2F), Color(0xFF2B5243))
    )
    val BurgundyPlum = CardColorPreset(
        name = "Burgundy Plum",
        argb = 0xFF4A2332.toInt(),
        gradientColors = listOf(Color(0xFF381925), Color(0xFF4A2332), Color(0xFF633144))
    )

    val all = listOf(
        DeepSapphire,
        CharcoalPlatinum,
        TealSlate,
        EspressoInk,
        ForestSlate,
        BurgundyPlum
    )

    fun fromArgb(argb: Int): CardColorPreset =
        all.firstOrNull { it.argb == argb } ?: CardColorPreset(
            name = "Custom",
            argb = argb,
            gradientColors = listOf(Color(argb).copy(alpha = 0.9f), Color(argb), Color(argb))
        )
}
