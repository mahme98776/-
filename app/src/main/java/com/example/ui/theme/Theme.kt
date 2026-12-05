package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

// Strictly TWO background schemes: النمط الشمسي ("light") & النمط الليلي ("night")
private val RattelSunnyScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFFFBF8EE),
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldAccent,
    onSecondary = Color(0xFF281B00),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    outline = OliveGoldBorder,
    outlineVariant = Color(0xFFD6C89E),
    background = SunnyBackground,
    onBackground = SunnyInk,
    surface = SunnySurface,
    onSurface = SunnyInk,
    surfaceVariant = SunnySurfaceVariant,
    onSurfaceVariant = SunnyMutedInk
)

private val RattelNightScheme = darkColorScheme(
    primary = OliveGoldPrimary,
    onPrimary = Color(0xFF1F1908),
    primaryContainer = Color(0xFF394025),
    onPrimaryContainer = Color(0xFFF4E6C0),
    secondary = OliveGoldSoft,
    onSecondary = Color(0xFF211A06),
    secondaryContainer = Color(0xFF423A20),
    onSecondaryContainer = Color(0xFFF6EBD0),
    outline = OliveGoldBorder,
    outlineVariant = Color(0xFF564D31),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightMutedInk
)

fun normalizeThemeId(themeId: String): String {
    return if (themeId == "night" || themeId == "dark") "night" else "light"
}

fun isNightThemeId(themeId: String): Boolean = normalizeThemeId(themeId) == "night"

fun parseHexColorOrNull(hex: String): Color? {
    if (hex.isBlank()) return null
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05f) / (lo + 0.05f)
}

/**
 * Keeps the user's chosen font color unchanged whenever readable, and smoothly boosts
 * contrast (preserving hue) only when it would otherwise blend into the reading paper.
 */
fun resolveReadableFontColor(candidate: Color?, surfaceBg: Color, fallback: Color): Color {
    if (candidate == null) return fallback
    if (contrastRatio(candidate, surfaceBg) >= 2.2f) return candidate
    val isDarkBg = surfaceBg.luminance() < 0.5f
    val target = if (isDarkBg) Color(0xFFF5F5F4) else Color(0xFF191B14)
    var adjusted = candidate
    for (step in 1..10) {
        adjusted = androidx.compose.ui.graphics.lerp(candidate, target, step / 10f)
        if (contrastRatio(adjusted, surfaceBg) >= 2.6f) return adjusted
    }
    return fallback
}

@Composable
fun RattelTheme(
    themeId: String = "light",
    customBgHex: String = "",
    customTextHex: String = "",
    fontFamilyId: String = "amiri_quran",
    seniorLowVisionMode: Boolean = true,
    ultraBatteryOledMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val customBg = if (ultraBatteryOledMode) Color.Black else parseHexColorOrNull(customBgHex)
    val isNight = if (ultraBatteryOledMode) {
        true
    } else if (customBg != null) {
        customBg.luminance() < 0.5f
    } else {
        isNightThemeId(themeId)
    }
    val baseScheme = if (isNight) RattelNightScheme else RattelSunnyScheme

    // Single unified canvas background across all screens, bars, and cards
    val unifiedBg = customBg ?: if (isNight) MushafPaperNight else MushafPaperSunny
    val unifiedSurfaceVariant = when {
        ultraBatteryOledMode -> Color(0xFF0A0A0A)
        else -> {
            val blendTarget = if (isNight) Color.White else Color.Black
            androidx.compose.ui.graphics.lerp(unifiedBg, blendTarget, 0.04f)
        }
    }

    val safeText = when {
        ultraBatteryOledMode -> Color(0xFFFAFAFA)
        else -> resolveReadableFontColor(
            candidate = parseHexColorOrNull(customTextHex),
            surfaceBg = unifiedBg,
            fallback = if (seniorLowVisionMode && !isNight && customBg == null) Color(0xFF0D0E09) else baseScheme.onBackground
        )
    }
    val safeMutedText = when {
        ultraBatteryOledMode -> Color(0xFFDCD7CC)
        parseHexColorOrNull(customTextHex) != null -> safeText.copy(alpha = 0.78f)
        else -> baseScheme.onSurfaceVariant
    }

    val finalScheme = baseScheme.copy(
        background = unifiedBg,
        surface = unifiedBg,
        surfaceVariant = unifiedSurfaceVariant,
        surfaceContainerLowest = unifiedBg,
        surfaceContainerLow = unifiedBg,
        surfaceContainer = unifiedBg,
        surfaceContainerHigh = unifiedBg,
        surfaceContainerHighest = unifiedSurfaceVariant,
        surfaceTint = Color.Transparent,
        onBackground = safeText,
        onSurface = safeText,
        onSurfaceVariant = safeMutedText
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalUnifiedQuranFont provides quranFontFamilyFor(fontFamilyId)
    ) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = Typography,
            content = content
        )
    }
}
