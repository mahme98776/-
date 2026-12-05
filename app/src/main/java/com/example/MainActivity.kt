package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.RattelAuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.core.configureAppCheck
import com.example.data.local.LocalOfflineStore
import com.example.data.local.QuranContentRepository
import com.example.data.repository.RattelFirestoreRepository
import com.example.ui.screens.AdhkarView
import com.example.ui.screens.ContemplationScreen
import com.example.ui.screens.HadithLibraryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.IndexScreen
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsAndCustomizationScreen
import com.example.ui.screens.SpiritualToolsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SunnahAndQadaTrackerScreen
import com.example.ui.theme.RattelTheme
import com.example.ui.theme.normalizeThemeId
import com.example.ui.viewmodel.RattelTab
import com.example.ui.viewmodel.RattelViewModel
import com.example.ui.viewmodel.ToolsSection
import com.example.widget.AdhkarWidgetProvider
import com.example.widget.PrayerTimesWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private var openPrayerToolsTrigger by mutableLongStateOf(0L)
    private var openAdhkarTrigger by mutableLongStateOf(0L)
    private var volumeKeyTasbihPulse by mutableIntStateOf(0)
    private var interceptVolumeTasbih by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        consumeWidgetExtras(intent)

        setContent {
            val context = LocalContext.current
            val offlineStore = remember { LocalOfflineStore(context) }
            var isOfflineMode by remember { mutableStateOf(offlineStore.isOfflineModeActive()) }
            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val user = currentUser
            if (user == null && !isOfflineMode) {
                RattelTheme {
                    RattelAuthScreen(
                        onAuthSuccess = {
                            offlineStore.setOfflineModeActive(false)
                            isOfflineMode = false
                        },
                        onContinueOffline = {
                            offlineStore.setOfflineModeActive(true)
                            isOfflineMode = true
                        }
                    )
                }
            } else {
                val scopeKey = user?.uid ?: "offline_local"
                val isCloudSyncEnabled = user != null
                key(scopeKey) {
                    val rattelViewModel: RattelViewModel = viewModel(
                        key = scopeKey,
                        factory = viewModelFactory {
                            initializer {
                                RattelViewModel(
                                    currentUserId = scopeKey,
                                    initialDisplayName = user?.displayName ?: user?.email?.substringBefore("@") ?: "القارئ",
                                    firestoreRepo = RattelFirestoreRepository(context),
                                    quranContentRepo = QuranContentRepository(context),
                                    appContext = context.applicationContext,
                                    isCloudSyncEnabled = isCloudSyncEnabled
                                )
                            }
                        }
                    )
                    RattelAppShell(
                        viewModel = rattelViewModel,
                        isCloudSyncEnabled = isCloudSyncEnabled,
                        openPrayerToolsTrigger = openPrayerToolsTrigger,
                        openAdhkarTrigger = openAdhkarTrigger,
                        volumeKeyTasbihPulse = volumeKeyTasbihPulse,
                        onVolumeTasbihEligibleChanged = { interceptVolumeTasbih = it },
                        onRequestExitOfflineToAuth = {
                            offlineStore.setOfflineModeActive(false)
                            isOfflineMode = false
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetExtras(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (interceptVolumeTasbih &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            volumeKeyTasbihPulse++
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun consumeWidgetExtras(targetIntent: Intent?) {
        if (targetIntent?.getBooleanExtra(PrayerTimesWidgetProvider.EXTRA_OPEN_PRAYER_TOOLS, false) == true) {
            targetIntent.removeExtra(PrayerTimesWidgetProvider.EXTRA_OPEN_PRAYER_TOOLS)
            openPrayerToolsTrigger++
        }
        if (targetIntent?.getBooleanExtra(AdhkarWidgetProvider.EXTRA_OPEN_ADHKAR, false) == true) {
            targetIntent.removeExtra(AdhkarWidgetProvider.EXTRA_OPEN_ADHKAR)
            openAdhkarTrigger++
        }
    }
}

@Composable
private fun RattelAppShell(
    viewModel: RattelViewModel,
    isCloudSyncEnabled: Boolean,
    openPrayerToolsTrigger: Long = 0L,
    openAdhkarTrigger: Long = 0L,
    volumeKeyTasbihPulse: Int = 0,
    onVolumeTasbihEligibleChanged: (Boolean) -> Unit = {},
    onRequestExitOfflineToAuth: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val progress by viewModel.readingProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val contemplationRecords by viewModel.contemplationRecords.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val toolsSection by viewModel.toolsSection.collectAsStateWithLifecycle()
    val currentSurahNumber by viewModel.currentSurahNumber.collectAsStateWithLifecycle()
    val currentAyahs by viewModel.currentAyahs.collectAsStateWithLifecycle()
    val allMushafPages by viewModel.allMushafPages.collectAsStateWithLifecycle()
    val scrollRequest by viewModel.scrollRequest.collectAsStateWithLifecycle()
    val isLoadingSurah by viewModel.isLoadingSurah.collectAsStateWithLifecycle()
    val isMushafMode by viewModel.isMushafMode.collectAsStateWithLifecycle()
    val ramadanPreviewOverride by viewModel.ramadanPreviewOverride.collectAsStateWithLifecycle()
    val blueLightFilterEnabled by viewModel.blueLightFilterEnabled.collectAsStateWithLifecycle()
    val keepScreenOnEnabled by viewModel.keepScreenOnEnabled.collectAsStateWithLifecycle()
    val autoScrollEnabled by viewModel.autoScrollEnabled.collectAsStateWithLifecycle()
    val autoScrollSpeed by viewModel.autoScrollSpeed.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val tafsirMode by viewModel.tafsirMode.collectAsStateWithLifecycle()
    val comparisonSurahNumber by viewModel.comparisonSurahNumber.collectAsStateWithLifecycle()
    val comparisonAyahs by viewModel.comparisonAyahs.collectAsStateWithLifecycle()
    val voiceComparisonState by viewModel.voiceComparisonState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val prayerTimes by viewModel.prayerTimes.collectAsStateWithLifecycle()
    val locationLabel by viewModel.locationLabel.collectAsStateWithLifecycle()
    val gpsAccuracyMeters by viewModel.gpsAccuracyMeters.collectAsStateWithLifecycle()
    val calculationMethodId by viewModel.calculationMethodId.collectAsStateWithLifecycle()
    val asrMadhhabId by viewModel.asrMadhhabId.collectAsStateWithLifecycle()
    val isFetchingGps by viewModel.isFetchingGps.collectAsStateWithLifecycle()
    val qiblaBearing by viewModel.qiblaBearing.collectAsStateWithLifecycle()
    val distanceToKaabaKm by viewModel.distanceToKaabaKm.collectAsStateWithLifecycle()
    val hifzTargets by viewModel.hifzTargets.collectAsStateWithLifecycle()
    val memorizedJuz by viewModel.memorizedJuz.collectAsStateWithLifecycle()
    val fullMushafDailyPace by viewModel.fullMushafDailyPace.collectAsStateWithLifecycle()
    val hifzTargetAyahs by viewModel.hifzTargetAyahs.collectAsStateWithLifecycle()
    val isLoadingHifzAyahs by viewModel.isLoadingHifzAyahs.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val favoriteAzkar by viewModel.favoriteAzkar.collectAsStateWithLifecycle()
    val favoriteAzkarIds by viewModel.favoriteAzkarIds.collectAsStateWithLifecycle()
    val studyAyahTafsirs by viewModel.selectedStudyAyahTafsirs.collectAsStateWithLifecycle()
    val studyAyahIrab by viewModel.selectedStudyAyahIrab.collectAsStateWithLifecycle()
    val userExtras by viewModel.userExtras.collectAsStateWithLifecycle()
    val mushafStyle by viewModel.mushafStyle.collectAsStateWithLifecycle()
    val mistakesBank by viewModel.mistakesBank.collectAsStateWithLifecycle()
    val parallelBookmarks by viewModel.parallelBookmarks.collectAsStateWithLifecycle()
    val sunnahLog by viewModel.sunnahLog.collectAsStateWithLifecycle()
    val qadaBalance by viewModel.qadaBalance.collectAsStateWithLifecycle()
    val monthlyHeatmap by viewModel.monthlyHeatmap.collectAsStateWithLifecycle()

    LaunchedEffect(openPrayerToolsTrigger) {
        if (openPrayerToolsTrigger > 0L) {
            viewModel.selectToolsSection(ToolsSection.PRAYER)
        }
    }

    LaunchedEffect(openAdhkarTrigger) {
        if (openAdhkarTrigger > 0L) {
            viewModel.selectTab(RattelTab.ADHKAR)
        }
    }

    LaunchedEffect(userExtras.volumeKeyTasbihEnabled, activeTab, toolsSection) {
        val eligible = userExtras.volumeKeyTasbihEnabled &&
            (activeTab == RattelTab.ADHKAR || (activeTab == RattelTab.TOOLS && toolsSection == ToolsSection.ADHKAR))
        onVolumeTasbihEligibleChanged(eligible)
    }

    val isRecordingVoice by viewModel.voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val recordedWaveform by viewModel.voiceRecorder.waveformSamples.collectAsStateWithLifecycle()
    val lastWavFile by viewModel.voiceRecorder.lastWavFile.collectAsStateWithLifecycle()
    val isSyncPlaying by viewModel.isSyncPlaying.collectAsStateWithLifecycle()

    DisposableEffect(keepScreenOnEnabled, activeTab) {
        view.keepScreenOn = keepScreenOnEnabled && activeTab == RattelTab.READER
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val effectiveThemeId = if (profile.smartNightMode && prayerTimes.isAfterSunset) {
        "night"
    } else {
        normalizeThemeId(profile.themeId)
    }

    RattelTheme(
        themeId = effectiveThemeId,
        customBgHex = profile.customBgHex,
        customTextHex = profile.customTextHex,
        fontFamilyId = profile.fontFamilyId,
        seniorLowVisionMode = userExtras.seniorLowVisionMode,
        ultraBatteryOledMode = userExtras.ultraBatteryOledMode
    ) {
        if (activeTab != RattelTab.HOME) {
            BackHandler {
                when (activeTab) {
                    RattelTab.STATS,
                    RattelTab.TOOLS,
                    RattelTab.ADHKAR -> viewModel.selectTab(RattelTab.SETTINGS)
                    else -> viewModel.selectTab(RattelTab.HOME)
                }
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeTab) {
                    RattelTab.HOME -> HomeDashboardScreen(
                        progress = progress,
                        onContinueReading = { surah, ayah ->
                            viewModel.loadSurah(surah, ayah)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onOpenTab = { viewModel.selectTab(it) }
                    )

                    RattelTab.SEARCH -> SearchScreen(
                        searchResults = searchResults,
                        onSearchQuran = { viewModel.searchQuran(it) },
                        onSelectSurah = { surah ->
                            viewModel.loadSurah(surah)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onSelectAyah = { s, a ->
                            viewModel.loadSurah(s, a)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onBackHome = { viewModel.selectTab(RattelTab.HOME) },
                        onNotify = { viewModel.showMessage(it) }
                    )

                    RattelTab.READER -> QuranReaderScreen(
                        surahNumber = currentSurahNumber,
                        ayahs = currentAyahs,
                        allMushafPages = allMushafPages,
                        scrollRequest = scrollRequest,
                        isLoading = isLoadingSurah,
                        isMushafMode = isMushafMode,
                        profile = profile,
                        progress = progress,
                        audioState = audioState,
                        searchResults = searchResults,
                        onToggleMushafMode = { viewModel.toggleMushafMode(it) },
                        onSelectSurah = { viewModel.loadSurah(it) },
                        onSelectAyah = { surah, ayah -> viewModel.loadSurah(surah, ayah) },
                        onOpenPage = { viewModel.openPage(it) },
                        onConsumeScrollRequest = { viewModel.consumeScrollRequest() },
                        onVisiblePageChanged = { viewModel.onVisibleMushafPageChanged(it) },
                        onMarkPageRead = { s, a, p -> viewModel.recordReadingProgress(s, a, p, 1L, 8L, 3L) },
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onPlayAyah = { viewModel.playAyah(it) },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onStopAudio = { viewModel.stopAudio() },
                        onClearAudioError = { viewModel.clearAudioError() },
                        onRetryAudio = { viewModel.retryAudio() },
                        onSkipNext = { viewModel.skipToNextAyah() },
                        onSkipPrevious = { viewModel.skipToPreviousAyah() },
                        onSeekTo = { viewModel.seekAudioTo(it) },
                        onSeekRelative = { viewModel.seekAudioRelative(it) },
                        onCycleSpeed = { viewModel.cycleAudioSpeed() },
                        onSetSpeed = { viewModel.setAudioSpeed(it) },
                        onToggleRepeat = { viewModel.toggleAudioRepeat() },
                        onCycleHifzRepeat = { viewModel.cycleHifzRepeatTarget() },
                        onSelectReciter = { viewModel.selectReciter(it) },
                        onBookmarkAyah = { ayah, folder -> viewModel.addBookmark(ayah, folder) },
                        onSearchQuran = { viewModel.searchQuran(it) },
                        onShareAyahImage = { sName, ayah -> viewModel.shareAyahAsImage(context, sName, ayah) },
                        onNotify = { viewModel.showMessage(it) },
                        onBackHome = { viewModel.selectTab(RattelTab.HOME) },
                        blueLightFilterEnabled = blueLightFilterEnabled,
                        keepScreenOnEnabled = keepScreenOnEnabled,
                        autoScrollEnabled = autoScrollEnabled,
                        autoScrollSpeed = autoScrollSpeed,
                        onToggleBlueLightFilter = { viewModel.toggleBlueLightFilter(it) },
                        onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn(it) },
                        onToggleAutoScroll = { viewModel.toggleAutoScroll(it) },
                        onCycleAutoScrollSpeed = { viewModel.cycleAutoScrollSpeed() },
                        tafsirMode = tafsirMode,
                        onSelectTafsirMode = { viewModel.setTafsirMode(it) },
                        studyAyahTafsirs = studyAyahTafsirs,
                        studyAyahIrab = studyAyahIrab,
                        onOpenAyahStudy = { viewModel.prepareAyahStudyData(it) },
                        bookmarks = bookmarks,
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        mushafStyle = mushafStyle,
                        onSelectMushafStyle = { viewModel.setMushafStyle(it) },
                        userExtras = userExtras,
                        onUpdateUserExtras = { viewModel.updateUserExtras(it) },
                        parallelBookmarks = parallelBookmarks,
                        onUpdateParallelBookmark = { slot, ayah -> viewModel.updateParallelBookmark(slot, ayah) },
                        onPlayAyahRangeLoop = { s, fromA, toA -> viewModel.playAyahRangeLoop(s, fromA, toA) },
                        onSetSleepTimerMinutes = { viewModel.setSleepTimerMinutes(it) },
                        onSetSleepAfterCurrentSurah = { viewModel.setSleepAfterCurrentSurah(it) }
                    )

                    RattelTab.INDEX -> IndexScreen(
                        searchResults = searchResults,
                        onSearchQuran = { viewModel.searchQuran(it) },
                        onSelectSurah = {
                            viewModel.loadSurah(it)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onSelectAyah = { s, a ->
                            viewModel.loadSurah(s, a)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onOpenPage = { page -> viewModel.openPage(page) },
                        onBackHome = { viewModel.selectTab(RattelTab.HOME) },
                        onOpenSettings = { viewModel.selectTab(RattelTab.SETTINGS) },
                        onNotify = { viewModel.showMessage(it) }
                    )

                    RattelTab.ADHKAR -> Column(modifier = Modifier.fillMaxSize()) {
                        SeniorSubScreenTopBar(
                            title = "الأذكار وحصن المسلم",
                            backTag = "adhkar_back_button",
                            onBack = { viewModel.selectTab(RattelTab.SETTINGS) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AdhkarView(
                                favoriteIds = favoriteAzkarIds,
                                favoriteItems = favoriteAzkar,
                                onToggleFavorite = { catId, catTitle, dhikr ->
                                    viewModel.toggleFavoriteDhikr(catId, catTitle, dhikr)
                                },
                                volumeKeyTasbihEnabled = userExtras.volumeKeyTasbihEnabled,
                                onToggleVolumeKeyTasbih = { en ->
                                    viewModel.updateUserExtras { it.copy(volumeKeyTasbihEnabled = en) }
                                },
                                externalVolumePulse = volumeKeyTasbihPulse,
                                onNotify = { viewModel.showMessage(it) }
                            )
                        }
                    }

                    RattelTab.CONTEMPLATION -> Column(modifier = Modifier.fillMaxSize()) {
                        SeniorSubScreenTopBar(
                            title = "التأمل في ملكوت الله",
                            backTag = "contemplation_back_button",
                            onBack = { viewModel.selectTab(RattelTab.HOME) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ContemplationScreen(
                                studyRecords = contemplationRecords,
                                onSaveStudyRecord = { id, studied, quizOk, conf, notes ->
                                    viewModel.saveContemplationStudy(id, studied, quizOk, conf, notes)
                                },
                                onToggleStudied = { viewModel.toggleContemplationStudied(it) },
                                onOpenAyahInQuran = { s, a, play ->
                                    viewModel.openQuranAyahFromStudy(s, a, play)
                                },
                                onNotify = { viewModel.showMessage(it) }
                            )
                        }
                    }

                    RattelTab.SUNNAH_HADITH -> Column(modifier = Modifier.fillMaxSize()) {
                        var subTab by remember { mutableIntStateOf(0) }
                        SeniorSubScreenTopBar(
                            title = "السنن والأحاديث",
                            backTag = "sunnah_hadith_back_button",
                            onBack = { viewModel.selectTab(RattelTab.HOME) }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { subTab = 0 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("sunnah_hadith_tab_sunnah")
                            ) {
                                Text(
                                    text = "السنن والصلوات",
                                    fontSize = 19.sp,
                                    fontWeight = if (subTab == 0) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (subTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                            OutlinedButton(
                                onClick = { subTab = 1 },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("sunnah_hadith_tab_hadith")
                            ) {
                                Text(
                                    text = "الأحاديث النبوية",
                                    fontSize = 19.sp,
                                    fontWeight = if (subTab == 1) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (subTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (subTab == 0) {
                                SunnahAndQadaTrackerScreen(
                                    sunnahLog = sunnahLog,
                                    qadaBalance = qadaBalance,
                                    userExtras = userExtras,
                                    onUpdateSunnahLog = { viewModel.updateSunnahLog(it) },
                                    onUpdateQadaBalance = { viewModel.updateQadaBalance(it) },
                                    onUpdateUserExtras = { viewModel.updateUserExtras(it) },
                                    onOpenAdhkar = { viewModel.selectTab(RattelTab.ADHKAR) }
                                )
                            } else {
                                HadithLibraryScreen(
                                    onNotify = { viewModel.showMessage(it) }
                                )
                            }
                        }
                    }

                    RattelTab.TOOLS -> SpiritualToolsScreen(
                        section = toolsSection,
                        onSelectSection = { viewModel.selectToolsSection(it) },
                        onBackFromSection = { viewModel.selectTab(RattelTab.SETTINGS) },
                        profile = profile,
                        progress = progress,
                        bookmarks = bookmarks,
                        contemplationRecords = contemplationRecords,
                        onSaveContemplationStudy = { id, studied, quizOk, conf, notes ->
                            viewModel.saveContemplationStudy(id, studied, quizOk, conf, notes)
                        },
                        onToggleContemplationStudied = { viewModel.toggleContemplationStudied(it) },
                        onOpenAyahFromContemplation = { s, a, play ->
                            viewModel.openQuranAyahFromStudy(s, a, play)
                        },
                        prophetStories = viewModel.prophetStories,
                        prayerTimes = prayerTimes,
                        locationLabel = locationLabel,
                        gpsAccuracyMeters = gpsAccuracyMeters,
                        calculationMethodId = calculationMethodId,
                        asrMadhhabId = asrMadhhabId,
                        isFetchingGps = isFetchingGps,
                        qiblaBearing = qiblaBearing,
                        distanceToKaabaKm = distanceToKaabaKm,
                        isRecordingVoice = isRecordingVoice,
                        recordedWaveform = recordedWaveform,
                        hasRecordedAudio = lastWavFile != null,
                        isSyncPlaying = isSyncPlaying,
                        voiceComparisonState = voiceComparisonState,
                        onStartVoiceRecording = { viewModel.startVoiceComparisonRecording() },
                        onStopVoiceRecording = { viewModel.stopVoiceComparisonRecording() },
                        onStopAndAnalyzeVoiceRecording = { ayah, reciterId ->
                            viewModel.stopVoiceComparisonRecording(autoAnalyzeAyah = ayah, reciterId = reciterId)
                        },
                        onPlaySyncComparison = { s, a, r, pu, ps ->
                            viewModel.playComparisonSynchronized(s, a, r, pu, ps)
                        },
                        onStopSyncComparison = { viewModel.stopComparisonPlayback() },
                        onAnalyzeVoiceComparison = { ayah, reciterId ->
                            viewModel.evaluateRecitationLocally(ayah, reciterId)
                        },
                        onUpdateLocation = { lat, lng, label -> viewModel.updateLocation(lat, lng, label) },
                        onFetchGpsLocation = { notify -> viewModel.fetchLiveGpsLocation(notifyUser = notify) },
                        onSelectGlobalCity = { city -> viewModel.selectGlobalCity(city) },
                        onUpdatePrayerCalculation = { methodId, madhhabId ->
                            viewModel.updatePrayerCalculationSettings(methodId, madhhabId)
                        },
                        onOpenSurahInReader = { s ->
                            viewModel.loadSurah(s)
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onToggleMemorizedSurah = { viewModel.toggleMemorizedSurah(it) },
                        memorizedJuz = memorizedJuz,
                        hifzTargets = hifzTargets,
                        fullMushafDailyPace = fullMushafDailyPace,
                        hifzTargetAyahs = hifzTargetAyahs,
                        isLoadingHifzAyahs = isLoadingHifzAyahs,
                        audioState = audioState,
                        onLoadHifzTargetAyahs = { sc, s, startA, endA, juz, page ->
                            viewModel.loadHifzTargetAyahs(sc, s, startA, endA, juz, page)
                        },
                        onStartHifzRepetition = { list, idx, repCount, inf, loopRange ->
                            viewModel.startHifzRepetitionPlayback(list, idx, repCount, inf, loopRange)
                        },
                        onUpdateHifzRepeatConfig = { repCount, inf, loopRange ->
                            viewModel.updateHifzRepeatConfig(repCount, inf, loopRange)
                        },
                        onSetHifzPlaybackSpeed = { viewModel.setHifzPlaybackSpeed(it) },
                        onToggleAudioPlayPause = { viewModel.togglePlayPause() },
                        onStopAudio = { viewModel.stopAudio() },
                        onSetDailyMushafPace = { viewModel.setFullMushafDailyPace(it) },
                        onConfirmHifzTarget = { sc, title, s, startA, endA, juz, pace, count, passed ->
                            viewModel.confirmHifzTarget(sc, title, s, startA, endA, juz, pace, count, passed)
                        },
                        onDeleteHifzTarget = { viewModel.deleteHifzTarget(it) },
                        onRecordHifzReview = { id, score -> viewModel.recordHifzReview(id, score) },
                        onToggleMemorizedJuz = { viewModel.toggleMemorizedJuz(it) },
                        onSelectKhatmaPlanDays = { days ->
                            viewModel.updateSettings(mapOf("khatmaPlanDays" to days))
                            viewModel.showMessage("تم تحديث خطة الختمة الفردية إلى $days يومًا ✓")
                        },
                        onNotify = { viewModel.showMessage(it) },
                        comparisonSurahNumber = comparisonSurahNumber,
                        comparisonAyahs = comparisonAyahs,
                        onSelectComparisonSurah = { viewModel.loadComparisonSurah(it) },
                        favoriteAzkarIds = favoriteAzkarIds,
                        favoriteAzkar = favoriteAzkar,
                        onToggleFavoriteDhikr = { catId, catTitle, dhikr ->
                            viewModel.toggleFavoriteDhikr(catId, catTitle, dhikr)
                        },
                        onEnableTajweedAndOpenReader = {
                            if (!profile.tajweedColorsEnabled) {
                                viewModel.updateSettings(mapOf("tajweedColorsEnabled" to true))
                            }
                            viewModel.loadSurah(
                                progress.lastSurahNumber.toInt().coerceIn(1, 114),
                                progress.lastAyahNumber.toInt().coerceAtLeast(1)
                            )
                            viewModel.selectTab(RattelTab.READER)
                        },
                        onOpenStats = { viewModel.selectTab(RattelTab.STATS) },
                        onOpenSettings = { viewModel.selectTab(RattelTab.SETTINGS) },
                        mistakesBank = mistakesBank,
                        userExtras = userExtras,
                        onUpdateUserExtras = { viewModel.updateUserExtras(it) },
                        onToggleMistakeResolved = { viewModel.toggleMistakeResolved(it) },
                        onDeleteMistake = { viewModel.deleteMistakeEntry(it) },
                        onPlayThematicPlaylist = { viewModel.playThematicAudioPlaylist(it) },
                        sunnahLog = sunnahLog,
                        qadaBalance = qadaBalance,
                        onUpdateSunnahLog = { viewModel.updateSunnahLog(it) },
                        onUpdateQadaBalance = { viewModel.updateQadaBalance(it) },
                        onOpenAdhkarTab = { viewModel.selectTab(RattelTab.ADHKAR) },
                        volumeKeyTasbihPulse = volumeKeyTasbihPulse
                    )

                    RattelTab.STATS -> StatsScreen(
                        progress = progress,
                        bookmarkCount = bookmarks.size,
                        monthlyHeatmap = monthlyHeatmap,
                        onBack = { viewModel.selectTab(RattelTab.SETTINGS) }
                    )

                    RattelTab.SETTINGS -> SettingsAndCustomizationScreen(
                        profile = profile,
                        ramadanPreviewOverride = ramadanPreviewOverride,
                        audioSpeed = audioState.playbackSpeed,
                        sleepTimerRemainingMs = audioState.sleepTimerRemainingMs,
                        stopAfterCurrentSurah = audioState.stopAfterCurrentSurah,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onSetAudioSpeed = { viewModel.setAudioSpeed(it) },
                        onSetSleepTimerMinutes = { viewModel.setSleepTimerMinutes(it) },
                        onSetSleepAfterCurrentSurah = { viewModel.setSleepAfterCurrentSurah(it) },
                        onToggleRamadanPreview = { viewModel.toggleRamadanPreview(it) },
                        onOpenTool = { section -> viewModel.selectToolsSection(section) },
                        onOpenStats = { viewModel.selectTab(RattelTab.STATS) },
                        onBackHome = { viewModel.selectTab(RattelTab.HOME) },
                        onSignOut = {
                            viewModel.stopAudio()
                            if (isCloudSyncEnabled) {
                                signOut(credentialManager = credentialManager, scope = scope)
                            } else {
                                onRequestExitOfflineToAuth()
                            }
                        },
                        isCloudSyncEnabled = isCloudSyncEnabled,
                        userExtras = userExtras,
                        onUpdateUserExtras = { viewModel.updateUserExtras(it) }
                    )
                }

                if (blueLightFilterEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x28FF8F00))
                    )
                }
            }
        }
    }
}

@Composable
private fun SeniorSubScreenTopBar(
    title: String,
    backTag: String,
    onBack: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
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
                onClick = onBack,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .minimumInteractiveComponentSize()
                    .testTag(backTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("رجوع", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = title,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
