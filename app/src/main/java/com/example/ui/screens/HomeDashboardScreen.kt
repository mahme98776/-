package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranSeedData
import com.example.data.model.ReadingProgress
import com.example.ui.components.RattelWordmark
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeAccent
import com.example.ui.viewmodel.RattelTab

private data class SeniorHomeTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Senior-Friendly Unified Main Home Screen (الرئيسية المبسّطة الموحّدة):
 * - Pure unified background & unified font color across header and every cube
 * - Responsive 2x3 Cube Grid (1 column < 340dp):
 *   1. القرآن الكريم (آخر موضع قراءة)
 *   2. الفهرس (السور ١١٤ والأجزاء ٣٠)
 *   3. البحث (كتابة أو بالميكروفون)
 *   4. التأمل (التفكر في ملكوت الله)
 *   5. السنن والأحاديث (الرواتب والمكتبة الصحيحة)
 *   6. الإعدادات (الخط، الخلفية، الصوت، والمزيد)
 */
@Composable
fun HomeDashboardScreen(
    progress: ReadingProgress,
    onContinueReading: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenTab: (RattelTab) -> Unit
) {
    val lastSurahMeta = remember(progress.lastSurahNumber) {
        QuranSeedData.allSurahs.firstOrNull { it.number == progress.lastSurahNumber.toInt() }
            ?: QuranSeedData.allSurahs.first()
    }

    val tiles = remember(progress, lastSurahMeta, onContinueReading, onOpenTab) {
        listOf(
            SeniorHomeTileData(
                title = "القرآن الكريم",
                subtitle = "متابعة: ${lastSurahMeta.arabicName} • ص ${progress.lastPageNumber}",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                accentColor = EmeraldPrimary,
                testTag = "home_tile_quran",
                onClick = {
                    onContinueReading(
                        progress.lastSurahNumber.toInt().coerceIn(1, 114),
                        progress.lastAyahNumber.toInt().coerceAtLeast(1)
                    )
                }
            ),
            SeniorHomeTileData(
                title = "الفهرس",
                subtitle = "السور والأجزاء والصفحات",
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                accentColor = GoldAccent,
                testTag = "home_tile_index",
                onClick = { onOpenTab(RattelTab.INDEX) }
            ),
            SeniorHomeTileData(
                title = "البحث",
                subtitle = "كتابة أو بالميكروفون",
                icon = Icons.Default.Search,
                accentColor = BlueAccent,
                testTag = "home_tile_search",
                onClick = { onOpenTab(RattelTab.SEARCH) }
            ),
            SeniorHomeTileData(
                title = "التأمل",
                subtitle = "في ملكوت الله وآياته",
                icon = Icons.Default.AutoAwesome,
                accentColor = EmeraldPrimary,
                testTag = "home_tile_contemplation",
                onClick = { onOpenTab(RattelTab.CONTEMPLATION) }
            ),
            SeniorHomeTileData(
                title = "السنن والأحاديث",
                subtitle = "السنن الرواتب والحديث",
                icon = Icons.Default.Verified,
                accentColor = GoldAccent,
                testTag = "home_tile_sunnah_hadith",
                onClick = { onOpenTab(RattelTab.SUNNAH_HADITH) }
            ),
            SeniorHomeTileData(
                title = "الإعدادات",
                subtitle = "الخط، الخلفية، والصوت",
                icon = Icons.Default.Settings,
                accentColor = OrangeAccent,
                testTag = "home_tile_settings",
                onClick = { onOpenTab(RattelTab.SETTINGS) }
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RattelWordmark(color = MaterialTheme.colorScheme.onBackground)
                Text(
                    text = "المصحف الميسّر • بدون إنترنت",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val useTwoColumns = maxWidth >= 340.dp
            val isWideTablet = maxWidth >= 600.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_cubes_list"),
                contentPadding = PaddingValues(
                    horizontal = if (isWideTablet) 32.dp else 16.dp,
                    vertical = 18.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (useTwoColumns) {
                    val rows = tiles.chunked(2)
                    items(rows.size) { rowIdx ->
                        val rowTiles = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SeniorHomeCubeTile(
                                data = rowTiles[0],
                                modifier = Modifier.weight(1f)
                            )
                            if (rowTiles.size > 1) {
                                SeniorHomeCubeTile(
                                    data = rowTiles[1],
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(tiles.size) { idx ->
                        SeniorHomeCubeTile(
                            data = tiles[idx],
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SeniorHomeCubeTile(
    data: SeniorHomeTileData,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 166.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = data.onClick)
            .testTag(data.testTag),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(data.accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Text(
                text = data.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = data.subtitle,
                fontSize = 18.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.80f),
                textAlign = TextAlign.Center
            )
        }
    }
}
