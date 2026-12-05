package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ContemplationMiraclesData
import com.example.data.local.QuranSeedData
import com.example.data.local.SpiritualSeedData
import com.example.data.local.room.TafsirAndIrabFormatter
import com.example.data.model.AyahData
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThematicTafsirView(
    comparisonSurahNumber: Int = 1,
    comparisonAyahs: List<AyahData> = emptyList(),
    onSelectComparisonSurah: (Int) -> Unit = {},
    onOpenSurah: (Int) -> Unit,
    onOpenAyahInReader: (Int, Int) -> Unit = { surah, _ -> onOpenSurah(surah) },
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Mukhtasar vs Muyassar, 1 = Thematic
    var surahFilter by remember { mutableStateOf("") }
    var ayahSearch by remember { mutableStateOf("") }
    var topicSearch by remember { mutableStateOf("") }

    val filteredSurahs = remember(surahFilter) {
        val rawQ = surahFilter.trim()
        if (rawQ.isBlank()) {
            QuranSeedData.allSurahs
        } else {
            QuranSeedData.allSurahs.filter { s ->
                s.number.toString() == rawQ ||
                    matchesArabicTafsirQuery(s.arabicName, rawQ) ||
                    s.englishName.contains(rawQ, ignoreCase = true)
            }
        }
    }

    val filteredAyahs = remember(comparisonAyahs, ayahSearch) {
        val rawQ = ayahSearch.trim()
        if (rawQ.isBlank()) {
            comparisonAyahs
        } else {
            comparisonAyahs.filter { a ->
                a.ayahNumber.toString() == rawQ ||
                    matchesArabicTafsirQuery(a.textArabic, rawQ) ||
                    matchesArabicTafsirQuery(a.tafsirMukhtasar, rawQ) ||
                    matchesArabicTafsirQuery(a.tafsirMuyassar, rawQ)
            }
        }
    }

    val filteredTopics = remember(topicSearch) {
        val rawQ = topicSearch.trim()
        if (rawQ.isBlank()) {
            SpiritualSeedData.thematicTopics
        } else {
            SpiritualSeedData.thematicTopics.filter { topic ->
                val blob = "${topic.titleArabic} ${topic.description} " +
                    topic.references.joinToString(" ") { "${it.surahName} ${it.verseText} ${it.insight}" }
                matchesArabicTafsirQuery(blob, rawQ)
            }
        }
    }

    val activeSurahMeta = remember(comparisonSurahNumber) {
        QuranSeedData.allSurahs.firstOrNull { it.number == comparisonSurahNumber }
            ?: QuranSeedData.allSurahs.first()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("thematic_tafsir_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    label = { Text("المختصر × الميسر (114 سورة)") },
                    modifier = Modifier.testTag("tab_mukhtasar_comparison")
                )
                FilterChip(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    label = { Text("التفسير الموضوعي") },
                    modifier = Modifier.testTag("tab_thematic_tafsir")
                )
            }
        }

        if (selectedMode == 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "المختصر في تفسير القرآن الكريم × التفسير الميسر",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = surahFilter,
                                onValueChange = { surahFilter = it },
                                label = { Text("ابحث عن سورة") },
                                singleLine = true,
                                trailingIcon = {
                                    if (surahFilter.isNotBlank()) {
                                        IconButton(onClick = { surahFilter = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "مسح السورة")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tafsir_surah_search")
                            )
                            OutlinedTextField(
                                value = ayahSearch,
                                onValueChange = { ayahSearch = it },
                                label = { Text("رقم آية / كلمة") },
                                singleLine = true,
                                trailingIcon = {
                                    if (ayahSearch.isNotBlank()) {
                                        IconButton(onClick = { ayahSearch = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tafsir_ayah_search")
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredSurahs, key = { it.number }) { s ->
                                FilterChip(
                                    selected = s.number == comparisonSurahNumber,
                                    onClick = { onSelectComparisonSurah(s.number) },
                                    label = { Text("${s.number}. ${s.arabicName}") },
                                    modifier = Modifier.testTag("tafsir_surah_chip_${s.number}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سورة ${activeSurahMeta.arabicName} (${filteredAyahs.size} / ${activeSurahMeta.ayahCount} آية)",
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = { onOpenSurah(activeSurahMeta.number) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("فتح في المصحف")
                            }
                        }
                    }
                }
            }

            if (filteredAyahs.isEmpty()) {
                item {
                    GoldFramedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "لم يتم العثور على آيات مطابقة داخل السورة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { ayahSearch = "" }) {
                                Text("عرض جميع آيات السورة")
                            }
                        }
                    }
                }
            } else {
                items(filteredAyahs, key = { "${it.surahNumber}:${it.ayahNumber}" }) { ayah ->
                    val mukhtasarClean = remember(ayah.tafsirMukhtasar) {
                        TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMukhtasar)
                    }
                    val muyassarClean = remember(ayah.tafsirMuyassar) {
                        TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMuyassar)
                    }

                    fun buildShareText(): String = buildString {
                        append("﴿${ayah.textArabic}﴾\n")
                        append("[سورة ${activeSurahMeta.arabicName}: آية ${ayah.ayahNumber}]\n\n")
                        if (mukhtasarClean.isNotBlank()) {
                            append("• المختصر في تفسير القرآن الكريم:\n$mukhtasarClean\n\n")
                        }
                        if (muyassarClean.isNotBlank()) {
                            append("• التفسير الميسر:\n$muyassarClean")
                        }
                    }.trim()

                    GoldFramedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .testTag("tafsir_ayah_card_${ayah.surahNumber}_${ayah.ayahNumber}")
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
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "سورة ${activeSurahMeta.arabicName} • آية ${ayah.ayahNumber}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "صفحة ${ayah.pageNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "﴿${ayah.textArabic}﴾",
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 38.sp,
                                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                            )

                            if (mukhtasarClean.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = TafsirAndIrabFormatter.TITLE_MUKHTASAR,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = mukhtasarClean,
                                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
                                        )
                                    }
                                }
                            }

                            if (muyassarClean.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = TafsirAndIrabFormatter.TITLE_MUYASSAR,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent
                                        )
                                        Text(
                                            text = muyassarClean,
                                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = { onOpenAyahInReader(ayah.surahNumber, ayah.ayahNumber) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("عرض في المصحف") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tafsir_open_ayah_${ayah.surahNumber}_${ayah.ayahNumber}")
                                )
                                AssistChip(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(buildShareText()))
                                        onNotify("تم نسخ الآية وتفسيرها")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("نسخ") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tafsir_copy_${ayah.surahNumber}_${ayah.ayahNumber}")
                                )
                                AssistChip(
                                    onClick = {
                                        val shareBody = buildShareText()
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            }
                                            val chooser = Intent.createChooser(intent, "مشاركة التفسير").apply {
                                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(chooser)
                                        }.onFailure {
                                            clipboard.setText(AnnotatedString(shareBody))
                                            onNotify("تم نسخ التفسير للمشاركة")
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("مشاركة") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tafsir_share_${ayah.surahNumber}_${ayah.ayahNumber}")
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = topicSearch,
                    onValueChange = { topicSearch = it },
                    label = { Text("ابحث في موضوعات التفسير والآيات...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .testTag("thematic_topic_search")
                )
            }

            items(filteredTopics, key = { it.id }) { topic ->
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = topic.titleArabic,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = topic.description,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        topic.references.forEach { ref ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenAyahInReader(ref.surahNumber, ref.ayahNumber) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "﴿${ref.verseText}﴾",
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 20.sp,
                                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                                    )
                                    Text(
                                        text = "سورة ${ref.surahName} (${ref.ayahNumber}) — ${ref.insight}",
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

private fun matchesArabicTafsirQuery(haystack: String, rawQuery: String): Boolean {
    if (haystack.isBlank() || rawQuery.isBlank()) return false
    val normQ = ContemplationMiraclesData.normalizeArabicForSearch(rawQuery)
    val normQWithDaggerAsAlif = ContemplationMiraclesData.normalizeArabicForSearch(rawQuery.replace('\u0670', 'ا'))
    if (normQ.isBlank() && normQWithDaggerAsAlif.isBlank()) return false

    val stripped = ContemplationMiraclesData.normalizeArabicForSearch(haystack)
    val expanded = ContemplationMiraclesData.normalizeArabicForSearch(haystack.replace('\u0670', 'ا'))
    return (normQ.isNotBlank() && (stripped.contains(normQ) || expanded.contains(normQ))) ||
        (normQWithDaggerAsAlif.isNotBlank() && (stripped.contains(normQWithDaggerAsAlif) || expanded.contains(normQWithDaggerAsAlif)))
}

