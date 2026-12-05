package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.AudioPlaybackState
import com.example.audio.OfflineRecitationComparator
import com.example.core.HifzHideMode
import com.example.core.HifzTasmiEngine
import com.example.core.QuranTajweedExtractor
import com.example.core.TasmiQuestionType
import com.example.core.TasmiQuizQuestion
import com.example.data.local.AssetDataLoader
import com.example.data.model.AyahData
import com.example.data.model.HifzTargetRecord
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.RecitationWordStatus
import com.example.ui.viewmodel.VoiceComparisonUiState
import java.util.Locale

@Composable
fun HifzReviewQueueCard(
    hifzTargets: List<HifzTargetRecord>,
    onLoadTargetForReview: (HifzTargetRecord) -> Unit,
    onMarkReviewed: (HifzTargetRecord) -> Unit
) {
    if (hifzTargets.isEmpty()) return

    val prioritized = remember(hifzTargets) {
        HifzTasmiEngine.sortTargetsByReviewPriority(hifzTargets)
    }
    val dueCount = remember(prioritized) {
        prioritized.count { HifzTasmiEngine.isTargetDueForReview(it) }
    }
    val avgMastery = remember(hifzTargets) {
        (hifzTargets.sumOf { it.masteryScore } / hifzTargets.size).coerceIn(0, 100)
    }

    GoldFramedCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("hifz_review_queue_card"),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = GoldAccent)
                    Text(
                        text = "جدول المراجعة المتباعدة الذكي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = if (dueCount > 0) GoldAccent.copy(alpha = 0.2f) else Color(0xFF0E7C5B).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (dueCount > 0) "$dueCount مستحق اليوم" else "كل الأوراد متقنة ($avgMastery%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (dueCount > 0) GoldAccent else Color(0xFF0E7C5B),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "المتابعة الذكية لثبات حفظك (الماضي القريب والبعيد) • متوسط الإتقان: $avgMastery%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            prioritized.take(3).forEach { rec ->
                val isDue = HifzTasmiEngine.isTargetDueForReview(rec)
                val statusLabel = HifzTasmiEngine.reviewStatusLabelArabic(rec)
                Surface(
                    color = if (isDue) {
                        GoldAccent.copy(alpha = 0.09f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isDue) GoldAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.titleArabic,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$statusLabel • مراجعات: ${rec.reviewCount} • إتقان ${rec.masteryScore}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDue) GoldAccent else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onLoadTargetForReview(rec) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hifz_review_load_${rec.id}")
                            ) {
                                Text("تسميع ومراجعة")
                            }
                            Button(
                                onClick = { onMarkReviewed(rec) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDue) GoldAccent else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isDue) Color(0xFF281B00) else MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hifz_mark_reviewed_${rec.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تمت المراجعة")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifzTasmiWorkstationCard(
    targetAyahs: List<AyahData>,
    activeAyahFocusIndex: Int,
    onUpdateFocusIndex: (Int) -> Unit,
    studioMode: Int,
    onSelectStudioMode: (Int) -> Unit,
    hideLevel: Int,
    onSelectHideLevel: (Int) -> Unit,
    revealedAyahKeys: MutableMap<String, Boolean>,
    audioState: AudioPlaybackState,
    perAyahRepeatCount: Int,
    continuousSingleAyahLoop: Boolean,
    loopWholeRange: Boolean,
    onStartRepetitionPlayback: (List<AyahData>, Int, Int, Boolean, Boolean) -> Unit,
    tasmiQuestions: List<TasmiQuizQuestion>,
    selectedQuestionType: TasmiQuestionType,
    onSelectQuestionType: (TasmiQuestionType) -> Unit,
    tasmiIndex: Int,
    tasmiCorrectCount: Int,
    tasmiAttemptedCount: Int,
    tasmiLastFeedback: String?,
    isTasmiVerified: Boolean,
    onAnswerTasmiQuestion: (TasmiQuizQuestion, String) -> Unit,
    onRestartTasmiRound: () -> Unit,
    onRequestConfirmTarget: () -> Unit,
    isRecordingVoice: Boolean,
    recordedWaveform: List<Float>,
    hasRecordedAudio: Boolean,
    isSyncPlaying: Boolean,
    voiceComparisonState: VoiceComparisonUiState,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onStopAndAnalyzeVoiceRecording: (AyahData?, String) -> Unit = { _, _ -> onStopVoiceRecording() },
    onPlaySyncComparison: (Int, Int, String, Boolean, Boolean) -> Unit,
    onStopSyncComparison: () -> Unit,
    onAnalyzeVoiceComparison: (AyahData, String) -> Unit
) {
    val context = LocalContext.current
    var linkNextAyah by remember { mutableStateOf(true) }
    var versePageIndex by remember(targetAyahs) { mutableIntStateOf(0) }
    var dictationInput by remember(tasmiIndex, selectedQuestionType) { mutableStateOf("") }
    var showDictationHint by remember(tasmiIndex, selectedQuestionType) { mutableStateOf(false) }
    var blindVoiceMode by remember { mutableStateOf(false) }
    var autoCompareOnStop by remember { mutableStateOf(true) }
    var peekVoiceVerse by remember(activeAyahFocusIndex) { mutableStateOf(false) }
    var selectedEvaluatedWordIndex by remember(activeAyahFocusIndex, voiceComparisonState) { mutableStateOf<Int?>(null) }
    var micDeniedMsg by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMsg = null
            onStartVoiceRecording()
        } else {
            micDeniedMsg = "يلزم إذن الميكروفون للاستماع لتسميعك ومقارنته بتلاوة الشيخ."
        }
    }

    val activeFocusAyah = targetAyahs.getOrNull(
        activeAyahFocusIndex.coerceIn(0, (targetAyahs.size - 1).coerceAtLeast(0))
    )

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
                text = "٣. التلقين والربط والتسميع التفاعلي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to "التلقين والربط",
                    1 to "اختبار التسميع",
                    2 to "التسميع الصوتي"
                ).forEach { (idx, label) ->
                    FilterChip(
                        selected = studioMode == idx,
                        onClick = { onSelectStudioMode(idx) },
                        label = { Text(label, fontSize = 13.sp, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hifz_studio_tab_$idx")
                    )
                }
            }

            when (studioMode) {
                0 -> {
                    // 4 progressive hiding modes + Ayah-to-Ayah linking toggle + batch pagination
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HifzHideMode.entries.forEach { mode ->
                            FilterChip(
                                selected = hideLevel == mode.level,
                                onClick = {
                                    onSelectHideLevel(mode.level)
                                    revealedAyahKeys.clear()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (mode == HifzHideMode.VISIBLE) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.labelArabic) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hifz_hide_level_${mode.level}")
                            )
                        }
                    }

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
                            Icon(Icons.Default.Link, contentDescription = null, tint = GoldAccent)
                            Column {
                                Text(
                                    text = "تلميح ربط الآية بالتالية",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "يعرض أول كلمتين من الآية التالية لتقوية السرد المتواصل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = linkNextAyah,
                            onCheckedChange = { linkNextAyah = it },
                            modifier = Modifier.testTag("hifz_link_next_switch")
                        )
                    }

                    val batchSize = 25
                    val totalBatches = ((targetAyahs.size + batchSize - 1) / batchSize).coerceAtLeast(1)
                    val safeBatch = versePageIndex.coerceIn(0, totalBatches - 1)
                    val startOffset = safeBatch * batchSize
                    val visibleSlice = targetAyahs.drop(startOffset).take(batchSize)

                    visibleSlice.forEachIndexed { localIdx, ayah ->
                        val globalIdx = startOffset + localIdx
                        val ayahKey = "${ayah.surahNumber}:${ayah.ayahNumber}"
                        val isRevealed = revealedAyahKeys[ayahKey] == true
                        val displayText = if (isRevealed) {
                            ayah.textArabic
                        } else {
                            HifzTasmiEngine.maskAyahForHifzLevel(ayah.textArabic, hideLevel, ayah.ayahNumber)
                        }
                        val nextLinkHint = if (linkNextAyah) {
                            HifzTasmiEngine.extractNextAyahLinkHint(targetAyahs.getOrNull(globalIdx + 1))
                        } else null

                        val isCurrentAudio = audioState.isPlaying &&
                            audioState.surahNumber == ayah.surahNumber &&
                            audioState.ayahNumber == ayah.ayahNumber

                        Surface(
                            color = if (isCurrentAudio) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateFocusIndex(globalIdx)
                                    if (hideLevel > 0) {
                                        revealedAyahKeys[ayahKey] = !isRevealed
                                    }
                                }
                                .testTag("hifz_verse_item_${ayah.surahNumber}_${ayah.ayahNumber}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = displayText,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 36.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (nextLinkHint != null) {
                                        Text(
                                            text = "← $nextLinkHint",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "آية ${ayah.ayahNumber} • ص ${ayah.pageNumber}" +
                                            if (hideLevel > 0 && !isRevealed) " • اضغط للكشف" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateFocusIndex(globalIdx)
                                        onStartRepetitionPlayback(
                                            targetAyahs,
                                            globalIdx,
                                            perAyahRepeatCount,
                                            continuousSingleAyahLoop,
                                            loopWholeRange
                                        )
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "تشغيل وتكرار الآية",
                                        tint = GoldAccent
                                    )
                                }
                            }
                        }
                    }

                    if (totalBatches > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = safeBatch > 0,
                                onClick = { versePageIndex = (safeBatch - 1).coerceAtLeast(0) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("الدفعة السابقة")
                            }
                            Text(
                                text = "الآيات ${startOffset + 1}–${startOffset + visibleSlice.size} من ${targetAyahs.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            OutlinedButton(
                                enabled = safeBatch < totalBatches - 1,
                                onClick = { versePageIndex = (safeBatch + 1).coerceAtMost(totalBatches - 1) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("الدفعة التالية")
                            }
                        }
                    }
                }

                1 -> {
                    // Multi-mode Interactive Tasmi' Examination Engine
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TasmiQuestionType.entries.forEach { qType ->
                            FilterChip(
                                selected = selectedQuestionType == qType,
                                onClick = { onSelectQuestionType(qType) },
                                label = { Text(qType.labelArabic, fontSize = 12.sp) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hifz_tasmi_mode_${qType.id}")
                            )
                        }
                    }

                    if (tasmiQuestions.isEmpty()) {
                        Text(
                            text = "اختر آية تحتوي على ٣ كلمات فأكثر أو نطاق آيات ليولّد محرك التسميع أسئلة متنوعة تلقائيًا.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val safeIdx = tasmiIndex % tasmiQuestions.size
                        val currentQ = tasmiQuestions[safeIdx]
                        val scorePercent = if (tasmiAttemptedCount > 0) (tasmiCorrectCount * 100) / tasmiAttemptedCount else 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "السؤال ${safeIdx + 1} من ${tasmiQuestions.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Surface(
                                color = if (isTasmiVerified) Color(0xFF0E7C5B).copy(alpha = 0.16f) else GoldAccent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "الإتقان: $tasmiCorrectCount/$tasmiAttemptedCount ($scorePercent%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTasmiVerified) Color(0xFF0E7C5B) else GoldAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ((safeIdx + 1).toFloat() / tasmiQuestions.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Text(
                            text = currentQ.promptTitleArabic,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "﴿${currentQ.promptText}﴾",
                                fontFamily = AmiriFontFamily,
                                fontSize = 23.sp,
                                lineHeight = 40.sp,
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        AnimatedVisibility(visible = tasmiLastFeedback != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tasmiLastFeedback.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (currentQ.type == TasmiQuestionType.DICTATION_TYPING) {
                            OutlinedTextField(
                                value = dictationInput,
                                onValueChange = { dictationInput = it },
                                label = { Text("اكتب الكلمة المفقودة (بدون تشكيل أو به)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hifz_tasmi_dictation_input")
                            )
                            AnimatedVisibility(visible = showDictationHint && currentQ.hintArabic.isNotBlank()) {
                                Text(
                                    text = currentQ.hintArabic,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldAccent
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showDictationHint = !showDictationHint },
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .height(48.dp)
                                        .testTag("hifz_tasmi_hint_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تلميح")
                                }
                                Button(
                                    enabled = dictationInput.isNotBlank(),
                                    onClick = {
                                        val submitted = dictationInput
                                        dictationInput = ""
                                        onAnswerTasmiQuestion(currentQ, submitted)
                                    },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("hifz_tasmi_check_button")
                                ) {
                                    Text("تحقق من التسميع ✓", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentQ.options.forEachIndexed { optIdx, opt ->
                                    Button(
                                        onClick = { onAnswerTasmiQuestion(currentQ, opt) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("hifz_tasmi_option_$optIdx")
                                    ) {
                                        Text(
                                            text = opt,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = if (currentQ.type == TasmiQuestionType.NEXT_AYAH) 17.sp else 20.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onRestartTasmiRound,
                                modifier = Modifier.testTag("hifz_tasmi_restart_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("توليد جولة جديدة")
                            }
                            if (isTasmiVerified) {
                                Button(
                                    onClick = onRequestConfirmTarget,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = Color(0xFF281B00)
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اعتماد الحفظ ✓")
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Tab 2: Offline Automatic Voice Tasmi' & Tajweed/Hifz Error Detection Studio
                    if (activeFocusAyah != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "مقارنة صوتية محلية ١٠٠٪ بدون إنترنت مع قاعدة الشيخ محمود خليل الحصري لكشف أخطاء الحفظ والتجويد",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = activeAyahFocusIndex > 0,
                                onClick = {
                                    onUpdateFocusIndex((activeAyahFocusIndex - 1).coerceAtLeast(0))
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                Text("السابقة")
                            }
                            Text(
                                text = "آية ${activeFocusAyah.ayahNumber} (${activeAyahFocusIndex + 1}/${targetAyahs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            OutlinedButton(
                                enabled = activeAyahFocusIndex < targetAyahs.lastIndex,
                                onClick = {
                                    onUpdateFocusIndex((activeAyahFocusIndex + 1).coerceAtMost(targetAyahs.lastIndex))
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("التالية")
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "إخفاء نص الآية أثناء التسميع الصوتي",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = blindVoiceMode,
                                onCheckedChange = {
                                    blindVoiceMode = it
                                    peekVoiceVerse = false
                                },
                                modifier = Modifier.testTag("hifz_voice_blind_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مقارنة واكتشاف الأخطاء تلقائيًا فور إنهاء التسجيل",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = autoCompareOnStop,
                                onCheckedChange = { autoCompareOnStop = it },
                                modifier = Modifier.testTag("hifz_voice_auto_compare_switch")
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (blindVoiceMode) peekVoiceVerse = !peekVoiceVerse
                                }
                        ) {
                            Text(
                                text = if (blindVoiceMode && !peekVoiceVerse) {
                                    "﴿ الآية مخفية للتسميع من الذاكرة — رتّل ثم اضغط هنا للمراجعة ﴾"
                                } else {
                                    "﴿${activeFocusAyah.textArabic}﴾"
                                },
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 38.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            )
                        }

                        // Dual Reference (Sheikh) vs User Acoustic Waveform Comparison
                        val analyzedResult = (voiceComparisonState as? VoiceComparisonUiState.Success)?.analysis
                        val sheikhRefEnvelope = remember(activeFocusAyah.textArabic, analyzedResult) {
                            if (analyzedResult != null && analyzedResult.sheikhEnvelope.isNotEmpty()) {
                                analyzedResult.sheikhEnvelope
                            } else {
                                val estTimings = AssetDataLoader.computeTimingsForAyah(activeFocusAyah.textArabic, 0L)
                                val estDur = estTimings.lastOrNull()?.endMs ?: 3200L
                                OfflineRecitationComparator.buildReferenceEnvelope(estTimings, estDur)
                            }
                        }
                        val userDisplaySamples = when {
                            isRecordingVoice && recordedWaveform.isNotEmpty() -> recordedWaveform
                            analyzedResult != null && analyzedResult.userAlignedEnvelope.isNotEmpty() -> analyzedResult.userAlignedEnvelope
                            recordedWaveform.isNotEmpty() -> recordedWaveform
                            else -> List(36) { 0.10f }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "موجة القاعدة الصوتية المحلية (الشيخ محمود خليل الحصري)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            AcousticWaveformStrip(
                                samples = sheikhRefEnvelope,
                                barColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            )
                            Text(
                                text = if (isRecordingVoice) "موجة تلاوتك الحية (جارٍ التسجيل...)" else "موجة تلاوتك المسجّلة",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRecordingVoice) MaterialTheme.colorScheme.error else GoldAccent
                            )
                            AcousticWaveformStrip(
                                samples = userDisplaySamples,
                                barColor = if (isRecordingVoice) MaterialTheme.colorScheme.error else GoldAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            )
                        }

                        if (micDeniedMsg != null) {
                            Text(micDeniedMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isRecordingVoice) {
                                        if (autoCompareOnStop) {
                                            onStopAndAnalyzeVoiceRecording(activeFocusAyah, "husary")
                                        } else {
                                            onStopVoiceRecording()
                                        }
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartVoiceRecording()
                                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("hifz_voice_record_button")
                            ) {
                                Icon(if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecordingVoice) "إنهاء وفحص التلاوة" else "سجّل تسميعك")
                            }
                            OutlinedButton(
                                enabled = !isRecordingVoice,
                                onClick = {
                                    if (isSyncPlaying) onStopSyncComparison()
                                    else onPlaySyncComparison(
                                        activeFocusAyah.surahNumber,
                                        activeFocusAyah.ayahNumber,
                                        "husary",
                                        hasRecordedAudio,
                                        true
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(if (isSyncPlaying) Icons.Default.Stop else Icons.Default.GraphicEq, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSyncPlaying) "إيقاف" else if (hasRecordedAudio) "مطابقة بالشيخ" else "سماع الشيخ")
                            }
                        }

                        Button(
                            enabled = hasRecordedAudio && !isRecordingVoice,
                            onClick = { onAnalyzeVoiceComparison(activeFocusAyah, "husary") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("hifz_voice_analyze_button")
                        ) {
                            Text("فحص أخطاء التجويد والحفظ بالقاعدة المحلية")
                        }

                        val ayahRules = remember(activeFocusAyah.textArabic) {
                            QuranTajweedExtractor.extractRules(activeFocusAyah.textArabic, isNightTheme = false).take(3)
                        }
                        if (ayahRules.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "تنبيهات تجويدية لهذه الآية:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    ayahRules.forEach { r ->
                                        Text(
                                            text = "• ${r.titleArabic}: ${r.matchingWords.take(2).joinToString(" ، ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        when (voiceComparisonState) {
                            VoiceComparisonUiState.Idle -> Unit
                            VoiceComparisonUiState.Analyzing -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hifz_voice_analyzing_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                        Text(
                                            text = "جارٍ مقارنة تلاوتك تلقائيًا بالقاعدة الصوتية المحلية...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            is VoiceComparisonUiState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = voiceComparisonState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is VoiceComparisonUiState.Success -> {
                                val analysis = voiceComparisonState.analysis
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hifz_voice_result_card")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "التقييم التلقائي للحفظ والتجويد",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Surface(
                                                color = if (analysis.overallScore >= 75) Color(0xFF0E7C5B) else GoldAccent,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "${analysis.overallScore}%",
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (analysis.overallScore >= 75) Color.White else Color(0xFF281B00),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        // 3 Sub-Scores: Memorization, Tajweed, Rhythm
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            VoiceSubScoreTile(
                                                label = "دقة الحفظ",
                                                value = "${analysis.memorizationScore}%",
                                                accent = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            VoiceSubScoreTile(
                                                label = "التجويد",
                                                value = "${analysis.tajweedScore}%",
                                                accent = GoldAccent,
                                                modifier = Modifier.weight(1f)
                                            )
                                            VoiceSubScoreTile(
                                                label = "الإيقاع",
                                                value = "${analysis.rhythmAlignmentScore}%",
                                                accent = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        if (analysis.sheikhDurationSec > 0.0) {
                                            Text(
                                                text = "المدة: مدتك ${String.format(Locale.US, "%.1f", analysis.userDurationSec)} ث • تلاوة الشيخ ${String.format(Locale.US, "%.1f", analysis.sheikhDurationSec)} ث",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        if (analysis.userDurationSec > 0.1) {
                                            val paceClass = com.example.core.HifzAdvancedEngine.classifyRecitationPace(
                                                durationSec = analysis.userDurationSec,
                                                ayahText = activeFocusAyah.textArabic
                                            )
                                            Surface(
                                                color = GoldAccent.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("hifz_voice_pace_badge")
                                            ) {
                                                Text(
                                                    text = "مرتبة التلاوة: ${paceClass.labelArabic} — ${paceClass.descriptionArabic}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        Text(analysis.pronunciationFeedback, style = MaterialTheme.typography.bodySmall)

                                        // Interactive Word-by-Word Evaluation Map
                                        if (analysis.wordEvaluations.isNotEmpty()) {
                                            Text(
                                                text = "خريطة الكلمات (اضغط على الكلمة لعرض الملاحظة):",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                analysis.wordEvaluations.forEach { wEval ->
                                                    val chipBg = when (wEval.status) {
                                                        RecitationWordStatus.PASS -> Color(0xFF0E7C5B).copy(alpha = 0.14f)
                                                        RecitationWordStatus.TAJWEED_ISSUE -> GoldAccent.copy(alpha = 0.24f)
                                                        RecitationWordStatus.HIFZ_ISSUE -> MaterialTheme.colorScheme.errorContainer
                                                    }
                                                    val chipFg = when (wEval.status) {
                                                        RecitationWordStatus.PASS -> Color(0xFF0E7C5B)
                                                        RecitationWordStatus.TAJWEED_ISSUE -> Color(0xFF7A5800)
                                                        RecitationWordStatus.HIFZ_ISSUE -> MaterialTheme.colorScheme.error
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            selectedEvaluatedWordIndex =
                                                                if (selectedEvaluatedWordIndex == wEval.wordIndex) null else wEval.wordIndex
                                                        },
                                                        color = chipBg,
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .border(
                                                                width = if (selectedEvaluatedWordIndex == wEval.wordIndex) 1.5.dp else 0.7.dp,
                                                                color = chipFg.copy(alpha = 0.6f),
                                                                shape = RoundedCornerShape(10.dp)
                                                            )
                                                            .testTag("hifz_word_eval_${wEval.wordIndex}")
                                                    ) {
                                                        Text(
                                                            text = wEval.wordText,
                                                            fontFamily = AmiriFontFamily,
                                                            fontSize = 18.sp,
                                                            color = chipFg,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            val focusedWordEval = analysis.wordEvaluations.firstOrNull {
                                                it.wordIndex == selectedEvaluatedWordIndex
                                            }
                                            if (focusedWordEval != null && focusedWordEval.noteArabic.isNotBlank()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("hifz_word_eval_focused_note")
                                                ) {
                                                    Text(
                                                        text = "«${focusedWordEval.wordText}»: ${focusedWordEval.noteArabic}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(8.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Explicit Detected Hifz & Tajweed Errors
                                        if (analysis.detectedErrors.isNotEmpty()) {
                                            HorizontalDivider()
                                            Text(
                                                text = "الأخطاء والملاحظات المكتشفة (${analysis.detectedErrors.size}):",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            analysis.detectedErrors.forEach { err ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Warning,
                                                            contentDescription = null,
                                                            tint = GoldAccent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = "[${err.category.labelArabic}] ${err.titleArabic}",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = err.detailArabic,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "✓ لم تُكتشف أخطاء حفظ أو تجويد ظاهرة في هذه المحاولة.",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0E7C5B)
                                            )
                                        }

                                        Text("• نقطة قوة: ${analysis.strengthPoints}", style = MaterialTheme.typography.bodySmall)
                                        Text("• توجيه: ${analysis.improvementTip}", style = MaterialTheme.typography.bodySmall)
                                        if (analysis.overallScore >= 75) {
                                            Button(
                                                onClick = onRequestConfirmTarget,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = GoldAccent,
                                                    contentColor = Color(0xFF281B00)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("hifz_voice_confirm_target_button")
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("تثبيت الحفظ وإضافته لجدول المراجعة ✓", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceSubScoreTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AcousticWaveformStrip(
    samples: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val safeSamples = if (samples.isEmpty()) List(28) { 0.12f } else samples
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(barColor.copy(alpha = 0.08f))
    ) {
        val count = safeSamples.size.coerceAtLeast(1)
        val slotW = size.width / count
        val barW = (slotW * 0.56f).coerceAtLeast(2f)
        safeSamples.forEachIndexed { idx, amp ->
            val barH = (amp.coerceIn(0.08f, 1f) * size.height)
            val topY = (size.height - barH) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(idx * slotW + (slotW - barW) / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
fun HifzSavedTargetCard(
    rec: HifzTargetRecord,
    onLoadTarget: (HifzTargetRecord) -> Unit,
    onQuickMarkReviewed: (HifzTargetRecord) -> Unit,
    onDeleteTarget: (String) -> Unit
) {
    val isDue = HifzTasmiEngine.isTargetDueForReview(rec)
    val reviewLabel = HifzTasmiEngine.reviewStatusLabelArabic(rec)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLoadTarget(rec) },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = rec.scope.labelArabic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (rec.isTasmiPassed) {
                            Text(
                                text = "مجتاز للتسميع ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0E7C5B),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(rec.titleArabic, fontWeight = FontWeight.Bold)
                    val metaLine = buildString {
                        append("${rec.ayahCount} آية • إتقان ${rec.masteryScore}%")
                        if (rec.dailyPaceLabel.isNotBlank()) append(" • ${rec.dailyPaceLabel}")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$reviewLabel • عدد المراجعات: ${rec.reviewCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDue) GoldAccent else MaterialTheme.colorScheme.secondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onQuickMarkReviewed(rec) },
                        modifier = Modifier.testTag("hifz_saved_review_btn_${rec.id}")
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "توثيق مراجعة",
                            tint = if (isDue) GoldAccent else Color(0xFF0E7C5B)
                        )
                    }
                    IconButton(
                        onClick = { onDeleteTarget(rec.id) },
                        modifier = Modifier.testTag("hifz_saved_delete_btn_${rec.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف السجل")
                    }
                }
            }
        }
    }
}
