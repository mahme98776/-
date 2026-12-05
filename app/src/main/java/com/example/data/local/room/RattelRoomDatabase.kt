package com.example.data.local.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        OfflineQuranAyahEntity::class,
        PrayerTimeSettingsEntity::class,
        FavoriteAzkarEntity::class,
        QuranTafsirEntryEntity::class,
        AyahIrabEntryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class RattelRoomDatabase : RoomDatabase() {
    abstract fun offlineQuranAyahDao(): OfflineQuranAyahDao
    abstract fun prayerTimeSettingsDao(): PrayerTimeSettingsDao
    abstract fun favoriteAzkarDao(): FavoriteAzkarDao
    abstract fun quranTafsirDao(): QuranTafsirDao
    abstract fun ayahIrabDao(): AyahIrabDao

    companion object {
        private const val DB_NAME = "rattel_room.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_tafsir_entries` (
                        `id` TEXT NOT NULL,
                        `surah_number` INTEGER NOT NULL,
                        `ayah_number` INTEGER NOT NULL,
                        `source_id` TEXT NOT NULL,
                        `source_title_arabic` TEXT NOT NULL,
                        `ayah_text_uthmani` TEXT NOT NULL,
                        `formatted_tafsir_text` TEXT NOT NULL,
                        `normalized_search_text` TEXT NOT NULL,
                        `is_verified` INTEGER NOT NULL,
                        `updated_at_millis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_quran_tafsir_entries_surah_number_ayah_number_source_id` ON `quran_tafsir_entries` (`surah_number`, `ayah_number`, `source_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_quran_tafsir_entries_surah_number_source_id` ON `quran_tafsir_entries` (`surah_number`, `source_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_quran_tafsir_entries_source_id` ON `quran_tafsir_entries` (`source_id`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ayah_irab_entries` (
                        `id` TEXT NOT NULL,
                        `surah_number` INTEGER NOT NULL,
                        `ayah_number` INTEGER NOT NULL,
                        `ayah_text_uthmani` TEXT NOT NULL,
                        `words_json` TEXT NOT NULL,
                        `sentence_clauses_json` TEXT NOT NULL,
                        `ilm_al_maani_json` TEXT NOT NULL,
                        `rhetorical_note` TEXT NOT NULL,
                        `formatted_irab_summary` TEXT NOT NULL,
                        `source_reference` TEXT NOT NULL,
                        `word_count` INTEGER NOT NULL,
                        `is_curated_darwish` INTEGER NOT NULL,
                        `updated_at_millis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ayah_irab_entries_surah_number_ayah_number` ON `ayah_irab_entries` (`surah_number`, `ayah_number`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ayah_irab_entries_is_curated_darwish` ON `ayah_irab_entries` (`is_curated_darwish`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_offline_quran_ayahs_normalized_text` ON `offline_quran_ayahs` (`normalized_text`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: RattelRoomDatabase? = null

        @Volatile
        private var INSTANCE_PATH: String? = null

        fun getInstance(context: Context): RattelRoomDatabase {
            val appContext = context.applicationContext
            val targetPath = appContext.getDatabasePath(DB_NAME).absolutePath
            val existing = INSTANCE
            if (existing != null && existing.isOpen && INSTANCE_PATH == targetPath) {
                return existing
            }
            return synchronized(this) {
                val rechecked = INSTANCE
                if (rechecked != null && rechecked.isOpen && INSTANCE_PATH == targetPath) {
                    return@synchronized rechecked
                }
                if (rechecked != null && rechecked.isOpen && INSTANCE_PATH != targetPath) {
                    runCatching { rechecked.close() }
                }
                Room.databaseBuilder(
                    appContext,
                    RattelRoomDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also {
                        INSTANCE = it
                        INSTANCE_PATH = targetPath
                    }
            }
        }
    }
}
