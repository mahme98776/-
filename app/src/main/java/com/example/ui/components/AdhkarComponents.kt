package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer

@Composable
fun AdhkarDailyProgressCard(
    sectionTitle: String,
    completedCount: Int,
    totalCount: Int,
    totalDailyTasbihat: Int,
    hasResettableProgress: Boolean,
    onResetSection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = if (totalCount > 0) (completedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(targetValue = fraction, label = "adhkar_progress")
    val allCompleted = totalCount > 0 && completedCount == totalCount

    GoldFramedCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        showPattern = true
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = if (allCompleted) {
                            "تم إتمام جميع أذكار هذا القسم اليوم — تقبّل الله منك"
                        } else {
                            "أُنجز $completedCount من $totalCount ذكرًا • مجموع تسبيحات اليوم: $totalDailyTasbihat"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                        color = if (allCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasResettableProgress) {
                    TextButton(
                        onClick = onResetSection,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("adhkar_reset_category")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تصفير عداد القسم",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصفير القسم")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedFraction },
                color = if (allCompleted) MaterialTheme.colorScheme.primary else GoldAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun AdhkarCategoryStrip(
    categories: List<DhikrCategory>,
    selectedCatId: String,
    favoriteCount: Int,
    counts: Map<String, Int>,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "favorites") {
            FilterChip(
                selected = selectedCatId == "favorites",
                onClick = { onSelectCategory("favorites") },
                leadingIcon = {
                    Icon(
                        imageVector = if (selectedCatId == "favorites") Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = "المفضلة ($favoriteCount)",
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl)
                    )
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adhkar_chip_favorites")
            )
        }
        items(categories, key = { it.id }) { cat ->
            val doneInCat = cat.items.count { (counts[it.id] ?: 0) >= it.targetCount }
            val allDone = cat.items.isNotEmpty() && doneInCat == cat.items.size
            FilterChip(
                selected = selectedCatId == cat.id,
                onClick = { onSelectCategory(cat.id) },
                leadingIcon = if (allDone) {
                    {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                label = {
                    Text(
                        text = "${cat.titleArabic} ($doneInCat/${cat.items.size})",
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl)
                    )
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adhkar_chip_${cat.id}")
            )
        }
    }
}

@Composable
fun AdhkarSearchAndFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onlyIncomplete: Boolean,
    onToggleOnlyIncomplete: () -> Unit,
    visibleCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = {
                Text(
                    "ابحث في جميع الأذكار (مثال: الكرسي، سيد الاستغفار، السفر...)",
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl)
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("adhkar_search_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = onlyIncomplete,
                onClick = onToggleOnlyIncomplete,
                label = { Text("غير المنجزة فقط") },
                modifier = Modifier
                    .height(40.dp)
                    .testTag("adhkar_filter_incomplete")
            )
            Text(
                text = "المعروض: $visibleCount ذكرًا",
                style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("adhkar_visible_count")
            )
        }
    }
}

@Composable
fun EnhancedDhikrCard(
    categoryTitle: String,
    showCategoryBadge: Boolean,
    dhikr: DhikrItem,
    currentCount: Int,
    isFavorite: Boolean,
    onTapTasbih: () -> Unit,
    onResetCount: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = currentCount >= dhikr.targetCount
    val progressFraction = (currentCount.toFloat() / dhikr.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = progressFraction, label = "dhikr_item_progress")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showCategoryBadge) {
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = categoryTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (done) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "تم بحمد الله ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = dhikr.reference,
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("dhikr_copy_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ الذكر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("dhikr_share_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة الذكر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("dhikr_fav_${dhikr.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "حفظ في المفضلة",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = dhikr.text,
                fontFamily = AmiriFontFamily,
                fontSize = 21.sp,
                lineHeight = 36.sp,
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = dhikr.fadl.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "فضله: ${dhikr.fadl}",
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (done) MaterialTheme.colorScheme.primary else GoldAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTapTasbih,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dhikr_tap_${dhikr.id}")
                ) {
                    Text(
                        text = if (done) {
                            "مكتمل ($currentCount / ${dhikr.targetCount}) ✓"
                        } else {
                            "تسبيح ($currentCount / ${dhikr.targetCount})"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onResetCount,
                    enabled = currentCount > 0,
                    modifier = Modifier.testTag("dhikr_reset_${dhikr.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "إعادة تعيين العداد"
                    )
                }
            }
        }
    }
}
