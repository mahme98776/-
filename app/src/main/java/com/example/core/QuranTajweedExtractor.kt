package com.example.core

import com.example.ui.theme.tajweedPaletteFor

/**
 * High-accuracy Ayah-level Tajweed rule extractor for Hafs 'an 'Asim in Uthmani Mushaf script.
 * Handles mid-word and cross-word rules cleanly, distinguishes Huruf Muqatta'at Madd Lazim Harfi,
 * Madd Lazim Kalimi (Muthaqqal/Mukhaffaf), Madd Muttasil/Munfasil/Silah Kubra & Sughra/'Iwad/'Arid,
 * accurate Iqlab (exclusively before Ba), Idgham, Ikhfa, Izhar Halqi & Mutlaq,
 * Meem Sakinah, Qalqalah Sughra & Kubra, Lafz al-Jalalah & Raa Tafkheem/Tarqeeq.
 */
internal object QuranTajweedExtractor {

    private val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val heavyLetters = setOf('خ', 'ص', 'ض', 'غ', 'ط', 'ق', 'ظ')
    private val izharHalqiLetters = setOf('ء', 'أ', 'إ', 'آ', 'ؤ', 'ئ', 'ه', 'ع', 'ح', 'غ', 'خ')
    private val hamzaBaseChars = setOf('ء', 'أ', 'إ', 'آ', 'ؤ', 'ئ')
    private val idghamGhunnahLetters = setOf('ي', 'ن', 'م', 'و')
    private val idghamNoGhunnahLetters = setOf('ل', 'ر')
    private val ikhfaLetters = setOf('ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك')
    private val sukunMarks = setOf('\u0652', '\u06E1')
    private val tanweenMarks = setOf('\u064B', '\u064C', '\u064D')
    private val izharMutlaqWords = setOf("دنيا", "بنيان", "قنوان", "صنوان")

    private data class WordCluster(
        val wordIndex: Int,
        val baseChar: Char,
        val text: String
    )

    fun extractRules(
        ayahText: String,
        isNightTheme: Boolean,
        surahNumber: Int = 0,
        ayahNumber: Int = 0
    ): List<AyahTajweedRuleSummary> {
        val rawWords = ayahText.replace("\uFEFF", "").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawWords.isEmpty()) return emptyList()
        val palette = tajweedPaletteFor(isNightTheme)

        val lexicalEntries = rawWords.mapIndexedNotNull { idx, w ->
            if (QuranIrabLexicon.isStandaloneWaqfOrPunctuation(w)) null else idx to w
        }
        if (lexicalEntries.isEmpty()) return emptyList()

        val structuredMarkers = if (surahNumber > 0 && ayahNumber > 0) {
            TajweedRulesRegistry.getStructuredMarkers(surahNumber, ayahNumber)
        } else {
            emptyList()
        }

        val clusters = ArrayList<WordCluster>(ayahText.length)
        lexicalEntries.forEachIndexed { lexIdx, (_, word) ->
            var i = 0
            while (i < word.length) {
                var end = i + 1
                while (end < word.length && isCombiningMark(word[end])) {
                    end++
                }
                val base = word[i]
                val seg = word.substring(i, end)
                val pureTatweel = base == '\u0640' &&
                    !seg.contains('\u0654') &&
                    !seg.contains('\u0655') &&
                    !seg.contains('\u0670') &&
                    !seg.contains('\u0653')
                if (!isQuranStopSymbol(base) && !pureTatweel && base != '\uFEFF') {
                    clusters.add(WordCluster(wordIndex = lexIdx, baseChar = base, text = seg))
                }
                i = end
            }
        }
        if (clusters.isEmpty()) return emptyList()

        val normalizedLexicalWords = lexicalEntries.map { (_, w) ->
            w.replace('\u0671', 'ا')
                .replace('\u0670', 'ا')
                .replace(Regex("[\u0610-\u061A\u064B-\u065F\u06D6-\u06ED\uFEFF\u0640]"), "")
        }

        val maddExamples = linkedSetOf<String>()
        val ghunnahExamples = linkedSetOf<String>()
        val iqlabExamples = linkedSetOf<String>()
        val idghamExamples = linkedSetOf<String>()
        val ikhfaExamples = linkedSetOf<String>()
        val izharExamples = linkedSetOf<String>()
        val meemSakinahExamples = linkedSetOf<String>()
        val qalqalahExamples = linkedSetOf<String>()
        val tafkheemExamples = linkedSetOf<String>()
        val silentExamples = linkedSetOf<String>()

        fun wordAt(lexIdx: Int): String = lexicalEntries[lexIdx].second
        fun isHamza(c: WordCluster): Boolean =
            c.baseChar in hamzaBaseChars || (c.baseChar == '\u0640' && (c.text.contains('\u0654') || c.text.contains('\u0655')))
        fun isIzharFollower(c: WordCluster): Boolean =
            c.baseChar in izharHalqiLetters || (c.baseChar == '\u0640' && (c.text.contains('\u0654') || c.text.contains('\u0655')))

        fun nextCluster(idx: Int, skipCarrier: Boolean = false): Pair<Int, WordCluster>? {
            val curWord = clusters[idx].wordIndex
            var j = idx + 1
            while (j < clusters.size) {
                val c = clusters[j]
                if (c.baseChar == '\u0671' || c.text.contains('\u06DF')) {
                    j++
                    continue
                }
                if (c.baseChar == 'ل' && !c.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0652', '\u06E1', '\u0651') }) {
                    val afterLam = clusters.getOrNull(j + 1)
                    if (afterLam != null && afterLam.wordIndex == c.wordIndex && afterLam.text.contains('\u0651')) {
                        j++
                        continue
                    }
                }
                if (skipCarrier &&
                    c.wordIndex == curWord &&
                    (c.baseChar == 'ا' || c.baseChar == 'ى') &&
                    !c.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u06E1', '\u064B', '\u064C', '\u064D') }
                ) {
                    j++
                    continue
                }
                return j to c
            }
            return null
        }

        val lastClusterIdx = clusters.lastIndex
        val penultimateIdx = clusters.lastIndex - 1

        for (i in clusters.indices) {
            val c = clusters[i]
            val t = c.text
            val base = c.baseChar
            val w = wordAt(c.wordIndex)
            val normW = normalizedLexicalWords[c.wordIndex]
            val lookupW = QuranIrabLexicon.canonicalLookup(w)
            val prev = if (i > 0) clusters[i - 1] else null

            val hasShaddah = t.contains('\u0651')
            val hasSukun = sukunMarks.any { t.contains(it) }
            val hasTanween = tanweenMarks.any { t.contains(it) }
            val hasFatha = t.contains('\u064E') || t.contains('\u064B')
            val hasDamma = t.contains('\u064F') || t.contains('\u064C')
            val hasKasra = t.contains('\u0650') || t.contains('\u064D')
            val hasMaddMark = t.contains('\u0653') || t.contains('\u0670') || base == '\u0622' || base == '\u0670'
            val hasAnyHaraka = hasFatha || hasDamma || hasKasra || hasSukun || hasShaddah || hasMaddMark

            val nextPair = nextCluster(i, skipCarrier = hasTanween)
            val next = nextPair?.second
            val phrase = if (next != null && next.wordIndex != c.wordIndex) "$w ${wordAt(next.wordIndex)}" else w

            // 1. Silent / Alif Wasla / Circular & Rectangular Zeros / Lam Shamsiyyah
            if (base == '\u0671') {
                silentExamples.add("$w (همزة وصل)")
            } else if (t.contains('\u06DF')) {
                silentExamples.add("$w (صفر مستدير لا يُلفظ)")
            } else if (t.contains('\u06E0')) {
                silentExamples.add("$w (صفر مستطيل يُثبت وقفًا لا وصلًا)")
            }
            if (base == 'ل' && !hasAnyHaraka && next != null && next.wordIndex == c.wordIndex && next.text.contains('\u0651')) {
                silentExamples.add("$w (لام شمسية)")
            }

            // 2. Mushaddadah Ghunnah
            if ((base == 'ن' || base == 'م') && hasShaddah) {
                ghunnahExamples.add("$w (غنة مشددة)")
            }

            // 3. Noon Sakinah & Tanween (Izhar, Iqlab ONLY when next=='ب', Idgham, Ikhfa)
            val isNoonSakinah = base == 'ن' && (hasSukun || !hasAnyHaraka)
            if ((isNoonSakinah || hasTanween) && next != null) {
                val isMutlaq = isNoonSakinah && next.wordIndex == c.wordIndex && izharMutlaqWords.any { normW.contains(it) }
                when {
                    isMutlaq -> izharExamples.add("$w (إظهار مطلق)")
                    isIzharFollower(next) -> izharExamples.add("$phrase (إظهار حلقي)")
                    next.baseChar == 'ب' -> iqlabExamples.add(phrase)
                    next.baseChar in idghamGhunnahLetters -> idghamExamples.add("$phrase (إدغام بغنة)")
                    next.baseChar in idghamNoGhunnahLetters -> idghamExamples.add("$phrase (إدغام بغير غنة)")
                    next.baseChar in ikhfaLetters -> ikhfaExamples.add(phrase)
                }
            }

            // 4. Meem Sakinah rules
            val isMeemSakinah = base == 'م' && (hasSukun || !hasAnyHaraka)
            if (isMeemSakinah && next != null) {
                when (next.baseChar) {
                    'م' -> meemSakinahExamples.add("$phrase (إدغام شفوي)")
                    'ب' -> meemSakinahExamples.add("$phrase (إخفاء شفوي)")
                    else -> meemSakinahExamples.add("$phrase (إظهار شفوي)")
                }
            }

            // 5. Madd categories
            val hasSilahMadd = t.contains('\u06E5') || t.contains('\u06E6')
            val isLongMaddMark = t.contains('\u0653') || base == '\u0622'
            val isHurufMuqattaatWord = lookupW in QuranIrabLexicon.hurufMuqattaat
            val isPlainMadd = (base == 'ا' && !hasAnyHaraka && prev != null && (prev.text.contains('\u064E') || prev.text.contains('\u0651'))) ||
                (base == 'و' && !hasAnyHaraka && prev?.text?.contains('\u064F') == true) ||
                (base == 'ي' && !hasAnyHaraka && prev?.text?.contains('\u0650') == true) ||
                t.contains('\u0670') || base == '\u0670'
            val isLeenAtWaqf = i == penultimateIdx && (base == 'و' || base == 'ي') && hasSukun && prev?.text?.contains('\u064E') == true
            val isMaddIwad = i == lastClusterIdx && prev != null && prev.text.contains('\u064B') && (base == 'ا' || base == 'ى')

            when {
                isHurufMuqattaatWord && isLongMaddMark ->
                    maddExamples.add("$w (مد لازم حرفي ٦ حركات)")
                isLongMaddMark && next != null && next.wordIndex == c.wordIndex && next.text.contains('\u0651') ->
                    maddExamples.add("$w (مد لازم كلمي مثقل ٦ حركات)")
                isLongMaddMark && next != null && next.wordIndex == c.wordIndex && sukunMarks.any { next.text.contains(it) } ->
                    maddExamples.add("$w (مد لازم كلمي مخفف ٦ حركات)")
                isLongMaddMark -> {
                    val label = if (next != null && next.wordIndex == c.wordIndex) "مد واجب متصل" else "مد جائز منفصل"
                    maddExamples.add("$phrase ($label ٤-٥ حركات)")
                }
                isMaddIwad ->
                    maddExamples.add("$w (مد عوض حركتان عند الوقف)")
                isLeenAtWaqf ->
                    maddExamples.add("$w (مد لين عارض للسكون ٢/٤/٦ عند الوقف)")
                isPlainMadd && i == penultimateIdx ->
                    maddExamples.add("$w (مد عارض للسكون ٢/٤/٦ عند الوقف)")
                hasSilahMadd -> {
                    val silahKubra = t.contains('\u0653') || (next != null && isHamza(next))
                    maddExamples.add(if (silahKubra) "$phrase (مد صلة كبرى ٤-٥ حركات)" else "$w (مد صلة صغرى حركتان)")
                }
                t.contains('\u0670') || isPlainMadd ->
                    maddExamples.add("$w (مد طبيعي حركتان)")
            }

            // 6. Qalqalah: Check Ayah-end Waqf (Kubra) BEFORE mid-word Sukun (Sughra)
            if (base in qalqalahLetters) {
                if (i == lastClusterIdx) {
                    val qType = if (hasShaddah) "قلقلة كبرى أشد عند الوقف على المشدد" else "قلقلة كبرى عند الوقف"
                    qalqalahExamples.add("$w ($qType)")
                } else if (hasSukun) {
                    qalqalahExamples.add("$w (قلقلة صغرى)")
                }
            }

            // 7. Tafkheem & Tarqeeq: heavy letters, Raa, and Lafz al-Jalalah
            if (lookupW in setOf("الله", "لله", "والله", "بالله", "تالله", "فالله", "اللهم")) {
                val prevWordRaw = lexicalEntries.getOrNull(c.wordIndex - 1)?.second
                val prevLastVowel = prevWordRaw?.let { QuranIrabLexicon.extractEndingVowelInfo(it).first }
                if (base == 'ل' && t.contains('\u0651')) {
                    if (lookupW.startsWith("ب") || lookupW.startsWith("ل") || prevLastVowel == '\u0650' || prevLastVowel == '\u064D') {
                        tafkheemExamples.add("$w (ترقيق لام لفظ الجلالة)")
                    } else {
                        tafkheemExamples.add("$w (تفخيم لام لفظ الجلالة)")
                    }
                }
            } else if (base in heavyLetters) {
                tafkheemExamples.add(w)
            } else if (base == 'ر') {
                val prevFathDam = prev != null && (prev.text.contains('\u064E') || prev.text.contains('\u064F'))
                val kasraBeforeIstila = hasSukun && prev?.text?.contains('\u0650') == true &&
                    next != null && next.wordIndex == c.wordIndex && next.baseChar in heavyLetters && !next.text.contains('\u0650')
                val afterWasla = hasSukun && normW.startsWith("ار")
                val isWaqfMuraqqaqRa = i == lastClusterIdx && prev != null && (
                    prev.text.contains('\u0650') ||
                        (prev.baseChar == 'ي' && (sukunMarks.any { prev.text.contains(it) } ||
                            !prev.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0651') }))
                    )
                when {
                    isWaqfMuraqqaqRa && (hasFatha || hasDamma) ->
                        tafkheemExamples.add("$w (ترقيق الراء وقفًا لسبقها بياء/كسر، وتفخم وصلًا بالضم أو الفتح)")
                    hasFatha || hasDamma || (hasSukun && prevFathDam) || kasraBeforeIstila || afterWasla ->
                        tafkheemExamples.add("$w (تفخيم الراء)")
                    hasKasra || (hasSukun && prev?.text?.contains('\u0650') == true) ->
                        tafkheemExamples.add("$w (ترقيق الراء)")
                }
            }
        }

        // Merge curated structured markers (from tajweed_ayah_markers.txt) so accredited notes & examples appear reliably
        for (marker in structuredMarkers) {
            val w = rawWords.getOrNull(marker.wordIndex) ?: continue
            val noteText = marker.accreditedNote.ifBlank {
                TajweedRulesRegistry.findRule(marker.ruleCode)?.titleArabic.orEmpty()
            }
            val label = if (noteText.isNotBlank()) "$w ($noteText)" else w
            when {
                marker.ruleCode.startsWith("madd") -> maddExamples.add(label)
                marker.ruleCode == "ghunnah" -> ghunnahExamples.add(label)
                marker.ruleCode == "iqlab" -> iqlabExamples.add(w)
                marker.ruleCode == "idgham_ghunnah" || marker.ruleCode == "idgham_no_ghunnah" -> idghamExamples.add(label)
                marker.ruleCode == "ikhfa" -> ikhfaExamples.add(label)
                marker.ruleCode == "meem_ikhfa" || marker.ruleCode == "meem_idgham" -> meemSakinahExamples.add(label)
                marker.ruleCode == "izhar_halqi" -> izharExamples.add(label)
                marker.ruleCode.startsWith("qalqalah") -> qalqalahExamples.add(label)
                marker.ruleCode == "tafkheem" -> tafkheemExamples.add(label)
                marker.ruleCode == "lam_shamsiyyah" || marker.ruleCode == "silent_wasl" -> silentExamples.add(label)
            }
        }

        val summaries = mutableListOf<AyahTajweedRuleSummary>()
        if (maddExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("madd_tabii")
            summaries += AyahTajweedRuleSummary(
                id = "madd",
                titleArabic = "أحكام المدود (الطبيعي والفرعي واللازم والعارض للسكون)",
                color = palette.madd,
                ruleExplanation = "المد الطبيعي ومد الصلة الصغرى والعوض حركتان، والواجب المتصل والمنفصل والصلة الكبرى ٤-٥ حركات، واللازم الكلمي والحرفي ٦ حركات، والعارض للسكون واللين ٢ أو ٤ أو ٦ حركات عند الوقف.",
                matchingWords = maddExamples.take(6),
                standardCode = "madd",
                harakatLabel = def?.harakatCount ?: "٢ إلى ٦ حركات"
            )
        }
        if (ghunnahExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("ghunnah")
            summaries += AyahTajweedRuleSummary(
                id = "ghunnah",
                titleArabic = "غنة النون والميم المشددتين (حركتان)",
                color = palette.ghunnah,
                ruleExplanation = def?.accreditedDescription ?: "تُغنّ النون والميم المشددتان غنةً كاملةً ظاهرةً من الخيشوم بمقدار حركتين.",
                matchingWords = ghunnahExamples.take(6),
                standardCode = "ghunnah",
                harakatLabel = def?.harakatCount ?: "حركتان"
            )
        }
        if (izharExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("izhar_halqi")
            summaries += AyahTajweedRuleSummary(
                id = "izhar",
                titleArabic = "الإظهار الحلقي والمطلق للنون الساكنة والتنوين",
                color = palette.silent,
                ruleExplanation = def?.accreditedDescription ?: "إخراج النون الساكنة والتنوين بوضوح تام من غير غنة زائدة قبل أحرف الحلق الستة (ء، هـ، ع، ح، غ، خ)، أو في الكلمات الأربع للإظهار المطلق (دنيا، بنيان، قنوان، صنوان).",
                matchingWords = izharExamples.take(6),
                standardCode = "izhar_halqi",
                harakatLabel = def?.harakatCount ?: "بلا غنة زائدة"
            )
        }
        if (iqlabExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("iqlab")
            summaries += AyahTajweedRuleSummary(
                id = "iqlab",
                titleArabic = "الإقلاب (حركتان)",
                color = palette.iqlab,
                ruleExplanation = def?.accreditedDescription ?: "قلب النون الساكنة أو التنوين ميمًا مخفاةً بغنة بمقدار حركتين عند ملاقاة حرف الباء فقط.",
                matchingWords = iqlabExamples.take(6),
                standardCode = "iqlab",
                harakatLabel = def?.harakatCount ?: "حركتان"
            )
        }
        if (idghamExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("idgham_ghunnah")
            summaries += AyahTajweedRuleSummary(
                id = "idgham",
                titleArabic = "الإدغام (بغنة وبغير غنة)",
                color = palette.idgham,
                ruleExplanation = "إدخال النون الساكنة أو التنوين في أحرف (يرملون): إدغام بغنة حركتين مع (ينمو)، وإدغام كامل بغير غنة مع (ل، ر).",
                matchingWords = idghamExamples.take(6),
                standardCode = "idgham",
                harakatLabel = def?.harakatCount ?: "حركتان مع ينمو"
            )
        }
        if (ikhfaExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("ikhfa")
            summaries += AyahTajweedRuleSummary(
                id = "ikhfa",
                titleArabic = "الإخفاء الحقيقي (بغنة حركتان)",
                color = palette.idgham,
                ruleExplanation = def?.accreditedDescription ?: "النطق بالنون الساكنة أو التنوين بصفة بين الإظهار والإدغام عاريةً عن التشديد مع بقاء الغنة حركتين عند الحروف الخمسة عشر.",
                matchingWords = ikhfaExamples.take(6),
                standardCode = "ikhfa",
                harakatLabel = def?.harakatCount ?: "حركتان"
            )
        }
        if (meemSakinahExamples.isNotEmpty()) {
            summaries += AyahTajweedRuleSummary(
                id = "meem_sakinah",
                titleArabic = "أحكام الميم الساكنة (الإخفاء والإدغام والإظهار الشفوي)",
                color = palette.ghunnah,
                ruleExplanation = "تُدغم الميم الساكنة في مثلها بغنة، وتُخفى عند الباء بغنة، وتُظهر إظهارًا شفويًا عند بقية الحروف (وأشده عند الواو والفاء).",
                matchingWords = meemSakinahExamples.take(6),
                standardCode = "meem_sakinah",
                harakatLabel = "حركتان في الإخفاء والإدغام"
            )
        }
        if (qalqalahExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("qalqalah_kubra")
            summaries += AyahTajweedRuleSummary(
                id = "qalqalah",
                titleArabic = "القلقلة (الصغرى والكبرى — قطب جد)",
                color = palette.qalqalah,
                ruleExplanation = "اضطراب المخرج عند النطق بأحد حروف (ق، ط، ب، ج، د) حال سكونه: صغرى وسط الكلمة أو الوصل، وكبرى عند الوقف.",
                matchingWords = qalqalahExamples.take(6),
                standardCode = "qalqalah",
                harakatLabel = def?.harakatCount ?: "نبرة واضحة عند السكون"
            )
        }
        if (tafkheemExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("tafkheem")
            summaries += AyahTajweedRuleSummary(
                id = "tafkheem",
                titleArabic = "التفخيم والترقيق (الاستعلاء والراء ولفظ الجلالة)",
                color = palette.tafkheem,
                ruleExplanation = def?.accreditedDescription ?: "تفخّم حروف (خص ضغط قظ) دائمًا، وتفخّم الراء ولام لفظ الجلالة بعد الفتح والضم وترقّقان بعد الكسر في مواضعهما.",
                matchingWords = tafkheemExamples.take(6),
                standardCode = "tafkheem",
                harakatLabel = def?.harakatCount ?: "تفخيم الاستعلاء"
            )
        }
        if (silentExamples.isNotEmpty()) {
            val def = TajweedRulesRegistry.findRule("silent_wasl")
            summaries += AyahTajweedRuleSummary(
                id = "silent",
                titleArabic = "همزة الوصل واللام الشمسية والحروف التي لا تُلفظ",
                color = palette.silent,
                ruleExplanation = "تسقط همزة الوصل (ٱ) واللام الشمسية المدغمة والحرف ذو الصفر المستدير (۟) في درج الكلام؛ أما الصفر المستطيل (۠) فيسقط وصلًا ويُثبت وقفًا.",
                matchingWords = silentExamples.take(6),
                standardCode = "silent_wasl",
                harakatLabel = def?.harakatCount ?: "ساقط في درج الكلام"
            )
        }
        return summaries
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06DC) ||
            (code in 0x06DF..0x06ED)
    }

    private fun isQuranStopSymbol(ch: Char): Boolean {
        val code = ch.code
        return code in 0x06D6..0x06DD || code == 0x06DE || code == 0x06E9
    }
}
