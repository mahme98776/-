package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.AudioPlaybackState
import com.example.core.AsrMadhhab
import com.example.core.GlobalCityPreset
import com.example.core.GlobalLocationHelper
import com.example.core.PrayerCalculationMethod
import com.example.core.PrayerTimesResult
import com.example.data.local.ProphetStoryJson
import com.example.data.local.QuranSeedData
import com.example.data.local.room.FavoriteAzkarEntity
import com.example.data.model.AyahBookmark
import com.example.data.model.AyahData
import com.example.data.model.ContemplationStudyRecord
import com.example.data.model.DhikrItem
import com.example.data.model.HifzTargetRecord
import com.example.data.model.MemorizationScope
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.example.ui.components.GoldFramedCard
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.RattelWordmark
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.ToolsSection
import com.example.ui.viewmodel.VoiceComparisonUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpiritualToolsScreen(
    section: ToolsSection,
    onSelectSection: (ToolsSection) -> Unit,
    onBackFromSection: () -> Unit = { onSelectSection(ToolsSection.HUB) },
    profile: UserSettingsProfile,
    progress: ReadingProgress,
    bookmarks: List<AyahBookmark>,
    contemplationRecords: Map<String, ContemplationStudyRecord> = emptyMap(),
    onSaveContemplationStudy: (String, Boolean, Boolean, Int, String) -> Unit = { _, _, _, _, _ -> },
    onToggleContemplationStudied: (String) -> Unit = {},
    onOpenAyahFromContemplation: (Int, Int, Boolean) -> Unit = { _, _, _ -> },
    prophetStories: List<ProphetStoryJson>,
    prayerTimes: PrayerTimesResult,
    locationLabel: String,
    gpsAccuracyMeters: Float? = null,
    calculationMethodId: String = PrayerCalculationMethod.AUTO.id,
    asrMadhhabId: String = AsrMadhhab.SHAFI.id,
    isFetchingGps: Boolean = false,
    qiblaBearing: Float,
    distanceToKaabaKm: Int,
    isRecordingVoice: Boolean,
    recordedWaveform: List<Float>,
    hasRecordedAudio: Boolean,
    isSyncPlaying: Boolean,
    voiceComparisonState: VoiceComparisonUiState,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onStopAndAnalyzeVoiceRecording: (AyahData?, String) -> Unit = { _, _ -> onStopVoiceRecording() },
    onPlaySyncComparison: (surah: Int, ayah: Int, reciterId: String, playUser: Boolean, playSheikh: Boolean) -> Unit,
    onStopSyncComparison: () -> Unit,
    onAnalyzeVoiceComparison: (AyahData, reciterId: String) -> Unit,
    onUpdateLocation: (Double, Double, String) -> Unit,
    onFetchGpsLocation: (notifyUser: Boolean) -> Unit = {},
    onSelectGlobalCity: (GlobalCityPreset) -> Unit = { city ->
        onUpdateLocation(city.latitude, city.longitude, city.displayLabel)
    },
    onUpdatePrayerCalculation: (methodId: String, asrMadhhabId: String) -> Unit = { _, _ -> },
    onOpenSurahInReader: (Int) -> Unit,
    onToggleMemorizedSurah: (Int) -> Unit,
    memorizedJuz: List<Int> = emptyList(),
    hifzTargets: List<HifzTargetRecord> = emptyList(),
    fullMushafDailyPace: String = "page_1",
    hifzTargetAyahs: List<AyahData> = emptyList(),
    isLoadingHifzAyahs: Boolean = false,
    audioState: AudioPlaybackState = AudioPlaybackState(),
    onLoadHifzTargetAyahs: (MemorizationScope, Int, Int, Int, Int, Int) -> Unit = { _, _, _, _, _, _ -> },
    onStartHifzRepetition: (List<AyahData>, Int, Int, Boolean, Boolean) -> Unit = { _, _, _, _, _ -> },
    onUpdateHifzRepeatConfig: (Int?, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onSetHifzPlaybackSpeed: (Float) -> Unit = {},
    onToggleAudioPlayPause: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    onSetDailyMushafPace: (String) -> Unit = {},
    onConfirmHifzTarget: (MemorizationScope, String, Int, Int, Int, Int, String, Int, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteHifzTarget: (String) -> Unit = {},
    onRecordHifzReview: (id: String, scorePercent: Int) -> Unit = { _, _ -> },
    onToggleMemorizedJuz: (Int) -> Unit = {},
    onSelectKhatmaPlanDays: (Long) -> Unit = {},
    onNotify: (String) -> Unit,
    comparisonSurahNumber: Int = 1,
    comparisonAyahs: List<AyahData> = emptyList(),
    onSelectComparisonSurah: (Int) -> Unit = {},
    favoriteAzkarIds: Set<String> = emptySet(),
    favoriteAzkar: List<FavoriteAzkarEntity> = emptyList(),
    onToggleFavoriteDhikr: (String, String, DhikrItem) -> Unit = { _, _, _ -> },
    onEnableTajweedAndOpenReader: () -> Unit = {
        onOpenSurahInReader(progress.lastSurahNumber.toInt().coerceIn(1, 114))
    },
    onOpenStats: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    mistakesBank: List<com.example.core.HifzMistakeEntry> = emptyList(),
    userExtras: com.example.core.UserExtrasSettings = com.example.core.UserExtrasSettings(),
    onUpdateUserExtras: ((com.example.core.UserExtrasSettings) -> com.example.core.UserExtrasSettings) -> Unit = {},
    onToggleMistakeResolved: (String) -> Unit = {},
    onDeleteMistake: (String) -> Unit = {},
    onPlayThematicPlaylist: (com.example.core.ThematicAudioPlaylist) -> Unit = {},
    sunnahLog: com.example.core.SunnahPrayerDayLog = com.example.core.SunnahPrayerDayLog(""),
    qadaBalance: com.example.core.QadaPrayerBalance = com.example.core.QadaPrayerBalance(),
    onUpdateSunnahLog: ((com.example.core.SunnahPrayerDayLog) -> com.example.core.SunnahPrayerDayLog) -> Unit = {},
    onUpdateQadaBalance: ((com.example.core.QadaPrayerBalance) -> com.example.core.QadaPrayerBalance) -> Unit = {},
    onOpenAdhkarTab: () -> Unit = { onSelectSection(ToolsSection.ADHKAR) },
    volumeKeyTasbihPulse: Int = 0
) {
    if (section != ToolsSection.HUB) {
        BackHandler { onBackFromSection() }
    }
    var hasAutoPromptedLocation by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (section != ToolsSection.HUB) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackFromSection,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("tools_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("رجوع", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = section.titleArabic,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        when (section) {
            ToolsSection.HUB -> ToolsHubView(
                prayerTimes = prayerTimes,
                locationLabel = locationLabel,
                progress = progress,
                onSelectSection = onSelectSection,
                onOpenStats = onOpenStats,
                onOpenSettings = onOpenSettings
            )
            ToolsSection.CONTEMPLATION -> ContemplationScreen(
                studyRecords = contemplationRecords,
                onSaveStudyRecord = onSaveContemplationStudy,
                onToggleStudied = onToggleContemplationStudied,
                onOpenAyahInQuran = onOpenAyahFromContemplation,
                onNotify = onNotify
            )
            ToolsSection.VOICE_COMPARE -> VoiceComparisonView(
                comparisonSurahNumber = comparisonSurahNumber,
                comparisonAyahs = comparisonAyahs,
                onSelectSurah = onSelectComparisonSurah,
                isRecording = isRecordingVoice,
                userWaveform = recordedWaveform,
                hasRecordedAudio = hasRecordedAudio,
                isSyncPlaying = isSyncPlaying,
                comparisonState = voiceComparisonState,
                onStartRecording = onStartVoiceRecording,
                onStopRecording = onStopVoiceRecording,
                onStopAndAnalyzeRecording = onStopAndAnalyzeVoiceRecording,
                onPlaySync = onPlaySyncComparison,
                onStopSync = onStopSyncComparison,
                onAnalyze = onAnalyzeVoiceComparison
            )
            ToolsSection.PROPHET_STORIES -> ProphetStoriesView(
                stories = prophetStories,
                onOpenSurah = onOpenSurahInReader
            )
            ToolsSection.QIBLA -> QiblaCompassView(
                locationLabel = locationLabel,
                gpsAccuracyMeters = gpsAccuracyMeters,
                qiblaBearing = qiblaBearing,
                distanceKm = distanceToKaabaKm,
                isFetchingGps = isFetchingGps,
                hasAutoPromptedLocation = hasAutoPromptedLocation,
                onMarkAutoPrompted = { hasAutoPromptedLocation = true },
                onFetchGpsLocation = onFetchGpsLocation,
                onNotify = onNotify
            )
            ToolsSection.PRAYER -> PrayerTimesView(
                prayerTimes = prayerTimes,
                locationLabel = locationLabel,
                gpsAccuracyMeters = gpsAccuracyMeters,
                calculationMethodId = calculationMethodId,
                asrMadhhabId = asrMadhhabId,
                isFetchingGps = isFetchingGps,
                hasAutoPromptedLocation = hasAutoPromptedLocation,
                onMarkAutoPrompted = { hasAutoPromptedLocation = true },
                onFetchGpsLocation = onFetchGpsLocation,
                onSelectGlobalCity = onSelectGlobalCity,
                onUpdateLocation = onUpdateLocation,
                onUpdatePrayerCalculation = onUpdatePrayerCalculation,
                onNotify = onNotify
            )
            ToolsSection.ADHKAR -> AdhkarView(
                favoriteIds = favoriteAzkarIds,
                favoriteItems = favoriteAzkar,
                onToggleFavorite = onToggleFavoriteDhikr,
                volumeKeyTasbihEnabled = userExtras.volumeKeyTasbihEnabled,
                onToggleVolumeKeyTasbih = { en ->
                    onUpdateUserExtras { it.copy(volumeKeyTasbihEnabled = en) }
                },
                externalVolumePulse = volumeKeyTasbihPulse,
                onNotify = onNotify
            )
            ToolsSection.THEMATIC_TAFSIR -> ThematicTafsirView(
                comparisonSurahNumber = comparisonSurahNumber,
                comparisonAyahs = comparisonAyahs,
                onSelectComparisonSurah = onSelectComparisonSurah,
                onOpenSurah = onOpenSurahInReader,
                onOpenAyahInReader = { s, a -> onOpenAyahFromContemplation(s, a, false) },
                onNotify = onNotify
            )
            ToolsSection.TAJWEED -> TajweedGuideScreen(
                themeId = profile.themeId,
                tajweedAlreadyEnabled = profile.tajweedColorsEnabled,
                onEnableTajweedAndOpenReader = onEnableTajweedAndOpenReader,
                onNotify = onNotify
            )
            ToolsSection.HADITHS -> HadithLibraryScreen(
                onNotify = onNotify
            )
            ToolsSection.MEMORIZATION -> MemorizationCenterScreen(
                memorizedSurahs = progress.memorizedSurahs,
                memorizedJuz = memorizedJuz,
                hifzTargets = hifzTargets,
                fullMushafDailyPace = fullMushafDailyPace,
                targetAyahs = hifzTargetAyahs,
                isLoadingTargetAyahs = isLoadingHifzAyahs,
                audioState = audioState,
                isRecordingVoice = isRecordingVoice,
                recordedWaveform = recordedWaveform,
                hasRecordedAudio = hasRecordedAudio,
                isSyncPlaying = isSyncPlaying,
                voiceComparisonState = voiceComparisonState,
                onLoadTargetAyahs = onLoadHifzTargetAyahs,
                onStartRepetitionPlayback = onStartHifzRepetition,
                onUpdateRepeatConfig = onUpdateHifzRepeatConfig,
                onSetPlaybackSpeed = onSetHifzPlaybackSpeed,
                onTogglePlayPause = onToggleAudioPlayPause,
                onStopAudio = onStopAudio,
                onSetDailyPace = onSetDailyMushafPace,
                onConfirmTarget = onConfirmHifzTarget,
                onDeleteConfirmedTarget = onDeleteHifzTarget,
                onRecordHifzReview = onRecordHifzReview,
                onToggleMemorizedJuz = onToggleMemorizedJuz,
                onToggleMemorizedSurah = onToggleMemorizedSurah,
                onStartVoiceRecording = onStartVoiceRecording,
                onStopVoiceRecording = onStopVoiceRecording,
                onStopAndAnalyzeVoiceRecording = onStopAndAnalyzeVoiceRecording,
                onPlaySyncComparison = onPlaySyncComparison,
                onStopSyncComparison = onStopSyncComparison,
                onAnalyzeVoiceComparison = onAnalyzeVoiceComparison,
                onOpenSurahInReader = onOpenSurahInReader,
                onOpenAyahInReader = { s, a -> onOpenAyahFromContemplation(s, a, false) },
                mistakesBank = mistakesBank,
                holderName = profile.displayName.ifBlank { "حامل القرآن" },
                shadowingGapEnabled = userExtras.shadowingGapEnabled,
                onToggleShadowingGap = { en ->
                    onUpdateUserExtras { it.copy(shadowingGapEnabled = en) }
                },
                onToggleMistakeResolved = onToggleMistakeResolved,
                onDeleteMistake = onDeleteMistake,
                onNotify = onNotify
            )
            ToolsSection.KHATMA -> KhatmaCenterView(
                profile = profile,
                progress = progress,
                onSelectPlanDays = onSelectKhatmaPlanDays
            )
            ToolsSection.QURAN_DUAS_QUIZ -> QuranDuasAndQuizScreen(
                onJumpToAyah = onOpenAyahFromContemplation,
                onPlayThematicPlaylist = onPlayThematicPlaylist
            )
            ToolsSection.SUNNAH_TRACKER -> SunnahAndQadaTrackerScreen(
                sunnahLog = sunnahLog,
                qadaBalance = qadaBalance,
                userExtras = userExtras,
                onUpdateSunnahLog = onUpdateSunnahLog,
                onUpdateQadaBalance = onUpdateQadaBalance,
                onUpdateUserExtras = onUpdateUserExtras,
                onOpenAdhkar = onOpenAdhkarTab
            )
        }
    }
}

@Composable
private fun ToolsHubView(
    prayerTimes: PrayerTimesResult,
    locationLabel: String,
    progress: ReadingProgress,
    onSelectSection: (ToolsSection) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val secondaryCards = listOf(
        Triple(ToolsSection.HADITHS, Icons.Default.Verified, "٣٠ حديثًا نبويًا صحيحًا بالتخريج والفوائد والبحث السريع"),
        Triple(ToolsSection.TAJWEED, Icons.Default.ColorLens, "دليل ٢٢ حكمًا للتجويد الملون برواية حفص مع أمثلة حية واختبار"),
        Triple(ToolsSection.THEMATIC_TAFSIR, Icons.Default.Book, "المختصر في تفسير القرآن الكريم × التفسير الميسر والموضوعي"),
        Triple(ToolsSection.VOICE_COMPARE, Icons.Default.GraphicEq, "سجّل تلاوتك وقارنها بالشيخ مع رسم الموجة وتقييم التجويد"),
        Triple(ToolsSection.PROPHET_STORIES, Icons.Default.AutoStories, "قصص الأنبياء كاملة مع الآيات القرآنية المرتبطة بها"),
        Triple(ToolsSection.MEMORIZATION, Icons.Default.Psychology, "تكرار الآيات، بنك الأخطاء، المتشابهات، التلقين والمراجعة بدون إنترنت"),
        Triple(ToolsSection.QURAN_DUAS_QUIZ, Icons.Default.AutoAwesome, "جوامع الأدعية القرآنية، قوائم السكينة الصوتية والاختبار التدبّري الأسبوعي"),
        Triple(ToolsSection.SUNNAH_TRACKER, Icons.Default.Verified, "متابعة الـ 12 ركعة رواتب والوتر والضحى وسجل قضاء الصلوات الفائتة"),
        Triple(ToolsSection.KHATMA, Icons.Default.AutoStories, "خطط ختمة فردية مستقلة (7/15/30/60/90 يومًا) وخطة العشر الأواخر")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Mockup #4 Top Bar: "رتّل" wordmark + centered "الأدوات" + Settings gear
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IslamicGeometricBackground(
                    modifier = Modifier.matchParentSize(),
                    tint = GoldAccent,
                    alpha = 0.09f
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RattelWordmark(color = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "الأدوات",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "الإعدادات",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Card 1: قبلة ومواقيت الصلاة (Exact Mockup #4 top card)
            item {
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable { onSelectSection(ToolsSection.QIBLA) }
                        .testTag("tool_card_qibla"),
                    showPattern = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "قبلة ومواقيت الصلاة",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${prayerTimes.nextPrayerName}: ${prayerTimes.nextPrayerTime} • ${prayerTimes.countdownText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "الفجر ${prayerTimes.fajr} • الظهر ${prayerTimes.dhuhr} • المغرب ${prayerTimes.maghrib} ($locationLabel)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Explore,
                                contentDescription = "القبلة",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }

            // Card 2: أذكار (Exact Mockup #4 second card)
            item {
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable { onSelectSection(ToolsSection.ADHKAR) }
                        .testTag("tool_card_adhkar"),
                    showPattern = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "أذكار",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "أذكار الصباح • المساء • النوم • بعد الصلاة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "أذكار",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // Card 2.5: التأمل في ملكوت الله تعالى وسنة رسوله الكريم
            item {
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable { onSelectSection(ToolsSection.CONTEMPLATION) }
                        .testTag("tool_card_contemplation"),
                    showPattern = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "التأمل في ملكوت الله وسنة رسوله",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "الإعجاز العلمي الموثّق في القرآن وصحيح السنة • دراسة وتدوين واختبار",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "التأمل في ملكوت الله",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // Row 3: Two square cards matching Mockup #4 (حصن المسلم | إحصائيات القراءة)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoldFramedCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clickable { onSelectSection(ToolsSection.PRAYER) }
                            .testTag("tool_card_prayer"),
                        showPattern = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.AccessTime,
                                contentDescription = "مواقيت الصلاة",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("مواقيت الصلاة", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                prayerTimes.nextPrayerTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    GoldFramedCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clickable { onOpenStats() }
                            .testTag("tool_card_stats"),
                        showPattern = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.BarChart,
                                contentDescription = "إحصائيات القراءة",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("إحصائيات القراءة", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                "${progress.totalPagesRead} صفحة • ${progress.currentStreak} يوم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "المزيد من الأدوات القرآنية والتدبرية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(top = 6.dp)
                )
            }

            items(secondaryCards) { (sec, icon, desc) ->
                GoldFramedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable { onSelectSection(sec) }
                        .testTag("tool_card_${sec.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sec.titleArabic, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceComparisonView(
    comparisonSurahNumber: Int,
    comparisonAyahs: List<AyahData>,
    onSelectSurah: (Int) -> Unit,
    isRecording: Boolean,
    userWaveform: List<Float>,
    hasRecordedAudio: Boolean,
    isSyncPlaying: Boolean,
    comparisonState: VoiceComparisonUiState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onStopAndAnalyzeRecording: (AyahData?, String) -> Unit = { _, _ -> onStopRecording() },
    onPlaySync: (surah: Int, ayah: Int, reciterId: String, playUser: Boolean, playSheikh: Boolean) -> Unit,
    onStopSync: () -> Unit,
    onAnalyze: (AyahData, reciterId: String) -> Unit
) {
    val context = LocalContext.current
    val practiceAyahs = remember(comparisonAyahs) {
        comparisonAyahs.ifEmpty { QuranSeedData.bundledAyahs[1].orEmpty() }
    }
    var surahSearch by remember { mutableStateOf("") }
    var selectedAyahNumber by remember(comparisonSurahNumber) { mutableIntStateOf(1) }
    var selectedReciterId by remember { mutableStateOf("husary") }
    val filteredSurahs = remember(surahSearch) {
        val q = surahSearch.trim()
        if (q.isBlank()) QuranSeedData.allSurahs
        else QuranSeedData.allSurahs.filter { it.arabicName.contains(q) || it.number.toString() == q }
    }
    val targetAyah = practiceAyahs.firstOrNull { it.ayahNumber == selectedAyahNumber }
        ?: practiceAyahs.firstOrNull()
        ?: AyahData(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "", 1, 1)
    val targetSurahName = QuranSeedData.allSurahs.firstOrNull { it.number == targetAyah.surahNumber }?.arabicName ?: "الفاتحة"

    var micDeniedMsg by remember { mutableStateOf<String?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMsg = null
            onStartRecording()
        } else {
            micDeniedMsg = "يلزم السماح بالميكروفون لتسجيل تلاوتك ومقارنتها بالشيخ."
        }
    }

    // Deterministic reference waveform envelope for Sheikh's recitation
    val sheikhWaveform = remember(targetAyah.textArabic, selectedReciterId) {
        val len = targetAyah.textArabic.length.coerceAtLeast(10)
        List(48) { idx ->
            val v = abs(sin((idx + len) * 0.42f)) * 0.72f + 0.22f
            v.coerceIn(0.15f, 0.98f)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("اختر السورة والآية للتدريب والمقارنة (114 سورة):", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = surahSearch,
                        onValueChange = { surahSearch = it },
                        label = { Text("ابحث عن سورة بالاسم أو الرقم...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filteredSurahs, key = { it.number }) { s ->
                            FilterChip(
                                selected = comparisonSurahNumber == s.number,
                                onClick = { onSelectSurah(s.number) },
                                label = { Text("${s.number}. ${s.arabicName}") }
                            )
                        }
                    }
                    Text("اختر رقم الآية:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(practiceAyahs, key = { "${it.surahNumber}:${it.ayahNumber}" }) { ayah ->
                            FilterChip(
                                selected = targetAyah.ayahNumber == ayah.ayahNumber,
                                onClick = { selectedAyahNumber = ayah.ayahNumber },
                                label = { Text("آية ${ayah.ayahNumber}") }
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("سورة $targetSurahName • آية ${targetAyah.ayahNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "﴿${targetAyah.textArabic}﴾",
                                fontFamily = AmiriFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 40.sp
                            )
                        }
                    }
                    Text("القارئ المرجعي: الشيخ محمود خليل الحصري (المرتل — بدون إنترنت)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // Dual Waveform Visualization Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مقارنة الموجة الصوتية (تلاوتك مقابل الشيخ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Text("موجة تلاوة الشيخ المرجعية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    WaveformCanvas(
                        samples = sheikhWaveform,
                        barColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )

                    Text(
                        text = if (isRecording) "موجة تلاوتك (جارٍ التسجيل...)" else "موجة تلاوتك المسجّلة",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                    WaveformCanvas(
                        samples = if (userWaveform.isEmpty()) List(32) { 0.08f } else userWaveform,
                        barColor = GoldAccent,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )

                    if (micDeniedMsg != null) {
                        Text(micDeniedMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    onStopAndAnalyzeRecording(targetAyah, selectedReciterId)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onStartRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f).height(50.dp).testTag("voice_compare_record_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                contentColor = if (isRecording) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRecording) "إيقاف التسجيل" else "سجّل تلاوتك")
                        }

                        if (isSyncPlaying) {
                            OutlinedButton(
                                onClick = onStopSync,
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إيقاف التشغيل")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onPlaySync(targetAyah.surahNumber, targetAyah.ayahNumber, selectedReciterId, hasRecordedAudio, true)
                                },
                                modifier = Modifier.weight(1f).height(50.dp).testTag("voice_compare_sync_play_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hasRecordedAudio) "تشغيل متزامن" else "سماع الشيخ")
                            }
                        }
                    }

                    Button(
                        onClick = { onAnalyze(targetAyah, selectedReciterId) },
                        enabled = hasRecordedAudio && !isRecording,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("voice_compare_analyze_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF281B00)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقييم التلاوة ومقارنة الإيقاع", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Offline Tajweed & Hifz Comparison Feedback Results
        item {
            when (comparisonState) {
                VoiceComparisonUiState.Idle -> Unit
                VoiceComparisonUiState.Analyzing -> Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("جارٍ مقارنة تلاوتك تلقائيًا بالقاعدة الصوتية المحلية...", fontWeight = FontWeight.SemiBold)
                    }
                }
                is VoiceComparisonUiState.Error -> Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        comparisonState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                is VoiceComparisonUiState.Success -> {
                    val res = comparisonState.analysis
                    Card(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("نتيجة مقارنة الحفظ والتجويد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Surface(color = MaterialTheme.colorScheme.secondary, shape = CircleShape) {
                                    Text(
                                        "${res.overallScore}%",
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${res.memorizationScore}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        Text("الحفظ", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${res.tajweedScore}%", fontWeight = FontWeight.Bold, color = GoldAccent)
                                        Text("التجويد", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${res.rhythmAlignmentScore}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("الإيقاع", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Text(res.pronunciationFeedback, style = MaterialTheme.typography.bodyLarge)
                            if (res.detectedErrors.isNotEmpty()) {
                                Text("المواضع المكتشفة:", fontWeight = FontWeight.Bold)
                                res.detectedErrors.take(4).forEach { err ->
                                    Text("• [${err.category.labelArabic}] ${err.titleArabic}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Text("ملاحظات التجويد:", fontWeight = FontWeight.Bold)
                            res.tajweedNotes.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.bodyMedium)
                            }
                            HorizontalDivider()
                            Text("نقاط القوة: ${res.strengthPoints}", fontWeight = FontWeight.SemiBold)
                            Text("نصيحة للتحسين: ${res.improvementTip}", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

@Composable
private fun WaveformCanvas(
    samples: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(barColor.copy(alpha = 0.09f))
    ) {
        val count = samples.size.coerceAtLeast(1)
        val step = size.width / count.toFloat()
        val centerY = size.height / 2f
        samples.forEachIndexed { idx, amp ->
            val x = idx * step + step / 2f
            val halfH = (amp.coerceIn(0.05f, 1f) * (size.height * 0.42f))
            drawLine(
                color = barColor,
                start = Offset(x, centerY - halfH),
                end = Offset(x, centerY + halfH),
                strokeWidth = (step * 0.55f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ProphetStoriesView(
    stories: List<ProphetStoryJson>,
    onOpenSurah: (Int) -> Unit
) {
    var expandedId by remember { mutableStateOf(stories.firstOrNull()?.id ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(stories, key = { it.id }) { story ->
            val isExpanded = expandedId == story.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .clickable { expandedId = if (isExpanded) "" else story.id }
                    .testTag("prophet_story_card_${story.id}"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(story.prophetName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Text(story.title, style = MaterialTheme.typography.titleMedium)
                        }
                        if (story.era.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    story.era,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(story.summary, style = MaterialTheme.typography.bodyLarge)

                    if (isExpanded) {
                        HorizontalDivider()
                        Text("الآيات القرآنية المرتبطة بالقصة:", fontWeight = FontWeight.Bold, color = GoldAccent)
                        story.verses.forEach { v ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSurah(v.surahNumber) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "﴿${v.arabicText}﴾",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 34.sp
                                    )
                                    Text(
                                        text = "سورة ${v.surahName} (${v.ayahNumber}) • ${v.note} — اضغط للفتح في المصحف",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "العبرة المستفادة: ${story.lesson}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun QiblaCompassView(
    locationLabel: String,
    gpsAccuracyMeters: Float?,
    qiblaBearing: Float,
    distanceKm: Int,
    isFetchingGps: Boolean,
    hasAutoPromptedLocation: Boolean,
    onMarkAutoPrompted: () -> Unit,
    onFetchGpsLocation: (notifyUser: Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var compassAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    val locationPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onFetchGpsLocation(true)
        } else {
            onNotify("تم الاحتفاظ بالموقع الحالي لعدم منح إذن الموقع (GPS)")
        }
    }

    LaunchedEffect(Unit) {
        if (GlobalLocationHelper.hasLocationPermission(context)) {
            onFetchGpsLocation(false)
        } else if (!hasAutoPromptedLocation) {
            onMarkAutoPrompted()
            locationPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (sensorManager == null || accel == null || magnet == null) {
            sensorAvailable = false
            onDispose { }
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            val rMat = FloatArray(9)
            val iMat = FloatArray(9)
            val orientation = FloatArray(3)
            var hasG = false
            var hasM = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.size < 3) return
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasG = true
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasM = true
                    }
                    if (hasG && hasM && SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)) {
                        SensorManager.getOrientation(rMat, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        azimuthDeg = (deg + 360f) % 360f
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        compassAccuracy = accuracy
                    }
                }
            }
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val relativeAngle = (qiblaBearing - azimuthDeg + 360f) % 360f
    val isAligned = relativeAngle < 8f || relativeAngle > 352f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isAligned) "أنت تتجه نحو القبلة الشريفة" else "وجّه الهاتف حتى يشير السهم الذهبي إلى الكعبة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                        val ringCol = if (isAligned) MaterialTheme.colorScheme.primary else GoldAccent
                        val bgCol = MaterialTheme.colorScheme.surfaceVariant
                        val centerColor = MaterialTheme.colorScheme.secondary
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val radius = size.minDimension / 2f - 12.dp.toPx()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(color = bgCol.copy(alpha = 0.45f), radius = radius, center = center)
                            drawCircle(color = ringCol, radius = radius, center = center, style = Stroke(width = 5.dp.toPx()))
                            val rad = Math.toRadians((relativeAngle - 90f).toDouble())
                            val tip = Offset(
                                center.x + (radius * 0.78f * cos(rad)).toFloat(),
                                center.y + (radius * 0.78f * sin(rad)).toFloat()
                            )
                            drawLine(
                                color = ringCol,
                                start = center,
                                end = tip,
                                strokeWidth = 9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = centerColor, radius = 12.dp.toPx(), center = center)
                        }
                        Text(
                            text = "🕋",
                            fontSize = 28.sp,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
                        )
                    }

                    Text("زاوية القبلة: ${qiblaBearing.toInt()}° • المسافة إلى مكة: $distanceKm كم", style = MaterialTheme.typography.bodyLarge)
                    val accSuffix = gpsAccuracyMeters?.let { " • دقة ±${it.toInt()} م" }.orEmpty()
                    Text("الموقع الحالي: $locationLabel$accSuffix", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!sensorAvailable) {
                        Text("مستشعر البوصلة غير متوفر على هذا المحاكي؛ الزاوية الفلكية للقبلة هي ${qiblaBearing.toInt()}° من الشمال.", style = MaterialTheme.typography.bodyMedium)
                    } else if (compassAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("qibla_calibration_warning")
                        ) {
                            Text(
                                text = "تنبيه تداخل مغناطيسي: حرّك الهاتف على شكل رقم (8 أو ∞) في الهواء عدة مرات لمعايرة البوصلة بدقة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        enabled = !isFetchingGps,
                        onClick = {
                            if (GlobalLocationHelper.hasLocationPermission(context)) {
                                onFetchGpsLocation(true)
                            } else {
                                locationPermissionsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qibla_update_location_button")
                    ) {
                        if (isFetchingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFetchingGps) "جاري تحديد موقعك بدقة..." else "تحديث الموقع عبر GPS")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PrayerTimesView(
    prayerTimes: PrayerTimesResult,
    locationLabel: String,
    gpsAccuracyMeters: Float?,
    calculationMethodId: String,
    asrMadhhabId: String,
    isFetchingGps: Boolean,
    hasAutoPromptedLocation: Boolean,
    onMarkAutoPrompted: () -> Unit,
    onFetchGpsLocation: (notifyUser: Boolean) -> Unit,
    onSelectGlobalCity: (GlobalCityPreset) -> Unit,
    onUpdateLocation: (Double, Double, String) -> Unit,
    onUpdatePrayerCalculation: (methodId: String, asrMadhhabId: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showLocationPickerSheet by remember { mutableStateOf(false) }

    val locationPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onFetchGpsLocation(true)
        } else {
            onNotify("يمكنك اختيار مدينتك يدويًا أو منح إذن GPS لضبط المواقيت تلقائيًا")
        }
    }

    LaunchedEffect(Unit) {
        if (GlobalLocationHelper.hasLocationPermission(context)) {
            onFetchGpsLocation(false)
        } else if (!hasAutoPromptedLocation) {
            onMarkAutoPrompted()
            locationPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val rows = listOf(
        "الفجر" to prayerTimes.fajr,
        "الشروق" to prayerTimes.sunrise,
        "الظهر" to prayerTimes.dhuhr,
        "العصر" to prayerTimes.asr,
        "المغرب" to prayerTimes.maghrib,
        "العشاء" to prayerTimes.isha
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GoldFramedCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                showPattern = true
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "الصلاة القادمة: ${prayerTimes.nextPrayerName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${prayerTimes.nextPrayerTime}  •  ${prayerTimes.countdownText}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("الموقع: $locationLabel", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (prayerTimes.coordinatesSummary.isNotBlank()) {
                        val accText = gpsAccuracyMeters?.let { " • دقة ±${it.toInt()} م" }.orEmpty()
                        Text(
                            text = "إحداثيات GPS: ${prayerTimes.coordinatesSummary} • ${prayerTimes.timeZoneLabel}$accText",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    if (prayerTimes.activeMethodLabel.isNotBlank()) {
                        Text(
                            text = "طريقة الحساب: ${prayerTimes.activeMethodLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // GPS Action Buttons
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !isFetchingGps,
                    onClick = {
                        if (GlobalLocationHelper.hasLocationPermission(context)) {
                            onFetchGpsLocation(true)
                        } else {
                            locationPermissionsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("prayer_gps_update_button")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFetchingGps) "جاري تحديد موقعك بدقة عالية..." else "تحديث تلقائي عالي الدقة عبر GPS")
                }

                OutlinedButton(
                    onClick = { showLocationPickerSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("prayer_global_city_picker_button")
                ) {
                    Icon(Icons.Default.Public, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختيار أي مدينة عالمية أو إدخال إحداثيات GPS")
                }
            }
        }

        items(rows) { (name, time) ->
            val isNext = name == prayerTimes.nextPrayerName
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isNext) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(time, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Calculation Authority & Asr Madhhab Preferences
        item {
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ضبط هيئة الحساب والمذهب الفقهي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "الهيئة الفلكية (يضبط الاختيار التلقائي الهيئة الأنسب لكل قارة حسب GPS):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerCalculationMethod.entries.forEach { method ->
                            FilterChip(
                                selected = calculationMethodId == method.id,
                                onClick = { onUpdatePrayerCalculation(method.id, asrMadhhabId) },
                                label = { Text(method.shortLabelArabic) }
                            )
                        }
                    }

                    Text(
                        text = "حساب وقت العصر:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsrMadhhab.entries.forEach { madhhab ->
                            FilterChip(
                                selected = asrMadhhabId == madhhab.id,
                                onClick = { onUpdatePrayerCalculation(calculationMethodId, madhhab.id) },
                                label = { Text(madhhab.labelArabic) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }

    if (showLocationPickerSheet) {
        GlobalLocationPickerSheet(
            onDismiss = { showLocationPickerSheet = false },
            onSelectCity = { city ->
                onSelectGlobalCity(city)
                showLocationPickerSheet = false
            },
            onApplyCustomCoordinates = { lat, lng, label ->
                onUpdateLocation(lat, lng, label)
                showLocationPickerSheet = false
                onNotify("تم ضبط المواقيت والقبلة على الإحداثيات المدخلة")
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalLocationPickerSheet(
    onDismiss: () -> Unit,
    onSelectCity: (GlobalCityPreset) -> Unit,
    onApplyCustomCoordinates: (Double, Double, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cityQuery by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("") }
    var lngInput by remember { mutableStateOf("") }

    val filteredCities = remember(cityQuery) {
        val q = cityQuery.trim()
        if (q.isBlank()) GlobalLocationHelper.globalCities
        else GlobalLocationHelper.globalCities.filter {
            it.nameArabic.contains(q, ignoreCase = true) ||
                it.countryArabic.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "المواقع العالمية وإحداثيات GPS",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                label = { Text("ابحث عن مدينة (مثال: مكة، القاهرة، لندن، نيويورك، طوكيو...)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredCities) { city ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCity(city) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(city.displayLabel, fontWeight = FontWeight.Bold)
                                Text(
                                    text = GlobalLocationHelper.formatCoordinatesArabic(city.latitude, city.longitude),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = city.timeZoneId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "أو أدخل إحداثيات GPS مباشرة:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = latInput,
                    onValueChange = { latInput = it },
                    label = { Text("خط العرض (Lat)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lngInput,
                    onValueChange = { lngInput = it },
                    label = { Text("خط الطول (Lng)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val parsedLat = com.example.core.ProgressDateHelper
                .normalizeDigitsToAscii(latInput.trim())
                .replace(',', '.')
                .toDoubleOrNull()
            val parsedLng = com.example.core.ProgressDateHelper
                .normalizeDigitsToAscii(lngInput.trim())
                .replace(',', '.')
                .toDoubleOrNull()
            val coordsValid = parsedLat != null && parsedLng != null &&
                parsedLat.isFinite() && parsedLng.isFinite() &&
                parsedLat in -89.9..89.9 && parsedLng in -180.0..180.0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("إغلاق")
                }
                Button(
                    enabled = coordsValid,
                    onClick = {
                        if (parsedLat != null && parsedLng != null) {
                            onApplyCustomCoordinates(
                                parsedLat,
                                parsedLng,
                                "إحداثيات مخصّصة (${GlobalLocationHelper.formatCoordinatesArabic(parsedLat, parsedLng)})"
                            )
                        }
                    },
                    modifier = Modifier.weight(1.5f).height(48.dp)
                ) {
                    Text("تطبيق الإحداثيات")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
