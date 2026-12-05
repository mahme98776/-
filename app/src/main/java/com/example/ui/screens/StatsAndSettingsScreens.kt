package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ProgressDateHelper
import com.example.core.UserExtrasSettings
import com.example.data.local.SpiritualSeedData
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.example.ui.components.BackgroundColorControlBar
import com.example.ui.components.FontColorSpectrumBar
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.normalizeThemeId
import com.example.ui.viewmodel.ToolsSection
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StatsScreen(
    progress: ReadingProgress,
    bookmarkCount: Int = 0,
    monthlyHeatmap: Map<String, Int> = emptyMap(),
    onBack: (() -> Unit)? = null
) {
    val weekDays = remember { ProgressDateHelper.trailingWeekDayLabelsArabic() }
    val weekly = progress.weeklyPages.ifEmpty { listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L) }
    val maxDay = (weekly.maxOrNull() ?: 1L).coerceAtLeast(4L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("stats_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("رجوع", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "الإحصائيات والإنجازات",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = if (onBack != null) Modifier.padding(start = 12.dp) else Modifier.fillMaxWidth()
                )
            }
        }

        // Summary KPI Grid
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatKpiCard("صفحات اليوم", "${progress.pagesReadToday}", Modifier.weight(1f))
                StatKpiCard("إجمالي الصفحات", "${progress.totalPagesRead}", Modifier.weight(1f))
                StatKpiCard("سلسلة الأيام", "${progress.currentStreak}", Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatKpiCard("الختمات المنجزة", "${progress.completedKhatmas}", Modifier.weight(1f))
                StatKpiCard("السور المحفوظة", "${progress.memorizedSurahs.size}", Modifier.weight(1f))
                StatKpiCard("العلامات المرجعية", "$bookmarkCount", Modifier.weight(1f))
            }
        }

        // Weekly Canvas Bar Chart
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.26f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "قراءة آخر 7 أيام (بالصفحات)",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val barColor = MaterialTheme.colorScheme.secondary
                    val baseBarColor = MaterialTheme.colorScheme.primary
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            ) {
                                val barCount = 7
                                val slot = size.width / barCount
                                val barW = slot * 0.45f
                                weekly.take(7).forEachIndexed { idx, pages ->
                                    val frac = (pages.toFloat() / maxDay.toFloat()).coerceIn(0.06f, 1f)
                                    val barH = size.height * frac
                                    val left = idx * slot + (slot - barW) / 2f
                                    drawRoundRect(
                                        color = if (idx == 6) barColor else baseBarColor.copy(alpha = 0.72f),
                                        topLeft = Offset(left, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                weekDays.forEachIndexed { idx, d ->
                                    Text(
                                        text = d,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (idx == 6) FontWeight.Bold else FontWeight.Normal,
                                        color = if (idx == 6) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Monthly 30-Day Activity Consistency Heatmap
        item {
            val thirtyDays = remember(monthlyHeatmap) {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val cal = Calendar.getInstance()
                (29 downTo 0).map { offset ->
                    val c = cal.clone() as Calendar
                    c.add(Calendar.DAY_OF_YEAR, -offset)
                    val iso = fmt.format(c.time)
                    iso to (monthlyHeatmap[iso] ?: 0)
                }
            }
            val activeDaysCount = remember(thirtyDays) { thirtyDays.count { it.second > 0 } }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("stats_monthly_heatmap_card"),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.26f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("السجل الشهري للالتزام (30 يومًا)", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "$activeDaysCount / 30 يوم نشط",
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        thirtyDays.chunked(10).forEach { rowCells ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowCells.forEach { (dateIso, count) ->
                                    val cellColor = when {
                                        count >= 3 -> EmeraldPrimary
                                        count == 2 -> EmeraldPrimary.copy(alpha = 0.65f)
                                        count == 1 -> GoldAccent.copy(alpha = 0.72f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cellColor)
                                            .testTag("heatmap_cell_$dateIso"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (count > 0) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "يمثل كل مربع يومًا خلال الشهر الأخير ويزداد عمق اللون مع كثافة القراءة أو التسميع أو السنن.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Achievements
        item {
            Text(
                text = "شارات الإنجاز (10 شارات)",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            )
        }
        items(SpiritualSeedData.achievements, key = { it.id }) { ach ->
            val unlocked = progress.unlockedAchievements.contains(ach.id)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (unlocked) 1.5.dp else 1.dp,
                    color = if (unlocked) EmeraldPrimary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(ach.badgeEmoji, style = MaterialTheme.typography.headlineSmall)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ach.titleArabic,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            ach.requirementArabic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f)
                        )
                    }
                    Surface(
                        color = if (unlocked) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (unlocked) "مكتمل" else "قيد السعي",
                            color = if (unlocked) Color.White else MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

@Composable
private fun StatKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f)
            )
        }
    }
}

private data class SettingsOrderedToolEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Two-Tier Senior-Friendly Settings Screen:
 * Tier 1 (Top): Essential controls for seniors — Font Size (slider + +/- buttons), Font Family & Color,
 *   Background / Day & Night / OLED, Offline Al-Husary Reciter + Vocal Clarity EQ + Slow/Normal Speed,
 *   Optional Google Sign-In.
 * Tier 2 (Bottom, cleanly ordered): Extended Spiritual & Learning Features including Memorization & Practice
 *   (الحفظ والتسميع والتدريب), Voice Comparison, Tafsir/I'rab, Tajweed, Contemplation, Hadiths, Adhkar,
 *   Sunnah/Qada, Prophet Stories, Quran Duas & Quiz, Silent Prayer Times, Qibla Compass, Khatma, Stats.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndCustomizationScreen(
    profile: UserSettingsProfile,
    ramadanPreviewOverride: Boolean,
    audioSpeed: Float = 1.0f,
    sleepTimerRemainingMs: Long = 0L,
    stopAfterCurrentSurah: Boolean = false,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onSetAudioSpeed: (Float) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepAfterCurrentSurah: (Boolean) -> Unit = {},
    onToggleRamadanPreview: (Boolean) -> Unit,
    onOpenTool: (ToolsSection) -> Unit = {},
    onOpenStats: () -> Unit = {},
    onBackHome: () -> Unit = {},
    onSignOut: () -> Unit,
    isCloudSyncEnabled: Boolean = false,
    userExtras: UserExtrasSettings = UserExtrasSettings(),
    onUpdateUserExtras: ((UserExtrasSettings) -> UserExtrasSettings) -> Unit = {}
) {
    val orderedExtendedTools = remember(onOpenTool, onOpenStats) {
        listOf(
            SettingsOrderedToolEntry(
                title = "مركز الحفظ والتسميع والتدريب",
                subtitle = "التلقين، التكرار الصوتي، بنك الأخطاء، المتشابهات والاختبار بدون إنترنت",
                icon = Icons.Default.Psychology,
                accent = EmeraldPrimary,
                testTag = "settings_tool_memorization",
                onClick = { onOpenTool(ToolsSection.MEMORIZATION) }
            ),
            SettingsOrderedToolEntry(
                title = "المقارنة الصوتية مع الشيخ الحصري",
                subtitle = "سجّل تلاوتك وقارنها بصوت الشيخ محمود خليل الحصري مع رسم الموجة",
                icon = Icons.Default.GraphicEq,
                accent = BlueAccent,
                testTag = "settings_tool_voice_compare",
                onClick = { onOpenTool(ToolsSection.VOICE_COMPARE) }
            ),
            SettingsOrderedToolEntry(
                title = "التفسير المعتمد والإعراب",
                subtitle = "المختصر في تفسير القرآن × التفسير الميسر والتفسير الموضوعي",
                icon = Icons.Default.Book,
                accent = GoldAccent,
                testTag = "settings_tool_thematic_tafsir",
                onClick = { onOpenTool(ToolsSection.THEMATIC_TAFSIR) }
            ),
            SettingsOrderedToolEntry(
                title = "أحكام التجويد المعتمدة",
                subtitle = "دليل ٢٢ حكمًا للتجويد برواية حفص مع أمثلة وتلوين المصحف",
                icon = Icons.Default.ColorLens,
                accent = OrangeAccent,
                testTag = "settings_tool_tajweed",
                onClick = { onOpenTool(ToolsSection.TAJWEED) }
            ),
            SettingsOrderedToolEntry(
                title = "التأمل في ملكوت الله وسنة رسوله",
                subtitle = "موسوعة الإعجاز العلمي الموثّق في القرآن الكريم وصحيح السنة",
                icon = Icons.Default.AutoAwesome,
                accent = EmeraldPrimary,
                testTag = "settings_tool_contemplation",
                onClick = { onOpenTool(ToolsSection.CONTEMPLATION) }
            ),
            SettingsOrderedToolEntry(
                title = "مكتبة الحديث النبوي الشريف",
                subtitle = "أحاديث صحيحة بالتخريج والفوائد والبحث السريع بدون إنترنت",
                icon = Icons.Default.Verified,
                accent = GoldAccent,
                testTag = "settings_tool_hadiths",
                onClick = { onOpenTool(ToolsSection.HADITHS) }
            ),
            SettingsOrderedToolEntry(
                title = "الأذكار اليومية والمسبحة",
                subtitle = "أذكار الصباح والمساء والنوم وبعد الصلاة مع عدّاد تسبيح كبير",
                icon = Icons.Default.Favorite,
                accent = BlueAccent,
                testTag = "settings_tool_adhkar",
                onClick = { onOpenTool(ToolsSection.ADHKAR) }
            ),
            SettingsOrderedToolEntry(
                title = "السنن الرواتب وقضاء الصلوات",
                subtitle = "متابعة السنن الرواتب والوتر والضحى وسجل قضاء الصلوات الفائتة",
                icon = Icons.Default.Verified,
                accent = OrangeAccent,
                testTag = "settings_tool_sunnah_tracker",
                onClick = { onOpenTool(ToolsSection.SUNNAH_TRACKER) }
            ),
            SettingsOrderedToolEntry(
                title = "قصص الأنبياء والأدعية والاختبار",
                subtitle = "قصص الأنبياء كاملة مع الآيات المرتبطة والعبرة المستفادة",
                icon = Icons.Default.AutoStories,
                accent = EmeraldPrimary,
                testTag = "settings_tool_prophet_stories",
                onClick = { onOpenTool(ToolsSection.PROPHET_STORIES) }
            ),
            SettingsOrderedToolEntry(
                title = "الأدعية القرآنية والاختبار التدبّري",
                subtitle = "جوامع الأدعية في القرآن الكريم وقوائم التلاوة الهادئة",
                icon = Icons.Default.AutoAwesome,
                accent = GoldAccent,
                testTag = "settings_tool_quran_duas_quiz",
                onClick = { onOpenTool(ToolsSection.QURAN_DUAS_QUIZ) }
            ),
            SettingsOrderedToolEntry(
                title = "مواقيت الصلاة (عرض صامت)",
                subtitle = "حساب فلكي دقيق لمواقيت الصلوات الخمس حسب موقعك بدون إنترنت",
                icon = Icons.Default.AccessTime,
                accent = BlueAccent,
                testTag = "settings_tool_prayer",
                onClick = { onOpenTool(ToolsSection.PRAYER) }
            ),
            SettingsOrderedToolEntry(
                title = "بوصلة القبلة",
                subtitle = "تحديد اتجاه الكعبة المشرفة بالبوصلة الفلكية بدون إنترنت",
                icon = Icons.Default.Explore,
                accent = OrangeAccent,
                testTag = "settings_tool_qibla",
                onClick = { onOpenTool(ToolsSection.QIBLA) }
            ),
            SettingsOrderedToolEntry(
                title = "خطة الختمة الفردية",
                subtitle = "جداول ختم القرآن في 7 أو 15 أو 30 أو 60 يومًا",
                icon = Icons.Default.AutoStories,
                accent = EmeraldPrimary,
                testTag = "settings_tool_khatma",
                onClick = { onOpenTool(ToolsSection.KHATMA) }
            ),
            SettingsOrderedToolEntry(
                title = "إحصائيات القراءة والإنجازات",
                subtitle = "متابعة الصفحات اليومية، سلسلة الأيام، وشارات الختم",
                icon = Icons.Default.BarChart,
                accent = GoldAccent,
                testTag = "settings_tool_stats",
                onClick = onOpenStats
            )
        )
    }

    val unifiedBg = MaterialTheme.colorScheme.background
    val unifiedText = MaterialTheme.colorScheme.onBackground
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.26f))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(unifiedBg)
    ) {
        Surface(
            color = unifiedBg,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBackHome,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = unifiedText
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("رجوع", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = unifiedText)
                }
                Text(
                    text = "الإعدادات",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = unifiedText
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("settings_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. حجم الخط والمسافات
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = unifiedBg)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "١. حجم خط المصحف (${profile.quranFontSizeSp} sp)",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = unifiedText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = (profile.quranFontSizeSp - 2L).coerceIn(20L, 48L)
                                    onUpdateSettings(mapOf("quranFontSizeSp" to next))
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_font_dec")
                            ) {
                                Text("تصغير -", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = (profile.quranFontSizeSp + 2L).coerceIn(20L, 48L)
                                    onUpdateSettings(mapOf("quranFontSizeSp" to next))
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_font_inc")
                            ) {
                                Text("تكبير +", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Slider(
                            value = profile.quranFontSizeSp.toFloat().coerceIn(20f, 48f),
                            onValueChange = { onUpdateSettings(mapOf("quranFontSizeSp" to it.toLong())) },
                            valueRange = 20f..48f
                        )
                        Text(
                            text = "تباعد الأسطر في المصحف",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                1L to "مضغوط",
                                2L to "متوسط",
                                3L to "واسع مريح"
                            ).forEach { (lvl, label) ->
                                FilterChip(
                                    selected = profile.lineSpacingLevel == lvl,
                                    onClick = { onUpdateSettings(mapOf("lineSpacingLevel" to lvl)) },
                                    label = { Text(label, fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. نوع الخط ولون النص
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = unifiedBg)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "٢. نوع الخط الموحّد ولونه",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = unifiedText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "amiri_quran" to "أميري قرآن (الموصى به)",
                                "scheherazade" to "شهرزاد العثماني",
                                "amiri" to "أميري الواضح",
                                "cairo" to "القاهرة الحديث"
                            ).forEach { (fid, label) ->
                                FilterChip(
                                    selected = profile.fontFamilyId == fid,
                                    onClick = { onUpdateSettings(mapOf("fontFamilyId" to fid)) },
                                    label = { Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .testTag("settings_font_$fid")
                                )
                            }
                        }

                        FontColorSpectrumBar(
                            currentColorHex = profile.customTextHex,
                            onSelectColorHex = { hex -> onUpdateSettings(mapOf("customTextHex" to hex)) },
                            customBgHex = profile.customBgHex
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تلوين أحكام التجويد", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = unifiedText)
                                Text(
                                    text = if (profile.tajweedColorsEnabled) {
                                        "مفعّل: تظهر الحروف بألوان التجويد"
                                    } else {
                                        "موقَف: لون الخط موحّد وهادئ للعين"
                                    },
                                    fontSize = 18.sp,
                                    color = unifiedText.copy(alpha = 0.78f)
                                )
                            }
                            Switch(
                                checked = profile.tajweedColorsEnabled,
                                onCheckedChange = { onUpdateSettings(mapOf("tajweedColorsEnabled" to it)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_tajweed_switch")
                            )
                        }
                    }
                }
            }

            // 3. لون الخلفية والمظهر والتباين لكبار السن
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = unifiedBg)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "٣. لون الخلفية الموحّدة والمظهر",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = unifiedText
                        )
                        val normalizedCurrentTheme = normalizeThemeId(profile.themeId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                "light" to "الوضع النهاري",
                                "night" to "الوضع الليلي"
                            ).forEach { (id, label) ->
                                FilterChip(
                                    selected = normalizedCurrentTheme == id,
                                    onClick = {
                                        onUpdateSettings(mapOf("themeId" to id, "customBgHex" to ""))
                                    },
                                    label = { Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("settings_theme_${id}_chip")
                                )
                            }
                        }

                        BackgroundColorControlBar(
                            currentBgHex = profile.customBgHex,
                            onSelectBgHex = { hex -> onUpdateSettings(mapOf("customBgHex" to hex)) }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("وضع OLED الأسود الخالص", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "خلفية سوداء خالصة لإراحة العين وتوفير البطارية",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = userExtras.ultraBatteryOledMode,
                                onCheckedChange = { en -> onUpdateUserExtras { it.copy(ultraBatteryOledMode = en) } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_oled_battery_switch")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("التحول الليلي التلقائي بعد الغروب", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "ينتقل تلقائيًا للوضع الليلي عند أذان المغرب",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.smartNightMode,
                                onCheckedChange = { onUpdateSettings(mapOf("smartNightMode" to it)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تباين عالٍ لضعف البصر وكبار السن", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "تعزيز تباين النصوص والأزرار لوضوح مريح دائمًا",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = userExtras.seniorLowVisionMode,
                                onCheckedChange = { en -> onUpdateUserExtras { it.copy(seniorLowVisionMode = en) } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_senior_vision_switch")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مظهر شهر رمضان المبارك", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "يفعّل تلقائيًا في شهر رمضان المبارك",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = ramadanPreviewOverride,
                                onCheckedChange = onToggleRamadanPreview,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ramadan_preview_switch")
                            )
                        }
                    }
                }
            }

            // 4. القارئ والصوت (الشيخ الحصري بدون إنترنت + صوت أوضح EQ + سرعة التلاوة + مؤقت النوم)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = unifiedBg)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "٤. القارئ والصوت (بدون إنترنت)",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = unifiedText
                        )
                        Surface(
                            color = unifiedBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reciter_husary_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = "القارئ",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "الشيخ محمود خليل الحصري (المرتل)",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = unifiedText
                                    )
                                    Text(
                                        text = "تلاوة واضحة وهادئة • مدمج ١٠٠٪ داخل التطبيق بدون إنترنت",
                                        fontSize = 18.sp,
                                        color = unifiedText.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("صوت أوضح (تقوية ترددات الكلام)", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = unifiedText)
                                Text(
                                    text = "يرفع جهارة الصوت ويوضّح مخارج الحروف أثناء التلاوة",
                                    fontSize = 18.sp,
                                    color = unifiedText.copy(alpha = 0.78f)
                                )
                            }
                            Switch(
                                checked = userExtras.clarityBoostEnabled,
                                onCheckedChange = { en -> onUpdateUserExtras { it.copy(clarityBoostEnabled = en) } },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_clarity_boost_switch")
                            )
                        }

                        Text(
                            text = "سرعة التلاوة",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = unifiedText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = audioSpeed < 0.95f,
                                onClick = { onSetAudioSpeed(0.85f) },
                                label = { Text("بطيء (0.85x)", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_speed_slow")
                            )
                            FilterChip(
                                selected = audioSpeed >= 0.95f,
                                onClick = { onSetAudioSpeed(1.0f) },
                                label = { Text("عادي (1.0x)", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_speed_normal")
                            )
                        }

                        val sleepRemainingMin = ((sleepTimerRemainingMs + 59_999L) / 60_000L).toInt()
                        Text(
                            text = when {
                                stopAfterCurrentSurah -> "مؤقت النوم: يتوقف بنهاية السورة الحالية"
                                sleepTimerRemainingMs > 0L -> "مؤقت النوم: يتوقف بعد $sleepRemainingMin دقيقة"
                                else -> "مؤقت النوم (إيقاف التلاوة تلقائيًا)"
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = unifiedText
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = sleepTimerRemainingMs <= 0L && !stopAfterCurrentSurah,
                                onClick = {
                                    onSetSleepTimerMinutes(0)
                                    onSetSleepAfterCurrentSurah(false)
                                },
                                label = { Text("إيقاف", fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_sleep_off")
                            )
                            FilterChip(
                                selected = sleepTimerRemainingMs in 1L..(15L * 60_000L + 1000L) && !stopAfterCurrentSurah,
                                onClick = {
                                    onSetSleepAfterCurrentSurah(false)
                                    onSetSleepTimerMinutes(15)
                                },
                                label = { Text("١٥ دقيقة", fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_sleep_15")
                            )
                            FilterChip(
                                selected = sleepTimerRemainingMs > (15L * 60_000L + 1000L) && !stopAfterCurrentSurah,
                                onClick = {
                                    onSetSleepAfterCurrentSurah(false)
                                    onSetSleepTimerMinutes(30)
                                },
                                label = { Text("٣٠ دقيقة", fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_sleep_30")
                            )
                            FilterChip(
                                selected = stopAfterCurrentSurah,
                                onClick = {
                                    onSetSleepTimerMinutes(0)
                                    onSetSleepAfterCurrentSurah(true)
                                },
                                label = { Text("نهاية السورة", fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_sleep_surah")
                            )
                        }
                    }
                }
            }

            // Tier 2 Header: الأقسام الإيمانية والعلمية الإضافية (مرتّبة بالأسفل)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "الأقسام والأدوات الإضافية (مرتّبة لكبار السن)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = unifiedText
                    )
                    Text(
                        text = "جميع الميزات الإضافية كالحفظ والتدريب والتفسير والتأمل والسنن والحديث منظمة هنا لكي تبقى الرئيسية بسيطة:",
                        fontSize = 18.sp,
                        color = unifiedText.copy(alpha = 0.78f)
                    )
                }
            }

            items(orderedExtendedTools, key = { it.testTag }) { entry ->
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .heightIn(min = 76.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = entry.onClick)
                        .testTag(entry.testTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(entry.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = entry.title,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = entry.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = unifiedText
                            )
                            Text(
                                text = entry.subtitle,
                                fontSize = 18.sp,
                                color = unifiedText.copy(alpha = 0.78f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "فتح",
                            tint = unifiedText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // 5. الحساب والصدقة الجارية
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = cardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = unifiedBg)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = GoldAccent)
                            Text(
                                text = "صدقة جارية • تطبيق رتّل مجاني بالكامل وخالٍ من الإعلانات.",
                                fontSize = 19.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isCloudSyncEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCloudSyncEnabled) "تسجيل الخروج" else "تسجيل الدخول بحساب Google للمزامنة",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}
