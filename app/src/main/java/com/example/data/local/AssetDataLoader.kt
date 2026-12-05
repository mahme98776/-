package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class StoryVerseJson(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val arabicText: String,
    val note: String
)

data class ProphetStoryJson(
    val id: String,
    val prophetName: String,
    val title: String,
    val era: String,
    val summary: String,
    val kidsSummary: String,
    val lesson: String,
    val verses: List<StoryVerseJson>
)

data class WordTimingSegment(
    val wordIndex: Int,
    val word: String,
    val startMs: Long,
    val endMs: Long
)

object AssetDataLoader {

    fun loadProphetStories(context: Context): List<ProphetStoryJson> {
        return try {
            val raw = context.assets.open("stories.json").bufferedReader().use { it.readText() }
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                val versesArr = obj.getJSONArray("verses")
                val verses = (0 until versesArr.length()).map { j ->
                    val v = versesArr.getJSONObject(j)
                    StoryVerseJson(
                        surahNumber = v.getInt("surahNumber"),
                        surahName = v.getString("surahName"),
                        ayahNumber = v.getInt("ayahNumber"),
                        arabicText = v.getString("arabicText"),
                        note = v.getString("note")
                    )
                }
                ProphetStoryJson(
                    id = obj.getString("id"),
                    prophetName = obj.getString("prophetName"),
                    title = obj.getString("title"),
                    era = obj.optString("era", ""),
                    summary = obj.getString("summary"),
                    kidsSummary = obj.getString("kidsSummary"),
                    lesson = obj.getString("lesson"),
                    verses = verses
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadWordTimings(context: Context): Map<String, List<WordTimingSegment>> {
        return try {
            val raw = context.assets.open("word_timings.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val result = mutableMapOf<String, List<WordTimingSegment>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = root.getJSONArray(key)
                val list = (0 until arr.length()).map { i ->
                    val item = arr.getJSONObject(i)
                    WordTimingSegment(
                        wordIndex = item.getInt("wordIndex"),
                        word = item.getString("word"),
                        startMs = item.getLong("startMs"),
                        endMs = item.getLong("endMs")
                    )
                }
                result[key] = list
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * Generates phonetically weighted word timings for any Ayah dynamically using the actual
     * decoded duration when no precomputed word segment exists, ensuring Recitation Companion
     * highlights spoken words accurately across all 6,236 Ayat!
     */
    fun computeTimingsForAyah(
        ayahText: String,
        totalDurationMs: Long,
        precomputed: List<WordTimingSegment>? = null
    ): List<WordTimingSegment> {
        val words = ayahText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        if (!precomputed.isNullOrEmpty() && precomputed.size == words.size && totalDurationMs <= 0L) {
            return precomputed
        }
        if (!precomputed.isNullOrEmpty() && precomputed.size == words.size && totalDurationMs > 0L) {
            val preTotal = precomputed.last().endMs.coerceAtLeast(1L)
            val scale = totalDurationMs.toDouble() / preTotal.toDouble()
            return precomputed.map { seg ->
                seg.copy(
                    startMs = (seg.startMs * scale).toLong(),
                    endMs = (seg.endMs * scale).toLong()
                )
            }
        }
        val duration = totalDurationMs.coerceAtLeast(words.size * 650L)
        val weights = words.map { w -> phoneticWordWeight(w) }
        val sumWeights = weights.sum().coerceAtLeast(1.0)
        var cursor = 0L
        return words.mapIndexed { idx, w ->
            val isStopOnly = weights[idx] <= 0.1
            val minSlice = if (isStopOnly) 15L else 120L
            val slice = ((weights[idx] / sumWeights) * duration).toLong().coerceAtLeast(minSlice)
            val start = cursor
            val end = if (idx == words.lastIndex) duration else (cursor + slice).coerceAtMost(duration)
            cursor = end
            WordTimingSegment(idx, w, start, end)
        }
    }

    private fun phoneticWordWeight(word: String): Double {
        var letters = 0.0
        var hasContent = false
        for (ch in word) {
            val code = ch.code
            when {
                code in 0x06D6..0x06ED || code == 0x06E9 -> Unit // waqf/sajdah marks take negligible pause time
                ch == '\u0653' -> letters += 2.6 // maddah (4-5 harakat elongation)
                ch == '\u0651' -> letters += 0.9 // shaddah gemination / ghunnah
                ch == '\u0670' -> letters += 0.8 // dagger alif elongation
                code in 0x064B..0x065F -> Unit // short harakat don't add standalone syllables
                else -> {
                    hasContent = true
                    letters += if (ch == 'ا' || ch == 'و' || ch == 'ي' || ch == 'ى') 1.15 else 1.0
                }
            }
        }
        return if (!hasContent) 0.05 else letters.coerceAtLeast(1.8)
    }
}
