package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ProgressDateHelper
import com.example.data.local.QuranSeedData
import com.example.data.model.AyahData
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalUnifiedQuranFont
import com.example.ui.theme.OliveGoldBorder

/**
 * Dedicated Quran Index Screen (الفهرس) matching Phone #3 from the design mockup:
 * - Top bar with Back arrow, centered "الفهرس", and Settings gear
 * - Live search for Surahs (by name/number) AND Ayahs across all 6,236 verses
 * - Underline tab switcher for السور (114) / الأجزاء (30) / الأحزاب (60) / صفحة (604)
 */
@Composable
fun IndexScreen(
    searchResults: List<AyahData>,
    onSearchQuran: (String) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectAyah: (Int, Int) -> Unit,
    onOpenPage: (Int) -> Unit,
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit = {}
) {
    var activeSection by remember { mutableIntStateOf(0) } // 0=السور, 1=الأجزاء, 2=الأحزاب, 3=صفحة
    var query by remember { mutableStateOf("") }
    var pageInput by remember { mutableStateOf("") }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                query = spoken
                onSearchQuran(spoken)
            } else {
                onNotify("لم يُلتقط صوت واضح، حاول مرة أخرى أو اكتب اسم السورة")
            }
        }
    }

    val filteredSurahs = remember(query) {
        val q = query.trim()
        if (q.isBlank()) QuranSeedData.allSurahs
        else QuranSeedData.allSurahs.filter {
            it.arabicName.contains(q) ||
                it.englishName.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }

    val unifiedQuranFont = LocalUnifiedQuranFont.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBackHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("index_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "رجوع",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "الفهرس",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                }

                // Search Bar ("ابحث عن سورة أو آية...") + Voice Microphone
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            if (it.trim().length >= 2) {
                                onSearchQuran(it.trim())
                            }
                        },
                        placeholder = { Text("ابحث عن سورة أو آية...", fontSize = 20.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = OliveGoldBorder.copy(alpha = 0.55f),
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 60.dp)
                            .testTag("index_search_field")
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدّث باسم السورة أو الآية...")
                            }
                            try {
                                voiceSearchLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                onNotify("البحث الصوتي غير متاح على هذا الجهاز؛ اكتب في الخانة")
                            } catch (_: Exception) {
                                onNotify("تعذّر فتح الميكروفون الآن")
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .heightIn(min = 60.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("index_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "بحث صوتي",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("صوت", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    }
                }

                // Underline Tabs (السور / الأجزاء / الأحزاب / صفحة)
                val tabs = listOf(
                    0 to ("السور" to "114 سورة"),
                    1 to ("الأجزاء" to "30 جزءًا"),
                    2 to ("الأحزاب" to "60 حزبًا"),
                    3 to ("صفحة" to "1 - 604")
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(tabs) { (idx, titles) ->
                        val selected = activeSection == idx
                        Column(
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { activeSection = idx }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("index_tab_$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = titles.first,
                                fontSize = 20.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = titles.second,
                                fontSize = 18.sp,
                                color = if (selected) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .height(3.dp)
                                    .widthIn(min = 60.dp)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = OliveGoldBorder.copy(alpha = 0.3f))

        when (activeSection) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (query.trim().length >= 2 && searchResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "نتائج الآيات (${searchResults.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp)
                            )
                        }
                        items(searchResults.take(8), key = { "hit_${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                            val sName = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: ""
                            GoldFramedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp)
                                    .clickable { onSelectAyah(ayah.surahNumber, ayah.ayahNumber) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "سورة $sName • آية ${ayah.ayahNumber} (ص ${ayah.pageNumber})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ayah.textArabic,
                                        fontFamily = unifiedQuranFont,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 19.sp,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    items(filteredSurahs, key = { it.number }) { surah ->
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .clickable { onSelectSurah(surah.number) }
                                .testTag("index_surah_${surah.number}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${surah.number}",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = surah.arabicName,
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${surah.ayahCount} آية • صفحة ${surah.startPage}",
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (surah.isMeccan) "مكية" else "مدنية",
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items((1..30).toList(), key = { "juz_$it" }) { juz ->
                        val startPage = QuranSeedData.juzStartPages[juz - 1]
                        val startSurah = QuranSeedData.getSurahByPage(startPage)
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .clickable { onOpenPage(startPage) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "الجزء $juz",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "يبدأ من سورة ${startSurah.arabicName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "صفحة $startPage",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items((1..60).toList(), key = { "hizb_$it" }) { hizb ->
                        val approxPage = (((hizb - 1) * 604) / 60 + 1).coerceIn(1, 604)
                        val rubStart = ((hizb - 1) * 4) + 1
                        val rubEnd = hizb * 4
                        val s = QuranSeedData.getSurahByPage(approxPage)
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .clickable { onOpenPage(approxPage) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("الحزب $hizb • الأرباع ($rubStart - $rubEnd)", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "قرب سورة ${s.arabicName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "ص $approxPage",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GoldFramedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "الانتقال المباشر إلى أي صفحة (1 - 604)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = pageInput,
                                onValueChange = { ch -> pageInput = ProgressDateHelper.normalizeDigitsToAscii(ch).filter { it.isDigit() }.take(3) },
                                label = { Text("رقم الصفحة في مصحف المدينة") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val parsed = pageInput.toIntOrNull()
                            Button(
                                onClick = { parsed?.let { onOpenPage(it) } },
                                enabled = parsed != null && parsed in 1..604,
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("فتح الصفحة الآن", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
