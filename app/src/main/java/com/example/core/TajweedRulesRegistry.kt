package com.example.core

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.TajweedColorPalette
import com.example.ui.theme.tajweedPaletteFor
import org.json.JSONObject

data class TajweedStandardRule(
    val code: String,
    val paletteGroup: String,
    val titleArabic: String,
    val harakatCount: String,
    val accreditedDescription: String,
    val exampleArabic: String,
    val sunnyColorHex: String,
    val nightColorHex: String
)

data class AyahTajweedMarkerEntry(
    val wordIndex: Int,
    val ruleCode: String,
    val targetText: String,
    val accreditedNote: String
)

data class ResolvedTajweedClusterRule(
    val wordIndex: Int,
    val clusterIndexInWord: Int,
    val ruleCode: String,
    val paletteGroup: String,
    val accreditedNote: String
)

/**
 * Loads and serves accredited Hafs 'an 'Asim Tajweed standards and marker annotations
 * from bundled structured assets (`tajweed_rules_catalog.json` & `tajweed_ayah_markers.txt`).
 */
object TajweedRulesRegistry {

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    private var catalogRules: List<TajweedStandardRule> = fallbackCatalogRules()

    @Volatile
    private var catalogByCode: Map<String, TajweedStandardRule> =
        fallbackCatalogRules().associateBy { it.code }

    @Volatile
    private var markersByAyahKey: Map<String, List<AyahTajweedMarkerEntry>> = emptyMap()

    fun initialize(context: Context) {
        if (initialized && markersByAyahKey.isNotEmpty()) return
        synchronized(this) {
            if (initialized && markersByAyahKey.isNotEmpty()) return
            val appCtx = context.applicationContext
            loadCatalogInternal(appCtx)
            loadMarkersInternal(appCtx)
            initialized = true
        }
    }

    private fun loadCatalogInternal(context: Context) {
        runCatching {
            val raw = context.assets.open("tajweed_rules_catalog.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("rules")
            val parsed = ArrayList<TajweedStandardRule>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                parsed += TajweedStandardRule(
                    code = obj.getString("code"),
                    paletteGroup = obj.getString("paletteGroup"),
                    titleArabic = obj.getString("titleArabic"),
                    harakatCount = obj.getString("harakatCount"),
                    accreditedDescription = obj.getString("accreditedDescription"),
                    exampleArabic = obj.optString("exampleArabic", ""),
                    sunnyColorHex = obj.optString("sunnyColorHex", "#C62828"),
                    nightColorHex = obj.optString("nightColorHex", "#FF7A7A")
                )
            }
            if (parsed.isNotEmpty()) {
                catalogRules = parsed
                catalogByCode = parsed.associateBy { it.code }
            }
        }
    }

    private fun loadMarkersInternal(context: Context) {
        runCatching {
            val map = HashMap<String, List<AyahTajweedMarkerEntry>>()
            context.assets.open("tajweed_ayah_markers.txt")
                .bufferedReader(Charsets.UTF_8)
                .useLines { lines ->
                    lines.forEach { rawLine ->
                        val line = rawLine.trim()
                        if (line.isBlank() || line.startsWith("#")) return@forEach
                        val parts = line.split('|')
                        if (parts.size < 2) return@forEach
                        val key = parts[0].trim()
                        val entries = ArrayList<AyahTajweedMarkerEntry>(parts.size - 1)
                        for (i in 1 until parts.size) {
                            val token = parts[i].trim()
                            if (token.isBlank()) continue
                            val fields = token.split(':', limit = 4)
                            if (fields.size < 3) continue
                            val wordIndex = fields[0].toIntOrNull() ?: continue
                            val ruleCode = fields[1].trim()
                            val targetText = fields[2]
                            val note = fields.getOrNull(3)?.trim().orEmpty()
                            if (ruleCode.isNotBlank() && targetText.isNotBlank()) {
                                entries += AyahTajweedMarkerEntry(
                                    wordIndex = wordIndex,
                                    ruleCode = ruleCode,
                                    targetText = targetText,
                                    accreditedNote = note
                                )
                            }
                        }
                        if (entries.isNotEmpty()) {
                            map[key] = entries
                        }
                    }
                }
            markersByAyahKey = map
        }
    }

    fun getCatalog(): List<TajweedStandardRule> = catalogRules

    fun findRule(code: String): TajweedStandardRule? = catalogByCode[code]

    fun getStructuredMarkers(surahNumber: Int, ayahNumber: Int): List<AyahTajweedMarkerEntry> {
        if (surahNumber <= 0 || ayahNumber <= 0) return emptyList()
        return markersByAyahKey["$surahNumber:$ayahNumber"].orEmpty()
    }

    fun resolveClusterRulesForWords(
        words: List<String>,
        surahNumber: Int,
        ayahNumber: Int
    ): List<ResolvedTajweedClusterRule> {
        val entries = getStructuredMarkers(surahNumber, ayahNumber)
        if (entries.isEmpty() || words.isEmpty()) return emptyList()

        val resolved = ArrayList<ResolvedTajweedClusterRule>(entries.size)
        for (entry in entries) {
            val word = words.getOrNull(entry.wordIndex) ?: continue
            val wordClusters = splitWordIntoClusters(word)
            val matchedClusterIdx = findClusterIndexForTarget(wordClusters, entry.targetText)
            if (matchedClusterIdx >= 0) {
                val ruleDef = findRule(entry.ruleCode)
                val group = ruleDef?.paletteGroup ?: defaultPaletteGroupForCode(entry.ruleCode)
                resolved += ResolvedTajweedClusterRule(
                    wordIndex = entry.wordIndex,
                    clusterIndexInWord = matchedClusterIdx,
                    ruleCode = entry.ruleCode,
                    paletteGroup = group,
                    accreditedNote = entry.accreditedNote.ifBlank {
                        ruleDef?.accreditedDescription.orEmpty()
                    }
                )
            }
        }
        return resolved
    }

    fun colorForPaletteGroup(group: String, palette: TajweedColorPalette): Color {
        return when (group) {
            "madd" -> palette.madd
            "ghunnah" -> palette.ghunnah
            "qalqalah" -> palette.qalqalah
            "tafkheem" -> palette.tafkheem
            "idgham", "ikhfa" -> palette.idgham
            "iqlab" -> palette.iqlab
            "silent", "izhar" -> palette.silent
            else -> Color.Unspecified
        }
    }

    fun colorForRuleCode(code: String, isNightTheme: Boolean): Color {
        val palette = tajweedPaletteFor(isNightTheme)
        val group = findRule(code)?.paletteGroup ?: defaultPaletteGroupForCode(code)
        return colorForPaletteGroup(group, palette)
    }

    private fun findClusterIndexForTarget(clusters: List<String>, targetText: String): Int {
        if (clusters.isEmpty() || targetText.isBlank()) return -1
        // 1. Exact cluster match (preserving diacritics/marks)
        val exact = clusters.indexOfFirst { it == targetText }
        if (exact >= 0) return exact
        // 2. Cluster contains exact target substring (e.g. "ٰ" dagger alif inside "مَٰ")
        val containsExact = clusters.indexOfFirst { it.contains(targetText) }
        if (containsExact >= 0) return containsExact
        // 3. Base-char fallback when target carries different combining mark normalization
        val targetBase = targetText.firstOrNull { !isCombiningMark(it) }
        if (targetBase != null) {
            val byBase = clusters.indexOfFirst { cluster ->
                cluster.firstOrNull() == targetBase &&
                    (targetText.length == 1 || targetText.drop(1).all { ch -> cluster.contains(ch) || ch == '\u0652' || ch == '\u06E1' })
            }
            if (byBase >= 0) return byBase
            return clusters.indexOfFirst { it.firstOrNull() == targetBase }
        }
        return -1
    }

    private fun splitWordIntoClusters(word: String): List<String> {
        val result = ArrayList<String>(word.length)
        var i = 0
        while (i < word.length) {
            var end = i + 1
            while (end < word.length && isCombiningMark(word[end])) {
                end++
            }
            result.add(word.substring(i, end))
            i = end
        }
        return result
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06DC) ||
            (code in 0x06DF..0x06ED)
    }

    private fun defaultPaletteGroupForCode(code: String): String = when {
        code.startsWith("madd") -> "madd"
        code == "ghunnah" || code == "idgham_ghunnah" || code == "meem_idgham" -> "ghunnah"
        code.startsWith("qalqalah") -> "qalqalah"
        code == "tafkheem" -> "tafkheem"
        code == "iqlab" -> "iqlab"
        code == "idgham_no_ghunnah" || code == "ikhfa" || code == "meem_ikhfa" -> "idgham"
        else -> "silent"
    }

    private fun fallbackCatalogRules(): List<TajweedStandardRule> = listOf(
        TajweedStandardRule(
            code = "madd_tabii",
            paletteGroup = "madd",
            titleArabic = "أحكام المدود (الطبيعي والفرعي واللازم)",
            harakatCount = "٢ إلى ٦ حركات",
            accreditedDescription = "المد الطبيعي حركتان، والواجب والمنفصل ٤-٥ حركات، واللازم الكلمي والحرفي ٦ حركات.",
            exampleArabic = "ٱلرَّحْمَٰنِ • ٱلضَّآلِّينَ",
            sunnyColorHex = "#C62828",
            nightColorHex = "#FF7A7A"
        ),
        TajweedStandardRule(
            code = "ghunnah",
            paletteGroup = "ghunnah",
            titleArabic = "الغنة (النون والميم المشددتان والإدغام بغنة)",
            harakatCount = "حركتان",
            accreditedDescription = "غنة كاملة من الخيشوم بمقدار حركتين في النون والميم المشددتين والإدغام بغنة.",
            exampleArabic = "إِنَّ • ٱلنَّاسِ",
            sunnyColorHex = "#15803D",
            nightColorHex = "#5CE68D"
        ),
        TajweedStandardRule(
            code = "qalqalah_kubra",
            paletteGroup = "qalqalah",
            titleArabic = "القلقلة (صغرى وكبرى — قطب جد)",
            harakatCount = "اضطراب المخرج عند السكون",
            accreditedDescription = "قلقلة أحرف (قطب جد) الساكنة صغرى وسط الكلمة وكبرى عند الوقف.",
            exampleArabic = "لَمْ يَلِدْ • أَحَدٌ",
            sunnyColorHex = "#0284C7",
            nightColorHex = "#4CC9F0"
        ),
        TajweedStandardRule(
            code = "tafkheem",
            paletteGroup = "tafkheem",
            titleArabic = "التفخيم والترقيق",
            harakatCount = "حروف الاستعلاء والراء",
            accreditedDescription = "تفخيم حروف (خص ضغط قظ) والراء ولفظ الجلالة في مواضعها.",
            exampleArabic = "ٱلصِّرَٰطَ • قُلْ",
            sunnyColorHex = "#1D4ED8",
            nightColorHex = "#7BB3FF"
        ),
        TajweedStandardRule(
            code = "ikhfa",
            paletteGroup = "idgham",
            titleArabic = "الإدغام والإخفاء",
            harakatCount = "حركتان",
            accreditedDescription = "إدخال النون الساكنة والتنوين أو إخفاؤهما بغنة عند الحروف المقررة.",
            exampleArabic = "أَنزَلْنَٰهُ • هُدًۭى لِّلْمُتَّقِينَ",
            sunnyColorHex = "#7E22CE",
            nightColorHex = "#C792EA"
        ),
        TajweedStandardRule(
            code = "iqlab",
            paletteGroup = "iqlab",
            titleArabic = "الإقلاب",
            harakatCount = "حركتان",
            accreditedDescription = "قلب النون الساكنة أو التنوين ميمًا مخفاةً بغنة عند حرف الباء فقط.",
            exampleArabic = "أَنۢبِـُٔونِى",
            sunnyColorHex = "#EA580C",
            nightColorHex = "#FFA94D"
        ),
        TajweedStandardRule(
            code = "silent_wasl",
            paletteGroup = "silent",
            titleArabic = "همزة الوصل واللام الشمسية والإظهار",
            harakatCount = "ساقط وصلًا أو مظهر بوضوح",
            accreditedDescription = "همزة الوصل واللام الشمسية وما لا يُلفظ في الدرج، والإظهار الحلقي بلا غنة زائدة.",
            exampleArabic = "ٱلْحَمْدُ • أَنْعَمْتَ",
            sunnyColorHex = "#64748B",
            nightColorHex = "#A8A699"
        )
    )
}
