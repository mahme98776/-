package com.example.core

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.example.R
import com.example.data.model.AyahData
import com.example.data.model.HifzTargetRecord
import java.io.File
import java.io.FileOutputStream

/**
 * Advanced offline Hifz & Tasmi' analytics, placement assessment, 3-day review rule,
 * verse end-to-start link drills, recitation pace classification, and PNG certificates.
 */

data class AyahLinkDrill(
    val id: String,
    val fromSurah: Int,
    val fromAyah: Int,
    val endingWords: String,
    val expectedNextStart: String,
    val options: List<String>
)

data class PlacementQuestion(
    val id: String,
    val promptArabic: String,
    val options: List<String>,
    val correctIndex: Int
)

data class PlacementResult(
    val score: Int,
    val total: Int,
    val levelTitleArabic: String,
    val recommendedPaceId: String,
    val recommendedScheduleArabic: String
)

data class TajweedErrorStat(
    val categoryId: String,
    val labelArabic: String,
    val count: Int
)

object HifzAdvancedEngine {

    private const val DAY_MS = 86_400_000L

    // #3 Ending-of-Ayah -> Opening-of-Next-Ayah Link Drills
    fun generateEndToStartDrills(ayahs: List<AyahData>): List<AyahLinkDrill> {
        if (ayahs.size < 2) return emptyList()
        val drills = mutableListOf<AyahLinkDrill>()
        for (i in 0 until minOf(ayahs.lastIndex, 8)) {
            val cur = ayahs[i]
            val next = ayahs[i + 1]
            val curWords = cur.textArabic.trim().split(Regex("\\s+")).filter { it.length >= 2 }
            val nextWords = next.textArabic.trim().split(Regex("\\s+")).filter { it.length >= 2 }
            if (curWords.size < 2 || nextWords.size < 2) continue
            val ending = curWords.takeLast(3).joinToString(" ")
            val expectedStart = nextWords.take(3).joinToString(" ")

            val distractors = ayahs.filter { it.ayahNumber != next.ayahNumber }
                .mapNotNull { cand ->
                    val ws = cand.textArabic.trim().split(Regex("\\s+")).filter { it.length >= 2 }
                    if (ws.size >= 2) ws.take(3).joinToString(" ") else null
                }
                .filter { it != expectedStart }
                .distinct()
                .take(2)
            val fallback = listOf("وَبِالْآخِرَةِ هُمْ", "إِنَّ اللَّهَ عَلِيمٌ", "أُولَٰئِكَ هُمُ الْمُفْلِحُونَ")
                .filter { it != expectedStart }
            val allOptions = (listOf(expectedStart) + (distractors + fallback).distinct().take(2))
                .sortedBy { it.hashCode() }

            drills.add(
                AyahLinkDrill(
                    id = "link_${cur.surahNumber}_${cur.ayahNumber}",
                    fromSurah = cur.surahNumber,
                    fromAyah = cur.ayahNumber,
                    endingWords = "... $ending ﴿${cur.ayahNumber}﴾",
                    expectedNextStart = expectedStart,
                    options = allOptions
                )
            )
        }
        return drills
    }

    // #5 Mandatory 3-Day Recent-Hifz Review Queue
    fun getMandatory3DayRecentQueue(
        targets: List<HifzTargetRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<HifzTargetRecord> {
        val threeDaysAgo = nowMillis - (3L * DAY_MS)
        return targets.filter { rec ->
            val created = rec.confirmedAtMillis
            created >= threeDaysAgo || rec.reviewCount < 3
        }.sortedByDescending { it.confirmedAtMillis }
    }

    // #6 Placement Quiz Questions & Schedule Generator
    val placementQuestions: List<PlacementQuestion> = listOf(
        PlacementQuestion(
            id = "pl_1",
            promptArabic = "أكمل بعد قوله تعالى: ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ * مِن شَرِّ مَا خَلَقَ﴾:",
            options = listOf("وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "مَلِكِ النَّاسِ", "فَصَلِّ لِرَبِّكَ وَانْحَرْ"),
            correctIndex = 0
        ),
        PlacementQuestion(
            id = "pl_2",
            promptArabic = "تبدأ سورة الملك بـ:",
            options = listOf("تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ", "سَبَّحَ لِلَّهِ مَا فِي السَّمَاوَاتِ", "الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ"),
            correctIndex = 0
        ),
        PlacementQuestion(
            id = "pl_3",
            promptArabic = "ما خاتمة آية الكرسي الصحيحة؟",
            options = listOf("وَهُوَ الْعَلِيُّ الْعَظِيمُ", "وَهُوَ الْعَزِيزُ الْحَكِيمُ", "إِنَّ اللَّهَ غَفُورٌ رَّحِيمٌ"),
            correctIndex = 0
        ),
        PlacementQuestion(
            id = "pl_4",
            promptArabic = "الفرق بين آل عمران (133) والحديد (21) هو:",
            options = listOf("وسارعوا.. للمتقين مقابل سابقوا.. للذين آمنوا", "كلاهما يبدأ بسابقوا", "آل عمران تنتهي للظالمين"),
            correctIndex = 0
        ),
        PlacementQuestion(
            id = "pl_5",
            promptArabic = "في أي سورة تكررت ﴿فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ﴾؟",
            options = listOf("سورة الرحمن", "سورة الواقعة", "سورة القمر"),
            correctIndex = 0
        )
    )

    fun evaluatePlacementQuiz(correctCount: Int): PlacementResult {
        val total = placementQuestions.size
        val score = correctCount.coerceIn(0, total)
        return when {
            score >= 5 -> PlacementResult(
                score = score,
                total = total,
                levelTitleArabic = "المستوى المتقدم (الحافظ المتقن)",
                recommendedPaceId = "page_2",
                recommendedScheduleArabic = "مقترح لك: صفحتان يوميًا + تثبيت متشابهات السور + مراجعة 3 أجزاء أسبوعيًا."
            )
            score >= 3 -> PlacementResult(
                score = score,
                total = total,
                levelTitleArabic = "المستوى المتوسط (المثابر)",
                recommendedPaceId = "page_1",
                recommendedScheduleArabic = "مقترح لك: صفحة واحدة يوميًا + قاعدة مراجعة الـ 3 أيام للماضي القريب."
            )
            else -> PlacementResult(
                score = score,
                total = total,
                levelTitleArabic = "المستوى التأسيسي (البداية المباركة)",
                recommendedPaceId = "ayah_5",
                recommendedScheduleArabic = "مقترح لك: ٥ آيات يوميًا من جزء عمّ مع الترديد التلقائي والتسميع الصوتي."
            )
        }
    }

    // #7 Recurring Tajweed & Hifz Mistake Analytics
    fun buildMistakeAnalytics(mistakes: List<HifzMistakeEntry>): List<TajweedErrorStat> {
        val labels = mapOf(
            "tajweed" to "مخارج وأحكام التجويد",
            "mad" to "المدود وإطالة الحركات",
            "ghunnah" to "الغنة والإدغام والإخفاء",
            "qalqalah" to "القلقلة والوقف",
            "hifz" to "ثبات الحفظ وتبديل الكلمات"
        )
        val grouped = mistakes.groupBy { it.categoryId }
        return labels.map { (catId, label) ->
            TajweedErrorStat(
                categoryId = catId,
                labelArabic = label,
                count = grouped[catId]?.sumOf { it.occurrences } ?: 0
            )
        }.sortedByDescending { it.count }
    }

    // #9 Recitation Pace Classifier (Words per second heuristic)
    fun classifyRecitationPace(durationSec: Double, ayahText: String): RecitationPaceClass {
        val wordCount = ayahText.trim().split(Regex("\\s+")).count { it.length >= 2 }.coerceAtLeast(1)
        val sec = durationSec.coerceAtLeast(0.5)
        val wordsPerSec = wordCount / sec
        return when {
            wordsPerSec >= 1.55 -> RecitationPaceClass.HADR
            wordsPerSec >= 0.90 -> RecitationPaceClass.TADWIR
            else -> RecitationPaceClass.TAHQIQ
        }
    }

    // #10 Local PNG Hifz Achievement Certificate Exporter via FileProvider
    fun shareHifzCertificate(
        context: Context,
        holderName: String,
        memorizedSurahsCount: Int,
        memorizedJuzCount: Int,
        avgMasteryPercent: Int
    ): Result<Unit> = runCatching {
        val width = 1080
        val height = 1440
        val bitmap = createBitmap(width, height)
        try {
            val canvas = Canvas(bitmap)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF0A3A2B.toInt(), 0xFF104F3C.toInt(), 0xFF0A3A2B.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                color = 0xFFD4AF37.toInt()
            }
            canvas.drawRoundRect(RectF(44f, 44f, width - 44f, height - 44f), 42f, 42f, goldBorder)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFCF8EE.toInt()
            }
            canvas.drawRoundRect(RectF(78f, 150f, width - 78f, height - 160f), 34f, 34f, cardPaint)

            val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF

            val topBanner = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF5DE9C.toInt()
                textSize = 44f
                typeface = amiri
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("شَهَادَةُ إِتْقَانٍ وَحِفْظٍ — تَطْبِيقُ رَتِّلْ", width / 2f, 112f, topBanner)

            val bodyText = buildString {
                appendLine("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ")
                appendLine()
                appendLine("يَشْهَدُ مَرْكَزُ الْحِفْظِ وَالتَّسْمِيعِ بِتَطْبِيقِ «رَتِّلْ»")
                appendLine("بِإِنْجَازِ حَامِلِ الْقُرْآنِ:")
                appendLine("« $holderName »")
                appendLine()
                appendLine("• السُّوَرُ الْمَحْفُوظَةُ: $memorizedSurahsCount سُورَةً")
                appendLine("• الْأَجْزَاءُ الْمُتْقَنَةُ: $memorizedJuzCount جُزْءًا")
                appendLine("• مُعَدَّلُ التَّسْمِيعِ وَالتَّجْوِيدِ: $avgMasteryPercent%")
                appendLine()
                append("﴿خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ﴾")
            }

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF1A2520.toInt()
                textSize = 42f
                typeface = amiri
            }
            val layout = StaticLayout.Builder
                .obtain(bodyText, 0, bodyText.length, bodyPaint, width - 240)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(16f, 1.25f)
                .build()

            canvas.withSave {
                val top = (height / 2f - layout.height / 2f).coerceAtLeast(210f)
                translate(120f, top)
                layout.draw(this)
            }

            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD4AF37.toInt()
                textSize = 36f
                typeface = amiri
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("بارك الله لكم في القرآن ونفع بكم", width / 2f, height - 92f, footerPaint)

            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "rattel_hifz_certificate.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "شهادة إنجاز الحفظ من تطبيق رتّل: $memorizedSurahsCount سورة ($avgMasteryPercent% إتقان)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "مشاركة شهادة الحفظ").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } finally {
            bitmap.recycle()
        }
    }
}
