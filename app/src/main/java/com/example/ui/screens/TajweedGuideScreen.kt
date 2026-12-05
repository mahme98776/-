package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TajweedAnalyzer
import com.example.core.TajweedRulesRegistry
import com.example.core.TajweedStandardRule
import com.example.data.local.ContemplationMiraclesData
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.isNightThemeId
import com.example.ui.theme.tajweedPaletteFor

private enum class TajweedFilterFamily(val id: String, val titleArabic: String) {
    ALL("all", "الكل"),
    MADD("madd", "أحكام المدود"),
    NOON_GHUNNAH("noon_ghunnah", "الغنة والنون الساكنة"),
    MEEM("meem", "الميم الساكنة"),
    QALQALAH_TAFKHEEM("qalqalah_tafkheem", "القلقلة والتفخيم"),
    SILENT_IZHAR("silent", "اللامات والسواكن")
}

private data class TajweedQuizQuestion(
    val prompt: String,
    val example: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

private val tajweedPracticeQuestions = listOf(
    TajweedQuizQuestion(
        prompt = "ما الحكم التجويدي في قوله تعالى: ﴿أَنۢبِـُٔونِى﴾ عندما تلتقي النون الساكنة بحرف الباء؟",
        example = "أَنۢبِـُٔونِى",
        options = listOf("الإقلاب بغنة حركتين", "الإظهار الحلقي", "الإدغام بغير غنة"),
        correctIndex = 0,
        explanation = "تُقلب النون الساكنة أو التنوين ميمًا مخفاةً بغنة حركتين عند حرف الباء فقط."
    ),
    TajweedQuizQuestion(
        prompt = "كم حركة يُمدّ المد الواجب المتصل مثل ﴿جَآءَ﴾ في رواية حفص عن عاصم؟",
        example = "جَآءَ • ٱلسَّمَآءِ",
        options = listOf("حركتان فقط", "٤ أو ٥ حركات", "حركة واحدة"),
        correctIndex = 1,
        explanation = "المد الواجب المتصل يقع فيه حرف المد والهمزة في كلمة واحدة ويمد ٤ أو ٥ حركات."
    ),
    TajweedQuizQuestion(
        prompt = "أي مجموعة أحرف تمثل حروف القلقلة عند السكون أو الوقف؟",
        example = "لَمْ يَلِدْ • أَحَدٌ",
        options = listOf("يرملون", "قطب جد", "خص ضغط قظ"),
        correctIndex = 1,
        explanation = "حروف القلقلة هي (ق، ط، ب، ج، د) مجموعة في عبارة: قُطْبُ جَدّ."
    ),
    TajweedQuizQuestion(
        prompt = "ما مقدار غنة النون والميم المشددتين في مثل ﴿إِنَّ﴾ و﴿ثُمَّ﴾؟",
        example = "إِنَّ • ٱلنَّاسِ • ثُمَّ",
        options = listOf("بلا غنة", "٦ حركات", "حركتان كاملتان"),
        correctIndex = 2,
        explanation = "النون المشددة والميم المشددة يُغنان من الخيشوم بمقدار حركتين كاملتين."
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TajweedGuideScreen(
    themeId: String,
    tajweedAlreadyEnabled: Boolean,
    onEnableTajweedAndOpenReader: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isNightTheme = remember(themeId) { isNightThemeId(themeId) }
    val palette = remember(isNightTheme) { tajweedPaletteFor(isNightTheme) }

    LaunchedEffect(context) {
        TajweedRulesRegistry.initialize(context)
    }

    val allRules = remember(context) {
        TajweedRulesRegistry.initialize(context)
        TajweedRulesRegistry.getCatalog()
    }

    var selectedFamily by remember { mutableStateOf(TajweedFilterFamily.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showPracticeQuiz by remember { mutableStateOf(false) }
    var quizIndex by remember { mutableIntStateOf(0) }
    var selectedAnswerIndex by remember { mutableStateOf<Int?>(null) }

    val filteredRules = remember(allRules, selectedFamily, searchQuery) {
        val normQ = ContemplationMiraclesData.normalizeArabicForSearch(searchQuery)
        allRules.filter { rule ->
            val familyMatch = when (selectedFamily) {
                TajweedFilterFamily.ALL -> true
                TajweedFilterFamily.MADD -> rule.paletteGroup == "madd"
                TajweedFilterFamily.NOON_GHUNNAH -> rule.code in setOf(
                    "ghunnah", "iqlab", "idgham_ghunnah", "idgham_no_ghunnah", "ikhfa", "izhar_halqi"
                )
                TajweedFilterFamily.MEEM -> rule.code.startsWith("meem_") || rule.code == "ghunnah"
                TajweedFilterFamily.QALQALAH_TAFKHEEM -> rule.paletteGroup in setOf("qalqalah", "tafkheem")
                TajweedFilterFamily.SILENT_IZHAR -> rule.paletteGroup == "silent"
            }
            val queryMatch = if (normQ.isBlank()) {
                true
            } else {
                val blob = "${rule.titleArabic} ${rule.accreditedDescription} ${rule.harakatCount} ${rule.exampleArabic}"
                ContemplationMiraclesData.normalizeArabicForSearch(blob).contains(normQ)
            }
            familyMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tajweed_guide_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Banner: Accredited Hafs 'an 'Asim Tajweed Colors & Quick Jump
        item {
            GoldFramedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("tajweed_hero_card"),
                showPattern = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Icon(
                                imageVector = Icons.Default.ColorLens,
                                contentDescription = "ألوان التجويد",
                                tint = GoldAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "معايير التجويد الملون المعتمدة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "برواية حفص عن عاصم • ${allRules.size} حكمًا تفصيليًا",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Color palette key strip
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TajweedLegendChip("المدود", palette.madd)
                        TajweedLegendChip("الغنة والإدغام بغنة", palette.ghunnah)
                        TajweedLegendChip("الإخفاء والإدغام", palette.idgham)
                        TajweedLegendChip("القلقلة", palette.qalqalah)
                        TajweedLegendChip("التفخيم", palette.tafkheem)
                        TajweedLegendChip("الإقلاب", palette.iqlab)
                        TajweedLegendChip("الوصل والشمسية", palette.silent)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onEnableTajweedAndOpenReader,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tajweed_open_mushaf_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tajweedAlreadyEnabled) "تطبيق في المصحف" else "تفعيل بالمصحف",
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { showPracticeQuiz = !showPracticeQuiz },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tajweed_practice_toggle"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showPracticeQuiz) "إغلاق الاختبار" else "اختبر نفسك")
                        }
                    }
                }
            }
        }

        // Interactive Quick Self-Check Quiz
        item {
            AnimatedVisibility(visible = showPracticeQuiz) {
                val question = tajweedPracticeQuestions[quizIndex % tajweedPracticeQuestions.size]
                val annotatedExample = remember(question.example, isNightTheme) {
                    TajweedAnalyzer.buildAnnotatedAyah(
                        text = question.example,
                        tajweedEnabled = true,
                        highlightedWordIndex = -1,
                        isNightTheme = isNightTheme
                    )
                }
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .testTag("tajweed_quiz_card")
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
                            Text(
                                text = "تدريب تفاعلي (${quizIndex + 1} / ${tajweedPracticeQuestions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            AssistChip(
                                onClick = {
                                    quizIndex = (quizIndex + 1) % tajweedPracticeQuestions.size
                                    selectedAnswerIndex = null
                                },
                                label = { Text("السؤال التالي") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }

                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                            fontWeight = FontWeight.SemiBold
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = annotatedExample,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 26.sp,
                                lineHeight = 42.sp,
                                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        question.options.forEachIndexed { idx, opt ->
                            val isSelected = selectedAnswerIndex == idx
                            val isCorrect = idx == question.correctIndex
                            val containerColor = when {
                                selectedAnswerIndex == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                isCorrect -> MaterialTheme.colorScheme.primaryContainer
                                isSelected -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            }
                            Surface(
                                color = containerColor,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { selectedAnswerIndex = idx },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(if (isSelected) "مختار" else "اختر")
                                    }
                                }
                            }
                        }

                        if (selectedAnswerIndex != null) {
                            val isOk = selectedAnswerIndex == question.correctIndex
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = if (isOk) "أحسنت! ${question.explanation}" else "تنبيه: ${question.explanation}",
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                                    color = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter and search bar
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
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("ابحث عن حكم تجويدي أو مثال قرآني...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tajweed_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TajweedFilterFamily.entries, key = { it.id }) { family ->
                            FilterChip(
                                selected = selectedFamily == family,
                                onClick = { selectedFamily = family },
                                label = { Text(family.titleArabic) },
                                modifier = Modifier.testTag("tajweed_filter_${family.id}")
                            )
                        }
                    }
                }
            }
        }

        // All matching rules
        items(filteredRules, key = { it.code }) { rule ->
            TajweedRuleCard(
                rule = rule,
                isNightTheme = isNightTheme,
                onCopy = {
                    val summary = "${rule.titleArabic} (${rule.harakatCount})\n${rule.accreditedDescription}\nمثال: ${rule.exampleArabic}"
                    clipboard.setText(AnnotatedString(summary))
                    onNotify("تم نسخ قاعدة ${rule.titleArabic}")
                }
            )
        }

        item { Spacer(modifier = Modifier.height(48.dp)) }
    }
}

@Composable
private fun TajweedLegendChip(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TajweedRuleCard(
    rule: TajweedStandardRule,
    isNightTheme: Boolean,
    onCopy: () -> Unit
) {
    val accentColor = remember(rule.code, isNightTheme) {
        TajweedRulesRegistry.colorForRuleCode(rule.code, isNightTheme)
    }
    val coloredExample = remember(rule.exampleArabic, isNightTheme) {
        TajweedAnalyzer.buildAnnotatedAyah(
            text = rule.exampleArabic,
            tajweedEnabled = true,
            highlightedWordIndex = -1,
            isNightTheme = isNightTheme
        )
    }

    GoldFramedCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .testTag("tajweed_rule_card_${rule.code}")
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
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Text(
                        text = rule.titleArabic,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = rule.harakatCount,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = rule.accreditedDescription,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (rule.exampleArabic.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "مثال تطبيقي ملون:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = coloredExample,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 25.sp,
                                lineHeight = 42.sp,
                                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                            )
                        }

                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tajweed_copy_${rule.code}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ قاعدة ${rule.titleArabic}",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
