package com.example.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.core.AyahMarginNote
import com.example.core.HifzMistakeEntry
import com.example.core.HomeShortcutId
import com.example.core.LastListenedState
import com.example.core.MushafDisplayStyle
import com.example.core.ParallelBookmarkSlot
import com.example.core.ProgressDateHelper
import com.example.core.QadaPrayerBalance
import com.example.core.SunnahPrayerDayLog
import com.example.core.UserExtrasSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * Modular offline persistence store for the 50 extended features:
 * - #1  Personal Hifz Mistakes Bank
 * - #12 Mushaf Display Style
 * - #16 Parallel Reading Bookmarks (Reading / Tadabbur / Qiyam)
 * - #19 Private Inline Ayah Margin Notes
 * - #26 Independent Last-Listened Position
 * - #37 Sunnah Rawatib & Qada Prayers Log
 * - #48 Customizable 4 Home Shortcuts
 * - #49 Monthly Activity Heatmap History
 * - #15, #17, #21, #25, #8, #38, #39, #44, #45, #50 UserExtrasSettings
 */
class LocalExtrasStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rattel_extras_store", Context.MODE_PRIVATE)

    fun loadUserExtras(): UserExtrasSettings = UserExtrasSettings(
        khushuPureMode = prefs.getBoolean("khushu_pure_mode", false),
        oneHandedBottomMode = prefs.getBoolean("one_handed_bottom_mode", false),
        clarityBoostEnabled = prefs.getBoolean("audio_clarity_boost", false),
        interAyahPauseMs = prefs.getInt("audio_inter_ayah_pause_ms", 0).coerceIn(0, 5000),
        shadowingGapEnabled = prefs.getBoolean("hifz_shadowing_gap", false),
        postPrayerAdhkarReminderEnabled = prefs.getBoolean("post_prayer_adhkar_reminder", true),
        volumeKeyTasbihEnabled = prefs.getBoolean("volume_key_tasbih", false),
        seniorLowVisionMode = prefs.getBoolean("senior_low_vision", true),
        ultraBatteryOledMode = prefs.getBoolean("ultra_battery_oled", false),
        notesPinLockEnabled = false
    )

    fun updateUserExtras(transform: (UserExtrasSettings) -> UserExtrasSettings): UserExtrasSettings {
        val next = transform(loadUserExtras())
        prefs.edit {
            putBoolean("khushu_pure_mode", next.khushuPureMode)
            putBoolean("one_handed_bottom_mode", next.oneHandedBottomMode)
            putBoolean("audio_clarity_boost", next.clarityBoostEnabled)
            putInt("audio_inter_ayah_pause_ms", next.interAyahPauseMs.coerceIn(0, 5000))
            putBoolean("hifz_shadowing_gap", next.shadowingGapEnabled)
            putBoolean("post_prayer_adhkar_reminder", next.postPrayerAdhkarReminderEnabled)
            putBoolean("volume_key_tasbih", next.volumeKeyTasbihEnabled)
            putBoolean("senior_low_vision", next.seniorLowVisionMode)
            putBoolean("ultra_battery_oled", next.ultraBatteryOledMode)
            putBoolean("notes_pin_lock", next.notesPinLockEnabled)
        }
        return next
    }

    fun loadMushafStyle(): MushafDisplayStyle {
        val id = prefs.getString("mushaf_display_style", MushafDisplayStyle.MADINAH.id)
        return MushafDisplayStyle.entries.firstOrNull { it.id == id } ?: MushafDisplayStyle.MADINAH
    }

    fun saveMushafStyle(style: MushafDisplayStyle) {
        prefs.edit { putString("mushaf_display_style", style.id) }
    }

    // #1 Personal Hifz & Tajweed Mistakes Bank
    fun loadMistakesBank(): List<HifzMistakeEntry> {
        val raw = prefs.getString("hifz_mistakes_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    HifzMistakeEntry(
                        id = o.optString("id", "m_$i"),
                        surahNumber = o.optInt("surahNumber", 1).coerceIn(1, 114),
                        ayahNumber = o.optInt("ayahNumber", 1).coerceAtLeast(1),
                        surahName = o.optString("surahName", "الفاتحة"),
                        wordText = o.optString("wordText", ""),
                        categoryId = o.optString("categoryId", "tajweed"),
                        noteArabic = o.optString("noteArabic", ""),
                        occurrences = o.optInt("occurrences", 1).coerceAtLeast(1),
                        resolved = o.optBoolean("resolved", false),
                        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                    )
                }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertMistakes(newEntries: List<HifzMistakeEntry>): List<HifzMistakeEntry> {
        val map = loadMistakesBank().associateBy { it.id }.toMutableMap()
        newEntries.forEach { incoming ->
            val existing = map[incoming.id]
            map[incoming.id] = if (existing != null) {
                existing.copy(
                    occurrences = existing.occurrences + incoming.occurrences,
                    resolved = false,
                    noteArabic = incoming.noteArabic.ifBlank { existing.noteArabic },
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else incoming
        }
        val list = map.values.sortedByDescending { it.updatedAtMillis }
        saveMistakesList(list)
        return list
    }

    fun toggleMistakeResolved(id: String): List<HifzMistakeEntry> {
        val list = loadMistakesBank().map {
            if (it.id == id) it.copy(resolved = !it.resolved, updatedAtMillis = System.currentTimeMillis()) else it
        }
        saveMistakesList(list)
        return list
    }

    fun deleteMistake(id: String): List<HifzMistakeEntry> {
        val list = loadMistakesBank().filterNot { it.id == id }
        saveMistakesList(list)
        return list
    }

    private fun saveMistakesList(list: List<HifzMistakeEntry>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("surahNumber", m.surahNumber)
                put("ayahNumber", m.ayahNumber)
                put("surahName", m.surahName)
                put("wordText", m.wordText)
                put("categoryId", m.categoryId)
                put("noteArabic", m.noteArabic)
                put("occurrences", m.occurrences)
                put("resolved", m.resolved)
                put("updatedAtMillis", m.updatedAtMillis)
            })
        }
        prefs.edit { putString("hifz_mistakes_json", arr.toString()) }
    }

    // #19 Inline Private Ayah Margin Notes
    fun loadMarginNotes(): Map<String, AyahMarginNote> {
        val raw = prefs.getString("ayah_margin_notes_json", "{}") ?: "{}"
        return try {
            val root = JSONObject(raw)
            val result = linkedMapOf<String, AyahMarginNote>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val o = root.optJSONObject(key) ?: continue
                result[key] = AyahMarginNote(
                    key = key,
                    surahNumber = o.optInt("surahNumber", 1).coerceIn(1, 114),
                    ayahNumber = o.optInt("ayahNumber", 1).coerceAtLeast(1),
                    surahName = o.optString("surahName", "الفاتحة"),
                    noteText = o.optString("noteText", ""),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveMarginNote(note: AyahMarginNote): Map<String, AyahMarginNote> {
        val map = loadMarginNotes().toMutableMap()
        if (note.noteText.isBlank()) map.remove(note.key) else map[note.key] = note
        saveMarginNotesMap(map)
        return map
    }

    private fun saveMarginNotesMap(map: Map<String, AyahMarginNote>) {
        val root = JSONObject()
        map.forEach { (k, v) ->
            root.put(k, JSONObject().apply {
                put("surahNumber", v.surahNumber)
                put("ayahNumber", v.ayahNumber)
                put("surahName", v.surahName)
                put("noteText", v.noteText)
                put("updatedAtMillis", v.updatedAtMillis)
            })
        }
        prefs.edit { putString("ayah_margin_notes_json", root.toString()) }
    }

    // #16 Parallel Bookmarks
    fun loadParallelBookmarks(): List<ParallelBookmarkSlot> {
        val raw = prefs.getString("parallel_bookmarks_json", "") ?: ""
        if (raw.isBlank()) return ParallelBookmarkSlot.defaults()
        return try {
            val arr = JSONArray(raw)
            val defaults = ParallelBookmarkSlot.defaults().associateBy { it.slotId }.toMutableMap()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("slotId", "")
                if (id in defaults) {
                    defaults[id] = ParallelBookmarkSlot(
                        slotId = id,
                        labelArabic = o.optString("labelArabic", defaults[id]!!.labelArabic),
                        surahNumber = o.optInt("surahNumber", 1).coerceIn(1, 114),
                        ayahNumber = o.optInt("ayahNumber", 1).coerceAtLeast(1),
                        pageNumber = o.optInt("pageNumber", 1).coerceIn(1, 604),
                        surahName = o.optString("surahName", "الفاتحة"),
                        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                    )
                }
            }
            ParallelBookmarkSlot.defaults().map { defaults[it.slotId] ?: it }
        } catch (_: Exception) {
            ParallelBookmarkSlot.defaults()
        }
    }

    fun updateParallelBookmark(slot: ParallelBookmarkSlot): List<ParallelBookmarkSlot> {
        val list = loadParallelBookmarks().map { if (it.slotId == slot.slotId) slot else it }
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("slotId", s.slotId)
                put("labelArabic", s.labelArabic)
                put("surahNumber", s.surahNumber)
                put("ayahNumber", s.ayahNumber)
                put("pageNumber", s.pageNumber)
                put("surahName", s.surahName)
                put("updatedAtMillis", s.updatedAtMillis)
            })
        }
        prefs.edit { putString("parallel_bookmarks_json", arr.toString()) }
        return list
    }

    // #26 Last-Listened Position
    fun loadLastListened(): LastListenedState {
        return LastListenedState(
            surahNumber = prefs.getInt("last_listened_surah", 1).coerceIn(1, 114),
            ayahNumber = prefs.getInt("last_listened_ayah", 1).coerceAtLeast(1),
            surahName = prefs.getString("last_listened_name", "الفاتحة") ?: "الفاتحة",
            updatedAtMillis = prefs.getLong("last_listened_ts", 0L)
        )
    }

    fun saveLastListened(state: LastListenedState): LastListenedState {
        prefs.edit {
            putInt("last_listened_surah", state.surahNumber.coerceIn(1, 114))
            putInt("last_listened_ayah", state.ayahNumber.coerceAtLeast(1))
            putString("last_listened_name", state.surahName)
            putLong("last_listened_ts", state.updatedAtMillis)
        }
        return state
    }

    // #37 Sunnah Prayers & Qada Tracker
    fun loadSunnahLog(dateIso: String = ProgressDateHelper.todayIsoDate()): SunnahPrayerDayLog {
        val storedDate = prefs.getString("sunnah_date", "") ?: ""
        if (storedDate != dateIso) return SunnahPrayerDayLog(dateIso)
        return SunnahPrayerDayLog(
            dateIso = dateIso,
            fajrSunnah2 = prefs.getBoolean("sunnah_fajr", false),
            dhuhrBefore4 = prefs.getBoolean("sunnah_dhuhr_b4", false),
            dhuhrAfter2 = prefs.getBoolean("sunnah_dhuhr_a2", false),
            maghribAfter2 = prefs.getBoolean("sunnah_maghrib_a2", false),
            ishaAfter2 = prefs.getBoolean("sunnah_isha_a2", false),
            witrDone = prefs.getBoolean("sunnah_witr", false),
            duhaDone = prefs.getBoolean("sunnah_duha", false)
        )
    }

    fun saveSunnahLog(log: SunnahPrayerDayLog): SunnahPrayerDayLog {
        prefs.edit {
            putString("sunnah_date", log.dateIso)
            putBoolean("sunnah_fajr", log.fajrSunnah2)
            putBoolean("sunnah_dhuhr_b4", log.dhuhrBefore4)
            putBoolean("sunnah_dhuhr_a2", log.dhuhrAfter2)
            putBoolean("sunnah_maghrib_a2", log.maghribAfter2)
            putBoolean("sunnah_isha_a2", log.ishaAfter2)
            putBoolean("sunnah_witr", log.witrDone)
            putBoolean("sunnah_duha", log.duhaDone)
        }
        return log
    }

    fun loadQadaBalance(): QadaPrayerBalance = QadaPrayerBalance(
        fajr = prefs.getInt("qada_fajr", 0).coerceAtLeast(0),
        dhuhr = prefs.getInt("qada_dhuhr", 0).coerceAtLeast(0),
        asr = prefs.getInt("qada_asr", 0).coerceAtLeast(0),
        maghrib = prefs.getInt("qada_maghrib", 0).coerceAtLeast(0),
        isha = prefs.getInt("qada_isha", 0).coerceAtLeast(0)
    )

    fun saveQadaBalance(balance: QadaPrayerBalance): QadaPrayerBalance {
        val safe = balance.copy(
            fajr = balance.fajr.coerceAtLeast(0),
            dhuhr = balance.dhuhr.coerceAtLeast(0),
            asr = balance.asr.coerceAtLeast(0),
            maghrib = balance.maghrib.coerceAtLeast(0),
            isha = balance.isha.coerceAtLeast(0)
        )
        prefs.edit {
            putInt("qada_fajr", safe.fajr)
            putInt("qada_dhuhr", safe.dhuhr)
            putInt("qada_asr", safe.asr)
            putInt("qada_maghrib", safe.maghrib)
            putInt("qada_isha", safe.isha)
        }
        return safe
    }

    // #48 Customizable 4 Home Shortcuts
    fun loadHomeShortcuts(): List<HomeShortcutId> {
        val csv = prefs.getString("home_shortcuts_csv", "") ?: ""
        val parsed = csv.split(",").mapNotNull { id ->
            HomeShortcutId.entries.firstOrNull { it.id == id.trim() }
        }.distinct()
        return if (parsed.size == 4) parsed else HomeShortcutId.defaultSelection
    }

    fun saveHomeShortcuts(list: List<HomeShortcutId>): List<HomeShortcutId> {
        val clean = list.distinct().take(4).let { picked ->
            if (picked.size == 4) picked else (picked + HomeShortcutId.defaultSelection).distinct().take(4)
        }
        prefs.edit { putString("home_shortcuts_csv", clean.joinToString(",") { it.id }) }
        return clean
    }

    // #49 Monthly Activity Heatmap (dateIso -> activity points / pages)
    fun loadMonthlyHeatmap(): Map<String, Int> {
        val raw = prefs.getString("monthly_heatmap_json", "{}") ?: "{}"
        return try {
            val root = JSONObject(raw)
            val result = linkedMapOf<String, Int>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = root.optInt(k, 0)
                if (v > 0) result[k] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun recordDailyActivity(
        amount: Int,
        dateIso: String = ProgressDateHelper.todayIsoDate()
    ): Map<String, Int> {
        val map = loadMonthlyHeatmap().toMutableMap()
        map[dateIso] = ((map[dateIso] ?: 0) + amount).coerceAtLeast(1)
        // Keep up to last 45 dates
        val trimmed = map.entries.sortedByDescending { it.key }.take(45).associate { it.key to it.value }
        val root = JSONObject()
        trimmed.forEach { (k, v) -> root.put(k, v) }
        prefs.edit { putString("monthly_heatmap_json", root.toString()) }
        return trimmed
    }

    // #46 Full Backup Serialization Helpers
    fun exportExtrasJson(): JSONObject = JSONObject().apply {
        val extras = loadUserExtras()
        put("khushuPureMode", extras.khushuPureMode)
        put("oneHandedBottomMode", extras.oneHandedBottomMode)
        put("clarityBoostEnabled", extras.clarityBoostEnabled)
        put("interAyahPauseMs", extras.interAyahPauseMs)
        put("shadowingGapEnabled", extras.shadowingGapEnabled)
        put("postPrayerAdhkarReminderEnabled", extras.postPrayerAdhkarReminderEnabled)
        put("volumeKeyTasbihEnabled", extras.volumeKeyTasbihEnabled)
        put("seniorLowVisionMode", extras.seniorLowVisionMode)
        put("ultraBatteryOledMode", extras.ultraBatteryOledMode)
        put("notesPinLockEnabled", extras.notesPinLockEnabled)
        put("mushafStyle", loadMushafStyle().id)
        put("homeShortcuts", JSONArray(loadHomeShortcuts().map { it.id }))
        put("qada", JSONObject().apply {
            val q = loadQadaBalance()
            put("fajr", q.fajr); put("dhuhr", q.dhuhr); put("asr", q.asr)
            put("maghrib", q.maghrib); put("isha", q.isha)
        })
        put("lastListened", JSONObject().apply {
            val l = loadLastListened()
            put("surahNumber", l.surahNumber); put("ayahNumber", l.ayahNumber)
            put("surahName", l.surahName); put("updatedAtMillis", l.updatedAtMillis)
        })
        put("marginNotes", JSONObject(prefs.getString("ayah_margin_notes_json", "{}") ?: "{}"))
        put("mistakes", JSONArray(prefs.getString("hifz_mistakes_json", "[]") ?: "[]"))
        put("parallelBookmarks", JSONArray(prefs.getString("parallel_bookmarks_json", "[]") ?: "[]"))
        put("heatmap", JSONObject(prefs.getString("monthly_heatmap_json", "{}") ?: "{}"))
    }

    fun importExtrasJson(obj: JSONObject?) {
        if (obj == null) return
        updateUserExtras { cur ->
            cur.copy(
                khushuPureMode = obj.optBoolean("khushuPureMode", cur.khushuPureMode),
                oneHandedBottomMode = obj.optBoolean("oneHandedBottomMode", cur.oneHandedBottomMode),
                clarityBoostEnabled = obj.optBoolean("clarityBoostEnabled", cur.clarityBoostEnabled),
                interAyahPauseMs = obj.optInt("interAyahPauseMs", cur.interAyahPauseMs).coerceIn(0, 5000),
                shadowingGapEnabled = obj.optBoolean("shadowingGapEnabled", cur.shadowingGapEnabled),
                postPrayerAdhkarReminderEnabled = obj.optBoolean("postPrayerAdhkarReminderEnabled", cur.postPrayerAdhkarReminderEnabled),
                volumeKeyTasbihEnabled = obj.optBoolean("volumeKeyTasbihEnabled", cur.volumeKeyTasbihEnabled),
                seniorLowVisionMode = obj.optBoolean("seniorLowVisionMode", cur.seniorLowVisionMode),
                ultraBatteryOledMode = obj.optBoolean("ultraBatteryOledMode", cur.ultraBatteryOledMode),
                notesPinLockEnabled = obj.optBoolean("notesPinLockEnabled", cur.notesPinLockEnabled)
            )
        }
        val styleId = obj.optString("mushafStyle", "")
        MushafDisplayStyle.entries.firstOrNull { it.id == styleId }?.let { saveMushafStyle(it) }
        obj.optJSONArray("homeShortcuts")?.let { arr ->
            val list = (0 until arr.length()).mapNotNull { i ->
                HomeShortcutId.entries.firstOrNull { it.id == arr.optString(i) }
            }
            if (list.isNotEmpty()) saveHomeShortcuts(list)
        }
        obj.optJSONObject("qada")?.let { q ->
            saveQadaBalance(
                QadaPrayerBalance(
                    fajr = q.optInt("fajr", 0),
                    dhuhr = q.optInt("dhuhr", 0),
                    asr = q.optInt("asr", 0),
                    maghrib = q.optInt("maghrib", 0),
                    isha = q.optInt("isha", 0)
                )
            )
        }
        obj.optJSONObject("lastListened")?.let { l ->
            saveLastListened(
                LastListenedState(
                    surahNumber = l.optInt("surahNumber", 1),
                    ayahNumber = l.optInt("ayahNumber", 1),
                    surahName = l.optString("surahName", "الفاتحة"),
                    updatedAtMillis = l.optLong("updatedAtMillis", 0L)
                )
            )
        }
        prefs.edit {
            obj.optJSONObject("marginNotes")?.let { putString("ayah_margin_notes_json", it.toString()) }
            obj.optJSONArray("mistakes")?.let { putString("hifz_mistakes_json", it.toString()) }
            obj.optJSONArray("parallelBookmarks")?.let { putString("parallel_bookmarks_json", it.toString()) }
            obj.optJSONObject("heatmap")?.let { putString("monthly_heatmap_json", it.toString()) }
        }
    }
}
