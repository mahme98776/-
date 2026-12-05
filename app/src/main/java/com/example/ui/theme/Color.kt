package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Signature Olive-Obsidian & Antique Gold Brand Tokens (matching Rattel Mockup)
val OliveGoldPrimary = Color(0xFFD6B978)
val OliveGoldSoft = Color(0xFFC8A85A)
val OliveGoldBorder = Color(0xFF7D6E45)
val GoldAccent = Color(0xFFD6B978)
val GoldContainer = Color(0xFFF6EBD0)
val GoldOnContainer = Color(0xFF3E2D06)

val EmeraldPrimary = Color(0xFF3B4323)      // Deep olive-forest primary on Sunny mode
val EmeraldLight = Color(0xFF535E33)
val EmeraldContainerLight = Color(0xFFE7E2CE)
val EmeraldOnContainer = Color(0xFF232814)
val EmeraldDarkSecondary = Color(0xFFD6B978)
val GoldDarkPrimary = Color(0xFFD6B978)

// Mode 1: النمط الليلي (High-Contrast Calm Obsidian Night Mode)
val NightBackground = Color(0xFF14180E)
val NightSurface = Color(0xFF212617)
val NightSurfaceVariant = Color(0xFF2E3521)
val NightTopBar = Color(0xFF1C2014)
val NightInk = Color(0xFFF7F4E9)
val NightMutedInk = Color(0xFFC5C0AC)
val MushafPaperNight = Color(0xFF15190F)
val AyahHighlightNight = Color(0xFF3E331A)

// Mode 2: النمط الشمسي الهادئ (Calm High-Contrast Daylight Paper)
val SunnyBackground = Color(0xFFF6F1E2)
val SunnySurface = Color(0xFFFBF8EE)
val SunnySurfaceVariant = Color(0xFFECE4CE)
val SunnyInk = Color(0xFF11130D)
val SunnyMutedInk = Color(0xFF47493B)
val MushafPaperSunny = Color(0xFFFBF8EE)
val AyahHighlightSunny = Color(0xFFF6DEC2)

// Modern Vivid High-Contrast Tile Accents (Senior-Friendly: Emerald, Gold, Blue, Orange)
val SeniorEmeraldTile = Color(0xFF0E7C5B)
val SeniorGoldTile = Color(0xFFB7791F)
val SeniorBlueTile = Color(0xFF1D4ED8)
val SeniorOrangeTile = Color(0xFFC2410C)
val BlueAccent = SeniorBlueTile
val OrangeAccent = SeniorOrangeTile

// Default (Light) Tajweed Palette tokens
val TajweedMadd = Color(0xFFC62828)      // المدود - أحمر
val TajweedGhunnah = Color(0xFF15803D)   // الغنة - أخضر
val TajweedQalqalah = Color(0xFF0284C7)  // القلقلة - أزرق فاتح
val TajweedTafkheem = Color(0xFF1D4ED8)  // التفخيم - أزرق
val TajweedIdgham = Color(0xFF7E22CE)    // الإدغام والإخفاء - بنفسجي
val TajweedIqlab = Color(0xFFEA580C)     // الإقلاب - برتقالي
val TajweedSilent = Color(0xFF64748B)    // ما لا يُلفظ - رمادي

data class TajweedColorPalette(
    val madd: Color,
    val ghunnah: Color,
    val qalqalah: Color,
    val tafkheem: Color,
    val idgham: Color,
    val iqlab: Color,
    val silent: Color
)

private val SunnyTajweedPalette = TajweedColorPalette(
    madd = TajweedMadd,
    ghunnah = TajweedGhunnah,
    qalqalah = TajweedQalqalah,
    tafkheem = TajweedTafkheem,
    idgham = TajweedIdgham,
    iqlab = TajweedIqlab,
    silent = TajweedSilent
)

// High-luminance palette designed specifically for Olive-Night mode so no letter ever disappears
private val NightTajweedPalette = TajweedColorPalette(
    madd = Color(0xFFFF7A7A),
    ghunnah = Color(0xFF5CE68D),
    qalqalah = Color(0xFF4CC9F0),
    tafkheem = Color(0xFF7BB3FF),
    idgham = Color(0xFFC792EA),
    iqlab = Color(0xFFFFA94D),
    silent = Color(0xFFA8A699)
)

fun tajweedPaletteFor(isNightTheme: Boolean): TajweedColorPalette {
    return if (isNightTheme) NightTajweedPalette else SunnyTajweedPalette
}

val TextPresets = listOf(
    "حبر كلاسيكي" to "#191B14",
    "بني دافئ" to "#6B3E26",
    "زمردي" to "#0E7C5B",
    "أزرق نيلي" to "#0284C7",
    "ذهبي" to "#E0B44C",
    "عاجي مضيء" to "#F4EFE0"
)

val BackgroundPresets = listOf(
    "عاجي موحد" to "#FAF7EE",
    "أبيض نقي" to "#FFFFFF",
    "ورق دافئ" to "#F3EBD8",
    "نعناع هادئ" to "#EDF3EE",
    "زيتوني ليلي" to "#181C11",
    "أوليد عميق" to "#111315"
)
