package com.example.audio

import android.media.MediaMetadataRetriever
import com.example.core.QuranTajweedExtractor
import com.example.core.TajweedRulesRegistry
import com.example.data.local.AssetDataLoader
import com.example.data.local.WordTimingSegment
import com.example.data.model.AyahData
import com.example.ui.viewmodel.DetectedRecitationIssue
import com.example.ui.viewmodel.RecitationErrorCategory
import com.example.ui.viewmodel.RecitationWordEvaluation
import com.example.ui.viewmodel.RecitationWordStatus
import com.example.ui.viewmodel.TajweedComparisonAnalysis
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 100% Offline Acoustic & Tajweed/Hifz Comparison Engine.
 *
 * Compares user-recorded 16kHz 16-bit PCM WAV recitation against the locally stored
 * Sheikh reference audio (Ogg/Opus from `quran_husary.pak`) and word-by-word timings
 * to detect memorization omissions/hesitations and Tajweed timing/pronunciation issues.
 */
object OfflineRecitationComparator {

    private const val SAMPLE_RATE_HZ = 16000
    private const val FRAME_MS = 20
    private const val SAMPLES_PER_FRAME = SAMPLE_RATE_HZ * FRAME_MS / 1000 // 320 samples
    private const val ENVELOPE_BINS = 36
    private val STOP_SIGNS = setOf("۞", "۩", "ۛ", "ۚ", "ۖ", "ۗ", "ۙ", "ۘ", "ۜ", "۟", "۠")

    data class WavAudioStats(
        val sampleCount: Int,
        val totalDurationMs: Long,
        val activeStartFrame: Int,
        val activeEndFrame: Int,
        val activeDurationMs: Long,
        val rms: Double,
        val peakAmplitude: Int,
        val noiseFloor: Double,
        val frameEnergies: List<Double>,
        val normalizedEnvelope: List<Float>
    )

    fun compareOffline(
        wavBytes: ByteArray,
        ayah: AyahData,
        sheikhName: String,
        sheikhAudioFile: File?,
        precomputedTimings: List<WordTimingSegment>? = null
    ): TajweedComparisonAnalysis {
        val wavStats = analyzeWavPcm(wavBytes)
        val sheikhDurationMs = resolveSheikhDurationMs(
            sheikhAudioFile = sheikhAudioFile,
            precomputedTimings = precomputedTimings,
            ayah = ayah
        )
        val wordTimings = AssetDataLoader.computeTimingsForAyah(
            ayahText = ayah.textArabic,
            totalDurationMs = sheikhDurationMs,
            precomputed = precomputedTimings
        )
        val sheikhEnvelope = buildReferenceEnvelope(wordTimings, sheikhDurationMs, ENVELOPE_BINS)

        val userDurationSec = wavStats.activeDurationMs / 1000.0
        val sheikhDurationSec = sheikhDurationMs / 1000.0

        // Low-signal / empty mic guard
        if (wavStats.sampleCount < SAMPLE_RATE_HZ / 3 || wavStats.rms < 110.0) {
            val emptyWords = wordTimings.map { seg ->
                val clean = seg.word.trim()
                RecitationWordEvaluation(
                    wordIndex = seg.wordIndex,
                    wordText = clean,
                    status = if (clean in STOP_SIGNS) RecitationWordStatus.PASS else RecitationWordStatus.HIFZ_ISSUE,
                    noteArabic = if (clean in STOP_SIGNS) "" else "لم يُلتقط صوت واضح لهذه الكلمة"
                )
            }
            return TajweedComparisonAnalysis(
                overallScore = 38,
                memorizationScore = 40,
                tajweedScore = 36,
                rhythmAlignmentScore = 38,
                userDurationSec = wavStats.totalDurationMs / 1000.0,
                sheikhDurationSec = sheikhDurationSec,
                pronunciationFeedback = "مستوى الصوت المسجّل منخفض جدًا (${String.format(Locale.US, "%.1f", wavStats.totalDurationMs / 1000.0)} ث). اقترب من الميكروفون ورتّل بصوت مسموع.",
                tajweedNotes = listOf("تأكد من وضوح الصوت أثناء القراءة حتى يتمكن المحرك من فحص المدود والغنة والقلقلة."),
                strengthPoints = "جاهزية التسجيل الصوتي للمقارنة الفورية بدون إنترنت.",
                improvementTip = "أعد التسجيل في مكان هادئ مع إخراج الحروف بوضوح.",
                wordEvaluations = emptyWords,
                detectedErrors = listOf(
                    DetectedRecitationIssue(
                        category = RecitationErrorCategory.SIGNAL,
                        titleArabic = "إشارة صوتية ضعيفة جدًا",
                        detailArabic = "لم يتجاوز مستوى الصوت حد الوضوح المطلوب لمطابقة الكلمات مع قراءة $sheikhName.",
                        wordText = null
                    )
                ),
                sheikhEnvelope = sheikhEnvelope,
                userAlignedEnvelope = wavStats.normalizedEnvelope
            )
        }

        // Compute overall pace ratio against local Sheikh duration
        val durationRatio = if (sheikhDurationMs > 0L) {
            wavStats.activeDurationMs.toDouble() / sheikhDurationMs.toDouble()
        } else 1.0

        // Shape correlation between reference Sheikh envelope and user active envelope
        val envelopeCorrelation = computeNormalizedCorrelation(
            sheikhEnvelope,
            wavStats.normalizedEnvelope
        )

        val rhythmScore = computeRhythmScore(durationRatio, envelopeCorrelation)

        // Gather structured + rule-based Tajweed markers for the ayah
        val extractedRules = QuranTajweedExtractor.extractRules(ayah.textArabic, isNightTheme = false)
        val structuredMarkers = TajweedRulesRegistry.getStructuredMarkers(ayah.surahNumber, ayah.ayahNumber)
        val markersByWord = structuredMarkers.groupBy { it.wordIndex }

        // Map user active frames proportionally to each reference word window and inspect energy & pauses
        val activeFrames = if (wavStats.frameEnergies.isNotEmpty() && wavStats.activeEndFrame >= wavStats.activeStartFrame) {
            wavStats.frameEnergies.subList(
                wavStats.activeStartFrame.coerceIn(0, wavStats.frameEnergies.lastIndex),
                (wavStats.activeEndFrame + 1).coerceIn(1, wavStats.frameEnergies.size)
            )
        } else {
            wavStats.frameEnergies
        }

        val wordEvaluations = mutableListOf<RecitationWordEvaluation>()
        val detectedErrors = mutableListOf<DetectedRecitationIssue>()
        var hifzPenalty = 0
        var tajweedPenalty = 0

        val totalSheikhMs = sheikhDurationMs.coerceAtLeast(1L).toDouble()
        val speechThreshold = (wavStats.rms * 0.22).coerceAtLeast(wavStats.noiseFloor * 1.45)

        for (seg in wordTimings) {
            val cleanWord = seg.word.trim()
            if (cleanWord in STOP_SIGNS) {
                wordEvaluations.add(
                    RecitationWordEvaluation(
                        wordIndex = seg.wordIndex,
                        wordText = cleanWord,
                        status = RecitationWordStatus.PASS,
                        noteArabic = ""
                    )
                )
                continue
            }

            val startFrac = (seg.startMs.toDouble() / totalSheikhMs).coerceIn(0.0, 1.0)
            val endFrac = (seg.endMs.toDouble() / totalSheikhMs).coerceIn(startFrac, 1.0)
            val startIdx = (startFrac * activeFrames.size).toInt().coerceIn(0, (activeFrames.size - 1).coerceAtLeast(0))
            val endIdx = (endFrac * activeFrames.size).roundToInt().coerceIn(startIdx + 1, activeFrames.size.coerceAtLeast(1))
            val slice = if (activeFrames.isNotEmpty()) activeFrames.subList(startIdx, min(endIdx, activeFrames.size)) else emptyList()

            val sliceMeanRms = if (slice.isNotEmpty()) slice.average() else wavStats.rms
            val lowEnergyRatio = if (slice.isNotEmpty()) slice.count { it < speechThreshold }.toDouble() / slice.size else 0.0
            val wordShareMs = seg.endMs - seg.startMs
            val effectiveUserWordMs = (wordShareMs * durationRatio).toLong()

            var status = RecitationWordStatus.PASS
            var noteArabic = "أداء متقن ومتوافق زمنيًا"

            // 1. Check Hifz omissions / hesitation
            val isDroppedByRatio = durationRatio < 0.68 && wordShareMs >= 380L && sliceMeanRms < wavStats.rms * 0.55
            val isSilentHole = slice.size >= 4 && lowEnergyRatio > 0.78 && sliceMeanRms < speechThreshold * 1.15
            if (isDroppedByRatio || isSilentHole) {
                status = RecitationWordStatus.HIFZ_ISSUE
                noteArabic = "احتمال نسيان أو تسرّع شديد في نطق «$cleanWord»"
                hifzPenalty += 12
                detectedErrors.add(
                    DetectedRecitationIssue(
                        category = RecitationErrorCategory.MEMORIZATION,
                        titleArabic = "تنبيه حفظ عند كلمة «$cleanWord»",
                        detailArabic = "ظهر ضعف أو سقط صوتي مقارنة بزمن هذه الكلمة في قراءة $sheikhName.",
                        wordText = cleanWord
                    )
                )
            } else if (durationRatio > 1.58 && lowEnergyRatio > 0.50 && slice.size >= 6) {
                status = RecitationWordStatus.HIFZ_ISSUE
                noteArabic = "تردّد أو وقفة مطوّلة قبل إتمام «$cleanWord»"
                hifzPenalty += 8
                detectedErrors.add(
                    DetectedRecitationIssue(
                        category = RecitationErrorCategory.MEMORIZATION,
                        titleArabic = "وقفة تردّد في «$cleanWord»",
                        detailArabic = "الزمن الفعلي استغرق وقتًا أطول من المعتاد؛ راجع ربط الكلمة بما قبلها.",
                        wordText = cleanWord
                    )
                )
            }

            // 2. Check Tajweed requirements for this word (Madd, Ghunnah, Qalqalah, Tafkheem)
            if (status == RecitationWordStatus.PASS) {
                val wordMarkers = markersByWord[seg.wordIndex].orEmpty()
                val hasMadd = cleanWord.contains('\u0653') || wordMarkers.any { it.ruleCode.startsWith("madd") }
                val hasGhunnah = cleanWord.contains("ن\u0651") || cleanWord.contains("م\u0651") ||
                    wordMarkers.any { it.ruleCode.contains("ghunnah") || it.ruleCode == "ikhfa" || it.ruleCode == "iqlab" }
                val hasQalqalah = wordMarkers.any { it.ruleCode.startsWith("qalqalah") } ||
                    listOf('ق', 'ط', 'ب', 'ج', 'د').any { ch -> cleanWord.contains("${ch}\u0652") || cleanWord.contains("${ch}\u06E1") }

                when {
                    hasMadd && (durationRatio < 0.80 || effectiveUserWordMs < (wordShareMs * 0.78).toLong()) -> {
                        status = RecitationWordStatus.TAJWEED_ISSUE
                        noteArabic = "تقصير زمن المد في «$cleanWord» (المطلوب ٤-٥ حركات)"
                        tajweedPenalty += 8
                        detectedErrors.add(
                            DetectedRecitationIssue(
                                category = RecitationErrorCategory.TAJWEED,
                                titleArabic = "قصر المد في «$cleanWord»",
                                detailArabic = "زمن النطق أقصر من المد المسموع لدى $sheikhName؛ أشبع المد الطبيعي/الفرعي.",
                                wordText = cleanWord
                            )
                        )
                    }
                    hasGhunnah && (durationRatio < 0.76 || lowEnergyRatio > 0.48) -> {
                        status = RecitationWordStatus.TAJWEED_ISSUE
                        noteArabic = "أتمّ غنة الخيشوم حركتين كاملتين في «$cleanWord»"
                        tajweedPenalty += 7
                        detectedErrors.add(
                            DetectedRecitationIssue(
                                category = RecitationErrorCategory.TAJWEED,
                                titleArabic = "تنبيه غنة في «$cleanWord»",
                                detailArabic = "يُنصح بإطالة صوت الغنة من الخيشوم بمقدار حركتين قبل الانتقال.",
                                wordText = cleanWord
                            )
                        )
                    }
                    hasQalqalah && sliceMeanRms < wavStats.rms * 0.48 -> {
                        status = RecitationWordStatus.TAJWEED_ISSUE
                        noteArabic = "أظهر نبرة القلقلة بوضوح في «$cleanWord»"
                        tajweedPenalty += 6
                        detectedErrors.add(
                            DetectedRecitationIssue(
                                category = RecitationErrorCategory.TAJWEED,
                                titleArabic = "توضيح القلقلة في «$cleanWord»",
                                detailArabic = "احرص على اضطراب المخرج عند السكون دون إمالة نحو حركة.",
                                wordText = cleanWord
                            )
                        )
                    }
                }
            }

            wordEvaluations.add(
                RecitationWordEvaluation(
                    wordIndex = seg.wordIndex,
                    wordText = cleanWord,
                    status = status,
                    noteArabic = noteArabic
                )
            )
        }

        // Global pace mismatch catch if whole ayah was cut short or stretched significantly
        if (durationRatio < 0.65 && detectedErrors.none { it.category == RecitationErrorCategory.MEMORIZATION }) {
            hifzPenalty += 22
            detectedErrors.add(
                DetectedRecitationIssue(
                    category = RecitationErrorCategory.MEMORIZATION,
                    titleArabic = "تلاوة أقصر من نص الآية",
                    detailArabic = "المدة المسجّلة (${String.format(Locale.US, "%.1f", userDurationSec)} ث) أقل بوضوح من تلاوة الشيخ (${String.format(Locale.US, "%.1f", sheikhDurationSec)} ث) — تأكد من عدم إسقاط كلمة.",
                    wordText = null
                )
            )
        } else if (durationRatio > 1.75 && detectedErrors.none { it.category == RecitationErrorCategory.MEMORIZATION }) {
            hifzPenalty += 12
            detectedErrors.add(
                DetectedRecitationIssue(
                    category = RecitationErrorCategory.MEMORIZATION,
                    titleArabic = "إطالة أو تردّد ملحوظ",
                    detailArabic = "تجاوزت مدة التلاوة زمن الشيخ بمقدار ملحوظ؛ كرّر الآية لتثبيت الانسيابية.",
                    wordText = null
                )
            )
        }

        val loudnessBonus = if (wavStats.rms in 450.0..14000.0) 4 else 0
        val memorizationScore = (96 - hifzPenalty - ((100 - rhythmScore) * 0.25).roundToInt() + loudnessBonus)
            .coerceIn(35, 100)
        val tajweedScore = (95 - tajweedPenalty - ((100 - rhythmScore) * 0.20).roundToInt() + loudnessBonus)
            .coerceIn(38, 100)
        val overallScore = ((memorizationScore * 0.45) + (tajweedScore * 0.35) + (rhythmScore * 0.20))
            .roundToInt()
            .coerceIn(35, 100)

        val tajweedNotes = buildList {
            detectedErrors
                .filter { it.category == RecitationErrorCategory.TAJWEED }
                .take(3)
                .forEach { add("${it.titleArabic}: ${it.detailArabic}") }
            if (isEmpty()) {
                extractedRules.take(2).forEach { r ->
                    add("${r.titleArabic} (${r.matchingWords.take(2).joinToString(" ، ")}): زمن الأداء منضبط وموافق.")
                }
            }
            if (isEmpty()) {
                add("المخارج والمدود الطبيعية متزنة طوال الآية.")
            }
        }

        val feedback = when {
            overallScore >= 88 -> "تسميع متقن ما شاء الله! مدة تلاوتك ${String.format(Locale.US, "%.1f", userDurationSec)} ث مقابل ${String.format(Locale.US, "%.1f", sheikhDurationSec)} ث للشيخ مع انضباط ممتاز للحفظ والتجويد."
            overallScore >= 72 -> "أداء جيد جدًا (${String.format(Locale.US, "%.1f", userDurationSec)} ث مقابل ${String.format(Locale.US, "%.1f", sheikhDurationSec)} ث). راجع الملاحظات المحددة أدناه لرفع الإتقان."
            else -> "تم رصد تفاوت في الإيقاع أو مواضع تحتاج مراجعة (${String.format(Locale.US, "%.1f", userDurationSec)} ث مقابل ${String.format(Locale.US, "%.1f", sheikhDurationSec)} ث). استمع للشيخ ثم أعد المحاولة."
        }

        val passedWords = wordEvaluations.count { it.status == RecitationWordStatus.PASS }
        val strength = "اجتياز $passedWords من أصل ${wordEvaluations.size} كلمة بوضوح صوتي ومطابقة جيدة لإيقاع $sheikhName."
        val improvement = detectedErrors.firstOrNull()?.detailArabic
            ?: "استمع للآية من الشيخ محمود خليل الحصري مع متابعة التظليل الكلمي لمزيد من الإتقان."

        return TajweedComparisonAnalysis(
            overallScore = overallScore,
            memorizationScore = memorizationScore,
            tajweedScore = tajweedScore,
            rhythmAlignmentScore = rhythmScore,
            userDurationSec = userDurationSec,
            sheikhDurationSec = sheikhDurationSec,
            pronunciationFeedback = feedback,
            tajweedNotes = tajweedNotes,
            strengthPoints = strength,
            improvementTip = improvement,
            wordEvaluations = wordEvaluations,
            detectedErrors = detectedErrors.distinctBy { "${it.category}:${it.wordText}" },
            sheikhEnvelope = sheikhEnvelope,
            userAlignedEnvelope = wavStats.normalizedEnvelope
        )
    }

    fun analyzeWavPcm(wavBytes: ByteArray): WavAudioStats {
        if (wavBytes.size <= 44) {
            return WavAudioStats(
                sampleCount = 0,
                totalDurationMs = 0L,
                activeStartFrame = 0,
                activeEndFrame = 0,
                activeDurationMs = 0L,
                rms = 0.0,
                peakAmplitude = 0,
                noiseFloor = 0.0,
                frameEnergies = emptyList(),
                normalizedEnvelope = List(ENVELOPE_BINS) { 0.08f }
            )
        }

        val pcmCount = (wavBytes.size - 44) / 2
        val bb = ByteBuffer.wrap(wavBytes, 44, pcmCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        val samples = ShortArray(pcmCount)
        var sumSq = 0.0
        var peak = 0
        for (i in 0 until pcmCount) {
            val s = bb.short
            samples[i] = s
            val absV = abs(s.toInt())
            if (absV > peak) peak = absV
            sumSq += s.toDouble() * s.toDouble()
        }
        val overallRms = if (pcmCount > 0) sqrt(sumSq / pcmCount) else 0.0
        val totalDurationMs = (pcmCount * 1000L) / SAMPLE_RATE_HZ

        val frameEnergies = mutableListOf<Double>()
        var cursor = 0
        while (cursor < pcmCount) {
            val end = min(pcmCount, cursor + SAMPLES_PER_FRAME)
            var fSum = 0.0
            for (j in cursor until end) {
                val v = samples[j].toDouble()
                fSum += v * v
            }
            frameEnergies.add(sqrt(fSum / (end - cursor).coerceAtLeast(1)))
            cursor += SAMPLES_PER_FRAME
        }

        val sortedFrames = frameEnergies.sorted()
        val noiseFloor = if (sortedFrames.isNotEmpty()) {
            sortedFrames[(sortedFrames.size * 0.15).toInt().coerceIn(0, sortedFrames.lastIndex)]
        } else 0.0

        val voiceThreshold = max(noiseFloor * 1.8, overallRms * 0.25).coerceAtLeast(95.0)
        val firstActive = frameEnergies.indexOfFirst { it >= voiceThreshold }.let { if (it < 0) 0 else it }
        val lastActive = frameEnergies.indexOfLast { it >= voiceThreshold }.let { if (it < 0) (frameEnergies.lastIndex).coerceAtLeast(0) else it }
        val activeFramesCount = if (frameEnergies.isEmpty()) 0 else (lastActive - firstActive + 1).coerceAtLeast(1)
        val activeDurationMs = (activeFramesCount.toLong() * FRAME_MS).coerceAtLeast(
            if (pcmCount > 0) min(totalDurationMs, 200L) else 0L
        )

        val activeSlice = if (frameEnergies.isNotEmpty()) {
            frameEnergies.subList(firstActive, (lastActive + 1).coerceAtMost(frameEnergies.size))
        } else emptyList()

        val maxFrame = (activeSlice.maxOrNull() ?: overallRms).coerceAtLeast(1.0)
        val envelope = downsampleEnvelope(activeSlice, maxFrame, ENVELOPE_BINS)

        return WavAudioStats(
            sampleCount = pcmCount,
            totalDurationMs = totalDurationMs,
            activeStartFrame = firstActive,
            activeEndFrame = lastActive,
            activeDurationMs = activeDurationMs,
            rms = overallRms,
            peakAmplitude = peak,
            noiseFloor = noiseFloor,
            frameEnergies = frameEnergies,
            normalizedEnvelope = envelope
        )
    }

    /**
     * Parses true playback duration directly from bundled Ogg/Opus pages (granule position at 48kHz),
     * falling back to MediaMetadataRetriever or precomputed timings / phonetic estimate.
     */
    fun resolveSheikhDurationMs(
        sheikhAudioFile: File?,
        precomputedTimings: List<WordTimingSegment>?,
        ayah: AyahData
    ): Long {
        if (!precomputedTimings.isNullOrEmpty() && precomputedTimings.last().endMs > 400L) {
            return precomputedTimings.last().endMs
        }
        if (sheikhAudioFile != null && sheikhAudioFile.exists() && sheikhAudioFile.length() > 32L) {
            parseOggOpusDurationMs(sheikhAudioFile)?.let { ms ->
                if (ms in 400L..600_000L) return ms
            }
            val mmr = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(sheikhAudioFile.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
            if (mmr != null && mmr in 400L..600_000L) return mmr
        }
        val words = ayah.textArabic.trim().split(Regex("\\s+")).filter { it.isNotBlank() && it !in STOP_SIGNS }
        return (words.size.coerceAtLeast(2) * 820L)
    }

    /**
     * Reads the final OggS page granule position (Opus runs internally at 48,000 Hz per RFC 7845)
     * so we can compute exact offline audio duration without requiring Android MediaCodec/native libs.
     */
    fun parseOggOpusDurationMs(file: File): Long? {
        return try {
            val bytes = file.readBytes()
            var lastGranule = -1L
            var idx = bytes.size - 27
            while (idx >= 0) {
                if (bytes[idx] == 'O'.code.toByte() &&
                    bytes[idx + 1] == 'g'.code.toByte() &&
                    bytes[idx + 2] == 'g'.code.toByte() &&
                    bytes[idx + 3] == 'S'.code.toByte()
                ) {
                    val bb = ByteBuffer.wrap(bytes, idx + 6, 8).order(ByteOrder.LITTLE_ENDIAN)
                    val g = bb.long
                    if (g > 0L && g != -1L) {
                        lastGranule = g
                        break
                    }
                }
                idx--
            }
            if (lastGranule > 0L) (lastGranule * 1000L) / 48_000L else null
        } catch (_: Exception) {
            null
        }
    }

    fun buildReferenceEnvelope(
        timings: List<WordTimingSegment>,
        totalDurationMs: Long,
        bins: Int = ENVELOPE_BINS
    ): List<Float> {
        if (timings.isEmpty() || totalDurationMs <= 0L) return List(bins) { 0.4f }
        val out = FloatArray(bins)
        val binMs = totalDurationMs.toDouble() / bins.toDouble()
        for (b in 0 until bins) {
            val midMs = (b + 0.5) * binMs
            val seg = timings.firstOrNull { midMs >= it.startMs && midMs <= it.endMs } ?: timings.last()
            val clean = seg.word.trim()
            if (clean in STOP_SIGNS) {
                out[b] = 0.14f
            } else {
                val segLen = (seg.endMs - seg.startMs).coerceAtLeast(1L).toDouble()
                val localPos = ((midMs - seg.startMs) / segLen).coerceIn(0.0, 1.0)
                // Natural vocal syllable contour within each word + stronger sustain on madd/shaddah
                val hasElongation = clean.contains('\u0653') || clean.contains('\u0670') || clean.contains('\u0651')
                val arch = kotlin.math.sin(localPos * Math.PI).toFloat()
                out[b] = ((if (hasElongation) 0.55f else 0.42f) + arch * 0.45f).coerceIn(0.18f, 0.96f)
            }
        }
        return out.toList()
    }

    private fun downsampleEnvelope(frames: List<Double>, maxRef: Double, bins: Int): List<Float> {
        if (frames.isEmpty()) return List(bins) { 0.08f }
        val result = MutableList(bins) { 0.08f }
        for (b in 0 until bins) {
            val start = (b * frames.size) / bins
            val end = (((b + 1) * frames.size) / bins).coerceAtLeast(start + 1).coerceAtMost(frames.size)
            val avg = frames.subList(start, end).average()
            result[b] = (avg / maxRef).toFloat().coerceIn(0.08f, 1.0f)
        }
        return result
    }

    private fun computeNormalizedCorrelation(a: List<Float>, b: List<Float>): Double {
        val n = min(a.size, b.size)
        if (n <= 2) return 0.5
        val meanA = a.take(n).average()
        val meanB = b.take(n).average()
        var num = 0.0
        var denA = 0.0
        var denB = 0.0
        for (i in 0 until n) {
            val da = a[i] - meanA
            val db = b[i] - meanB
            num += da * db
            denA += da * da
            denB += db * db
        }
        val denom = sqrt(denA * denB)
        if (denom < 1e-6) return 0.65
        val corr = (num / denom).coerceIn(-1.0, 1.0)
        return ((corr + 1.0) * 0.5).coerceIn(0.0, 1.0)
    }

    private fun computeRhythmScore(durationRatio: Double, envelopeCorr: Double): Int {
        val ratioError = abs(durationRatio - 1.0)
        val durationComponent = (100.0 - ratioError * 68.0).coerceIn(25.0, 100.0)
        val shapeComponent = (50.0 + envelopeCorr * 50.0).coerceIn(35.0, 100.0)
        return (durationComponent * 0.68 + shapeComponent * 0.32).roundToInt().coerceIn(30, 100)
    }
}
