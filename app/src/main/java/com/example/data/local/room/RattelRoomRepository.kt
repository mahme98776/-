package com.example.data.local.room

import androidx.room.withTransaction
import com.example.core.AyahGrammarAnalysis
import com.example.core.QuranGrammarAnalyzer
import com.example.data.local.LocalOfflineStore
import com.example.data.model.AyahData
import com.example.data.model.DhikrItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Clean typed domain record served from Room for formatted, verified Quran Tafsirs.
 */
data class StructuredTafsirRecord(
    val surahNumber: Int,
    val ayahNumber: Int,
    val sourceId: String,
    val sourceTitleArabic: String,
    val formattedText: String,
    val ayahTextUthmani: String,
    val isVerified: Boolean
)

/**
 * Clean typed domain record served from Room for structured Ayah I'rab and Ilm al-Maani.
 */
data class StructuredAyahIrabRecord(
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahTextUthmani: String,
    val analysis: AyahGrammarAnalysis,
    val formattedSummary: String,
    val isCuratedDarwish: Boolean
)

/**
 * Repository abstracting Room DAO operations for offline Quran ayahs,
 * structured Tafsirs, structured Ayah I'rab, prayer time settings, and user-saved Azkar favorites.
 */
class RattelRoomRepository(private val database: RattelRoomDatabase) {
    private val quranDao = database.offlineQuranAyahDao()
    private val prayerSettingsDao = database.prayerTimeSettingsDao()
    private val favoriteAzkarDao = database.favoriteAzkarDao()
    private val tafsirDao = database.quranTafsirDao()
    private val ayahIrabDao = database.ayahIrabDao()

    // ==================== Offline Quran Ayahs ====================

    fun observeSurahAyahs(surahNumber: Int): Flow<List<AyahData>> =
        quranDao.observeAyahsForSurah(surahNumber.coerceIn(1, 114)).map { rows ->
            rows.map { it.toDomain() }
        }

    fun observePageAyahs(pageNumber: Int): Flow<List<AyahData>> =
        quranDao.observeAyahsForPage(pageNumber.coerceIn(1, 604)).map { rows ->
            rows.map { it.toDomain() }
        }

    fun observeJuzAyahs(juzNumber: Int): Flow<List<AyahData>> =
        quranDao.observeAyahsForJuz(juzNumber.coerceIn(1, 30)).map { rows ->
            rows.map { it.toDomain() }
        }

    fun observeOfflineQuranAyahCount(): Flow<Int> =
        quranDao.observeAyahCount()

    fun searchOfflineQuran(normalizedQuery: String): Flow<List<AyahData>> =
        quranDao.searchAyahs(normalizedQuery.trim()).map { rows ->
            rows.map { it.toDomain() }
        }

    suspend fun getSurahAyahsOnce(surahNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        quranDao.getAyahsForSurah(surahNumber.coerceIn(1, 114)).map { it.toDomain() }
    }

    suspend fun getPageAyahsOnce(pageNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        quranDao.getAyahsForPage(pageNumber.coerceIn(1, 604)).map { it.toDomain() }
    }

    suspend fun getJuzAyahsOnce(juzNumber: Int): List<AyahData> = withContext(Dispatchers.IO) {
        quranDao.getAyahsForJuz(juzNumber.coerceIn(1, 30)).map { it.toDomain() }
    }

    suspend fun getAyahOnce(surahNumber: Int, ayahNumber: Int): AyahData? = withContext(Dispatchers.IO) {
        quranDao.getAyah(surahNumber.coerceIn(1, 114), ayahNumber.coerceAtLeast(1))?.toDomain()
    }

    suspend fun getAllQuranAyahsOnce(): List<AyahData> = withContext(Dispatchers.IO) {
        quranDao.getAllAyahsOrdered().map { it.toDomain() }
    }

    suspend fun searchOfflineQuranOnce(normalizedQuery: String): List<AyahData> = withContext(Dispatchers.IO) {
        val clean = normalizedQuery.trim()
        if (clean.isBlank()) return@withContext emptyList()
        quranDao.searchAyahsOnce(clean).map { it.toDomain() }
    }

    suspend fun syncQuranAyahs(
        ayahs: List<AyahData>,
        normalizer: (String) -> String
    ) = withContext(Dispatchers.IO) {
        if (ayahs.isEmpty()) return@withContext
        val entities = ayahs.map { a ->
            OfflineQuranAyahEntity(
                id = "${a.surahNumber}:${a.ayahNumber}",
                surahNumber = a.surahNumber,
                ayahNumber = a.ayahNumber,
                textArabic = a.textArabic,
                normalizedText = normalizer(a.textArabic),
                tafsirMuyassar = a.tafsirMuyassar,
                tafsirMukhtasar = a.tafsirMukhtasar,
                pageNumber = a.pageNumber,
                juzNumber = a.juzNumber
            )
        }
        database.withTransaction {
            entities.chunked(500).forEach { batch ->
                quranDao.upsertAll(batch)
            }
        }
    }

    suspend fun getCachedQuranAyahCount(): Int = withContext(Dispatchers.IO) {
        quranDao.countAyahs()
    }

    // ==================== Structured Quran Tafsirs API ====================

    fun observeStructuredTafsirsForAyah(
        surahNumber: Int,
        ayahNumber: Int
    ): Flow<List<StructuredTafsirRecord>> =
        tafsirDao.observeTafsirsForAyah(
            surahNumber.coerceIn(1, 114),
            ayahNumber.coerceAtLeast(1)
        ).map { rows -> rows.map { it.toStructuredDomain() } }

    fun observeStructuredTafsirsForSurah(
        surahNumber: Int,
        sourceId: String? = null
    ): Flow<List<StructuredTafsirRecord>> {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val flow = if (sourceId.isNullOrBlank()) {
            tafsirDao.observeAllTafsirsForSurah(safeSurah)
        } else {
            tafsirDao.observeTafsirsForSurahBySource(safeSurah, sourceId)
        }
        return flow.map { rows -> rows.map { it.toStructuredDomain() } }
    }

    fun searchStructuredTafsirs(normalizedQuery: String): Flow<List<StructuredTafsirRecord>> =
        tafsirDao.searchTafsirs(normalizedQuery.trim()).map { rows ->
            rows.map { it.toStructuredDomain() }
        }

    suspend fun getOrStoreStructuredTafsirsForAyah(
        ayah: AyahData,
        normalizer: (String) -> String
    ): List<StructuredTafsirRecord> = withContext(Dispatchers.IO) {
        val existing = tafsirDao.getTafsirsForAyah(ayah.surahNumber, ayah.ayahNumber)
        if (existing.isNotEmpty() && existing.all { it.formattedTafsirText.isNotBlank() }) {
            return@withContext existing.map { it.toStructuredDomain() }
        }
        val built = buildTafsirEntitiesForAyah(ayah, normalizer)
        if (built.isNotEmpty()) {
            tafsirDao.upsertAll(built)
        }
        built.map { it.toStructuredDomain() }
    }

    suspend fun syncStructuredTafsirsForSurah(
        ayahs: List<AyahData>,
        normalizer: (String) -> String
    ): Int = withContext(Dispatchers.IO) {
        if (ayahs.isEmpty()) return@withContext 0
        val surahNumber = ayahs.first().surahNumber
        val existingDistinctCount = tafsirDao.countDistinctAyahTafsirsForSurah(surahNumber)
        if (existingDistinctCount >= ayahs.size) {
            return@withContext 0
        }
        val entities = ArrayList<QuranTafsirEntryEntity>(ayahs.size * 2)
        for (ayah in ayahs) {
            entities.addAll(buildTafsirEntitiesForAyah(ayah, normalizer))
        }
        if (entities.isNotEmpty()) {
            tafsirDao.upsertAll(entities)
        }
        entities.size
    }

    suspend fun getTafsirEntryCount(): Int = tafsirDao.countTafsirs()

    // ==================== Structured Ayah I'rab API ====================

    fun observeAyahIrab(
        surahNumber: Int,
        ayahNumber: Int
    ): Flow<StructuredAyahIrabRecord?> =
        ayahIrabDao.observeIrabForAyah(
            surahNumber.coerceIn(1, 114),
            ayahNumber.coerceAtLeast(1)
        ).map { entity -> entity?.toStructuredDomain() }

    fun observeSurahIrab(surahNumber: Int): Flow<List<StructuredAyahIrabRecord>> =
        ayahIrabDao.observeIrabForSurah(surahNumber.coerceIn(1, 114)).map { rows ->
            rows.map { it.toStructuredDomain() }
        }

    suspend fun getOrComputeAndStoreAyahIrab(ayah: AyahData): StructuredAyahIrabRecord =
        withContext(Dispatchers.IO) {
            val cached = ayahIrabDao.getIrabForAyah(ayah.surahNumber, ayah.ayahNumber)
            if (cached != null && cached.ayahTextUthmani == ayah.textArabic && cached.wordsJson.isNotBlank()) {
                return@withContext cached.toStructuredDomain()
            }
            val entity = buildIrabEntityForAyah(ayah)
            ayahIrabDao.upsert(entity)
            entity.toStructuredDomain()
        }

    suspend fun syncStructuredIrabForSurah(ayahs: List<AyahData>): Int =
        withContext(Dispatchers.IO) {
            if (ayahs.isEmpty()) return@withContext 0
            val surahNumber = ayahs.first().surahNumber
            val existingCount = ayahIrabDao.countIrabForSurah(surahNumber)
            if (existingCount >= ayahs.size) {
                return@withContext 0
            }
            val entities = ayahs.map { buildIrabEntityForAyah(it) }
            ayahIrabDao.upsertAll(entities)
            entities.size
        }

    suspend fun getIrabEntryCount(): Int = ayahIrabDao.countIrabEntries()

    // ==================== Prayer Time Settings & Favorite Azkar ====================

    fun observePrayerSettings(): Flow<PrayerTimeSettingsEntity?> =
        prayerSettingsDao.observeSettings()

    suspend fun getOrSeedPrayerSettings(fallbackStore: LocalOfflineStore): PrayerTimeSettingsEntity {
        prayerSettingsDao.getSettings()?.let { return it }
        val legacy = fallbackStore.loadSavedLocationSettings()
        val seeded = PrayerTimeSettingsEntity(
            id = PrayerTimeSettingsEntity.DEFAULT_ROW_ID,
            latitude = legacy.latitude,
            longitude = legacy.longitude,
            locationLabel = legacy.label,
            timeZoneId = legacy.timeZoneId,
            hasExplicitSelection = legacy.hasExplicitSelection,
            calculationMethodId = legacy.calculationMethodId,
            asrMadhhabId = legacy.asrMadhhabId,
            gpsAccuracyMeters = null,
            autoGpsEnabled = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        prayerSettingsDao.upsertSettings(seeded)
        return seeded
    }

    suspend fun savePrayerSettings(settings: PrayerTimeSettingsEntity) {
        val safe = settings.copy(
            id = PrayerTimeSettingsEntity.DEFAULT_ROW_ID,
            latitude = if (settings.latitude.isFinite()) settings.latitude.coerceIn(-89.9, 89.9) else 30.0444,
            longitude = if (settings.longitude.isFinite()) settings.longitude.coerceIn(-180.0, 180.0) else 31.2357,
            locationLabel = settings.locationLabel.trim().ifBlank { "القاهرة (الموقع الافتراضي)" },
            updatedAtMillis = System.currentTimeMillis()
        )
        prayerSettingsDao.upsertSettings(safe)
    }

    fun observeFavoriteAzkar(): Flow<List<FavoriteAzkarEntity>> =
        favoriteAzkarDao.observeAllFavorites()

    fun observeFavoriteAzkarIds(): Flow<Set<String>> =
        favoriteAzkarDao.observeFavoriteIds().map { it.toSet() }

    suspend fun toggleFavoriteDhikr(
        categoryId: String,
        categoryTitleArabic: String,
        dhikr: DhikrItem
    ): Boolean {
        return if (favoriteAzkarDao.isFavorite(dhikr.id)) {
            favoriteAzkarDao.deleteFavoriteById(dhikr.id)
            false
        } else {
            favoriteAzkarDao.upsertFavorite(
                FavoriteAzkarEntity(
                    dhikrId = dhikr.id,
                    categoryId = categoryId,
                    categoryTitleArabic = categoryTitleArabic,
                    text = dhikr.text,
                    reference = dhikr.reference,
                    targetCount = dhikr.targetCount,
                    savedAtMillis = System.currentTimeMillis()
                )
            )
            true
        }
    }

    // ==================== Mappers & Builders ====================

    private fun buildTafsirEntitiesForAyah(
        ayah: AyahData,
        normalizer: (String) -> String
    ): List<QuranTafsirEntryEntity> {
        val now = System.currentTimeMillis()
        val list = ArrayList<QuranTafsirEntryEntity>(2)
        val formattedMukhtasar = TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMukhtasar)
        if (formattedMukhtasar.isNotBlank()) {
            list += QuranTafsirEntryEntity(
                id = "${ayah.surahNumber}:${ayah.ayahNumber}:${TafsirAndIrabFormatter.SOURCE_MUKHTASAR}",
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                sourceId = TafsirAndIrabFormatter.SOURCE_MUKHTASAR,
                sourceTitleArabic = TafsirAndIrabFormatter.TITLE_MUKHTASAR,
                ayahTextUthmani = ayah.textArabic,
                formattedTafsirText = formattedMukhtasar,
                normalizedSearchText = normalizer("${ayah.textArabic} $formattedMukhtasar"),
                isVerified = true,
                updatedAtMillis = now
            )
        }
        val formattedMuyassar = TafsirAndIrabFormatter.formatTafsirText(ayah.tafsirMuyassar)
        if (formattedMuyassar.isNotBlank()) {
            list += QuranTafsirEntryEntity(
                id = "${ayah.surahNumber}:${ayah.ayahNumber}:${TafsirAndIrabFormatter.SOURCE_MUYASSAR}",
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                sourceId = TafsirAndIrabFormatter.SOURCE_MUYASSAR,
                sourceTitleArabic = TafsirAndIrabFormatter.TITLE_MUYASSAR,
                ayahTextUthmani = ayah.textArabic,
                formattedTafsirText = formattedMuyassar,
                normalizedSearchText = normalizer("${ayah.textArabic} $formattedMuyassar"),
                isVerified = true,
                updatedAtMillis = now
            )
        }
        return list
    }

    private fun buildIrabEntityForAyah(ayah: AyahData): AyahIrabEntryEntity {
        val analysis = QuranGrammarAnalyzer.analyzeAyah(
            ayahText = ayah.textArabic,
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber
        )
        val summary = TafsirAndIrabFormatter.formatAyahIrabSummary(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            analysis = analysis
        )
        return AyahIrabEntryEntity(
            id = "${ayah.surahNumber}:${ayah.ayahNumber}",
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            ayahTextUthmani = ayah.textArabic,
            wordsJson = TafsirAndIrabFormatter.encodeWordsJson(analysis.words),
            sentenceClausesJson = TafsirAndIrabFormatter.encodeClausesJson(analysis.sentenceClauses),
            ilmAlMaaniJson = TafsirAndIrabFormatter.encodeStringListJson(analysis.ilmAlMaani),
            rhetoricalNote = analysis.rhetoricalNote.orEmpty(),
            formattedIrabSummary = summary,
            sourceReference = analysis.sourceReference,
            wordCount = analysis.words.size,
            isCuratedDarwish = analysis.sourceReference == "على منهج كتاب «إعراب القرآن وبيانه»",
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun OfflineQuranAyahEntity.toDomain(): AyahData = AyahData(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        textArabic = textArabic,
        tafsirMuyassar = tafsirMuyassar,
        pageNumber = pageNumber,
        juzNumber = juzNumber,
        tafsirMukhtasar = tafsirMukhtasar
    )

    private fun QuranTafsirEntryEntity.toStructuredDomain(): StructuredTafsirRecord =
        StructuredTafsirRecord(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            sourceId = sourceId,
            sourceTitleArabic = sourceTitleArabic,
            formattedText = formattedTafsirText,
            ayahTextUthmani = ayahTextUthmani,
            isVerified = isVerified
        )

    private fun AyahIrabEntryEntity.toStructuredDomain(): StructuredAyahIrabRecord {
        val analysis = AyahGrammarAnalysis(
            rawText = ayahTextUthmani,
            words = TafsirAndIrabFormatter.decodeWordsJson(wordsJson),
            sentenceClauses = TafsirAndIrabFormatter.decodeClausesJson(sentenceClausesJson),
            ilmAlMaani = TafsirAndIrabFormatter.decodeStringListJson(ilmAlMaaniJson),
            rhetoricalNote = rhetoricalNote.ifBlank { null },
            sourceReference = sourceReference
        )
        return StructuredAyahIrabRecord(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            ayahTextUthmani = ayahTextUthmani,
            analysis = analysis,
            formattedSummary = formattedIrabSummary,
            isCuratedDarwish = isCuratedDarwish
        )
    }
}
