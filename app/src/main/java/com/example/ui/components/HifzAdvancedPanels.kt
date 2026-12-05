package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.HifzAdvancedEngine
import com.example.core.HifzMistakeEntry
import com.example.core.QuranStudyExtrasCatalog
import com.example.data.model.AyahData
import com.example.data.model.HifzTargetRecord
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifzAdvancedTrainingHubCard(
    targetAyahs: List<AyahData>,
    hifzTargets: List<HifzTargetRecord>,
    mistakesBank: List<HifzMistakeEntry>,
    memorizedSurahsCount: Int,
    memorizedJuzCount: Int,
    holderName: String,
    shadowingGapEnabled: Boolean,
    onToggleShadowingGap: (Boolean) -> Unit,
    onToggleMistakeResolved: (String) -> Unit,
    onDeleteMistake: (String) -> Unit,
    onJumpToAyah: (surah: Int, ayah: Int) -> Unit,
    onLoadRecentTarget: (HifzTargetRecord) -> Unit,
    onApplyRecommendedPace: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var activeToolTab by remember { mutableIntStateOf(0) } // 0: بنك الأخطاء، 1: المتشابهات والربط، 2: المؤقت وتحديد المستوى

    val avgMastery = remember(hifzTargets) {
        if (hifzTargets.isEmpty()) 85 else (hifzTargets.sumOf { it.masteryScore } / hifzTargets.size).coerceIn(0, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // #5 Mandatory 3-Day Recent-Hifz Review Queue Banner
        val recent3Days = remember(hifzTargets) {
            HifzAdvancedEngine.getMandatory3DayRecentQueue(hifzTargets)
        }
        if (recent3Days.isNotEmpty()) {
            GoldFramedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hifz_3day_queue_card"),
                showPattern = false
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "خطة مراجعة الـ ٣ أيام للماضي القريب (${recent3Days.size} ورد)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "القاعدة الذهبية: راجع كل حفظ جديد لـ ٣ أيام متتالية قبل الانتقال الكامل لتثبيته.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRowRecentTargets(recent3Days = recent3Days, onLoadRecentTarget = onLoadRecentTarget)
                }
            }
        }

        // #8 Shadowing Silent Gap Switch + #10 Shareable Certificate Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الترديد التلقائي مع فاصل صمت (Shadowing)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "يتوقف القارئ تلقائيًا بعد كل آية لمدة صمت كافية لترديدك خلفه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = shadowingGapEnabled,
                        onCheckedChange = onToggleShadowingGap,
                        modifier = Modifier.testTag("hifz_shadowing_switch")
                    )
                }

                HorizontalDivider()

                Button(
                    onClick = {
                        val res = HifzAdvancedEngine.shareHifzCertificate(
                            context = context,
                            holderName = holderName.ifBlank { "حامل القرآن الكريم" },
                            memorizedSurahsCount = memorizedSurahsCount,
                            memorizedJuzCount = memorizedJuzCount,
                            avgMasteryPercent = avgMastery
                        )
                        if (res.isFailure) {
                            onNotify("تعذّر فتح نافذة مشاركة الشهادة حاليًا")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = Color(0xFF281B00)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hifz_share_certificate_button")
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إصدار ومشاركة شهادة إنجاز الحفظ 🏆", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Hub Tabs for Features #1, #2, #3, #4, #6, #7
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "٥. أدوات الإتقان والتحليل المتقدمة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "بنك الأخطاء",
                        1 to "المتشابهات والربط",
                        2 to "المؤقت والمستوى"
                    ).forEach { (idx, label) ->
                        FilterChip(
                            selected = activeToolTab == idx,
                            onClick = { activeToolTab = idx },
                            label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hifz_adv_tab_$idx")
                        )
                    }
                }

                when (activeToolTab) {
                    0 -> MistakesBankAndAnalyticsPanel(
                        mistakes = mistakesBank,
                        onToggleResolved = onToggleMistakeResolved,
                        onDelete = onDeleteMistake,
                        onJumpToAyah = onJumpToAyah
                    )
                    1 -> MutashabihatAndLinkPanel(
                        targetAyahs = targetAyahs,
                        onJumpToAyah = onJumpToAyah
                    )
                    else -> PomodoroAndPlacementPanel(
                        onApplyRecommendedPace = { paceId ->
                            onApplyRecommendedPace(paceId)
                            onNotify("تم ضبط خطتك اليومية بناءً على اختبار المستوى ✓")
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LazyRowRecentTargets(
    recent3Days: List<HifzTargetRecord>,
    onLoadRecentTarget: (HifzTargetRecord) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        recent3Days.take(4).forEach { target ->
            OutlinedButton(
                onClick = { onLoadRecentTarget(target) },
                modifier = Modifier
                    .height(44.dp)
                    .testTag("hifz_3day_item_${target.id}")
            ) {
                Text(
                    text = "${target.titleArabic} (${target.reviewCount}/3)",
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun MistakesBankAndAnalyticsPanel(
    mistakes: List<HifzMistakeEntry>,
    onToggleResolved: (String) -> Unit,
    onDelete: (String) -> Unit,
    onJumpToAyah: (Int, Int) -> Unit
) {
    val analytics = remember(mistakes) { HifzAdvancedEngine.buildMistakeAnalytics(mistakes) }
    val maxCount = (analytics.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    var showOnlyUnresolved by remember { mutableStateOf(false) }
    val visibleMistakes = remember(mistakes, showOnlyUnresolved) {
        if (showOnlyUnresolved) mistakes.filter { !it.resolved } else mistakes
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // #7 Recurring Tajweed Error Analytics Chart
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.BarChart, contentDescription = null, tint = GoldAccent)
            Text(
                text = "تحليل أخطاء التجويد والحفظ المتكررة",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        analytics.forEach { stat ->
            val ratio = (stat.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stat.labelArabic, style = MaterialTheme.typography.labelMedium)
                    Text("${stat.count} مرة", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                ) {
                    drawRoundRect(
                        color = Color.Gray.copy(alpha = 0.2f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    if (ratio > 0f) {
                        drawRoundRect(
                            color = GoldAccent,
                            topLeft = Offset.Zero,
                            size = Size(size.width * ratio, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        // #1 Personal Mistakes Bank
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "بنك الأخطاء الشخصية (${visibleMistakes.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FilterChip(
                selected = showOnlyUnresolved,
                onClick = { showOnlyUnresolved = !showOnlyUnresolved },
                label = { Text("غير المحلولة فقط", fontSize = 11.sp) },
                modifier = Modifier.testTag("hifz_mistakes_filter_chip")
            )
        }

        if (visibleMistakes.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "سجلّك ناصع! كل الكلمات التي تتعثر فيها أثناء التسميع الصوتي تُجمع هنا تلقائيًا لإعادة التدرب عليها.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            visibleMistakes.take(15).forEach { m ->
                Surface(
                    color = if (m.resolved) {
                        Color(0xFF0E7C5B).copy(alpha = 0.09f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hifz_mistake_row_${m.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "«${m.wordText}» • ${m.surahName}: ${m.ayahNumber} (تكرار ×${m.occurrences})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = m.noteArabic,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { onJumpToAyah(m.surahNumber, m.ayahNumber) }
                            ) {
                                Text("معاينة الآية بالمصحف")
                            }
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleResolved(m.id) },
                                modifier = Modifier.testTag("hifz_mistake_resolve_${m.id}")
                            ) {
                                Icon(
                                    imageVector = if (m.resolved) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = if (m.resolved) "تم الإتقان" else "تحديد كمتقن",
                                    tint = if (m.resolved) Color(0xFF0E7C5B) else GoldAccent
                                )
                            }
                            IconButton(
                                onClick = { onDelete(m.id) },
                                modifier = Modifier.testTag("hifz_mistake_delete_${m.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف الخطأ")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MutashabihatAndLinkPanel(
    targetAyahs: List<AyahData>,
    onJumpToAyah: (Int, Int) -> Unit
) {
    val pairs = QuranStudyExtrasCatalog.mutashabihatPairs
    var pairIdx by remember { mutableIntStateOf(0) }
    var revealDifference by remember { mutableStateOf(false) }
    val currentPair = pairs[pairIdx % pairs.size]

    val linkDrills = remember(targetAyahs) { HifzAdvancedEngine.generateEndToStartDrills(targetAyahs) }
    var drillIdx by remember(linkDrills) { mutableIntStateOf(0) }
    var drillFeedback by remember(drillIdx, linkDrills) { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // #2 Mutashabihat Trainer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.CompareArrows, contentDescription = null, tint = GoldAccent)
            Text(
                text = "مدرّب متشابهات القرآن (${pairIdx + 1}/${pairs.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = currentPair.titleArabic,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(currentPair.firstRef, style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                Text(currentPair.firstText, fontFamily = AmiriFontFamily, fontSize = 19.sp, lineHeight = 32.sp)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(currentPair.secondRef, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(currentPair.secondText, fontFamily = AmiriFontFamily, fontSize = 19.sp, lineHeight = 32.sp)
            }
        }
        AnimatedVisibility(visible = revealDifference) {
            Surface(
                color = GoldAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "الضابط الفارق: ${currentPair.differenceHintArabic}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { revealDifference = !revealDifference },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("mutashabihat_reveal_button")
            ) {
                Text(if (revealDifference) "إخفاء الضابط" else "كشف الفارق الدقيق")
            }
            Button(
                onClick = {
                    pairIdx = (pairIdx + 1) % pairs.size
                    revealDifference = false
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("mutashabihat_next_button")
            ) {
                Text("الموضع التالي")
            }
        }
        TextButton(onClick = { onJumpToAyah(currentPair.firstSurah, currentPair.firstAyah) }) {
            Text("الانتقال إلى ${currentPair.firstRef} بالمصحف")
        }

        HorizontalDivider()

        // #3 Ayah End-to-Next-Start Linking Drills
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Link, contentDescription = null, tint = GoldAccent)
            Text(
                text = "تدريب ربط نهاية الآية ببداية التالية",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (linkDrills.isEmpty()) {
            Text(
                text = "اختر نطاقًا يحتوي على آيتين أو أكثر لتفعيل تدريب ربط نهايات الآيات.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val d = linkDrills[drillIdx % linkDrills.size]
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "تنتهي الآية ${d.fromAyah} بـ: «${d.endingWords}»\nبماذا تبدأ الآية التي تليها مباشرة؟",
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
            d.options.forEachIndexed { oIdx, opt ->
                OutlinedButton(
                    onClick = {
                        drillFeedback = if (opt == d.expectedNextStart) {
                            "ربط صحيح متقن ✓ انتقل للآية التالية"
                        } else {
                            "البداية الصحيحة هي: ﴿${d.expectedNextStart}﴾"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hifz_link_drill_opt_$oIdx")
                ) {
                    Text(opt, fontFamily = AmiriFontFamily, fontSize = 18.sp)
                }
            }
            drillFeedback?.let { fb ->
                Text(fb, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = GoldAccent)
            }
            TextButton(
                onClick = {
                    drillIdx = (drillIdx + 1) % linkDrills.size
                    drillFeedback = null
                },
                modifier = Modifier.testTag("hifz_link_drill_next")
            ) {
                Text("الانتقال للربط التالي")
            }
        }
    }
}

@Composable
private fun PomodoroAndPlacementPanel(
    onApplyRecommendedPace: (String) -> Unit
) {
    // #4 Quranic Pomodoro Timer
    var focusMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var isBreakPhase by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, isBreakPhase) {
        while (isRunning) {
            delay(1000L)
            if (remainingSeconds > 0) {
                remainingSeconds--
            } else {
                isBreakPhase = !isBreakPhase
                remainingSeconds = if (isBreakPhase) 5 * 60 else focusMinutes * 60
                isRunning = false
            }
        }
    }

    // #6 Placement Quiz State
    val questions = HifzAdvancedEngine.placementQuestions
    var qIdx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var quizCompleted by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // #4 Timer UI
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = GoldAccent)
            Text(
                text = if (isBreakPhase) "استراحة قصيرة للربط والذكر" else "مؤقت الحفظ السريع (بومودورو قرآني)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        Text(
            text = "%02d:%02d".format(mins, secs),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25).forEach { m ->
                FilterChip(
                    selected = !isBreakPhase && focusMinutes == m,
                    onClick = {
                        isRunning = false
                        isBreakPhase = false
                        focusMinutes = m
                        remainingSeconds = m * 60
                    },
                    label = { Text("$m دقيقة") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { isRunning = !isRunning },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pomodoro_toggle_button")
            ) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isRunning) "إيقاف مؤقت" else "ابدأ الجلسة")
            }
            OutlinedButton(
                onClick = {
                    isRunning = false
                    isBreakPhase = false
                    remainingSeconds = focusMinutes * 60
                },
                modifier = Modifier
                    .weight(0.7f)
                    .height(48.dp)
                    .testTag("pomodoro_reset_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة ضبط المؤقت")
                Text("إعادة")
            }
        }

        HorizontalDivider()

        // #6 Hifz Placement Diagnostic Quiz
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Psychology, contentDescription = null, tint = GoldAccent)
            Text(
                text = "اختبار تحديد مستوى الحفظ والجدول الأنسب",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (!quizCompleted) {
            val q = questions[qIdx]
            Text(
                text = "سؤال ${qIdx + 1}/${questions.size}: ${q.promptArabic}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            q.options.forEachIndexed { optIdx, opt ->
                OutlinedButton(
                    onClick = {
                        if (optIdx == q.correctIndex) correctCount++
                        if (qIdx + 1 < questions.size) {
                            qIdx++
                        } else {
                            quizCompleted = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("placement_quiz_opt_$optIdx")
                ) {
                    Text(opt)
                }
            }
        } else {
            val res = remember(correctCount) { HifzAdvancedEngine.evaluatePlacementQuiz(correctCount) }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(res.levelTitleArabic, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Text("النتيجة: ${res.score} من ${res.total}")
                    Text(res.recommendedScheduleArabic, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApplyRecommendedPace(res.recommendedPaceId) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("placement_apply_pace_button")
                        ) {
                            Text("اعتماد الخطة المقترحة")
                        }
                        OutlinedButton(
                            onClick = {
                                qIdx = 0
                                correctCount = 0
                                quizCompleted = false
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("إعادة")
                        }
                    }
                }
            }
        }
    }
}
