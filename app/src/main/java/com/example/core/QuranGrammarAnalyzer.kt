package com.example.core

import androidx.compose.ui.graphics.Color

data class WordGrammarAnalysis(
    val rawWord: String,
    val cleanWord: String,
    val wordCategory: String,
    val irabCase: String,
    val morphologicalBreakdown: String,
    val fullSummary: String,
    val syntacticRole: String = "",
    val inflectionSign: String = ""
)

data class SentenceClauseIrab(
    val clauseText: String,
    val grammaticalPosition: String,
    val explanation: String = ""
)

data class AyahGrammarAnalysis(
    val rawText: String,
    val words: List<WordGrammarAnalysis>,
    val sentenceClauses: List<SentenceClauseIrab>,
    val ilmAlMaani: List<String> = emptyList(),
    val rhetoricalNote: String? = null,
    val sourceReference: String = "على منهج «إعراب القرآن وبيانه»"
)

data class AyahTajweedRuleSummary(
    val id: String,
    val titleArabic: String,
    val color: Color,
    val ruleExplanation: String,
    val matchingWords: List<String>,
    val standardCode: String = id,
    val harakatLabel: String = "",
    val accreditedStandardRef: String = "المعايير المعتمدة لتجويد المصحف • حفص عن عاصم"
)

/**
 * Offline Quranic Grammar (الإعراب والتصريف وعلم المعاني — على منهج إعراب القرآن وبيانه للشيخ محيي الدين الدرويش)
 * and Ayah-level Tajweed Rule Extractor.
 */
object QuranGrammarAnalyzer {

    private val attachedProclitics = listOf(
        "وبال" to "الواو عاطفة/استئنافية + الباء حرف جر + (ال) التعريف",
        "فبال" to "الفاء عاطفة/استئنافية + الباء حرف جر + (ال) التعريف",
        "ولل" to "الواو عاطفة + اللام حرف جر + (ال) التعريف",
        "فلل" to "الفاء عاطفة + اللام حرف جر + (ال) التعريف",
        "كال" to "الكاف حرف تشبيه وجر + (ال) التعريف",
        "بال" to "الباء حرف جر + (ال) التعريف",
        "وال" to "الواو + (ال) التعريف",
        "فال" to "الفاء + (ال) التعريف",
        "لل" to "اللام حرف جر + (ال) التعريف"
    )

    private val attachedSuffixPronouns = listOf(
        ("كموها" to "«كم» مفعول أول + «ها» ضمير متصل مفعول ثانٍ") to 5,
        ("كهم" to "كاف الخطاب ضمير مفعول أول + «هم» مفعول ثانٍ") to 3,
        ("كما" to "ضمير متصل (كما) مبني في محل جر بالإضافة أو نصب") to 3,
        ("هما" to "ضمير متصل (هما) مبني في محل جر بالإضافة أو نصب") to 3,
        ("كم" to "ضمير متصل (كم) مبني في محل جر بالإضافة أو نصب مفعول به") to 2,
        ("هم" to "ضمير متصل (هم) مبني في محل جر بالإضافة أو نصب مفعول به") to 2,
        ("هن" to "ضمير متصل (هن) مبني في محل جر بالإضافة أو نصب مفعول به") to 2,
        ("نا" to "ضمير متصل (نا) في محل رفع فاعل أو نصب مفعول به أو جر بالإضافة") to 2,
        ("ها" to "ضمير متصل (ها) مبني في محل جر بالإضافة أو نصب مفعول به") to 2,
        ("ني" to "النون للوقاية والياء ضمير متصل مبني في محل نصب مفعول به") to 2,
        ("ه" to "هاء الغائب ضمير متصل مبني في محل جر بالإضافة أو نصب مفعول به") to 1,
        ("ك" to "كاف الخطاب ضمير متصل مبني في محل جر بالإضافة أو نصب مفعول به") to 1
    )

    private val lafzJalalahForms = mapOf(
        "الله" to "لفظ الجلالة (اسم علم على الذات الإلهية المعظّمة)",
        "لله" to "اللام حرف جر مبني على الكسر + لفظ الجلالة",
        "ولله" to "الواو عاطفة/استئنافية + اللام حرف جر + لفظ الجلالة",
        "فلله" to "الفاء عاطفة/استئنافية + اللام حرف جر + لفظ الجلالة",
        "بالله" to "الباء حرف جر مبني على الكسر + لفظ الجلالة",
        "وبالله" to "الواو عاطفة/قسم + الباء حرف جر + لفظ الجلالة",
        "والله" to "واو القسم (أو العطف) + لفظ الجلالة",
        "تالله" to "تاء القسم مبنية على الفتح + لفظ الجلالة",
        "وتالله" to "الواو عاطفة + تاء القسم + لفظ الجلالة",
        "فالله" to "الفاء استئنافية/عاطفة + لفظ الجلالة",
        "اللهم" to "منادى مبني على الضم في محل نصب (حُذفت ياء النداء وعُوّض عنها بالميم المشددة)"
    )

    // Root nouns ending in هـ/ك that must NEVER lose their final root letter to suffix-pronoun stripping
    private val rootsEndingInHaOrKaf = setOf(
        "ملك", "ملاك", "فلك", "سمك", "هلك", "شرك", "شريك", "مليك", "نسك", "سلك", "درك", "مسك", "ترك",
        "وجه", "وجوه", "فقه", "فقيه", "سفه", "سفيه", "شبه", "شبيه", "نبه", "نبيه", "كره", "اوه",
        "اله", "الهه", "مياه", "شفاه", "افواه", "امواه", "فواكه", "ضحك"
    )

    fun normalizeWord(rawWord: String): String =
        QuranIrabLexicon.stripDiacriticsPreserveArabic(rawWord)

    /**
     * Context-aware full-Ayah I'rab following «إعراب القرآن وبيانه»:
     * returns accurate word-by-word syntactic roles, morphological structure,
     * inflectional signs, sentence clauses (إعراب الجمل), and علم المعاني والبيان.
     */
    fun analyzeAyah(
        ayahText: String,
        surahNumber: Int = 0,
        ayahNumber: Int = 0
    ): AyahGrammarAnalysis {
        val rawTokens = ayahText.replace("\uFEFF", "").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) {
            return AyahGrammarAnalysis(
                rawText = ayahText,
                words = emptyList(),
                sentenceClauses = emptyList()
            )
        }

        // Layer 1: Check scholarly curated Ayah I'rab (aligning non-waqf tokens safely, handling optional Basmalah prefix)
        val curated = QuranDarwishIrabData.findCuratedAyah(surahNumber, ayahNumber)
        if (curated != null) {
            val allLexicalIndices = rawTokens.indices.filter { !QuranIrabLexicon.isStandaloneWaqfOrPunctuation(rawTokens[it]) }
            val hasLeadingBasmalah = surahNumber > 1 && surahNumber != 9 && ayahNumber == 1 &&
                allLexicalIndices.size > curated.words.size + 3 &&
                allLexicalIndices.take(4).map { QuranIrabLexicon.canonicalLookup(rawTokens[it]) } == listOf("بسم", "الله", "الرحمن", "الرحيم")
            val targetLexicalIndices = if (hasLeadingBasmalah) allLexicalIndices.drop(4) else allLexicalIndices

            if (targetLexicalIndices.size == curated.words.size) {
                var allKeysAlign = true
                for (k in targetLexicalIndices.indices) {
                    val rawToken = rawTokens[targetLexicalIndices[k]]
                    val expectedRaw = curated.words[k].lookupKey
                    val tokenKey = QuranIrabLexicon.canonicalLookup(rawToken)
                    val tokenImlai = QuranIrabLexicon.imlaaiCanonicalLookup(rawToken)
                    val expectedKey = QuranIrabLexicon.canonicalLookup(expectedRaw)
                    val expectedImlai = QuranIrabLexicon.imlaaiCanonicalLookup(expectedRaw)
                    if (tokenKey != expectedKey && tokenImlai != expectedKey && tokenKey != expectedImlai && tokenImlai != expectedImlai) {
                        allKeysAlign = false
                        break
                    }
                }
                if (allKeysAlign) {
                    val curatedMap = HashMap<Int, CuratedWordIrab>(targetLexicalIndices.size)
                    targetLexicalIndices.forEachIndexed { idx, tokenIdx ->
                        curatedMap[tokenIdx] = curated.words[idx]
                    }
                    val mapped = rawTokens.mapIndexed { idx, raw ->
                        val cw = curatedMap[idx]
                        if (cw == null) {
                            analyzeWord(raw)
                        } else {
                            val clean = normalizeWord(raw)
                            WordGrammarAnalysis(
                                rawWord = raw,
                                cleanWord = clean,
                                wordCategory = cw.wordCategory,
                                irabCase = cw.irabCase,
                                morphologicalBreakdown = cw.morphologicalBreakdown,
                                fullSummary = "«$clean» • ${cw.irabCase}",
                                syntacticRole = cw.syntacticRole,
                                inflectionSign = cw.inflectionSign
                            )
                        }
                    }
                    return AyahGrammarAnalysis(
                        rawText = ayahText,
                        words = mapped,
                        sentenceClauses = curated.sentenceClauses,
                        ilmAlMaani = curated.ilmAlMaani,
                        rhetoricalNote = curated.rhetoricalNote,
                        sourceReference = "على منهج كتاب «إعراب القرآن وبيانه»"
                    )
                }
            }
        }

        // Layer 2: General Contextual Morpho-Syntactic Analyzer across all 6,236 ayahs
        val baseAnalyses = rawTokens.map { analyzeWord(it) }.toMutableList()
        refineWithSentenceContext(rawTokens, baseAnalyses)
        val clauses = extractSentenceClauses(rawTokens, baseAnalyses)
        val maaniList = buildIlmAlMaaniList(rawTokens, baseAnalyses)
        val note = buildContextualRhetoricalNote(rawTokens, baseAnalyses, maaniList)

        return AyahGrammarAnalysis(
            rawText = ayahText,
            words = baseAnalyses,
            sentenceClauses = clauses,
            ilmAlMaani = maaniList,
            rhetoricalNote = note,
            sourceReference = "إعراب سياقي وعلم المعاني على منهج «إعراب القرآن وبيانه»"
        )
    }

    fun analyzeWord(rawWord: String): WordGrammarAnalysis {
        val trimmed = rawWord.replace("\uFEFF", "").trim()
        if (trimmed.isBlank() || QuranIrabLexicon.isStandaloneWaqfOrPunctuation(trimmed)) {
            return WordGrammarAnalysis(
                rawWord = rawWord,
                cleanWord = "",
                wordCategory = "علامة وقف/ترقيم",
                irabCase = "علامة مصحفية للوقف والابتداء لا محل لها من الإعراب",
                morphologicalBreakdown = "رمز ضبط وتلاوة في المصحف الشريف",
                fullSummary = "علامة مصحفية لتنظيم الوقف والابتداء ولا يدخلها الإعراب.",
                syntacticRole = "لا محل لها من الإعراب",
                inflectionSign = "علامة وقف"
            )
        }

        val clean = normalizeWord(trimmed)
        val lookup = QuranIrabLexicon.canonicalLookup(trimmed)
        val particleKey = QuranIrabLexicon.particleKey(trimmed)
        val initialVowel = QuranIrabLexicon.extractInitialVowel(trimmed)

        // 1. Huruf Muqatta'at (الم، يس، حم، كهيعص...)
        QuranIrabLexicon.hurufMuqattaat[lookup]?.let { reading ->
            return WordGrammarAnalysis(
                rawWord = trimmed,
                cleanWord = clean,
                wordCategory = "حروف مقطعة",
                irabCase = "حروف هجاء مقطعة في فاتحة السورة ($reading) مبنية على السكون لا محل لها من الإعراب (أو في محل رفع خبر لمبتدأ محذوف)",
                morphologicalBreakdown = "حروف استفتاح مبنية لا يدخلها التصريف، وردت للتنبيه على إعجاز القرآن",
                fullSummary = "«$clean» ($reading) • حروف مقطعة مبنية على السكون لا محل لها من الإعراب.",
                syntacticRole = "حروف استفتاح",
                inflectionSign = "السكون"
            )
        }

        // 2. Lafz al-Jalalah (الله، لله، ولله، فلله، بالله، وبالله، والله، تالله، فالله، اللهم)
        lafzJalalahForms[clean]?.let { jalalahRole ->
            val (vowel, hasTanween) = QuranIrabLexicon.extractEndingVowelInfo(trimmed)
            val specificCase = when {
                clean == "اللهم" -> "منادى مبني على الضم في محل نصب، والميم المشددة عوض عن ياء النداء المحذوفة، ولفظ الجلالة علم معظّم"
                clean == "لله" -> "اللام حرف جر مبني على الكسر، ولفظ الجلالة اسم مجرور وعلامة جره الكسرة الظاهرة"
                clean == "ولله" -> "الواو عاطفة/استئنافية، واللام حرف جر مبني على الكسر، ولفظ الجلالة اسم مجرور وعلامة جره الكسرة الظاهرة"
                clean == "فلله" -> "الفاء عاطفة/استئنافية، واللام حرف جر مبني على الكسر، ولفظ الجلالة اسم مجرور وعلامة جره الكسرة الظاهرة"
                clean == "بالله" -> "الباء حرف جر مبني على الكسر، ولفظ الجلالة اسم مجرور وعلامة جره الكسرة الظاهرة"
                clean == "وبالله" -> "الواو عاطفة (أو قسم)، والباء حرف جر مبني على الكسر، ولفظ الجلالة اسم مجرور وعلامة جره الكسرة الظاهرة"
                clean == "تالله" -> "تاء القسم حرف جر وقسم مبني على الفتح، ولفظ الجلالة اسم مجرور بالتاء وعلامة جره الكسرة الظاهرة"
                clean == "وتالله" -> "الواو عاطفة، وتاء القسم حرف جر وقسم، ولفظ الجلالة اسم مجرور بالتاء وعلامة جره الكسرة الظاهرة"
                clean == "والله" && vowel == '\u0650' -> "واو القسم حرف جر، ولفظ الجلالة مقسم به مجرور وعلامة جره الكسرة الظاهرة"
                else -> formatCaseByVowel(vowel, hasTanween, "لفظ الجلالة")
            }
            val sign = vowelSignName(vowel, hasTanween)
            val synRole = when (clean) {
                "لله", "بالله", "تالله" -> "جار ومجرور"
                "ولله", "فلله", "وبالله", "وتالله" -> "عطف + جار ومجرور"
                else -> "علم معظّم"
            }
            return WordGrammarAnalysis(
                rawWord = trimmed,
                cleanWord = clean,
                wordCategory = "لفظ الجلالة",
                irabCase = specificCase,
                morphologicalBreakdown = jalalahRole,
                fullSummary = "الرسم المجرد: «$clean» • $jalalahRole: $specificCase",
                syntacticRole = synRole,
                inflectionSign = sign
            )
        }

        // 3. Closed-class particles & pronouns
        QuranIrabLexicon.harfJarr[particleKey]?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "حرف جر", desc, "حرف مبني يجرّ ما بعده", "«$clean» • $desc", "حرف جر", "مبني لا محل له")
        }
        (QuranIrabLexicon.harfNasikh[clean] ?: QuranIrabLexicon.harfNasikh[particleKey])?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "حرف ناسخ", desc, "حرف مشبه بالفعل ينصب الاسم ويرفع الخبر", "«$clean» • $desc", "حرف ناسخ", "مبني على الفتح")
        }
        QuranIrabLexicon.kanaAndSisters[lookup]?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "فعل ناسخ", desc, "فعل ناقص ناسخ يرفع المبتدأ وينصب الخبر", "«$clean» • $desc", "فعل ناسخ", "مبني / معرب")
        }
        QuranIrabLexicon.damairMunfasila[particleKey]?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "ضمير منفصل", desc, "ضمير مبني لا يتغير آخره باختلاف العوامل", "«$clean» • $desc", "ضمير منفصل", "مبني في محل")
        }
        QuranIrabLexicon.asmaMawsula[particleKey]?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "اسم موصول", desc, "يربط جملة الصلة بما قبله", "«$clean» • $desc", "اسم موصول", "مبني في محل")
        }
        QuranIrabLexicon.asmaIshara[particleKey]?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "اسم إشارة", desc, "مبني ويُعرب حسب موقعه في الجملة (عوضًا عن المثنى المعرب)", "«$clean» • $desc", "اسم إشارة", "مبني في محل")
        }
        if (clean in QuranIrabLexicon.harfNasb || particleKey in QuranIrabLexicon.harfNasb) {
            return WordGrammarAnalysis(trimmed, clean, "حرف نصب", "حرف مصدري ونصب مبني على السكون لا محل له من الإعراب، ينصب الفعل المضارع", "حرف ناصب للمضارع", "«$clean» • حرف نصب مبني", "حرف نصب", "السكون")
        }
        if (clean in QuranIrabLexicon.harfJazm || particleKey in QuranIrabLexicon.harfJazm) {
            return WordGrammarAnalysis(trimmed, clean, "حرف جزم/نفي", "حرف جزم أو نفي مبني على السكون لا محل له من الإعراب", "يجزم المضارع (أو ينفيه)", "«$clean» • حرف جزم أو نفي", "حرف جزم/نفي", "السكون")
        }
        (QuranIrabLexicon.adawatShart[clean] ?: QuranIrabLexicon.adawatShart[particleKey])?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "أداة شرط", desc, "أداة تربط بين جملتي الشرط والجواب", "«$clean» • $desc", "أداة شرط", "مبنية")
        }
        (QuranIrabLexicon.adawatIstifham[clean] ?: QuranIrabLexicon.adawatIstifham[particleKey])?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "أداة استفهام", desc, "أداة استفهام مبنية تُعرب حسب ما بعدها", "«$clean» • $desc", "استفهام", "مبنية")
        }
        if (clean in QuranIrabLexicon.harfAtf || particleKey in QuranIrabLexicon.harfAtf) {
            return WordGrammarAnalysis(trimmed, clean, "حرف عطف", "حرف عطف مبني لا محل له من الإعراب يشارك المعطوف مع المعطوف عليه", "حرف عطف غير متصرف", "«$clean» • حرف عطف", "حرف عطف", "مبني لا محل له")
        }
        (QuranIrabLexicon.particlesOther[clean] ?: QuranIrabLexicon.particlesOther[particleKey])?.let { desc ->
            return WordGrammarAnalysis(trimmed, clean, "حرف/ظرف مبني", desc, "أداة أو ظرف قرآني مبني", "«$clean» • $desc", "أداة/ظرف", "مبني")
        }

        // 4. Preposition + Pronoun & Conjunction + Prep/Pronoun (عليه، فيه، منهم، ولهم...)
        QuranIrabLexicon.detectPrepWithPronoun(clean)?.let { prepPronDirect ->
            return WordGrammarAnalysis(
                rawWord = trimmed,
                cleanWord = clean,
                wordCategory = prepPronDirect.first,
                irabCase = "شبه جملة (${prepPronDirect.second})",
                morphologicalBreakdown = prepPronDirect.second,
                fullSummary = "«$clean» • ${prepPronDirect.second}",
                syntacticRole = prepPronDirect.first,
                inflectionSign = "مبني في محل جر"
            )
        }
        if ((clean.startsWith("و") || clean.startsWith("ف")) && clean.length > 2) {
            val conjName = if (clean.startsWith("و")) "الواو" else "الفاء"
            val tail = clean.drop(1)
            QuranIrabLexicon.detectPrepWithPronoun(tail)?.let { sub ->
                val irab = "$conjName حرف عطف/استئناف لا محل له، و«$tail» ${sub.first}: ${sub.second}"
                return WordGrammarAnalysis(trimmed, clean, "عطف + ${sub.first}", irab, "$conjName + ${sub.second}", "«$clean» • $irab", sub.first, "مبني في محل جر")
            }
            QuranIrabLexicon.detectInnaWithPronoun(tail)?.let { (cat, irab, morph) ->
                val full = "$conjName حرف عطف/استئناف، و«$tail»: $irab"
                return WordGrammarAnalysis(trimmed, clean, "عطف + $cat", full, "$conjName + $morph", "«$clean» • $full", "حرف ناسخ + اسمه", "مبني في محل نصب")
            }
        }

        // 5. Inna & sisters + attached pronoun
        QuranIrabLexicon.detectInnaWithPronoun(clean)?.let { (cat, irab, morph) ->
            return WordGrammarAnalysis(trimmed, clean, cat, irab, morph, "«$clean» • $irab", "حرف ناسخ + اسمه", "مبني في محل نصب")
        }

        // 6. Proclitics peeling (STRICT: single بِـ / لِـ requires Kasra or explicit Lam al-Tawkid before harfJarr, never strips root letters بَحْر / كَبِير)
        var procliticDesc = ""
        var procliticPrefix = ""
        var stem = clean
        for ((prefix, desc) in attachedProclitics) {
            if (clean.startsWith(prefix) && clean.length > prefix.length + 1) {
                procliticDesc = desc
                procliticPrefix = prefix
                stem = clean.removePrefix(prefix)
                break
            }
        }
        val imlaaiClean = QuranIrabLexicon.imlaaiPreserveArabic(trimmed)
        val imlaaiCleanLookup = QuranIrabLexicon.imlaaiCanonicalLookup(trimmed)
        val cleanIsKnownNounRoot = clean in QuranIrabLexicon.knownQuranNouns ||
            lookup in QuranIrabLexicon.knownQuranNouns ||
            imlaaiClean in QuranIrabLexicon.knownQuranNouns ||
            imlaaiCleanLookup in QuranIrabLexicon.knownQuranNouns
        if (procliticDesc.isEmpty()) {
            when {
                clean.startsWith("ال") && clean.length > 3 -> {
                    procliticDesc = "مبدوء بـ(ال) التعريف"
                    procliticPrefix = "ال"
                    stem = clean.removePrefix("ال")
                }
                (clean.startsWith("و") || clean.startsWith("ف")) && clean.length > 2 -> {
                    val chName = if (clean.startsWith("و")) "الواو" else "الفاء"
                    val rest = clean.drop(1)
                    val restKey = QuranIrabLexicon.particleKey(rest)
                    val restLookup = QuranIrabLexicon.canonicalLookup(rest)
                    val closedRestDesc = QuranIrabLexicon.harfJarr[restKey]
                        ?: QuranIrabLexicon.damairMunfasila[restKey]
                        ?: QuranIrabLexicon.asmaMawsula[restKey]
                        ?: QuranIrabLexicon.asmaIshara[restKey]
                        ?: QuranIrabLexicon.harfNasikh[rest]
                        ?: QuranIrabLexicon.harfNasikh[restKey]
                        ?: QuranIrabLexicon.kanaAndSisters[restLookup]
                        ?: QuranIrabLexicon.harfNasb.takeIf { rest in it || restKey in it }?.let { "حرف مصدري ونصب مبني على السكون لا محل له من الإعراب" }
                        ?: QuranIrabLexicon.harfJazm.takeIf { rest in it || restKey in it }?.let { "حرف جزم ونفي مبني على السكون" }
                        ?: QuranIrabLexicon.adawatShart[rest]
                        ?: QuranIrabLexicon.adawatShart[restKey]
                        ?: QuranIrabLexicon.adawatIstifham[rest]
                        ?: QuranIrabLexicon.adawatIstifham[restKey]
                        ?: QuranIrabLexicon.particlesOther[rest]
                        ?: QuranIrabLexicon.particlesOther[restKey]
                    if (closedRestDesc != null) {
                        val irab = "$chName حرف عطف/استئناف لا محل له، و«$rest» $closedRestDesc"
                        return WordGrammarAnalysis(trimmed, clean, "عطف + أداة/اسم مبني", irab, "$chName + $rest", "«$clean» • $irab", "معطوف / مستأنف", "مبني")
                    }
                    // Only strip single-letter preposition after conjunction if second letter carries Kasra or is في/رب
                    val restInitialVowel = extractVowelAfterFirstBase(trimmed)
                    if (rest.length >= 4 && rest[0] in setOf('ب', 'ل') && restInitialVowel == '\u0650' &&
                        rest !in QuranIrabLexicon.knownQuranNouns && restLookup !in QuranIrabLexicon.knownQuranNouns
                    ) {
                        val prepName = if (rest[0] == 'ب') "الباء حرف جر" else "اللام حرف جر"
                        procliticDesc = "$chName حرف عطف + $prepName"
                        procliticPrefix = clean.take(2)
                        stem = rest.drop(1)
                    } else {
                        procliticDesc = "مبدوء بـ($chName) العاطفة أو الاستئنافية"
                        procliticPrefix = clean.take(1)
                        stem = rest
                    }
                }
                clean.startsWith("ل") && clean.length >= 3 && clean.drop(1) in QuranIrabLexicon.harfJarr -> {
                    val rest = clean.drop(1)
                    val desc = QuranIrabLexicon.harfJarr[QuranIrabLexicon.particleKey(rest)] ?: "حرف جر"
                    return WordGrammarAnalysis(
                        trimmed,
                        clean,
                        "لام التوكيد + حرف جر",
                        "اللام المزحلقة/القسم للتوكيد مبنية على الفتح لا محل لها، و«$rest» $desc",
                        "لام التوكيد + $rest",
                        "«$clean» • لام التوكيد + $desc",
                        "توكيد + حرف جر",
                        "مبني لا محل له"
                    )
                }
                !cleanIsKnownNounRoot && clean.length >= 4 && clean[0] in setOf('ب', 'ل') && initialVowel == '\u0650' -> {
                    val prepName = if (clean[0] == 'ب') "الباء حرف جر مبني على الكسر" else "اللام حرف جر مبني على الكسر"
                    procliticDesc = prepName
                    procliticPrefix = clean.take(1)
                    stem = clean.drop(1)
                }
                clean.startsWith("س") && clean.length > 3 && clean[1] in setOf('ي', 'ت', 'ن', 'أ') && initialVowel == '\u064E' -> {
                    procliticDesc = "السين حرف استقبال يدخل على المضارع"
                    procliticPrefix = "س"
                    stem = clean.drop(1)
                }
            }
        }

        // 7. Lookup in frequent Quranic verbs dictionary (on whole word and proclitic-free stem)
        val stemLookup = QuranIrabLexicon.canonicalLookup(stem)
        QuranIrabLexicon.frequentQuranVerbs[lookup]?.let { v ->
            return WordGrammarAnalysis(trimmed, clean, v.tenseAndVoice, v.standardIrab, v.morphology, "«$clean» • ${v.standardIrab}", v.tenseAndVoice, v.sign)
        }
        QuranIrabLexicon.frequentQuranVerbs[stemLookup]?.let { v ->
            val irab = if (procliticDesc.isNotBlank()) "$procliticDesc، و«$stem»: ${v.standardIrab}" else v.standardIrab
            return WordGrammarAnalysis(trimmed, clean, v.tenseAndVoice, irab, "$procliticDesc • ${v.morphology}".trim(' ', '•'), "«$clean» • $irab", v.tenseAndVoice, v.sign)
        }

        // 8. Check attached suffix pronoun safely (NEVER on الـ definite nouns or roots ending in هـ/ك)
        val isAlDef = procliticDesc.contains("التعريف") || clean.startsWith("ال")
        val hasJarrProclitic = procliticDesc.contains("حرف جر")
        val stemLookupCanon = QuranIrabLexicon.canonicalLookup(stem)
        val isRootEndingHaKaf = stemLookupCanon in rootsEndingInHaOrKaf ||
            stemLookupCanon in QuranIrabLexicon.knownQuranNouns ||
            stemLookupCanon.endsWith("وه") || stemLookupCanon.endsWith("يه")

        var suffixDesc = ""
        var suffixCharCount = 0
        if (!isAlDef) {
            val biliteralSingleSuffixNouns = setOf(
                "ربك", "ربه", "يدك", "يده", "دمك", "دمه",
                "كله", "كلك", "حقه", "شره", "سره", "فمه"
            )
            for ((entry, count) in attachedSuffixPronouns) {
                val (suf, desc) = entry
                val minStemLen = if (count == 1) 4 else suf.length + 2
                val allowShortSingleSuffix = count == 1 && stem.length == 3 && stemLookupCanon in biliteralSingleSuffixNouns
                if ((stem.length >= minStemLen || allowShortSingleSuffix) &&
                    stem.endsWith(suf) &&
                    !stem.endsWith("ون") &&
                    !stem.endsWith("ين") &&
                    !stem.endsWith("ات") &&
                    !(count == 1 && isRootEndingHaKaf)
                ) {
                    suffixDesc = desc
                    suffixCharCount = count
                    break
                }
            }
        }
        val rootStemBeforeSuffix = if (suffixCharCount > 0 && stem.length > suffixCharCount) stem.dropLast(suffixCharCount) else stem
        val (stemVowel, hasTanween) = QuranIrabLexicon.extractEndingVowelInfo(trimmed, suffixCharCount)
        val endsTaMarbuta = rootStemBeforeSuffix.endsWith("ة")

        // 9. Classify Verbs vs Nouns morphologically with strict guards against nouns misread as present verbs
        val stemImlai = if (procliticPrefix.isNotEmpty() && imlaaiClean.startsWith(procliticPrefix)) {
            imlaaiClean.removePrefix(procliticPrefix)
        } else {
            imlaaiClean
        }
        val rootStemImlai = if (suffixCharCount > 0 && stemImlai.length > suffixCharCount) stemImlai.dropLast(suffixCharCount) else stemImlai
        val rootCanon = QuranIrabLexicon.canonicalLookup(rootStemBeforeSuffix)
        val rootImlaiCanon = QuranIrabLexicon.canonicalLookup(rootStemImlai)
        val stemImlaiCanon = QuranIrabLexicon.canonicalLookup(stemImlai)

        val isExplicitNoun = rootStemBeforeSuffix in QuranIrabLexicon.knownQuranNouns ||
            rootCanon in QuranIrabLexicon.knownQuranNouns ||
            stem in QuranIrabLexicon.knownQuranNouns ||
            stemLookupCanon in QuranIrabLexicon.knownQuranNouns ||
            rootStemImlai in QuranIrabLexicon.knownQuranNouns ||
            rootImlaiCanon in QuranIrabLexicon.knownQuranNouns ||
            stemImlai in QuranIrabLexicon.knownQuranNouns ||
            stemImlaiCanon in QuranIrabLexicon.knownQuranNouns

        val isAfalBrokenPlural = listOf(stem, stemImlai, rootStemBeforeSuffix, rootStemImlai).any { cand ->
            cand.length == 5 && (cand[0] == 'أ' || cand[0] == 'ا') && cand[3] == 'ا'
        }

        val baseVowels = QuranIrabLexicon.extractBaseVowels(trimmed)
        val stemFirstVowel = if (procliticPrefix.isEmpty()) initialVowel else extractVowelAfterFirstBase(trimmed)
        val cannotBePresentVerb = isAlDef || hasJarrProclitic || hasTanween || endsTaMarbuta ||
            isExplicitNoun || isAfalBrokenPlural ||
            stemVowel in setOf('\u0650', '\u064D', '\u064C', '\u064B') ||
            stemFirstVowel == '\u0650'

        val isPastPlural = !isAlDef && !hasJarrProclitic && !isExplicitNoun &&
            (stem.endsWith("وا") && !stem.startsWith("ال"))
        val stemBaseEndIdx = (baseVowels.size - 1 - suffixCharCount).coerceIn(0, baseVowels.lastIndex.coerceAtLeast(0))
        val stemEndPair = baseVowels.getOrNull(stemBaseEndIdx)
        val prevOfStemEndPair = baseVowels.getOrNull(stemBaseEndIdx - 1)
        val shortHollowPastWithTa = rootStemBeforeSuffix in setOf("قلت", "كنت", "جئت", "شئت", "بت", "مت", "ذقت", "صمت", "خفت")
        val isPastTaFaailSuffix = (rootStemBeforeSuffix.endsWith("تم") || rootStemBeforeSuffix.endsWith("تن") ||
            (rootStemBeforeSuffix.endsWith("ت") &&
                stemEndPair?.first == 'ت' &&
                stemEndPair.second in listOf('\u064E', '\u0650', '\u064F') &&
                !rootStemBeforeSuffix.endsWith("وت") &&
                !rootStemBeforeSuffix.endsWith("ات") &&
                (rootStemBeforeSuffix.length >= 4 && prevOfStemEndPair?.second == '\u0652' || shortHollowPastWithTa)))
        val isPastWithTaFaail = !isAlDef && !hasJarrProclitic && !hasTanween && !isExplicitNoun && isPastTaFaailSuffix
        val isPastWithTaTanith = !isAlDef && !hasJarrProclitic && !hasTanween && !isExplicitNoun && !endsTaMarbuta &&
            suffixCharCount == 0 && stem.length >= 4 && !stem.endsWith("ات") && !stem.endsWith("وت") &&
            stemEndPair?.first == 'ت' && stemEndPair.second == '\u0652' && prevOfStemEndPair?.second == '\u064E'
        val isPresentVerbShape = !cannotBePresentVerb &&
            stem.length >= 4 && stem[0] in setOf('ي', 'ت', 'ن', 'أ') &&
            !stem.endsWith("ة") && !stem.endsWith("ات")
        val penultStemVowel = baseVowels.getOrNull((stemBaseEndIdx - 1).coerceAtLeast(0))?.second
        val isPassivePresentVerb = isPresentVerbShape &&
            stemFirstVowel == '\u064F' &&
            penultStemVowel == '\u064E' &&
            !stem.startsWith("يت") && !stem.startsWith("تت")

        val (category, irabText, role, sign) = when {
            isPastPlural -> {
                val p = if (procliticDesc.isNotBlank()) "$procliticDesc، و" else ""
                Quadruple(
                    "فعل ماضٍ",
                    "${p}فعل ماضٍ مبني على الضم لاتصاله بواو الجماعة، والواو ضمير متصل مبني على السكون في محل رفع فاعل، والألف فارقة",
                    "فعل ماضٍ + فاعل",
                    "الضم (واو الجماعة)"
                )
            }
            isPastWithTaFaail -> {
                val p = if (procliticDesc.isNotBlank()) "$procliticDesc، و" else ""
                Quadruple(
                    "فعل ماضٍ",
                    "${p}فعل ماضٍ مبني على السكون لاتصاله بضمير الرفع المتحرك، والتاء ضمير متصل مبني في محل رفع فاعل",
                    "فعل ماضٍ + فاعل",
                    "السكون"
                )
            }
            isPastWithTaTanith -> {
                val p = if (procliticDesc.isNotBlank()) "$procliticDesc، و" else ""
                Quadruple(
                    "فعل ماضٍ",
                    "${p}فعل ماضٍ مبني على الفتح الظاهر، والتاء تاء التأنيث الساكنة حرف لا محل له من الإعراب",
                    "فعل ماضٍ + تاء التأنيث",
                    "الفتح الظاهر"
                )
            }
            isPresentVerbShape -> {
                analyzePresentVerb(procliticDesc, rootStemBeforeSuffix, suffixDesc, stemVowel, isPassivePresentVerb)
            }
            else -> {
                analyzeNounShape(trimmed, procliticDesc, rootStemBeforeSuffix, suffixDesc, stemVowel, hasTanween, isAlDef, hasJarrProclitic, endsTaMarbuta, suffixCharCount)
            }
        }

        val morphParts = listOfNotNull(
            procliticDesc.takeIf { it.isNotBlank() },
            suffixDesc.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { "بنية صرفية أصلية من الجذر القرآني" }

        return WordGrammarAnalysis(
            rawWord = trimmed,
            cleanWord = clean,
            wordCategory = category,
            irabCase = irabText,
            morphologicalBreakdown = morphParts,
            fullSummary = "«$clean» ($category) • $irabText",
            syntacticRole = role,
            inflectionSign = sign
        )
    }

    private fun extractVowelAfterFirstBase(rawWord: String): Char? {
        var baseCount = 0
        var i = 0
        val s = rawWord.trim()
        while (i < s.length) {
            val ch = s[i]
            val isDiacritic = ch in '\u0610'..'\u061A' || ch in '\u064B'..'\u065F' || ch == '\u0670' || ch in '\u06D6'..'\u06ED'
            if (!isDiacritic && !ch.isWhitespace() && ch != '\u0640') {
                baseCount++
                if (baseCount == 2) {
                    var j = i + 1
                    while (j < s.length) {
                        val d = s[j]
                        if (d in QuranIrabLexicon.vowelMarks) return if (d == '\u06E1') '\u0652' else d
                        if (d !in '\u0610'..'\u061A' && d !in '\u064B'..'\u065F' && d != '\u0670' && d !in '\u06D6'..'\u06ED') break
                        j++
                    }
                    return null
                }
            }
            i++
        }
        return null
    }

    private data class Quadruple(val a: String, val b: String, val c: String, val d: String)

    private fun analyzePresentVerb(
        procliticDesc: String,
        stemBeforePronoun: String,
        suffixDesc: String,
        vowel: Char?,
        isPassive: Boolean = false
    ): Quadruple {
        val prefix = if (procliticDesc.isNotBlank()) "$procliticDesc، و" else ""
        val extraPron = if (suffixDesc.isNotBlank()) "؛ و$suffixDesc" else ""
        val voiceLabel = if (isPassive) " مبني للمجهول" else ""
        val catLabel = if (isPassive) "فعل مضارع مبني للمجهول" else "فعل مضارع"
        return when {
            stemBeforePronoun.endsWith("ون") && suffixDesc.isEmpty() -> Quadruple(
                catLabel,
                "${prefix}فعل مضارع$voiceLabel مرفوع وعلامة رفعه ثبوت النون لأنه من الأفعال الخمسة، والواو ضمير متصل مبني في محل رفع ${if (isPassive) "نائب فاعل" else "فاعل"}",
                "$catLabel مرفوع",
                "ثبوت النون"
            )
            stemBeforePronoun.endsWith("ان") && suffixDesc.isEmpty() -> Quadruple(
                catLabel,
                "${prefix}فعل مضارع$voiceLabel مرفوع وعلامة رفعه ثبوت النون لأنه من الأفعال الخمسة، والألف ضمير في محل رفع ${if (isPassive) "نائب فاعل" else "فاعل"}",
                "$catLabel مرفوع",
                "ثبوت النون"
            )
            vowel == '\u064F' -> Quadruple(
                catLabel,
                "${prefix}فعل مضارع$voiceLabel مرفوع وعلامة رفعه الضمة الظاهرة لتجرده من الناصب والجازم$extraPron",
                "$catLabel مرفوع",
                "الضمة الظاهرة"
            )
            vowel == '\u064E' -> Quadruple(
                if (isPassive) "فعل مضارع مبني للمجهول" else "فعل مضارع / ماضٍ",
                "${prefix}فعل مضارع$voiceLabel منصوب بالفتحة (إن سبقه ناصب) أو فعل ماضٍ مبني على الفتح$extraPron",
                "فعل منصوب أو ماضٍ",
                "الفتحة"
            )
            vowel == '\u0652' -> Quadruple(
                "$catLabel مجزوم",
                "${prefix}فعل مضارع$voiceLabel مجزوم وعلامة جزمه السكون الظاهر$extraPron",
                "فعل مضارع مجزوم",
                "السكون الظاهر"
            )
            else -> Quadruple(
                if (isPassive) catLabel else "فعل مضارع / مشتق",
                "${prefix}فعل مضارع$voiceLabel (تُقدّر حركته إن كان معتل الآخر) أو اسم مشتق$extraPron",
                "فعل / مشتق",
                "مقدر أو حسب العامل"
            )
        }
    }

    private fun isGenuineYaaNunPluralOrDual(rawWord: String, stemNoSuffix: String, hasTanween: Boolean): Boolean {
        if (hasTanween || !stemNoSuffix.endsWith("ين")) return false
        val strippedAl = stemNoSuffix.removePrefix("ال")
        val canonBare = QuranIrabLexicon.canonicalLookup(strippedAl)
        if (canonBare in QuranIrabLexicon.singularYaaNunNouns) return false
        val vowels = QuranIrabLexicon.extractBaseVowels(rawWord)
        if (vowels.size < 3) return false
        val last = vowels.last()
        val penult = vowels[vowels.lastIndex - 1]
        val beforePenult = vowels[vowels.lastIndex - 2]
        if (last.first != 'ن' || penult.first != 'ي') return false
        val isSoundMascPlural = last.second == '\u064E' && (strippedAl.length >= 5 || canonBare in QuranIrabLexicon.pluralYaaNunExceptions)
        val isDual = last.second == '\u0650' && beforePenult.second == '\u064E' && penult.second in listOf('\u0652', null)
        return isSoundMascPlural || isDual
    }

    private fun analyzeNounShape(
        rawWord: String,
        procliticDesc: String,
        stemNoSuffix: String,
        suffixDesc: String,
        vowel: Char?,
        hasTanween: Boolean,
        isAlDef: Boolean,
        hasJarrProclitic: Boolean,
        endsTaMarbuta: Boolean,
        suffixCharCount: Int
    ): Quadruple {
        val prefix = if (procliticDesc.isNotBlank()) "$procliticDesc، و" else ""
        val extraPron = if (suffixDesc.isNotBlank()) "، و$suffixDesc (في محل جر مضاف إليه)" else ""
        val hasPronoun = suffixCharCount > 0
        val isPluralOrDualYn = !hasPronoun && isGenuineYaaNunPluralOrDual(rawWord, stemNoSuffix, hasTanween)

        if (hasJarrProclitic) {
            return when {
                isPluralOrDualYn -> Quadruple(
                    "اسم معرب (جار ومجرور)",
                    "${prefix}اسم مجرور وعلامة جره الياء لأنه جمع مذكر سالم أو مثنى$extraPron",
                    "اسم مجرور",
                    "الياء"
                )
                stemNoSuffix.endsWith("ى") || stemNoSuffix.endsWith("ا") -> Quadruple(
                    "اسم مقصور (جار ومجرور)",
                    "${prefix}اسم مجرور وعلامة جره الكسرة المقدرة على الألف منع من ظهورها التعذر$extraPron",
                    "اسم مجرور",
                    "الكسرة المقدرة"
                )
                vowel == '\u064E' && !hasTanween && !hasPronoun -> Quadruple(
                    "اسم ممنوع من الصرف (جار ومجرور)",
                    "${prefix}اسم مجرور وعلامة جره الفتحة نيابةً عن الكسرة لأنه ممنوع من الصرف",
                    "اسم مجرور",
                    "الفتحة (نيابة عن الكسرة)"
                )
                else -> Quadruple(
                    "اسم معرب (جار ومجرور)",
                    "${prefix}اسم مجرور وعلامة جره الكسرة الظاهرة$extraPron",
                    "اسم مجرور",
                    "الكسرة الظاهرة"
                )
            }
        }

        if (stemNoSuffix.endsWith("ون") && !hasPronoun && (isAlDef || hasTanween.not()) &&
            stemNoSuffix.removePrefix("ال").length >= 5
        ) {
            return Quadruple(
                "اسم معرب (جمع مذكر)",
                "${prefix}جمع مذكر سالم مرفوع وعلامة رفعه الواو لأنه جمع مذكر سالم، والنون عوض عن التنوين",
                "جمع مذكر مرفوع",
                "الواو"
            )
        }
        if (isPluralOrDualYn && (isAlDef || vowel == '\u064E')) {
            return Quadruple(
                "اسم معرب (جمع/مثنى)",
                "${prefix}جمع مذكر سالم (أو مثنى) منصوب أو مجرور وعلامة نصبه/جره الياء",
                "منصوب أو مجرور",
                "الياء"
            )
        }
        if (stemNoSuffix.endsWith("ات") && !hasPronoun) {
            val irab = when (vowel) {
                '\u064F', '\u064C' -> "${prefix}جمع مؤنث سالم مرفوع وعلامة رفعه الضمة الظاهرة"
                '\u0650', '\u064D' -> "${prefix}جمع مؤنث سالم مجرور أو منصوب وعلامة نصبه/جره الكسرة نيابةً عن الفتحة"
                else -> "${prefix}جمع مؤنث سالم يُرفع بالضمة ويُنصب ويُجر بالكسرة"
            }
            return Quadruple("اسم معرب (جمع مؤنث)", irab, "جمع مؤنث سالم", vowelSignName(vowel, hasTanween))
        }

        val caseIrab = formatCaseByVowel(vowel, hasTanween, if (isAlDef || endsTaMarbuta || hasTanween) "اسم معرب" else "اسم") + extraPron
        val cat = if (isAlDef || hasTanween || endsTaMarbuta) "اسم معرب" else "اسم / لفظ قرآني"
        return Quadruple(cat, prefix + caseIrab, vowelRoleHint(vowel, hasTanween), vowelSignName(vowel, hasTanween))
    }

    private fun formatCaseByVowel(vowel: Char?, hasTanween: Boolean, label: String): String {
        return when (vowel) {
            '\u064C' -> "$label مرفوع وعلامة رفعه الضمة الظاهرة (التنوين للتنكير)"
            '\u064F' -> "$label مرفوع وعلامة رفعه الضمة الظاهرة (كالمبتدأ أو الخبر أو الفاعل أو نائب الفاعل)"
            '\u064B' -> "$label منصوب وعلامة نصبه الفتحة الظاهرة (مثل المفعول به أو الحال أو التمييز أو خبر كان)"
            '\u064E' -> "$label منصوب وعلامة نصبه الفتحة الظاهرة (أو ممنوع من الصرف أو فعل ماضٍ مبني على الفتح)"
            '\u064D' -> "$label مجرور وعلامة جره الكسرة الظاهرة (بحرف الجر أو بالإضافة أو التبعية لمجرور)"
            '\u0650' -> "$label مجرور وعلامة جره الكسرة الظاهرة (مجرور بحرف جر أو مضاف إليه أو نعت لمجرور)"
            '\u0652' -> "كلمة مبنية أو مجزومة وعلامة بنائها/جزمها السكون"
            else -> if (hasTanween) "$label معرب بالحركات (تُقدّر الحركة إن كان مقصورًا أو منقوصًا)" else "$label تُقدّر حركة إعرابه بحسب موقعه في الآية"
        }
    }

    private fun vowelSignName(vowel: Char?, hasTanween: Boolean): String = when (vowel) {
        '\u064F', '\u064C' -> "الضمة الظاهرة"
        '\u064E', '\u064B' -> "الفتحة الظاهرة"
        '\u0650', '\u064D' -> "الكسرة الظاهرة"
        '\u0652' -> "السكون"
        else -> if (hasTanween) "حركة مقدرة" else "بحسب الموضع"
    }

    private fun vowelRoleHint(vowel: Char?, hasTanween: Boolean): String = when (vowel) {
        '\u064F', '\u064C' -> "مرفوع (فاعل / مبتدأ / خبر)"
        '\u064E', '\u064B' -> "منصوب (مفعول / حال / اسم إنّ)"
        '\u0650', '\u064D' -> "مجرور (مضاف إليه / مجرور / نعت)"
        else -> if (hasTanween) "معرب منون" else "تابع لموقعه"
    }

    private fun refineWithSentenceContext(
        rawTokens: List<String>,
        analyses: MutableList<WordGrammarAnalysis>
    ) {
        val lexicalIndices = rawTokens.indices.filter { !QuranIrabLexicon.isStandaloneWaqfOrPunctuation(rawTokens[it]) }
        for (pos in lexicalIndices.indices) {
            if (pos == 0) continue
            val prevIdx = lexicalIndices[pos - 1]
            val curIdx = lexicalIndices[pos]
            val prevRaw = rawTokens[prevIdx]
            val curRaw = rawTokens[curIdx]
            val prev = analyses[prevIdx]
            val cur = analyses[curIdx]
            val prevParticle = QuranIrabLexicon.particleKey(prevRaw)
            val prevLookup = QuranIrabLexicon.canonicalLookup(prevRaw)
            val curClean = cur.cleanWord
            val (curVowel, curTanween) = QuranIrabLexicon.extractEndingVowelInfo(curRaw)
            val (prevVowel, prevTanween) = QuranIrabLexicon.extractEndingVowelInfo(prevRaw)

            // 1. After حرف جر -> اسم مجرور (never misclassify singular nouns like الدِّينِ as جمع مذكر سالم)
            if (prev.wordCategory.endsWith("حرف جر")) {
                val isPluralYn = isGenuineYaaNunPluralOrDual(curRaw, curClean, curTanween)
                val genitiveIrab = when {
                    isPluralYn -> "اسم مجرور بـ«${prev.cleanWord}» وعلامة جره الياء لأنه جمع مذكر سالم أو مثنى"
                    curClean.endsWith("ى") || curClean.endsWith("ا") -> "اسم مقصور مجرور بـ«${prev.cleanWord}» وعلامة جره الكسرة المقدرة للتعذر"
                    curVowel == '\u064E' && !curTanween -> "اسم مجرور بـ«${prev.cleanWord}» وعلامة جره الفتحة نيابةً عن الكسرة لأنه ممنوع من الصرف"
                    else -> "اسم مجرور بـ«${prev.cleanWord}» وعلامة جره الكسرة الظاهرة"
                }
                analyses[curIdx] = cur.copy(
                    irabCase = genitiveIrab,
                    syntacticRole = "اسم مجرور بحرف الجر",
                    inflectionSign = if (isPluralYn) "الياء" else if (curVowel == '\u064E' && !curTanween) "الفتحة (نيابة عن الكسرة)" else vowelSignName(curVowel, curTanween)
                )
                continue
            }

            // 2. After حرف نصب (أن، لن، كي...) + مضارع
            if (prev.wordCategory == "حرف نصب" && cur.wordCategory.startsWith("فعل مضارع")) {
                val subjunctive = when {
                    curClean.endsWith("وا") -> "فعل مضارع منصوب بـ«${prev.cleanWord}» وعلامة نصبه حذف النون لأنه من الأفعال الخمسة، والواو فاعل"
                    curVowel == '\u064E' -> "فعل مضارع منصوب بـ«${prev.cleanWord}» وعلامة نصبه الفتحة الظاهرة"
                    else -> "فعل مضارع منصوب بـ«${prev.cleanWord}» وعلامة نصبه الفتحة المقدرة (أو حذف النون)"
                }
                analyses[curIdx] = cur.copy(
                    wordCategory = "فعل مضارع منصوب",
                    irabCase = subjunctive,
                    syntacticRole = "فعل مضارع منصوب بـ${prev.cleanWord}",
                    inflectionSign = if (curClean.endsWith("وا")) "حذف النون" else "الفتحة"
                )
                continue
            }

            // 3. After حرف جزم (لم، لما...) + مضارع
            if (prev.wordCategory == "حرف جزم/نفي" && prevParticle in setOf("لم", "لما") && cur.wordCategory.startsWith("فعل")) {
                val jussive = when {
                    curClean.endsWith("وا") -> "فعل مضارع مجزوم بـ«${prev.cleanWord}» وعلامة جزمه حذف النون لأنه من الأفعال الخمسة، والواو فاعل"
                    curVowel == '\u0652' -> "فعل مضارع مجزوم بـ«${prev.cleanWord}» وعلامة جزمه السكون الظاهر"
                    else -> "فعل مضارع مجزوم بـ«${prev.cleanWord}» (بحذف حرف العلة أو السكون المقدر)"
                }
                analyses[curIdx] = cur.copy(
                    wordCategory = "فعل مضارع مجزوم",
                    irabCase = jussive,
                    syntacticRole = "فعل مضارع مجزوم بـ${prev.cleanWord}",
                    inflectionSign = if (curClean.endsWith("وا")) "حذف النون" else "السكون / حذف العلة"
                )
                continue
            }

            // 4. After لا + non-tanween fatha singular -> اسم لا النافية للجنس
            if (prevParticle == "لا" && !cur.wordCategory.startsWith("فعل") && curVowel == '\u064E' && !curTanween && !curClean.startsWith("ال")) {
                analyses[curIdx] = cur.copy(
                    irabCase = "اسم «لا» النافية للجنس مبني على الفتح في محل نصب",
                    syntacticRole = "اسم لا النافية للجنس",
                    inflectionSign = "مبني على الفتح"
                )
                continue
            }

            // 5. After إنّ وأخواتها -> اسم إنّ منصوب
            if (prev.wordCategory == "حرف ناسخ" && !cur.wordCategory.startsWith("فعل")) {
                analyses[curIdx] = cur.copy(
                    irabCase = "اسم «${prev.cleanWord}» منصوب وعلامة نصبه ${vowelSignName(curVowel, curTanween)}",
                    syntacticRole = "اسم ${prev.cleanWord} منصوب",
                    inflectionSign = vowelSignName(curVowel, curTanween)
                )
                continue
            }

            // 6. After أداة نداء (يا) -> منادى
            if (prevParticle == "يا" && !cur.wordCategory.startsWith("فعل")) {
                val vocative = if (curVowel == '\u064E') "منادى منصوب وعلامة نصبه الفتحة الظاهرة (مضاف أو شبيه بالمضاف)" else "منادى مبني على الضم في محل نصب لأنه علم مفرد أو نكرة مقصودة"
                analyses[curIdx] = cur.copy(
                    wordCategory = "منادى",
                    irabCase = vocative,
                    syntacticRole = "منادى",
                    inflectionSign = vowelSignName(curVowel, curTanween)
                )
                continue
            }

            // 7. Genitive Idafa (مضاف إليه)
            val prevCanBeMudaf = !prev.wordCategory.startsWith("فعل") &&
                !prevTanween &&
                (prevLookup in QuranIrabLexicon.mudafNouns || (prev.syntacticRole.contains("اسم مجرور") && !prev.cleanWord.startsWith("ال")))
            val isCurPluralYn = isGenuineYaaNunPluralOrDual(curRaw, curClean, curTanween)
            val curIsGenitive = (curVowel == '\u0650' || curVowel == '\u064D' || (curClean.startsWith("ال") && isCurPluralYn)) &&
                !cur.wordCategory.startsWith("فعل") &&
                cur.wordCategory !in setOf("حرف جر", "حرف عطف", "جار ومجرور")
            if (prevCanBeMudaf && curIsGenitive) {
                val idafaIrab = when {
                    isCurPluralYn -> "مضاف إليه مجرور وعلامة جره الياء لأنه جمع مذكر سالم أو مثنى"
                    else -> "مضاف إليه مجرور وعلامة جره الكسرة الظاهرة"
                }
                analyses[curIdx] = cur.copy(
                    irabCase = idafaIrab,
                    syntacticRole = "مضاف إليه مجرور",
                    inflectionSign = if (isCurPluralYn) "الياء" else "الكسرة الظاهرة"
                )
                continue
            }

            // 8. Agreement Adjective (نعت)
            val bothNouns = !prev.wordCategory.startsWith("فعل") && !cur.wordCategory.startsWith("فعل") &&
                prev.wordCategory != "حرف جر" && cur.wordCategory !in setOf("حرف جر", "جار ومجرور", "حرف عطف")
            val prevDef = prev.cleanWord.startsWith("ال") || prev.wordCategory == "لفظ الجلالة"
            val curDef = cur.cleanWord.startsWith("ال")
            val sameCaseGroup = (prevVowel in listOf('\u064F', '\u064C') && curVowel in listOf('\u064F', '\u064C')) ||
                (prevVowel in listOf('\u064E', '\u064B') && curVowel in listOf('\u064E', '\u064B')) ||
                (prevVowel in listOf('\u0650', '\u064D') && curVowel in listOf('\u0650', '\u064D'))
            if (bothNouns && prevDef == curDef && sameCaseGroup && !prev.syntacticRole.contains("مبتدأ")) {
                val caseName = when (curVowel) {
                    '\u064F', '\u064C' -> "مرفوع وعلامة رفعه الضمة الظاهرة"
                    '\u064E', '\u064B' -> "منصوب وعلامة نصبه الفتحة الظاهرة"
                    else -> "مجرور وعلامة جره الكسرة الظاهرة"
                }
                analyses[curIdx] = cur.copy(
                    irabCase = "نعت (صفة) لـ«${prev.cleanWord}» $caseName",
                    syntacticRole = "نعت (صفة)",
                    inflectionSign = vowelSignName(curVowel, curTanween)
                )
                continue
            }

            // 9. Subject (فاعل / نائب فاعل) or Direct Object (مفعول به) immediately after a verb
            if (prev.wordCategory.startsWith("فعل") && !cur.wordCategory.startsWith("فعل") && cur.wordCategory !in setOf("حرف جر", "جار ومجرور")) {
                val isPrevPassive = prev.wordCategory.contains("مبني للمجهول")
                when (curVowel) {
                    '\u064F', '\u064C' -> analyses[curIdx] = cur.copy(
                        irabCase = if (isPrevPassive) {
                            "نائب فاعل للفعل «${prev.cleanWord}» مرفوع وعلامة رفعه الضمة الظاهرة"
                        } else {
                            "فاعل للفعل «${prev.cleanWord}» مرفوع وعلامة رفعه الضمة الظاهرة"
                        },
                        syntacticRole = if (isPrevPassive) "نائب فاعل مرفوع" else "فاعل مرفوع",
                        inflectionSign = "الضمة الظاهرة"
                    )
                    '\u064E', '\u064B' -> analyses[curIdx] = cur.copy(
                        irabCase = "مفعول به للفعل «${prev.cleanWord}» منصوب وعلامة نصبه الفتحة الظاهرة",
                        syntacticRole = "مفعول به منصوب",
                        inflectionSign = "الفتحة الظاهرة"
                    )
                }
            }
        }
    }

    private fun extractSentenceClauses(
        rawTokens: List<String>,
        analyses: List<WordGrammarAnalysis>
    ): List<SentenceClauseIrab> {
        val clauses = mutableListOf<SentenceClauseIrab>()
        val firstLex = analyses.firstOrNull { it.cleanWord.isNotBlank() }
        val snippet = rawTokens.take(5).joinToString(" ")
        when {
            firstLex?.wordCategory == "حروف مقطعة" ->
                clauses += SentenceClauseIrab(firstLex.rawWord, "حروف مقطعة استفتاحية لا محل لها من الإعراب", "تُستفتح بها السورة تنبيهًا على إعجاز النظم القرآني.")
            firstLex?.wordCategory?.contains("قسم") == true || firstLex?.syntacticRole?.contains("قسم") == true ->
                clauses += SentenceClauseIrab(snippet, "جملة قسم ابتدائية لا محل لها من الإعراب", "والجملة بعدها جواب القسم لا محل لها من الإعراب.")
            firstLex?.wordCategory?.startsWith("فعل") == true ->
                clauses += SentenceClauseIrab("$snippet ...", "جملة فعلية ابتدائية/استئنافية لا محل لها من الإعراب", "بدأت بفعل لتقرير التجدد والحدوث أو الطلب.")
            else ->
                clauses += SentenceClauseIrab("$snippet ...", "جملة اسمية ابتدائية لا محل لها من الإعراب", "بدأت بالاسم لتقرير الثبات والاستمرار.")
        }

        for (i in analyses.indices) {
            if (analyses[i].wordCategory == "اسم موصول" && i + 1 < rawTokens.size) {
                val relSnippet = rawTokens.drop(i + 1).take(4).joinToString(" ")
                clauses += SentenceClauseIrab(
                    relSnippet,
                    "جملة صلة الموصول («${rawTokens[i]}») لا محل لها من الإعراب",
                    "توضح المراد بالاسم الموصول وتحتوي على الضمير العائد."
                )
                break
            }
        }

        for (i in analyses.indices) {
            val lookup = QuranIrabLexicon.canonicalLookup(rawTokens[i])
            if (lookup in setOf("قل", "قال", "قالوا", "يقول", "يقولون") && i + 1 < rawTokens.size) {
                val quoteSnippet = rawTokens.drop(i + 1).take(5).joinToString(" ")
                clauses += SentenceClauseIrab(
                    "$quoteSnippet ...",
                    "جملة مقول القول في محل نصب مفعول به",
                    "وقعت بعد فعل القول «${rawTokens[i]}»."
                )
                break
            }
        }

        return clauses
    }

    private fun buildIlmAlMaaniList(
        rawTokens: List<String>,
        analyses: List<WordGrammarAnalysis>
    ): List<String> {
        val notes = mutableListOf<String>()
        val cleanList = analyses.map { it.cleanWord }
        val firstLex = analyses.firstOrNull { it.cleanWord.isNotBlank() }

        // 1. الإسناد (الاسمية vs الفعلية vs الطلب الإنشاء)
        when {
            firstLex?.wordCategory == "أداة استفهام" ->
                notes += "الإنشاء الطلبي (الاستفهام): تصدير الآية بأداة الاستفهام «${firstLex.rawWord}» يقرّر المعنى في الذهن أو يستنكره بقوة."
            cleanList.firstOrNull() == "يا" || firstLex?.wordCategory == "منادى" ->
                notes += "الإنشاء الطلبي (النداء): استفتاح الكلام بالنداء يوقظ الانتباه ويعظّم المخاطب بالأمر أو البشارة التالية."
            firstLex?.wordCategory?.contains("أمر") == true ->
                notes += "الإنشاء الطلبي (الأمر): صيغة الأمر في مفتتح الآية تفيد التكليف التشريعي أو الإرشاد أو الدعاء بحسب المقام."
            firstLex?.wordCategory?.startsWith("فعل مضارع") == true ->
                notes += "دلالة الفعل المضارع: استهلال الجملة بالمضارع يفيد التجدد والاستمرار واستحضار الصورة."
            firstLex?.wordCategory?.startsWith("فعل ماض") == true ->
                notes += "دلالة الفعل الماضي: الجملة الفعلية بالماضي تفيد التحقق والثبوت ووقوع الحدث أو اليقين بتحققه."
            firstLex?.wordCategory == "حروف مقطعة" ->
                notes += "حسن الابتداء والتحدي (براعة الاستهلال): افتتاح السورة بالحروف المقطعة للتنبيه على إعجاز النظم القرآني المركّب من حروف العربية."
            else ->
                notes += "دلالة الجملة الاسمية: الابتداء بالاسم يقرّر ثبات الحكم واستقراره ودوام مضمونه."
        }

        // 2. المؤكدات (إنّ / قد / لقد / اللام)
        val hasInna = analyses.any { it.wordCategory.contains("ناسخ") || it.syntacticRole.contains("إنّ") }
        val hasQad = cleanList.any { it == "قد" || it == "لقد" }
        val hasLamTawkid = analyses.any { it.wordCategory.contains("توكيد") }
        if (hasInna || hasQad || hasLamTawkid) {
            val tools = listOfNotNull(
                "إنّ وأخواتها".takeIf { hasInna },
                "قد/لقد التحقيقية".takeIf { hasQad },
                "لام التوكيد".takeIf { hasLamTawkid }
            ).joinToString(" و")
            notes += "التوكيد (الإخراج على مقتضى حال المخاطب): توكيد المضمون بـ($tools) يرسّخ اليقين ويزيل التردد."
        }

        // 3. القصر والحصر (إنما / نفي + إلا / تقديم إياك)
        val hasInnama = cleanList.any { it == "إنما" || it == "انما" }
        val hasNafiWaIlla = cleanList.any { it == "لا" || it == "ما" || it == "لم" } && cleanList.any { it == "إلا" || it == "الا" }
        val hasIyyaka = rawTokens.any { QuranIrabLexicon.particleKey(it).startsWith("ايا") }
        if (hasInnama || hasNafiWaIlla || hasIyyaka) {
            notes += "أسلوب القصر: استعمال (${listOfNotNull("إنّما".takeIf { hasInnama }, "النفي والاستثناء بـ«إلّا»".takeIf { hasNafiWaIlla }, "تقديم المعمول «إيّاك»".takeIf { hasIyyaka }).joinToString("، ")}) يحصر الحكم في المذكور وينفيه عما سواه."
        }

        // 4. الموصولية أو الشرط
        if (analyses.any { it.wordCategory == "اسم موصول" }) {
            notes += "الإيماء بالموصولية: التعبير بالاسم الموصول يشير إلى أن مضمون جملة الصلة علةٌ وباعثٌ للحكم."
        }
        if (analyses.any { it.wordCategory == "أداة شرط" }) {
            notes += "التعليق الشرطي: الربط بأداة الشرط يبيّن التلازم السببي بين تحقق الشرط وترتّب الجزاء."
        }

        return notes
    }

    private fun buildContextualRhetoricalNote(
        rawTokens: List<String>,
        analyses: List<WordGrammarAnalysis>,
        maaniList: List<String>
    ): String {
        val hasInna = analyses.any { it.wordCategory.contains("ناسخ") }
        val hasPronounPre = rawTokens.any { QuranIrabLexicon.particleKey(it).startsWith("ايا") }
        val hasMawsul = analyses.any { it.wordCategory == "اسم موصول" }
        return when {
            hasInna -> "البيان: التوكيد بالحرف الناسخ يرسّخ اليقين ويقطع الشك في مضمون الخبر."
            hasPronounPre -> "البيان: تقديم المفعول به يفيد الحصر والاختصاص في القصد والعمل."
            hasMawsul -> "البيان: استعمال الاسم الموصول يُبرز الصفة المذكورة في صلته بوصفها علةً للحكم."
            maaniList.isNotEmpty() -> maaniList.first()
            else -> "البيان: يتناغم التركيب النحوي مع فواصل الآية القرآنية لتأدية المعنى بأوجز لفظ وأتم دلالة."
        }
    }

    /**
     * Extracts all Tajweed rules genuinely present in the given Ayah text along with sample words.
     */
    fun analyzeAyahTajweedRules(
        ayahText: String,
        isNightTheme: Boolean,
        surahNumber: Int = 0,
        ayahNumber: Int = 0
    ): List<AyahTajweedRuleSummary> =
        QuranTajweedExtractor.extractRules(ayahText, isNightTheme, surahNumber, ayahNumber)
}
