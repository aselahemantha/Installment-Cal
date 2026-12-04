package com.r2ops.tranche.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// Warm Tactile Indie Logic — Light Color Scheme
val MdPrimary = Color(0xFF755B00)
val MdOnPrimary = Color(0xFFFFFFFF)
val MdPrimaryContainer = Color(0xFFF5C833)
val MdOnPrimaryContainer = Color(0xFF231F1C)

val MdSecondary = Color(0xFFA23C3E)
val MdOnSecondary = Color(0xFFFFFFFF)
val MdSecondaryContainer = Color(0xFFF9E498)
val MdOnSecondaryContainer = Color(0xFF231F1C)

val MdTertiary = Color(0xFF405F8E)
val MdOnTertiary = Color(0xFFFFFFFF)
val MdTertiaryContainer = Color(0xFFC5DAF4)
val MdOnTertiaryContainer = Color(0xFF231F1C)

val MdBackground = Color(0xFFF3ECE1)
val MdOnBackground = Color(0xFF231F1C)
val MdSurface = Color(0xFFF3ECE1)
val MdOnSurface = Color(0xFF231F1C)
val MdSurfaceVariant = Color(0xFFE7DEC9)
val MdOnSurfaceVariant = Color(0xFF5D564E)

val MdSurfaceContainerLowest = Color(0xFFFFFFFF)
val MdSurfaceContainerLow = Color(0xFFFFFEFA)
val MdSurfaceContainer = Color(0xFFFDF7EA)
val MdSurfaceContainerHigh = Color(0xFFE7DEC9)
val MdSurfaceContainerHighest = Color(0xFFDFD3B9)

val MdOutline = Color(0xFF2D2926)
val MdOutlineVariant = Color(0xFFC9BC9F)
val MdError = Color(0xFFBA1A1A)
val MdOnError = Color(0xFFFFFFFF)
val MdErrorContainer = Color(0xFFF7B8B6)
val MdOnErrorContainer = Color(0xFF73191F)

val MdInverseSurface = Color(0xFF2D2926)
val MdInverseOnSurface = Color(0xFFF7F3EB)
val MdInversePrimary = Color(0xFFF5C833)

// Warm Tactile Indie Logic — Dark Color Scheme
val MdDarkPrimary = Color(0xFFF5C833)
val MdDarkOnPrimary = Color(0xFF1A1614)
val MdDarkPrimaryContainer = Color(0xFF524317)
val MdDarkOnPrimaryContainer = Color(0xFFFFF4D4)

val MdDarkSecondary = Color(0xFFF0716E)
val MdDarkOnSecondary = Color(0xFF1A1614)
val MdDarkSecondaryContainer = Color(0xFF3E352D)
val MdDarkOnSecondaryContainer = Color(0xFFF7F2EA)

val MdDarkTertiary = Color(0xFF79AAE4)
val MdDarkOnTertiary = Color(0xFF14181F)
val MdDarkTertiaryContainer = Color(0xFF223D5C)
val MdDarkOnTertiaryContainer = Color(0xFFE4ECF7)

val MdDarkBackground = Color(0xFF141210)
val MdDarkOnBackground = Color(0xFFF7F2EA)
val MdDarkSurface = Color(0xFF141210)
val MdDarkOnSurface = Color(0xFFF7F2EA)
val MdDarkSurfaceVariant = Color(0xFF312B26)
val MdDarkOnSurfaceVariant = Color(0xFFC9BFB3)

val MdDarkSurfaceContainerLowest = Color(0xFF1C1815)
val MdDarkSurfaceContainerLow = Color(0xFF221E1B)
val MdDarkSurfaceContainer = Color(0xFF28231F)
val MdDarkSurfaceContainerHigh = Color(0xFF312B26)
val MdDarkSurfaceContainerHighest = Color(0xFF3D3630)

val MdDarkOutline = Color(0xFF7A6F64)
val MdDarkOutlineVariant = Color(0xFF4F463E)
val MdDarkError = Color(0xFFFFB4AB)
val MdDarkOnError = Color(0xFF690005)
val MdDarkErrorContainer = Color(0xFF73191F)
val MdDarkOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class PulseExtendedColors(
    val borderInk: Color,
    val outlineInk: Color,
    val shadowInk: Color,
    val inkOnAccent: Color,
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
    outlineInk = Color(0xFF2D2926),
    shadowInk = Color(0xFF2D2926),
    inkOnAccent = Color(0xFF1A1614),
    canvas = Color(0xFFF3ECE1),
    cardSurface = Color(0xFFFFFEFA),
    puttyWell = Color(0xFFE7DEC9),
    creamCard = Color(0xFFFDF7EA),
    yellow = Color(0xFFF5C833),
    yellowSoft = Color(0xFFF9E498),
    yellowHighlight = Color(0xFFFCEB9F),
    coral = Color(0xFFEF6F6C),
    coralSoft = Color(0xFFF7B8B6),
    blue = Color(0xFF6FA0DF),
    blueSoft = Color(0xFFC5DAF4),
    lavender = Color(0xFFB39DDB),
    lavenderSoft = Color(0xFFD9CCF0),
    sage = Color(0xFF7EC899),
    sageSoft = Color(0xFFC4E8D0),
    peach = Color(0xFFF59A4E),
    peachSoft = Color(0xFFFAD3B0),
    primaryFixed = Color(0xFFF9E498),
    onPrimaryFixed = Color(0xFF231F1C),
    onPrimaryFixedVariant = Color(0xFF5A544A),
    primaryFixedDim = Color(0xFFF5C833),
    secondaryFixed = Color(0xFFD9CCF0),
    onSecondaryFixed = Color(0xFF231F1C),
    tertiaryFixed = Color(0xFFD9CCF0),
    onTertiaryFixed = Color(0xFF231F1C),
    warningContainer = Color(0xFFF5C833),
    onWarningContainer = Color(0xFF231F1C),
    warningAccent = Color(0xFF2D2926),
    warningBody = Color(0xFF3B352F),
    successContainer = Color(0xFF7EC899),
    onSuccessContainer = Color(0xFF231F1C),
    pendingContainer = Color(0xFFFAD3B0),
    onPendingContainer = Color(0xFF2D2926),
    fabContainer = Color(0xFFF5C833),
    onFabContainer = Color(0xFF1A1614)
)

val DarkPulseColors = PulseExtendedColors(
    borderInk = Color(0xFFF5EFE6),
    outlineInk = Color(0xFF6E645A),
    shadowInk = Color(0xFF080706),
    inkOnAccent = Color(0xFF1A1614),
    canvas = Color(0xFF141210),
    cardSurface = Color(0xFF221E1B),
    puttyWell = Color(0xFF312B26),
    creamCard = Color(0xFF28231F),
    yellow = Color(0xFFF5C833),
    yellowSoft = Color(0xFF524317),
    yellowHighlight = Color(0xFF473A15),
    coral = Color(0xFFF0716E),
    coralSoft = Color(0xFF5C2828),
    blue = Color(0xFF79AAE4),
    blueSoft = Color(0xFF223D5C),
    lavender = Color(0xFFB9A2E3),
    lavenderSoft = Color(0xFF3E3159),
    sage = Color(0xFF7ECB9A),
    sageSoft = Color(0xFF1F4731),
    peach = Color(0xFFF59D52),
    peachSoft = Color(0xFF59381C),
    primaryFixed = Color(0xFF524317),
    onPrimaryFixed = Color(0xFFF7F2EA),
    onPrimaryFixedVariant = Color(0xFFC9BFB3),
    primaryFixedDim = Color(0xFFF5C833),
    secondaryFixed = Color(0xFF3E3159),
    onSecondaryFixed = Color(0xFFF7F2EA),
    tertiaryFixed = Color(0xFF3E3159),
    onTertiaryFixed = Color(0xFFF7F2EA),
    warningContainer = Color(0xFF524317),
    onWarningContainer = Color(0xFFFFF4D4),
    warningAccent = Color(0xFFF5C833),
    warningBody = Color(0xFFEDE4CE),
    successContainer = Color(0xFF1F4731),
    onSuccessContainer = Color(0xFF7ECB9A),
    pendingContainer = Color(0xFF59381C),
    onPendingContainer = Color(0xFFF59D52),
    fabContainer = Color(0xFFF5C833),
    onFabContainer = Color(0xFF1A1614)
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
        all.firstOrNull { it.argb == argb } ?: run {
            val base = Color(argb)
            val darkStop = lerp(base, Color.Black, 0.26f)
            val brightStop = lerp(base, Color.White, 0.16f)
            CardColorPreset(
                name = "Custom",
                argb = argb,
                gradientColors = listOf(darkStop, base, brightStop)
            )
        }
}

data class AppColorPreset(
    val name: String,
    val argb: Int
)

object AppColorPresets {
    val Butter = AppColorPreset("Butter", 0xFFF5C833.toInt())
    val Coral = AppColorPreset("Coral", 0xFFEF6F6C.toInt())
    val Cobalt = AppColorPreset("Cobalt", 0xFF5C93DC.toInt())
    val Lavender = AppColorPreset("Lavender", 0xFFA98CE0.toInt())
    val Emerald = AppColorPreset("Emerald", 0xFF52B788.toInt())
    val Tangerine = AppColorPreset("Tangerine", 0xFFF5923E.toInt())
    val Rose = AppColorPreset("Rose", 0xFFE86CA8.toInt())
    val Teal = AppColorPreset("Teal", 0xFF2AA8A8.toInt())

    val all = listOf(
        Butter,
        Coral,
        Cobalt,
        Lavender,
        Emerald,
        Tangerine,
        Rose,
        Teal
    )
}

fun PulseExtendedColors.withAppAccent(accentArgb: Int?, darkTheme: Boolean): PulseExtendedColors {
    if (accentArgb == null) return this
    val accent = Color(accentArgb)
    val accentInk = if (accent.luminance() > 0.36f) Color(0xFF1A1614) else Color(0xFFFFFEFA)
    val accentSoft = lerp(cardSurface, accent, if (darkTheme) 0.24f else 0.28f)
    val accentHighlight = lerp(cardSurface, accent, if (darkTheme) 0.18f else 0.22f)
    return copy(
        yellow = accent,
        yellowSoft = accentSoft,
        yellowHighlight = accentHighlight,
        primaryFixed = accentSoft,
        primaryFixedDim = accent,
        fabContainer = accent,
        onFabContainer = accentInk,
        warningContainer = if (darkTheme) accentSoft else accent,
        onWarningContainer = if (darkTheme) Color(0xFFF7F2EA) else accentInk,
        warningAccent = if (darkTheme) accent else borderInk
    )
}
