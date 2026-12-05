package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRepeatMode
import com.example.core.HifzTasmiEngine
import com.example.core.TasmiQuestionType
import com.example.data.local.QuranSeedData
import com.example.data.model.AyahData
import com.example.data.model.HifzSuggestion
import com.example.data.model.HifzTargetRecord
import com.example.data.model.MemorizationScope
import com.example.ui.components.GoldFramedCard
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.VoiceComparisonUiState
import kotlin.math.abs

private data class DailyMushafPace(
    val id: String,
    val titleArabic: String,
    val durationEstimateArabic: String
)

private val mushafDailyPaces = listOf(
    DailyMushafPace("ayah_5", "٥ آيات يوميًا", "ختم الحفظ في ~3 سنوات ونصف"),
    DailyMushafPace("page_half", "نصف صفحة يوميًا", "ختم الحفظ في ~40 شهرًا"),
    DailyMushafPace("page_1", "صفحة واحدة يوميًا", "ختم الحفظ في ~20 شهرًا"),
    DailyMushafPace("page_2", "صفحتان (وجهان) يوميًا", "ختم الحفظ في ~10 أشهر"),
    DailyMushafPace("rub_hizb", "ربع حزب يوميًا", "ختم الحفظ في ~8 أشهر")
)

private fun buildSuggestionsForScope(
    scope: MemorizationScope,
    memorizedSurahs: List<Long>,
    memorizedJuz: List<Int>
): List<HifzSuggestion> {
    return when (scope) {
        MemorizationScope.AYAH -> listOf(
            HifzSuggestion(
                id = "sug_kursi",
                titleArabic = "آية الكرسي (البقرة: 255)",
                subtitleArabic = "أعظم آية في كتاب الله • آية واحدة مركّزة",
                reasonArabic = "ورد يومي حصين — يُقترح تكرارها ×10 بالاستماع والترتيل",
                scope = MemorizationScope.AYAH,
                surahNumber = 2,
                startAyah = 255,
                endAyah = 255,
                juzNumber = 3,
                recommendedRepeatCount = 10
            ),
            HifzSuggestion(
                id = "sug_baqarah_end",
                titleArabic = "خواتيم سورة البقرة (285 - 286)",
                subtitleArabic = "آيتان من كنوز العرش",
                reasonArabic = "تكفيان قارئهما في ليلته — مقترح ×7 لكل آية مع تكرار المقطع",
                scope = MemorizationScope.AYAH,
                surahNumber = 2,
                startAyah = 285,
                endAyah = 286,
                juzNumber = 3,
                recommendedRepeatCount = 7
            ),
            HifzSuggestion(
                id = "sug_kahf_first10",
                titleArabic = "فواتح سورة الكهف (1 - 10)",
                subtitleArabic = "عشر آيات عصمة من الفتن",
                reasonArabic = "مناسبة للحفظ الأسبوعي والتكرار الجماعي ×5",
                scope = MemorizationScope.AYAH,
                surahNumber = 18,
                startAyah = 1,
                endAyah = 10,
                juzNumber = 15,
                recommendedRepeatCount = 5
            ),
            HifzSuggestion(
                id = "sug_hashr_end",
                titleArabic = "أواخر سورة الحشر (22 - 24)",
                subtitleArabic = "الأسماء الحسنى في ٣ آيات",
                reasonArabic = "تُثبّت الخشوع ويسهل حفظها بالتكرار المتدرّج ×7",
                scope = MemorizationScope.AYAH,
                surahNumber = 59,
                startAyah = 22,
                endAyah = 24,
                juzNumber = 28,
                recommendedRepeatCount = 7
            )
        )
        MemorizationScope.SURAH -> {
            val candidates = listOf(1, 112, 113, 114, 108, 103, 97, 87, 67, 36, 55, 56, 18)
            val unmemorized = candidates.filterNot { memorizedSurahs.contains(it.toLong()) }
            val pick = (unmemorized + candidates).distinct().take(4)
            pick.map { sNum ->
                val meta = QuranSeedData.allSurahs.firstOrNull { it.number == sNum }
                    ?: QuranSeedData.allSurahs.first()
                HifzSuggestion(
                    id = "sug_surah_$sNum",
                    titleArabic = "سورة ${meta.arabicName}",
                    subtitleArabic = "${meta.ayahCount} آية • تبدأ ص ${meta.startPage}",
                    reasonArabic = if (memorizedSurahs.contains(sNum.toLong())) {
                        "مراجعة وتثبيت إتقان السورة بالتسميع الكامل"
                    } else {
                        "ترشيح ذكي تالٍ لقصر آياتها وعظيم فضلها (تكرار مقترح ×5)"
                    },
                    scope = MemorizationScope.SURAH,
                    surahNumber = sNum,
                    startAyah = 1,
                    endAyah = meta.ayahCount,
                    juzNumber = meta.juzStart,
                    recommendedRepeatCount = 5
                )
            }
        }
        MemorizationScope.JUZ -> {
            val preferredOrder = listOf(30, 29, 28, 1, 2, 27)
            val nextJuz = preferredOrder.firstOrNull { !memorizedJuz.contains(it) } ?: 30
            listOf(nextJuz, 29, 28, 1).distinct().take(4).map { j ->
                val startPage = QuranSeedData.juzStartPages[j - 1]
                val startSurah = QuranSeedData.getSurahByPage(startPage)
                HifzSuggestion(
                    id = "sug_juz_$j",
                    titleArabic = "الجزء $j" + if (j == 30) " (جزء عمّ)" else if (j == 29) " (تبارك)" else if (j == 28) " (قد سمع)" else "",
                    subtitleArabic = "يبدأ من سورة ${startSurah.arabicName} • ص $startPage",
                    reasonArabic = if (!memorizedJuz.contains(j)) {
                        "أنسب جزء تالٍ لخطة التدرّج في الحفظ (تكرار الآيات ×5)"
                    } else {
                        "مراجعة دورية متقنة للجزء $j وتسميعه"
                    },
                    scope = MemorizationScope.JUZ,
                    surahNumber = startSurah.number,
                    startAyah = 1,
                    endAyah = startSurah.ayahCount,
                    juzNumber = j,
                    recommendedRepeatCount = 5
                )
            }
        }
        MemorizationScope.FULL_QURAN -> listOf(
            HifzSuggestion(
                id = "sug_full_fatihah",
                titleArabic = "بداية الختمة المرتّلة: الفاتحة وص 1-5",
                subtitleArabic = "الانطلاقة المنظمة لحفظ 604 صفحات كاملة",
                reasonArabic = "ابدأ بالصفحة الأولى ثم تابع بمعدل صفحة أو 5 آيات يوميًا",
                scope = MemorizationScope.FULL_QURAN,
                surahNumber = 1,
                startAyah = 1,
                endAyah = 7,
                juzNumber = 1,
                recommendedRepeatCount = 5
            ),
            HifzSuggestion(
                id = "sug_full_end_to_start",
                titleArabic = "البدء من جزء عمّ صعودًا (ص 582)",
                subtitleArabic = "منهج مجرّب لبناء مَلكة الحفظ السريعة",
                reasonArabic = "تدرّج من قصار السور نحو سورة البقرة مع مراجعة يومية ثابتة",
                scope = MemorizationScope.FULL_QURAN,
                surahNumber = 78,
                startAyah = 1,
                endAyah = 40,
                juzNumber = 30,
                recommendedRepeatCount = 5
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemorizationCenterScreen(
    memorizedSurahs: List<Long>,
    memorizedJuz: List<Int>,
    hifzTargets: List<HifzTargetRecord>,
    fullMushafDailyPace: String,
    targetAyahs: List<AyahData>,
    isLoadingTargetAyahs: Boolean,
    audioState: AudioPlaybackState,
    isRecordingVoice: Boolean,
    recordedWaveform: List<Float>,
    hasRecordedAudio: Boolean,
    isSyncPlaying: Boolean,
    voiceComparisonState: VoiceComparisonUiState,
    onLoadTargetAyahs: (
        scope: MemorizationScope,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        juzNumber: Int,
        mushafPage: Int
    ) -> Unit,
    onStartRepetitionPlayback: (
        ayahs: List<AyahData>,
        startAyahIndex: Int,
        perAyahRepeatCount: Int,
        continuousSingleAyah: Boolean,
        loopWholeRange: Boolean
    ) -> Unit,
    onUpdateRepeatConfig: (repeatCount: Int?, continuousSingleAyah: Boolean, loopWholeRange: Boolean) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSetDailyPace: (String) -> Unit,
    onConfirmTarget: (
        scope: MemorizationScope,
        titleArabic: String,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        juzNumber: Int,
        dailyPaceLabel: String,
        ayahCount: Int,
        isTasmiPassed: Boolean
    ) -> Unit,
    onDeleteConfirmedTarget: (String) -> Unit,
    onRecordHifzReview: (id: String, scorePercent: Int) -> Unit = { _, _ -> },
    onToggleMemorizedJuz: (Int) -> Unit,
    onToggleMemorizedSurah: (Int) -> Unit = {},
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onStopAndAnalyzeVoiceRecording: (AyahData?, String) -> Unit = { _, _ -> onStopVoiceRecording() },
    onPlaySyncComparison: (surah: Int, ayah: Int, reciterId: String, playUser: Boolean, playSheikh: Boolean) -> Unit,
    onStopSyncComparison: () -> Unit,
    onAnalyzeVoiceComparison: (AyahData, reciterId: String) -> Unit,
    onOpenSurahInReader: (Int) -> Unit,
    onOpenAyahInReader: (surah: Int, ayah: Int) -> Unit = { s, _ -> onOpenSurahInReader(s) },
    mistakesBank: List<com.example.core.HifzMistakeEntry> = emptyList(),
    holderName: String = "حامل القرآن",
    shadowingGapEnabled: Boolean = false,
    onToggleShadowingGap: (Boolean) -> Unit = {},
    onToggleMistakeResolved: (String) -> Unit = {},
    onDeleteMistake: (String) -> Unit = {},
    onNotify: (String) -> Unit
) {
    var activeScope by remember { mutableStateOf(MemorizationScope.AYAH) }
    var selectedSurahNumber by remember { mutableIntStateOf(2) } // Default البقرة آية الكرسي showcase or الفاتحة
    var startAyahNumber by remember { mutableIntStateOf(255) }
    var endAyahNumber by remember { mutableIntStateOf(255) }
    var isSingleAyahOnly by remember { mutableStateOf(true) }
    var selectedJuzNumber by remember { mutableIntStateOf(30) }
    var selectedMushafPage by remember { mutableIntStateOf(1) }
    var surahSearchQuery by remember { mutableStateOf("") }

    // Repetition & Replay configuration
    var perAyahRepeatCount by remember { mutableIntStateOf(7) }
    var continuousSingleAyahLoop by remember { mutableStateOf(false) }
    var loopWholeRange by remember { mutableStateOf(true) }
    var activeAyahFocusIndex by remember { mutableIntStateOf(0) }

    // Studio Mode: 0 = التلقين والربط, 1 = اختبار التسميع, 2 = التسميع الصوتي
    var studioMode by remember { mutableIntStateOf(0) }
    // Hiding mode for التلقين: 0 = ظاهر كاملًا, 1 = رؤوس الآي فقط, 2 = إخفاء متدرّج, 3 = مخفي كليًا
    var hideLevel by remember { mutableIntStateOf(0) }
    val revealedAyahKeys = remember { mutableStateMapOf<String, Boolean>() }

    // Quiz / Tasmi' state
    var selectedQuestionType by remember { mutableStateOf(TasmiQuestionType.ALL) }
    var tasmiSeedSalt by remember { mutableIntStateOf(0) }
    var tasmiIndex by remember { mutableIntStateOf(0) }
    var tasmiCorrectCount by remember { mutableIntStateOf(0) }
    var tasmiAttemptedCount by remember { mutableIntStateOf(0) }
    var tasmiLastFeedback by remember { mutableStateOf<String?>(null) }

    // Confirmation dialog state
    var showConfirmDialog by remember { mutableStateOf(false) }

    val selectedSurahMeta = remember(selectedSurahNumber) {
        QuranSeedData.allSurahs.firstOrNull { it.number == selectedSurahNumber } ?: QuranSeedData.allSurahs.first()
    }
    val selectedPaceObj = remember(fullMushafDailyPace) {
        mushafDailyPaces.firstOrNull { it.id == fullMushafDailyPace } ?: mushafDailyPaces[2]
    }

    // Load authentic Uthmani Ayahs whenever selection parameters change
    LaunchedEffect(
        activeScope,
        selectedSurahNumber,
        startAyahNumber,
        endAyahNumber,
        isSingleAyahOnly,
        selectedJuzNumber,
        selectedMushafPage
    ) {
        val effEnd = if (isSingleAyahOnly) startAyahNumber else endAyahNumber
        onLoadTargetAyahs(
            activeScope,
            selectedSurahNumber,
            startAyahNumber,
            effEnd,
            selectedJuzNumber,
            selectedMushafPage
        )
        activeAyahFocusIndex = 0
        tasmiIndex = 0
        tasmiCorrectCount = 0
        tasmiAttemptedCount = 0
        tasmiLastFeedback = null
        revealedAyahKeys.clear()
    }

    val targetTitleArabic = remember(
        activeScope,
        selectedSurahMeta,
        startAyahNumber,
        endAyahNumber,
        isSingleAyahOnly,
        selectedJuzNumber,
        selectedMushafPage
    ) {
        when (activeScope) {
            MemorizationScope.AYAH -> {
                val effEnd = if (isSingleAyahOnly) startAyahNumber else maxOf(startAyahNumber, endAyahNumber)
                val effStart = minOf(startAyahNumber, effEnd)
                if (effStart == effEnd) {
                    "سورة ${selectedSurahMeta.arabicName} • الآية $effStart"
                } else {
                    "سورة ${selectedSurahMeta.arabicName} • الآيات $effStart–$effEnd"
                }
            }
            MemorizationScope.SURAH -> "سورة ${selectedSurahMeta.arabicName} كاملة (${selectedSurahMeta.ayahCount} آية)"
            MemorizationScope.JUZ -> "الجزء $selectedJuzNumber كاملًا"
            MemorizationScope.FULL_QURAN -> "كامل المصحف المرتّل • ورد صفحة $selectedMushafPage"
        }
    }

    val activeFocusAyah = targetAyahs.getOrNull(activeAyahFocusIndex.coerceIn(0, (targetAyahs.size - 1).coerceAtLeast(0)))
    val tasmiQuestions = remember(targetAyahs, selectedQuestionType, tasmiSeedSalt) {
        HifzTasmiEngine.generateTasmiQuestions(
            ayahs = targetAyahs,
            filterType = selectedQuestionType,
            seedSalt = tasmiSeedSalt
        )
    }
    val tasmiScorePercent = if (tasmiAttemptedCount > 0) (tasmiCorrectCount * 100) / tasmiAttemptedCount else 0
    val isTasmiVerified = (tasmiScorePercent >= 70 && tasmiAttemptedCount >= minOf(2, tasmiQuestions.size.coerceAtLeast(1))) ||
        (voiceComparisonState is VoiceComparisonUiState.Success && voiceComparisonState.analysis.overallScore >= 75)

    val suggestions = remember(activeScope, memorizedSurahs, memorizedJuz) {
        buildSuggestionsForScope(activeScope, memorizedSurahs, memorizedJuz)
    }

    val isSheikhCurrentlyPlayingHere = (audioState.isPlaying || audioState.isPreparing) &&
        targetAyahs.any { it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memorization_center_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Attention-Grabbing Luminous Hifz Studio Hero Card
        item {
            GoldFramedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                showPattern = true
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0A4735),
                                    Color(0xFF0E5C45),
                                    Color(0xFF157659)
                                )
                            )
                        )
                ) {
                    IslamicGeometricBackground(
                        modifier = Modifier.matchParentSize(),
                        tint = GoldAccent,
                        alpha = 0.14f
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "استوديو الحفظ والتكرار والتسميع",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFF8E8)
                                    )
                                }
                                Text(
                                    text = "احفظ آية أو سورة أو جزءًا مع تسميع صوتي يقارن تلاوتك بالقاعدة المحلية لاكتشاف أخطاء التجويد والحفظ بدون إنترنت",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE7DFC9)
                                )
                            }

                            val memorizedSurahAyahs = remember(memorizedSurahs) {
                                QuranSeedData.allSurahs
                                    .filter { memorizedSurahs.contains(it.number.toLong()) }
                                    .sumOf { it.ayahCount }
                            }
                            val savedTargetsAyahs = remember(hifzTargets) {
                                hifzTargets.sumOf { it.ayahCount }
                            }
                            val coveredAyahs = maxOf(memorizedSurahAyahs, savedTargetsAyahs).coerceAtMost(6236)
                            val avgMastery = remember(hifzTargets) {
                                if (hifzTargets.isEmpty()) 0 else (hifzTargets.sumOf { it.masteryScore } / hifzTargets.size).coerceIn(0, 100)
                            }
                            val rawFraction = (
                                (coveredAyahs / 6236f) * 0.45f +
                                    (memorizedJuz.size / 30f) * 0.35f +
                                    (if (hifzTargets.isNotEmpty()) (avgMastery / 100f) * 0.20f else 0f)
                                ).coerceIn(0f, 1f)
                            val displayFraction = rawFraction.coerceIn(0.03f, 1f)
                            val overallPercentInt = (rawFraction * 100f).toInt().coerceIn(0, 100)

                            Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.22f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = GoldAccent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * displayFraction,
                                        useCenter = false,
                                        style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "$overallPercentInt%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                            }
                        }

                        // Clear Overall Memorization & Mastery Progress Bar
                        Surface(
                            color = Color.Black.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hifz_overall_progress_card")
                        ) {
                            val memorizedSurahAyahsInner = remember(memorizedSurahs) {
                                QuranSeedData.allSurahs
                                    .filter { memorizedSurahs.contains(it.number.toLong()) }
                                    .sumOf { it.ayahCount }
                            }
                            val coveredAyahsInner = maxOf(memorizedSurahAyahsInner, hifzTargets.sumOf { it.ayahCount }).coerceAtMost(6236)
                            val avgMasteryInner = if (hifzTargets.isEmpty()) 0 else (hifzTargets.sumOf { it.masteryScore } / hifzTargets.size).coerceIn(0, 100)
                            val progressBarFraction = (
                                (coveredAyahsInner / 6236f) * 0.45f +
                                    (memorizedJuz.size / 30f) * 0.35f +
                                    (if (hifzTargets.isNotEmpty()) (avgMasteryInner / 100f) * 0.20f else 0f)
                                ).coerceIn(0f, 1f)
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "نسبة التقدم في الحفظ: ${(progressBarFraction * 100).toInt()}% ($coveredAyahsInner / 6236 آية)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFF8E8)
                                    )
                                    Text(
                                        text = "بدون إنترنت ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progressBarFraction.coerceIn(0.01f, 1f) },
                                    color = GoldAccent,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("hifz_overall_progress_bar")
                                )
                            }
                        }

                        val dueReviewCount = remember(hifzTargets) {
                            hifzTargets.count { HifzTasmiEngine.isTargetDueForReview(it) }
                        }
                        val avgMasteryBadge = remember(hifzTargets) {
                            if (hifzTargets.isEmpty()) 0 else (hifzTargets.sumOf { it.masteryScore } / hifzTargets.size).coerceIn(0, 100)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HifzStatBadge(
                                label = "السور",
                                value = "${memorizedSurahs.size}/114",
                                modifier = Modifier.weight(1f)
                            )
                            HifzStatBadge(
                                label = "الأجزاء",
                                value = "${memorizedJuz.size}/30",
                                modifier = Modifier.weight(1f)
                            )
                            HifzStatBadge(
                                label = "الإتقان",
                                value = "$avgMasteryBadge%",
                                modifier = Modifier.weight(1f)
                            )
                            HifzStatBadge(
                                label = "للمراجعة",
                                value = "$dueReviewCount",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 1b. Smart Spaced Repetition Review Queue (جدول المراجعة المتباعدة الذكي)
        if (hifzTargets.isNotEmpty()) {
            item {
                HifzReviewQueueCard(
                    hifzTargets = hifzTargets,
                    onLoadTargetForReview = { rec ->
                        activeScope = rec.scope
                        selectedSurahNumber = rec.surahNumber
                        startAyahNumber = rec.startAyah
                        endAyahNumber = rec.endAyah
                        isSingleAyahOnly = rec.startAyah == rec.endAyah
                        selectedJuzNumber = rec.juzNumber
                        studioMode = 0
                        hideLevel = 1
                        onNotify("تم استدعاء «${rec.titleArabic}» للمراجعة والتسميع")
                    },
                    onMarkReviewed = { rec ->
                        val recordedScore = maxOf(
                            rec.masteryScore,
                            if (isTasmiVerified) maxOf(tasmiScorePercent, 85) else 85
                        )
                        onRecordHifzReview(rec.id, recordedScore)
                        onNotify("تم توثيق مراجعة «${rec.titleArabic}» وجدولة الموعد القادم ✓")
                    }
                )
            }
        }

        // 2. Scope Selector (آية محددة • سورة • جزء • كامل المصحف المرتل)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "١. حدّد نطاق الحفظ المطلوب:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MemorizationScope.entries.forEach { scope ->
                            val selected = activeScope == scope
                            FilterChip(
                                selected = selected,
                                onClick = { activeScope = scope },
                                label = {
                                    Text(
                                        scope.labelArabic,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hifz_scope_${scope.id}")
                            )
                        }
                    }
                    Text(
                        text = activeScope.shortDescriptionArabic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Target Customization Panel (Specific Ayah / Range / Surah / Juz / Full Mushaf)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "٢. اختر الموضع الدقيق للحفظ والتكرار:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    when (activeScope) {
                        MemorizationScope.AYAH, MemorizationScope.SURAH -> {
                            OutlinedTextField(
                                value = surahSearchQuery,
                                onValueChange = { surahSearchQuery = it },
                                label = { Text("ابحث عن السورة بالاسم أو الرقم...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filteredSurahs = remember(surahSearchQuery) {
                                val q = surahSearchQuery.trim()
                                if (q.isBlank()) QuranSeedData.allSurahs
                                else QuranSeedData.allSurahs.filter {
                                    it.arabicName.contains(q) || it.number.toString() == q
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filteredSurahs, key = { it.number }) { s ->
                                    val isMem = memorizedSurahs.contains(s.number.toLong())
                                    FilterChip(
                                        selected = selectedSurahNumber == s.number,
                                        onClick = {
                                            selectedSurahNumber = s.number
                                            startAyahNumber = 1
                                            endAyahNumber = minOf(5, s.ayahCount)
                                        },
                                        label = {
                                            Text(
                                                text = "${s.number}. ${s.arabicName}" + if (isMem) " ✓" else ""
                                            )
                                        }
                                    )
                                }
                            }

                            if (activeScope == MemorizationScope.SURAH) {
                                val isSelectedSurahSaved = memorizedSurahs.contains(selectedSurahMeta.number.toLong())
                                OutlinedButton(
                                    onClick = { onToggleMemorizedSurah(selectedSurahMeta.number) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    if (isSelectedSurahSaved) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        if (isSelectedSurahSaved) {
                                            "سورة ${selectedSurahMeta.arabicName} محفوظة بالكامل ✓ (اضغط للإلغاء)"
                                        } else {
                                            "تحديد سورة ${selectedSurahMeta.arabicName} كمحفوظة بالكامل"
                                        }
                                    )
                                }
                            }

                            if (activeScope == MemorizationScope.AYAH) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = isSingleAyahOnly,
                                        onClick = {
                                            isSingleAyahOnly = true
                                            endAyahNumber = startAyahNumber
                                        },
                                        label = { Text("آية محددة بعينها") },
                                        modifier = Modifier.testTag("hifz_single_ayah_chip")
                                    )
                                    FilterChip(
                                        selected = !isSingleAyahOnly,
                                        onClick = {
                                            isSingleAyahOnly = false
                                            if (endAyahNumber <= startAyahNumber) {
                                                endAyahNumber = minOf(startAyahNumber + 4, selectedSurahMeta.ayahCount)
                                            }
                                        },
                                        label = { Text("نطاق آيات (من – إلى)") },
                                        modifier = Modifier.testTag("hifz_range_ayahs_chip")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AyahStepperControl(
                                        label = if (isSingleAyahOnly) "رقم الآية" else "من الآية",
                                        value = startAyahNumber.coerceIn(1, selectedSurahMeta.ayahCount),
                                        maxValue = selectedSurahMeta.ayahCount,
                                        onChange = { nextVal ->
                                            startAyahNumber = nextVal
                                            if (isSingleAyahOnly || endAyahNumber < nextVal) {
                                                endAyahNumber = nextVal
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!isSingleAyahOnly) {
                                        AyahStepperControl(
                                            label = "إلى الآية",
                                            value = endAyahNumber.coerceIn(startAyahNumber, selectedSurahMeta.ayahCount),
                                            maxValue = selectedSurahMeta.ayahCount,
                                            minValue = startAyahNumber,
                                            onChange = { endAyahNumber = it },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        MemorizationScope.JUZ -> {
                            Text(
                                text = "اختر أي جزء من الأجزاء الثلاثين للبدء في حفظه وتسميعه:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items((1..30).toList(), key = { it }) { juz ->
                                    val isMem = memorizedJuz.contains(juz)
                                    FilterChip(
                                        selected = selectedJuzNumber == juz,
                                        onClick = { selectedJuzNumber = juz },
                                        label = { Text("الجزء $juz" + if (isMem) " ✓" else "") }
                                    )
                                }
                            }
                        }

                        MemorizationScope.FULL_QURAN -> {
                            Text(
                                text = "اختر الوتيرة اليومية لخطة حفظ المصحف المرتّل كاملًا (604 صفحات):",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                mushafDailyPaces.forEach { pace ->
                                    FilterChip(
                                        selected = fullMushafDailyPace == pace.id,
                                        onClick = { onSetDailyPace(pace.id) },
                                        label = { Text(pace.titleArabic) }
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "الخطة المختارة: ${selectedPaceObj.titleArabic} • ${selectedPaceObj.durationEstimateArabic}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            AyahStepperControl(
                                label = "صفحة اليوم في المصحف المرتّل (من 1 إلى 604)",
                                value = selectedMushafPage.coerceIn(1, 604),
                                maxValue = 604,
                                onChange = { selectedMushafPage = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 4. Smart Hifz & Tasmi' Suggestions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldAccent)
                    Text(
                        text = "اقتراحات ذكية للحفظ والتسميع",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(suggestions, key = { it.id }) { sug ->
                        GoldFramedCard(
                            modifier = Modifier
                                .width(275.dp)
                                .clickable {
                                    activeScope = sug.scope
                                    selectedSurahNumber = sug.surahNumber
                                    startAyahNumber = sug.startAyah
                                    endAyahNumber = sug.endAyah
                                    isSingleAyahOnly = sug.startAyah == sug.endAyah
                                    selectedJuzNumber = sug.juzNumber
                                    perAyahRepeatCount = sug.recommendedRepeatCount
                                    if (sug.scope == MemorizationScope.FULL_QURAN) {
                                        selectedMushafPage = QuranSeedData.juzStartPages[sug.juzNumber - 1]
                                    }
                                    onNotify("تم تجهيز المقترح: ${sug.titleArabic} بتكرار ×${sug.recommendedRepeatCount}")
                                }
                                .testTag("hifz_suggestion_${sug.id}"),
                            showPattern = true
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sug.titleArabic,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sug.subtitleArabic,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sug.reasonArabic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = GoldAccent.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "تكرار مقترح ×${sug.recommendedRepeatCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "تطبيق ↙",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. CORE AUDIO REPETITION & REPLAY STUDIO (تكرار الآيات والإعادة والترديد)
        item {
            GoldFramedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("hifz_repetition_studio_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                showPattern = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مركز التكرار والإعادة والترتيل",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "$targetTitleArabic • ${targetAyahs.size} آية",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isSheikhCurrentlyPlayingHere) {
                            val passBadge = when (audioState.repeatMode) {
                                AudioRepeatMode.REPEAT_AYAH -> "إعادة مستمرة للآية ∞"
                                AudioRepeatMode.CUSTOM_HIFZ -> "تكرار ${audioState.hifzCurrentPass}/${audioState.hifzRepeatTarget}"
                                else -> "يعمل الآن ▶"
                            }
                            Surface(
                                color = GoldAccent,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = passBadge,
                                    color = Color(0xFF281B00),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Active focused verse preview strip
                    if (activeFocusAyah != null) {
                        val focusSurahName = QuranSeedData.allSurahs.firstOrNull {
                            it.number == activeFocusAyah.surahNumber
                        }?.arabicName ?: ""
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الآية المركّزة الآن: $focusSurahName (${activeFocusAyah.ayahNumber})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activeAyahFocusIndex + 1} / ${targetAyahs.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "﴿${activeFocusAyah.textArabic}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 40.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Repetition count per Ayah
                    Text(
                        text = "عدد مرات تكرار كل آية:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 5, 7, 10, 15, 20).forEach { count ->
                            FilterChip(
                                selected = !continuousSingleAyahLoop && perAyahRepeatCount == count,
                                onClick = {
                                    continuousSingleAyahLoop = false
                                    perAyahRepeatCount = count
                                    onUpdateRepeatConfig(count, false, loopWholeRange)
                                },
                                label = {
                                    Text(if (count == 1) "مرة (×1)" else "×$count مرات")
                                },
                                modifier = Modifier.testTag("hifz_repeat_chip_$count")
                            )
                        }
                        FilterChip(
                            selected = continuousSingleAyahLoop,
                            onClick = {
                                continuousSingleAyahLoop = true
                                onUpdateRepeatConfig(perAyahRepeatCount, true, loopWholeRange)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.RepeatOne, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("تكرار الآية بلا توقف ∞") },
                            modifier = Modifier.testTag("hifz_repeat_chip_infinite")
                        )
                    }

                    // Loop whole selected section + Speed controls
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
                            Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "إعادة المقطع بالكامل تلقائيًا",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = loopWholeRange,
                            onCheckedChange = { checked ->
                                loopWholeRange = checked
                                onUpdateRepeatConfig(perAyahRepeatCount, continuousSingleAyahLoop, checked)
                            },
                            modifier = Modifier.testTag("hifz_loop_range_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text("السرعة:", style = MaterialTheme.typography.labelLarge)
                        listOf(0.75f to "متأنٍّ 0.75x", 1.0f to "عادي 1x", 1.25f to "مراجعة 1.25x").forEach { (spd, lbl) ->
                            FilterChip(
                                selected = abs(audioState.playbackSpeed - spd) < 0.05f,
                                onClick = { onSetPlaybackSpeed(spd) },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }

                    // Big Primary Play/Repeat Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            enabled = targetAyahs.isNotEmpty() && !isLoadingTargetAyahs,
                            onClick = {
                                if (isSheikhCurrentlyPlayingHere) {
                                    onTogglePlayPause()
                                } else {
                                    onStartRepetitionPlayback(
                                        targetAyahs,
                                        activeAyahFocusIndex,
                                        perAyahRepeatCount,
                                        continuousSingleAyahLoop,
                                        loopWholeRange
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = Color(0xFF281B00)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("hifz_start_repetition_button")
                        ) {
                            if (isLoadingTargetAyahs) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (audioState.isPlaying && isSheikhCurrentlyPlayingHere) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (audioState.isPlaying && isSheikhCurrentlyPlayingHere) {
                                        "إيقاف مؤقت"
                                    } else if (continuousSingleAyahLoop) {
                                        "ابدأ التكرار المستمر ∞"
                                    } else {
                                        "ابدأ الترتيل والتكرار (×$perAyahRepeatCount)"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isSheikhCurrentlyPlayingHere) {
                            OutlinedButton(
                                onClick = onStopAudio,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .height(50.dp)
                                    .testTag("hifz_stop_audio_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "إيقاف")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف")
                            }
                        } else if (activeFocusAyah != null) {
                            OutlinedButton(
                                onClick = {
                                    onStartRepetitionPlayback(
                                        listOf(activeFocusAyah),
                                        0,
                                        perAyahRepeatCount.coerceAtLeast(3),
                                        continuousSingleAyahLoop,
                                        true
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(50.dp)
                                    .testTag("hifz_replay_focused_ayah_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "إعادة الآية")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إعادة الآية")
                            }
                        }
                    }
                }
            }
        }

        // 6. Three Interactive Hifz & Tasmi' Workstation Modes (التلقين والربط • اختبار التسميع • التسميع الصوتي)
        item {
            HifzTasmiWorkstationCard(
                targetAyahs = targetAyahs,
                activeAyahFocusIndex = activeAyahFocusIndex,
                onUpdateFocusIndex = { activeAyahFocusIndex = it },
                studioMode = studioMode,
                onSelectStudioMode = { studioMode = it },
                hideLevel = hideLevel,
                onSelectHideLevel = { hideLevel = it },
                revealedAyahKeys = revealedAyahKeys,
                audioState = audioState,
                perAyahRepeatCount = perAyahRepeatCount,
                continuousSingleAyahLoop = continuousSingleAyahLoop,
                loopWholeRange = loopWholeRange,
                onStartRepetitionPlayback = onStartRepetitionPlayback,
                tasmiQuestions = tasmiQuestions,
                selectedQuestionType = selectedQuestionType,
                onSelectQuestionType = { qType ->
                    selectedQuestionType = qType
                    tasmiIndex = 0
                    tasmiLastFeedback = null
                },
                tasmiIndex = tasmiIndex,
                tasmiCorrectCount = tasmiCorrectCount,
                tasmiAttemptedCount = tasmiAttemptedCount,
                tasmiLastFeedback = tasmiLastFeedback,
                isTasmiVerified = isTasmiVerified,
                onAnswerTasmiQuestion = { q, submitted ->
                    tasmiAttemptedCount++
                    val isCorrect = when (q.type) {
                        TasmiQuestionType.DICTATION_TYPING ->
                            HifzTasmiEngine.matchesArabicTasmiInput(submitted, q.expectedAnswer)
                        else -> submitted == q.expectedAnswer
                    }
                    if (isCorrect) {
                        tasmiCorrectCount++
                        tasmiLastFeedback = "إجابة متقنة ✓ بارك الله في حفظك"
                    } else {
                        tasmiLastFeedback = "الصواب: ${q.expectedAnswer} — راجع الآية ${q.ayahNumber}"
                    }
                    tasmiIndex++
                },
                onRestartTasmiRound = {
                    tasmiSeedSalt++
                    tasmiIndex = 0
                    tasmiCorrectCount = 0
                    tasmiAttemptedCount = 0
                    tasmiLastFeedback = null
                },
                onRequestConfirmTarget = { showConfirmDialog = true },
                isRecordingVoice = isRecordingVoice,
                recordedWaveform = recordedWaveform,
                hasRecordedAudio = hasRecordedAudio,
                isSyncPlaying = isSyncPlaying,
                voiceComparisonState = voiceComparisonState,
                onStartVoiceRecording = onStartVoiceRecording,
                onStopVoiceRecording = onStopVoiceRecording,
                onStopAndAnalyzeVoiceRecording = onStopAndAnalyzeVoiceRecording,
                onPlaySyncComparison = onPlaySyncComparison,
                onStopSyncComparison = onStopSyncComparison,
                onAnalyzeVoiceComparison = onAnalyzeVoiceComparison
            )
        }

        // 7. EXPLICIT CONFIRMATION OF WHAT IS TO BE MEMORIZED ("تأكيد المطلوب حفظه")
        item {
            GoldFramedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                containerColor = MaterialTheme.colorScheme.surface,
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
                            Icon(Icons.Default.Verified, contentDescription = null, tint = GoldAccent)
                            Text(
                                text = "٤. تأكيد المطلوب حفظه واعتماده",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isTasmiVerified) {
                            Surface(
                                color = Color(0xFF0E7C5B).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "تم التحقق بالتسميع ✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF0E7C5B),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "المطلوب حفظه الآن: $targetTitleArabic (${targetAyahs.size} آية)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "عند التأكيد سيُحفظ هذا الهدف في سجل حفظك المؤكد مع تحديث إحصائيات السور والأجزاء وخطتك اليومية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            enabled = targetAyahs.isNotEmpty(),
                            onClick = { showConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("hifz_confirm_target_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdded, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تأكيد المطلوب حفظه ✓", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onOpenSurahInReader(selectedSurahNumber) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فتح بالمصحف")
                        }
                    }
                }
            }
        }

        // 7b. Advanced Hifz Tools (Mistakes Bank, Analytics, Mutashabihat, Link Drills, Pomodoro, 3-Day Rule, Placement Quiz, Certificate)
        item {
            com.example.ui.components.HifzAdvancedTrainingHubCard(
                targetAyahs = targetAyahs,
                hifzTargets = hifzTargets,
                mistakesBank = mistakesBank,
                memorizedSurahsCount = memorizedSurahs.size,
                memorizedJuzCount = memorizedJuz.size,
                holderName = holderName,
                shadowingGapEnabled = shadowingGapEnabled,
                onToggleShadowingGap = onToggleShadowingGap,
                onToggleMistakeResolved = onToggleMistakeResolved,
                onDeleteMistake = onDeleteMistake,
                onJumpToAyah = onOpenAyahInReader,
                onLoadRecentTarget = { rec ->
                    activeScope = rec.scope
                    selectedSurahNumber = rec.surahNumber
                    startAyahNumber = rec.startAyah
                    endAyahNumber = rec.endAyah
                    isSingleAyahOnly = rec.startAyah == rec.endAyah
                    selectedJuzNumber = rec.juzNumber
                    studioMode = 0
                    onNotify("تم فتح ورد الـ ٣ أيام: ${rec.titleArabic}")
                },
                onApplyRecommendedPace = { paceId -> onSetDailyPace(paceId) },
                onNotify = onNotify
            )
        }

        // 8. Confirmed Targets Registry ("سجل الحفظ المؤكد")
        if (hifzTargets.isNotEmpty()) {
            item {
                Text(
                    text = "سجل الأوراد المؤكد حفظها (${hifzTargets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                )
            }
            items(hifzTargets, key = { it.id }) { rec ->
                HifzSavedTargetCard(
                    rec = rec,
                    onLoadTarget = { target ->
                        activeScope = target.scope
                        selectedSurahNumber = target.surahNumber
                        startAyahNumber = target.startAyah
                        endAyahNumber = target.endAyah
                        isSingleAyahOnly = target.startAyah == target.endAyah
                        selectedJuzNumber = target.juzNumber
                        onNotify("تم استدعاء الورد للتكرار والمراجعة")
                    },
                    onQuickMarkReviewed = { target ->
                        onRecordHifzReview(target.id, maxOf(target.masteryScore, 85))
                        onNotify("تم توثيق مراجعة «${target.titleArabic}» ✓")
                    },
                    onDeleteTarget = onDeleteConfirmedTarget
                )
            }
        }

        // 9. 30-Juz Full Mushaf Completion Map
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "خريطة حفظ الأجزاء الثلاثين (${memorizedJuz.size} من 30 جزءًا)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { (memorizedJuz.size / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..30).forEach { juz ->
                            val done = memorizedJuz.contains(juz)
                            FilterChip(
                                selected = done,
                                onClick = { onToggleMemorizedJuz(juz) },
                                label = { Text("ج$juz" + if (done) " ✓" else "") }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(48.dp)) }
    }

    if (showConfirmDialog) {
        val effStart = minOf(startAyahNumber, endAyahNumber)
        val effEnd = if (isSingleAyahOnly) startAyahNumber else maxOf(startAyahNumber, endAyahNumber)
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = { Icon(Icons.Default.Verified, contentDescription = null, tint = GoldAccent) },
            title = {
                Text("تأكيد المطلوب حفظه", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("النطاق: ${activeScope.labelArabic}", fontWeight = FontWeight.SemiBold)
                    Text("المحتوى: $targetTitleArabic")
                    Text("عدد الآيات المشمولة: ${targetAyahs.size} آية")
                    if (activeScope == MemorizationScope.FULL_QURAN) {
                        Text("الوتيرة اليومية: ${selectedPaceObj.titleArabic}")
                    }
                    Text(
                        text = if (isTasmiVerified) {
                            "التسميع: تم اجتياز التسميع بنجاح ✓"
                        } else {
                            "ملاحظة: يمكنك التثبيت الآن أو إكمال اختبار التسميع أولًا لوسم الورد بشارة الإتقان."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmTarget(
                            activeScope,
                            targetTitleArabic,
                            selectedSurahNumber,
                            effStart,
                            effEnd,
                            selectedJuzNumber,
                            if (activeScope == MemorizationScope.FULL_QURAN) selectedPaceObj.titleArabic else "",
                            targetAyahs.size,
                            isTasmiVerified
                        )
                        showConfirmDialog = false
                    },
                    modifier = Modifier.testTag("hifz_dialog_confirm_save_button")
                ) {
                    Text("تأكيد وتثبيت الحفظ ✓")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("مراجعة قبل التأكيد")
                }
            }
        )
    }
}

@Composable
private fun HifzStatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GoldAccent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFF8E8)
            )
        }
    }
}

@Composable
private fun AyahStepperControl(
    label: String,
    value: Int,
    maxValue: Int,
    minValue: Int = 1,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    enabled = value > minValue,
                    onClick = { onChange((value - 1).coerceIn(minValue, maxValue)) }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "إنقاص")
                }
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    enabled = value < maxValue,
                    onClick = { onChange((value + 1).coerceIn(minValue, maxValue)) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "زيادة")
                }
            }
        }
    }
}
