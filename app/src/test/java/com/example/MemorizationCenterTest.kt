package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackState
import com.example.audio.OfflineRecitationComparator
import com.example.audio.QuranAudioArchiveManager
import com.example.core.AstronomicalCalculator
import com.example.core.HifzHideMode
import com.example.core.HifzTasmiEngine
import com.example.core.TajweedRulesRegistry
import com.example.core.TasmiQuestionType
import com.example.data.local.LocalOfflineStore
import com.example.data.local.QuranSeedData
import com.example.data.model.HifzTargetRecord
import com.example.data.model.MemorizationScope
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MemorizationCenterScreen
import com.example.ui.theme.RattelTheme
import com.example.ui.viewmodel.DetectedRecitationIssue
import com.example.ui.viewmodel.RecitationErrorCategory
import com.example.ui.viewmodel.RecitationWordEvaluation
import com.example.ui.viewmodel.RecitationWordStatus
import com.example.ui.viewmodel.TajweedComparisonAnalysis
import com.example.ui.viewmodel.ToolsSection
import com.example.ui.viewmodel.VoiceComparisonUiState
import kotlinx.coroutines.runBlocking
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MemorizationCenterTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `hifz tasmi engine masks 4 levels extracts link hint matches uthmani dictation and schedules spaced review`() {
        val fatihah = QuranSeedData.bundledAyahs[1].orEmpty()
        assertTrue(fatihah.size >= 7)

        val sampleText = fatihah[1].textArabic // الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ
        assertEquals(sampleText, HifzTasmiEngine.maskAyahForHifzLevel(sampleText, HifzHideMode.VISIBLE.level, 2))
        val headsMasked = HifzTasmiEngine.maskAyahForHifzLevel(sampleText, HifzHideMode.HEADS_ONLY.level, 2)
        assertTrue(headsMasked.contains("••••"))
        val progMasked = HifzTasmiEngine.maskAyahForHifzLevel(sampleText, HifzHideMode.PROGRESSIVE_WORDS.level, 2)
        assertTrue(progMasked.contains("••••"))
        val fullBlind = HifzTasmiEngine.maskAyahForHifzLevel(sampleText, HifzHideMode.FULL_BLIND.level, 2)
        assertTrue(fullBlind.contains("مخفية للتسميع"))

        val linkHint = HifzTasmiEngine.extractNextAyahLinkHint(fatihah[2])
        assertTrue(linkHint != null && linkHint.contains("آية 3"))

        // Uthmani dagger-alif vs plain Arabic keyboard matching
        assertTrue(HifzTasmiEngine.matchesArabicTasmiInput("الرحمن", "ٱلرَّحْمَٰنِ"))
        assertTrue(HifzTasmiEngine.matchesArabicTasmiInput("العالمين", "ٱلْعَٰلَمِينَ"))
        assertTrue(HifzTasmiEngine.matchesArabicTasmiInput("الكتاب", "ٱلْكِتَٰبُ"))
        assertFalse(HifzTasmiEngine.matchesArabicTasmiInput("الكريم", "ٱلرَّحْمَٰنِ"))

        // Multi-mode question generation
        val missingQs = HifzTasmiEngine.generateTasmiQuestions(fatihah, TasmiQuestionType.MISSING_WORD)
        val nextQs = HifzTasmiEngine.generateTasmiQuestions(fatihah, TasmiQuestionType.NEXT_AYAH)
        val dictQs = HifzTasmiEngine.generateTasmiQuestions(fatihah, TasmiQuestionType.DICTATION_TYPING)
        val mixedQs = HifzTasmiEngine.generateTasmiQuestions(fatihah, TasmiQuestionType.ALL)
        assertTrue(missingQs.isNotEmpty() && missingQs.all { it.options.size >= 2 })
        assertTrue(nextQs.isNotEmpty() && nextQs.all { it.type == TasmiQuestionType.NEXT_AYAH })
        assertTrue(dictQs.isNotEmpty() && dictQs.all { it.hintArabic.isNotBlank() })
        assertTrue(mixedQs.map { it.type }.toSet().size >= 2)

        // Spaced repetition scheduling & priority sorting
        val now = 1_000_000_000_000L
        val dayMs = 86_400_000L
        val dueOld = HifzTargetRecord(
            id = "due_old",
            scope = MemorizationScope.SURAH,
            titleArabic = "سورة الفلق",
            surahNumber = 113,
            startAyah = 1,
            endAyah = 5,
            juzNumber = 30,
            ayahCount = 5,
            reviewCount = 0,
            lastReviewedAtMillis = now - (2 * dayMs),
            masteryScore = 75
        )
        val freshStrong = HifzTargetRecord(
            id = "fresh_strong",
            scope = MemorizationScope.SURAH,
            titleArabic = "سورة الإخلاص",
            surahNumber = 112,
            startAyah = 1,
            endAyah = 4,
            juzNumber = 30,
            ayahCount = 4,
            reviewCount = 2,
            lastReviewedAtMillis = now - dayMs,
            masteryScore = 95
        )
        assertTrue(HifzTasmiEngine.isTargetDueForReview(dueOld, now))
        assertFalse(HifzTasmiEngine.isTargetDueForReview(freshStrong, now))
        assertEquals(0, HifzTasmiEngine.daysUntilNextReview(dueOld, now))
        assertTrue(HifzTasmiEngine.daysUntilNextReview(freshStrong, now) >= 5)

        val sorted = HifzTasmiEngine.sortTargetsByReviewPriority(listOf(freshStrong, dueOld), now)
        assertEquals("due_old", sorted.first().id)
    }

    @Test
    fun `local offline store persists spaced repetition review updates accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()
        val store = LocalOfflineStore(context)

        store.upsertHifzTarget(
            HifzTargetRecord(
                id = "surah_1",
                scope = MemorizationScope.SURAH,
                titleArabic = "سورة الفاتحة",
                surahNumber = 1,
                startAyah = 1,
                endAyah = 7,
                juzNumber = 1,
                ayahCount = 7,
                isTasmiPassed = false,
                confirmedAtMillis = 100_000L,
                reviewCount = 0,
                lastReviewedAtMillis = 100_000L,
                masteryScore = 70
            )
        )

        val afterReview = store.recordHifzReview("surah_1", scorePercent = 92, reviewedAtMillis = 200_000L)
        val rec = afterReview.first { it.id == "surah_1" }
        assertEquals(1, rec.reviewCount)
        assertEquals(82, rec.masteryScore)
        assertEquals(200_000L, rec.lastReviewedAtMillis)
        assertTrue(rec.isTasmiPassed)

        val reloaded = store.loadHifzTargets().first { it.id == "surah_1" }
        assertEquals(1, reloaded.reviewCount)
        assertEquals(82, reloaded.masteryScore)
    }

    @Test
    fun `memorization center studio supports spaced review queue 4 hide modes dictation tasmi and voice blind toggle`() {
        val fatihah = QuranSeedData.bundledAyahs[1].orEmpty()
        val sampleTarget = HifzTargetRecord(
            id = "surah_1",
            scope = MemorizationScope.SURAH,
            titleArabic = "سورة الفاتحة كاملة (7 آية)",
            surahNumber = 1,
            startAyah = 1,
            endAyah = 7,
            juzNumber = 1,
            ayahCount = 7,
            isTasmiPassed = true,
            confirmedAtMillis = 1_000L,
            reviewCount = 0,
            lastReviewedAtMillis = 1_000L,
            masteryScore = 72
        )

        var recordedReviewId: String? = null
        composeRule.setContent {
            RattelTheme(themeId = "light") {
                MemorizationCenterScreen(
                    memorizedSurahs = listOf(1L),
                    memorizedJuz = listOf(30),
                    hifzTargets = listOf(sampleTarget),
                    fullMushafDailyPace = "page_1",
                    targetAyahs = fatihah,
                    isLoadingTargetAyahs = false,
                    audioState = AudioPlaybackState(),
                    isRecordingVoice = false,
                    recordedWaveform = emptyList(),
                    hasRecordedAudio = false,
                    isSyncPlaying = false,
                    voiceComparisonState = VoiceComparisonUiState.Idle,
                    onLoadTargetAyahs = { _, _, _, _, _, _ -> },
                    onStartRepetitionPlayback = { _, _, _, _, _ -> },
                    onUpdateRepeatConfig = { _, _, _ -> },
                    onSetPlaybackSpeed = {},
                    onTogglePlayPause = {},
                    onStopAudio = {},
                    onSetDailyPace = {},
                    onConfirmTarget = { _, _, _, _, _, _, _, _, _ -> },
                    onDeleteConfirmedTarget = {},
                    onRecordHifzReview = { id, _ -> recordedReviewId = id },
                    onToggleMemorizedJuz = {},
                    onToggleMemorizedSurah = {},
                    onStartVoiceRecording = {},
                    onStopVoiceRecording = {},
                    onPlaySyncComparison = { _, _, _, _, _ -> },
                    onStopSyncComparison = {},
                    onAnalyzeVoiceComparison = { _, _ -> },
                    onOpenSurahInReader = {},
                    onNotify = {}
                )
            }
        }

        composeRule.waitForIdle()

        // 1. Spaced repetition review queue renders & triggers review recording
        composeRule.onNodeWithTag("hifz_review_queue_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_mark_reviewed_surah_1").performClick()
        composeRule.waitForIdle()
        assertEquals("surah_1", recordedReviewId)

        // 2. Scroll to 4-level hiding modes & toggle link switch
        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_hide_level_1"))
        composeRule.onNodeWithTag("hifz_hide_level_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hifz_link_next_switch").performClick()
        composeRule.waitForIdle()

        // 3. Switch to Tasmi' tab and run Dictation Typing with normalized Arabic input
        val dictationQuestions = HifzTasmiEngine.generateTasmiQuestions(
            ayahs = fatihah,
            filterType = TasmiQuestionType.DICTATION_TYPING
        )
        assertTrue(dictationQuestions.isNotEmpty())
        val firstDictExpectedPlain = HifzTasmiEngine.normalizeArabicForTasmi(dictationQuestions.first().expectedAnswer)

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_studio_tab_1"))
        composeRule.onNodeWithTag("hifz_studio_tab_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_tasmi_mode_dictation"))
        composeRule.onNodeWithTag("hifz_tasmi_mode_dictation").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_tasmi_check_button"))
        composeRule.onNodeWithTag("hifz_tasmi_dictation_input").performTextInput(firstDictExpectedPlain)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hifz_tasmi_check_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("إجابة متقنة ✓ بارك الله في حفظك").assertIsDisplayed()

        // 4. Switch to Voice Tasmi' tab and toggle blind memory switch
        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_studio_tab_2"))
        composeRule.onNodeWithTag("hifz_studio_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_voice_blind_switch"))
        composeRule.onNodeWithTag("hifz_voice_blind_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("﴿ الآية مخفية للتسميع من الذاكرة — رتّل ثم اضغط هنا للمراجعة ﴾")
            .assertIsDisplayed()
    }

    @Test
    fun `home dashboard shows simplified senior 2x2 circle tiles cleanly`() {
        composeRule.setContent {
            RattelTheme(themeId = "light") {
                HomeDashboardScreen(
                    progress = ReadingProgress(),
                    onContinueReading = { _, _ -> },
                    onOpenTab = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_tile_quran").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_search").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_index").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_settings").assertIsDisplayed()
        composeRule.onNodeWithText("الختمة العائلية").assertDoesNotExist()
        assertEquals("خطة الختمة الفردية", ToolsSection.KHATMA.titleArabic)
        assertEquals("مركز الحفظ والتسميع", ToolsSection.MEMORIZATION.titleArabic)
    }

    @Test
    fun `offline recitation comparator parses bundled ogg opus audio and detects balanced vs rushed or weak recordings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        TajweedRulesRegistry.initialize(context)
        val fatihah7 = QuranSeedData.bundledAyahs[1].orEmpty()[6] // صِرَاطَ الَّذِينَ ... وَلَا الضَّالِّينَ
        val archive = QuranAudioArchiveManager(context)
        val sheikhFile = runBlocking { archive.resolveOfflineAudioFile("husary", 1, 7) }
        assertNotNull(sheikhFile)

        val parsedDurationMs = OfflineRecitationComparator.parseOggOpusDurationMs(sheikhFile!!)
        assertNotNull(parsedDurationMs)
        assertTrue(parsedDurationMs!! > 2500L)

        // 1. Balanced duration clear speech-like PCM WAV matching Sheikh duration
        val balancedWav = buildSyntheticPcmWav(durationMs = parsedDurationMs, amplitude = 4200)
        val balancedResult = OfflineRecitationComparator.compareOffline(
            wavBytes = balancedWav,
            ayah = fatihah7,
            sheikhName = "الشيخ محمود خليل الحصري",
            sheikhAudioFile = sheikhFile
        )
        assertTrue(balancedResult.overallScore >= 80)
        assertTrue(balancedResult.memorizationScore >= 80)
        assertTrue(balancedResult.tajweedScore >= 80)
        assertEquals(36, balancedResult.sheikhEnvelope.size)
        assertEquals(36, balancedResult.userAlignedEnvelope.size)
        assertTrue(balancedResult.wordEvaluations.isNotEmpty())

        // 2. Rushed / shortened recording (45% of Sheikh duration) -> detects Memorization & Tajweed issues
        val rushedWav = buildSyntheticPcmWav(durationMs = (parsedDurationMs * 0.45).toLong(), amplitude = 4200)
        val rushedResult = OfflineRecitationComparator.compareOffline(
            wavBytes = rushedWav,
            ayah = fatihah7,
            sheikhName = "الشيخ محمود خليل الحصري",
            sheikhAudioFile = sheikhFile
        )
        assertTrue(rushedResult.overallScore < balancedResult.overallScore)
        assertTrue(rushedResult.detectedErrors.isNotEmpty())
        assertTrue(
            rushedResult.detectedErrors.any {
                it.category == RecitationErrorCategory.MEMORIZATION || it.category == RecitationErrorCategory.TAJWEED
            }
        )

        // 3. Very quiet / silent mic signal -> detects weak audio signal error
        val silentWav = buildSyntheticPcmWav(durationMs = 1500L, amplitude = 12)
        val silentResult = OfflineRecitationComparator.compareOffline(
            wavBytes = silentWav,
            ayah = fatihah7,
            sheikhName = "الشيخ محمود خليل الحصري",
            sheikhAudioFile = sheikhFile
        )
        assertTrue(silentResult.detectedErrors.any { it.category == RecitationErrorCategory.SIGNAL })
    }

    @Test
    fun `memorization center displays overall progress bar and automatic voice comparison word error map`() {
        val fatihah = QuranSeedData.bundledAyahs[1].orEmpty()
        var voiceState by mutableStateOf<VoiceComparisonUiState>(VoiceComparisonUiState.Analyzing)

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                MemorizationCenterScreen(
                    memorizedSurahs = listOf(1L, 112L, 113L, 114L),
                    memorizedJuz = listOf(30),
                    hifzTargets = emptyList(),
                    fullMushafDailyPace = "page_1",
                    targetAyahs = fatihah,
                    isLoadingTargetAyahs = false,
                    audioState = AudioPlaybackState(),
                    isRecordingVoice = false,
                    recordedWaveform = List(24) { 0.4f },
                    hasRecordedAudio = true,
                    isSyncPlaying = false,
                    voiceComparisonState = voiceState,
                    onLoadTargetAyahs = { _, _, _, _, _, _ -> },
                    onStartRepetitionPlayback = { _, _, _, _, _ -> },
                    onUpdateRepeatConfig = { _, _, _ -> },
                    onSetPlaybackSpeed = {},
                    onTogglePlayPause = {},
                    onStopAudio = {},
                    onSetDailyPace = {},
                    onConfirmTarget = { _, _, _, _, _, _, _, _, _ -> },
                    onDeleteConfirmedTarget = {},
                    onRecordHifzReview = { _, _ -> },
                    onToggleMemorizedJuz = {},
                    onToggleMemorizedSurah = {},
                    onStartVoiceRecording = {},
                    onStopVoiceRecording = {},
                    onStopAndAnalyzeVoiceRecording = { _, _ -> },
                    onPlaySyncComparison = { _, _, _, _, _ -> },
                    onStopSyncComparison = {},
                    onAnalyzeVoiceComparison = { _, _ -> },
                    onOpenSurahInReader = {},
                    onNotify = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hifz_overall_progress_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_overall_progress_bar").assertIsDisplayed()

        // Switch to Voice Tasmi' tab and check auto-compare toggle + Analyzing indicator
        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_studio_tab_2"))
        composeRule.onNodeWithTag("hifz_studio_tab_2").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_voice_auto_compare_switch"))
        composeRule.onNodeWithTag("hifz_voice_auto_compare_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_voice_analyzing_card"))
        composeRule.onNodeWithTag("hifz_voice_analyzing_card").assertIsDisplayed()

        // Transition to offline Success result with Tajweed + Hifz errors
        voiceState = VoiceComparisonUiState.Success(
            TajweedComparisonAnalysis(
                overallScore = 82,
                memorizationScore = 85,
                tajweedScore = 76,
                rhythmAlignmentScore = 86,
                userDurationSec = 4.2,
                sheikhDurationSec = 4.6,
                pronunciationFeedback = "أداء جيد جدًا مع ملاحظة مدٍّ يحتاج إشباعًا.",
                tajweedNotes = listOf("قصر المد في «ٱلضَّآلِّينَ»"),
                strengthPoints = "ثبات جيد في المخارج",
                improvementTip = "أشبع المد اللازم ست حركات",
                wordEvaluations = listOf(
                    RecitationWordEvaluation(0, "غَيْرِ", RecitationWordStatus.PASS, "أداء متقن"),
                    RecitationWordEvaluation(1, "ٱلضَّآلِّينَ", RecitationWordStatus.TAJWEED_ISSUE, "تقصير زمن المد (المطلوب ٦ حركات)")
                ),
                detectedErrors = listOf(
                    DetectedRecitationIssue(
                        category = RecitationErrorCategory.TAJWEED,
                        titleArabic = "قصر المد في «ٱلضَّآلِّينَ»",
                        detailArabic = "أطل زمن المد بمقدار ٦ حركات متصلة.",
                        wordText = "ٱلضَّآلِّينَ"
                    )
                ),
                sheikhEnvelope = List(36) { 0.6f },
                userAlignedEnvelope = List(36) { 0.55f }
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_voice_result_card"))
        composeRule.onNodeWithTag("hifz_voice_result_card").assertIsDisplayed()

        composeRule.onNodeWithTag("memorization_center_list")
            .performScrollToNode(hasTestTag("hifz_word_eval_1"))
        composeRule.onNodeWithTag("hifz_word_eval_1").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hifz_word_eval_focused_note").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("«ٱلضَّآلِّينَ»: تقصير زمن المد (المطلوب ٦ حركات)").assertExists()
        composeRule.onNodeWithTag("hifz_voice_confirm_target_button").performScrollTo().assertIsDisplayed()
    }

    private fun buildSyntheticPcmWav(durationMs: Long, amplitude: Int): ByteArray {
        val sampleRate = 16000
        val sampleCount = ((durationMs.coerceAtLeast(100L) * sampleRate) / 1000L).toInt()
        val dataSize = sampleCount * 2
        val totalSize = 44 + dataSize
        val bb = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + dataSize)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1) // PCM
        bb.putShort(1) // Mono
        bb.putInt(sampleRate)
        bb.putInt(sampleRate * 2)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataSize)
        for (i in 0 until sampleCount) {
            val env = 0.5 + 0.5 * sin(2.0 * Math.PI * 3.0 * i / sampleRate)
            val wave = sin(2.0 * Math.PI * 260.0 * i / sampleRate)
            val s = (wave * env * amplitude).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            bb.putShort(s)
        }
        return bb.array()
    }
}
