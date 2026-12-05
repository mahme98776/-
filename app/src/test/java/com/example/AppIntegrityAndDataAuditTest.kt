package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioArchiveManager
import com.example.core.AsrMadhhab
import com.example.core.AstronomicalCalculator
import com.example.core.PrayerCalculationMethod
import com.example.core.ProgressDateHelper
import com.example.core.QuranGrammarAnalyzer
import com.example.core.TajweedAnalyzer
import com.example.data.local.AssetDataLoader
import com.example.data.local.ContemplationMiraclesData
import com.example.data.local.LocalOfflineStore
import com.example.data.local.QuranContentRepository
import com.example.data.local.QuranSeedData
import com.example.data.local.SpiritualSeedData
import com.example.data.local.room.PrayerTimeSettingsEntity
import com.example.data.local.room.RattelRoomDatabase
import com.example.data.local.room.RattelRoomRepository
import com.example.data.model.AyahBookmark
import com.example.data.model.AyahData
import com.example.data.repository.RattelFirestoreRepository
import com.example.ui.viewmodel.RattelViewModel
import com.example.widget.PrayerTimesWidgetProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppIntegrityAndDataAuditTest {

    @Test
    fun `audit all 114 surahs 6236 ayahs 604 pages 30 juz and both tafsirs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val pages = repo.getAllPagesGrouped()

        // 1. 604 contiguous Madinah Mushaf pages
        assertEquals(604, pages.size)
        assertEquals((1..604).toList(), pages.map { it.pageNumber })

        val allAyahs = pages.flatMap { it.ayahs }
        assertEquals(6236, allAyahs.size)

        // 2. Every ayah has authentic Uthmani text + both Tafsirs + valid page/juz
        for (ayah in allAyahs) {
            assertTrue("Blank Arabic text at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.textArabic.isNotBlank())
            assertTrue("Blank Muyassar tafsir at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.tafsirMuyassar.isNotBlank())
            assertTrue("Blank Mukhtasar tafsir at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.tafsirMukhtasar.isNotBlank())
            assertTrue("Invalid page ${ayah.pageNumber} at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.pageNumber in 1..604)
            assertTrue("Invalid juz ${ayah.juzNumber} at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.juzNumber in 1..30)
        }

        // 3. All 114 Surah metadata match loaded corpus (ayahCount, contiguous numbering, startPage, juzStart)
        assertEquals(114, QuranSeedData.allSurahs.size)
        assertEquals(6236, QuranSeedData.allSurahs.sumOf { it.ayahCount })
        val bySurah = allAyahs.groupBy { it.surahNumber }
        assertEquals(114, bySurah.size)

        for (meta in QuranSeedData.allSurahs) {
            val sAyahs = bySurah[meta.number].orEmpty().sortedBy { it.ayahNumber }
            assertEquals("Surah ${meta.number} count mismatch", meta.ayahCount, sAyahs.size)
            assertEquals("Surah ${meta.number} numbering gap", (1..meta.ayahCount).toList(), sAyahs.map { it.ayahNumber })
            assertEquals("Surah ${meta.number} startPage mismatch", meta.startPage, sAyahs.first().pageNumber)
            assertEquals("Surah ${meta.number} juzStart mismatch", meta.juzStart, sAyahs.first().juzNumber)
        }

        // 4. All 30 Juz start pages match first ayah of each juz
        assertEquals(30, QuranSeedData.juzStartPages.size)
        for (juz in 1..30) {
            val juzAyahs = repo.getJuzAyahs(juz)
            assertTrue("Empty Juz $juz", juzAyahs.isNotEmpty())
            assertEquals("Juz $juz start page mismatch", QuranSeedData.juzStartPages[juz - 1], juzAyahs.first().pageNumber)
        }

        // 5. Basmala integrity: Fatiha 1:1 retains Basmala; Surahs 2..114 (except 9) ayah 1 stripped; 27:30 keeps Solomon Basmala
        val fatiha1 = bySurah[1]!!.first()
        val fatihaNorm = repo.normalizeArabicForSearch(fatiha1.textArabic)
        assertTrue("Fatiha 1:1 missing Basmala: ${fatiha1.textArabic}", fatihaNorm.startsWith("بسم الله الرحمن الرحيم"))
        for (s in 2..114) {
            if (s == 9) continue
            val firstAyah = bySurah[s]!!.first()
            val norm = repo.normalizeArabicForSearch(firstAyah.textArabic)
            assertFalse("Duplicate Basmala in Surah $s:1", norm.startsWith("بسم الله الرحمن الرحيم "))
        }
        val naml30 = bySurah[27]!!.first { it.ayahNumber == 30 }
        val namlNorm = repo.normalizeArabicForSearch(naml30.textArabic)
        assertTrue("27:30 missing Solomon Basmala: ${naml30.textArabic}", namlNorm.contains("بسم الله الرحمن الرحيم"))
    }

    @Test
    fun `audit contemplation miracles stories word timings and thematic seed references`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val surahMaxAyahs = QuranSeedData.allSurahs.associate { it.number to it.ayahCount }

        // 1. ContemplationMiraclesData integrity
        val miracles = ContemplationMiraclesData.entries
        assertTrue("Expected rich miracles catalog", miracles.size >= 15)
        assertEquals("Duplicate IDs in ContemplationMiraclesData", miracles.size, miracles.map { it.id }.toSet().size)
        for (entry in miracles) {
            assertTrue("Blank title in ${entry.id}", entry.titleArabic.isNotBlank())
            assertTrue("Blank scriptureText in ${entry.id}", entry.scriptureText.isNotBlank())
            assertTrue("Blank scientificEvidence in ${entry.id}", entry.scientificEvidence.isNotBlank())
            assertTrue("Blank verifiedScientificSource in ${entry.id}", entry.verifiedScientificSource.isNotBlank())
            assertTrue("Empty quizOptions in ${entry.id}", entry.quizOptions.size >= 2)
            assertTrue("Invalid correctOptionIndex in ${entry.id}", entry.correctOptionIndex in entry.quizOptions.indices)
            val sNum = entry.relatedSurahNumber
            val aNum = entry.relatedAyahNumber
            if (sNum != null && aNum != null) {
                val maxAyah = surahMaxAyahs[sNum]
                assertNotNull("Invalid relatedSurahNumber $sNum in ${entry.id}", maxAyah)
                assertTrue("Invalid relatedAyahNumber $aNum for Surah $sNum in ${entry.id}", aNum in 1..maxAyah!!)
            }
            // Verify MiracleItem projection fields
            val card = entry.toMiracleItem()
            assertEquals(entry.titleArabic, card.title)
            assertEquals(entry.scriptureText, card.verseOrHadithText)
            assertEquals(entry.scientificEvidence, card.scientificExplanation)
            assertEquals(entry.verifiedScientificSource, card.verifiedScientificSource)
        }

        // 2. Thematic Tafsir references valid
        for (topic in SpiritualSeedData.thematicTopics) {
            assertTrue(topic.references.isNotEmpty())
            for (ref in topic.references) {
                val maxAyah = surahMaxAyahs[ref.surahNumber]
                assertNotNull("Invalid surah ${ref.surahNumber} in ${topic.id}", maxAyah)
                assertTrue("Invalid ayah ${ref.ayahNumber} in ${topic.id}", ref.ayahNumber in 1..maxAyah!!)
            }
        }

        // 3. Prophet stories JSON valid
        val stories = AssetDataLoader.loadProphetStories(context)
        assertTrue("stories.json should not be empty", stories.isNotEmpty())
        for (s in stories) {
            assertTrue(s.prophetName.isNotBlank())
            assertTrue(s.summary.isNotBlank())
            assertTrue(s.verses.isNotEmpty())
            for (v in s.verses) {
                val maxAyah = surahMaxAyahs[v.surahNumber]
                assertNotNull("Invalid surah ${v.surahNumber} in story ${s.id}", maxAyah)
                assertTrue("Invalid ayah ${v.ayahNumber} in story ${s.id}", v.ayahNumber in 1..maxAyah!!)
            }
        }

        // 4. Word timings valid
        val timings = AssetDataLoader.loadWordTimings(context)
        assertTrue("word_timings.json should not be empty", timings.isNotEmpty())
        for ((key, segments) in timings) {
            assertTrue("Empty segments for $key", segments.isNotEmpty())
            for (seg in segments) {
                assertTrue("Invalid timing range for $key: ${seg.startMs}..${seg.endMs}", seg.startMs >= 0L && seg.endMs >= seg.startMs)
            }
        }

        // 5. Bundled seed ayahs valid
        for ((surahNum, list) in QuranSeedData.bundledAyahs) {
            val ayahsFromRepo = repo.getSurahAyahs(surahNum)
            assertTrue(ayahsFromRepo.isNotEmpty())
            assertTrue(list.all { it.surahNumber == surahNum && it.textArabic.isNotBlank() })
        }
    }

    @Test
    fun `audit full audio pack across all 114 surah boundary ayahs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = QuranAudioArchiveManager(context)
        assertEquals(6236, manager.indexedAyahCount())

        // Verify every single surah's first and last ayah extracts a valid Ogg/Opus clip cleanly
        for (meta in QuranSeedData.allSurahs) {
            val boundaryAyahs = setOf(1, meta.ayahCount)
            for (ayahNum in boundaryAyahs) {
                val file = manager.resolveOfflineAudioFile("husary", meta.number, ayahNum)
                assertNotNull("Missing audio for ${meta.number}:$ayahNum", file)
                assertTrue("Empty audio for ${meta.number}:$ayahNum", (file?.length() ?: 0L) > 150L)
                val header = file!!.inputStream().use { ins ->
                    val buf = ByteArray(4)
                    ins.read(buf)
                    String(buf, Charsets.US_ASCII)
                }
                assertEquals("Invalid OggS header for ${meta.number}:$ayahNum", "OggS", header)
            }
        }
    }

    @Test
    fun `uthmani search normalization finds modern spelling queries across Quran`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        val allahHits = repo.searchQuran("الله")
        assertTrue("Expected search hits for 'الله' in Uthmani script", allahHits.isNotEmpty())
        assertTrue(allahHits.any { it.surahNumber == 1 || it.surahNumber == 2 })

        val rahmanHits = repo.searchQuran("الرحمن")
        assertTrue("Expected search hits for 'الرحمن'", rahmanHits.isNotEmpty())

        val ikhlasHits = repo.searchQuran("قل هو الله احد")
        assertTrue("Expected normalized phrase match for Al-Ikhlas", ikhlasHits.any { it.surahNumber == 112 && it.ayahNumber == 1 })
    }

    @Test
    fun `astronomical calculator handles midnight wrapped isha and non finite inputs`() {
        // High-latitude Stockholm summer solstice: June 21, 22:30 & 00:05
        val tzStockholm = TimeZone.getTimeZone("Europe/Stockholm")
        val lateEvening = Calendar.getInstance(tzStockholm).apply {
            set(2025, Calendar.JUNE, 21, 22, 30, 0)
        }
        val lateRes = AstronomicalCalculator.calculatePrayerTimes(
            latitude = 59.3293,
            longitude = 18.0686,
            now = lateEvening,
            timeZone = tzStockholm,
            calculationMethod = PrayerCalculationMethod.MWL,
            asrMadhhab = AsrMadhhab.SHAFI
        )
        assertEquals("Expected Isha next at 22:30 in Stockholm summer", "العشاء", lateRes.nextPrayerName)

        // NaN / Infinity safety
        val nanTimes = AstronomicalCalculator.calculatePrayerTimes(Double.NaN, Double.POSITIVE_INFINITY)
        assertTrue(nanTimes.fajr.isNotBlank())
        assertTrue(AstronomicalCalculator.calculateQiblaBearing(Double.NaN, Double.NaN).isFinite())
        assertTrue(AstronomicalCalculator.calculateDistanceToKaabaKm(Double.NaN, 31.2) >= 0)
    }

    @Test
    fun `offline store updates streaks gaps caps adhkar and GPS precision accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()
        val store = LocalOfflineStore(context)

        // Day 1 -> Day 2 consecutive streak increment
        store.updateProgress(1, 1, 1, incrementPages = 3L, incrementAyat = 10L, incrementMinutes = 5L, todayIso = "2025-05-01")
        val day2 = store.updateProgress(2, 5, 2, incrementPages = 4L, incrementAyat = 15L, incrementMinutes = 6L, todayIso = "2025-05-02")
        assertEquals(2L, day2.currentStreak)
        assertEquals(listOf(0L, 0L, 0L, 0L, 0L, 3L, 4L), day2.weeklyPages)

        // Miss 2 days -> Day 5 resets streak to 1 and inserts zero slots for skipped days
        val day5 = store.updateProgress(2, 20, 4, incrementPages = 2L, incrementAyat = 8L, incrementMinutes = 4L, todayIso = "2025-05-05")
        assertEquals(1L, day5.currentStreak)
        assertEquals(2L, day5.longestStreak)
        assertEquals(listOf(0L, 0L, 3L, 4L, 0L, 0L, 2L), day5.weeklyPages)

        // High precision Double GPS survives float truncation
        val preciseLat = 21.4224871234
        val preciseLng = 39.8262065678
        store.saveLocation(preciseLat, preciseLng, "المسجد الحرام", "Asia/Riyadh")
        val savedLoc = store.loadSavedLocationSettings()
        assertEquals(preciseLat, savedLoc.latitude, 1e-8)
        assertEquals(preciseLng, savedLoc.longitude, 1e-8)

        // Daily Adhkar persistence + date rollover reset
        store.saveDailyAdhkarCount("subhanallah", 33, todayIso = "2025-05-05")
        assertEquals(33, store.loadDailyAdhkarCounts("2025-05-05")["subhanallah"])
        assertTrue(store.loadDailyAdhkarCounts("2025-05-06").isEmpty())

        // Arabic weekday trail ordering ends on expected day
        val fridayCal = Calendar.getInstance().apply { set(2025, Calendar.MAY, 2) } // Friday
        assertEquals("ج", ProgressDateHelper.trailingWeekDayLabelsArabic(fridayCal).last())
        assertEquals("21.42", ProgressDateHelper.normalizeDigitsToAscii("٢١٫٤٢"))
    }

    @Test
    fun `offline store survives corrupt json entries without dropping valid ones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        // Array contains 1 malformed object without required fields and 1 valid bookmark
        prefs.edit().putString(
            "bookmarks_json",
            """[{"bad":true},{"id":"bm_ok","surahNumber":2,"ayahNumber":255,"pageNumber":42,"surahName":"البقرة","ayahTextPreview":"اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ","folderName":"مفضلة"}]"""
        ).commit()

        val store = LocalOfflineStore(context)
        val loaded = store.loadBookmarks()
        assertEquals(1, loaded.size)
        assertEquals(255L, loaded.first().ayahNumber)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `view model bookmarks truncate long ayah and toggle speed and senior settings cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(
                context,
                com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId("com.aistudio.rattel.kqzmxp")
                    .setProjectId("demo-rattel-test")
                    .setApiKey("fake-api-key")
                    .build()
            )
        }
        val repo = QuranContentRepository(context)
        val dummyFsRepo = RattelFirestoreRepository(context)
        val vm = RattelViewModel(
            currentUserId = "offline_local",
            initialDisplayName = "القارئ",
            firestoreRepo = dummyFsRepo,
            quranContentRepo = repo,
            appContext = context,
            isCloudSyncEnabled = false
        )
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // Bookmarking Ayat al-Dayn (2:282, >850 chars) truncates preview safely <= 240 chars
        val baqarah282 = repo.getSurahAyahs(2).first { it.ayahNumber == 282 }
        assertTrue(baqarah282.textArabic.length > 500)
        vm.addBookmark(baqarah282, folderName = "آيات الأحكام")
        delay(120)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val bmsAfterAdd = vm.bookmarks.value
        assertEquals(1, bmsAfterAdd.size)
        assertTrue(bmsAfterAdd.first().ayahTextPreview.length <= 240)

        // Speed preset updates cleanly (slow vs normal)
        vm.setAudioSpeed(0.85f)
        assertEquals(0.85f, vm.audioState.value.playbackSpeed, 0.001f)
        vm.setAudioSpeed(1.0f)
        assertEquals(1.0f, vm.audioState.value.playbackSpeed, 0.001f)

        // Grammar + Tajweed handle long ayah without throwing
        val tajweedLong = TajweedAnalyzer.buildAnnotatedAyah(baqarah282.textArabic, tajweedEnabled = true, highlightedWordIndex = 0, isNightTheme = true)
        assertEquals(baqarah282.textArabic, tajweedLong.text)
        val grammarFirst = QuranGrammarAnalyzer.analyzeWord(baqarah282.textArabic.split(" ").first())
        assertTrue(grammarFirst.fullSummary.isNotBlank())
    }

    @Test
    fun `room database persists offline quran text, prayer time settings, and favorite azkar`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            RattelRoomDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val roomRepo = RattelRoomRepository(db)
            val contentRepo = QuranContentRepository(context)
            val fatihah = contentRepo.getSurahAyahs(1)
            roomRepo.syncQuranAyahs(fatihah, contentRepo::normalizeArabicForSearch)

            assertEquals(7, roomRepo.getCachedQuranAyahCount())
            val observedFatihah = roomRepo.observeSurahAyahs(1).first()
            assertEquals(7, observedFatihah.size)
            val searchHits = roomRepo.searchOfflineQuran("الحمد لله").first()
            assertTrue(searchHits.any { it.surahNumber == 1 && it.ayahNumber == 2 })

            val settings = PrayerTimeSettingsEntity(
                latitude = 21.3891,
                longitude = 39.8579,
                locationLabel = "مكة المكرمة (GPS)",
                timeZoneId = "Asia/Riyadh",
                hasExplicitSelection = true,
                calculationMethodId = "umm_al_qura",
                asrMadhhabId = "shafi",
                gpsAccuracyMeters = 8.5f,
                autoGpsEnabled = true
            )
            roomRepo.savePrayerSettings(settings)
            val loadedSettings = roomRepo.observePrayerSettings().first()
            assertNotNull(loadedSettings)
            assertEquals(21.3891, loadedSettings!!.latitude, 1e-4)
            assertEquals("umm_al_qura", loadedSettings.calculationMethodId)

            val morningCat = SpiritualSeedData.adhkarCategories.first()
            val firstDhikr = morningCat.items.first()
            assertTrue(roomRepo.toggleFavoriteDhikr(morningCat.id, morningCat.titleArabic, firstDhikr))
            assertTrue(roomRepo.observeFavoriteAzkarIds().first().contains(firstDhikr.id))
            assertEquals(1, roomRepo.observeFavoriteAzkar().first().size)

            assertFalse(roomRepo.toggleFavoriteDhikr(morningCat.id, morningCat.titleArabic, firstDhikr))
            assertTrue(roomRepo.observeFavoriteAzkar().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `prayer times home widget builds valid remote views with next prayer and remaining time`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val times = AstronomicalCalculator.calculatePrayerTimes(
            latitude = 21.3891,
            longitude = 39.8579,
            calculationMethod = PrayerCalculationMethod.UMM_AL_QURA,
            asrMadhhab = AsrMadhhab.SHAFI
        )
        assertTrue(times.millisUntilNextPrayer >= 0L)
        assertTrue(times.nextPrayerName.isNotBlank())
        assertTrue(times.nextPrayerTime.isNotBlank())

        val remoteViews = PrayerTimesWidgetProvider.buildRemoteViews(
            context = context,
            prayerTimes = times,
            locationLabel = "مكة المكرمة (GPS)",
            hasLocationPermission = true,
            isAutoGps = true,
            elapsedRealtimeMs = 10_000L
        )
        assertNotNull(remoteViews)
        assertEquals(R.layout.widget_prayer_times, remoteViews.layoutId)
        PrayerTimesWidgetProvider.updateAllWidgets(context)
    }

    @Test
    fun `darwish curated irab aligns 100 percent with repository ayahs and includes ilm al maani`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val curatedCoordinates = listOf(
            1 to (1..7),
            2 to (1..5),
            2 to (255..255),
            94 to (1..8),
            103 to (1..3),
            108 to (1..3),
            110 to (1..3),
            112 to (1..4),
            113 to (1..5),
            114 to (1..6)
        )
        val mismatches = mutableListOf<String>()
        for ((surahNum, ayahRange) in curatedCoordinates) {
            val surahAyahs = repo.getSurahAyahs(surahNum).associateBy { it.ayahNumber }
            for (ayahNum in ayahRange) {
                val ayah = surahAyahs[ayahNum]
                assertNotNull("Missing Ayah $surahNum:$ayahNum", ayah)
                val analysis = QuranGrammarAnalyzer.analyzeAyah(
                    ayahText = ayah!!.textArabic,
                    surahNumber = surahNum,
                    ayahNumber = ayahNum
                )
                if (analysis.sourceReference != "على منهج كتاب «إعراب القرآن وبيانه»") {
                    mismatches += "$surahNum:$ayahNum [${ayah.textArabic}] -> ${analysis.words.map { it.cleanWord }}"
                } else {
                    assertTrue("Empty words in $surahNum:$ayahNum", analysis.words.isNotEmpty())
                    assertTrue("Empty sentenceClauses in $surahNum:$ayahNum", analysis.sentenceClauses.isNotEmpty())
                    assertTrue("Empty ilmAlMaani in $surahNum:$ayahNum", analysis.ilmAlMaani.isNotEmpty())
                    assertFalse("Blank rhetoricalNote in $surahNum:$ayahNum", analysis.rhetoricalNote.isNullOrBlank())
                }
            }
        }
        assertTrue("Layer 1 curated Darwish alignment mismatches: ${mismatches.joinToString(" | ")}", mismatches.isEmpty())
    }

    @Test
    fun `layer 2 grammar avoids verb and proclitic false positives and produces ilm al maani`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        // Nouns starting with ب/ك/ل or الـ must NOT be stripped into false prepositions/pronouns or marked as verbs
        val mustBeNouns = listOf("بَحْرٌ", "كَبِيرٌ", "لِسَانٍ", "ٱلْمَلِكُ", "ٱلْوُجُوهُ", "أَصْحَٰبُ", "تَقْوَىٰ", "لِبَاسًا")
        for (word in mustBeNouns) {
            val res = QuranGrammarAnalyzer.analyzeWord(word)
            assertFalse("Noun '$word' misclassified as verb: ${res.wordCategory}", res.wordCategory.startsWith("فعل"))
            assertFalse("Noun '$word' misclassified as jar wa majrur: ${res.wordCategory} / ${res.irabCase}", res.wordCategory.contains("حرف جر"))
        }

        // Attached pronouns on genuine possessives work cleanly
        val rabbuka = QuranGrammarAnalyzer.analyzeWord("رَبُّكَ")
        assertTrue("Expected suffix pronoun on رَبُّكَ: ${rabbuka.irabCase}", rabbuka.irabCase.contains("ضمير متصل"))

        // Present verbs detected properly
        val yuminun = QuranGrammarAnalyzer.analyzeWord("يُؤْمِنُونَ")
        assertTrue("Expected present verb on يُؤْمِنُونَ: ${yuminun.wordCategory}", yuminun.wordCategory.startsWith("فعل مضارع"))

        // Full Layer 2 ayahs return Ilm al-Maani + sentenceClauses
        val ayahs2 = repo.getSurahAyahs(2)
        val baqarah6 = ayahs2.first { it.ayahNumber == 6 }
        val analysis = QuranGrammarAnalyzer.analyzeAyah(baqarah6.textArabic, 2, 6)
        assertTrue("Expected sentenceClauses in Layer 2 analysis for 2:6", analysis.sentenceClauses.isNotEmpty())
        assertTrue("Expected ilmAlMaani in Layer 2 analysis for 2:6", analysis.ilmAlMaani.isNotEmpty())
    }

    @Test
    fun `tajweed analyzer and extractor handle iqlab tanween, qalqalah, muqattaat, and uthmani hamza accurately`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        // 1. Uthmani encoding marks U+06E2/U+06ED on Tanween without 'ب' must NOT trigger false Iqlab
        val falseIqlabCases = listOf(
            "قَدِيرٌۭ",
            "جَنَّٰتٍۢ تَجْرِى",
            "هُدًۭى لِّلْمُتَّقِينَ"
        )
        for (sample in falseIqlabCases) {
            val rules = com.example.core.QuranTajweedExtractor.extractRules(sample, isNightTheme = false)
            assertFalse("False Iqlab reported for '$sample'", rules.any { it.id == "iqlab" })
        }

        // 2. Real Iqlab (Noon Sakinah or Tanween followed by 'ب') MUST trigger Iqlab
        val trueIqlabCases = listOf(
            "أَنۢبِـُٔونِى",
            "صُمٌّۢ بُكْمٌ"
        )
        for (sample in trueIqlabCases) {
            val rules = com.example.core.QuranTajweedExtractor.extractRules(sample, isNightTheme = false)
            assertTrue("Missing Iqlab for '$sample'", rules.any { it.id == "iqlab" })
        }

        // 3. Qalqalah Sughra & Kubra distinction on Al-Ikhlas 112:3
        val ikhlas3 = repo.getSurahAyahs(112).first { it.ayahNumber == 3 }.textArabic
        val qalqalahRules = com.example.core.QuranTajweedExtractor.extractRules(ikhlas3, isNightTheme = false)
        val qalqalahRule = qalqalahRules.firstOrNull { it.id == "qalqalah" }
        assertNotNull("Expected qalqalah rule in 112:3 ($ikhlas3)", qalqalahRule)
        assertTrue("Expected قلقلة صغرى in 112:3 matchingWords (${qalqalahRule!!.matchingWords})", qalqalahRule.matchingWords.any { it.contains("صغرى") })
        assertTrue("Expected قلقلة كبرى in 112:3 matchingWords (${qalqalahRule.matchingWords})", qalqalahRule.matchingWords.any { it.contains("كبرى") })

        // 4. Huruf Muqatta'at (Alif-Lam-Meem 2:1) reports مد لازم حرفي ٦ حركات in matchingWords
        val baqarah1 = repo.getSurahAyahs(2).first { it.ayahNumber == 1 }.textArabic
        val muqattaatMadd = com.example.core.QuranTajweedExtractor.extractRules(baqarah1, isNightTheme = false).firstOrNull { it.id == "madd" }
        assertNotNull("Expected madd rule for 2:1", muqattaatMadd)
        assertTrue(
            "Expected مد لازم حرفي in 2:1 matchingWords (${muqattaatMadd!!.matchingWords})",
            muqattaatMadd.matchingWords.any { it.contains("حرفي") }
        )

        // 5. Ayat al-Kursi preserves exact text with tatweel hamza
        val baqarah255 = repo.getSurahAyahs(2).first { it.ayahNumber == 255 }.textArabic
        val annotated = TajweedAnalyzer.buildAnnotatedAyah(baqarah255, tajweedEnabled = true, highlightedWordIndex = -1, isNightTheme = false)
        assertEquals(baqarah255, annotated.text)
    }

    @Test
    fun `miracles deduplicated cleanly, stories 20_25_26 split, spiritual seed 39_53 full, and tafsirs free of html artifacts`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        // 1. Miracles distinct titles & IDs
        val miracles = ContemplationMiraclesData.entries
        assertEquals("Duplicate IDs in ContemplationMiraclesData", miracles.size, miracles.map { it.id }.toSet().size)
        assertEquals("Duplicate titles in ContemplationMiraclesData", miracles.size, miracles.map { it.titleArabic }.toSet().size)

        // 2. Musa story 20:25 and 20:26 split properly
        val stories = AssetDataLoader.loadProphetStories(context)
        val musa = stories.firstOrNull { story -> story.verses.any { it.surahNumber == 20 && it.ayahNumber == 25 } }
        assertNotNull("Missing Musa story with 20:25", musa)
        assertTrue("Expected 20:26 verse entry in Musa story", musa!!.verses.any { it.surahNumber == 20 && it.ayahNumber == 26 })
        val musa25 = musa.verses.first { it.surahNumber == 20 && it.ayahNumber == 25 }
        assertFalse("20:25 should not merge 20:26 text", musa25.arabicText.contains("وَيَسِّرْ"))

        // 3. SpiritualSeedData 39:53 contains full ayah ending
        val allText = SpiritualSeedData.thematicTopics.flatMap { it.references }.joinToString("\n") { it.verseText }
        assertTrue("SpiritualSeedData should contain complete 39:53 text", allText.contains("إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ"))

        // 4. All 6236 tafsirs free of HTML tags or replacement characters
        val allAyahs = repo.getAllPagesGrouped().flatMap { it.ayahs }
        assertEquals(6236, allAyahs.size)
        for (a in allAyahs) {
            assertFalse("HTML tag in Muyassar ${a.surahNumber}:${a.ayahNumber}", a.tafsirMuyassar.contains('<') || a.tafsirMuyassar.contains('>'))
            assertFalse("HTML tag in Mukhtasar ${a.surahNumber}:${a.ayahNumber}", a.tafsirMukhtasar.contains('<') || a.tafsirMukhtasar.contains('>'))
            assertFalse("Replacement char in text ${a.surahNumber}:${a.ayahNumber}", a.textArabic.contains('\uFFFD'))
        }
    }

    @Test
    fun `stress test tajweed analyzer, extractor, and grammar analyzer across all 6236 ayahs without exceptions`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val allAyahs = repo.getAllPagesGrouped().flatMap { it.ayahs }
        assertEquals(6236, allAyahs.size)

        for (ayah in allAyahs) {
            val annotated = TajweedAnalyzer.buildAnnotatedAyah(
                text = ayah.textArabic,
                tajweedEnabled = true,
                highlightedWordIndex = 0,
                isNightTheme = true
            )
            assertEquals("Text mutated by TajweedAnalyzer at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.textArabic, annotated.text)

            val rules = com.example.core.QuranTajweedExtractor.extractRules(ayah.textArabic, isNightTheme = false)
            assertTrue("Rule with empty matchingWords at ${ayah.surahNumber}:${ayah.ayahNumber}", rules.all { it.matchingWords.isNotEmpty() })

            val grammar = QuranGrammarAnalyzer.analyzeAyah(ayah.textArabic, ayah.surahNumber, ayah.ayahNumber)
            assertTrue("Empty grammar words at ${ayah.surahNumber}:${ayah.ayahNumber}", grammar.words.isNotEmpty())
            assertTrue("Empty sentenceClauses at ${ayah.surahNumber}:${ayah.ayahNumber}", grammar.sentenceClauses.isNotEmpty())
            assertTrue("Empty ilmAlMaani at ${ayah.surahNumber}:${ayah.ayahNumber}", grammar.ilmAlMaani.isNotEmpty())
        }
    }

    @Test
    fun `tajweed rules registry catalog and structured ayah markers validate 100 percent against quran repository`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        com.example.core.TajweedRulesRegistry.initialize(context)

        val catalog = com.example.core.TajweedRulesRegistry.getCatalog()
        assertTrue("Expected >= 20 catalog rules, got ${catalog.size}", catalog.size >= 20)
        assertEquals("Duplicate catalog rule codes", catalog.size, catalog.map { it.code }.toSet().size)
        for (rule in catalog) {
            assertTrue("Blank titleArabic for ${rule.code}", rule.titleArabic.isNotBlank())
            assertTrue("Blank accreditedDescription for ${rule.code}", rule.accreditedDescription.isNotBlank())
            assertTrue("Invalid sunnyColorHex for ${rule.code}", rule.sunnyColorHex.startsWith("#"))
            assertTrue("Invalid nightColorHex for ${rule.code}", rule.nightColorHex.startsWith("#"))
        }

        val markerKeys = mutableListOf<Pair<Int, Int>>()
        context.assets.open("tajweed_ayah_markers.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { raw ->
                val line = raw.trim()
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val coord = line.substringBefore('|').split(':')
                assertEquals("Invalid coordinate '$line'", 2, coord.size)
                val s = coord[0].toInt()
                val a = coord[1].toInt()
                markerKeys += s to a
            }
        }
        assertTrue("Expected curated marker lines in tajweed_ayah_markers.txt", markerKeys.size >= 40)

        val heavyOrRa = setOf('خ', 'ص', 'ض', 'غ', 'ط', 'ق', 'ظ', 'ر', 'ل')
        val problems = mutableListOf<String>()
        for ((s, a) in markerKeys) {
            val ayah = repo.getSurahAyahs(s).firstOrNull { it.ayahNumber == a }
            if (ayah == null) {
                problems += "Missing ayah $s:$a"
                continue
            }
            val words = ayah.textArabic.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val entries = com.example.core.TajweedRulesRegistry.getStructuredMarkers(s, a)
            if (entries.isEmpty()) {
                problems += "No structured markers parsed for $s:$a"
                continue
            }
            for (entry in entries) {
                if (entry.wordIndex !in words.indices) {
                    problems += "$s:$a wordIndex=${entry.wordIndex} out of bounds (words=${words.size}) for '${entry.targetText}'"
                }
                if (com.example.core.TajweedRulesRegistry.findRule(entry.ruleCode) == null) {
                    problems += "$s:$a unknown ruleCode '${entry.ruleCode}'"
                }
                if (entry.ruleCode == "tafkheem") {
                    val base = entry.targetText.firstOrNull { ch ->
                        val c = ch.code
                        !((c in 0x0610..0x061A) || (c in 0x064B..0x065F) || c == 0x0670 || (c in 0x06D6..0x06ED))
                    }
                    if (base !in heavyOrRa) {
                        problems += "$s:$a light letter '$base' (${entry.targetText}) mislabelled tafkheem in word '${words.getOrNull(entry.wordIndex)}'"
                    }
                }
            }
            val resolved = com.example.core.TajweedRulesRegistry.resolveClusterRulesForWords(words, s, a)
            if (resolved.size != entries.size) {
                val resolvedKeys = resolved.map { it.wordIndex }.groupingBy { it }.eachCount()
                val expectedKeys = entries.map { it.wordIndex }.groupingBy { it }.eachCount()
                problems += "$s:$a resolved ${resolved.size}/${entries.size} clusters (resolvedWords=$resolvedKeys expected=$expectedKeys)"
            }

            val annotated = TajweedAnalyzer.buildAnnotatedAyah(
                text = ayah.textArabic,
                tajweedEnabled = true,
                highlightedWordIndex = -1,
                isNightTheme = false,
                surahNumber = s,
                ayahNumber = a
            )
            assertEquals("Mutated text at $s:$a", ayah.textArabic, annotated.text)
            assertTrue("FontWeight span leaked at $s:$a", annotated.spanStyles.none { it.item.fontWeight != null })

            // Lafz al-Jalalah must never have partial mid-word spans
            val allahIdx = annotated.text.indexOf("ٱللَّهِ")
            if (allahIdx >= 0) {
                val allahRange = allahIdx until (allahIdx + "ٱللَّهِ".length)
                val badSpan = annotated.spanStyles.any { sp ->
                    sp.start < allahRange.last + 1 && sp.end > allahRange.first &&
                        !(sp.start <= allahRange.first && sp.end >= allahRange.last + 1)
                }
                if (badSpan) problems += "$s:$a split Lafz al-Jalalah span"
            }

            val summaryRules = QuranGrammarAnalyzer.analyzeAyahTajweedRules(ayah.textArabic, false, s, a)
            assertTrue("Expected summary rules at $s:$a", summaryRules.isNotEmpty())
        }
        assertTrue("Tajweed asset marker audit problems:\n${problems.joinToString("\n")}", problems.isEmpty())
    }

    @Test
    fun `room v2 database api formats stores and migrates structured tafsirs and ayah irab reliably`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val contentRepo = QuranContentRepository(context)

        // 1. Verify TafsirAndIrabFormatter HTML & whitespace normalization
        val cleaned = com.example.data.local.room.TafsirAndIrabFormatter.formatTafsirText(
            "  <p>معنى&nbsp;<b>الآية</b>&nbsp;&amp; شرحها  </p>  "
        )
        assertEquals("معنى الآية & شرحها.", cleaned)

        // 2. Verify Room v2 repository APIs for Tafsirs & Ayah I'rab
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            RattelRoomDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val roomRepo = RattelRoomRepository(db)
            val fatihah = contentRepo.getSurahAyahs(1)
            val baqarah = contentRepo.getSurahAyahs(2)

            val syncedTafsirs = roomRepo.syncStructuredTafsirsForSurah(fatihah, contentRepo::normalizeArabicForSearch)
            assertEquals(14, syncedTafsirs) // 7 ayahs * 2 verified sources
            assertEquals(14, roomRepo.getTafsirEntryCount())

            val tafsirAyah2 = roomRepo.observeStructuredTafsirsForAyah(1, 2).first()
            assertEquals(2, tafsirAyah2.size)
            assertTrue(tafsirAyah2.all { it.isVerified && it.formattedText.isNotBlank() && !it.formattedText.contains('<') })

            val surahTafsirs = roomRepo.observeStructuredTafsirsForSurah(1, com.example.data.local.room.TafsirAndIrabFormatter.SOURCE_MUKHTASAR).first()
            assertEquals(7, surahTafsirs.size)

            val tafsirSearch = roomRepo.searchStructuredTafsirs(contentRepo.normalizeArabicForSearch("الحمد")).first()
            assertTrue(tafsirSearch.any { it.surahNumber == 1 && it.ayahNumber == 2 })

            val syncedIrab = roomRepo.syncStructuredIrabForSurah(fatihah)
            assertEquals(7, syncedIrab)
            assertEquals(7, roomRepo.getIrabEntryCount())

            val storedFatihah1 = roomRepo.observeAyahIrab(1, 1).first()
            assertNotNull(storedFatihah1)
            assertTrue(storedFatihah1!!.isCuratedDarwish)
            assertTrue(storedFatihah1.formattedSummary.contains("إعراب المفردات"))
            val expectedFatihah1 = QuranGrammarAnalyzer.analyzeAyah(fatihah.first().textArabic, 1, 1)
            assertEquals(expectedFatihah1.words.size, storedFatihah1.analysis.words.size)
            assertEquals(expectedFatihah1.sentenceClauses.size, storedFatihah1.analysis.sentenceClauses.size)
            assertEquals(expectedFatihah1.ilmAlMaani, storedFatihah1.analysis.ilmAlMaani)

            // Layer 2 Ayah (2:6) on-demand computation & caching
            val baqarah6 = baqarah.first { it.ayahNumber == 6 }
            val storedBaqarah6 = roomRepo.getOrComputeAndStoreAyahIrab(baqarah6)
            assertFalse(storedBaqarah6.isCuratedDarwish)
            assertTrue(storedBaqarah6.analysis.words.isNotEmpty())
            assertTrue(storedBaqarah6.analysis.sentenceClauses.isNotEmpty())
            assertTrue(storedBaqarah6.analysis.ilmAlMaani.isNotEmpty())
            assertTrue(roomRepo.observeSurahIrab(1).first().size == 7)
        } finally {
            db.close()
        }

        // 3. Verify MIGRATION_1_2 executes cleanly against a v1 SQLite database
        val dbName = "rattel_migration_test_${System.currentTimeMillis()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqliteDb.use { s ->
            s.execSQL(
                "CREATE TABLE IF NOT EXISTS `offline_quran_ayahs` (`id` TEXT NOT NULL, `surah_number` INTEGER NOT NULL, `ayah_number` INTEGER NOT NULL, `text_arabic` TEXT NOT NULL, `normalized_text` TEXT NOT NULL, `tafsir_muyassar` TEXT NOT NULL, `tafsir_mukhtasar` TEXT NOT NULL, `page_number` INTEGER NOT NULL, `juz_number` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            s.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_offline_quran_ayahs_surah_number_ayah_number` ON `offline_quran_ayahs` (`surah_number`, `ayah_number`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_quran_ayahs_page_number` ON `offline_quran_ayahs` (`page_number`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_quran_ayahs_juz_number` ON `offline_quran_ayahs` (`juz_number`)")
            s.execSQL(
                "CREATE TABLE IF NOT EXISTS `prayer_time_settings` (`id` INTEGER NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `location_label` TEXT NOT NULL, `time_zone_id` TEXT, `has_explicit_selection` INTEGER NOT NULL, `calculation_method_id` TEXT NOT NULL, `asr_madhhab_id` TEXT NOT NULL, `gps_accuracy_meters` REAL, `auto_gps_enabled` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            s.execSQL(
                "CREATE TABLE IF NOT EXISTS `favorite_azkar` (`dhikr_id` TEXT NOT NULL, `category_id` TEXT NOT NULL, `category_title_arabic` TEXT NOT NULL, `text` TEXT NOT NULL, `reference` TEXT NOT NULL, `target_count` INTEGER NOT NULL, `saved_at_millis` INTEGER NOT NULL, PRIMARY KEY(`dhikr_id`))"
            )
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_favorite_azkar_category_id` ON `favorite_azkar` (`category_id`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_favorite_azkar_saved_at_millis` ON `favorite_azkar` (`saved_at_millis`)")
            s.execSQL("INSERT INTO favorite_azkar VALUES ('d1', 'c1', 'أذكار', 'سبحان الله', 'مسلم', 33, 1000)")
            s.version = 1
        }

        val migratedDb = androidx.room.Room.databaseBuilder(
            context,
            RattelRoomDatabase::class.java,
            dbName
        )
            .addMigrations(RattelRoomDatabase.MIGRATION_1_2, RattelRoomDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val repoMigrated = RattelRoomRepository(migratedDb)
            // Existing v1 data preserved
            assertTrue(repoMigrated.observeFavoriteAzkarIds().first().contains("d1"))
            // v2 tables operational immediately after migration
            val fatihah1 = contentRepo.getSurahAyahs(1).first()
            val storedTafsirs = repoMigrated.getOrStoreStructuredTafsirsForAyah(fatihah1, contentRepo::normalizeArabicForSearch)
            assertEquals(2, storedTafsirs.size)
            val storedIrab = repoMigrated.getOrComputeAndStoreAyahIrab(fatihah1)
            assertEquals(4, storedIrab.analysis.words.size)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun `regression checks for locale hex formatting, settings whitelist, audio lifecycle, and arabic digit page input`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(
                context,
                com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId("com.aistudio.rattel.kqzmxp")
                    .setProjectId("demo-rattel-test")
                    .setApiKey("fake-api-key")
                    .build()
            )
        }

        // 1. Arabic locale must never break ASCII hex formatting or color parsing
        val prevLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            val formattedHex = String.format(java.util.Locale.US, "#%06X", 0x0E7C5B)
            assertEquals("#0E7C5B", formattedHex)
            assertNotNull(com.example.ui.theme.parseHexColorOrNull(formattedHex))
            assertEquals("294", ProgressDateHelper.normalizeDigitsToAscii("٢٩٤").filter { it.isDigit() })
        } finally {
            java.util.Locale.setDefault(prevLocale)
        }

        // 1b. Closed-class Uthmani hamzated forms resolve accurately in QuranGrammarAnalyzer
        assertEquals("ضمير منفصل", QuranGrammarAnalyzer.analyzeWord("إِيَّاكَ").wordCategory)
        assertEquals("ضمير منفصل", QuranGrammarAnalyzer.analyzeWord("أَنتُمْ").wordCategory)
        assertEquals("اسم إشارة", QuranGrammarAnalyzer.analyzeWord("أُو۟لَٰٓئِكَ").wordCategory)
        assertEquals("فعل ناسخ", QuranGrammarAnalyzer.analyzeWord("أَصْبَحَ").wordCategory)
        assertEquals("فعل ناسخ", QuranGrammarAnalyzer.analyzeWord("أَمْسَىٰ").wordCategory)
        assertEquals("أداة شرط", QuranGrammarAnalyzer.analyzeWord("إِذَا").wordCategory)
        assertEquals("حرف ناسخ", QuranGrammarAnalyzer.analyzeWord("لَٰكِنَّ").wordCategory)

        // 2. ViewModel settings whitelist drops invalid keys while accepting boolean/string settings cleanly
        val repo = QuranContentRepository(context)
        val dummyFsRepo = RattelFirestoreRepository(context)
        val vm = RattelViewModel(
            currentUserId = "offline_local",
            initialDisplayName = "القارئ",
            firestoreRepo = dummyFsRepo,
            quranContentRepo = repo,
            appContext = context,
            isCloudSyncEnabled = false
        )
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        vm.updateSettings(
            mapOf(
                "tajweedColorsEnabled" to true,
                "smartNightMode" to true,
                "kidsPin" to "٥٦٧٨",
                "unexpectedDisallowedField" to "should_not_persist"
            )
        )
        delay(80)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertTrue(vm.profile.value.tajweedColorsEnabled)
        assertTrue(vm.profile.value.smartNightMode)
        assertEquals("5678", vm.profile.value.kidsPin)
        val rawPrefs = context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE)
        assertFalse(rawPrefs.contains("unexpectedDisallowedField"))

        // 3. VoiceRecitationRecorder.stopRecording and SynchronizedComparisonPlayer.stopAll are idempotent
        val recorder = com.example.audio.VoiceRecitationRecorder(context)
        assertEquals(null, recorder.stopRecording())
        val syncPlayer = com.example.audio.SynchronizedComparisonPlayer(context)
        syncPlayer.stopAll()
        syncPlayer.stopAll()
    }

    @Test
    fun `comprehensive tajweed accuracy covers madd_iwad, idgham_ghunnah examples, tanween alif maqsura carrier, and waqf ra tarqeeq`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.core.TajweedRulesRegistry.initialize(context)

        // 1. Registry has dedicated madd_iwad and accurate two-word idgham_ghunnah examples (no ن+ف or ن+ر)
        val maddIwad = com.example.core.TajweedRulesRegistry.findRule("madd_iwad")
        assertNotNull("madd_iwad rule must exist in catalog", maddIwad)
        assertEquals("مد العوض", maddIwad!!.titleArabic)

        val idghamGhunnah = com.example.core.TajweedRulesRegistry.findRule("idgham_ghunnah")
        assertNotNull(idghamGhunnah)
        assertFalse(idghamGhunnah!!.exampleArabic.contains("يَنفَعُ"))
        assertFalse(idghamGhunnah.exampleArabic.contains("مِن رَّبِّهِمْ"))
        assertTrue(idghamGhunnah.exampleArabic.contains("مَن يَعْمَلْ"))

        // 2. Tanween carrier skip across Uthmani Alif Maqsura + dagger alif (هُدًۭى لِّلْمُتَّقِينَ)
        val huda = "هُدًۭى لِّلْمُتَّقِينَ"
        val hudaExtracted = QuranGrammarAnalyzer.analyzeAyahTajweedRules(huda, isNightTheme = false)
        assertTrue(
            "Expected Idgham bila ghunnah on هُدًۭى لِّلْمُتَّقِينَ, got=${hudaExtracted.map { it.id to it.matchingWords }}",
            hudaExtracted.any { it.id == "idgham" && it.matchingWords.any { w -> w.contains("إدغام بغير غنة") } }
        )

        // 3. Ayah-end Waqf Tarqeeq on Ra preceded by Yaa Sakinah or Kasra (e.g. بَصِيرٌ / قَدِيرٌ) must not color Ra as Tafkheem
        val baseerSummary = QuranGrammarAnalyzer.analyzeAyahTajweedRules("إِنَّهُۥ بِعِبَادِهِۦ خَبِيرٌۢ بَصِيرٌ", isNightTheme = false)
        assertTrue(
            "Expected Waqf Ra Tarqeeq note for بَصِيرٌ, got=${baseerSummary.map { it.id to it.matchingWords }}",
            baseerSummary.any { it.matchingWords.any { w -> w.contains("ترقيق الراء وقفًا") } }
        )
        val baseerWord = "بَصِيرٌ"
        val baseerSpan = TajweedAnalyzer.buildAnnotatedAyah(
            text = baseerWord,
            tajweedEnabled = true,
            highlightedWordIndex = -1,
            isNightTheme = false
        )
        val raIndex = baseerWord.indexOf('ر')
        val raColoredTafkheem = baseerSpan.spanStyles.any { sp ->
            sp.start <= raIndex && sp.end > raIndex &&
                sp.item.color == com.example.ui.theme.tajweedPaletteFor(false).tafkheem
        }
        assertFalse("Final Ra in بَصِيرٌ when paused is Muraqqaq and must not be highlighted Tafkheem", raColoredTafkheem)
    }

    @Test
    fun `comprehensive irab and morphology fixes handle lafz jalalah proclitics, nouns ending in ta, singular yaa-nun nouns, passive present, and qul`() {
        // 1. Proclitics on Lafz al-Jalalah
        for (token in listOf("وَلِلَّهِ", "فَلِلَّهِ", "وَبِٱللَّهِ", "وَتَٱللَّهِ")) {
            val res = QuranGrammarAnalyzer.analyzeWord(token)
            assertEquals("Expected Lafz al-Jalalah for $token", "لفظ الجلالة", res.wordCategory)
        }

        // 2. Nouns ending in Taa must never be misclassified as past verbs with Taa al-Fa'il
        for (noun in listOf("بَيْتَ", "صَوْتُ", "مَوْتُ", "طَاغُوتَ")) {
            val res = QuranGrammarAnalyzer.analyzeWord(noun)
            assertFalse(
                "$noun must not be misclassified as past verb, got '${res.wordCategory}' / '${res.irabCase}'",
                res.wordCategory.contains("فعل ماض") || res.irabCase.contains("تاء الفاعل")
            )
        }

        // 3. Singular nouns ending in -ين (الدِّينِ / يَقِينٍ / مُبِينٍ) must NOT become جمع مذكر سالم
        val deenCtx = QuranGrammarAnalyzer.analyzeAyah("فِى ٱلدِّينِ يَقِينٍ مُّبِينٍ", 999, 1)
        deenCtx.words.forEach { w ->
            assertFalse(
                "Singular noun ${w.rawWord} misclassified as masculine sound plural: ${w.wordCategory}",
                w.wordCategory.contains("جمع مذكر سالم")
            )
        }

        // 4. Passive present verb assigns نائب فاعل to the following nominative noun
        val passiveCtx = QuranGrammarAnalyzer.analyzeAyah("يُخْلَقُ ٱلْإِنسَٰنُ", 999, 2)
        assertTrue(
            "Expected مضارع مبني للمجهول on يُخْلَقُ, got '${passiveCtx.words[0].wordCategory}' / '${passiveCtx.words[0].irabCase}'",
            passiveCtx.words[0].wordCategory.contains("مبني للمجهول") || passiveCtx.words[0].irabCase.contains("مبني للمجهول")
        )
        assertTrue(
            "Expected نائب فاعل on ٱلْإِنسَٰنُ after يُخْلَقُ, got '${passiveCtx.words[1].syntacticRole}' / '${passiveCtx.words[1].irabCase}'",
            passiveCtx.words[1].syntacticRole.contains("نائب فاعل") || passiveCtx.words[1].irabCase.contains("نائب فاعل")
        )

        // 5. Curated and lexicon entries for قُلْ correctly state dropped الواو
        val qulCtx = QuranGrammarAnalyzer.analyzeAyah("قُلْ هُوَ ٱللَّهُ أَحَدٌ", 112, 1)
        assertTrue(
            "Expected Curated قُلْ morphological note to state حُذفت عينه (الواو), got '${qulCtx.words.first().morphologicalBreakdown}'",
            qulCtx.words.first().morphologicalBreakdown.contains("الواو")
        )
    }

    @Test
    fun `full quran corpus, tafsir cleanliness, thematic topics, prophet stories, and contemplation verse integrity audit`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val surahs = QuranSeedData.allSurahs
        assertEquals("Expected all 114 surahs", 114, surahs.size)

        val ayahMap = HashMap<Pair<Int, Int>, AyahData>(6400)
        val dirtyTafsirs = mutableListOf<String>()
        for (s in 1..114) {
            val ayahs = repo.getSurahAyahs(s)
            assertEquals("Surah $s ayah count mismatch", surahs.first { it.number == s }.ayahCount, ayahs.size)
            for (ayah in ayahs) {
                ayahMap[s to ayah.ayahNumber] = ayah
                val formattedMuyassar = com.example.data.local.room.TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMuyassar)
                val formattedMukhtasar = com.example.data.local.room.TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMukhtasar)
                if (formattedMuyassar.isBlank() || formattedMukhtasar.isBlank()) {
                    dirtyTafsirs += "$s:${ayah.ayahNumber} blank tafsir"
                }
                val dirtyPattern = Regex("&nbsp;|&quot;|&amp;|&lt;|&gt;|<[^>]+>")
                if (dirtyPattern.containsMatchIn(formattedMuyassar)) {
                    dirtyTafsirs += "$s:${ayah.ayahNumber} uncleaned Muyassar HTML"
                }
                if (dirtyPattern.containsMatchIn(formattedMukhtasar)) {
                    dirtyTafsirs += "$s:${ayah.ayahNumber} uncleaned Mukhtasar HTML"
                }
            }
        }
        assertEquals("Total canonical Quran ayahs", 6236, ayahMap.size)
        assertTrue("Uncleaned or blank tafsirs:\n${dirtyTafsirs.take(20).joinToString("\n")}", dirtyTafsirs.isEmpty())

        fun uthmaniMatchSkeleton(raw: String): String {
            val cleaned = raw
                .replace("\u0640", "")
                .replace("\u0649\u0670", "ا")
                .replace('\u0671', 'ا')
                .replace('\u0622', 'ا')
                .replace('\u0623', 'ا')
                .replace('\u0625', 'ا')
                .replace('\u0621', 'ا')
                .replace('\u0672', 'ا')
                .replace('\u0673', 'ا')
                .replace('\u0626', 'ا')
                .replace('\u0649', 'ي')
                .replace('\u06E7', 'ي')
                .replace('\u0624', 'و')
                .replace('\u0629', 'ه')
            val sb = StringBuilder(cleaned.length)
            for (ch in cleaned) {
                if (ch in '\u0627'..'\u064A' && ch != 'ا') {
                    sb.append(ch)
                }
            }
            return sb.toString()
                .replace("صلو", "صل")
                .replace("زكو", "زك")
                .replace("حيو", "حي")
                .replace("برهم", "برهيم")
                .replace("ييد", "يد")
                .replace("لليل", "ليل")
        }

        // Verify SpiritualSeedData.thematicTopics verse references against canonical corpus
        val topicIssues = mutableListOf<String>()
        for (topic in SpiritualSeedData.thematicTopics) {
            for (ref in topic.references) {
                val canonical = ayahMap[ref.surahNumber to ref.ayahNumber]
                if (canonical == null) {
                    topicIssues += "Missing ayah ${ref.surahNumber}:${ref.ayahNumber} for topic ${topic.id}"
                } else if (!uthmaniMatchSkeleton(canonical.textArabic).contains(uthmaniMatchSkeleton(ref.verseText))) {
                    topicIssues += "Mismatch in topic ${topic.id} ${ref.surahNumber}:${ref.ayahNumber}: seed='${ref.verseText}' vs canonical='${canonical.textArabic}'"
                }
            }
        }
        assertTrue("Thematic topic verse mismatches:\n${topicIssues.joinToString("\n")}", topicIssues.isEmpty())

        // Verify stories.json Quran verses against canonical corpus
        val storiesJsonText = context.assets.open("stories.json").bufferedReader().use { it.readText() }
        val storiesArr = org.json.JSONArray(storiesJsonText)
        val storyIssues = mutableListOf<String>()
        for (i in 0 until storiesArr.length()) {
            val storyObj = storiesArr.getJSONObject(i)
            val id = storyObj.optString("id")
            val verses = storyObj.optJSONArray("verses") ?: continue
            for (j in 0 until verses.length()) {
                val v = verses.getJSONObject(j)
                val sNum = v.getInt("surahNumber")
                val aNum = v.getInt("ayahNumber")
                val txt = v.getString("arabicText")
                val canonical = ayahMap[sNum to aNum]
                if (canonical == null) {
                    storyIssues += "Story $id missing ayah $sNum:$aNum"
                } else if (!uthmaniMatchSkeleton(canonical.textArabic).contains(uthmaniMatchSkeleton(txt))) {
                    storyIssues += "Story $id $sNum:$aNum mismatch: story='$txt' vs canonical='${canonical.textArabic}'"
                }
            }
        }
        assertTrue("Prophet stories verse mismatches:\n${storyIssues.joinToString("\n")}", storyIssues.isEmpty())

        // Verify ContemplationMiraclesData entries with relatedSurahNumber/relatedAyahNumber quote authentic Quran fragments
        val miracleIssues = mutableListOf<String>()
        for (entry in ContemplationMiraclesData.entries) {
            val sNum = entry.relatedSurahNumber ?: continue
            val aNum = entry.relatedAyahNumber ?: continue
            val combinedWindow = ((aNum - 1).coerceAtLeast(1)..(aNum + 3))
                .mapNotNull { ayahMap[sNum to it]?.textArabic }
                .joinToString(" ")
            val canonicalSkel = uthmaniMatchSkeleton(combinedWindow)
            val firstQuote = Regex("﴿([^﴾]+)﴾").find(entry.scriptureText)?.groupValues?.get(1)
            if (firstQuote.isNullOrBlank()) {
                miracleIssues += "${entry.id}: has relatedSurahNumber=$sNum:$aNum but no ﴿...﴾ quote"
                continue
            }
            val segments = firstQuote.split("۝", "...").map { it.trim() }.filter { it.isNotBlank() }
            for (seg in segments) {
                val segSkel = uthmaniMatchSkeleton(seg)
                if (segSkel.isNotBlank() && !canonicalSkel.contains(segSkel)) {
                    miracleIssues += "${entry.id} ($sNum:$aNum) segment mismatch: '$seg' vs '$combinedWindow'"
                }
            }
        }
        assertTrue("Contemplation miracles Quran quote mismatches:\n${miracleIssues.joinToString("\n")}", miracleIssues.isEmpty())
    }

    @Test
    fun `regression checks for cloud-offline progress durability, audio player safe lifecycle, and widget resilience`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            com.google.firebase.FirebaseApp.initializeApp(
                context,
                com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId("com.aistudio.rattel.kqzmxp")
                    .setProjectId("demo-rattel-test")
                    .setApiKey("fake-api-key")
                    .build()
            )
        }

        // Pre-seed local progress so cold-start initialValue with cloud enabled preserves existing progress
        val localStore = LocalOfflineStore(context)
        localStore.updateProgress(
            surahNumber = 2,
            ayahNumber = 255,
            pageNumber = 42,
            incrementPages = 3L,
            incrementAyat = 15L,
            incrementMinutes = 6L
        )

        val repo = QuranContentRepository(context)
        val fsRepo = RattelFirestoreRepository(context)
        val cloudVm = RattelViewModel(
            currentUserId = "test_cloud_user",
            initialDisplayName = "قارئ السحابة",
            firestoreRepo = fsRepo,
            quranContentRepo = repo,
            appContext = context,
            isCloudSyncEnabled = true
        )
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // Cold-start progress must not reset to surah 1 / 0 pages
        assertEquals(2L, cloudVm.readingProgress.value.lastSurahNumber)
        assertEquals(42L, cloudVm.readingProgress.value.lastPageNumber)
        assertEquals(3L, cloudVm.readingProgress.value.totalPagesRead)

        // Updates must persist locally and trigger user feedback even when cloud sync fails offline
        cloudVm.recordReadingProgress(
            surahNumber = 18,
            ayahNumber = 10,
            pageNumber = 294,
            incrementPages = 2L,
            incrementAyat = 10L,
            incrementMinutes = 4L
        )
        cloudVm.toggleMemorizedSurah(18)
        cloudVm.updateSettings(mapOf("quranFontSizeSp" to 32L))
        delay(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        val savedAfterActions = localStore.loadProgress()
        assertEquals(18L, savedAfterActions.lastSurahNumber)
        assertEquals(294L, savedAfterActions.lastPageNumber)
        assertEquals(5L, savedAfterActions.totalPagesRead)
        assertTrue(savedAfterActions.memorizedSurahs.contains(18))
        assertEquals(32L, localStore.loadProfile().quranFontSizeSp)

        // QuranAudioPlayerManager safe no-op lifecycle calls when idle
        val playerScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
        val audioPlayer = com.example.audio.QuranAudioPlayerManager(
            context = context,
            scope = playerScope,
            archiveManager = QuranAudioArchiveManager(context),
            onAyahCompleted = { _, _ -> }
        )
        audioPlayer.setPlaybackSpeed(0f) // clamped safely without crash
        audioPlayer.seekTo(1500L)
        audioPlayer.stop()
        audioPlayer.release()

        // PrayerTimesWidgetProvider direct broadcast handling must not throw
        val widgetProvider = PrayerTimesWidgetProvider()
        widgetProvider.onReceive(context, android.content.Intent(PrayerTimesWidgetProvider.ACTION_REFRESH_PRAYER_WIDGET))
        PrayerTimesWidgetProvider.updateAllWidgets(context)
        delay(100)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
    }

    @Test
    fun `unified background hex sanitization persists valid colors rejects bad hex and tajweed cache differentiates themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()
        val store = LocalOfflineStore(context)

        // Valid custom background + font colors persist cleanly
        store.updateProfile(
            mapOf(
                "customBgHex" to " #faf7ee ",
                "customTextHex" to "#1a1d1b",
                "tajweedColorsEnabled" to false
            )
        )
        val loadedValid = store.loadProfile()
        assertEquals("#FAF7EE", loadedValid.customBgHex)
        assertEquals("#1A1D1B", loadedValid.customTextHex)
        assertFalse(loadedValid.tajweedColorsEnabled)

        // Malformed hex strings are sanitized safely to empty string
        store.updateProfile(mapOf("customBgHex" to "not_a_hex", "customTextHex" to "123"))
        val loadedSanitized = store.loadProfile()
        assertEquals("", loadedSanitized.customBgHex)
        assertEquals("", loadedSanitized.customTextHex)

        // TajweedAnalyzer cache differentiates tajweedEnabled and isNightTheme reliably
        val sample = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val plainFirst = TajweedAnalyzer.buildAnnotatedAyah(sample, tajweedEnabled = false, highlightedWordIndex = -1, isNightTheme = false, surahNumber = 1, ayahNumber = 1)
        val plainSecond = TajweedAnalyzer.buildAnnotatedAyah(sample, tajweedEnabled = false, highlightedWordIndex = -1, isNightTheme = false, surahNumber = 1, ayahNumber = 1)
        assertTrue(plainFirst.spanStyles.isEmpty())
        assertEquals(plainFirst, plainSecond)

        val tajweedSunny = TajweedAnalyzer.buildAnnotatedAyah(sample, tajweedEnabled = true, highlightedWordIndex = -1, isNightTheme = false, surahNumber = 1, ayahNumber = 1)
        val tajweedNight = TajweedAnalyzer.buildAnnotatedAyah(sample, tajweedEnabled = true, highlightedWordIndex = -1, isNightTheme = true, surahNumber = 1, ayahNumber = 1)
        assertEquals(sample, tajweedSunny.text)
        assertEquals(sample, tajweedNight.text)
        assertTrue(tajweedSunny.spanStyles.isNotEmpty())
        assertTrue(tajweedNight.spanStyles.isNotEmpty())
    }
}
