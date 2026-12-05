package com.example.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.core.ProgressDateHelper
import com.example.data.model.AyahBookmark
import com.example.data.model.JournalEntry
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Pure local SharedPreferences store so the entire Quran app works 100% offline ALWAYS,
 * even on first launch without an internet connection or before signing in for cloud sync.
 * Zero unauthenticated Firestore calls are ever made.
 */
class LocalOfflineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE)

    fun isOfflineModeActive(): Boolean = prefs.getBoolean("offline_mode_active", true)

    fun setOfflineModeActive(active: Boolean) {
        prefs.edit { putBoolean("offline_mode_active", active) }
    }

    fun loadTafsirModeId(): String = prefs.getString("tafsir_display_mode", "mukhtasar") ?: "mukhtasar"

    fun saveTafsirModeId(modeId: String) {
        prefs.edit { putString("tafsir_display_mode", modeId) }
    }

    fun loadProfile(): UserSettingsProfile {
        val normalizedTheme = ProgressDateHelper.sanitizeThemeId(prefs.getString("themeId", "light"))
        val safeFont = ProgressDateHelper.sanitizeFontFamilyId(prefs.getString("fontFamilyId", "amiri_quran"))
        val safeName = ProgressDateHelper.sanitizeDisplayName(prefs.getString("displayName", "القارئ"))
        val safePin = ProgressDateHelper.sanitizeKidsPin(prefs.getString("kidsPin", "1234"))
        return UserSettingsProfile(
            id = "offline_local",
            userId = "offline_local",
            displayName = safeName,
            themeId = normalizedTheme,
            customBgHex = ProgressDateHelper.sanitizeHexColor(prefs.getString("customBgHex", "")),
            customTextHex = ProgressDateHelper.sanitizeHexColor(prefs.getString("customTextHex", "")),
            fontFamilyId = safeFont,
            quranFontSizeSp = prefs.getLong("quranFontSizeSp", 28L).coerceIn(20L, 48L),
            uiFontSizeSp = prefs.getLong("uiFontSizeSp", 20L).coerceIn(16L, 28L),
            lineSpacingLevel = prefs.getLong("lineSpacingLevel", 2L).coerceIn(1L, 3L),
            tajweedColorsEnabled = prefs.getBoolean("tajweedColorsEnabled", false),
            mushafMirrorMode = false,
            dailyWirdPages = prefs.getLong("dailyWirdPages", 4L).coerceIn(1L, 60L),
            khatmaPlanDays = prefs.getLong("khatmaPlanDays", 30L).coerceIn(7L, 365L),
            onboardingCompleted = prefs.getBoolean("onboardingCompleted", true),
            kidsPin = safePin,
            ramadanModeAuto = prefs.getBoolean("ramadanModeAuto", true),
            smartNightMode = prefs.getBoolean("smartNightMode", false),
            notificationsEnabled = prefs.getBoolean("notificationsEnabled", true)
        )
    }

    fun updateProfile(updates: Map<String, Any>): UserSettingsProfile {
        prefs.edit {
            updates.forEach { (k, v) ->
                when (k) {
                    "displayName" -> putString(k, ProgressDateHelper.sanitizeDisplayName(v as? String))
                    "themeId" -> putString(k, ProgressDateHelper.sanitizeThemeId(v as? String))
                    "customBgHex" -> putString(k, ProgressDateHelper.sanitizeHexColor(v as? String))
                    "customTextHex" -> putString(k, ProgressDateHelper.sanitizeHexColor(v as? String))
                    "fontFamilyId" -> putString(k, ProgressDateHelper.sanitizeFontFamilyId(v as? String))
                    "kidsPin" -> putString(k, ProgressDateHelper.sanitizeKidsPin(v as? String))
                    "quranFontSizeSp" -> (v as? Number)?.toLong()?.coerceIn(20L, 48L)?.let { putLong(k, it) }
                    "uiFontSizeSp" -> (v as? Number)?.toLong()?.coerceIn(16L, 28L)?.let { putLong(k, it) }
                    "lineSpacingLevel" -> (v as? Number)?.toLong()?.coerceIn(1L, 3L)?.let { putLong(k, it) }
                    "dailyWirdPages" -> (v as? Number)?.toLong()?.coerceIn(1L, 60L)?.let { putLong(k, it) }
                    "khatmaPlanDays" -> (v as? Number)?.toLong()?.coerceIn(7L, 365L)?.let { putLong(k, it) }
                    "tajweedColorsEnabled",
                    "mushafMirrorMode",
                    "onboardingCompleted",
                    "ramadanModeAuto",
                    "smartNightMode",
                    "notificationsEnabled" -> (v as? Boolean)?.let { putBoolean(k, it) }
                    else -> Unit
                }
            }
        }
        return loadProfile()
    }

    fun loadProgress(): ReadingProgress {
        val weeklyRaw = prefs.getString("weeklyPages", "0,0,0,0,0,0,0") ?: "0,0,0,0,0,0,0"
        val weekly = weeklyRaw.split(",").mapNotNull { it.toLongOrNull() }.let {
            if (it.size == 7) it else listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L)
        }
        val memRaw = prefs.getString("memorizedSurahs", "") ?: ""
        val mem = memRaw.split(",").mapNotNull { it.toLongOrNull() }
        val achRaw = prefs.getString("unlockedAchievements", "") ?: ""
        val ach = achRaw.split(",").filter { it.isNotBlank() }

        return ReadingProgress(
            id = "reading",
            userId = "offline_local",
            lastSurahNumber = prefs.getLong("lastSurahNumber", 1L),
            lastAyahNumber = prefs.getLong("lastAyahNumber", 1L),
            lastPageNumber = prefs.getLong("lastPageNumber", 1L),
            pagesReadToday = prefs.getLong("pagesReadToday", 0L),
            ayatReadToday = prefs.getLong("ayatReadToday", 0L),
            readingMinutesToday = prefs.getLong("readingMinutesToday", 0L),
            totalPagesRead = prefs.getLong("totalPagesRead", 0L),
            completedKhatmas = prefs.getLong("completedKhatmas", 0L),
            currentStreak = prefs.getLong("currentStreak", 1L),
            longestStreak = prefs.getLong("longestStreak", 1L),
            activeDays = prefs.getLong("activeDays", 1L),
            lastActiveDate = prefs.getString("lastActiveDate", "") ?: "",
            weeklyPages = weekly,
            memorizedSurahs = mem,
            unlockedAchievements = ach,
            kidsStars = prefs.getLong("kidsStars", 0L)
        )
    }

    fun updateProgress(
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int,
        incrementPages: Long,
        incrementAyat: Long,
        incrementMinutes: Long,
        todayIso: String = ProgressDateHelper.todayIsoDate()
    ): ReadingProgress {
        val current = loadProgress()
        val safeIncPages = incrementPages.coerceIn(0L, 604L)
        val safeIncAyat = incrementAyat.coerceIn(0L, 6236L)
        val safeIncMinutes = incrementMinutes.coerceIn(0L, 1440L)

        val dayDelta = if (current.lastActiveDate.isBlank()) {
            0L
        } else {
            ProgressDateHelper.daysBetweenIsoDates(current.lastActiveDate, todayIso)
        }
        val isNewDay = dayDelta > 0L

        val newPagesToday = if (isNewDay) {
            safeIncPages
        } else {
            (current.pagesReadToday + safeIncPages).coerceAtMost(604L)
        }
        val newAyatToday = if (isNewDay) {
            safeIncAyat
        } else {
            (current.ayatReadToday + safeIncAyat).coerceAtMost(6236L)
        }
        val newMinsToday = if (isNewDay) {
            safeIncMinutes
        } else {
            (current.readingMinutesToday + safeIncMinutes).coerceAtMost(1440L)
        }
        val newTotal = (current.totalPagesRead + safeIncPages).coerceAtLeast(0L)
        val newStreak = when {
            dayDelta <= 0L -> current.currentStreak.coerceAtLeast(1L)
            dayDelta == 1L -> current.currentStreak.coerceAtLeast(0L) + 1L
            else -> 1L
        }

        val weekly = current.weeklyPages.toMutableList()
        while (weekly.size < 7) weekly.add(0, 0L)
        while (weekly.size > 7) weekly.removeAt(0)
        if (isNewDay) {
            val shift = dayDelta.coerceIn(1L, 7L).toInt()
            repeat(shift - 1) {
                weekly.removeAt(0)
                weekly.add(0L)
            }
            weekly.removeAt(0)
            weekly.add(safeIncPages)
        } else {
            weekly[6] = (weekly[6] + safeIncPages).coerceAtMost(604L)
        }

        val ach = current.unlockedAchievements.toMutableSet()
        if (newTotal >= 10L) ach.add("beginner_10")
        if (newTotal >= 100L) ach.add("intermediate_100")
        if (newTotal >= 1000L) ach.add("advanced_1000")
        if (newStreak >= 7L) ach.add("streak_7")
        if (newStreak >= 30L) ach.add("streak_30")
        if (current.memorizedSurahs.size >= 10) ach.add("hafiz_10")
        if (current.memorizedSurahs.size >= 114) ach.add("alim_30")
        if (newTotal / 604L >= 1L) ach.add("khatim_1")

        prefs.edit {
            putLong("lastSurahNumber", surahNumber.toLong().coerceIn(1L, 114L))
            putLong("lastAyahNumber", ayahNumber.toLong().coerceIn(1L, 286L))
            putLong("lastPageNumber", pageNumber.toLong().coerceIn(1L, 604L))
            putLong("pagesReadToday", newPagesToday)
            putLong("ayatReadToday", newAyatToday)
            putLong("readingMinutesToday", newMinsToday)
            putLong("totalPagesRead", newTotal)
            putLong("completedKhatmas", newTotal / 604L)
            putLong("currentStreak", newStreak)
            putLong("longestStreak", maxOf(current.longestStreak, newStreak))
            putLong("activeDays", if (isNewDay) current.activeDays.coerceAtLeast(0L) + 1L else current.activeDays.coerceAtLeast(1L))
            putString("lastActiveDate", todayIso)
            putString("weeklyPages", weekly.take(7).joinToString(","))
            putString("unlockedAchievements", ach.joinToString(","))
        }
        return loadProgress()
    }

    fun toggleMemorizedSurah(surahNumber: Int): ReadingProgress {
        val current = loadProgress()
        val list = current.memorizedSurahs
            .mapNotNull { it.takeIf { v -> v in 1L..114L } }
            .distinct()
            .toMutableList()
        val s = surahNumber.toLong().coerceIn(1L, 114L)
        if (list.contains(s)) list.remove(s) else list.add(s)
        val sorted = list.sorted()
        val ach = current.unlockedAchievements.toMutableSet()
        if (sorted.size >= 10) ach.add("hafiz_10")
        if (sorted.size >= 114) ach.add("alim_30")
        prefs.edit {
            putString("memorizedSurahs", sorted.joinToString(","))
            putString("unlockedAchievements", ach.joinToString(","))
        }
        return loadProgress()
    }

    fun addKidsStars(stars: Long): ReadingProgress {
        val cur = loadProgress()
        prefs.edit { putLong("kidsStars", (cur.kidsStars + stars).coerceAtLeast(0L)) }
        return loadProgress()
    }

    fun loadBookmarks(): List<AyahBookmark> {
        val raw = prefs.getString("bookmarks_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    val s = o.optLong("surahNumber", 0L)
                    val a = o.optLong("ayahNumber", 0L)
                    if (s !in 1L..114L || a !in 1L..286L) return@runCatching null
                    AyahBookmark(
                        id = o.optString("id", "").ifBlank { "bm_${s}_${a}_$i" },
                        userId = "offline_local",
                        surahNumber = s,
                        ayahNumber = a,
                        pageNumber = o.optLong("pageNumber", 1L).coerceIn(1L, 604L),
                        surahName = o.optString("surahName", "القرآن").take(60),
                        ayahTextPreview = o.optString("ayahTextPreview", "").take(240),
                        folderName = o.optString("folderName", "مفضلة").ifBlank { "مفضلة" }.take(40)
                    )
                }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addBookmark(bm: AyahBookmark): List<AyahBookmark> {
        val list = loadBookmarks().toMutableList()
        val sanitized = bm.copy(
            id = "bm_${UUID.randomUUID().toString().take(8)}",
            surahNumber = bm.surahNumber.coerceIn(1L, 114L),
            ayahNumber = bm.ayahNumber.coerceIn(1L, 286L),
            pageNumber = bm.pageNumber.coerceIn(1L, 604L),
            surahName = bm.surahName.trim().ifBlank { "القرآن" }.take(60),
            ayahTextPreview = bm.ayahTextPreview.trim().ifBlank { "آية كريمة" }.take(240),
            folderName = bm.folderName.trim().ifBlank { "مفضلة" }.take(40)
        )
        list.add(0, sanitized)
        saveBookmarks(list)
        return list
    }

    fun deleteBookmark(id: String): List<AyahBookmark> {
        val list = loadBookmarks().filterNot { it.id == id }
        saveBookmarks(list)
        return list
    }

    private fun saveBookmarks(list: List<AyahBookmark>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("surahNumber", b.surahNumber)
                    put("ayahNumber", b.ayahNumber)
                    put("pageNumber", b.pageNumber)
                    put("surahName", b.surahName)
                    put("ayahTextPreview", b.ayahTextPreview)
                    put("folderName", b.folderName)
                }
            )
        }
        prefs.edit { putString("bookmarks_json", arr.toString()) }
    }

    fun loadJournalEntries(): List<JournalEntry> {
        val raw = prefs.getString("journal_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    JournalEntry(
                        id = o.optString("id", "").ifBlank { "jn_$i" },
                        userId = "offline_local",
                        surahNumber = o.optLong("surahNumber", 1L).coerceIn(1L, 114L),
                        ayahNumber = o.optLong("ayahNumber", 1L).coerceIn(1L, 286L),
                        surahName = o.optString("surahName", "الفاتحة").take(60),
                        title = o.optString("title", "").take(120),
                        reflection = o.optString("reflection", "").take(4000),
                        tag = o.optString("tag", "تدبر").take(40)
                    )
                }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addJournalEntry(entry: JournalEntry): List<JournalEntry> {
        val list = loadJournalEntries().toMutableList()
        list.add(0, entry.copy(id = "jn_${UUID.randomUUID().toString().take(8)}"))
        saveJournalEntries(list)
        return list
    }

    fun deleteJournalEntry(id: String): List<JournalEntry> {
        val list = loadJournalEntries().filterNot { it.id == id }
        saveJournalEntries(list)
        return list
    }

    private fun saveJournalEntries(list: List<JournalEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("surahNumber", e.surahNumber)
                    put("ayahNumber", e.ayahNumber)
                    put("surahName", e.surahName)
                    put("title", e.title)
                    put("reflection", e.reflection)
                    put("tag", e.tag)
                }
            )
        }
        prefs.edit { putString("journal_json", arr.toString()) }
    }

    fun loadContemplationRecords(): Map<String, com.example.data.model.ContemplationStudyRecord> {
        val raw = prefs.getString("contemplation_records_json", "{}") ?: "{}"
        return try {
            val root = JSONObject(raw)
            val result = linkedMapOf<String, com.example.data.model.ContemplationStudyRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                result[id] = com.example.data.model.ContemplationStudyRecord(
                    entryId = id,
                    isStudied = o.optBoolean("isStudied", false),
                    quizAnsweredCorrectly = o.optBoolean("quizAnsweredCorrectly", false),
                    confidenceLevel = o.optInt("confidenceLevel", 1).coerceIn(1, 3),
                    notes = o.optString("notes", ""),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun upsertContemplationRecord(
        record: com.example.data.model.ContemplationStudyRecord
    ): Map<String, com.example.data.model.ContemplationStudyRecord> {
        val map = loadContemplationRecords().toMutableMap()
        map[record.entryId] = record
        saveContemplationRecordsMap(map)
        return map
    }

    private fun saveContemplationRecordsMap(
        map: Map<String, com.example.data.model.ContemplationStudyRecord>
    ) {
        val root = JSONObject()
        map.forEach { (id, rec) ->
            root.put(
                id,
                JSONObject().apply {
                    put("isStudied", rec.isStudied)
                    put("quizAnsweredCorrectly", rec.quizAnsweredCorrectly)
                    put("confidenceLevel", rec.confidenceLevel)
                    put("notes", rec.notes)
                    put("updatedAtMillis", rec.updatedAtMillis)
                }
            )
        }
        prefs.edit { putString("contemplation_records_json", root.toString()) }
    }

    data class SavedLocationSettings(
        val latitude: Double,
        val longitude: Double,
        val label: String,
        val timeZoneId: String?,
        val hasExplicitSelection: Boolean,
        val calculationMethodId: String,
        val asrMadhhabId: String
    )

    fun loadSavedLocationSettings(): SavedLocationSettings {
        val hasExplicit = prefs.getBoolean("loc_has_explicit", false)
        val lat = prefs.getString("loc_lat_double", null)?.toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: prefs.getFloat("loc_lat", 30.0444f).toDouble()
        val lng = prefs.getString("loc_lng_double", null)?.toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: prefs.getFloat("loc_lng", 31.2357f).toDouble()
        val label = prefs.getString("loc_label", "القاهرة (الموقع الافتراضي)") ?: "القاهرة (الموقع الافتراضي)"
        val tzId = prefs.getString("loc_tz_id", null)
        val methodId = prefs.getString("prayer_calc_method", "auto") ?: "auto"
        val madhhabId = prefs.getString("prayer_asr_madhhab", "shafi") ?: "shafi"
        return SavedLocationSettings(
            latitude = lat.coerceIn(-89.9, 89.9),
            longitude = lng.coerceIn(-180.0, 180.0),
            label = label,
            timeZoneId = tzId,
            hasExplicitSelection = hasExplicit,
            calculationMethodId = methodId,
            asrMadhhabId = madhhabId
        )
    }

    fun saveLocation(latitude: Double, longitude: Double, label: String, timeZoneId: String?) {
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-89.9, 89.9) else 30.0444
        val safeLng = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 31.2357
        prefs.edit {
            putBoolean("loc_has_explicit", true)
            putFloat("loc_lat", safeLat.toFloat())
            putFloat("loc_lng", safeLng.toFloat())
            putString("loc_lat_double", safeLat.toString())
            putString("loc_lng_double", safeLng.toString())
            putString("loc_label", label)
            if (timeZoneId.isNullOrBlank()) remove("loc_tz_id")
            else putString("loc_tz_id", timeZoneId)
        }
    }

    fun savePrayerCalculationSettings(methodId: String, asrMadhhabId: String) {
        prefs.edit {
            putString("prayer_calc_method", methodId)
            putString("prayer_asr_madhhab", asrMadhhabId)
        }
    }

    fun loadDailyAdhkarCounts(todayIso: String = ProgressDateHelper.todayIsoDate()): Map<String, Int> {
        val storedDate = prefs.getString("adhkar_counts_date", "") ?: ""
        if (storedDate != todayIso) {
            return emptyMap()
        }
        val raw = prefs.getString("adhkar_counts_json", "{}") ?: "{}"
        return try {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val v = obj.optInt(id, 0)
                if (v > 0) result[id] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveDailyAdhkarCount(
        dhikrId: String,
        count: Int,
        todayIso: String = ProgressDateHelper.todayIsoDate()
    ) {
        val current = loadDailyAdhkarCounts(todayIso).toMutableMap()
        if (count <= 0) current.remove(dhikrId) else current[dhikrId] = count
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit {
            putString("adhkar_counts_date", todayIso)
            putString("adhkar_counts_json", obj.toString())
        }
    }

    fun markSurahMemorized(surahNumber: Int, memorized: Boolean = true): ReadingProgress {
        val current = loadProgress()
        val list = current.memorizedSurahs
            .mapNotNull { it.takeIf { v -> v in 1L..114L } }
            .distinct()
            .toMutableList()
        val s = surahNumber.toLong().coerceIn(1L, 114L)
        if (memorized) {
            if (!list.contains(s)) list.add(s)
        } else {
            list.remove(s)
        }
        val sorted = list.sorted()
        val ach = current.unlockedAchievements.toMutableSet()
        if (sorted.size >= 10) ach.add("hafiz_10")
        if (sorted.size >= 114) ach.add("alim_30")
        prefs.edit {
            putString("memorizedSurahs", sorted.joinToString(","))
            putString("unlockedAchievements", ach.joinToString(","))
        }
        return loadProgress()
    }

    fun loadMemorizedJuz(): List<Int> {
        val raw = prefs.getString("memorized_juz_csv", "") ?: ""
        return raw.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..30 }.distinct().sorted()
    }

    fun toggleMemorizedJuz(juzNumber: Int, forceState: Boolean? = null): List<Int> {
        val safeJuz = juzNumber.coerceIn(1, 30)
        val set = loadMemorizedJuz().toMutableSet()
        when (forceState) {
            true -> set.add(safeJuz)
            false -> set.remove(safeJuz)
            null -> if (!set.add(safeJuz)) set.remove(safeJuz)
        }
        val sorted = set.sorted()
        prefs.edit { putString("memorized_juz_csv", sorted.joinToString(",")) }
        return sorted
    }

    fun loadFullMushafDailyPace(): String =
        prefs.getString("hifz_daily_pace", "page_1") ?: "page_1"

    fun saveFullMushafDailyPace(paceId: String) {
        prefs.edit { putString("hifz_daily_pace", paceId) }
    }

    fun loadHifzTargets(): List<com.example.data.model.HifzTargetRecord> {
        val raw = prefs.getString("hifz_targets_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    val passed = o.optBoolean("isTasmiPassed", false)
                    val confAt = o.optLong("confirmedAtMillis", 0L)
                    com.example.data.model.HifzTargetRecord(
                        id = o.optString("id", "").ifBlank { "hifz_$i" },
                        scope = com.example.data.model.MemorizationScope.fromId(o.optString("scope", "ayah")),
                        titleArabic = o.optString("titleArabic", ""),
                        surahNumber = o.optInt("surahNumber", 1).coerceIn(1, 114),
                        startAyah = o.optInt("startAyah", 1).coerceAtLeast(1),
                        endAyah = o.optInt("endAyah", 1).coerceAtLeast(1),
                        juzNumber = o.optInt("juzNumber", 1).coerceIn(1, 30),
                        dailyPaceLabel = o.optString("dailyPaceLabel", ""),
                        ayahCount = o.optInt("ayahCount", 1).coerceAtLeast(1),
                        isTasmiPassed = passed,
                        isConfirmed = o.optBoolean("isConfirmed", true),
                        confirmedAtMillis = confAt,
                        reviewCount = o.optInt("reviewCount", 0).coerceAtLeast(0),
                        lastReviewedAtMillis = o.optLong("lastReviewedAtMillis", confAt),
                        masteryScore = o.optInt("masteryScore", if (passed) 90 else 70).coerceIn(0, 100)
                    )
                }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertHifzTarget(
        record: com.example.data.model.HifzTargetRecord
    ): List<com.example.data.model.HifzTargetRecord> {
        val list = loadHifzTargets().filterNot { it.id == record.id }.toMutableList()
        list.add(0, record)
        saveHifzTargets(list)
        return list
    }

    fun recordHifzReview(
        id: String,
        scorePercent: Int,
        reviewedAtMillis: Long = System.currentTimeMillis()
    ): List<com.example.data.model.HifzTargetRecord> {
        val clamped = scorePercent.coerceIn(0, 100)
        val list = loadHifzTargets().map { rec ->
            if (rec.id == id) {
                val updatedMastery = ((rec.masteryScore * 0.45f) + (clamped * 0.55f)).toInt().coerceIn(0, 100)
                rec.copy(
                    reviewCount = rec.reviewCount + 1,
                    lastReviewedAtMillis = reviewedAtMillis,
                    masteryScore = updatedMastery,
                    isTasmiPassed = rec.isTasmiPassed || clamped >= 75
                )
            } else rec
        }
        saveHifzTargets(list)
        return list
    }

    fun deleteHifzTarget(id: String): List<com.example.data.model.HifzTargetRecord> {
        val list = loadHifzTargets().filterNot { it.id == id }
        saveHifzTargets(list)
        return list
    }

    private fun saveHifzTargets(list: List<com.example.data.model.HifzTargetRecord>) {
        val arr = JSONArray()
        list.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("scope", rec.scope.id)
                    put("titleArabic", rec.titleArabic)
                    put("surahNumber", rec.surahNumber)
                    put("startAyah", rec.startAyah)
                    put("endAyah", rec.endAyah)
                    put("juzNumber", rec.juzNumber)
                    put("dailyPaceLabel", rec.dailyPaceLabel)
                    put("ayahCount", rec.ayahCount)
                    put("isTasmiPassed", rec.isTasmiPassed)
                    put("isConfirmed", rec.isConfirmed)
                    put("confirmedAtMillis", rec.confirmedAtMillis)
                    put("reviewCount", rec.reviewCount)
                    put("lastReviewedAtMillis", rec.lastReviewedAtMillis)
                    put("masteryScore", rec.masteryScore)
                }
            )
        }
        prefs.edit { putString("hifz_targets_json", arr.toString()) }
    }

    fun loadFavoriteHadithIds(): Set<String> {
        val raw = prefs.getString("favorite_hadith_ids_csv", "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    fun toggleFavoriteHadithId(hadithId: String): Set<String> {
        val current = loadFavoriteHadithIds().toMutableSet()
        if (!current.add(hadithId)) {
            current.remove(hadithId)
        }
        prefs.edit { putString("favorite_hadith_ids_csv", current.joinToString(",")) }
        return current
    }
}

