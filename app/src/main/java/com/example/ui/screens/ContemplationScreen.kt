package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ContemplationMiraclesData
import com.example.data.model.ContemplationCategory
import com.example.data.model.ContemplationMiracleEntry
import com.example.data.model.ContemplationStudyRecord
import com.example.data.model.MiracleItem
import com.example.data.model.MiracleSourceType
import com.example.ui.components.ContemplationSpotlightCard
import com.example.ui.components.ContemplationStudySheet
import com.example.ui.components.ContemplationStudyStatusFilter
import com.example.ui.components.EnhancedContemplationMiracleCard
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import java.util.Calendar

@Composable
fun ContemplationScreen(
    studyRecords: Map<String, ContemplationStudyRecord>,
    onSaveStudyRecord: (
        entryId: String,
        isStudied: Boolean,
        quizAnsweredCorrectly: Boolean,
        confidenceLevel: Int,
        notes: String
    ) -> Unit,
    onToggleStudied: (String) -> Unit,
    onOpenAyahInQuran: (surahNumber: Int, ayahNumber: Int, autoPlay: Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val allEntries = ContemplationMiraclesData.entries
    val allMiracleItems = ContemplationMiraclesData.miracleItems
    val entriesById = remember(allEntries) { allEntries.associateBy { it.id } }

    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = الموسوعة والإعجاز, 1 = سجل دراستي وملاحظاتي
    var selectedCategory by remember { mutableStateOf(ContemplationCategory.ALL) }
    var selectedStatusFilter by remember { mutableStateOf(ContemplationStudyStatusFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showTafakkurEssence by remember { mutableStateOf(false) }
    var spotlightOffset by remember { mutableIntStateOf(0) }
    var activeMiraclePairForStudy by remember { mutableStateOf<Pair<MiracleItem, ContemplationMiracleEntry>?>(null) }

    val studiedCount = remember(studyRecords) { studyRecords.values.count { it.isStudied } }
    val quizPassedCount = remember(studyRecords) { studyRecords.values.count { it.quizAnsweredCorrectly } }
    val notesCount = remember(studyRecords) {
        studyRecords.values.count { it.notes.isNotBlank() }
    }

    val categoryCounts = remember(allMiracleItems) {
        ContemplationCategory.entries.associateWith { cat ->
            when (cat) {
                ContemplationCategory.ALL -> allMiracleItems.size
                ContemplationCategory.QURAN_ONLY -> allMiracleItems.count { it.sourceType == MiracleSourceType.QURAN_MIRACLE }
                ContemplationCategory.SUNNAH_ONLY -> allMiracleItems.count { it.sourceType == MiracleSourceType.HADITH_MIRACLE }
                else -> allMiracleItems.count { it.category == cat }
            }
        }
    }

    val spotlightPair = remember(allMiracleItems, entriesById, spotlightOffset) {
        if (allMiracleItems.isEmpty()) null else {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val idx = (dayOfYear + spotlightOffset).mod(allMiracleItems.size)
            val item = allMiracleItems[idx]
            val entry = entriesById[item.id]
            if (entry != null) item to entry else null
        }
    }

    val filteredMiracles = remember(
        allMiracleItems,
        entriesById,
        selectedCategory,
        selectedStatusFilter,
        searchQuery,
        studyRecords
    ) {
        allMiracleItems.mapNotNull { item ->
            val backingEntry = entriesById[item.id] ?: return@mapNotNull null
            val catMatch = when (selectedCategory) {
                ContemplationCategory.ALL -> true
                ContemplationCategory.QURAN_ONLY -> item.sourceType == MiracleSourceType.QURAN_MIRACLE
                ContemplationCategory.SUNNAH_ONLY -> item.sourceType == MiracleSourceType.HADITH_MIRACLE
                else -> item.category == selectedCategory
            }
            val rec = studyRecords[item.id]
            val statusMatch = when (selectedStatusFilter) {
                ContemplationStudyStatusFilter.ALL -> true
                ContemplationStudyStatusFilter.UNSTUDIED -> rec?.isStudied != true
                ContemplationStudyStatusFilter.STUDIED -> rec?.isStudied == true
                ContemplationStudyStatusFilter.MASTERED -> rec?.quizAnsweredCorrectly == true
                ContemplationStudyStatusFilter.LINKED_QURAN ->
                    item.relatedSurahNumber != null && item.relatedAyahNumber != null
            }
            val queryMatch = ContemplationMiraclesData.matchesSearchQuery(
                item = item,
                backingEntry = backingEntry,
                rawQuery = searchQuery
            )
            if (catMatch && statusMatch && queryMatch) item to backingEntry else null
        }
    }

    val formatMiracleText: (MiracleItem, ContemplationMiracleEntry?) -> String = { miracle, backingEntry ->
        buildString {
            appendLine("✨ ${miracle.title}")
            appendLine(miracle.verseOrHadithText)
            if (miracle.scriptureReference.isNotBlank()) {
                appendLine("[${miracle.scriptureReference}]")
            }
            appendLine()
            if (backingEntry != null) {
                appendLine("🌿 معنى التأمل: ${backingEntry.beautyOfContemplation}")
                appendLine()
            }
            appendLine("🔬 الشرح العلمي: ${miracle.scientificExplanation}")
            appendLine("📚 المصدر العلمي الموثّق: ${miracle.verifiedScientificSource}")
            append("— من تطبيق رتّل للقرآن الكريم")
        }
    }

    val copyMiracleAction: (MiracleItem, ContemplationMiracleEntry?) -> Unit = { miracle, backingEntry ->
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(miracle.title, formatMiracleText(miracle, backingEntry)))
            onNotify("تم نسخ معلومة الإعجاز العلمي إلى الحافظة")
        } catch (_: Exception) {
            onNotify("تعذّر نسخ النص على هذا الجهاز.")
        }
    }

    val shareMiracleAction: (MiracleItem, ContemplationMiracleEntry?) -> Unit = { miracle, backingEntry ->
        val shareText = formatMiracleText(miracle, backingEntry)
        try {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                },
                "مشاركة معلومة الإعجاز العلمي"
            ).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            onNotify("تعذّر فتح نافذة المشاركة على هذا الجهاز.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Royal Summary Banner & Study Progress Tracker
        item {
            GoldFramedCard(
                modifier = Modifier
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column {
                                Text(
                                    text = "التأمل في ملكوت الله",
                                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Rtl),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "عرض الإعجاز العلمي الموثّق في القرآن الكريم وصحيح السنة النبوية",
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val progressFraction = (studiedCount.toFloat() / allEntries.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "تقدّمك في الدراسة: $studiedCount من ${allEntries.size} موضوعًا",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اختبارات متقنة: $quizPassedCount • مدوّنات: $notesCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = GoldAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeSubTab == 0,
                            onClick = { activeSubTab = 0 },
                            label = { Text("موسوعة الإعجاز (${allEntries.size})") },
                            leadingIcon = { Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("contemplation_encyclopedia_tab")
                        )
                        FilterChip(
                            selected = activeSubTab == 1,
                            onClick = { activeSubTab = 1 },
                            label = { Text("سجل دراستي ($notesCount)") },
                            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("contemplation_notebook_tab")
                        )
                    }
                }
            }
        }

        if (activeSubTab == 0) {
            // 2. Daily Verified Miracle Spotlight (when not actively filtering)
            if (searchQuery.isBlank() && selectedCategory == ContemplationCategory.ALL && selectedStatusFilter == ContemplationStudyStatusFilter.ALL) {
                spotlightPair?.let { (spotMiracle, spotEntry) ->
                    item {
                        ContemplationSpotlightCard(
                            miracle = spotMiracle,
                            entry = spotEntry,
                            onNextSpotlight = { spotlightOffset += 1 },
                            onStudySpotlight = { activeMiraclePairForStudy = spotMiracle to spotEntry },
                            onOpenInQuran = { s, a -> onOpenAyahInQuran(s, a, false) }
                        )
                    }
                }
            }

            // 3. Beauty & Methodology Pillar (Collapsible)
            item {
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTafakkurEssence = !showTafakkurEssence }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "جمال معنى التأمل ومنهج التثبّت العلمي والشرعي",
                                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (showTafakkurEssence) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "طي أو بسط مقدمة التأمل"
                            )
                        }
                        AnimatedVisibility(visible = showTafakkurEssence) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ContemplationMiraclesData.tafakkurIntroVerses.forEach { pillar ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = pillar.titleArabic,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = pillar.referenceArabic,
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 18.sp,
                                                lineHeight = 32.sp,
                                                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = pillar.reflectionArabic,
                                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Search, Horizontal Domain Strip, and Status Filters
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("ابحث في الإعجازات (مثال: الكون، الجنين، البنان، المفاصل، البحار...)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contemplation_search_input")
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ContemplationCategory.entries, key = { it.id }) { cat ->
                            val count = categoryCounts[cat] ?: 0
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text("${cat.labelArabic} ($count)") },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("contemplation_cat_${cat.id}")
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(ContemplationStudyStatusFilter.entries, key = { it.id }) { filter ->
                            FilterChip(
                                selected = selectedStatusFilter == filter,
                                onClick = { selectedStatusFilter = filter },
                                label = { Text(filter.labelArabic) },
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("contemplation_status_${filter.id}")
                            )
                        }
                    }

                    val hasActiveFilters = searchQuery.isNotBlank() ||
                        selectedCategory != ContemplationCategory.ALL ||
                        selectedStatusFilter != ContemplationStudyStatusFilter.ALL

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasActiveFilters) {
                                "النتائج المطابقة: ${filteredMiracles.size} من ${allMiracleItems.size} موضوعًا"
                            } else {
                                "إجمالي المواضيع البحثية الموثّقة: ${allMiracleItems.size} موضوعًا"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("contemplation_search_count")
                        )
                        if (hasActiveFilters) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = ContemplationCategory.ALL
                                    selectedStatusFilter = ContemplationStudyStatusFilter.ALL
                                },
                                modifier = Modifier.testTag("contemplation_reset_search")
                            ) {
                                Text("إعادة الضبط")
                            }
                        }
                    }
                }
            }

            if (filteredMiracles.isEmpty()) {
                item {
                    GoldFramedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "لم يتم العثور على مواضيع مطابقة لـ «${searchQuery.trim()}»"
                                } else {
                                    "لا توجد مواضيع مطابقة للتصفية الحالية"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "جرّب البحث بكلمات مثل: الكون، الثقوب السوداء، الجنين، البنان، المفاصل، البحار، النمل، العسل.",
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = ContemplationCategory.ALL
                                    selectedStatusFilter = ContemplationStudyStatusFilter.ALL
                                }
                            ) {
                                Text("عرض جميع المواضيع")
                            }
                        }
                    }
                }
            } else {
                // 5. Verified MiracleItem Informational Cards List
                items(filteredMiracles, key = { it.first.id }) { (miracleItem, backingEntry) ->
                    val record = studyRecords[miracleItem.id]
                    EnhancedContemplationMiracleCard(
                        miracle = miracleItem,
                        backingEntry = backingEntry,
                        record = record,
                        onClickStudy = { activeMiraclePairForStudy = miracleItem to backingEntry },
                        onToggleStudied = { onToggleStudied(miracleItem.id) },
                        onOpenAyahInQuran = onOpenAyahInQuran,
                        onCopy = { copyMiracleAction(miracleItem, backingEntry) },
                        onShare = { shareMiracleAction(miracleItem, backingEntry) }
                    )
                }
            }
        } else {
            // Study Notebook & Recorded Research View
            item {
                var freeTitle by remember { mutableStateOf("") }
                var freeReflection by remember { mutableStateOf("") }

                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "سجّل فائدة أو دراسة تأملية جديدة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = freeTitle,
                            onValueChange = { freeTitle = it },
                            label = { Text("عنوان البحث أو الآية / الحديث المتأمل فيه") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = freeReflection,
                            onValueChange = { freeReflection = it },
                            label = { Text("خلاصة الدراسة والإثبات العلمي والمعنى الإيماني") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = freeReflection.isNotBlank(),
                            onClick = {
                                val title = freeTitle.ifBlank { "دراسة تأملية" }.trim()
                                onSaveStudyRecord(
                                    "research_${System.currentTimeMillis()}",
                                    true,
                                    false,
                                    2,
                                    "$title: ${freeReflection.trim()}"
                                )
                                freeTitle = ""
                                freeReflection = ""
                                onNotify("تم حفظ دراستك في سجل التأمل داخل التطبيق")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_free_contemplation_note")
                        ) {
                            Icon(Icons.Default.BookmarkAdded, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ في سجل التأمل داخل التطبيق")
                        }
                    }
                }
            }

            val studiedWithNotes = allEntries.mapNotNull { entry ->
                val rec = studyRecords[entry.id]
                if (rec != null && (rec.isStudied || rec.notes.isNotBlank() || rec.quizAnsweredCorrectly)) {
                    entry to rec
                } else null
            }

            if (studiedWithNotes.isNotEmpty()) {
                item {
                    Text(
                        text = "الموضوعات المدروسة والملاحظات المسجّلة (${studiedWithNotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    )
                }

                items(studiedWithNotes, key = { "rec_${it.first.id}" }) { (entry, rec) ->
                    val matchingMiracle = remember(entry.id) {
                        allMiracleItems.firstOrNull { it.id == entry.id } ?: entry.toMiracleItem()
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .clickable { activeMiraclePairForStudy = matchingMiracle to entry },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.titleArabic,
                                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                val badge = when (rec.confidenceLevel) {
                                    3 -> "متقن ★"
                                    2 -> "فهم جيد"
                                    else -> "مراجعة"
                                }
                                Surface(
                                    color = GoldContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = badge,
                                        color = EmeraldPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = entry.sourceReference,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            if (rec.notes.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ملاحظاتك المسجّلة: ${rec.notes}",
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        val matching = allMiracleItems.firstOrNull { it.id == entry.id }
                                            ?: entry.toMiracleItem()
                                        activeMiraclePairForStudy = matching to entry
                                    }
                                ) {
                                    Text("تعديل الملاحظات والمراجعة")
                                }
                            }
                        }
                    }
                }
            }

            val researchNotes = studyRecords.values.filter { it.entryId.startsWith("research_") && it.notes.isNotBlank() }
            if (researchNotes.isNotEmpty()) {
                item {
                    Text(
                        text = "أبحاثك التأملية المسجّلة (${researchNotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    )
                }
                items(researchNotes, key = { it.entryId }) { rec ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = rec.notes,
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
                            )
                        }
                    }
                }
            }

            if (studiedWithNotes.isEmpty() && researchNotes.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.EditNote,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "سجل دراستك فارغ بعد — افتح أي موضوع من الموسوعة واضغط «ادرس وتعلّم وسجّل» لتوثيق رحلتك العلمية والإيمانية.",
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(48.dp)) }
    }

    activeMiraclePairForStudy?.let { (miracle, entry) ->
        ContemplationStudySheet(
            miracle = miracle,
            entry = entry,
            existingRecord = studyRecords[entry.id],
            onDismiss = { activeMiraclePairForStudy = null },
            onSaveStudy = { isStudied, quizPassed, confidence, notes ->
                onSaveStudyRecord(entry.id, isStudied, quizPassed, confidence, notes)
                onNotify("تم حفظ دراستك وملاحظاتك في سجل التأمل بنجاح 🌿")
            },
            onOpenAyahInQuran = { s, a, autoPlay ->
                activeMiraclePairForStudy = null
                onOpenAyahInQuran(s, a, autoPlay)
            },
            onCopyEntry = { copyMiracleAction(miracle, entry) },
            onShareEntry = { shareMiracleAction(miracle, entry) }
        )
    }
}
