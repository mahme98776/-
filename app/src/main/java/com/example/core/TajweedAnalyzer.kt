package com.example.core

import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.TajweedColorPalette
import com.example.ui.theme.tajweedPaletteFor

private data class ArabicCluster(
    val wordIndex: Int,
    val clusterIndexInWord: Int,
    val baseChar: Char,
    val text: String,
    val leadingSpace: Boolean
)

private data class TajweedAnnotationCacheKey(
    val text: String,
    val tajweedEnabled: Boolean,
    val isNightTheme: Boolean,
    val surahNumber: Int,
    val ayahNumber: Int,
    val catalogLoaded: Boolean
)

/**
 * Theme-aware Hafs 'an 'Asim Tajweed analyzer for Uthmani Mushaf script.
 * Accurately handles:
 * - Zero false Iqlab on Uthmani Tanween sequential/mushaf marks (\u06E2 / \u06ED when next != 'ب')
 * - Hamza above tatweel (\u0640\u0654) for Madd Muttasil/Munfasil and Izhar Halqi
 * - Uthmani circular/rectangular zero (\u06DF / \u06E0) & Alif Wasla (\u0671) silent markers
 * - Preserving cursive shaping & ligatures (لا and Lafz al-Jalalah) and UTF-8 text verbatim
 */
object TajweedAnalyzer {

    private val annotatedCache = object : LruCache<TajweedAnnotationCacheKey, AnnotatedString>(512) {}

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

    fun buildAnnotatedAyah(
        text: String,
        tajweedEnabled: Boolean,
        highlightedWordIndex: Int,
        isNightTheme: Boolean = false,
        surahNumber: Int = 0,
        ayahNumber: Int = 0
    ): AnnotatedString {
        val catalogLoaded = TajweedRulesRegistry.getCatalog().isNotEmpty()
        val cacheKey = if (highlightedWordIndex < 0) {
            TajweedAnnotationCacheKey(
                text = text,
                tajweedEnabled = tajweedEnabled,
                isNightTheme = isNightTheme,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                catalogLoaded = catalogLoaded
            )
        } else {
            null
        }
        if (cacheKey != null) {
            synchronized(annotatedCache) {
                annotatedCache.get(cacheKey)?.let { return it }
            }
        }

        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return AnnotatedString("")

        if (!tajweedEnabled && highlightedWordIndex < 0) {
            val plain = AnnotatedString(words.joinToString(" "))
            if (cacheKey != null) {
                synchronized(annotatedCache) { annotatedCache.put(cacheKey, plain) }
            }
            return plain
        }

        val palette = tajweedPaletteFor(isNightTheme)
        val curatedClusterLookup = if (tajweedEnabled && surahNumber > 0 && ayahNumber > 0) {
            TajweedRulesRegistry.resolveClusterRulesForWords(words, surahNumber, ayahNumber)
                .associateBy { it.wordIndex to it.clusterIndexInWord }
        } else {
            emptyMap()
        }
        val clusters = ArrayList<ArabicCluster>(text.length)
        words.forEachIndexed { wIdx, word ->
            var i = 0
            var cIdx = 0
            while (i < word.length) {
                var end = i + 1
                while (end < word.length && isCombiningMark(word[end])) {
                    end++
                }
                clusters.add(
                    ArabicCluster(
                        wordIndex = wIdx,
                        clusterIndexInWord = cIdx,
                        baseChar = word[i],
                        text = word.substring(i, end),
                        leadingSpace = (cIdx == 0 && wIdx > 0)
                    )
                )
                cIdx++
                i = end
            }
        }

        val normalizedWords = words.map { w ->
            w.replace('\u0671', 'ا')
                .replace('\u0670', 'ا')
                .replace(Regex("[\u0610-\u061A\u064B-\u065F\u06D6-\u06ED\uFEFF\u0640]"), "")
        }

        val lastPhoneticClusterIdx = clusters.indexOfLast {
            !isNonPhoneticMarker(it) && !it.baseChar.isWhitespace()
        }

        val activeHighlightBg = if (isNightTheme) Color(0xFF1E4638) else GoldContainer
        val activeHighlightInk = if (isNightTheme) Color(0xFFFDE68A) else EmeraldPrimary

        return buildAnnotatedString {
            var activeTint = Color.Unspecified
            var activeHighlight = false
            val runBuffer = StringBuilder()

            fun flushRun() {
                if (runBuffer.isEmpty()) return
                val chunk = runBuffer.toString()
                runBuffer.clear()
                when {
                    activeHighlight -> {
                        withStyle(
                            SpanStyle(
                                background = activeHighlightBg,
                                color = activeHighlightInk
                            )
                        ) { append(chunk) }
                    }
                    activeTint != Color.Unspecified -> {
                        withStyle(SpanStyle(color = activeTint)) { append(chunk) }
                    }
                    else -> append(chunk)
                }
            }

            for (i in clusters.indices) {
                val c = clusters[i]
                if (c.leadingSpace) {
                    if (activeHighlight) {
                        flushRun()
                        activeHighlight = false
                        activeTint = Color.Unspecified
                    }
                    runBuffer.append(" ")
                }

                val isWordHighlighted = c.wordIndex == highlightedWordIndex
                val wordNorm = normalizedWords.getOrElse(c.wordIndex) { "" }
                val cleanLookup = QuranIrabLexicon.canonicalLookup(words.getOrElse(c.wordIndex) { "" })
                val isSacredAllahWord = cleanLookup in setOf("الله", "لله", "والله", "بالله", "تالله", "فالله", "اللهم")

                val targetTint = if (!tajweedEnabled || isWordHighlighted || isSacredAllahWord) {
                    Color.Unspecified
                } else {
                    val prev = prevPhoneticCluster(clusters, i)
                    val next = nextPhoneticCluster(
                        clusters,
                        i,
                        skipTanweenCarrier = tanweenMarks.any { c.text.contains(it) }
                    )
                    val afterNext = next?.let { nextCluster ->
                        val nextIdx = clusters.indexOf(nextCluster)
                        if (nextIdx >= 0) nextPhoneticCluster(clusters, nextIdx) else null
                    }
                    val isFinalAyahLetter = i == lastPhoneticClusterIdx
                    val isPenultimateBeforeAyahEnd = next != null && clusters.getOrNull(lastPhoneticClusterIdx) == next

                    // Protect Arabic Lam-Alif ligature (ل + ا/أ/إ/آ) from mid-ligature span breaks
                    val formsLamAlifLigature =
                        (c.baseChar == 'ل' && next != null && next.wordIndex == c.wordIndex && next.baseChar in setOf('ا', 'أ', 'إ', 'آ')) ||
                            (c.baseChar in setOf('ا', 'أ', 'إ', 'آ') && prev != null && prev.wordIndex == c.wordIndex && prev.baseChar == 'ل')

                    if (formsLamAlifLigature) {
                        Color.Unspecified
                    } else {
                        val curatedMarker = curatedClusterLookup[c.wordIndex to c.clusterIndexInWord]
                        val curatedColor = curatedMarker?.let {
                            TajweedRulesRegistry.colorForPaletteGroup(it.paletteGroup, palette)
                        } ?: Color.Unspecified
                        if (curatedColor != Color.Unspecified) {
                            curatedColor
                        } else {
                            val crossWordStartsWithWasl = next != null &&
                                next.wordIndex != c.wordIndex &&
                                words.getOrNull(next.wordIndex)?.firstOrNull() == '\u0671'
                            classifyClusterColor(
                                c = c,
                                prev = prev,
                                next = next,
                                afterNext = afterNext,
                                normalizedWord = wordNorm,
                                isFinalAyahLetter = isFinalAyahLetter,
                                isPenultimateBeforeAyahEnd = isPenultimateBeforeAyahEnd,
                                crossWordStartsWithWasl = crossWordStartsWithWasl,
                                palette = palette
                            )
                        }
                    }
                }

                if (isWordHighlighted != activeHighlight || targetTint != activeTint) {
                    flushRun()
                    activeHighlight = isWordHighlighted
                    activeTint = targetTint
                }
                runBuffer.append(c.text)
            }
            flushRun()
        }.also { built ->
            if (cacheKey != null) {
                synchronized(annotatedCache) { annotatedCache.put(cacheKey, built) }
            }
        }
    }

    private fun isHamzaCluster(cluster: ArabicCluster): Boolean {
        return cluster.baseChar in hamzaBaseChars ||
            (cluster.baseChar == '\u0640' && (cluster.text.contains('\u0654') || cluster.text.contains('\u0655')))
    }

    private fun isIzharHalqiFollower(cluster: ArabicCluster): Boolean {
        return cluster.baseChar in izharHalqiLetters ||
            (cluster.baseChar == '\u0640' && (cluster.text.contains('\u0654') || cluster.text.contains('\u0655')))
    }

    private fun nextPhoneticCluster(
        clusters: List<ArabicCluster>,
        idx: Int,
        skipTanweenCarrier: Boolean = false
    ): ArabicCluster? {
        val currentWordIdx = clusters[idx].wordIndex
        var j = idx + 1
        while (j < clusters.size) {
            val cand = clusters[j]
            if (cand.baseChar == '\u0671' || cand.text.contains('\u06DF') || isPureTatweel(cand)) {
                j++
                continue
            }
            if (cand.baseChar == 'ل' && !cand.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0652', '\u06E1', '\u0651') }) {
                val afterLam = clusters.getOrNull(j + 1)
                if (afterLam != null && afterLam.wordIndex == cand.wordIndex && afterLam.text.contains('\u0651')) {
                    j++
                    continue
                }
            }
            if (skipTanweenCarrier &&
                cand.wordIndex == currentWordIdx &&
                (cand.baseChar == 'ا' || cand.baseChar == 'ى') &&
                !cand.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u06E1', '\u064B', '\u064C', '\u064D') }
            ) {
                j++
                continue
            }
            if (isNonPhoneticMarker(cand)) {
                j++
                continue
            }
            return cand
        }
        return null
    }

    private fun prevPhoneticCluster(
        clusters: List<ArabicCluster>,
        idx: Int
    ): ArabicCluster? {
        var j = idx - 1
        while (j >= 0) {
            val cand = clusters[j]
            if (cand.baseChar == '\u0671' || isNonPhoneticMarker(cand) || isPureTatweel(cand)) {
                j--
                continue
            }
            return cand
        }
        return null
    }

    private fun isPureTatweel(c: ArabicCluster): Boolean {
        return c.baseChar == '\u0640' &&
            !c.text.contains('\u0654') &&
            !c.text.contains('\u0655') &&
            !c.text.contains('\u0670') &&
            !c.text.contains('\u0653')
    }

    private fun classifyClusterColor(
        c: ArabicCluster,
        prev: ArabicCluster?,
        next: ArabicCluster?,
        afterNext: ArabicCluster?,
        normalizedWord: String,
        isFinalAyahLetter: Boolean,
        isPenultimateBeforeAyahEnd: Boolean,
        crossWordStartsWithWasl: Boolean,
        palette: TajweedColorPalette
    ): Color {
        val t = c.text
        val base = c.baseChar

        if (isNonPhoneticMarker(c)) return Color.Unspecified

        val hasShaddah = t.contains('\u0651')
        val hasSukun = sukunMarks.any { t.contains(it) }
        val hasTanween = tanweenMarks.any { t.contains(it) }
        val hasFatha = t.contains('\u064E') || t.contains('\u064B')
        val hasDamma = t.contains('\u064F') || t.contains('\u064C')
        val hasKasra = t.contains('\u0650') || t.contains('\u064D')
        val hasMaddMark = t.contains('\u0653') || t.contains('\u0670') || base == '\u0622' || base == '\u0670'
        val hasSilaMark = t.contains('\u06E5') || t.contains('\u06E6')
        // Note: In Tanzil Uthmani encoding, U+06E2 / U+06ED appear on Tanween too;
        // exclude them from hasAnyHaraka so un-vowelled Noon (e.g. أَنۢبِـُٔونِى) is still treated as Noon Sakinah.
        val hasAnyHaraka = hasFatha || hasDamma || hasKasra || hasSukun || hasShaddah || hasMaddMark

        // 1. Silent letters: Alif Wasla (\u0671), circular/rectangular zero (\u06DF / \u06E0), Lam Shamsiyyah
        if (base == '\u0671' || t.contains('\u06DF') || t.contains('\u06E0')) {
            return palette.silent
        }
        if (base == 'ل' && !hasAnyHaraka && next != null && next.wordIndex == c.wordIndex && next.text.contains('\u0651')) {
            return palette.silent
        }

        // 2. Noon/Meem Mushaddadah Ghunnah
        if ((base == 'ن' || base == 'م') && hasShaddah) {
            return palette.ghunnah
        }

        // 3. Noon Sakinah & Tanween rules (skip Izhar Mutlaq: دنيا، بنيان، قنوان، صنوان)
        val isNoonSakinah = base == 'ن' && (hasSukun || !hasAnyHaraka)
        if ((isNoonSakinah || hasTanween) && next != null) {
            val sameWordMutlaq = isNoonSakinah &&
                next.wordIndex == c.wordIndex &&
                izharMutlaqWords.any { normalizedWord.contains(it) }
            if (!sameWordMutlaq) {
                return when {
                    isIzharHalqiFollower(next) -> Color.Unspecified // إظهار حلقي: نطق واضح بلا غنة زائدة
                    next.baseChar == 'ب' -> palette.iqlab // إقلاب عند الباء فقط
                    next.baseChar in idghamGhunnahLetters -> palette.ghunnah // إدغام بغنة
                    next.baseChar in idghamNoGhunnahLetters -> palette.idgham // إدغام بغير غنة
                    next.baseChar in ikhfaLetters -> palette.idgham // إخفاء حقيقي بغنة
                    else -> Color.Unspecified
                }
            }
        }

        // 4. Meem Sakinah rules (إدغام مثلين عند الميم، إخفاء شفوي عند الباء)
        val isMeemSakinah = base == 'م' && (hasSukun || !hasAnyHaraka)
        if (isMeemSakinah && next != null) {
            return when (next.baseChar) {
                'ب' -> palette.idgham // إخفاء شفوي بغنة
                'م' -> palette.ghunnah // إدغام مثلين صغير بغنة
                else -> Color.Unspecified // إظهار شفوي
            }
        }

        // 5. Madd rules: Madd Lazim / Muttasil / Munfasil / Silah Kubra / Arid lil-Sukun
        if (t.contains('\u0653') || base == '\u0622' || t.contains('\u0670') || base == '\u0670' ||
            (hasSilaMark && (t.contains('\u0653') || (next != null && isHamzaCluster(next))))
        ) {
            return palette.madd
        }
        val isPotentialMaddLetter = (base == 'ا' && !hasAnyHaraka && prev != null && (prev.text.contains('\u064E') || prev.text.contains('\u0651'))) ||
            (base == 'و' && !hasAnyHaraka && prev?.text?.contains('\u064F') == true) ||
            (base == 'ي' && !hasAnyHaraka && prev?.text?.contains('\u0650') == true) ||
            (base == 'ى' && !hasAnyHaraka && prev?.text?.contains('\u064E') == true)

        if (isPotentialMaddLetter && next != null) {
            val sameWord = next.wordIndex == c.wordIndex
            val followedByHamza = isHamzaCluster(next)
            val followedBySameWordShaddah = sameWord && next.text.contains('\u0651')
            val isAridLilSukun = isPenultimateBeforeAyahEnd && !hasSukun
            val dropsBeforeCrossWordWasl = !sameWord && crossWordStartsWithWasl
            if (!dropsBeforeCrossWordWasl && (followedByHamza || followedBySameWordShaddah || isAridLilSukun)) {
                return palette.madd
            }
        }

        // 6. Qalqalah (Sakin mid-word/cross-word OR final Ayah letter at Waqf)
        if (base in qalqalahLetters && (hasSukun || isFinalAyahLetter)) {
            return palette.qalqalah
        }

        // 7. Tafkheem: Heavy letters (خص ضغط قظ) & Fatha/Damma/Fath-Sukun/Arida-Kasra Ra (respecting Waqf Tarqeeq after Yaa/Kasra)
        if (base in heavyLetters) {
            return palette.tafkheem
        }
        val prevHasFathaOrDamma = prev != null && (prev.text.contains('\u064E') || prev.text.contains('\u064F'))
        val isKasraBeforeIstila = hasSukun && prev?.text?.contains('\u0650') == true &&
            next != null && next.wordIndex == c.wordIndex && next.baseChar in heavyLetters && !next.text.contains('\u0650')
        val isPrecededByAlifWasla = hasSukun && c.clusterIndexInWord == 1 && normalizedWord.startsWith("ار")
        val isWaqfMuraqqaqRa = isFinalAyahLetter && prev != null && (
            prev.text.contains('\u0650') ||
                (prev.baseChar == 'ي' && (sukunMarks.any { prev.text.contains(it) } ||
                    !prev.text.any { it in setOf('\u064E', '\u064F', '\u0650', '\u0651') }))
            )
        if (base == 'ر' && !isWaqfMuraqqaqRa && (hasFatha || hasDamma || (hasSukun && prevHasFathaOrDamma) || isKasraBeforeIstila || isPrecededByAlifWasla)) {
            return palette.tafkheem
        }

        return Color.Unspecified
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06DC) ||
            (code in 0x06DF..0x06ED)
    }

    private fun isNonPhoneticMarker(c: ArabicCluster): Boolean {
        val code = c.baseChar.code
        return code in 0x06D6..0x06DD || code == 0x06DE || code == 0x06E9 || code == 0xFEFF
    }
}
