package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BackgroundPresets
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalUnifiedQuranFont
import com.example.ui.theme.MushafPaperNight
import com.example.ui.theme.MushafPaperSunny
import com.example.ui.theme.NightInk
import com.example.ui.theme.SunnyInk
import com.example.ui.theme.TextPresets
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.resolveReadableFontColor
import java.util.Locale
import kotlin.math.pow

@Composable
fun FontColorSpectrumBar(
    currentColorHex: String,
    onSelectColorHex: (String) -> Unit,
    customBgHex: String = "",
    modifier: Modifier = Modifier
) {
    val spectrumColors = remember {
        listOf(
            Color(0xFF1A1D1B), // أسود فحمي
            Color(0xFF6B3E26), // بني دافئ
            Color(0xFF0E7C5B), // زمردي
            Color(0xFF0284C7), // أزرق نيلي
            Color(0xFF8B5CF6), // بنفسجي ملكي
            Color(0xFFDC2626), // قرمزي
            Color(0xFFE0B44C), // ذهبي مشرق
            Color(0xFFFBF8EE)  // عاجي مضيء
        )
    }

    val isNightTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paperBg = parseHexColorOrNull(customBgHex)
        ?: if (isNightTheme) MushafPaperNight else MushafPaperSunny
    val isDarkPaper = paperBg.luminance() < 0.5f
    val fallbackInk = if (isDarkPaper) NightInk else SunnyInk

    var isActivelyDragging by remember { mutableStateOf(false) }
    var sliderPos by remember {
        mutableFloatStateOf(
            findClosestGradientPosition(
                colors = spectrumColors,
                target = parseHexColorOrNull(currentColorHex) ?: fallbackInk
            )
        )
    }

    LaunchedEffect(currentColorHex, isNightTheme, customBgHex) {
        if (!isActivelyDragging) {
            val targetColor = parseHexColorOrNull(currentColorHex) ?: fallbackInk
            sliderPos = findClosestGradientPosition(spectrumColors, targetColor)
        }
    }

    val rawSelectedColor = parseHexColorOrNull(currentColorHex)
    val previewColor = remember(rawSelectedColor, paperBg, fallbackInk) {
        resolveReadableFontColor(rawSelectedColor, paperBg, fallbackInk)
    }

    val unifiedQuranFont = LocalUnifiedQuranFont.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Text(
                    text = "شريط تغيير لون الخط",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (currentColorHex.isNotBlank()) {
                TextButton(
                    onClick = {
                        isActivelyDragging = false
                        onSelectColorHex("")
                    },
                    modifier = Modifier.testTag("reset_font_color_button")
                ) {
                    Text("افتراضي")
                }
            }
        }

        // Force LTR on the gradient+Slider container so slider 0f..1f matches Brush.horizontalGradient pixel-for-pixel
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(spectrumColors))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                )
                Slider(
                    value = sliderPos,
                    onValueChange = { pos ->
                        isActivelyDragging = true
                        sliderPos = pos
                        val chosen = interpolateGradientColor(spectrumColors, pos)
                        val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and chosen.toArgb())
                        onSelectColorHex(hex)
                    },
                    onValueChangeFinished = {
                        isActivelyDragging = false
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("font_color_spectrum_slider")
                )
            }
        }

        // Instant sample preview on current paper background
        Surface(
            color = paperBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
        ) {
            Text(
                text = "﴿بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ﴾",
                fontFamily = unifiedQuranFont,
                fontSize = 20.sp,
                color = previewColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextPresets.forEach { (_, hex) ->
                val swatch = parseHexColorOrNull(hex) ?: Color.Black
                val selected = currentColorHex.equals(hex, ignoreCase = true)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            isActivelyDragging = false
                            sliderPos = findClosestGradientPosition(spectrumColors, swatch)
                            onSelectColorHex(hex)
                        }
                        .testTag("font_color_preset_${hex.removePrefix("#").lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun BackgroundColorControlBar(
    currentBgHex: String,
    onSelectBgHex: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgSpectrumColors = remember {
        listOf(
            Color(0xFFFFFFFF), // أبيض نقي
            Color(0xFFFAF7EE), // عاجي موحد
            Color(0xFFF3EBD8), // ورق دافئ
            Color(0xFFEAF2EC), // أخضر هادئ
            Color(0xFF282E1C), // زيتوني متوسط
            Color(0xFF181C11), // زيتوني ليلي
            Color(0xFF111315)  // أوليد داكن
        )
    }

    val isNightTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fallbackBg = if (isNightTheme) MushafPaperNight else MushafPaperSunny
    val activeBgColor = parseHexColorOrNull(currentBgHex) ?: fallbackBg

    var isActivelyDragging by remember { mutableStateOf(false) }
    var sliderPos by remember {
        mutableFloatStateOf(
            findClosestGradientPosition(
                colors = bgSpectrumColors,
                target = activeBgColor
            )
        )
    }

    LaunchedEffect(currentBgHex, isNightTheme) {
        if (!isActivelyDragging) {
            val targetColor = parseHexColorOrNull(currentBgHex) ?: fallbackBg
            sliderPos = findClosestGradientPosition(bgSpectrumColors, targetColor)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(activeBgColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Text(
                    text = "شريط تغيير الخلفية",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (currentBgHex.isNotBlank()) {
                TextButton(
                    onClick = {
                        isActivelyDragging = false
                        onSelectBgHex("")
                    },
                    modifier = Modifier.testTag("reset_bg_color_button")
                ) {
                    Text("افتراضي")
                }
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(bgSpectrumColors))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                )
                Slider(
                    value = sliderPos,
                    onValueChange = { pos ->
                        isActivelyDragging = true
                        sliderPos = pos
                        val chosen = interpolateGradientColor(bgSpectrumColors, pos)
                        val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and chosen.toArgb())
                        onSelectBgHex(hex)
                    },
                    onValueChangeFinished = {
                        isActivelyDragging = false
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.secondary,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bg_color_spectrum_slider")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackgroundPresets.forEach { (label, hex) ->
                val swatch = parseHexColorOrNull(hex) ?: fallbackBg
                val selected = currentBgHex.equals(hex, ignoreCase = true)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                isActivelyDragging = false
                                sliderPos = findClosestGradientPosition(bgSpectrumColors, swatch)
                                onSelectBgHex(hex)
                            }
                            .testTag("bg_color_preset_${hex.removePrefix("#").lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                    Text(
                        text = label.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun findClosestGradientPosition(colors: List<Color>, target: Color): Float {
    var bestPos = 0.5f
    var bestDist = Float.MAX_VALUE
    val steps = 80
    for (i in 0..steps) {
        val frac = i / steps.toFloat()
        val c = interpolateGradientColor(colors, frac)
        val d = (c.red - target.red).pow(2) +
            (c.green - target.green).pow(2) +
            (c.blue - target.blue).pow(2)
        if (d < bestDist) {
            bestDist = d
            bestPos = frac
        }
    }
    return bestPos
}

private fun interpolateGradientColor(colors: List<Color>, fraction: Float): Color {
    val clamped = fraction.coerceIn(0f, 1f)
    if (colors.size <= 1) return colors.firstOrNull() ?: Color.Black
    val scaled = clamped * (colors.size - 1)
    val index = scaled.toInt().coerceIn(0, colors.size - 2)
    val localFrac = scaled - index
    val start = colors[index]
    val end = colors[index + 1]
    return Color(
        red = start.red + (end.red - start.red) * localFrac,
        green = start.green + (end.green - start.green) * localFrac,
        blue = start.blue + (end.blue - start.blue) * localFrac,
        alpha = 1f
    )
}
