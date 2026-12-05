package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OliveGoldBorder

@Composable
fun RattelWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary
) {
    Text(
        text = "رتّل",
        fontFamily = AmiriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        color = color,
        modifier = modifier
    )
}

/**
 * Calm background placeholder (kept free of distracting patterns for unified senior readability).
 */
@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    tint: Color = GoldAccent,
    alpha: Float = 0.11f
) {
    Spacer(modifier = modifier)
}

@Composable
fun GoldFramedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = MaterialTheme.colorScheme.background,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
    showPattern: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun OrnamentalSurahHeaderBanner(
    surahName: String,
    ayahCountArabic: String,
    isMeccan: Boolean,
    showBasmala: Boolean,
    quranFont: FontFamily,
    lineHeight: TextUnit,
    pagePaperTextColor: Color,
    isNightTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val bannerBg = if (isNightTheme) Color(0xFF282E1C) else Color(0xFFF3ECD7)
    val bannerTitleColor = if (isNightTheme) GoldAccent else Color(0xFF2C3419)
    val borderTint = if (isNightTheme) GoldAccent.copy(alpha = 0.72f) else Color(0xFFB38E3B)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = bannerBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.3.dp, borderTint, RoundedCornerShape(14.dp))
                .padding(3.dp)
                .border(0.7.dp, borderTint.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IslamicMedallionDot(tint = borderTint)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "سُورَةُ $surahName",
                        fontFamily = AmiriFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = bannerTitleColor
                    )
                    Text(
                        text = "${if (isMeccan) "مكية" else "مدنية"} • $ayahCountArabic آية",
                        style = MaterialTheme.typography.labelSmall,
                        color = bannerTitleColor.copy(alpha = 0.78f)
                    )
                }
                IslamicMedallionDot(tint = borderTint)
            }
        }

        if (showBasmala) {
            Text(
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                fontFamily = quranFont,
                fontSize = 22.sp,
                lineHeight = lineHeight,
                color = pagePaperTextColor,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl)
            )
        }
    }
}

@Composable
private fun IslamicMedallionDot(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.44f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(path, color = tint, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(color = tint, radius = r * 0.35f, center = Offset(cx, cy))
    }
}
