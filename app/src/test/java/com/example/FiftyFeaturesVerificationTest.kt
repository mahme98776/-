package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.AyahMarginNote
import com.example.core.FuzzyArabicSearch
import com.example.core.HifzAdvancedEngine
import com.example.core.HifzMistakeEntry
import com.example.core.HomeShortcutId
import com.example.core.LastListenedState
import com.example.core.ParallelBookmarkSlot
import com.example.core.QadaPrayerBalance
import com.example.core.QuranStudyExtrasCatalog
import com.example.core.RecitationPaceClass
import com.example.core.SunnahPrayerDayLog
import com.example.core.UserExtrasSettings
import com.example.data.local.LocalExtrasStore
import com.example.data.local.QuranSeedData
import com.example.data.local.SpiritualSeedData
import com.example.data.model.HifzTargetRecord
import com.example.data.model.MemorizationScope
import com.example.data.model.ReadingProgress
import com.example.ui.components.HifzAdvancedTrainingHubCard
import com.example.ui.screens.QuranDuasAndQuizScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SunnahAndQadaTrackerScreen
import com.example.ui.theme.RattelTheme
import com.example.widget.AdhkarWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class FiftyFeaturesVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `scholarly catalogs gharib asbab sajdah maqasid fuzzy search and travel adhkar are complete`() {
        // #11 All 15 authentic Sajdah positions & Hizb/Rub' computation
        assertEquals(15, QuranStudyExtrasCatalog.SAJDAH_POSITIONS.size)
        assertTrue(QuranStudyExtrasCatalog.isSajdahAyah(96, 19))
        assertEquals(1, QuranStudyExtrasCatalog.getHizbRubForPage(1).hizb)
        assertEquals(60, QuranStudyExtrasCatalog.getHizbRubForPage(604).hizb)

        // #29 Gharib glossary & single word lookup
        assertNotNull(QuranStudyExtrasCatalog.lookupSingleWord("الصَّمَدُ"))
        assertTrue(
            QuranStudyExtrasCatalog.findGharibInAyah(
                "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَابِ الْفِيلِ * وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ"
            ).isNotEmpty()
        )

        // #30 Asbab Al-Nuzul
        assertNotNull(QuranStudyExtrasCatalog.findAsbabNuzul(108, 1))
        assertNotNull(QuranStudyExtrasCatalog.findAsbabNuzul(93, 3))

        // #31 Maqasid for all 114 surahs + #32 Surah Thematic Maps
        for (s in 1..114) {
            assertTrue("Surah $s maqsid missing", QuranStudyExtrasCatalog.getSurahMaqsid(s).isNotBlank())
            assertTrue("Surah $s sections missing", QuranStudyExtrasCatalog.getSurahThematicSections(s).isNotEmpty())
        }
        assertEquals(4, QuranStudyExtrasCatalog.getSurahThematicSections(18).size)

        // #33, #35, #24, #2
        assertTrue(QuranStudyExtrasCatalog.quranicDuas.size >= 12)
        assertTrue(QuranStudyExtrasCatalog.weeklyContemplationQuiz.size >= 6)
        assertTrue(QuranStudyExtrasCatalog.thematicAudioPlaylists.size >= 4)
        assertTrue(QuranStudyExtrasCatalog.mutashabihatPairs.size >= 4)

        // #47 Fuzzy Arabic search tolerance
        assertTrue(FuzzyArabicSearch.matchesFuzzy("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "الرحمان"))
        assertEquals("الرحمن", FuzzyArabicSearch.suggestCorrection("الرحمان"))
        assertEquals("طه", FuzzyArabicSearch.suggestCorrection("طاها"))

        // #42 Traveler & Daily Adhkar Bag
        assertTrue(SpiritualSeedData.adhkarCategories.any { it.id == "travel_daily_bag" && it.items.isNotEmpty() })
    }

    @Test
    fun `hifz advanced engine computes recent queue pace classification linking drills and analytics`() {
        val now = 2_000_000_000_000L
        val recent = HifzTargetRecord(
            id = "rec_1",
            scope = MemorizationScope.SURAH,
            titleArabic = "سورة الملك",
            surahNumber = 67,
            startAyah = 1,
            endAyah = 30,
            juzNumber = 29,
            ayahCount = 30,
            reviewCount = 1,
            confirmedAtMillis = now - 86_400_000L
        )
        val old = recent.copy(
            id = "old_1",
            titleArabic = "سورة النبأ",
            reviewCount = 4,
            confirmedAtMillis = now - (10L * 86_400_000L)
        )
        val queue = HifzAdvancedEngine.getMandatory3DayRecentQueue(listOf(recent, old), nowMillis = now)
        assertEquals(1, queue.size)
        assertEquals("rec_1", queue.first().id)

        // #9 Recitation Pace Classifier
        val sixWords = "الحمد لله رب العالمين الرحمن الرحيم"
        assertEquals(RecitationPaceClass.HADR, HifzAdvancedEngine.classifyRecitationPace(durationSec = 2.0, ayahText = sixWords))
        assertEquals(RecitationPaceClass.TADWIR, HifzAdvancedEngine.classifyRecitationPace(durationSec = 5.0, ayahText = sixWords))
        assertEquals(RecitationPaceClass.TAHQIQ, HifzAdvancedEngine.classifyRecitationPace(durationSec = 9.0, ayahText = sixWords))

        // #3 Linking drills & #6 Placement quiz & #7 Error breakdown
        val fatihah = QuranSeedData.bundledAyahs[1].orEmpty()
        assertTrue(HifzAdvancedEngine.generateEndToStartDrills(fatihah).isNotEmpty())
        assertTrue(HifzAdvancedEngine.placementQuestions.size >= 4)
        val stats = HifzAdvancedEngine.buildMistakeAnalytics(
            listOf(
                HifzMistakeEntry("m1", 1, 2, "الفاتحة", "العالمين", "mad", "مد طبيعي", 2),
                HifzMistakeEntry("m2", 1, 4, "الفاتحة", "الدين", "ghunnah", "غنة", 1)
            )
        )
        assertEquals(2, stats.first { it.categoryId == "mad" }.count)
        assertEquals(1, stats.first { it.categoryId == "ghunnah" }.count)
    }

    @Test
    fun `local extras store persists all new user state and roundtrips via backup json`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_extras_store", Context.MODE_PRIVATE).edit().clear().commit()
        val store = LocalExtrasStore(context)

        store.upsertMistakes(listOf(HifzMistakeEntry("mk_1", 112, 1, "الإخلاص", "أحد", "qalqalah", "قلقلة كبرى")))
        assertEquals(1, store.loadMistakesBank().size)

        store.saveMarginNote(AyahMarginNote("2:255", 2, 255, "البقرة", "أعظم آية في كتاب الله"))
        assertEquals("أعظم آية في كتاب الله", store.loadMarginNotes()["2:255"]?.noteText)

        store.updateParallelBookmark(ParallelBookmarkSlot("qiyam", "قيام الليل", 67, 1, 562, "الملك", 123L))
        assertEquals(67, store.loadParallelBookmarks().first { it.slotId == "qiyam" }.surahNumber)

        store.saveLastListened(LastListenedState(18, 10, "الكهف", 555L))
        assertEquals(18, store.loadLastListened().surahNumber)

        store.saveSunnahLog(SunnahPrayerDayLog("2026-12-03", fajrSunnah2 = true, dhuhrBefore4 = true))
        assertEquals(6, store.loadSunnahLog("2026-12-03").rawatibCountCompleted)

        store.saveQadaBalance(QadaPrayerBalance(fajr = 3, dhuhr = 2))
        assertEquals(5, store.loadQadaBalance().totalPending)

        val customShortcuts = listOf(HomeShortcutId.QURAN_DUAS, HomeShortcutId.QIBLA, HomeShortcutId.STATS, HomeShortcutId.KHATMA)
        store.saveHomeShortcuts(customShortcuts)
        assertEquals(customShortcuts, store.loadHomeShortcuts())

        store.recordDailyActivity(3)
        assertTrue(store.loadMonthlyHeatmap().values.sum() >= 3)

        store.updateUserExtras { it.copy(seniorLowVisionMode = true, ultraBatteryOledMode = true, clarityBoostEnabled = true) }
        val exported = store.exportExtrasJson()

        context.getSharedPreferences("rattel_extras_store", Context.MODE_PRIVATE).edit().clear().commit()
        val restoredStore = LocalExtrasStore(context)
        restoredStore.importExtrasJson(exported)
        assertTrue(restoredStore.loadUserExtras().seniorLowVisionMode)
        assertTrue(restoredStore.loadUserExtras().ultraBatteryOledMode)
        assertTrue(restoredStore.loadUserExtras().clarityBoostEnabled)
        assertEquals(false, restoredStore.loadUserExtras().notesPinLockEnabled)
        assertEquals(1, restoredStore.loadMistakesBank().size)
        assertEquals("أعظم آية في كتاب الله", restoredStore.loadMarginNotes()["2:255"]?.noteText)
        assertEquals(5, restoredStore.loadQadaBalance().totalPending)
        assertEquals(customShortcuts, restoredStore.loadHomeShortcuts())

        // #36 Widget RemoteViews build sanity
        val widgetViews = AdhkarWidgetProvider.buildRemoteViews(context)
        assertNotNull(widgetViews)
    }

    @Test
    fun `sunnah tracker toggles rawatib cleanly`() {
        var sunnah by mutableStateOf(SunnahPrayerDayLog("2026-12-03"))
        var qada by mutableStateOf(QadaPrayerBalance(fajr = 2))
        composeRule.setContent {
            RattelTheme(seniorLowVisionMode = true, ultraBatteryOledMode = true) {
                SunnahAndQadaTrackerScreen(
                    sunnahLog = sunnah,
                    qadaBalance = qada,
                    userExtras = UserExtrasSettings(),
                    onUpdateSunnahLog = { fn -> sunnah = fn(sunnah) },
                    onUpdateQadaBalance = { fn -> qada = fn(qada) },
                    onUpdateUserExtras = {},
                    onOpenAdhkar = {}
                )
            }
        }
        composeRule.onNodeWithTag("sunnah_fajr").performClick()
        composeRule.onNodeWithText("السنن الرواتب اليومية (2 / 12 ركعة)").assertIsDisplayed()
    }

    @Test
    fun `duas and quiz and thematic playlists tabs render interactively`() {
        composeRule.setContent {
            RattelTheme {
                QuranDuasAndQuizScreen(
                    onJumpToAyah = { _, _, _ -> },
                    onPlayThematicPlaylist = {}
                )
            }
        }
        composeRule.onNodeWithTag("tab_thematic_playlists").performClick()
        composeRule.onNodeWithTag("play_playlist_pl_sakina").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_contemplation_quiz").performClick()
        composeRule.onNodeWithText("اختبار تدبّر المعاني الأسبوعي").assertIsDisplayed()
    }

    @Test
    fun `hifz advanced training hub switches between mistakes bank mutashabihat and pomodoro`() {
        val fatihah = QuranSeedData.bundledAyahs[1].orEmpty()
        composeRule.setContent {
            RattelTheme {
                HifzAdvancedTrainingHubCard(
                    targetAyahs = fatihah,
                    hifzTargets = emptyList(),
                    mistakesBank = listOf(HifzMistakeEntry("m1", 1, 2, "الفاتحة", "العالمين", "mad", "مد عارض للسكون")),
                    memorizedSurahsCount = 3,
                    memorizedJuzCount = 1,
                    holderName = "أحمد",
                    shadowingGapEnabled = false,
                    onToggleShadowingGap = {},
                    onToggleMistakeResolved = {},
                    onDeleteMistake = {},
                    onJumpToAyah = { _, _ -> },
                    onLoadRecentTarget = {},
                    onApplyRecommendedPace = {},
                    onNotify = {}
                )
            }
        }
        composeRule.onNodeWithTag("hifz_adv_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("hifz_adv_tab_1").performClick()
        composeRule.onNodeWithTag("hifz_adv_tab_2").performClick()
        composeRule.onNodeWithTag("pomodoro_toggle_button").assertIsDisplayed()
    }

    @Test
    fun `stats screen monthly heatmap card renders cleanly`() {
        composeRule.setContent {
            RattelTheme {
                StatsScreen(
                    progress = ReadingProgress(totalPagesRead = 42, currentStreak = 5),
                    bookmarkCount = 3,
                    monthlyHeatmap = mapOf("2026-12-03" to 4)
                )
            }
        }
        composeRule.onNodeWithTag("stats_monthly_heatmap_card").assertIsDisplayed()
    }
}
