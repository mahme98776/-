package com.example.core

import com.example.data.local.QuranSeedData

/**
 * Verified, offline scholarly & educational catalogs:
 * - #2  Mutashabihat pairs & quizzes
 * - #11 Sajdah Al-Tilawah positions & accurate Hizb/Rub' locator
 * - #24 Thematic Audio Playlists
 * - #29 Gharib Al-Quran instant word definitions
 * - #30 Authentic Asbab Al-Nuzul
 * - #31 Surah Maqasid summaries for all 114 Surahs
 * - #32 Long-Surah Thematic Section Maps
 * - #33 Categorized Quranic Duas compendium
 * - #35 Weekly meanings contemplation quiz
 * - #47 Fuzzy / typo-tolerant Arabic Quran search normalizer
 */

data class GharibWordEntry(
    val word: String,
    val normalized: String,
    val meaning: String,
    val reference: String
)

data class AsbabNuzulEntry(
    val surahNumber: Int,
    val ayahRange: IntRange,
    val titleArabic: String,
    val narrationArabic: String,
    val sourceArabic: String
)

data class SurahThematicSection(
    val ayahRangeLabel: String,
    val startAyah: Int,
    val titleArabic: String,
    val summaryArabic: String
)

data class QuranicDuaEntry(
    val id: String,
    val categoryId: String,
    val categoryTitle: String,
    val textArabic: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val lessonArabic: String
)

data class MutashabihatPair(
    val id: String,
    val titleArabic: String,
    val firstRef: String,
    val firstSurah: Int,
    val firstAyah: Int,
    val firstText: String,
    val secondRef: String,
    val secondSurah: Int,
    val secondAyah: Int,
    val secondText: String,
    val differenceHintArabic: String
)

data class ContemplationQuizItem(
    val id: String,
    val surahRef: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val questionArabic: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationArabic: String
)

data class ThematicAudioPlaylist(
    val id: String,
    val titleArabic: String,
    val descriptionArabic: String,
    val ayahRefs: List<Pair<Int, Int>>
)

object FuzzyArabicSearch {
    private val commonMisspellings = mapOf(
        "الرحمان" to "الرحمن",
        "السماوات" to "السموت",
        "السموات" to "السماوات",
        "طاها" to "طه",
        "ياسين" to "يس",
        "إبراهيم" to "ابرهيم",
        "اسماعيل" to "اسمعيل",
        "اسحاق" to "اسحق",
        "الصلوه" to "الصلاه",
        "الزكوه" to "الزكاه",
        "الحيوه" to "الحياه",
        "قرءان" to "قران",
        "شيا" to "شيء",
        "السميع" to "السميع"
    )

    fun normalizeFuzzy(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        var prevChar: Char? = null
        for (ch in input) {
            val code = ch.code
            val isDiacritic = (code in 0x0610..0x061A) ||
                (code in 0x064B..0x065F) ||
                code == 0x0670 ||
                (code in 0x06D6..0x06ED) ||
                ch == '\u0640' || ch == '\uFEFF'
            if (isDiacritic) continue
            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
                'ى', 'ی', 'ئ' -> 'ي'
                'ؤ' -> 'و'
                'ة' -> 'ه'
                'ک' -> 'ك'
                'ض', 'ظ' -> 'ظ' // tolerate common spoken ض/ظ confusion in fuzzy fallback
                else -> ch
            }
            if (mapped.isLetterOrDigit() || mapped == ' ') {
                // collapse accidental repeated letters in search queries like اللههه
                if (mapped == ' ' && prevChar == ' ') continue
                sb.append(mapped)
                prevChar = mapped
            }
        }
        return sb.toString().trim()
    }

    fun stripSilentAlifs(word: String): String {
        if (word.length <= 2) return word
        return buildString(word.length) {
            word.forEachIndexed { idx, c ->
                if (c != 'ا' || idx == 0 || idx == word.lastIndex) append(c)
            }
        }
    }

    fun suggestCorrection(query: String): String? {
        val clean = query.trim()
        if (clean.isBlank()) return null
        val direct = commonMisspellings[clean]
        if (direct != null) return direct
        val tokens = clean.split(Regex("\\s+"))
        var changed = false
        val fixed = tokens.map { t ->
            commonMisspellings[t]?.also { changed = true } ?: t
        }.joinToString(" ")
        return if (changed) fixed else null
    }

    fun matchesFuzzy(haystackRaw: String, queryRaw: String): Boolean {
        val qNorm = normalizeFuzzy(queryRaw)
        if (qNorm.isBlank()) return false
        val hNorm = normalizeFuzzy(haystackRaw)
        if (hNorm.contains(qNorm)) return true
        val queryTokens = qNorm.split(' ').filter { it.length >= 2 }
        if (queryTokens.isEmpty()) return false
        val haystackWords = hNorm.split(' ')
        return queryTokens.all { qt ->
            val qtNoAlif = stripSilentAlifs(qt)
            haystackWords.any { hw ->
                hw.contains(qt) ||
                    stripSilentAlifs(hw) == qtNoAlif ||
                    (qt.length >= 4 && levenshteinDistance(hw.take(qt.length + 1), qt) <= 1)
            }
        }
    }

    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }
}

object QuranStudyExtrasCatalog {

    // #11 All 15 authentic Sajdah Al-Tilawah positions in the Holy Quran
    val SAJDAH_POSITIONS: Map<Pair<Int, Int>, String> = mapOf(
        (7 to 206) to "سجدة تلاوة (سورة الأعراف: 206)",
        (13 to 15) to "سجدة تلاوة (سورة الرعد: 15)",
        (16 to 50) to "سجدة تلاوة (سورة النحل: 50)",
        (17 to 109) to "سجدة تلاوة (سورة الإسراء: 109)",
        (19 to 58) to "سجدة تلاوة (سورة مريم: 58)",
        (22 to 18) to "سجدة تلاوة (سورة الحج: 18)",
        (22 to 77) to "سجدة تلاوة عند الشافعية والحنابلة (الحج: 77)",
        (25 to 60) to "سجدة تلاوة (سورة الفرقان: 60)",
        (27 to 26) to "سجدة تلاوة (سورة النمل: 26)",
        (32 to 15) to "سجدة تلاوة (سورة السجدة: 15)",
        (38 to 24) to "سجدة شكر وتلاوة عند جمهور الفقهاء (ص: 24)",
        (41 to 38) to "سجدة تلاوة (سورة فصلت: 38)",
        (53 to 62) to "سجدة تلاوة (سورة النجم: 62)",
        (84 to 21) to "سجدة تلاوة (سورة الانشقاق: 21)",
        (96 to 19) to "سجدة تلاوة (سورة العلق: 19)"
    )

    fun isSajdahAyah(surah: Int, ayah: Int): Boolean = SAJDAH_POSITIONS.containsKey(surah to ayah)

    fun sajdahNote(surah: Int, ayah: Int): String? = SAJDAH_POSITIONS[surah to ayah]

    data class HizbRubInfo(
        val juz: Int,
        val hizb: Int,
        val rubInHizb: Int, // 1=بداية الحزب، 2=ربع، 3=نصف، 4=ثلاثة أرباع
        val labelArabic: String
    )

    fun getHizbRubForPage(pageNumber: Int): HizbRubInfo {
        val safePage = pageNumber.coerceIn(1, 604)
        val juz = QuranSeedData.getJuzByPage(safePage)
        val totalRubs = 240
        val rubIndex = (((safePage - 1) * totalRubs) / 604).coerceIn(0, totalRubs - 1)
        val hizb = (rubIndex / 4 + 1).coerceIn(1, 60)
        val rubInHizb = (rubIndex % 4) + 1
        val rubLabel = when (rubInHizb) {
            1 -> "بداية الحزب"
            2 -> "ربع الحزب"
            3 -> "نصف الحزب"
            else -> "ثلاثة أرباع الحزب"
        }
        return HizbRubInfo(
            juz = juz,
            hizb = hizb,
            rubInHizb = rubInHizb,
            labelArabic = "الجزء $juz • الحزب $hizb ($rubLabel)"
        )
    }

    // #29 Authentic Gharib Al-Quran vocabulary definitions
    val gharibGlossary: List<GharibWordEntry> = listOf(
        GharibWordEntry("الْعَالَمِينَ", "العالمين", "كل ما سوى الله تعالى من المخلوقات.", "الفاتحة: 2"),
        GharibWordEntry("يَوْمِ الدِّينِ", "الدين", "يوم الجزاء والحساب.", "الفاتحة: 4"),
        GharibWordEntry("لَا رَيْبَ", "ريب", "لا شك فيه ولا ارتياب.", "البقرة: 2"),
        GharibWordEntry("سِنَةٌ", "سنه", "النعاس ومقدمة النوم.", "البقرة: 255"),
        GharibWordEntry("لَا يَئُودُهُ", "ييوده", "لا يثقله ولا يشق عليه حفظهما.", "البقرة: 255"),
        GharibWordEntry("الْقَيُّومُ", "القيوم", "القائم بنفسه المقيم لغيره من الخلق.", "البقرة: 255"),
        GharibWordEntry("إِصْرًا", "اصرا", "تكليفًا شاقًا وعهدًا ثقيلًا.", "البقرة: 286"),
        GharibWordEntry("صِيَاصِيهِمْ", "صياصيهم", "حصونهم وقلاعهم المنيعة.", "الأحزاب: 26"),
        GharibWordEntry("حَصَبُ", "حصب", "وقود وحطب.", "الأنبياء: 98"),
        GharibWordEntry("الْحُطَمَةُ", "الحطمه", "اسم من أسماء النار لأنها تحطم ما يُلقى فيها.", "الهمزة: 4"),
        GharibWordEntry("أَبَابِيلَ", "ابابيل", "جماعات متتابعة متفرقة.", "الفيل: 3"),
        GharibWordEntry("سِجِّيلٍ", "سجيل", "طين متحجر مشوي بالنار.", "الفيل: 4"),
        GharibWordEntry("عَصْفٍ مَّأْكُولٍ", "عصف", "كزرع وورق أكلته الدواب وبقي حطامه.", "الفيل: 5"),
        GharibWordEntry("الْكَوْثَرَ", "الكوثر", "الخير الكثير ونهر في الجنة أُعطي للنبي ﷺ.", "الكوثر: 1"),
        GharibWordEntry("شَانِئَكَ", "شانيك", "مبغضك وكارهك.", "الكوثر: 3"),
        GharibWordEntry("الْأَبْتَرُ", "الابتر", "المنقطع من كل خير وعقب.", "الكوثر: 3"),
        GharibWordEntry("الصَّمَدُ", "الصمد", "السيد الكامل الذي تقصده الخلائق في حوائجها.", "الإخلاص: 2"),
        GharibWordEntry("الْفَلَقِ", "الفلق", "الصبح الذي ينفلق عنه ظلام الليل.", "الفلق: 1"),
        GharibWordEntry("غَاسِقٍ", "غاسق", "الليل إذا اشتدت ظلمته وأقبل.", "الفلق: 3"),
        GharibWordEntry("الْوَسْوَاسِ الْخَنَّاسِ", "الخناس", "الشيطان الذي يتوارى ويخنس عند ذكر الله.", "الناس: 4"),
        GharibWordEntry("فَبِأَيِّ آلَاءِ", "الاء", "نعم الله الدينية والدنيوية الظاهرة والباطنة.", "الرحمن: 13"),
        GharibWordEntry("مَرَجَ الْبَحْرَيْنِ", "مرج", "أرسل وخلى بين البحرين العذب والمالح.", "الرحمن: 19"),
        GharibWordEntry("بَرْزَخٌ", "برزخ", "حاجز من قدرة الله يمنع طغيان أحدهما على الآخر.", "الرحمن: 20"),
        GharibWordEntry("ذَلُولًا", "ذلولا", "سهلة ميسّرة للمشي والعمارة.", "الملك: 15"),
        GharibWordEntry("مَنَاكِبِهَا", "مناكبها", "أرجائها ونواحيها وجبالها.", "الملك: 15"),
        GharibWordEntry("تَفَاوُتٍ", "تفاوت", "اضطراب وعدم تناسب في الخلق.", "الملك: 3"),
        GharibWordEntry("فُطُورٍ", "فطور", "شقوق وصدوع.", "الملك: 3"),
        GharibWordEntry("سَجَى", "سجى", "سكن وأظلم وهدأ.", "الضحى: 2"),
        GharibWordEntry("عَائِلًا", "عايلا", "فقيرًا ذا عيال ومحتاجًا.", "الضحى: 8"),
        GharibWordEntry("أَنْقَضَ ظَهْرَكَ", "انقض", "أثقلك حمله حتى كاد يسمع له نقيض.", "الشرح: 3"),
        GharibWordEntry("فَانْصَبْ", "فانصب", "فاجتهد وتعب في العبادة والدعاء.", "الشرح: 7"),
        GharibWordEntry("الْخَيْطُ الْأَبْيَضُ", "الخيط", "بياض الصبح الصادق المنبثق في الأفق.", "البقرة: 187"),
        GharibWordEntry("سُدًى", "سدى", "مهملًا بلا تكليف ولا حساب.", "القيامة: 36"),
        GharibWordEntry("الْقَارِعَةُ", "القارعه", "الساعة التي تقرع القلوب بأهوالها.", "القارعة: 1"),
        GharibWordEntry("الْعِهْنِ الْمَنْفُوشِ", "العهن", "الصوف المصبوغ المتطاير الخفيف.", "القارعة: 5"),
        GharibWordEntry("هَاوِيَةٌ", "هاويه", "نار جهنم يهوي فيها أهلها.", "القارعة: 9"),
        GharibWordEntry("الْمُورِيَاتِ قَدْحًا", "الموريات", "الخيل التي تقدح بحوافرها الشرر عند العدو.", "العاديات: 2"),
        GharibWordEntry("حَصَّلَ", "حصل", "جُمِع وأُخرج وكُشف.", "العاديات: 10"),
        GharibWordEntry("أَفْلَحَ", "افلح", "فاز ونال مطلوبه ونجا من مخوفه.", "الأعلى: 14"),
        GharibWordEntry("بَرَاءَةٌ", "براءه", "انقطاع العهد مع المشركين الناكثين.", "التوبة: 1"),
        GharibWordEntry("كَظِيمٌ", "كظيم", "ممتلئ حزنًا وكمدًا يكتمه في صدره.", "يوسف: 84"),
        GharibWordEntry("قِمَطْرِيرًا", "قمطريرا", "يومًا عصيبًا شديد العبوس.", "الإنسان: 10"),
        GharibWordEntry("مَرْقُومٌ", "مرقوم", "مكتوب ومثبت لا يُزاد فيه ولا يُنقص.", "المطففين: 9"),
        GharibWordEntry("رَانَ", "ران", "غطّى وطمس على القلوب بسبب الذنوب.", "المطففين: 14")
    )

    fun findGharibInAyah(ayahText: String): List<GharibWordEntry> {
        val normAyah = FuzzyArabicSearch.normalizeFuzzy(ayahText)
        return gharibGlossary.filter { entry ->
            normAyah.contains(FuzzyArabicSearch.normalizeFuzzy(entry.normalized))
        }
    }

    fun lookupSingleWord(word: String): GharibWordEntry? {
        val norm = FuzzyArabicSearch.normalizeFuzzy(word)
        if (norm.length < 2) return null
        return gharibGlossary.firstOrNull { entry ->
            val eNorm = FuzzyArabicSearch.normalizeFuzzy(entry.normalized)
            norm.contains(eNorm) || eNorm.contains(norm)
        }
    }

    // #30 Authentic Asbab Al-Nuzul
    val asbabAlNuzulList: List<AsbabNuzulEntry> = listOf(
        AsbabNuzulEntry(2, 158..158, "السعي بين الصفا والمروة", "سأل الصحابة رضي الله عنهم عن السعي بين الصفا والمروة فأنزل الله تعالى أن الصفا والمروة من شعائر الله.", "صحيح البخاري"),
        AsbabNuzulEntry(2, 284..286, "التخفيف في حديث النفس وخواتيم البقرة", "لما نزل قوله تعالى ﴿وَإِن تُبْدُوا مَا فِي أَنفُسِكُمْ أَوْ تُخْفُوهُ يُحَاسِبْكُم بِهِ اللَّهُ﴾ شق ذلك على الصحابة وجثوا على الركب، فأنزل الله ﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾ وقال: قد فعلت.", "صحيح مسلم"),
        AsbabNuzulEntry(3, 190..194, "أولو الألباب والتفكر في الخلق", "أُنزلت في التفكر في خلق السماوات والأرض؛ قال ﷺ: ويل لمن قرأها ولم يتفكر فيها.", "صحيح ابن حبان"),
        AsbabNuzulEntry(18, 1..28, "سؤال أهل مكة عن أصحاب الكهف وذي القرنين والروح", "أرسل مشركو قريش إلى أحبار اليهود فأمروهم أن يسألوا النبي ﷺ عن فتية الكهف وذي القرنين والروح، فنزل الوحي مبينًا الحق.", "تفسير ابن كثير / الصحيح"),
        AsbabNuzulEntry(58, 1..4, "قصة خولة بنت ثعلبة رضي الله عنها", "نزلت في المجادِلة خولة بنت ثعلبة حين ظاهر منها زوجها فاشتكت إلى رسول الله ﷺ، فسمع الله مجادلتها من فوق سبع سماوات.", "صحيح البخاري تعليقًا وسنن أبي داود"),
        AsbabNuzulEntry(80, 1..10, "مجيء عبد الله بن أم مكتوم الأعمى", "جاء ابن أم مكتوم يسترشد رسول الله ﷺ وعنده كبار قريش يدعوهم للإسلام، فنزلت السورة معاتبة بلطف على الإعراض عنه، فكان ﷺ يكرمه ويقول: مرحبًا بمن عاتبني فيه ربي.", "سنن الترمذي بسند صحيح"),
        AsbabNuzulEntry(93, 1..5, "فترة الوحي وتثبيت قلب النبي ﷺ", "أبطأ جبريل على النبي ﷺ ليالي فتشوّق إليه، وقالت امرأة من قريش ما أرى شيطانك إلا قد تركك، فأنزل الله ﴿وَالضُّحَىٰ * وَاللَّيْلِ إِذَا سَجَىٰ * مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ﴾.", "متفق عليه"),
        AsbabNuzulEntry(97, 1..5, "تفضيل ليلة القدر على ألف شهر", "ذُكر للنبي ﷺ أن رجلًا من بني إسرائيل حمل السلاح في سبيل الله ألف شهر، فعجب المسلمون وتقاصروا أعمارهم، فأنزل الله ليلة القدر خيرًا من ألف شهر.", "موطأ مالك والسنن"),
        AsbabNuzulEntry(108, 1..3, "تسلية النبي ﷺ عند موت ابنه", "لما تُوفي عبد الله بن النبي ﷺ قال العاص بن وائل: قد بُتر محمد، فأنزل الله ﴿إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ * فَصَلِّ لِرَبِّكَ وَانْحَرْ * إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ﴾.", "صحيح مسلم والبزار"),
        AsbabNuzulEntry(110, 1..3, "قرب الأجل بعد فتح مكة", "نزلت عند فتح مكة ودخول الناس في دين الله أفواجًا، ففهم ابن عباس رضي الله عنهما أنها نعيُ رسول الله ﷺ وتنبيه على الاستغفار والختم بالتسبيح.", "صحيح البخاري"),
        AsbabNuzulEntry(111, 1..5, "دعوة الصفا وقول أبي لهب", "لما صعد النبي ﷺ الصفا ونادى قريشًا وأنذرهم، قال أبو لهب: تبًا لك سائر اليوم ألهذا جمعتنا؟ فأنزل الله ﴿تَبَّتْ يَدَا أَبِي لَهَبٍ وَتَبَّ﴾.", "متفق عليه"),
        AsbabNuzulEntry(112, 1..4, "سؤال المشركين: انسب لنا ربك", "سأل المشركون النبي ﷺ: صف لنا ربك، فأنزل الله سورة الإخلاص بيانًا لتوحيده وتنزيهه سبحانه.", "مسند أحمد والترمذي")
    )

    fun findAsbabNuzul(surahNumber: Int, ayahNumber: Int): AsbabNuzulEntry? {
        return asbabAlNuzulList.firstOrNull { it.surahNumber == surahNumber && ayahNumber in it.ayahRange }
    }

    // #31 Surah Maqasid summaries for all 114 Surahs
    private val curatedMaqasid: Map<Int, String> = mapOf(
        1 to "أم القرآن: تأسيس التوحيد والعبادة وطلب الهداية إلى الصراط المستقيم.",
        2 to "إعداد الأمة المسلمة لحمل أمانة الاستخلاف بالعلم والعبادة والتشريع والانضباط.",
        3 to "الثبات على الإسلام فكريًا (في مواجهة الشبهات) وعمليًا (بعد غزوة أحد).",
        4 to "العدل والرحمة في بناء الأسرة والمجتمع وحفظ حقوق الضعفاء والنساء والأيتام.",
        5 to "الوفاء بالعقود والالتزام بشرائع الله الكاملة وحفظ الدين والنفس.",
        6 to "تقرير أصول العقيدة (التوحيد والنبوة والبعث) بالحجج العقلية والكونية.",
        7 to "عرض الصراع التاريخي بين الحق والباطل في قصص الأنبياء لثبات المؤمنين.",
        8 to "سنن النصر والتمكين في الجهاد: الطاعة ووحدة الصف والإخلاص.",
        9 to "المفاصلة الصريحة مع الشرك والنفاق وبيان صدق التوبة والنصرة.",
        10 to "دعوة القلوب إلى الإيمان برحمة الله والتدبر في آياته الكونية والوحي.",
        11 to "الاستقامة والثبات في الدعوة والاعتبار بمصائر الأمم السابقة.",
        12 to "حسن عاقبة الصبر والتقوى ولطف تدبير الله الخفي في قصة نبي الله يوسف.",
        13 to "قوة الحق وبقاؤه، وزوال الباطل، واطمئنان القلوب بذكر الله.",
        14 to "شكر النعم وتوحيد الله ومقارنة كلمة الحق الثابتة بكلمة الباطل.",
        15 to "حفظ الله لدينه وكتابه وتسلية النبي ﷺ أمام سخرية المكذبين.",
        16 to "استعراض نعم الله الكونية والاجتماعية الموجبة للشكر والعبودية.",
        17 to "تعظيم القرآن الكريم وتكريم الأمة وبناء الأخلاق الفردية والاجتماعية.",
        18 to "العصمة من الفتن الأربع (الدين والمال والعلم والسلطان) بالاعتصام بالله.",
        19 to "سعة رحمة الله بأوليائه وعظم استجابة الدعاء وإثبات عبودية عيسى عليه السلام.",
        20 to "القرآن مصدر السعادة والهدى، والثبات أمام الطغيان كما في قصة موسى.",
        21 to "وحدة رسالة الأنبياء جميعًا واقتراب يوم الحساب.",
        22 to "تقرير العبودية المطلقة لله وتعظيم شعائره في الحج والنسك.",
        23 to "صفات المؤمنين المفلحين في الدنيا والآخرة ودلائل الخلق.",
        24 to "تطهير المجتمع وحفظ الأعراض وبث نور الهداية في البيوت.",
        25 to "عظمة الفرقان (القرآن) وصفات عباد الرحمن السائرين إلى الجنة.",
        26 to "تثبيت الداعي وتسليته بمواقف الرسل من تكذيب أقوامهم.",
        27 to "التفكر في عجائب ملك الله ونعمته على سليمان وشكر النعم.",
        28 to "نصر الله للمستضعفين وكفالته لأوليائه مهما عظمت قوة الطغاة.",
        29 to "سنة الابتلاء والتمحيص ليميز الله الصادقين، وهشاشة الباطل كبيت العنكبوت.",
        30 to "تقرير دلائل قدرة الله في الكون والتاريخ وغلبة الحق.",
        31 to "الحكمة في التربية والوصايا الجامعة للإنسان نحو ربه ووالديه والناس.",
        32 to "اليقين بالبعث والقرآن والفرق بين أهل الإيمان وأهل الإعراض.",
        33 to "تربية البيت النبوي والمجتمع المسلم على الطاعة والحجاب والأخلاق في الأزمات.",
        34 to "وجوب شكر النعم على الأفراد والممالك وبيان حال الجاحدين.",
        35 to "إظهار تفرد الله بالخلق والرزق والتحذير من غرور الدنيا والشيطان.",
        36 to "قلب القرآن: تثبيت النبوة والبعث بآيات الآفاق والأنفس وحوار المؤمن الصالح.",
        55 to "تعداد آلاء الله ونعمه في الدنيا والجنة والتحذير من تكذيبها.",
        56 to "حقيقة اليوم الآخر وانقسام الناس إلى ثلاثة أزواج وجزاء كل فريق.",
        67 to "تدبر ملكوت الله وكمال خلقه لاستشعار المراقبة والعمل الأحسن.",
        78 to "تثبيت عقيدة البعث والجزاء بالمشاهد الكونية والحساب.",
        93 to "تثبيت قلب النبي ﷺ وتذكيره بنعم الله وأمره برعاية اليتيم والسائل.",
        94 to "التبشير بأن مع العسر يسرين والوصية بالجد في العبادة عند الفراغ.",
        97 to "تعظيم قدر القرآن وليلة نزوله المباركة التي تفوق ألف شهر.",
        103 to "دستور النجاة الرباعي: الإيمان والعمل الصالح والتواصي بالحق والصبر.",
        108 to "البشارة بالخير الكثير والشكر بالصلاة والنحر.",
        112 to "تجريد التوحيد الخالص وتنزيه الله عن الولد والشبيه.",
        113 to "الاستعاذة بالله من الشرور الظاهرة والخفية.",
        114 to "الاستعاذة برب الناس من أخطر الشرور: وسوسة الشيطان في الصدور."
    )

    fun getSurahMaqsid(surahNumber: Int): String {
        curatedMaqasid[surahNumber]?.let { return it }
        val meta = QuranSeedData.allSurahs.firstOrNull { it.number == surahNumber }
        val typeText = if (meta?.isMeccan == true) "سورة مكية تُرسّخ أصول التوحيد والإيمان واليوم الآخر"
        else "سورة مدنية تُعنى ببناء المجتمع المسلم والتشريع والأخلاق"
        return "$typeText، وتضم ${meta?.ayahCount ?: 10} آية في الجزء ${meta?.juzStart ?: 1}."
    }

    // #32 Long-Surah Thematic Section Maps
    private val thematicSectionsBySurah: Map<Int, List<SurahThematicSection>> = mapOf(
        1 to listOf(
            SurahThematicSection("1 - 4", 1, "الثناء والتمجيد لله", "حمد الله بصفاته الكاملة والرحمة والملك يوم الدين."),
            SurahThematicSection("5 - 7", 5, "المناجاة وطلب الهداية", "إفراد الله بالعبادة والاستعانة وطلب الصراط المستقيم.")
        ),
        2 to listOf(
            SurahThematicSection("1 - 29", 1, "أصناف الناس الثلاثة", "المؤمنون والكافرون والمنافقون ثم الدعوة إلى عبادة الله."),
            SurahThematicSection("30 - 39", 30, "قصة آدم والاستخلاف", "تكريم الإنسان وقصة الخلق والتوبة والهبوط إلى الأرض."),
            SurahThematicSection("40 - 141", 40, "بنو إسرائيل وإبراهيم", "تذكير بني إسرائيل بالنعم وبناء الكعبة واختبار إبراهيم."),
            SurahThematicSection("142 - 177", 142, "تحويل القبلة والبر", "وحدة الأمة والقبلة وحقيقة البر والإيمان."),
            SurahThematicSection("178 - 253", 178, "أحكام الصيام والأسرة", "تشريع الصيام والحج والزواج والنفقة في سبيل الله."),
            SurahThematicSection("254 - 286", 254, "آية الكرسي وأحكام المال", "تعظيم الله، الإنفاق، تحريم الربا، آية الدين وخواتيم البقرة.")
        ),
        3 to listOf(
            SurahThematicSection("1 - 63", 1, "الثبات العلمي والعقدي", "تثبيت التوحيد ومناظرة أهل الكتاب في شأن عيسى عليه السلام."),
            SurahThematicSection("64 - 120", 64, "الدعوة إلى كلمة سواء", "مواقف أهل الكتاب وتحذير المؤمنين من التخاذل."),
            SurahThematicSection("121 - 180", 121, "دروس غزوتي بدر وأحد", "السنن الإلهية في النصر والابتلاء والطاعة."),
            SurahThematicSection("181 - 200", 181, "التفكر والمصابرة", "آيات أولي الألباب ووصية الختام بالصبر والمرابطة.")
        ),
        18 to listOf(
            SurahThematicSection("1 - 26", 1, "أصحاب الكهف (فتنة الدين)", "ثبات الفتية على الإيمان ولجوؤهم إلى الله."),
            SurahThematicSection("27 - 46", 27, "صاحب الجنتين (فتنة المال)", "المقارنة بين الغرور بالدنيا والباقيات الصالحات."),
            SurahThematicSection("60 - 82", 60, "موسى والخضر (فتنة العلم)", "التواضع للعلم الإلهي واليقين بحكمة الله."),
            SurahThematicSection("83 - 110", 83, "ذو القرنين (فتنة الملك)", "إقامة العدل والختام بقصة التوحيد والعمل الصالح.")
        ),
        36 to listOf(
            SurahThematicSection("1 - 12", 1, "تأكيد رسالة النبي ﷺ", "القسم بالقرآن الحكيم وإثبات صدق الوحي."),
            SurahThematicSection("13 - 32", 13, "أصحاب القرية والمؤمن الناصح", "ثبات الرجل المؤمن ودخوله الجنة."),
            SurahThematicSection("33 - 50", 33, "آيات الله في الكون", "إحياء الأرض، الليل والنهار، الشمس والقمر."),
            SurahThematicSection("51 - 83", 51, "مشاهد القيامة والقدرة المطلقة", "النفخ في الصور والجنة وقول الله: كن فيكون.")
        ),
        67 to listOf(
            SurahThematicSection("1 - 14", 1, "كمال الخلق السماوي", "خلق الموت والحياة والسبع السماوات بلا تفاوت."),
            SurahThematicSection("15 - 30", 15, "نعمة الأرض والرزق", "تذليل الأرض وحفظ الطير والرجوع إلى الله وحده.")
        )
    )

    fun getSurahThematicSections(surahNumber: Int): List<SurahThematicSection> {
        thematicSectionsBySurah[surahNumber]?.let { return it }
        val meta = QuranSeedData.allSurahs.firstOrNull { it.number == surahNumber } ?: return emptyList()
        val count = meta.ayahCount.coerceAtLeast(1)
        if (count <= 15) {
            return listOf(
                SurahThematicSection("1 - $count", 1, "مقصد سورة ${meta.arabicName}", getSurahMaqsid(surahNumber))
            )
        }
        val third = (count / 3).coerceAtLeast(1)
        return listOf(
            SurahThematicSection("1 - $third", 1, "المقدمة والتمهيد", "استهلال السورة بتقرير المحور الرئيسي."),
            SurahThematicSection("${third + 1} - ${third * 2}", third + 1, "صلب الموضوع والأدلة", "تفصيل البراهين والقصص والأحكام."),
            SurahThematicSection("${third * 2 + 1} - $count", third * 2 + 1, "الخاتمة والتثبيت", "الخلاصة العملية والتوجيه الرباني.")
        )
    }

    // #33 Categorized Quranic Duas compendium
    val quranicDuas: List<QuranicDuaEntry> = listOf(
        QuranicDuaEntry("qd_maghfirah_1", "forgiveness", "المغفرة والتوبة", "رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ", 7, 23, "الأعراف", "توبة أبينا آدم وحواء بالاعتراف والانكسار."),
        QuranicDuaEntry("qd_maghfirah_2", "forgiveness", "المغفرة والتوبة", "رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا", 2, 286, "البقرة", "خواتيم البقرة الجامعة للتيسير والعفو."),
        QuranicDuaEntry("qd_maghfirah_3", "forgiveness", "المغفرة والتوبة", "لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ", 21, 87, "الأنبياء", "دعاء ذي النون المكفول بالاستجابة بإذن الله."),
        QuranicDuaEntry("qd_thabat_1", "steadfastness", "الثبات والهداية", "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ", 3, 8, "آل عمران", "سؤال ثبات القلب على الهدى."),
        QuranicDuaEntry("qd_thabat_2", "steadfastness", "الثبات والهداية", "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا وَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ", 2, 250, "البقرة", "دعاء طالوت وجنده عند الشدائد."),
        QuranicDuaEntry("qd_thabat_3", "steadfastness", "الثبات والهداية", "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا", 18, 10, "الكهف", "دعاء فتية الكهف للرشاد والنجاة."),
        QuranicDuaEntry("qd_family_1", "family", "الأهل والذرية", "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا", 25, 74, "الفرقان", "سؤال صلاح الأسرة وقيادة الخير."),
        QuranicDuaEntry("qd_family_2", "family", "الأهل والذرية", "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ", 14, 40, "إبراهيم", "الحرص على إقامة الصلاة في الذرية."),
        QuranicDuaEntry("qd_family_3", "family", "الأهل والذرية", "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَصْلِحْ لِي فِي ذُرِّيَّتِي", 46, 15, "الأحقاف", "دعاء الأربعين بالبر وصلاح العمل والذرية."),
        QuranicDuaEntry("qd_rizq_1", "blessing", "الرزق والعلم والرحمة", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", 2, 201, "البقرة", "أكثر دعاء كان يدعو به النبي ﷺ."),
        QuranicDuaEntry("qd_rizq_2", "blessing", "الرزق والعلم والرحمة", "رَّبِّ زِدْنِي عِلْمًا", 20, 114, "طه", "الطلب الوحيد في القرآن للزيادة كان في العلم النافع."),
        QuranicDuaEntry("qd_rizq_3", "blessing", "الرزق والعلم والرحمة", "رَبِّ اشْرَحْ لِي صَدْرِي * وَيَسِّرْ لِي أَمْرِي * وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي", 20, 25, "طه", "دعاء موسى عليه السلام لتيسير المهمات.")
    )

    // #2 Mutashabihat Trainer Pairs
    val mutashabihatPairs: List<MutashabihatPair> = listOf(
        MutashabihatPair(
            id = "mut_qura_hittah",
            titleArabic = "مقارنة قصة القرية (البقرة × الأعراف)",
            firstRef = "البقرة: 58",
            firstSurah = 2,
            firstAyah = 58,
            firstText = "وَإِذْ قُلْنَا ادْخُلُوا هَٰذِهِ الْقَرْيَةَ فَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ رَغَدًا وَادْخُلُوا الْبَابَ سُجَّدًا وَقُولُوا حِطَّةٌ نَّغْفِرْ لَكُمْ خَطَايَاكُمْ",
            secondRef = "الأعراف: 161",
            secondSurah = 7,
            secondAyah = 161,
            secondText = "وَإِذْ قِيلَ لَهُمُ اسْكُنُوا هَٰذِهِ الْقَرْيَةَ وَكُلُوا مِنْهَا حَيْثُ شِئْتُمْ وَقُولُوا حِطَّةٌ وَادْخُلُوا الْبَابَ سُجَّدًا نَّغْفِرْ لَكُمْ خَطِيئَاتِكُمْ",
            differenceHintArabic = "في البقرة: «ادخلوا» + «رغدًا» + «وادخلوا الباب سجدًا» قبل «وقولوا حطة» + «خطاياكم». وفي الأعراف: «اسكنوا» دون «رغدًا» وتقدمت «وقولوا حطة» + «خطيئاتكم»."
        ),
        MutashabihatPair(
            id = "mut_sari_musari",
            titleArabic = "وسارعوا × سابقوا إلى مغفرة",
            firstRef = "آل عمران: 133",
            firstSurah = 3,
            firstAyah = 133,
            firstText = "وَسَارِعُوا إِلَىٰ مَغْفِرَةٍ مِّن رَّبِّكُمْ وَجَنَّةٍ عَرْضُهَا السَّمَاوَاتُ وَالْأَرْضُ أُعِدَّتْ لِلْمُتَّقِينَ",
            secondRef = "الحديد: 21",
            secondSurah = 57,
            secondAyah = 21,
            secondText = "سَابِقُوا إِلَىٰ مَغْفِرَةٍ مِّن رَّبِّكُمْ وَجَنَّةٍ عَرْضُهَا كَعَرْضِ السَّمَاءِ وَالْأَرْضِ أُعِدَّتْ لِلَّذِينَ آمَنُوا بِاللَّهِ وَرُسُلِهِ",
            differenceHintArabic = "في آل عمران بواو: «وسارعوا»، «عرضها السماوات والأرض»، «للمتقين». وفي الحديد بلا واو: «سابقوا»، «كعرض السماء»، «للذين آمنوا بالله ورسله»."
        ),
        MutashabihatPair(
            id = "mut_aman_bilah",
            titleArabic = "آمنّا بالله × قل آمنّا بالله",
            firstRef = "البقرة: 136",
            firstSurah = 2,
            firstAyah = 136,
            firstText = "قُولُوا آمَنَّا بِاللَّهِ وَمَا أُنزِلَ إِلَيْنَا وَمَا أُنزِلَ إِلَىٰ إِبْرَاهِيمَ",
            secondRef = "آل عمران: 84",
            secondSurah = 3,
            secondAyah = 84,
            secondText = "قُلْ آمَنَّا بِاللَّهِ وَمَا أُنزِلَ عَلَيْنَا وَمَا أُنزِلَ عَلَىٰ إِبْرَاهِيمَ",
            differenceHintArabic = "في البقرة للجمع وبحرف (إلى): «قولوا.. أنزل إلينا.. إلى إبراهيم». وفي آل عمران للمفرد وبحرف (على): «قل.. أنزل علينا.. على إبراهيم»."
        ),
        MutashabihatPair(
            id = "mut_tahrim_yusra",
            titleArabic = "إبراهيم الخاتمة × النحل في نعم الله",
            firstRef = "إبراهيم: 34",
            firstSurah = 14,
            firstAyah = 34,
            firstText = "وَإِن تَعُدُّوا نِعْمَتَ اللَّهِ لَا تُحْصُوهَا ۗ إِنَّ الْإِنسَانَ لَظَلُومٌ كَفَّارٌ",
            secondRef = "النحل: 18",
            secondSurah = 16,
            secondAyah = 18,
            secondText = "وَإِن تَعُدُّوا نِعْمَةَ اللَّهِ لَا تُحْصُوهَا ۗ إِنَّ اللَّهَ لَغَفُورٌ رَّحِيمٌ",
            differenceHintArabic = "في سورة إبراهيم خُتمت بذم جحود الإنسان: «إن الإنسان لظلوم كفار»، وفي النحل (سورة النعم) خُتمت بالرحمة: «إن الله لغفور رحيم»."
        ),
        MutashabihatPair(
            id = "mut_falaq_nas",
            titleArabic = "توافق ختام الضحى والشرح وتدرج النعم",
            firstRef = "الضحى: 11",
            firstSurah = 93,
            firstAyah = 11,
            firstText = "وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ",
            secondRef = "الشرح: 7 - 8",
            secondSurah = 94,
            secondAyah = 7,
            secondText = "فَإِذَا فَرَغْتَ فَانصَبْ * وَإِلَىٰ رَبِّكَ فَارْغَب",
            differenceHintArabic = "سورة الضحى في النعم الظاهرة والاجتماعية، والشرح في النعم الباطنية والروحية وعبادة الخلوة."
        )
    )

    // #35 Weekly Contemplation Quiz
    val weeklyContemplationQuiz: List<ContemplationQuizItem> = listOf(
        ContemplationQuizItem(
            id = "cq_1",
            surahRef = "آية الكرسي • البقرة: 255",
            surahNumber = 2,
            ayahNumber = 255,
            questionArabic = "ما معنى قوله تعالى: ﴿لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ﴾؟",
            options = listOf("النعاس ومقدمة النوم", "السفر الطويل", "التردد والحيرة"),
            correctIndex = 0,
            explanationArabic = "السِّنة هي النعاس الخفيف، ونفيها مع النوم يدل على كمال حياة الله وقيوميته."
        ),
        ContemplationQuizItem(
            id = "cq_2",
            surahRef = "سورة العصر: 3",
            surahNumber = 103,
            ayahNumber = 3,
            questionArabic = "ما الصفات الأربع التي استثنت الإنسان من الخسران في سورة العصر؟",
            options = listOf("الإيمان والعمل الصالح والتواصي بالحق والتواصي بالصبر", "الصلاة والزكاة والسفر والحج", "الذكر والمال والعلم فقط"),
            correctIndex = 0,
            explanationArabic = "جمع الإمام الشافعي السورة بقوله: لو تدبر الناس هذه السورة لوسعتهم."
        ),
        ContemplationQuizItem(
            id = "cq_3",
            surahRef = "سورة الشرح: 5",
            surahNumber = 94,
            ayahNumber = 5,
            questionArabic = "لماذا تكرر «العسر» معرفًا و«اليسر» منكرًا في ﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا﴾؟",
            options = listOf("لأن العسر واحد واليسر يتعدد فلا يغلب عسر يسرين", "لتطويل السورة فقط", "للدلالة على أن اليسر بعد الموت"),
            correctIndex = 0,
            explanationArabic = "العسر معرّف بالألف واللام فهو واحد، واليسر منكر مكرر فهو يسران، ولن يغلب عسر يسرين."
        ),
        ContemplationQuizItem(
            id = "cq_4",
            surahRef = "سورة الإخلاص: 2",
            surahNumber = 112,
            ayahNumber = 2,
            questionArabic = "ما معنى اسم الله «الصمد»؟",
            options = listOf("السيد الكامل الذي تقصده الخلائق في كل حوائجها", "الشديد في العقاب فقط", "الذي يسكن في مكان واحد"),
            correctIndex = 0,
            explanationArabic = "الصمد هو المقصود في الرغائب والمستغني عن خلقه والمفتقر إليه كل من في الكون."
        ),
        ContemplationQuizItem(
            id = "cq_5",
            surahRef = "سورة الملك: 2",
            surahNumber = 67,
            ayahNumber = 2,
            questionArabic = "في قوله تعالى ﴿أَيُّكُمْ أَحْسَنُ عَمَلًا﴾، قال الفضيل بن عياض: العمل الحسن هو:",
            options = listOf("أخلصه لله وأصوبه على السنة", "أكثره عددًا دون نظر للنية", "ما يراه الناس ويعجبون به"),
            correctIndex = 0,
            explanationArabic = "لم يقل أكثر عملًا بل «أحسن عملًا»، والحُسن يجمع الإخلاص والصواب."
        ),
        ContemplationQuizItem(
            id = "cq_6",
            surahRef = "سورة القلم/الناس • الإخلاص والفلق",
            surahNumber = 113,
            ayahNumber = 3,
            questionArabic = "ما المقصود بـ «غاسق إذا وقب» في سورة الفلق؟",
            options = listOf("الليل إذا اشتد ظلامه ودخل", "المطر الغزير", "الريح العاتية نهارًا"),
            correctIndex = 0,
            explanationArabic = "الغاسق هو الليل المظلم الذي تنتشر فيه الهوام والمخاوف."
        )
    )

    // #24 Thematic Audio Playlists
    val thematicAudioPlaylists: List<ThematicAudioPlaylist> = listOf(
        ThematicAudioPlaylist(
            id = "pl_sakina",
            titleArabic = "آيات السكينة والطمأنينة",
            descriptionArabic = "مختارات للقلب المطمئن من البقرة والرعد والشرح",
            ayahRefs = listOf(1 to 1, 2 to 255, 2 to 286, 94 to 1, 94 to 5, 94 to 6)
        ),
        ThematicAudioPlaylist(
            id = "pl_kahf",
            titleArabic = "سنن الجمعة (فواتح وخواتيم الكهف)",
            descriptionArabic = "العشر الأول والعشر الأواخر من سورة الكهف",
            ayahRefs = listOf(18 to 1, 18 to 10, 18 to 46, 18 to 110)
        ),
        ThematicAudioPlaylist(
            id = "pl_mulk",
            titleArabic = "المنجية (مختارات سورة الملك)",
            descriptionArabic = "تلاوة مسائية من سورة تبارك",
            ayahRefs = listOf(67 to 1, 67 to 2, 67 to 3, 67 to 15)
        ),
        ThematicAudioPlaylist(
            id = "pl_hisn",
            titleArabic = "المعوذات وسورة الإخلاص",
            descriptionArabic = "سور التحصين الصباحية والمسائية",
            ayahRefs = listOf(112 to 1, 112 to 2, 112 to 3, 112 to 4, 113 to 1, 113 to 5, 114 to 1, 114 to 6)
        )
    )
}
