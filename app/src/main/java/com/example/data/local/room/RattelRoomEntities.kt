package com.example.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing offline Uthmani Quran ayahs, searchable normalized text,
 * both tafsirs, and Madinah Mushaf page/juz metadata.
 */
@Entity(
    tableName = "offline_quran_ayahs",
    indices = [
        Index(value = ["surah_number", "ayah_number"], unique = true),
        Index(value = ["page_number"]),
        Index(value = ["juz_number"]),
        Index(value = ["normalized_text"])
    ]
)
data class OfflineQuranAyahEntity(
    @PrimaryKey
    val id: String, // e.g. "2:255"
    @ColumnInfo(name = "surah_number")
    val surahNumber: Int,
    @ColumnInfo(name = "ayah_number")
    val ayahNumber: Int,
    @ColumnInfo(name = "text_arabic")
    val textArabic: String,
    @ColumnInfo(name = "normalized_text")
    val normalizedText: String,
    @ColumnInfo(name = "tafsir_muyassar")
    val tafsirMuyassar: String,
    @ColumnInfo(name = "tafsir_mukhtasar")
    val tafsirMukhtasar: String,
    @ColumnInfo(name = "page_number")
    val pageNumber: Int,
    @ColumnInfo(name = "juz_number")
    val juzNumber: Int
)

/**
 * Room entity storing prayer time calculation settings, GPS/city coordinates,
 * calculation authority, and Asr madhhab preferences.
 */
@Entity(tableName = "prayer_time_settings")
data class PrayerTimeSettingsEntity(
    @PrimaryKey
    val id: Int = DEFAULT_ROW_ID,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(name = "location_label")
    val locationLabel: String,
    @ColumnInfo(name = "time_zone_id")
    val timeZoneId: String?,
    @ColumnInfo(name = "has_explicit_selection")
    val hasExplicitSelection: Boolean,
    @ColumnInfo(name = "calculation_method_id")
    val calculationMethodId: String,
    @ColumnInfo(name = "asr_madhhab_id")
    val asrMadhhabId: String,
    @ColumnInfo(name = "gps_accuracy_meters")
    val gpsAccuracyMeters: Float? = null,
    @ColumnInfo(name = "auto_gps_enabled")
    val autoGpsEnabled: Boolean = true,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_ROW_ID = 1
    }
}

/**
 * Room entity storing user-saved favorite Azkar & Duas for quick offline access.
 */
@Entity(
    tableName = "favorite_azkar",
    indices = [
        Index(value = ["category_id"]),
        Index(value = ["saved_at_millis"])
    ]
)
data class FavoriteAzkarEntity(
    @PrimaryKey
    @ColumnInfo(name = "dhikr_id")
    val dhikrId: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
    @ColumnInfo(name = "category_title_arabic")
    val categoryTitleArabic: String,
    val text: String,
    val reference: String,
    @ColumnInfo(name = "target_count")
    val targetCount: Int,
    @ColumnInfo(name = "saved_at_millis")
    val savedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Room entity storing verified, formatted Quran Tafsirs normalized by surah, ayah, and Tafsir source.
 */
@Entity(
    tableName = "quran_tafsir_entries",
    indices = [
        Index(value = ["surah_number", "ayah_number", "source_id"], unique = true),
        Index(value = ["surah_number", "source_id"]),
        Index(value = ["source_id"])
    ]
)
data class QuranTafsirEntryEntity(
    @PrimaryKey
    val id: String, // e.g. "2:255:mukhtasar"
    @ColumnInfo(name = "surah_number")
    val surahNumber: Int,
    @ColumnInfo(name = "ayah_number")
    val ayahNumber: Int,
    @ColumnInfo(name = "source_id")
    val sourceId: String,
    @ColumnInfo(name = "source_title_arabic")
    val sourceTitleArabic: String,
    @ColumnInfo(name = "ayah_text_uthmani")
    val ayahTextUthmani: String,
    @ColumnInfo(name = "formatted_tafsir_text")
    val formattedTafsirText: String,
    @ColumnInfo(name = "normalized_search_text")
    val normalizedSearchText: String,
    @ColumnInfo(name = "is_verified")
    val isVerified: Boolean = true,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Room entity storing structured, formatted Ayah I'rab (word-by-word parsing, sentence clauses,
 * Ilm al-Maani, and rhetorical synthesis) for reliable offline study.
 */
@Entity(
    tableName = "ayah_irab_entries",
    indices = [
        Index(value = ["surah_number", "ayah_number"], unique = true),
        Index(value = ["is_curated_darwish"])
    ]
)
data class AyahIrabEntryEntity(
    @PrimaryKey
    val id: String, // e.g. "2:255"
    @ColumnInfo(name = "surah_number")
    val surahNumber: Int,
    @ColumnInfo(name = "ayah_number")
    val ayahNumber: Int,
    @ColumnInfo(name = "ayah_text_uthmani")
    val ayahTextUthmani: String,
    @ColumnInfo(name = "words_json")
    val wordsJson: String,
    @ColumnInfo(name = "sentence_clauses_json")
    val sentenceClausesJson: String,
    @ColumnInfo(name = "ilm_al_maani_json")
    val ilmAlMaaniJson: String,
    @ColumnInfo(name = "rhetorical_note")
    val rhetoricalNote: String,
    @ColumnInfo(name = "formatted_irab_summary")
    val formattedIrabSummary: String,
    @ColumnInfo(name = "source_reference")
    val sourceReference: String,
    @ColumnInfo(name = "word_count")
    val wordCount: Int,
    @ColumnInfo(name = "is_curated_darwish")
    val isCuratedDarwish: Boolean,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis()
)

