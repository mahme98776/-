package com.example.core

import com.example.data.model.AyahData
import com.example.data.model.HifzTargetRecord
import kotlin.random.Random

enum class HifzHideMode(
    val level: Int,
    val labelArabic: String,
    val descriptionArabic: String
) {
    VISIBLE(0, "ظاهر بالكامل", "قراءة وترسيخ بالنظر"),
    HEADS_ONLY(1, "رؤوس الآي فقط", "إظهار أول كلمتين من كل آية لتثبيت بداية الحفظ"),
    PROGRESSIVE_WORDS(2, "إخفاء متدرّج", "ترك كلمة من كل ٣ كلمات لتقوية الاسترجاع"),
    FULL_BLIND(3, "مخفي كليًا", "تسميع عن ظهر قلب — اضغط على الآية للكشف");

    companion object {
        fun fromLevel(level: Int): HifzHideMode = entries.firstOrNull { it.level == level } ?: VISIBLE
    }
}

enum class TasmiQuestionType(val id: String, val labelArabic: String) {
    ALL("all", "اختبار شامل"),
    MISSING_WORD("missing_word", "إكمال الكلمة"),
    NEXT_AYAH("next_ayah", "ربط الآية التالية"),
    DICTATION_TYPING("dictation", "تسميع كتابي")
}

data class TasmiQuizQuestion(
    val id: String,
    val type: TasmiQuestionType,
    val surahNumber: Int,
    val ayahNumber: Int,
    val promptTitleArabic: String,
    val promptText: String,
    val expectedAnswer: String,
    val options: List<String> = emptyList(),
    val hintArabic: String = ""
)

object HifzTasmiEngine {

    private const val DAY_MILLIS = 86_400_000L
    private val STOP_SIGNS = setOf("۞", "۩", "ۛ", "ۚ", "ۖ", "ۗ", "ۙ", "ۘ", "ۜ", "۟", "۠")

    fun reviewIntervalDays(reviewCount: Int, masteryScore: Int): Int {
        if (masteryScore < 70) return 1
        return when (reviewCount.coerceAtLeast(0)) {
            0 -> 1
            1 -> 3
            2 -> 7
            3 -> 14
            else -> 30
        }
    }

    fun isTargetDueForReview(
        record: HifzTargetRecord,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (record.masteryScore < 65) return true
        val anchor = when {
            record.lastReviewedAtMillis > 0L -> record.lastReviewedAtMillis
            record.confirmedAtMillis > 0L -> record.confirmedAtMillis
            else -> return true
        }
        val elapsedMillis = (nowMillis - anchor).coerceAtLeast(0L)
        val requiredMillis = reviewIntervalDays(record.reviewCount, record.masteryScore) * DAY_MILLIS
        return elapsedMillis >= requiredMillis
    }

    fun daysUntilNextReview(
        record: HifzTargetRecord,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (isTargetDueForReview(record, nowMillis)) return 0
        val anchor = record.lastReviewedAtMillis.takeIf { it > 0L } ?: record.confirmedAtMillis
        val elapsedDays = ((nowMillis - anchor).coerceAtLeast(0L) / DAY_MILLIS).toInt()
        val interval = reviewIntervalDays(record.reviewCount, record.masteryScore)
        return (interval - elapsedDays).coerceAtLeast(1)
    }

    fun reviewStatusLabelArabic(
        record: HifzTargetRecord,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        return if (isTargetDueForReview(record, nowMillis)) {
            "مستحق للمراجعة الآن"
        } else {
            val days = daysUntilNextReview(record, nowMillis)
            if (days == 1) "المراجعة القادمة غدًا" else "متقن • مراجعة بعد $days أيام"
        }
    }

    fun sortTargetsByReviewPriority(
        records: List<HifzTargetRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<HifzTargetRecord> {
        return records.sortedWith(
            compareByDescending<HifzTargetRecord> { isTargetDueForReview(it, nowMillis) }
                .thenBy { it.masteryScore }
                .thenBy { it.lastReviewedAtMillis.takeIf { ts -> ts > 0L } ?: it.confirmedAtMillis }
        )
    }

    fun maskAyahForHifzLevel(
        textArabic: String,
        level: Int,
        ayahNumber: Int
    ): String {
        val tokens = textArabic.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return textArabic
        return when (level) {
            HifzHideMode.VISIBLE.level -> textArabic
            HifzHideMode.HEADS_ONLY.level -> {
                if (tokens.size <= 2) {
                    tokens.first() + " ••••"
                } else {
                    val visibleCount = if (tokens[1] in STOP_SIGNS && tokens.size > 3) 3 else 2
                    tokens.take(visibleCount).joinToString(" ") + "  •••• ••••"
                }
            }
            HifzHideMode.PROGRESSIVE_WORDS.level -> {
                tokens.mapIndexed { idx, w ->
                    if (w in STOP_SIGNS) w
                    else if (idx == 0 || idx % 3 == 0) w
                    else "••••"
                }.joinToString(" ")
            }
            else -> "﴿ الآية $ayahNumber مخفية للتسميع — اضغط هنا للكشف ﴾"
        }
    }

    fun extractNextAyahLinkHint(nextAyah: AyahData?): String? {
        if (nextAyah == null) return null
        val words = nextAyah.textArabic
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in STOP_SIGNS }
            .take(2)
        if (words.isEmpty()) return null
        return "تليها آية ${nextAyah.ayahNumber}: ﴿${words.joinToString(" ")} ...﴾"
    }

    fun normalizeArabicForTasmi(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            val isDiacriticOrMark =
                (code in 0x0610..0x061A) ||
                    (code in 0x064B..0x065F) ||
                    code == 0x0670 || // dagger alif
                    (code in 0x06D6..0x06ED) ||
                    ch == '\u0640' // tatweel
            if (isDiacriticOrMark) continue
            val normalized = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
                'ى', 'ی', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                'ة' -> 'ه'
                'ک' -> 'ك'
                else -> ch
            }
            if (normalized in '\u0621'..'\u064A' || normalized.isLetterOrDigit()) {
                sb.append(normalized)
            }
        }
        return sb.toString().trim()
    }

    /**
     * Matches user-typed standard Arabic (Imla'i) against authentic Uthmani script words,
     * safely handling omitted Uthmani medial dagger-alifs (e.g. الرحمن vs الرحمٰن, الكتاب vs الكتٰب).
     */
    fun matchesArabicTasmiInput(userInput: String, expectedQuranWord: String): Boolean {
        val normUser = normalizeArabicForTasmi(userInput)
        val normExpected = normalizeArabicForTasmi(expectedQuranWord)
        if (normUser.isBlank() || normExpected.isBlank()) return false
        if (normUser == normExpected) return true

        val userSkeleton = stripMedialAlif(normUser)
        val expectedSkeleton = stripMedialAlif(normExpected)
        return userSkeleton.length >= 2 && userSkeleton == expectedSkeleton
    }

    private fun stripMedialAlif(word: String): String {
        if (word.length <= 2) return word
        val sb = StringBuilder(word.length)
        word.forEachIndexed { idx, ch ->
            if (ch != 'ا' || idx == 0 || idx == word.lastIndex) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun generateTasmiQuestions(
        ayahs: List<AyahData>,
        filterType: TasmiQuestionType = TasmiQuestionType.ALL,
        seedSalt: Int = 0
    ): List<TasmiQuizQuestion> {
        if (ayahs.isEmpty()) return emptyList()
        val rng = Random(ayahs.firstOrNull()?.let { it.surahNumber * 1009 + it.ayahNumber * 37 }?.plus(seedSalt) ?: seedSalt)

        val allCleanWords = ayahs.flatMap { ayah ->
            ayah.textArabic.trim().split(Regex("\\s+")).filter { it.length >= 3 && it !in STOP_SIGNS }
        }.distinct()

        val fallbackDistractors = listOf(
            "ٱلْعَالَمِينَ",
            "ٱلْمُتَّقِينَ",
            "ٱلْعَزِيزُ",
            "ٱلْحَكِيمُ",
            "رَحِيمٌ",
            "قَدِيرٌ",
            "عَلِيمٌ",
            "بَصِيرٌ"
        )

        val missingQuestions = mutableListOf<TasmiQuizQuestion>()
        val dictationQuestions = mutableListOf<TasmiQuizQuestion>()
        val nextAyahQuestions = mutableListOf<TasmiQuizQuestion>()

        val pool = ayahs.take(24)
        for (i in pool.indices) {
            val ayah = pool[i]
            val tokens = ayah.textArabic.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val cleanIndices = tokens.indices.filter { idx ->
                val t = tokens[idx]
                t !in STOP_SIGNS && t.length >= 3
            }
            if (cleanIndices.size >= 2) {
                val hideIdx = if (cleanIndices.size >= 4 && i % 2 == 1) {
                    cleanIndices[cleanIndices.size / 2]
                } else {
                    cleanIndices.last()
                }
                val answer = tokens[hideIdx]
                val masked = tokens.mapIndexed { idx, w -> if (idx == hideIdx) "______" else w }.joinToString(" ")
                val distractors = (allCleanWords.filter { it != answer }.shuffled(rng) +
                    fallbackDistractors.filter { it != answer })
                    .distinct()
                    .take(2)
                val options = (listOf(answer) + distractors).shuffled(rng)

                missingQuestions.add(
                    TasmiQuizQuestion(
                        id = "miss_${ayah.surahNumber}_${ayah.ayahNumber}",
                        type = TasmiQuestionType.MISSING_WORD,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        promptTitleArabic = "أكمل الكلمة الغائبة (الآية ${ayah.ayahNumber}):",
                        promptText = masked,
                        expectedAnswer = answer,
                        options = options
                    )
                )

                val cleanNorm = normalizeArabicForTasmi(answer)
                val firstCharHint = cleanNorm.firstOrNull()?.toString().orEmpty()
                dictationQuestions.add(
                    TasmiQuizQuestion(
                        id = "dict_${ayah.surahNumber}_${ayah.ayahNumber}",
                        type = TasmiQuestionType.DICTATION_TYPING,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        promptTitleArabic = "اكتب الكلمة المفقودة من حفظك (الآية ${ayah.ayahNumber}):",
                        promptText = masked,
                        expectedAnswer = answer,
                        hintArabic = "تلميح: تبدأ بحرف «$firstCharHint» وتتكون من ${cleanNorm.length} أحرف"
                    )
                )
            }

            if (i + 1 < ayahs.size && ayahs.size >= 3) {
                val nextAyah = ayahs[i + 1]
                val nextOpening = nextAyah.textArabic.trim()
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                    .take(5)
                    .joinToString(" ")
                val otherOpenings = ayahs
                    .filter { it.ayahNumber != ayah.ayahNumber && it.ayahNumber != nextAyah.ayahNumber }
                    .shuffled(rng)
                    .map { other ->
                        other.textArabic.trim()
                            .split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(5)
                            .joinToString(" ")
                    }
                    .distinct()
                    .filter { it != nextOpening }
                    .take(2)
                if (nextOpening.isNotBlank() && otherOpenings.size == 2) {
                    nextAyahQuestions.add(
                        TasmiQuizQuestion(
                            id = "next_${ayah.surahNumber}_${ayah.ayahNumber}",
                            type = TasmiQuestionType.NEXT_AYAH,
                            surahNumber = ayah.surahNumber,
                            ayahNumber = ayah.ayahNumber,
                            promptTitleArabic = "ما الآية التالية مباشرة بعد الآية ${ayah.ayahNumber}؟",
                            promptText = ayah.textArabic,
                            expectedAnswer = nextOpening,
                            options = (listOf(nextOpening) + otherOpenings).shuffled(rng)
                        )
                    )
                }
            }
        }

        val combined = when (filterType) {
            TasmiQuestionType.MISSING_WORD -> missingQuestions
            TasmiQuestionType.NEXT_AYAH -> nextAyahQuestions
            TasmiQuestionType.DICTATION_TYPING -> dictationQuestions
            TasmiQuestionType.ALL -> {
                val maxLen = maxOf(missingQuestions.size, nextAyahQuestions.size, dictationQuestions.size)
                buildList {
                    for (idx in 0 until maxLen) {
                        missingQuestions.getOrNull(idx)?.let(::add)
                        nextAyahQuestions.getOrNull(idx)?.let(::add)
                        dictationQuestions.getOrNull(idx)?.let(::add)
                    }
                }
            }
        }
        return combined.take(10)
    }
}
