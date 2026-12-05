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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FuzzyArabicSearch
import com.example.data.local.QuranSeedData
import com.example.data.model.AyahData
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.LocalUnifiedQuranFont
import com.example.ui.theme.OliveGoldBorder

/**
 * Dedicated Senior-Friendly Quran Search Page:
 * - Prominent labeled Back button (>= 56.dp)
 * - Large Search Input + Clear button
 * - Dedicated Voice Search (Microphone) button with Arabic (ar-EG) RecognizerIntent
 * - Fuzzy Arabic typo suggestion chip
 * - Instant Surah + Ayah results navigating directly to the Mushaf
 */
@Composable
fun SearchScreen(
    searchResults: List<AyahData>,
    onSearchQuran: (String) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectAyah: (Int, Int) -> Unit,
    onBackHome: () -> Unit,
    onNotify: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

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
                onNotify("لم يُلتقط صوت واضح، حاول التحدث ببطء أو اكتب الكلمة")
            }
        }
    }

    val matchingSurahs = remember(query) {
        val q = query.trim()
        if (q.isBlank()) emptyList()
        else QuranSeedData.allSurahs.filter {
            it.arabicName.contains(q) || it.number.toString() == q
        }.take(6)
    }

    val typoSuggestion = remember(query) {
        if (query.trim().length >= 3) FuzzyArabicSearch.suggestCorrection(query) else null
    }

    val unifiedQuranFont = LocalUnifiedQuranFont.current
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .testTag("search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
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
                        text = "البحث في القرآن",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { next ->
                        query = next
                        onSearchQuran(next.trim())
                    },
                    placeholder = {
                        Text(
                            text = "اكتب كلمة من الآية أو اسم السورة...",
                            fontSize = 20.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    query = ""
                                    onSearchQuran("")
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "مسح البحث",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = OliveGoldBorder.copy(alpha = 0.55f),
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("search_input_field")
                )

                Button(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدّث بآية أو اسم سورة للبحث...")
                        }
                        try {
                            voiceSearchLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            onNotify("البحث الصوتي غير متاح على هذا الجهاز؛ يمكنك الكتابة في الخانة أعلاه")
                        } catch (_: Exception) {
                            onNotify("تعذّر فتح الميكروفون الآن، حاول مرة أخرى")
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("search_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ابحث بالصوت (الميكروفون)",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (typoSuggestion != null) {
                    AssistChip(
                        onClick = {
                            query = typoSuggestion
                            onSearchQuran(typoSuggestion)
                        },
                        label = {
                            Text(
                                text = "هل تقصد: $typoSuggestion ؟",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .testTag("search_suggestion_chip")
                    )
                }
            }
        }

        HorizontalDivider(color = OliveGoldBorder.copy(alpha = 0.35f))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (query.trim().isEmpty()) {
                item {
                    GoldFramedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .testTag("search_empty_prompt"),
                        showPattern = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "اكتب كلمة من أي آية أو اضغط زر الميكروفون للتحدث",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "أمثلة سريعة: الفاتحة · آية الكرسي · الرحمن · يس",
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                if (matchingSurahs.isNotEmpty()) {
                    item {
                        Text(
                            text = "سور مطابقة (${matchingSurahs.size})",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                        )
                    }
                    items(matchingSurahs, key = { "surah_${it.number}" }) { surah ->
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .heightIn(min = 68.dp)
                                .clickable { onSelectSurah(surah.number) }
                                .testTag("search_surah_result_${surah.number}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "سورة ${surah.arabicName}",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${surah.ayahCount} آية • تبدأ في صفحة ${surah.startPage}",
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "فتح السورة",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }

                if (searchResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "الآيات المطابقة (${searchResults.size})",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                        )
                    }
                    items(searchResults, key = { "ayah_${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                        val sName = QuranSeedData.allSurahs
                            .firstOrNull { it.number == ayah.surahNumber }
                            ?.arabicName ?: "القرآن"
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .heightIn(min = 80.dp)
                                .clickable { onSelectAyah(ayah.surahNumber, ayah.ayahNumber) }
                                .testTag("search_ayah_result_${ayah.surahNumber}_${ayah.ayahNumber}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سورة $sName • آية ${ayah.ayahNumber}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "صفحة ${ayah.pageNumber}",
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "﴿${ayah.textArabic}﴾",
                                    fontFamily = unifiedQuranFont,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 26.sp,
                                    lineHeight = 46.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else if (matchingSurahs.isEmpty()) {
                    item {
                        GoldFramedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .testTag("search_no_results")
                        ) {
                            Text(
                                text = "لم يتم العثور على آيات مطابقة لـ «$query». جرّب كلمة أخرى واضحة.",
                                fontSize = 20.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }
}
