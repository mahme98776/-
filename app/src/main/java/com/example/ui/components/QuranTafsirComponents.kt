package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.room.StructuredTafsirRecord
import com.example.data.local.room.TafsirAndIrabFormatter
import com.example.data.model.AyahData
import com.example.data.model.SurahMeta
import com.example.data.model.TafsirDisplayMode
import com.example.ui.theme.AmiriFontFamily

internal fun formatArabicIndicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

/**
 * Horizontal scrollable carousel of all 114 Surahs synchronized with the active reading position.
 */
@Composable
fun SurahQuickScrollBar(
    surahs: List<SurahMeta>,
    activeSurahNumber: Int,
    onSelectSurah: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeSurahNumber, surahs.size) {
        val targetIndex = surahs.indexOfFirst { it.number == activeSurahNumber }
        if (targetIndex >= 0) {
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (targetIndex !in visibleIndices) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .testTag("surah_quick_strip"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(surahs, key = { it.number }) { surah ->
            val isSelected = surah.number == activeSurahNumber
            val borderWidth by animateDpAsState(
                targetValue = if (isSelected) 1.5.dp else 0.75.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "surah_chip_border"
            )
            val containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
            val borderColor = if (isSelected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
            val titleColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Surface(
                color = containerColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(borderWidth, borderColor),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .semantics {
                        selected = isSelected
                        contentDescription = "سورة ${surah.arabicName}، ${surah.ayahCount} آية"
                    }
                    .clickable(role = Role.Tab) { onSelectSurah(surah.number) }
                    .testTag("surah_strip_item_${surah.number}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surface
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatArabicIndicDigits(surah.number),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = surah.arabicName,
                            fontFamily = AmiriFontFamily,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1
                        )
                        Text(
                            text = "${if (surah.isMeccan) "مكية" else "مدنية"} • ${formatArabicIndicDigits(surah.ayahCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact dual reading-mode toggle bar placed directly in the reader chrome so users can
 * immediately jump between full Mushaf pages and continuous Surah-scrollable Ayah+Tafsir views.
 */
@Composable
fun ReaderReadingModeBar(
    isMushafMode: Boolean,
    tafsirMode: TafsirDisplayMode,
    onToggleMushafMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModePillButton(
            selected = isMushafMode,
            icon = Icons.AutoMirrored.Filled.MenuBook,
            label = "المصحف الشريف",
            onClick = { onToggleMushafMode(true) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_mode_mushaf")
        )
        ModePillButton(
            selected = !isMushafMode,
            icon = Icons.Default.AutoStories,
            label = if (isMushafMode) "الآيات والتفسيران" else "الآيات (${tafsirMode.shortChipLabel()})",
            onClick = { onToggleMushafMode(false) },
            modifier = Modifier
                .weight(1f)
                .testTag("top_mode_ayah_tafsir")
        )
    }
}

@Composable
private fun ModePillButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val border = if (selected) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (selected) 1.4.dp else 0.75.dp, border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.secondary else contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive 3-state selector for the two accredited Tafsir views:
 * 1) المختصر في تفسير القرآن الكريم
 * 2) التفسير الميسر
 * 3) مقارنة التفسيرين معًا (Dual View)
 */
@Composable
fun SegmentedTafsirModeBar(
    selectedMode: TafsirDisplayMode,
    onSelectMode: (TafsirDisplayMode) -> Unit,
    tagPrefix: String = "inline_tafsir_mode",
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TafsirDisplayMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                val icon = when (mode) {
                    TafsirDisplayMode.MUKHTASAR -> Icons.AutoMirrored.Filled.MenuBook
                    TafsirDisplayMode.MUYASSAR -> Icons.Default.AutoStories
                    TafsirDisplayMode.BOTH -> Icons.AutoMirrored.Filled.CompareArrows
                }
                val bgColor = if (isSelected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                }
                val textColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f))
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics {
                            selected = isSelected
                            contentDescription = mode.labelArabic
                        }
                        .clickable(role = Role.Tab) { onSelectMode(mode) }
                        .testTag("${tagPrefix}_${mode.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.secondary else textColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = mode.shortChipLabel(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun TafsirDisplayMode.shortChipLabel(): String = when (this) {
    TafsirDisplayMode.MUKHTASAR -> "المختصر"
    TafsirDisplayMode.MUYASSAR -> "الميسّر"
    TafsirDisplayMode.BOTH -> "التفسيران معًا"
}

/**
 * Renders one or both accredited Tafsir views (المختصر & الميسر) for a Quran Ayah.
 * Adapts to wider screens (>= 540.dp) by showing both Tafsirs side-by-side in Dual View.
 */
@Composable
fun DualTafsirViewContent(
    ayah: AyahData,
    tafsirMode: TafsirDisplayMode,
    studyTafsirs: List<StructuredTafsirRecord> = emptyList(),
    modifier: Modifier = Modifier
) {
    val mukhtasarText = studyTafsirs.firstOrNull {
        it.sourceId == TafsirAndIrabFormatter.SOURCE_MUKHTASAR
    }?.formattedText?.takeIf { it.isNotBlank() } ?: ayah.tafsirMukhtasar

    val muyassarText = studyTafsirs.firstOrNull {
        it.sourceId == TafsirAndIrabFormatter.SOURCE_MUYASSAR
    }?.formattedText?.takeIf { it.isNotBlank() } ?: ayah.tafsirMuyassar

    AnimatedContent(
        targetState = tafsirMode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "tafsir_mode_content",
        modifier = modifier.fillMaxWidth()
    ) { mode ->
        when (mode) {
            TafsirDisplayMode.MUKHTASAR -> {
                val displayText = mukhtasarText.ifBlank { muyassarText }
                val isFallback = mukhtasarText.isBlank() && muyassarText.isNotBlank()
                if (displayText.isNotBlank()) {
                    TafsirSourceCard(
                        title = if (isFallback) "التفسير الميسر" else "المختصر في تفسير القرآن الكريم",
                        badgeText = "التفسير الأول",
                        bodyText = displayText,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        accentColor = MaterialTheme.colorScheme.primary,
                        bodyTextColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tafsir_card_mukhtasar_${ayah.surahNumber}_${ayah.ayahNumber}")
                    )
                }
            }

            TafsirDisplayMode.MUYASSAR -> {
                val displayText = muyassarText.ifBlank { mukhtasarText }
                val isFallback = muyassarText.isBlank() && mukhtasarText.isNotBlank()
                if (displayText.isNotBlank()) {
                    TafsirSourceCard(
                        title = if (isFallback) "المختصر في تفسير القرآن الكريم" else "التفسير الميسر",
                        badgeText = "التفسير الثاني",
                        bodyText = displayText,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        accentColor = MaterialTheme.colorScheme.secondary,
                        bodyTextColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tafsir_card_muyassar_${ayah.surahNumber}_${ayah.ayahNumber}")
                    )
                }
            }

            TafsirDisplayMode.BOTH -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 540.dp && mukhtasarText.isNotBlank() && muyassarText.isNotBlank()
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                TafsirSourceCard(
                                    title = "المختصر في تفسير القرآن الكريم",
                                    badgeText = "١ • المختصر",
                                    bodyText = mukhtasarText,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    bodyTextColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tafsir_card_mukhtasar_${ayah.surahNumber}_${ayah.ayahNumber}")
                                )
                                TafsirSourceCard(
                                    title = "التفسير الميسر",
                                    badgeText = "٢ • الميسّر",
                                    bodyText = muyassarText,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    bodyTextColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tafsir_card_muyassar_${ayah.surahNumber}_${ayah.ayahNumber}")
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (mukhtasarText.isNotBlank()) {
                                    TafsirSourceCard(
                                        title = "المختصر في تفسير القرآن الكريم",
                                        badgeText = "١ • المختصر",
                                        bodyText = mukhtasarText,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        bodyTextColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tafsir_card_mukhtasar_${ayah.surahNumber}_${ayah.ayahNumber}")
                                    )
                                }
                                if (muyassarText.isNotBlank()) {
                                    TafsirSourceCard(
                                        title = "التفسير الميسر",
                                        badgeText = "٢ • الميسّر",
                                        bodyText = muyassarText,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        bodyTextColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tafsir_card_muyassar_${ayah.surahNumber}_${ayah.ayahNumber}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirSourceCard(
    title: String,
    badgeText: String,
    bodyText: String,
    containerColor: Color,
    accentColor: Color,
    bodyTextColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = CircleShape
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = TextDirection.Rtl,
                    lineHeight = 23.sp
                ),
                color = bodyTextColor,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
