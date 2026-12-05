package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.local.room.RattelRoomDatabase
import com.example.data.local.room.RattelRoomRepository
import com.example.data.model.AyahData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.zip.GZIPInputStream

data class MushafPageData(
    val pageNumber: Int,
    val juzNumber: Int,
    val primarySurahNumber: Int,
    val ayahs: List<AyahData>
)

/**
 * Loads the complete 114-Surah, 6,236-Ayah Holy Quran in authentic Uthmani script
 * along with Tafsir Al-Muyassar and Tafsir Al-Mukhtasar from compressed GZIP assets,
 * and persists/queries the full indexed corpus inside [RattelRoomDatabase] for reliable
 * 100% offline reading and indexed Surah/Page/Juz/Text queries.
 */
class QuranContentRepository(
    private val context: Context,
    private val roomDatabase: RattelRoomDatabase = RattelRoomDatabase.getInstance(context)
) {
    private val roomRepo = RattelRoomRepository(roomDatabase)
    private val seedMutex = Mutex()

    @Volatile
    private var fullQuranCache: Map<Int, List<AyahData>>? = null

    fun observeSurahAyahs(surahNumber: Int): Flow<List<AyahData>> =
        roomRepo.observeSurahAyahs(surahNumber)

    fun observePageAyahs(pageNumber: Int): Flow<List<AyahData>> =
        roomRepo.observePageAyahs(pageNumber)

    fun observeJuzAyahs(juzNumber: Int): Flow<List<AyahData>> =
        roomRepo.observeJuzAyahs(juzNumber)

    fun observeOfflineQuranAyahCount(): Flow<Int> =
        roomRepo.observeOfflineQuranAyahCount()

    fun observeSearchQuran(query: String): Flow<List<AyahData>> =
        roomRepo.searchOfflineQuran(normalizeArabicForSearch(query))

    private fun ensureFullQuranLoaded(): Map<Int, List<AyahData>> {
        fullQuranCache?.let { return it }
        synchronized(this) {
            fullQuranCache?.let { return it }
            val loaded = loadCompressedUthmaniQuranFromAssets()
            fullQuranCache = loaded
            return loaded
        }
    }

    private fun openAssetTextWithFallback(baseName: String): String {
        return try {
            context.assets.open("$baseName.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            GZIPInputStream(context.assets.open("$baseName.json.gz"))
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    private fun loadCompressedUthmaniQuranFromAssets(): Map<Int, List<AyahData>> {
        return try {
            val quranJsonStr = openAssetTextWithFallback("quran_uthmani_full")
            val tafsirObj = try {
                JSONObject(openAssetTextWithFallback("tafsir_muyassar_full"))
            } catch (e: Exception) {
                Log.w("QuranContentRepo", "Optional tafsir_muyassar_full failed: ${e.message}")
                null
            }
            val mukhtasarObj = try {
                JSONObject(openAssetTextWithFallback("tafsir_mukhtasar_full"))
            } catch (e: Exception) {
                Log.w("QuranContentRepo", "Optional tafsir_mukhtasar_full failed: ${e.message}")
                null
            }

            val root = JSONObject(quranJsonStr)
            val surahsArr = root.getJSONArray("surahs")
            val result = HashMap<Int, List<AyahData>>(114)

            for (i in 0 until surahsArr.length()) {
                val sObj = surahsArr.getJSONObject(i)
                val sNum = sObj.getInt("s")
                val sTafsir = tafsirObj?.optJSONObject(sNum.toString())
                val sMukhtasar = mukhtasarObj?.optJSONObject(sNum.toString())
                val ayahsArr = sObj.getJSONArray("a")
                val ayahs = ArrayList<AyahData>(ayahsArr.length())
                for (j in 0 until ayahsArr.length()) {
                    val aObj = ayahsArr.getJSONObject(j)
                    val aNum = aObj.getInt("n")
                    val rawText = aObj.getString("t").replace("\uFEFF", "").trimStart(' ')
                    val cleanedText = if (sNum != 1 && sNum != 9 && aNum == 1) {
                        stripLeadingBasmala(rawText)
                    } else {
                        rawText
                    }
                    val tafsirText = sTafsir?.optString(aNum.toString(), "").orEmpty()
                    val mukhtasarText = sMukhtasar?.optString(aNum.toString(), "").orEmpty()
                    ayahs.add(
                        AyahData(
                            surahNumber = sNum,
                            ayahNumber = aNum,
                            textArabic = cleanedText,
                            tafsirMuyassar = tafsirText,
                            pageNumber = aObj.optInt("p", 1),
                            juzNumber = aObj.optInt("j", 1),
                            tafsirMukhtasar = mukhtasarText
                        )
                    )
                }
                result[sNum] = ayahs
            }
            result
        } catch (e: Exception) {
            Log.e("QuranContentRepo", "Failed to load compressed Uthmani Quran asset", e)
            QuranSeedData.bundledAyahs
        }
    }

    /**
     * Ensures the full Uthmani Quran corpus (all 6,236 ayahs) is persisted and indexed
     * in [RattelRoomDatabase] (`offline_quran_ayahs`) for offline reading.
     */
    suspend fun ensureRoomDatabaseSeeded(force: Boolean = false): Int = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            val currentCount = roomRepo.getCachedQuranAyahCount()
            if (!force && currentCount >= TOTAL_QURAN_AYAHS) {
                return@withLock currentCount
            }
            val fullMap = ensureFullQuranLoaded()
            val allAyahs = ArrayList<AyahData>(TOTAL_QURAN_AYAHS)
            for (surahNum in 1..114) {
                fullMap[surahNum]?.let { allAyahs.addAll(it) }
            }
            if (allAyahs.isNotEmpty()) {
                roomRepo.syncQuranAyahs(allAyahs, ::normalizeArabicForSearch)
            }
            roomRepo.getCachedQuranAyahCount()
        }
    }

    suspend fun getAllPagesGrouped(): List<MushafPageData> = withContext(Dispatchers.IO) {
        val byPage = HashMap<Int, MutableList<AyahData>>(604)
        val cachedRoomCount = roomRepo.getCachedQuranAyahCount()
        if (cachedRoomCount >= TOTAL_QURAN_AYAHS && fullQuranCache == null) {
            val roomAyahs = roomRepo.getAllQuranAyahsOnce()
            if (roomAyahs.size >= TOTAL_QURAN_AYAHS) {
                for (ayah in roomAyahs) {
                    byPage.getOrPut(ayah.pageNumber) { ArrayList(18) }.add(ayah)
                }
            }
        }
        if (byPage.isEmpty()) {
            val fullMap = ensureFullQuranLoaded()
            for (surahNum in 1..114) {
                val list = fullMap[surahNum] ?: continue
                for (ayah in list) {
                    byPage.getOrPut(ayah.pageNumber) { ArrayList(18) }.add(ayah)
                }
            }
        }
        (1..604).mapNotNull { page ->
            val ayahs = byPage[page]
            if (ayahs.isNullOrEmpty()) null
            else MushafPageData(
                pageNumber = page,
                juzNumber = ayahs.first().juzNumber,
                primarySurahNumber = ayahs.first().surahNumber,
                ayahs = ayahs
            )
        }
    }

    suspend fun getPageAyahs(pageNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        val safePage = pageNumber.coerceIn(1, 604)
        if (roomRepo.getCachedQuranAyahCount() < TOTAL_QURAN_AYAHS) {
            ensureRoomDatabaseSeeded()
        }
        val roomMatches = roomRepo.getPageAyahsOnce(safePage)
        if (roomMatches.isNotEmpty()) {
            return@withContext roomMatches
        }
        val fullMap = ensureFullQuranLoaded()
        val matches = ArrayList<AyahData>(20)
        for (surahNum in 1..114) {
            val list = fullMap[surahNum] ?: continue
            for (ayah in list) {
                if (ayah.pageNumber == safePage) matches.add(ayah)
            }
        }
        matches
    }

    suspend fun getJuzAyahs(juzNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        val safeJuz = juzNumber.coerceIn(1, 30)
        if (roomRepo.getCachedQuranAyahCount() < TOTAL_QURAN_AYAHS) {
            ensureRoomDatabaseSeeded()
        }
        val roomMatches = roomRepo.getJuzAyahsOnce(safeJuz)
        if (roomMatches.isNotEmpty()) {
            return@withContext roomMatches
        }
        val fullMap = ensureFullQuranLoaded()
        val matches = ArrayList<AyahData>(250)
        for (surahNum in 1..114) {
            val list = fullMap[surahNum] ?: continue
            for (ayah in list) {
                if (ayah.juzNumber == safeJuz) matches.add(ayah)
            }
        }
        matches
    }

    suspend fun getAyah(surahNumber: Int, ayahNumber: Int): AyahData? = withContext(Dispatchers.IO) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceAtLeast(1)
        roomRepo.getAyahOnce(safeSurah, safeAyah)?.let { return@withContext it }
        getSurahAyahs(safeSurah).firstOrNull { it.ayahNumber == safeAyah }
    }

    suspend fun getNextAyahAcrossQuran(surahNumber: Int, ayahNumber: Int): AyahData? = withContext(Dispatchers.IO) {
        val currentSurah = getSurahAyahs(surahNumber)
        val sameSurahNext = currentSurah.firstOrNull { it.ayahNumber == ayahNumber + 1 }
        if (sameSurahNext != null) return@withContext sameSurahNext
        if (surahNumber < 114) {
            val nextSurah = getSurahAyahs(surahNumber + 1)
            return@withContext nextSurah.firstOrNull()
        }
        null
    }

    suspend fun getPreviousAyahAcrossQuran(surahNumber: Int, ayahNumber: Int): AyahData? = withContext(Dispatchers.IO) {
        if (ayahNumber > 1) {
            val currentSurah = getSurahAyahs(surahNumber)
            val prev = currentSurah.firstOrNull { it.ayahNumber == ayahNumber - 1 }
            if (prev != null) return@withContext prev
        }
        if (surahNumber > 1) {
            val prevSurah = getSurahAyahs(surahNumber - 1)
            return@withContext prevSurah.lastOrNull()
        }
        null
    }

    suspend fun getSurahAyahs(surahNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val cached = roomRepo.getSurahAyahsOnce(safeSurah)
        val expectedCount = QuranSeedData.allSurahs.firstOrNull { it.number == safeSurah }?.ayahCount ?: 0
        if (cached.isNotEmpty() && (expectedCount == 0 || cached.size >= expectedCount)) {
            return@withContext cached
        }

        val fullMap = ensureFullQuranLoaded()
        val ayahs = fullMap[safeSurah] ?: QuranSeedData.bundledAyahs[safeSurah].orEmpty()
        if (ayahs.isNotEmpty()) {
            roomRepo.syncQuranAyahs(ayahs, ::normalizeArabicForSearch)
        }
        ayahs
    }

    suspend fun searchQuran(query: String): List<AyahData> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val normalizedQuery = normalizeArabicForSearch(trimmed)
        val fuzzySuggestion = com.example.core.FuzzyArabicSearch.suggestCorrection(trimmed)
        val effectiveNorm = if (fuzzySuggestion != null) normalizeArabicForSearch(fuzzySuggestion) else normalizedQuery
        if (effectiveNorm.isBlank()) return@withContext emptyList()

        val matches = ArrayList<AyahData>(40)
        val seenIds = HashSet<String>(40)

        // 1. Indexed Room query first when populated
        if (normalizedQuery.isNotBlank()) {
            for (ayah in roomRepo.searchOfflineQuranOnce(normalizedQuery)) {
                val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
                if (seenIds.add(key)) {
                    matches.add(ayah)
                    if (matches.size >= 40) return@withContext matches
                }
            }
        }
        if (effectiveNorm != normalizedQuery) {
            for (ayah in roomRepo.searchOfflineQuranOnce(effectiveNorm)) {
                val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
                if (seenIds.add(key)) {
                    matches.add(ayah)
                    if (matches.size >= 40) return@withContext matches
                }
            }
        }

        // 2. Full Uthmani + Tafsir search pass (covers unseeded or Tafsir matches)
        val fullMap = ensureFullQuranLoaded()
        for (surahNum in 1..114) {
            val list = fullMap[surahNum] ?: continue
            for (ayah in list) {
                val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
                if (key in seenIds) continue
                if (
                    ayah.textArabic.contains(trimmed) ||
                    normalizeArabicForSearch(ayah.textArabic).contains(normalizedQuery) ||
                    normalizeArabicForSearch(ayah.textArabic).contains(effectiveNorm) ||
                    ayah.tafsirMukhtasar.contains(trimmed) ||
                    normalizeArabicForSearch(ayah.tafsirMukhtasar).contains(normalizedQuery) ||
                    ayah.tafsirMuyassar.contains(trimmed) ||
                    normalizeArabicForSearch(ayah.tafsirMuyassar).contains(normalizedQuery)
                ) {
                    if (seenIds.add(key)) {
                        matches.add(ayah)
                        if (matches.size >= 40) return@withContext matches
                    }
                }
            }
        }

        // 3. Forgiving typo-tolerant fuzzy pass if few direct matches found
        if (matches.size < 15) {
            for (surahNum in 1..114) {
                val list = fullMap[surahNum] ?: continue
                for (ayah in list) {
                    val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
                    if (key in seenIds) continue
                    if (com.example.core.FuzzyArabicSearch.matchesFuzzy(ayah.textArabic, trimmed) ||
                        com.example.core.FuzzyArabicSearch.matchesFuzzy(ayah.tafsirMukhtasar, trimmed)
                    ) {
                        seenIds.add(key)
                        matches.add(ayah)
                        if (matches.size >= 40) return@withContext matches
                    }
                }
            }
        }
        matches
    }

    private fun stripLeadingBasmala(text: String): String {
        val parts = text.trimStart().split(Regex("\\s+"), limit = 5)
        if (parts.size >= 5) {
            val firstFourNormalized = normalizeArabicForSearch(parts.take(4).joinToString(" "))
            if (firstFourNormalized == "بسم الله الرحمن الرحيم") {
                return parts[4].trimStart()
            }
        }
        return text
    }

    fun normalizeArabicForSearch(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\u0671', '\u0622', '\u0623', '\u0625', '\u0672', '\u0673' -> sb.append('ا')
                '\u0649' -> sb.append('ي')
                '\u0629' -> sb.append('ه')
                '\u0624' -> sb.append('و')
                '\u0626' -> sb.append('ي')
                '\u0640', '\uFEFF' -> Unit // strip tatweel & BOM
                in '\u0610'..'\u061A',
                in '\u064B'..'\u065F',
                '\u0670',
                in '\u06D6'..'\u06ED' -> Unit // strip harakat & Uthmani waqf/small letters
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    companion object {
        const val TOTAL_QURAN_AYAHS = 6236
    }
}
