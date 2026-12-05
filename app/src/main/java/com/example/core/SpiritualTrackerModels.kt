package com.example.core

/**
 * Models supporting the 50 advanced offline features across Hifz, Reader,
 * Sunnah/Qada Prayers, Privacy, Accessibility, and Home Customization.
 */

enum class MushafDisplayStyle(
    val id: String,
    val labelArabic: String,
    val subtitleArabic: String
) {
    MADINAH("madinah", "مصحف المدينة", "خط متوازن وتشكيل واضح"),
    TAJWEED("tajweed", "مصحف التجويد", "تلوين أحكام التجويد برواية حفص"),
    LARGE_CLEAR("large_clear", "الخط الكبير", "تكبير مريح للآيات وتباعد واسع")
}

enum class HomeShortcutId(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String
) {
    MUSHAF("mushaf", "المصحف", "متابعة القراءة"),
    HIFZ("hifz", "مركز الحفظ", "التسميع والمراجعة"),
    ADHKAR("adhkar", "الأذكار", "الصباح والمساء"),
    SUNNAH_PRAYERS("sunnah", "السنن والقضاء", "متابعة الرواتب"),
    TAFSIR("tafsir", "التفسير", "المختصر والميسر"),
    QURAN_DUAS("duas", "الأدعية القرآنية", "جوامع ربنا"),
    QIBLA("qibla", "القبلة", "البوصلة الدقيقة"),
    STATS("stats", "الإحصائيات", "السجل الشهري"),
    KHATMA("khatma", "الختمة", "الورد اليومي");

    companion object {
        val defaultSelection: List<HomeShortcutId> = listOf(MUSHAF, HIFZ, ADHKAR, SUNNAH_PRAYERS)
        fun fromId(id: String): HomeShortcutId = entries.firstOrNull { it.id == id } ?: MUSHAF
    }
}

enum class RecitationPaceClass(
    val labelArabic: String,
    val descriptionArabic: String
) {
    TAHQIQ("التحقيق (هادئ ومرتل)", "تلاوة متأنية مناسبة للتعليم والتدبر وإعطاء الحروف حقها"),
    TADWIR("التدوير (متوسط متزن)", "السرعة الوسطى المعتدلة والمستحسنة في الورد اليومي"),
    HADR("الحدر (سريع متقن)", "تلاوة سريعة للمراجعة مع مراعاة أحكام التجويد")
}

data class HifzMistakeEntry(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val wordText: String,
    val categoryId: String, // "tajweed" | "hifz" | "mad" | "ghunnah" | "qalqalah"
    val noteArabic: String,
    val occurrences: Int = 1,
    val resolved: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AyahMarginNote(
    val key: String, // "surah:ayah"
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val noteText: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ParallelBookmarkSlot(
    val slotId: String, // "reading" | "tadabbur" | "qiyam"
    val labelArabic: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val surahName: String,
    val updatedAtMillis: Long = 0L
) {
    companion object {
        fun defaults(): List<ParallelBookmarkSlot> = listOf(
            ParallelBookmarkSlot("reading", "ختمة القراءة", 1, 1, 1, "الفاتحة"),
            ParallelBookmarkSlot("tadabbur", "ورد التدبّر", 2, 255, 42, "البقرة"),
            ParallelBookmarkSlot("qiyam", "قيام الليل", 18, 1, 293, "الكهف")
        )
    }
}

data class SunnahPrayerDayLog(
    val dateIso: String,
    val fajrSunnah2: Boolean = false,
    val dhuhrBefore4: Boolean = false,
    val dhuhrAfter2: Boolean = false,
    val maghribAfter2: Boolean = false,
    val ishaAfter2: Boolean = false,
    val witrDone: Boolean = false,
    val duhaDone: Boolean = false
) {
    val rawatibCountCompleted: Int
        get() = (if (fajrSunnah2) 2 else 0) +
            (if (dhuhrBefore4) 4 else 0) +
            (if (dhuhrAfter2) 2 else 0) +
            (if (maghribAfter2) 2 else 0) +
            (if (ishaAfter2) 2 else 0)
}

data class QadaPrayerBalance(
    val fajr: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    val totalPending: Int get() = fajr + dhuhr + asr + maghrib + isha
}

data class LastListenedState(
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val surahName: String = "الفاتحة",
    val updatedAtMillis: Long = 0L
)

data class UserExtrasSettings(
    val khushuPureMode: Boolean = false,
    val oneHandedBottomMode: Boolean = false,
    val clarityBoostEnabled: Boolean = false,
    val interAyahPauseMs: Int = 0,
    val shadowingGapEnabled: Boolean = false,
    val postPrayerAdhkarReminderEnabled: Boolean = true,
    val volumeKeyTasbihEnabled: Boolean = false,
    val seniorLowVisionMode: Boolean = false,
    val ultraBatteryOledMode: Boolean = false,
    val notesPinLockEnabled: Boolean = false
)
