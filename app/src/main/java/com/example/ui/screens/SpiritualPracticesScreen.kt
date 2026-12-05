package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalOfflineStore
import com.example.data.local.QuranSeedData
import com.example.data.local.SpiritualSeedData
import com.example.data.local.room.FavoriteAzkarEntity
import com.example.data.model.AyahBookmark
import com.example.data.model.AyahData
import com.example.data.model.DhikrItem
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.widget.AdhkarWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdhkarView(
    favoriteIds: Set<String> = emptySet(),
    favoriteItems: List<FavoriteAzkarEntity> = emptyList(),
    onToggleFavorite: (categoryId: String, categoryTitleArabic: String, dhikr: DhikrItem) -> Unit = { _, _, _ -> },
    volumeKeyTasbihEnabled: Boolean = false,
    onToggleVolumeKeyTasbih: (Boolean) -> Unit = {},
    externalVolumePulse: Int = 0,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val offlineStore = remember(context) { LocalOfflineStore(context) }
    var selectedCatId by remember { mutableStateOf(SpiritualSeedData.adhkarCategories.firstOrNull()?.id ?: "morning") }
    var searchQuery by remember { mutableStateOf("") }
    var onlyIncomplete by remember { mutableStateOf(false) }
    val counts = remember {
        mutableStateMapOf<String, Int>().apply {
            putAll(offlineStore.loadDailyAdhkarCounts())
        }
    }

    val showingFavorites = selectedCatId == "favorites"
    val isSearching = searchQuery.isNotBlank()
    val category = SpiritualSeedData.adhkarCategories.firstOrNull { it.id == selectedCatId }
        ?: SpiritualSeedData.adhkarCategories.first()

    val baseItems = remember(showingFavorites, isSearching, favoriteItems, category) {
        when {
            isSearching -> {
                val allFromCategories = SpiritualSeedData.adhkarCategories.flatMap { cat ->
                    cat.items.map { Triple(cat.id, cat.titleArabic, it) }
                }
                val favExtras = favoriteItems
                    .filter { fav -> allFromCategories.none { it.third.id == fav.dhikrId } }
                    .map { fav ->
                        Triple(
                            fav.categoryId,
                            fav.categoryTitleArabic,
                            DhikrItem(fav.dhikrId, fav.text, fav.reference, fav.targetCount)
                        )
                    }
                allFromCategories + favExtras
            }
            showingFavorites -> {
                val knownFadlById = SpiritualSeedData.adhkarCategories
                    .flatMap { it.items }
                    .associate { it.id to it.fadl }
                favoriteItems.map { fav ->
                    Triple(
                        fav.categoryId,
                        fav.categoryTitleArabic,
                        DhikrItem(
                            id = fav.dhikrId,
                            text = fav.text,
                            reference = fav.reference,
                            targetCount = fav.targetCount,
                            fadl = knownFadlById[fav.dhikrId].orEmpty()
                        )
                    )
                }
            }
            else -> category.items.map { Triple(category.id, category.titleArabic, it) }
        }
    }

    val visibleItems = remember(baseItems, searchQuery, onlyIncomplete, counts.toMap()) {
        val normQuery = com.example.data.local.ContemplationMiraclesData.normalizeArabicForSearch(searchQuery)
        baseItems.filter { (_, catTitle, dhikr) ->
            val matchQuery = if (normQuery.isBlank()) {
                true
            } else {
                val haystack = com.example.data.local.ContemplationMiraclesData.normalizeArabicForSearch(
                    "${dhikr.text} ${dhikr.reference} ${dhikr.fadl} $catTitle"
                )
                normQuery.split(' ').all { token -> token.isBlank() || haystack.contains(token) }
            }
            val matchIncomplete = if (onlyIncomplete) {
                (counts[dhikr.id] ?: 0) < dhikr.targetCount
            } else {
                true
            }
            matchQuery && matchIncomplete
        }
    }

    val completedInSection = remember(baseItems, counts.toMap()) {
        baseItems.count { (_, _, dhikr) -> (counts[dhikr.id] ?: 0) >= dhikr.targetCount }
    }
    val totalDailyTasbihat = remember(counts.toMap()) {
        counts.values.sum()
    }
    val hasResettableProgress = remember(baseItems, counts.toMap()) {
        baseItems.any { (_, _, dhikr) -> (counts[dhikr.id] ?: 0) > 0 }
    }

    fun vibrateTap() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(25L)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun copyDhikr(catTitle: String, dhikr: DhikrItem) {
        val textToCopy = buildString {
            appendLine(dhikr.text)
            append("(${dhikr.reference}")
            if (dhikr.targetCount > 1) append(" • ${dhikr.targetCount} مرات")
            append(") — $catTitle")
        }
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("ذِكر من تطبيق رتّل", textToCopy))
            onNotify("تم نسخ الذكر إلى الحافظة")
        } catch (_: Exception) {
            onNotify("تعذّر نسخ الذكر على هذا الجهاز")
        }
    }

    fun shareDhikr(catTitle: String, dhikr: DhikrItem) {
        val shareText = buildString {
            appendLine("📿 $catTitle")
            appendLine(dhikr.text)
            appendLine("📚 المصدر: ${dhikr.reference}")
            if (dhikr.fadl.isNotBlank()) {
                appendLine("✨ الفضل: ${dhikr.fadl}")
            }
            if (dhikr.targetCount > 1) {
                appendLine("🔁 التكرار المستحب: ${dhikr.targetCount}")
            }
            append("— من تطبيق رتّل للقرآن الكريم")
        }
        try {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                },
                "مشاركة الذكر"
            ).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            onNotify("تعذّر فتح نافذة المشاركة على هذا الجهاز.")
        }
    }

    LaunchedEffect(externalVolumePulse) {
        if (externalVolumePulse > 0) {
            val targetTriple = visibleItems.firstOrNull { (_, _, d) -> (counts[d.id] ?: 0) < d.targetCount }
                ?: visibleItems.firstOrNull()
            if (targetTriple != null) {
                val dhikr = targetTriple.third
                val cur = counts[dhikr.id] ?: 0
                if (cur < dhikr.targetCount) {
                    val next = (cur + 1).coerceAtMost(dhikr.targetCount)
                    counts[dhikr.id] = next
                    offlineStore.saveDailyAdhkarCount(dhikr.id, next)
                    AdhkarWidgetProvider.updateAllWidgets(context)
                    vibrateTap()
                    if (next == dhikr.targetCount) onNotify("أتممت: ${dhikr.text.take(28)} ✓")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            com.example.ui.components.AdhkarDailyProgressCard(
                sectionTitle = when {
                    isSearching -> "نتائج البحث في الأذكار"
                    showingFavorites -> "الأذكار المفضلة"
                    else -> category.titleArabic
                },
                completedCount = completedInSection,
                totalCount = baseItems.size,
                totalDailyTasbihat = totalDailyTasbihat,
                hasResettableProgress = hasResettableProgress,
                onResetSection = {
                    baseItems.forEach { (_, _, dhikr) ->
                        counts[dhikr.id] = 0
                        offlineStore.saveDailyAdhkarCount(dhikr.id, 0)
                    }
                    onNotify("تم تصفير عدّاد هذا القسم")
                }
            )
        }

        item {
            com.example.ui.components.AdhkarCategoryStrip(
                categories = SpiritualSeedData.adhkarCategories,
                selectedCatId = selectedCatId,
                favoriteCount = favoriteIds.size,
                counts = counts,
                onSelectCategory = { newId ->
                    selectedCatId = newId
                    if (searchQuery.isNotBlank()) searchQuery = ""
                }
            )
        }

        item {
            com.example.ui.components.AdhkarSearchAndFilterBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onlyIncomplete = onlyIncomplete,
                onToggleOnlyIncomplete = { onlyIncomplete = !onlyIncomplete },
                visibleCount = visibleItems.size
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("التسبيح بأزرار رفع/خفض الصوت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("عدّ للذكر الحالي دون النظر للشاشة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = volumeKeyTasbihEnabled,
                        onCheckedChange = onToggleVolumeKeyTasbih,
                        modifier = Modifier.testTag("volume_tasbih_switch")
                    )
                }
            }
        }

        if (showingFavorites && favoriteItems.isEmpty() && !isSearching) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text("لا توجد أذكار محفوظة في المفضلة بعد", fontWeight = FontWeight.Bold)
                        Text(
                            "اضغط على أيقونة القلب بجانب أي ذكر لحفظه محليًا والرجوع إليه سريعًا.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (visibleItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (onlyIncomplete && !isSearching) {
                                "أحسنت! أتممت جميع الأذكار في هذا القسم اليوم"
                            } else {
                                "لا توجد أذكار مطابقة لبحثك"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                onlyIncomplete = false
                            }
                        ) {
                            Text("عرض كل الأذكار")
                        }
                    }
                }
            }
        }

        items(visibleItems, key = { "${it.first}_${it.third.id}" }) { (catId, catTitle, dhikr) ->
            val current = counts[dhikr.id] ?: 0
            val isFavorite = favoriteIds.contains(dhikr.id)
            com.example.ui.components.EnhancedDhikrCard(
                categoryTitle = catTitle,
                showCategoryBadge = showingFavorites || isSearching,
                dhikr = dhikr,
                currentCount = current,
                isFavorite = isFavorite,
                onTapTasbih = {
                    vibrateTap()
                    if (current >= dhikr.targetCount) {
                        onNotify("تم إتمام هذا الذكر اليوم — يمكنك التصفير لإعادته")
                    } else {
                        val next = (current + 1).coerceAtMost(dhikr.targetCount)
                        counts[dhikr.id] = next
                        offlineStore.saveDailyAdhkarCount(dhikr.id, next)
                        AdhkarWidgetProvider.updateAllWidgets(context)
                        if (next == dhikr.targetCount) onNotify("تقبّل الله ذكرك!")
                    }
                },
                onResetCount = {
                    counts[dhikr.id] = 0
                    offlineStore.saveDailyAdhkarCount(dhikr.id, 0)
                    AdhkarWidgetProvider.updateAllWidgets(context)
                },
                onToggleFavorite = { onToggleFavorite(catId, catTitle, dhikr) },
                onCopy = { copyDhikr(catTitle, dhikr) },
                onShare = { shareDhikr(catTitle, dhikr) }
            )
        }
        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatmaCenterView(
    profile: UserSettingsProfile,
    progress: ReadingProgress,
    onSelectPlanDays: (Long) -> Unit = {}
) {
    var selectedPlanDays by remember(profile.khatmaPlanDays) { mutableIntStateOf(profile.khatmaPlanDays.toInt()) }
    val pagesPerDay = ((604 + selectedPlanDays - 1) / selectedPlanDays.coerceAtLeast(1)).coerceAtLeast(1)
    val remainingPages = (604L - (progress.totalPagesRead % 604L)).coerceIn(1L, 604L)
    val estRemainingDays = ((remainingPages + pagesPerDay - 1) / pagesPerDay).coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("خطة الختمة الفردية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "اختر مدة الختمة المناسبة لوقتك لتحديد وردك اليومي بدقة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 15, 30, 60, 90).forEach { days ->
                            FilterChip(
                                selected = selectedPlanDays == days,
                                onClick = {
                                    selectedPlanDays = days
                                    onSelectPlanDays(days.toLong())
                                },
                                label = { Text("ختمة $days يوم") }
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "المطلوب يوميًا: $pagesPerDay صفحة لإتمام 604 صفحة.",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "المتبقي في ختمتك الحالية: $remainingPages صفحة (~$estRemainingDays يومًا على هذا المعدل).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val pct = ((progress.totalPagesRead % 604L) / 604f).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(8.dp))
                }
            }
        }

        // #43 Ramadan & Last-10-Nights Intensive Khatma & Qiyam Planner
        item {
            var qiyamGoalChecked by remember { mutableStateOf(false) }
            var duaQadrChecked by remember { mutableStateOf(false) }
            com.example.ui.components.GoldFramedCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                showPattern = true
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "برنامج العشر الأواخر والقيام المكثف",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "خطة ختمة العشر الأواخر: 3 أجزاء يوميًا (60 صفحة) موزعة 12 صفحة بعد كل صلاة مكتوبة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            selectedPlanDays = 10
                            onSelectPlanDays(10L)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("اعتماد خطة العشر الأواخر (10 أيام)")
                    }
                    Surface(
                        onClick = { qiyamGoalChecked = !qiyamGoalChecked },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ورد التهجد والقيام الليلة (100 آية أو أكثر)")
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (qiyamGoalChecked) EmeraldPrimary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Surface(
                        onClick = { duaQadrChecked = !duaQadrChecked },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دعاء ليلة القدر: اللهم إنك عفو تحب العفو فاعف عني")
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (duaQadrChecked) EmeraldPrimary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

