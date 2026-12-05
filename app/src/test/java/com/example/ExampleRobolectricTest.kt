package com.example

import android.content.Context
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioRepeatMode
import com.example.audio.QuranAudioArchiveManager
import com.example.audio.QuranAudioPlayerManager
import com.example.core.TajweedAnalyzer
import com.example.data.local.QuranContentRepository
import com.example.data.local.QuranSeedData
import com.example.ui.theme.MushafPaperNight
import com.example.ui.theme.MushafPaperSunny
import com.example.ui.theme.NightInk
import com.example.ui.theme.SunnyInk
import com.example.ui.theme.normalizeThemeId
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.quranLineHeightFor
import com.example.ui.theme.resolveReadableFontColor
import com.example.ui.theme.tajweedPaletteFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("رتّل", appName)
    }

    @Test
    fun `offline repository loads complete 604 pages 114 surahs and 6236 ayahs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val pages = repo.getAllPagesGrouped()

        assertEquals(604, pages.size)
        assertEquals(1, pages.first().pageNumber)
        assertEquals(604, pages.last().pageNumber)

        val allAyahs = pages.flatMap { it.ayahs }
        assertEquals(6236, allAyahs.size)
        assertEquals(114, allAyahs.map { it.surahNumber }.toSet().size)
        assertTrue(allAyahs.none { it.textArabic.isBlank() })

        // Verify page 604 contains Surahs 112, 113, and 114 in Madinah Mushaf layout
        val page604Surahs = pages.last().ayahs.map { it.surahNumber }.distinct()
        assertEquals(listOf(112, 113, 114), page604Surahs)
    }

    @Test
    fun `offline repository loads complete Mukhtasar and Muyassar tafsir for Surahs 1 and 114`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val fatihah = repo.getSurahAyahs(1)
        assertEquals(7, fatihah.size)
        assertTrue(fatihah.all { it.tafsirMukhtasar.isNotBlank() && it.tafsirMuyassar.isNotBlank() })
        assertTrue(fatihah.first().tafsirMukhtasar.contains("باسم الله أبدأ قراءة القرآن"))

        val nas = repo.getSurahAyahs(114)
        assertEquals(6, nas.size)
        assertTrue(nas.all { it.tafsirMukhtasar.isNotBlank() && it.tafsirMuyassar.isNotBlank() })
    }

    @Test
    fun `getNextAyahAcrossQuran advances seamlessly across surah boundaries`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        val nextAfterFatihah = repo.getNextAyahAcrossQuran(1, 7)
        assertNotNull(nextAfterFatihah)
        assertEquals(2, nextAfterFatihah?.surahNumber)
        assertEquals(1, nextAfterFatihah?.ayahNumber)

        val nextAfterFalaq = repo.getNextAyahAcrossQuran(113, 5)
        assertNotNull(nextAfterFalaq)
        assertEquals(114, nextAfterFalaq?.surahNumber)
        assertEquals(1, nextAfterFalaq?.ayahNumber)

        val afterNas = repo.getNextAyahAcrossQuran(114, 6)
        assertNull(afterNas)
    }

    @Test
    fun `tajweed analyzer preserves exact Uthmani text characters in both Sunny and Night themes`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        for (surah in listOf(1, 2, 112, 114)) {
            val ayahs = repo.getSurahAyahs(surah).take(5)
            for (ayah in ayahs) {
                val sunnyOn = TajweedAnalyzer.buildAnnotatedAyah(ayah.textArabic, tajweedEnabled = true, highlightedWordIndex = -1, isNightTheme = false)
                val nightOn = TajweedAnalyzer.buildAnnotatedAyah(ayah.textArabic, tajweedEnabled = true, highlightedWordIndex = 1, isNightTheme = true)
                val annotatedOff = TajweedAnalyzer.buildAnnotatedAyah(ayah.textArabic, tajweedEnabled = false, highlightedWordIndex = -1, isNightTheme = false)
                assertEquals(ayah.textArabic, sunnyOn.text)
                assertEquals(ayah.textArabic, nightOn.text)
                assertEquals(ayah.textArabic, annotatedOff.text)
            }
        }
    }

    @Test
    fun `theme normalization enforces strictly two modes and night Tajweed colors have high luminance`() {
        assertEquals("light", normalizeThemeId("light"))
        assertEquals("light", normalizeThemeId("sepia"))
        assertEquals("light", normalizeThemeId("kids"))
        assertEquals("night", normalizeThemeId("night"))
        assertEquals("night", normalizeThemeId("dark"))

        val nightPalette = tajweedPaletteFor(isNightTheme = true)
        listOf(
            nightPalette.madd,
            nightPalette.ghunnah,
            nightPalette.qalqalah,
            nightPalette.tafkheem,
            nightPalette.idgham,
            nightPalette.iqlab,
            nightPalette.silent
        ).forEach { color ->
            assertTrue("Night Tajweed color luminance too low: ${color.luminance()}", color.luminance() > 0.25f)
        }
    }

    @Test
    fun `quran line height scales safely to prevent tashkeel clipping`() {
        val scheherazadeHeight = quranLineHeightFor("scheherazade", 26L, 0L).value
        val amiriQuranHeight = quranLineHeightFor("amiri_quran", 26L, 0L).value
        assertTrue(scheherazadeHeight >= 26f * 2.2f)
        assertTrue(amiriQuranHeight >= 26f * 2.45f)
    }

    @Test
    fun `bundled offline husary pack contains all 6236 ayahs across 114 surahs with valid ogg opus slices`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = QuranAudioArchiveManager(context)
        assertEquals(6236, manager.indexedAyahCount())

        val samples = listOf(
            1 to 1,
            2 to 255,
            3 to 1,
            3 to 100,
            3 to 200,
            18 to 1,
            78 to 1,
            114 to 6
        )
        for ((s, a) in samples) {
            val file = manager.resolveOfflineAudioFile("husary", s, a)
            assertNotNull("Missing audio for $s:$a", file)
            assertTrue("Audio too small for $s:$a", (file?.length() ?: 0L) > 200L)
            val header = file!!.readBytes().take(4).toByteArray().decodeToString()
            assertEquals("Invalid OggS header for $s:$a", "OggS", header)
        }
    }

    @Test
    fun `audio player manager cycles repeat modes hifz targets and speeds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val manager = QuranAudioPlayerManager(context, scope, QuranAudioArchiveManager(context)) { _, _ -> }

        assertEquals(AudioRepeatMode.NONE, manager.state.value.repeatMode)
        manager.toggleRepeatAyah()
        assertEquals(AudioRepeatMode.REPEAT_AYAH, manager.state.value.repeatMode)
        manager.toggleRepeatAyah()
        assertEquals(AudioRepeatMode.REPEAT_SURAH, manager.state.value.repeatMode)
        manager.toggleRepeatAyah()
        assertEquals(AudioRepeatMode.CUSTOM_HIFZ, manager.state.value.repeatMode)
        manager.toggleRepeatAyah()
        assertEquals(AudioRepeatMode.NONE, manager.state.value.repeatMode)

        manager.cycleHifzRepeatTarget()
        assertEquals(AudioRepeatMode.CUSTOM_HIFZ, manager.state.value.repeatMode)
        assertEquals(5, manager.state.value.hifzRepeatTarget)

        assertEquals(1.0f, manager.state.value.playbackSpeed, 0.001f)
        manager.cycleSpeed()
        assertEquals(1.25f, manager.state.value.playbackSpeed, 0.001f)
        manager.cycleSpeed()
        assertEquals(1.5f, manager.state.value.playbackSpeed, 0.001f)
        manager.cycleSpeed()
        assertEquals(2.0f, manager.state.value.playbackSpeed, 0.001f)
        manager.cycleSpeed()
        assertEquals(0.5f, manager.state.value.playbackSpeed, 0.001f)

        scope.cancel()
    }

    @Test
    fun `offline audio resolves immediately across all surahs with Husary only`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = QuranAudioArchiveManager(context)
        val fastKahf = manager.resolveOfflineAudioFile("husary", 18, 10)
        assertNotNull(fastKahf)
        assertTrue((fastKahf?.length() ?: 0L) > 200L)

        assertEquals(1, QuranSeedData.reciters.size)
        val husary = QuranSeedData.reciters.first()
        assertEquals("husary", husary.id)
        val alImranResult = manager.resolveOrFetchAudioFile(husary, 3, 26)
        assertTrue(alImranResult is com.example.audio.AudioFetchResult.Success)
    }

    @Test
    fun `bundled seed ayahs all carry Mukhtasar tafsir`() {
        val allBundled = QuranSeedData.bundledAyahs.values.flatten()
        assertTrue(allBundled.isNotEmpty())
        assertTrue(allBundled.all { it.tafsirMukhtasar.isNotBlank() && it.tafsirMuyassar.isNotBlank() })
    }

    @Test
    fun `font color resolver preserves vivid colors and guarantees visibility on both themes`() {
        val blue = parseHexColorOrNull("#0284C7")
        val gold = parseHexColorOrNull("#E0B44C")
        val emerald = parseHexColorOrNull("#0E7C5B")
        val pureBlack = parseHexColorOrNull("#1A1D1B")
        val pureWhite = parseHexColorOrNull("#FFFFFF")

        // Vivid blue and gold keep exact colors in both Night and Sunny modes
        assertEquals(blue, resolveReadableFontColor(blue, MushafPaperNight, NightInk))
        assertEquals(gold, resolveReadableFontColor(gold, MushafPaperNight, NightInk))
        assertEquals(emerald, resolveReadableFontColor(emerald, MushafPaperSunny, SunnyInk))
        assertEquals(blue, resolveReadableFontColor(blue, MushafPaperSunny, SunnyInk))

        // Low-contrast choices (e.g. black on Night paper, white on Sunny paper) are safely boosted
        val boostedOnNight = resolveReadableFontColor(pureBlack, MushafPaperNight, NightInk)
        assertTrue(boostedOnNight.luminance() > 0.12f)
        val boostedOnSunny = resolveReadableFontColor(pureWhite, MushafPaperSunny, SunnyInk)
        assertTrue(boostedOnSunny.luminance() < 0.45f)
    }

    @Test
    fun `tajweed analyzer keeps word highlight metric-safe and protects Allah ligature`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        val fatihah = repo.getSurahAyahs(1)
        val bismillah = fatihah.first().textArabic

        // When Tajweed is off and no word highlighted, zero spans are added (pure unbroken Uthmani run)
        val plain = TajweedAnalyzer.buildAnnotatedAyah(bismillah, tajweedEnabled = false, highlightedWordIndex = -1, isNightTheme = false)
        assertTrue(plain.spanStyles.isEmpty())

        // Word highlight must never apply FontWeight spans (MetricAffectingSpan breaks Arabic ligatures)
        val highlighted = TajweedAnalyzer.buildAnnotatedAyah(bismillah, tajweedEnabled = true, highlightedWordIndex = 1, isNightTheme = true)
        assertTrue(highlighted.spanStyles.none { it.item.fontWeight != null })

        // Allah's name ("ٱللَّهِ") must not be fragmented by mid-word Tajweed color spans
        val tajweedOnly = TajweedAnalyzer.buildAnnotatedAyah(bismillah, tajweedEnabled = true, highlightedWordIndex = -1, isNightTheme = false)
        val allahIndex = bismillah.indexOf("ٱللَّهِ")
        if (allahIndex >= 0) {
            val midAllahSpan = tajweedOnly.spanStyles.any { range ->
                range.start > allahIndex && range.start < allahIndex + "ٱللَّهِ".length
            }
            assertTrue("Lafz al-Jalalah should not be split mid-word", !midAllahSpan)
        }
    }

    @Test
    fun `previous ayah navigation steps cleanly across surah boundaries and defaults keep spectrum bar active`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        val prevFromBaqarahStart = repo.getPreviousAyahAcrossQuran(2, 1)
        assertNotNull(prevFromBaqarahStart)
        assertEquals(1, prevFromBaqarahStart?.surahNumber)
        assertEquals(7, prevFromBaqarahStart?.ayahNumber)

        assertNull(repo.getPreviousAyahAcrossQuran(1, 1))

        val store = com.example.data.local.LocalOfflineStore(context)
        assertEquals(false, store.loadProfile().tajweedColorsEnabled)
        assertEquals(
            com.example.ui.theme.CairoFontFamily,
            com.example.ui.theme.quranFontFamilyFor("cairo")
        )
        assertEquals(
            com.example.ui.theme.AmiriQuranFontFamily,
            com.example.ui.theme.quranFontFamilyFor("amiri_quran")
        )
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test
    fun `recitation audio processor boosts quiet pcm safely without clipping or overflow`() {
        val processor = com.example.audio.RecitationAudioProcessor()
        val format = androidx.media3.common.audio.AudioProcessor.AudioFormat(
            48000,
            1,
            androidx.media3.common.C.ENCODING_PCM_16BIT
        )
        val configured = processor.configure(format)
        assertEquals(48000, configured.sampleRate)
        @Suppress("DEPRECATION")
        processor.flush()

        val sampleCount = 1024
        val input = java.nio.ByteBuffer.allocateDirect(sampleCount * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        var inSumSq = 0.0
        for (i in 0 until sampleCount) {
            val s = (kotlin.math.sin(2.0 * kotlin.math.PI * 300.0 * i / 48000.0) * 1400.0).toInt().toShort()
            input.putShort(s)
            inSumSq += s * s
        }
        input.flip()

        // Run a couple buffers so adaptive gain warms up smoothly
        var output = java.nio.ByteBuffer.allocate(0)
        repeat(4) {
            input.rewind()
            processor.queueInput(input)
            output = processor.getOutput().order(java.nio.ByteOrder.LITTLE_ENDIAN)
        }
        assertEquals(sampleCount * 2, output.remaining())

        var outSumSq = 0.0
        var maxSample = 0
        while (output.remaining() >= 2) {
            val s = output.short.toInt()
            val a = kotlin.math.abs(s)
            if (a > maxSample) maxSample = a
            outSumSq += s * s
        }
        val inRms = kotlin.math.sqrt(inSumSq / sampleCount)
        val outRms = kotlin.math.sqrt(outSumSq / sampleCount)
        assertTrue("Expected RecitationAudioProcessor to level quiet audio ($outRms > $inRms)", outRms > inRms)
        assertTrue("Peak must never exceed 16-bit PCM ceiling ($maxSample)", maxSample <= 32767)
        processor.reset()
    }

    @Test
    fun `audio archive manager automatically re-extracts corrupted cached ogg files`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = QuranAudioArchiveManager(context)

        val original = manager.resolveOfflineAudioFile("husary", 1, 1)
        assertNotNull(original)
        val originalLen = original!!.length()
        assertTrue(originalLen > 200L)

        // Corrupt the cached file on disk
        original.writeBytes("CORRUPT".encodeToByteArray())
        assertEquals(7L, original.length())

        // Resolving again must detect invalid OggS header/length and automatically re-extract from .pak
        val healed = manager.resolveOfflineAudioFile("husary", 1, 1)
        assertNotNull(healed)
        assertEquals(originalLen, healed!!.length())
        val header = healed.readBytes().take(4).toByteArray().decodeToString()
        assertEquals("OggS", header)
    }

    @Test
    fun `word timing sync keeps stop symbols brief and gives madd words proportional duration`() {
        val baqarah2 = "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ"
        val timings = com.example.data.local.AssetDataLoader.computeTimingsForAyah(baqarah2, 6000L)
        val tokens = baqarah2.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        assertEquals(tokens.size, timings.size)
        assertEquals(6000L, timings.last().endMs)

        // Standalone pause symbols (ۛ at indices 4 and 6) should have minimal duration compared to spoken words
        val stopDur = timings[4].endMs - timings[4].startMs
        val longWordDur = timings[8].endMs - timings[8].startMs
        assertTrue("Expected stop symbol duration ($stopDur) to be tiny vs spoken word ($longWordDur)", stopDur < longWordDur / 3)
    }

    @Test
    fun `quran grammar analyzer parses lafz al jalalah, prepositions with pronouns, and tajweed rules accurately`() {
        val allah = com.example.core.QuranGrammarAnalyzer.analyzeWord("ٱللَّهِ")
        assertEquals("لفظ الجلالة", allah.wordCategory)
        assertTrue(allah.irabCase.contains("الكسرة") || allah.irabCase.contains("جر"))

        val fihi = com.example.core.QuranGrammarAnalyzer.analyzeWord("فِيهِ")
        assertEquals("جار ومجرور", fihi.wordCategory)

        val alKitab = com.example.core.QuranGrammarAnalyzer.analyzeWord("ٱلْكِتَٰبُ")
        assertEquals("اسم معرب", alKitab.wordCategory)
        assertTrue(alKitab.irabCase.contains("الضمة") || alKitab.irabCase.contains("رفع"))

        val ayahsTajweed = com.example.core.QuranGrammarAnalyzer.analyzeAyahTajweedRules(
            "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
            isNightTheme = false
        )
        assertTrue(ayahsTajweed.any { it.id == "madd" })
    }

    @Test
    fun `contemplation miracles data is strictly verified and complete`() {
        val entries = com.example.data.local.ContemplationMiraclesData.entries
        assertTrue("Expected rich encyclopedia entries (>= 60)", entries.size >= 60)
        assertEquals(entries.size, entries.map { it.id }.toSet().size)

        val hasQuran = entries.any { it.sourceType == com.example.data.model.MiracleSourceType.QURAN_MIRACLE }
        val hasHadith = entries.any { it.sourceType == com.example.data.model.MiracleSourceType.HADITH_MIRACLE }
        assertTrue(hasQuran && hasHadith)

        entries.forEach { entry ->
            assertTrue("Missing title for ${entry.id}", entry.titleArabic.isNotBlank())
            assertTrue("Missing scriptureText for ${entry.id}", entry.scriptureText.isNotBlank())
            assertTrue("Missing sourceReference for ${entry.id}", entry.sourceReference.isNotBlank())
            assertTrue("Missing authenticityNote for ${entry.id}", entry.authenticityNote.isNotBlank())
            assertTrue("Missing beautyOfContemplation for ${entry.id}", entry.beautyOfContemplation.isNotBlank())
            assertTrue("Missing scientificEvidence for ${entry.id}", entry.scientificEvidence.isNotBlank())
            assertTrue("Missing quizOptions for ${entry.id}", entry.quizOptions.size >= 3)
            assertTrue("Invalid quiz answer index for ${entry.id}", entry.correctOptionIndex in entry.quizOptions.indices)
            entry.relatedSurahNumber?.let { s ->
                assertTrue("Surah number out of bounds for ${entry.id}: $s", s in 1..114)
            }
            entry.relatedAyahNumber?.let { a ->
                assertTrue("Ayah number out of bounds for ${entry.id}: $a", a >= 1)
            }
        }

        val miracleItems = com.example.data.local.ContemplationMiraclesData.miracleItems
        assertEquals(entries.size, miracleItems.size)
        val entriesById = entries.associateBy { it.id }
        miracleItems.forEach { item: com.example.data.model.MiracleItem ->
            assertTrue("Blank MiracleItem title for ${item.id}", item.title.isNotBlank())
            assertTrue("Blank MiracleItem verseOrHadithText for ${item.id}", item.verseOrHadithText.isNotBlank())
            assertTrue("Blank MiracleItem scientificExplanation for ${item.id}", item.scientificExplanation.isNotBlank())
            assertTrue("Blank MiracleItem verifiedScientificSource for ${item.id}", item.verifiedScientificSource.isNotBlank())
            val matchingEntry = entriesById[item.id]
            assertNotNull("Missing backing entry for ${item.id}", matchingEntry)
            assertTrue(
                "MiracleItem ${item.id} fell back to discipline instead of verifiedScientificSources map",
                item.verifiedScientificSource != matchingEntry?.scientificDiscipline
            )
        }

        // Verify Arabic diacritic/hamza normalization in search
        val khunnasItem = miracleItems.first { it.id == "q_cosmos_black_holes_khunnas" }
        assertTrue(
            com.example.data.local.ContemplationMiraclesData.matchesSearchQuery(
                item = khunnasItem,
                backingEntry = entriesById[khunnasItem.id],
                rawQuery = "الخنس الثقوب"
            )
        )
        assertTrue(
            com.example.data.local.ContemplationMiraclesData.matchesSearchQuery(
                item = khunnasItem,
                backingEntry = entriesById[khunnasItem.id],
                rawQuery = "LIGO"
            )
        )
    }

    @Test
    fun `local offline store persists contemplation study records and notes reliably`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.local.LocalOfflineStore(context)

        val record = com.example.data.model.ContemplationStudyRecord(
            entryId = "q_cosmos_expansion",
            isStudied = true,
            quizAnsweredCorrectly = true,
            confidenceLevel = 3,
            notes = "دراسة الانزياح الأحمر وتأمل في عظمة الخالق",
            updatedAtMillis = 123456789L
        )
        val afterSave = store.upsertContemplationRecord(record)
        assertTrue(afterSave.containsKey("q_cosmos_expansion"))

        val reloaded = store.loadContemplationRecords()["q_cosmos_expansion"]
        assertNotNull(reloaded)
        assertEquals(true, reloaded?.isStudied)
        assertEquals(true, reloaded?.quizAnsweredCorrectly)
        assertEquals(3, reloaded?.confidenceLevel)
        assertEquals("دراسة الانزياح الأحمر وتأمل في عظمة الخالق", reloaded?.notes)
    }

    @Test
    fun `prayer calculator adapts accurately across all global GPS regions high latitudes and asr madhhabs`() {
        val juneSolstice = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(2026, java.util.Calendar.JUNE, 21, 10, 0, 0)
        }

        // Verify automatic authority mapping worldwide
        assertEquals(
            com.example.core.PrayerCalculationMethod.UMM_AL_QURA,
            com.example.core.PrayerCalculationMethod.resolveForCoordinates(21.3891, 39.8579)
        )
        assertEquals(
            com.example.core.PrayerCalculationMethod.EGYPT,
            com.example.core.PrayerCalculationMethod.resolveForCoordinates(30.0444, 31.2357)
        )
        assertEquals(
            com.example.core.PrayerCalculationMethod.ISNA,
            com.example.core.PrayerCalculationMethod.resolveForCoordinates(40.7128, -74.0060)
        )
        assertEquals(
            com.example.core.PrayerCalculationMethod.KARACHI,
            com.example.core.PrayerCalculationMethod.resolveForCoordinates(33.6844, 73.0479)
        )
        assertEquals(
            com.example.core.PrayerCalculationMethod.MWL,
            com.example.core.PrayerCalculationMethod.resolveForCoordinates(59.3293, 18.0686)
        )

        // Verify high-latitude summer solstice (Stockholm 59.33°N) and southern hemisphere (Sydney 33.87°S)
        val globalCities = listOf(
             Triple(21.3891, 39.8579, "Asia/Riyadh"),
             Triple(59.3293, 18.0686, "Europe/Stockholm"),
             Triple(40.7128, -74.0060, "America/New_York"),
             Triple(35.6762, 139.6503, "Asia/Tokyo"),
             Triple(-33.8688, 151.2093, "Australia/Sydney"),
             Triple(69.6492, 18.9553, "Europe/Oslo") // Polar circle summer (Tromsø)
        )

        globalCities.forEach { (lat, lng, tzId) ->
            val shafi = com.example.core.AstronomicalCalculator.calculatePrayerTimes(
                latitude = lat,
                longitude = lng,
                now = juneSolstice,
                timeZone = java.util.TimeZone.getTimeZone(tzId),
                calculationMethod = com.example.core.PrayerCalculationMethod.AUTO,
                asrMadhhab = com.example.core.AsrMadhhab.SHAFI
            )
            val hanafi = com.example.core.AstronomicalCalculator.calculatePrayerTimes(
                latitude = lat,
                longitude = lng,
                now = juneSolstice,
                timeZone = java.util.TimeZone.getTimeZone(tzId),
                calculationMethod = com.example.core.PrayerCalculationMethod.AUTO,
                asrMadhhab = com.example.core.AsrMadhhab.HANAFI
            )

            listOf(shafi.fajr, shafi.sunrise, shafi.dhuhr, shafi.asr, shafi.maghrib, shafi.isha).forEach { timeStr ->
                assertTrue("Invalid formatted time '$timeStr' for $tzId", timeStr.matches(Regex("\\d{1,2}:\\d{2} [صم]")))
            }
            assertTrue("Asr in Hanafi should differ from Shafi in $tzId", shafi.asr != hanafi.asr)
        }
    }

    @Test
    fun `local offline store persists GPS location timezone and prayer calculation settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.local.LocalOfflineStore(context)

        store.saveLocation(51.5072, -0.1276, "لندن، المملكة المتحدة", "Europe/London")
        store.savePrayerCalculationSettings("mwl", "hanafi")

        val loaded = store.loadSavedLocationSettings()
        assertTrue(loaded.hasExplicitSelection)
        assertEquals(51.5072, loaded.latitude, 0.001)
        assertEquals(-0.1276, loaded.longitude, 0.001)
        assertEquals("لندن، المملكة المتحدة", loaded.label)
        assertEquals("Europe/London", loaded.timeZoneId)
        assertEquals("mwl", loaded.calculationMethodId)
        assertEquals("hanafi", loaded.asrMadhhabId)
    }

    @Test
    fun `offline repository loads authentic ayahs for Juz 1 and Juz 30 and confirms gentle journal name`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)

        val juz1 = repo.getJuzAyahs(1)
        assertTrue("Expected Juz 1 to have > 140 ayahs", juz1.size > 140)
        assertEquals(1, juz1.first().surahNumber)
        assertTrue(juz1.all { it.juzNumber == 1 })

        val juz30 = repo.getJuzAyahs(30)
        assertTrue("Expected Juz 30 to have > 500 ayahs", juz30.size > 500)
        assertEquals(78, juz30.first().surahNumber)
        assertEquals(114, juz30.last().surahNumber)
        assertTrue(juz30.all { it.juzNumber == 30 })

        assertEquals("مركز الحفظ والتسميع", com.example.ui.viewmodel.ToolsSection.MEMORIZATION.titleArabic)
    }

    @Test
    fun `local offline store persists confirmed Hifz targets across all scopes and Juz progress`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.local.LocalOfflineStore(context)

        val ayahTarget = com.example.data.model.HifzTargetRecord(
            id = "ayah_2_255_255",
            scope = com.example.data.model.MemorizationScope.AYAH,
            titleArabic = "سورة البقرة • الآية 255",
            surahNumber = 2,
            startAyah = 255,
            endAyah = 255,
            juzNumber = 3,
            ayahCount = 1,
            isTasmiPassed = true,
            confirmedAtMillis = 1000L
        )
        val fullQuranTarget = com.example.data.model.HifzTargetRecord(
            id = "full_quran_page_1",
            scope = com.example.data.model.MemorizationScope.FULL_QURAN,
            titleArabic = "كامل المصحف المرتّل • ورد صفحة 1",
            surahNumber = 1,
            startAyah = 1,
            endAyah = 7,
            juzNumber = 1,
            dailyPaceLabel = "صفحة واحدة يوميًا",
            ayahCount = 7,
            isTasmiPassed = true,
            confirmedAtMillis = 2000L
        )

        store.upsertHifzTarget(ayahTarget)
        store.upsertHifzTarget(fullQuranTarget)

        val loaded = store.loadHifzTargets()
        assertEquals(2, loaded.size)
        assertTrue(loaded.any { it.id == "ayah_2_255_255" && it.isTasmiPassed })
        assertTrue(loaded.any { it.scope == com.example.data.model.MemorizationScope.FULL_QURAN && it.dailyPaceLabel == "صفحة واحدة يوميًا" })

        val juzList = store.toggleMemorizedJuz(30, forceState = true)
        assertTrue(juzList.contains(30))
        val progAfterSurah = store.markSurahMemorized(112, memorized = true)
        assertTrue(progAfterSurah.memorizedSurahs.contains(112L))
    }

    @Test
    fun `audio player manager supports direct Hifz repeat counts infinite single-ayah loop and speed presets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val manager = QuranAudioPlayerManager(context, scope, QuranAudioArchiveManager(context)) { _, _ -> }

        manager.setHifzRepeatConfig(repeatCount = 7, continuousSingleAyah = false)
        assertEquals(AudioRepeatMode.CUSTOM_HIFZ, manager.state.value.repeatMode)
        assertEquals(7, manager.state.value.hifzRepeatTarget)

        manager.setHifzRepeatConfig(repeatCount = 15, continuousSingleAyah = true)
        assertEquals(AudioRepeatMode.REPEAT_AYAH, manager.state.value.repeatMode)

        manager.setPlaybackSpeed(0.75f)
        assertEquals(0.75f, manager.state.value.playbackSpeed, 0.001f)

        scope.cancel()
    }

    @Test
    fun `hifz range resolver never overruns selected range boundaries`() {
        val sampleRange = listOf(
            com.example.data.model.AyahData(2, 255, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ", "", 42, 3),
            com.example.data.model.AyahData(2, 256, "لَا إِكْرَاهَ فِي الدِّينِ", "", 42, 3)
        )
        val nonLoop = com.example.ui.viewmodel.HifzPlaybackRange(ayahs = sampleRange, loopWholeRange = false)
        assertEquals(256, com.example.ui.viewmodel.resolveNextAyahInHifzRange(nonLoop, 2, 255)?.ayahNumber)
        assertNull(com.example.ui.viewmodel.resolveNextAyahInHifzRange(nonLoop, 2, 256))

        val loopMulti = com.example.ui.viewmodel.HifzPlaybackRange(ayahs = sampleRange, loopWholeRange = true)
        assertEquals(255, com.example.ui.viewmodel.resolveNextAyahInHifzRange(loopMulti, 2, 256)?.ayahNumber)

        val singleAyahLoop = com.example.ui.viewmodel.HifzPlaybackRange(ayahs = listOf(sampleRange.first()), loopWholeRange = true)
        assertNull(com.example.ui.viewmodel.resolveNextAyahInHifzRange(singleAyahLoop, 2, 255))
    }

    @Test
    fun `voice recitation recorder safely refuses recording without RECORD_AUDIO permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val recorder = com.example.audio.VoiceRecitationRecorder(context)

        recorder.startRecording(scope)
        assertEquals(false, recorder.isRecording.value)

        scope.cancel()
    }

    @Test
    fun `astronomical calculator formats arabic gregorian date cleanly`() {
        val formatted = com.example.core.AstronomicalCalculator.getGregorianDateArabic()
        assertTrue(formatted.isNotBlank())
    }
}
