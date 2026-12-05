package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.core.AyahMarginNote
import com.example.core.MushafDisplayStyle
import com.example.core.ParallelBookmarkSlot
import com.example.core.QuranStudyExtrasCatalog
import com.example.data.local.QuranSeedData
import com.example.data.model.AyahData
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderProgressAndStyleStrip(
    currentPage: Int,
    surahNumber: Int,
    visiblePageAyahs: List<AyahData>,
    mushafStyle: MushafDisplayStyle,
    khushuPureMode: Boolean,
    oneHandedBottomMode: Boolean,
    onSelectMushafStyle: (MushafDisplayStyle) -> Unit,
    onToggleKhushuPureMode: (Boolean) -> Unit,
    onToggleOneHandedMode: (Boolean) -> Unit,
    onOpenParallelAndStudySheet: () -> Unit,
    onOpenDrivingMode: () -> Unit
) {
    val hizbInfo = remember(currentPage) { QuranStudyExtrasCatalog.getHizbRubForPage(currentPage) }
    val sajdahOnPage = remember(visiblePageAyahs) {
        visiblePageAyahs.firstNotNullOfOrNull { a ->
            QuranStudyExtrasCatalog.sajdahNote(a.surahNumber, a.ayahNumber)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // #11 Accurate Hizb/Rub + Sajdah Banner & #14 Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = hizbInfo.labelArabic,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${((currentPage / 604f) * 100).toInt()}% من المصحف",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { (currentPage / 604f).coerceIn(0.01f, 1f) },
            color = GoldAccent,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .testTag("reader_overall_progress_bar")
        )

        if (sajdahOnPage != null) {
            Surface(
                color = GoldContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reader_sajdah_banner")
            ) {
                Text(
                    text = "۩ $sajdahOnPage",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A4735),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // #12 1-Tap Mushaf Style + Quick Khushu/OneHanded/Driving/Study Tools
        AnimatedVisibility(visible = !khushuPureMode) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MushafDisplayStyle.entries.forEach { style ->
                    FilterChip(
                        selected = mushafStyle == style,
                        onClick = { onSelectMushafStyle(style) },
                        label = { Text(style.labelArabic, fontSize = 11.sp) },
                        modifier = Modifier.testTag("reader_style_${style.id}")
                    )
                }
                FilterChip(
                    selected = khushuPureMode,
                    onClick = { onToggleKhushuPureMode(!khushuPureMode) },
                    label = { Text("وضع الخشوع", fontSize = 11.sp) },
                    modifier = Modifier.testTag("reader_khushu_chip")
                )
                FilterChip(
                    selected = oneHandedBottomMode,
                    onClick = { onToggleOneHandedMode(!oneHandedBottomMode) },
                    label = { Text("يد واحدة", fontSize = 11.sp) },
                    modifier = Modifier.testTag("reader_one_handed_chip")
                )
                AssistChip(
                    onClick = onOpenParallelAndStudySheet,
                    label = { Text("مقاصد/تكرار A-B", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("reader_study_map_chip")
                )
                AssistChip(
                    onClick = onOpenDrivingMode,
                    label = { Text("وضع القيادة", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("reader_driving_audio_chip")
                )
            }
        }
    }
}

@Composable
fun AyahStudyExtrasSection(
    ayah: AyahData,
    onQuickTouchedBookmark: (AyahData) -> Unit
) {
    val gharibWords = remember(ayah.textArabic) {
        QuranStudyExtrasCatalog.findGharibInAyah(ayah.textArabic)
    }
    val asbab = remember(ayah.surahNumber, ayah.ayahNumber) {
        QuranStudyExtrasCatalog.findAsbabNuzul(ayah.surahNumber, ayah.ayahNumber)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { onQuickTouchedBookmark(ayah) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("ayah_touched_bookmark_button")
        ) {
            Icon(Icons.Default.Favorite, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("حفظ في: آيات أثرت فيّ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        // #29 Instant Gharib Al-Quran definitions
        if (gharibWords.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ayah_gharib_card")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "معاني غريب القرآن في الآية:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    gharibWords.forEach { gw ->
                        Text(
                            text = "• ${gw.word}: ${gw.meaning}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // #30 Authentic Asbab Al-Nuzul
        if (asbab != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ayah_asbab_nuzul_card")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "سبب النزول: ${asbab.titleArabic} (${asbab.sourceArabic})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = asbab.narrationArabic,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParallelBookmarksAndStudySheet(
    currentSurahNumber: Int,
    currentAyahs: List<AyahData>,
    currentPage: Int,
    parallelSlots: List<ParallelBookmarkSlot>,
    onUpdateParallelSlot: (String, AyahData) -> Unit,
    onJumpToAyah: (Int, Int) -> Unit,
    onPlayAyahRangeLoop: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val surahMeta = remember(currentSurahNumber) {
        QuranSeedData.allSurahs.firstOrNull { it.number == currentSurahNumber } ?: QuranSeedData.allSurahs.first()
    }
    val maqsid = remember(currentSurahNumber) { QuranStudyExtrasCatalog.getSurahMaqsid(currentSurahNumber) }
    val thematicSections = remember(currentSurahNumber) {
        QuranStudyExtrasCatalog.getSurahThematicSections(currentSurahNumber)
    }
    val anchorAyah = currentAyahs.firstOrNull { it.pageNumber == currentPage }
        ?: currentAyahs.firstOrNull()
        ?: AyahData(currentSurahNumber, 1, "", "", currentPage, QuranSeedData.getJuzByPage(currentPage))

    var loopStart by remember(currentSurahNumber) { mutableIntStateOf(1) }
    var loopEnd by remember(currentSurahNumber) { mutableIntStateOf(minOf(5, surahMeta.ayahCount)) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // #31 Surah Maqsid
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "مقصد سورة ${surahMeta.arabicName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = maqsid, style = MaterialTheme.typography.bodySmall)
                }
            }

            // #32 Long-Surah Thematic Section Map
            Text(
                text = "خريطة موضوعات السورة (انتقال فوري):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            thematicSections.forEach { sec ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onJumpToAyah(currentSurahNumber, sec.startAyah)
                        }
                        .testTag("surah_section_${sec.startAyah}")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${sec.titleArabic} (الآيات ${sec.ayahRangeLabel})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(sec.summaryArabic, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            HorizontalDivider()

            // #16 Parallel Reading Slots
            Text(
                text = "مسارات الختمات والورد المتعددة:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            parallelSlots.forEach { slot ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.labelArabic, fontWeight = FontWeight.Bold)
                            Text(
                                text = "سورة ${slot.surahName} • آية ${slot.ayahNumber} (ص ${slot.pageNumber})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateParallelSlot(slot.slotId, anchorAyah) },
                                modifier = Modifier.testTag("parallel_save_${slot.slotId}")
                            ) {
                                Text("تثبيت هنا", fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onJumpToAyah(slot.surahNumber, slot.ayahNumber)
                                },
                                modifier = Modifier.testTag("parallel_open_${slot.slotId}")
                            ) {
                                Text("انتقال", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // #27 In-Reader A-B Ayah Range Loop Selector
            Text(
                text = "تكرار مقطع آيات داخل القارئ (A – B):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { loopStart = (loopStart - 1).coerceAtLeast(1) },
                    modifier = Modifier.height(44.dp)
                ) { Text("- من") }
                Text("من $loopStart", fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { loopStart = (loopStart + 1).coerceAtMost(surahMeta.ayahCount) },
                    modifier = Modifier.height(44.dp)
                ) { Text("+") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { loopEnd = (loopEnd - 1).coerceAtLeast(loopStart) },
                    modifier = Modifier.height(44.dp)
                ) { Text("- إلى") }
                Text("إلى $loopEnd", fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { loopEnd = (loopEnd + 1).coerceAtMost(surahMeta.ayahCount) },
                    modifier = Modifier.height(44.dp)
                ) { Text("+") }
            }
            Button(
                onClick = {
                    onPlayAyahRangeLoop(currentSurahNumber, loopStart, loopEnd)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = Color(0xFF281B00)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reader_range_loop_play")
            ) {
                Icon(Icons.Default.Repeat, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تشغيل وتكرار الآيات $loopStart – $loopEnd 🔁", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DrivingAudioModeSheet(
    audioState: AudioPlaybackState,
    clarityBoostEnabled: Boolean,
    interAyahPauseMs: Int,
    onToggleClarityBoost: (Boolean) -> Unit,
    onSelectInterAyahPause: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onStopAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val surahName = QuranSeedData.allSurahs.firstOrNull { it.number == audioState.surahNumber }?.arabicName ?: "الفاتحة"
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = GoldAccent)
                Text(
                    text = "وضع الاستماع الميسّر للقيادة والمشي",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "سورة $surahName • الآية ${audioState.ayahNumber}",
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .testTag("driving_prev_button")
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", modifier = Modifier.size(34.dp))
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(GoldAccent)
                        .testTag("driving_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = Color(0xFF221800),
                        modifier = Modifier.size(44.dp)
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .testTag("driving_next_button")
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", modifier = Modifier.size(34.dp))
                }
            }

            HorizontalDivider()

            // #21 Clarity Vocal Presence EQ Switch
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
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = GoldAccent)
                    Column {
                        Text("تعزيز وضوح الصوت والحروف", fontWeight = FontWeight.Bold)
                        Text(
                            "تحسين الترددات الصوتية لسهولة المتابعة في السيارة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = clarityBoostEnabled,
                    onCheckedChange = onToggleClarityBoost,
                    modifier = Modifier.testTag("driving_clarity_switch")
                )
            }

            // #25 Inter-Ayah Pause Configuration
            Text(
                text = "فترة السكوت بين كل آية وأخرى (للترديد والتدبر):",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.Start)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "متصل", 1000 to "1 ث", 2000 to "2 ث", 3000 to "3 ث").forEach { (ms, lbl) ->
                    FilterChip(
                        selected = interAyahPauseMs == ms,
                        onClick = { onSelectInterAyahPause(ms) },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("audio_pause_chip_$ms")
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onStopAudio()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Stop, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("إنهاء وإغلاق")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
