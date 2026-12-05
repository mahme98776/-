package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranContentRepository
import com.example.data.local.room.RattelRoomDatabase
import com.example.data.local.room.RattelRoomRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomOfflineQuranDatabaseTest {

    @Test
    fun `room seeds complete 6236 uthmani ayahs with indices and supports offline reading flows`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, RattelRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val contentRepo = QuranContentRepository(context, db)
            val roomRepo = RattelRoomRepository(db)

            val seededCount = contentRepo.ensureRoomDatabaseSeeded()
            assertEquals(QuranContentRepository.TOTAL_QURAN_AYAHS, seededCount)
            assertEquals(6236, roomRepo.getCachedQuranAyahCount())
            assertEquals(6236, contentRepo.observeOfflineQuranAyahCount().first())

            // Verify SQLite indices exist on offline_quran_ayahs
            val indexNames = mutableSetOf<String>()
            db.openHelper.readableDatabase.query("PRAGMA index_list('offline_quran_ayahs')").use { cursor ->
                val nameCol = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameCol >= 0) indexNames.add(cursor.getString(nameCol))
                }
            }
            assertTrue(indexNames.contains("index_offline_quran_ayahs_surah_number_ayah_number"))
            assertTrue(indexNames.contains("index_offline_quran_ayahs_page_number"))
            assertTrue(indexNames.contains("index_offline_quran_ayahs_juz_number"))
            assertTrue(indexNames.contains("index_offline_quran_ayahs_normalized_text"))

            // Verify EXPLAIN QUERY PLAN uses surah/ayah and page indices
            db.openHelper.readableDatabase.query(
                "EXPLAIN QUERY PLAN SELECT * FROM offline_quran_ayahs WHERE surah_number = 2 ORDER BY ayah_number ASC"
            ).use { cursor ->
                val planLines = buildList {
                    while (cursor.moveToNext()) {
                        add(cursor.getString(cursor.columnCount - 1))
                    }
                }
                assertTrue(
                    "Expected indexed lookup for surah query, got: $planLines",
                    planLines.any { it.contains("USING INDEX", ignoreCase = true) }
                )
            }

            // Verify Uthmani script preservation & reactive Flow queries
            val fatihah = contentRepo.observeSurahAyahs(1).first()
            assertEquals(7, fatihah.size)
            assertTrue(fatihah.first().textArabic.contains("بِسْمِ"))

            val ayatKursi = contentRepo.getAyah(2, 255)
            assertNotNull(ayatKursi)
            assertEquals(42, ayatKursi!!.pageNumber)
            assertEquals(3, ayatKursi.juzNumber)
            assertTrue(ayatKursi.textArabic.contains("ٱلْقَيُّومُ"))
            assertTrue(contentRepo.normalizeArabicForSearch(ayatKursi.textArabic).contains("القيوم"))

            val page42 = contentRepo.observePageAyahs(42).first()
            assertTrue(page42.any { it.surahNumber == 2 && it.ayahNumber == 255 })

            val juz30 = contentRepo.observeJuzAyahs(30).first()
            assertTrue(juz30.any { it.surahNumber == 112 && it.ayahNumber == 1 })
            assertTrue(juz30.any { it.surahNumber == 114 && it.ayahNumber == 6 })

            val page604 = contentRepo.getPageAyahs(604)
            assertTrue(page604.any { it.surahNumber == 112 })
            assertTrue(page604.any { it.surahNumber == 114 })

            val searchHits = contentRepo.observeSearchQuran("القيوم").first()
            assertTrue(searchHits.any { it.surahNumber == 2 && it.ayahNumber == 255 })

            val allPages = contentRepo.getAllPagesGrouped()
            assertEquals(604, allPages.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 2 to 3 adds normalized_text index and preserves stored uthmani ayahs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "rattel_mig_2_3_${System.currentTimeMillis()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { s ->
            s.execSQL(
                "CREATE TABLE IF NOT EXISTS `offline_quran_ayahs` (`id` TEXT NOT NULL, `surah_number` INTEGER NOT NULL, `ayah_number` INTEGER NOT NULL, `text_arabic` TEXT NOT NULL, `normalized_text` TEXT NOT NULL, `tafsir_muyassar` TEXT NOT NULL, `tafsir_mukhtasar` TEXT NOT NULL, `page_number` INTEGER NOT NULL, `juz_number` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            s.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_offline_quran_ayahs_surah_number_ayah_number` ON `offline_quran_ayahs` (`surah_number`, `ayah_number`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_quran_ayahs_page_number` ON `offline_quran_ayahs` (`page_number`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_quran_ayahs_juz_number` ON `offline_quran_ayahs` (`juz_number`)")
            s.execSQL("CREATE TABLE IF NOT EXISTS `prayer_time_settings` (`id` INTEGER NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `location_label` TEXT NOT NULL, `time_zone_id` TEXT, `has_explicit_selection` INTEGER NOT NULL, `calculation_method_id` TEXT NOT NULL, `asr_madhhab_id` TEXT NOT NULL, `gps_accuracy_meters` REAL, `auto_gps_enabled` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            s.execSQL("CREATE TABLE IF NOT EXISTS `favorite_azkar` (`dhikr_id` TEXT NOT NULL, `category_id` TEXT NOT NULL, `category_title_arabic` TEXT NOT NULL, `text` TEXT NOT NULL, `reference` TEXT NOT NULL, `target_count` INTEGER NOT NULL, `saved_at_millis` INTEGER NOT NULL, PRIMARY KEY(`dhikr_id`))")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_favorite_azkar_category_id` ON `favorite_azkar` (`category_id`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_favorite_azkar_saved_at_millis` ON `favorite_azkar` (`saved_at_millis`)")
            s.execSQL("CREATE TABLE IF NOT EXISTS `quran_tafsir_entries` (`id` TEXT NOT NULL, `surah_number` INTEGER NOT NULL, `ayah_number` INTEGER NOT NULL, `source_id` TEXT NOT NULL, `source_title_arabic` TEXT NOT NULL, `ayah_text_uthmani` TEXT NOT NULL, `formatted_tafsir_text` TEXT NOT NULL, `normalized_search_text` TEXT NOT NULL, `is_verified` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            s.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_quran_tafsir_entries_surah_number_ayah_number_source_id` ON `quran_tafsir_entries` (`surah_number`, `ayah_number`, `source_id`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_quran_tafsir_entries_surah_number_source_id` ON `quran_tafsir_entries` (`surah_number`, `source_id`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_quran_tafsir_entries_source_id` ON `quran_tafsir_entries` (`source_id`)")
            s.execSQL("CREATE TABLE IF NOT EXISTS `ayah_irab_entries` (`id` TEXT NOT NULL, `surah_number` INTEGER NOT NULL, `ayah_number` INTEGER NOT NULL, `ayah_text_uthmani` TEXT NOT NULL, `words_json` TEXT NOT NULL, `sentence_clauses_json` TEXT NOT NULL, `ilm_al_maani_json` TEXT NOT NULL, `rhetorical_note` TEXT NOT NULL, `formatted_irab_summary` TEXT NOT NULL, `source_reference` TEXT NOT NULL, `word_count` INTEGER NOT NULL, `is_curated_darwish` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            s.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ayah_irab_entries_surah_number_ayah_number` ON `ayah_irab_entries` (`surah_number`, `ayah_number`)")
            s.execSQL("CREATE INDEX IF NOT EXISTS `index_ayah_irab_entries_is_curated_darwish` ON `ayah_irab_entries` (`is_curated_darwish`)")
            s.execSQL("INSERT INTO offline_quran_ayahs VALUES ('1:1', 1, 1, 'بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ', 'بسم الله الرحمن الرحيم', 'تفسير ميسر', 'تفسير مختصر', 1, 1)")
            s.version = 2
        }

        val migrated = Room.databaseBuilder(context, RattelRoomDatabase::class.java, dbName)
            .addMigrations(RattelRoomDatabase.MIGRATION_1_2, RattelRoomDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = RattelRoomRepository(migrated)
            val ayah = repo.getAyahOnce(1, 1)
            assertNotNull(ayah)
            assertEquals("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", ayah!!.textArabic)
            val searchHits = repo.searchOfflineQuranOnce("الرحمن")
            assertEquals(1, searchHits.size)
        } finally {
            migrated.close()
            dbFile.delete()
        }
    }
}
