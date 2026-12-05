package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.QadaPrayerBalance
import com.example.core.QuranStudyExtrasCatalog
import com.example.core.SunnahPrayerDayLog
import com.example.core.ThematicAudioPlaylist
import com.example.core.UserExtrasSettings
import com.example.ui.components.GoldFramedCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranDuasAndQuizScreen(
    onJumpToAyah: (surah: Int, ayah: Int, playAudio: Boolean) -> Unit,
    onPlayThematicPlaylist: (ThematicAudioPlaylist) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = الأدعية القرآنية, 1 = قوائم السكينة الصوتية, 2 = الاختبار الأسبوعي
    var selectedCategory by remember { mutableStateOf("الكل") }
    val selectedQuizAnswers = remember { mutableStateMapOf<String, Int>() }

    val duaCategories = remember {
        listOf("الكل", "المغفرة والتوبة", "الثبات والهداية", "الأهل والذرية", "الرزق والعلم والرحمة")
    }
    val visibleDuas = remember(selectedCategory) {
        if (selectedCategory == "الكل") QuranStudyExtrasCatalog.quranicDuas
        else QuranStudyExtrasCatalog.quranicDuas.filter { it.categoryTitle == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("جوامع الأدعية القرآنية") },
                    modifier = Modifier.testTag("tab_quran_duas")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("قوائم التلاوة الموضوعية") },
                    modifier = Modifier.testTag("tab_thematic_playlists")
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("الاختبار التدبّري الأسبوعي") },
                    modifier = Modifier.testTag("tab_contemplation_quiz")
                )
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        duaCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                items(visibleDuas, key = { it.id }) { dua ->
                    GoldFramedCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        showPattern = false
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dua.categoryTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                                Text(
                                    text = "سورة ${dua.surahName} • آية ${dua.ayahNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = "﴿${dua.textArabic}﴾",
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 21.sp,
                                lineHeight = 36.sp
                            )
                            Text(
                                text = dua.lessonArabic,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onJumpToAyah(dua.surahNumber, dua.ayahNumber, false) },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("فتح في المصحف")
                                }
                                Button(
                                    onClick = { onJumpToAyah(dua.surahNumber, dua.ayahNumber, true) },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("استماع")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                items(QuranStudyExtrasCatalog.thematicAudioPlaylists, key = { it.id }) { playlist ->
                    GoldFramedCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        showPattern = true
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = playlist.titleArabic,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = playlist.descriptionArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "عدد المقاطع المتصلة: ${playlist.ayahRefs.size} آيات",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                            Button(
                                onClick = { onPlayThematicPlaylist(playlist) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                    .testTag("play_playlist_${playlist.id}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تشغيل القائمة المتصلة")
                            }
                        }
                    }
                }
            }

            else -> {
                val quizItems = QuranStudyExtrasCatalog.weeklyContemplationQuiz
                val answeredCount = selectedQuizAnswers.size
                val correctCount = quizItems.count { selectedQuizAnswers[it.id] == it.correctIndex }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text("اختبار تدبّر المعاني الأسبوعي", fontWeight = FontWeight.Bold)
                                    Text("النتيجة: $correctCount / ${quizItems.size} (تم حل $answeredCount سؤالًا)", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (answeredCount > 0) {
                                TextButton(onClick = { selectedQuizAnswers.clear() }) {
                                    Text("إعادة")
                                }
                            }
                        }
                    }
                }

                items(quizItems, key = { it.id }) { q ->
                    val chosenIdx = selectedQuizAnswers[q.id]
                    Card(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(q.surahRef, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(q.questionArabic, fontWeight = FontWeight.Bold, fontFamily = AmiriFontFamily, fontSize = 19.sp)
                            q.options.forEachIndexed { idx, opt ->
                                val isPicked = chosenIdx == idx
                                val isCorrectOpt = idx == q.correctIndex
                                val bg = when {
                                    chosenIdx == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    isCorrectOpt -> EmeraldPrimary.copy(alpha = 0.18f)
                                    isPicked -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                }
                                Surface(
                                    onClick = { if (chosenIdx == null) selectedQuizAnswers[q.id] = idx },
                                    color = bg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(opt, modifier = Modifier.weight(1f))
                                        if (chosenIdx != null && isCorrectOpt) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                        }
                                    }
                                }
                            }
                            if (chosenIdx != null) {
                                Text(
                                    text = q.explanationArabic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { onJumpToAyah(q.surahNumber, q.ayahNumber, false) }) {
                                    Text("مراجعة الآية في المصحف ←")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
fun SunnahAndQadaTrackerScreen(
    sunnahLog: SunnahPrayerDayLog,
    qadaBalance: QadaPrayerBalance,
    userExtras: UserExtrasSettings,
    onUpdateSunnahLog: ((SunnahPrayerDayLog) -> SunnahPrayerDayLog) -> Unit,
    onUpdateQadaBalance: ((QadaPrayerBalance) -> QadaPrayerBalance) -> Unit,
    onUpdateUserExtras: ((UserExtrasSettings) -> UserExtrasSettings) -> Unit,
    onOpenAdhkar: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // #37 Daily 12 Rawatib + Witr + Duha Tracker
        item {
            GoldFramedCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                showPattern = true
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val completedRakaat = sunnahLog.rawatibCountCompleted
                    Text(
                        text = "السنن الرواتب اليومية ($completedRakaat / 12 ركعة)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "«ما من عبد مسلم يصلي لله كل يوم ثنتي عشرة ركعة تطوعًا غير فريضة إلا بنى الله له بيتًا في الجنة»",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (completedRakaat / 12f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )

                    SunnahCheckboxRow("سنة الفجر القبلية (ركعتان)", sunnahLog.fajrSunnah2, "sunnah_fajr") { checked ->
                        onUpdateSunnahLog { it.copy(fajrSunnah2 = checked) }
                    }
                    SunnahCheckboxRow("سنة الظهر القبلية (4 ركعات)", sunnahLog.dhuhrBefore4, "sunnah_dhuhr_before") { checked ->
                        onUpdateSunnahLog { it.copy(dhuhrBefore4 = checked) }
                    }
                    SunnahCheckboxRow("سنة الظهر البعدية (ركعتان)", sunnahLog.dhuhrAfter2, "sunnah_dhuhr_after") { checked ->
                        onUpdateSunnahLog { it.copy(dhuhrAfter2 = checked) }
                    }
                    SunnahCheckboxRow("سنة المغرب البعدية (ركعتان)", sunnahLog.maghribAfter2, "sunnah_maghrib") { checked ->
                        onUpdateSunnahLog { it.copy(maghribAfter2 = checked) }
                    }
                    SunnahCheckboxRow("سنة العشاء البعدية (ركعتان)", sunnahLog.ishaAfter2, "sunnah_isha") { checked ->
                        onUpdateSunnahLog { it.copy(ishaAfter2 = checked) }
                    }

                    HorizontalDivider()
                    SunnahCheckboxRow("صلاة الضحى", sunnahLog.duhaDone, "sunnah_duha") { checked ->
                        onUpdateSunnahLog { it.copy(duhaDone = checked) }
                    }
                    SunnahCheckboxRow("صلاة الوتر", sunnahLog.witrDone, "sunnah_witr") { checked ->
                        onUpdateSunnahLog { it.copy(witrDone = checked) }
                    }
                }
            }
        }

        // #38 Post-Prayer Adhkar Banner Preference
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = GoldAccent)
                            Column {
                                Text("تذكير أذكار ما بعد الصلاة", fontWeight = FontWeight.Bold)
                                Text(
                                    "إظهار بطاقة تذكير لأذكار بعد الفريضة في الشاشة الرئيسية",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = userExtras.postPrayerAdhkarReminderEnabled,
                            onCheckedChange = { en ->
                                onUpdateUserExtras { it.copy(postPrayerAdhkarReminderEnabled = en) }
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAdhkar,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("فتح أذكار بعد الصلاة والسبحة")
                    }
                }
            }
        }

        // #37 Qada Prayers Ledger
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "سجل قضاء الصلوات الفائتة (المتبقي: ${qadaBalance.totalPending})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تابع قضاء الفوائت بإضافة رصيد القضاء وإنقاصه فور صلاتك له.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    QadaCounterRow("الفجر", qadaBalance.fajr) { delta ->
                        onUpdateQadaBalance { it.copy(fajr = (it.fajr + delta).coerceAtLeast(0)) }
                    }
                    QadaCounterRow("الظهر", qadaBalance.dhuhr) { delta ->
                        onUpdateQadaBalance { it.copy(dhuhr = (it.dhuhr + delta).coerceAtLeast(0)) }
                    }
                    QadaCounterRow("العصر", qadaBalance.asr) { delta ->
                        onUpdateQadaBalance { it.copy(asr = (it.asr + delta).coerceAtLeast(0)) }
                    }
                    QadaCounterRow("المغرب", qadaBalance.maghrib) { delta ->
                        onUpdateQadaBalance { it.copy(maghrib = (it.maghrib + delta).coerceAtLeast(0)) }
                    }
                    QadaCounterRow("العشاء", qadaBalance.isha) { delta ->
                        onUpdateQadaBalance { it.copy(isha = (it.isha + delta).coerceAtLeast(0)) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun SunnahCheckboxRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontWeight = FontWeight.Medium)
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun QadaCounterRow(
    prayerName: String,
    count: Int,
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(prayerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = { onDelta(-1) },
                enabled = count > 0
            ) {
                Icon(Icons.Default.Remove, contentDescription = "إنقاص قضاء $prayerName")
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (count == 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.secondary
            )
            IconButton(onClick = { onDelta(1) }) {
                Icon(Icons.Default.Add, contentDescription = "إضافة قضاء $prayerName")
            }
        }
    }
}
