package com.example.data.local.room

import com.example.core.AyahGrammarAnalysis
import com.example.core.SentenceClauseIrab
import com.example.core.WordGrammarAnalysis
import org.json.JSONArray
import org.json.JSONObject

/**
 * Formats and validates Tafsir & Ayah I'rab records for deterministic, reliable Room storage.
 */
object TafsirAndIrabFormatter {

    const val SOURCE_MUKHTASAR = "mukhtasar"
    const val TITLE_MUKHTASAR = "المختصر في تفسير القرآن الكريم"

    const val SOURCE_MUYASSAR = "muyassar"
    const val TITLE_MUYASSAR = "التفسير الميسر"

    private val htmlTagRegex = Regex("<[^>]+>")
    private val whitespaceRegex = Regex("[ \\t\\x0B\\f\\r]+")
    private val multiNewlineRegex = Regex("\\n{3,}")

    private val spaceBeforePunctRegex = Regex("\\s+([.،؛؟!])")

    fun formatTafsirText(raw: String): String {
        if (raw.isBlank()) return ""
        val cleaned = raw
            .replace("\uFEFF", "")
            .replace(htmlTagRegex, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&ldquo;", "«")
            .replace("&rdquo;", "»")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(whitespaceRegex, " ")
            .replace(spaceBeforePunctRegex, "$1")
            .replace(multiNewlineRegex, "\n\n")
            .trim()
        if (cleaned.isBlank()) return ""
        val lastChar = cleaned.last()
        return if (lastChar == '.' || lastChar == '!' || lastChar == '؟' || lastChar == '؛') {
            cleaned
        } else {
            "$cleaned."
        }
    }

    fun formatAyahIrabSummary(
        surahNumber: Int,
        ayahNumber: Int,
        analysis: AyahGrammarAnalysis
    ): String {
        val sb = StringBuilder()
        sb.append("سورة $surahNumber • الآية $ayahNumber")
        if (analysis.sourceReference.isNotBlank()) {
            sb.append(" (${analysis.sourceReference})")
        }
        sb.append('\n')
        if (analysis.words.isNotEmpty()) {
            sb.append("— إعراب المفردات:\n")
            analysis.words.forEach { w ->
                sb.append("• ").append(w.rawWord)
                if (w.wordCategory.isNotBlank()) {
                    sb.append(" [").append(w.wordCategory).append("]")
                }
                sb.append(": ").append(w.irabCase.trim()).append('\n')
            }
        }
        if (analysis.sentenceClauses.isNotEmpty()) {
            sb.append("— إعراب الجمل:\n")
            analysis.sentenceClauses.forEach { clause ->
                sb.append("• «").append(clause.clauseText.trim()).append("»: ")
                    .append(clause.grammaticalPosition.trim())
                if (clause.explanation.isNotBlank()) {
                    sb.append(" — ").append(clause.explanation.trim())
                }
                sb.append('\n')
            }
        }
        if (analysis.ilmAlMaani.isNotEmpty()) {
            sb.append("— علم المعاني والبيان:\n")
            analysis.ilmAlMaani.forEach { note ->
                sb.append("• ").append(note.trim()).append('\n')
            }
        }
        analysis.rhetoricalNote?.takeIf { it.isNotBlank() }?.let { note ->
            sb.append("— خلاصة البيان: ").append(note.trim())
        }
        return sb.toString().trim()
    }

    fun encodeWordsJson(words: List<WordGrammarAnalysis>): String {
        val arr = JSONArray()
        words.forEach { w ->
            arr.put(
                JSONObject().apply {
                    put("rawWord", w.rawWord)
                    put("cleanWord", w.cleanWord)
                    put("wordCategory", w.wordCategory)
                    put("irabCase", w.irabCase)
                    put("morphologicalBreakdown", w.morphologicalBreakdown)
                    put("fullSummary", w.fullSummary)
                    put("syntacticRole", w.syntacticRole)
                    put("inflectionSign", w.inflectionSign)
                }
            )
        }
        return arr.toString()
    }

    fun decodeWordsJson(json: String): List<WordGrammarAnalysis> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                WordGrammarAnalysis(
                    rawWord = o.optString("rawWord", ""),
                    cleanWord = o.optString("cleanWord", ""),
                    wordCategory = o.optString("wordCategory", ""),
                    irabCase = o.optString("irabCase", ""),
                    morphologicalBreakdown = o.optString("morphologicalBreakdown", ""),
                    fullSummary = o.optString("fullSummary", ""),
                    syntacticRole = o.optString("syntacticRole", ""),
                    inflectionSign = o.optString("inflectionSign", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeClausesJson(clauses: List<SentenceClauseIrab>): String {
        val arr = JSONArray()
        clauses.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("clauseText", c.clauseText)
                    put("grammaticalPosition", c.grammaticalPosition)
                    put("explanation", c.explanation)
                }
            )
        }
        return arr.toString()
    }

    fun decodeClausesJson(json: String): List<SentenceClauseIrab> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SentenceClauseIrab(
                    clauseText = o.optString("clauseText", ""),
                    grammaticalPosition = o.optString("grammaticalPosition", ""),
                    explanation = o.optString("explanation", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeStringListJson(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringListJson(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optString(i, "") }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
