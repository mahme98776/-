package com.example.data.model

data class SurahMeta(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val ayahCount: Int,
    val isMeccan: Boolean,
    val startPage: Int,
    val juzStart: Int
)

enum class TafsirDisplayMode(val id: String, val labelArabic: String) {
    MUKHTASAR("mukhtasar", "التفسير المختصر"),
    MUYASSAR("muyassar", "التفسير الميسر"),
    BOTH("both", "مقارنة التفسيرين")
}

data class AyahData(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val tafsirMuyassar: String,
    val pageNumber: Int,
    val juzNumber: Int,
    val audioUrl: String = "",
    val tafsirMukhtasar: String = ""
)

data class ReciterInfo(
    val id: String,
    val arabicName: String,
    val style: String,
    val cdnFolder: String
)

data class ThematicTopic(
    val id: String,
    val titleArabic: String,
    val description: String,
    val references: List<TopicVerseRef>
)

data class TopicVerseRef(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val verseText: String,
    val insight: String
)

data class ProphetStory(
    val id: String,
    val prophetName: String,
    val title: String,
    val summary: String,
    val kidsSummary: String,
    val relatedSurah: Int,
    val relatedAyahs: String,
    val lesson: String
)

data class DhikrCategory(
    val id: String,
    val titleArabic: String,
    val items: List<DhikrItem>
)

data class DhikrItem(
    val id: String,
    val text: String,
    val reference: String,
    val targetCount: Int,
    val fadl: String = ""
)

data class AchievementDef(
    val id: String,
    val badgeEmoji: String,
    val titleArabic: String,
    val requirementArabic: String
)

data class NotificationSettingDef(
    val id: String,
    val titleArabic: String,
    val sampleBody: String
)

enum class MiracleSourceType(val labelArabic: String) {
    QURAN_MIRACLE("إعجاز قرآني"),
    HADITH_MIRACLE("إعجاز نبوي صحيح")
}

enum class ContemplationCategory(val id: String, val labelArabic: String) {
    ALL("all", "الكل"),
    QURAN_ONLY("quran", "الإعجاز القرآني"),
    SUNNAH_ONLY("sunnah", "إعجاز السنة النبوية"),
    COSMOS("cosmos", "الكون والفلك"),
    EARTH_OCEANS("earth", "الأرض والبحار"),
    HUMAN_MEDICINE("human", "الإنسان والطب"),
    ECOLOGY("ecology", "البيئة والكائنات")
}

data class MiracleItem(
    val title: String,
    val verseOrHadithText: String,
    val scientificExplanation: String,
    val verifiedScientificSource: String,
    val id: String = "",
    val scriptureReference: String = "",
    val sourceType: MiracleSourceType = MiracleSourceType.QURAN_MIRACLE,
    val category: ContemplationCategory = ContemplationCategory.COSMOS,
    val relatedSurahNumber: Int? = null,
    val relatedAyahNumber: Int? = null
)

data class ContemplationMiracleEntry(
    val id: String,
    val titleArabic: String,
    val sourceType: MiracleSourceType,
    val category: ContemplationCategory,
    val scriptureText: String,
    val sourceReference: String,
    val authenticityNote: String,
    val beautyOfContemplation: String,
    val scientificEvidence: String,
    val scientificDiscipline: String,
    val verifiedScientificSource: String = scientificDiscipline,
    val studyQuestion: String,
    val quizOptions: List<String>,
    val correctOptionIndex: Int,
    val relatedSurahNumber: Int? = null,
    val relatedAyahNumber: Int? = null
) {
    fun toMiracleItem(resolvedScientificSource: String = verifiedScientificSource): MiracleItem =
        MiracleItem(
            id = id,
            title = titleArabic,
            verseOrHadithText = scriptureText,
            scientificExplanation = scientificEvidence,
            verifiedScientificSource = resolvedScientificSource,
            scriptureReference = sourceReference,
            sourceType = sourceType,
            category = category,
            relatedSurahNumber = relatedSurahNumber,
            relatedAyahNumber = relatedAyahNumber
        )
}

data class ContemplationStudyRecord(
    val entryId: String,
    val isStudied: Boolean = false,
    val quizAnsweredCorrectly: Boolean = false,
    val confidenceLevel: Int = 1, // 1: قيد المراجعة, 2: فهم جيد, 3: إتقان وتثبيت
    val notes: String = "",
    val updatedAtMillis: Long = 0L
)

enum class MemorizationScope(
    val id: String,
    val labelArabic: String,
    val shortDescriptionArabic: String
) {
    AYAH("ayah", "آية / مقطع", "حفظ وتكرار آية محددة أو مقطع آيات"),
    SURAH("surah", "سورة كاملة", "حفظ سورة كاملة من 114 سورة مع التسميع"),
    JUZ("juz", "جزء كامل", "حفظ ومراجعة أي جزء من 30 جزءًا"),
    FULL_QURAN("full_quran", "كامل المصحف المرتّل", "خطة متكاملة لحفظ القرآن كاملًا (604 صفحات)");

    companion object {
        fun fromId(id: String): MemorizationScope =
            entries.firstOrNull { it.id == id } ?: AYAH
    }
}

data class HifzTargetRecord(
    val id: String,
    val scope: MemorizationScope,
    val titleArabic: String,
    val surahNumber: Int,
    val startAyah: Int,
    val endAyah: Int,
    val juzNumber: Int = 1,
    val dailyPaceLabel: String = "",
    val ayahCount: Int = 1,
    val isTasmiPassed: Boolean = false,
    val isConfirmed: Boolean = true,
    val confirmedAtMillis: Long = 0L,
    val reviewCount: Int = 0,
    val lastReviewedAtMillis: Long = 0L,
    val masteryScore: Int = if (isTasmiPassed) 90 else 70
)

data class HifzSuggestion(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String,
    val reasonArabic: String,
    val scope: MemorizationScope,
    val surahNumber: Int,
    val startAyah: Int,
    val endAyah: Int,
    val juzNumber: Int = 1,
    val recommendedRepeatCount: Int = 5
)

