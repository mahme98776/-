package com.example.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineQuranAyahDao {
    @Query("SELECT * FROM offline_quran_ayahs WHERE surah_number = :surahNumber ORDER BY ayah_number ASC")
    fun observeAyahsForSurah(surahNumber: Int): Flow<List<OfflineQuranAyahEntity>>

    @Query("SELECT * FROM offline_quran_ayahs WHERE page_number = :pageNumber ORDER BY surah_number ASC, ayah_number ASC")
    fun observeAyahsForPage(pageNumber: Int): Flow<List<OfflineQuranAyahEntity>>

    @Query("SELECT * FROM offline_quran_ayahs WHERE juz_number = :juzNumber ORDER BY surah_number ASC, ayah_number ASC")
    fun observeAyahsForJuz(juzNumber: Int): Flow<List<OfflineQuranAyahEntity>>

    @Query("SELECT COUNT(*) FROM offline_quran_ayahs")
    fun observeAyahCount(): Flow<Int>

    @Query("SELECT * FROM offline_quran_ayahs WHERE surah_number = :surahNumber ORDER BY ayah_number ASC")
    suspend fun getAyahsForSurah(surahNumber: Int): List<OfflineQuranAyahEntity>

    @Query("SELECT * FROM offline_quran_ayahs WHERE page_number = :pageNumber ORDER BY surah_number ASC, ayah_number ASC")
    suspend fun getAyahsForPage(pageNumber: Int): List<OfflineQuranAyahEntity>

    @Query("SELECT * FROM offline_quran_ayahs WHERE juz_number = :juzNumber ORDER BY surah_number ASC, ayah_number ASC")
    suspend fun getAyahsForJuz(juzNumber: Int): List<OfflineQuranAyahEntity>

    @Query("SELECT * FROM offline_quran_ayahs WHERE surah_number = :surahNumber AND ayah_number = :ayahNumber LIMIT 1")
    suspend fun getAyah(surahNumber: Int, ayahNumber: Int): OfflineQuranAyahEntity?

    @Query("SELECT * FROM offline_quran_ayahs ORDER BY surah_number ASC, ayah_number ASC")
    suspend fun getAllAyahsOrdered(): List<OfflineQuranAyahEntity>

    @Query("SELECT COUNT(*) FROM offline_quran_ayahs WHERE surah_number = :surahNumber")
    suspend fun countAyahsForSurah(surahNumber: Int): Int

    @Query(
        "SELECT * FROM offline_quran_ayahs " +
            "WHERE normalized_text LIKE '%' || :normalizedQuery || '%' " +
            "ORDER BY surah_number ASC, ayah_number ASC LIMIT 40"
    )
    fun searchAyahs(normalizedQuery: String): Flow<List<OfflineQuranAyahEntity>>

    @Query(
        "SELECT * FROM offline_quran_ayahs " +
            "WHERE normalized_text LIKE '%' || :normalizedQuery || '%' " +
            "ORDER BY surah_number ASC, ayah_number ASC LIMIT 40"
    )
    suspend fun searchAyahsOnce(normalizedQuery: String): List<OfflineQuranAyahEntity>

    @Query("SELECT COUNT(*) FROM offline_quran_ayahs")
    suspend fun countAyahs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(ayahs: List<OfflineQuranAyahEntity>)
}

@Dao
interface PrayerTimeSettingsDao {
    @Query("SELECT * FROM prayer_time_settings WHERE id = :rowId LIMIT 1")
    fun observeSettings(rowId: Int = PrayerTimeSettingsEntity.DEFAULT_ROW_ID): Flow<PrayerTimeSettingsEntity?>

    @Query("SELECT * FROM prayer_time_settings WHERE id = :rowId LIMIT 1")
    suspend fun getSettings(rowId: Int = PrayerTimeSettingsEntity.DEFAULT_ROW_ID): PrayerTimeSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: PrayerTimeSettingsEntity)
}

@Dao
interface FavoriteAzkarDao {
    @Query("SELECT * FROM favorite_azkar ORDER BY saved_at_millis DESC")
    fun observeAllFavorites(): Flow<List<FavoriteAzkarEntity>>

    @Query("SELECT dhikr_id FROM favorite_azkar")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_azkar WHERE dhikr_id = :dhikrId)")
    suspend fun isFavorite(dhikrId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(item: FavoriteAzkarEntity)

    @Query("DELETE FROM favorite_azkar WHERE dhikr_id = :dhikrId")
    suspend fun deleteFavoriteById(dhikrId: String)
}

@Dao
interface QuranTafsirDao {
    @Query(
        "SELECT * FROM quran_tafsir_entries " +
            "WHERE surah_number = :surahNumber AND ayah_number = :ayahNumber " +
            "ORDER BY CASE source_id WHEN 'mukhtasar' THEN 0 ELSE 1 END ASC"
    )
    fun observeTafsirsForAyah(surahNumber: Int, ayahNumber: Int): Flow<List<QuranTafsirEntryEntity>>

    @Query(
        "SELECT * FROM quran_tafsir_entries " +
            "WHERE surah_number = :surahNumber AND source_id = :sourceId " +
            "ORDER BY ayah_number ASC"
    )
    fun observeTafsirsForSurahBySource(surahNumber: Int, sourceId: String): Flow<List<QuranTafsirEntryEntity>>

    @Query(
        "SELECT * FROM quran_tafsir_entries " +
            "WHERE surah_number = :surahNumber " +
            "ORDER BY ayah_number ASC, CASE source_id WHEN 'mukhtasar' THEN 0 ELSE 1 END ASC"
    )
    fun observeAllTafsirsForSurah(surahNumber: Int): Flow<List<QuranTafsirEntryEntity>>

    @Query(
        "SELECT * FROM quran_tafsir_entries " +
            "WHERE normalized_search_text LIKE '%' || :normalizedQuery || '%' " +
            "ORDER BY surah_number ASC, ayah_number ASC LIMIT 50"
    )
    fun searchTafsirs(normalizedQuery: String): Flow<List<QuranTafsirEntryEntity>>

    @Query(
        "SELECT * FROM quran_tafsir_entries " +
            "WHERE surah_number = :surahNumber AND ayah_number = :ayahNumber " +
            "ORDER BY CASE source_id WHEN 'mukhtasar' THEN 0 ELSE 1 END ASC"
    )
    suspend fun getTafsirsForAyah(surahNumber: Int, ayahNumber: Int): List<QuranTafsirEntryEntity>

    @Query("SELECT COUNT(*) FROM quran_tafsir_entries")
    suspend fun countTafsirs(): Int

    @Query("SELECT COUNT(DISTINCT ayah_number) FROM quran_tafsir_entries WHERE surah_number = :surahNumber")
    suspend fun countDistinctAyahTafsirsForSurah(surahNumber: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<QuranTafsirEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: QuranTafsirEntryEntity)
}

@Dao
interface AyahIrabDao {
    @Query("SELECT * FROM ayah_irab_entries WHERE surah_number = :surahNumber AND ayah_number = :ayahNumber LIMIT 1")
    fun observeIrabForAyah(surahNumber: Int, ayahNumber: Int): Flow<AyahIrabEntryEntity?>

    @Query("SELECT * FROM ayah_irab_entries WHERE surah_number = :surahNumber ORDER BY ayah_number ASC")
    fun observeIrabForSurah(surahNumber: Int): Flow<List<AyahIrabEntryEntity>>

    @Query("SELECT * FROM ayah_irab_entries WHERE surah_number = :surahNumber AND ayah_number = :ayahNumber LIMIT 1")
    suspend fun getIrabForAyah(surahNumber: Int, ayahNumber: Int): AyahIrabEntryEntity?

    @Query("SELECT * FROM ayah_irab_entries WHERE surah_number = :surahNumber ORDER BY ayah_number ASC")
    suspend fun getIrabForSurah(surahNumber: Int): List<AyahIrabEntryEntity>

    @Query("SELECT COUNT(*) FROM ayah_irab_entries")
    suspend fun countIrabEntries(): Int

    @Query("SELECT COUNT(*) FROM ayah_irab_entries WHERE surah_number = :surahNumber")
    suspend fun countIrabForSurah(surahNumber: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AyahIrabEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AyahIrabEntryEntity)
}

