package com.example.ui.viewmodel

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
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AudioFetchResult
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRepeatMode
import com.example.audio.OfflineRecitationComparator
import com.example.audio.QueuedAyahDescriptor
import com.example.audio.QuranAudioArchiveManager
import com.example.audio.QuranAudioPlayerManager
import com.example.audio.SynchronizedComparisonPlayer
import com.example.audio.VoiceRecitationRecorder
import com.example.core.AsrMadhhab
import com.example.core.AstronomicalCalculator
import com.example.core.GlobalCityPreset
import com.example.core.GlobalLocationHelper
import com.example.core.GpsFixResult
import com.example.core.HijriDateInfo
import com.example.core.PrayerCalculationMethod
import com.example.core.PrayerTimesResult
import com.example.core.ProgressDateHelper
import com.example.core.TajweedRulesRegistry
import com.example.data.local.AssetDataLoader
import com.example.data.local.LocalOfflineStore
import com.example.data.local.MushafPageData
import com.example.data.local.ProphetStoryJson
import com.example.data.local.QuranContentRepository
import com.example.data.local.QuranSeedData
import com.example.data.local.SpiritualSeedData
import com.example.data.local.WordTimingSegment
import com.example.data.local.room.FavoriteAzkarEntity
import com.example.data.local.room.PrayerTimeSettingsEntity
import com.example.data.local.room.RattelRoomDatabase
import com.example.data.local.room.RattelRoomRepository
import com.example.data.local.room.StructuredAyahIrabRecord
import com.example.data.local.room.StructuredTafsirRecord
import com.example.data.model.AyahBookmark
import com.example.data.model.AyahData
import com.example.data.model.ContemplationStudyRecord
import com.example.data.model.DhikrItem
import com.example.data.model.HifzTargetRecord
import com.example.data.model.MemorizationScope
import com.example.data.model.ReadingProgress
import com.example.data.model.TafsirDisplayMode
import com.example.data.model.UserSettingsProfile
import com.example.data.repository.RattelFirestoreRepository
import com.example.widget.PrayerTimesWidgetProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class RattelTab(val titleArabic: String) {
    HOME("الرئيسية"),
    SEARCH("البحث"),
    READER("المصحف"),
    INDEX("الفهرس"),
    ADHKAR("الأذكار"),
    CONTEMPLATION("التأمل"),
    SUNNAH_HADITH("السنن والأحاديث"),
    TOOLS("الأدوات"),
    STATS("الإحصائيات"),
    SETTINGS("الإعدادات")
}

enum class ToolsSection(val titleArabic: String) {
    HUB("مركز الأدوات الإيمانية"),
    CONTEMPLATION("التأمل في ملكوت الله وسنة رسوله الكريم"),
    VOICE_COMPARE("المقارنة الصوتية"),
    PROPHET_STORIES("قصص الأنبياء"),
    QIBLA("بوصلة القبلة"),
    PRAYER("مواقيت الصلاة"),
    ADHKAR("الأذكار والأدعية"),
    THEMATIC_TAFSIR("التفسير ومقارنة التفاسير"),
    TAJWEED("أحكام التجويد المعتمدة"),
    HADITHS("الأحاديث النبوية الشريفة"),
    MEMORIZATION("مركز الحفظ والتسميع"),
    KHATMA("خطة الختمة الفردية"),
    QURAN_DUAS_QUIZ("الأدعية القرآنية والاختبار"),
    SUNNAH_TRACKER("السنن الرواتب والقضاء")
}

data class HifzPlaybackRange(
    val ayahs: List<AyahData>,
    val loopWholeRange: Boolean = true
)

internal fun resolveNextAyahInHifzRange(
    range: HifzPlaybackRange,
    currentSurah: Int,
    currentAyah: Int
): AyahData? {
    if (range.ayahs.isEmpty()) return null
    val idx = range.ayahs.indexOfFirst { it.surahNumber == currentSurah && it.ayahNumber == currentAyah }
    if (idx < 0) return null
    val next = range.ayahs.getOrNull(idx + 1)
    if (next != null) return next
    return if (range.loopWholeRange && range.ayahs.size > 1) {
        range.ayahs.firstOrNull()
    } else {
        null
    }
}

enum class RecitationWordStatus {
    PASS,
    TAJWEED_ISSUE,
    HIFZ_ISSUE
}

enum class RecitationErrorCategory(val labelArabic: String) {
    MEMORIZATION("خطأ حفظ / تسرّع"),
    TAJWEED("ملاحظة تجويد"),
    SIGNAL("جودة الصوت")
}

data class RecitationWordEvaluation(
    val wordIndex: Int,
    val wordText: String,
    val status: RecitationWordStatus,
    val noteArabic: String
)

data class DetectedRecitationIssue(
    val category: RecitationErrorCategory,
    val titleArabic: String,
    val detailArabic: String,
    val wordText: String? = null
)

data class TajweedComparisonAnalysis(
    val overallScore: Int,
    val memorizationScore: Int = overallScore,
    val tajweedScore: Int = overallScore,
    val rhythmAlignmentScore: Int = overallScore,
    val userDurationSec: Double = 0.0,
    val sheikhDurationSec: Double = 0.0,
    val pronunciationFeedback: String,
    val tajweedNotes: List<String>,
    val strengthPoints: String,
    val improvementTip: String,
    val wordEvaluations: List<RecitationWordEvaluation> = emptyList(),
    val detectedErrors: List<DetectedRecitationIssue> = emptyList(),
    val sheikhEnvelope: List<Float> = emptyList(),
    val userAlignedEnvelope: List<Float> = emptyList()
)

sealed interface VoiceComparisonUiState {
    data object Idle : VoiceComparisonUiState
    data object Analyzing : VoiceComparisonUiState
    data class Success(val analysis: TajweedComparisonAnalysis) : VoiceComparisonUiState
    data class Error(val message: String) : VoiceComparisonUiState
}

data class ReaderScrollRequest(
    val pageNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val token: Long
)

class RattelViewModel(
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val firestoreRepo: RattelFirestoreRepository,
    private val quranContentRepo: QuranContentRepository,
    appContext: Context,
    private val isCloudSyncEnabled: Boolean = true
) : ViewModel() {

    private val applicationContext = appContext.applicationContext
    private val localStore = LocalOfflineStore(applicationContext)
    private val extrasStore = com.example.data.local.LocalExtrasStore(applicationContext)
    private val roomRepo = RattelRoomRepository(RattelRoomDatabase.getInstance(applicationContext))
    val voiceRecorder = VoiceRecitationRecorder(applicationContext)
    private val syncPlayer = SynchronizedComparisonPlayer(applicationContext)

    private val _userExtras = MutableStateFlow(extrasStore.loadUserExtras())
    val userExtras: StateFlow<com.example.core.UserExtrasSettings> = _userExtras.asStateFlow()

    private val _mushafStyle = MutableStateFlow(extrasStore.loadMushafStyle())
    val mushafStyle: StateFlow<com.example.core.MushafDisplayStyle> = _mushafStyle.asStateFlow()

    private val _mistakesBank = MutableStateFlow(extrasStore.loadMistakesBank())
    val mistakesBank: StateFlow<List<com.example.core.HifzMistakeEntry>> = _mistakesBank.asStateFlow()

    private val _parallelBookmarks = MutableStateFlow(extrasStore.loadParallelBookmarks())
    val parallelBookmarks: StateFlow<List<com.example.core.ParallelBookmarkSlot>> = _parallelBookmarks.asStateFlow()

    private val _lastListened = MutableStateFlow(extrasStore.loadLastListened())
    val lastListened: StateFlow<com.example.core.LastListenedState> = _lastListened.asStateFlow()

    private val _sunnahLog = MutableStateFlow(extrasStore.loadSunnahLog())
    val sunnahLog: StateFlow<com.example.core.SunnahPrayerDayLog> = _sunnahLog.asStateFlow()

    private val _qadaBalance = MutableStateFlow(extrasStore.loadQadaBalance())
    val qadaBalance: StateFlow<com.example.core.QadaPrayerBalance> = _qadaBalance.asStateFlow()

    private val _homeShortcuts = MutableStateFlow(extrasStore.loadHomeShortcuts())
    val homeShortcuts: StateFlow<List<com.example.core.HomeShortcutId>> = _homeShortcuts.asStateFlow()

    private val _monthlyHeatmap = MutableStateFlow(extrasStore.loadMonthlyHeatmap())
    val monthlyHeatmap: StateFlow<Map<String, Int>> = _monthlyHeatmap.asStateFlow()

    val favoriteAzkar: StateFlow<List<FavoriteAzkarEntity>> = roomRepo.observeFavoriteAzkar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favoriteAzkarIds: StateFlow<Set<String>> = roomRepo.observeFavoriteAzkarIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val offlineQuranAyahCount: StateFlow<Int> = quranContentRepo.observeOfflineQuranAyahCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _selectedStudyAyahTafsirs = MutableStateFlow<List<StructuredTafsirRecord>>(emptyList())
    val selectedStudyAyahTafsirs: StateFlow<List<StructuredTafsirRecord>> = _selectedStudyAyahTafsirs.asStateFlow()

    private val _selectedStudyAyahIrab = MutableStateFlow<StructuredAyahIrabRecord?>(null)
    val selectedStudyAyahIrab: StateFlow<StructuredAyahIrabRecord?> = _selectedStudyAyahIrab.asStateFlow()

    private var studyAyahObserverJob: Job? = null

    val prophetStories: List<ProphetStoryJson> = AssetDataLoader.loadProphetStories(applicationContext)
    private val precomputedWordTimings: Map<String, List<WordTimingSegment>> by lazy {
        AssetDataLoader.loadWordTimings(applicationContext)
    }

    private val _localProfile = MutableStateFlow(localStore.loadProfile())
    private val _optimisticProfilePatch = MutableStateFlow<Map<String, Any>>(emptyMap())
    private var settingsCloudSyncJob: Job? = null
    private val _localProgress = MutableStateFlow(localStore.loadProgress())
    private val _preferLocalProgress = MutableStateFlow(false)
    private val _localBookmarks = MutableStateFlow(localStore.loadBookmarks())
    private val _contemplationRecords = MutableStateFlow(localStore.loadContemplationRecords())
    val contemplationRecords: StateFlow<Map<String, ContemplationStudyRecord>> = _contemplationRecords.asStateFlow()

    private val _hifzTargets = MutableStateFlow(localStore.loadHifzTargets())
    val hifzTargets: StateFlow<List<HifzTargetRecord>> = _hifzTargets.asStateFlow()

    private val _memorizedJuz = MutableStateFlow(localStore.loadMemorizedJuz())
    val memorizedJuz: StateFlow<List<Int>> = _memorizedJuz.asStateFlow()

    private val _fullMushafDailyPace = MutableStateFlow(localStore.loadFullMushafDailyPace())
    val fullMushafDailyPace: StateFlow<String> = _fullMushafDailyPace.asStateFlow()

    private val _hifzTargetAyahs = MutableStateFlow<List<AyahData>>(QuranSeedData.bundledAyahs[1].orEmpty())
    val hifzTargetAyahs: StateFlow<List<AyahData>> = _hifzTargetAyahs.asStateFlow()

    private val _isLoadingHifzAyahs = MutableStateFlow(false)
    val isLoadingHifzAyahs: StateFlow<Boolean> = _isLoadingHifzAyahs.asStateFlow()

    private val _hifzPlaybackRange = MutableStateFlow<HifzPlaybackRange?>(null)
    val hifzPlaybackRange: StateFlow<HifzPlaybackRange?> = _hifzPlaybackRange.asStateFlow()

    private fun applyProfilePatch(base: UserSettingsProfile, patch: Map<String, Any>): UserSettingsProfile {
        if (patch.isEmpty()) return base
        return base.copy(
            displayName = (patch["displayName"] as? String) ?: base.displayName,
            themeId = (patch["themeId"] as? String) ?: base.themeId,
            customBgHex = (patch["customBgHex"] as? String) ?: base.customBgHex,
            customTextHex = (patch["customTextHex"] as? String) ?: base.customTextHex,
            fontFamilyId = (patch["fontFamilyId"] as? String) ?: base.fontFamilyId,
            quranFontSizeSp = (patch["quranFontSizeSp"] as? Number)?.toLong() ?: base.quranFontSizeSp,
            uiFontSizeSp = (patch["uiFontSizeSp"] as? Number)?.toLong() ?: base.uiFontSizeSp,
            lineSpacingLevel = (patch["lineSpacingLevel"] as? Number)?.toLong() ?: base.lineSpacingLevel,
            tajweedColorsEnabled = (patch["tajweedColorsEnabled"] as? Boolean) ?: base.tajweedColorsEnabled,
            mushafMirrorMode = false,
            dailyWirdPages = (patch["dailyWirdPages"] as? Number)?.toLong() ?: base.dailyWirdPages,
            khatmaPlanDays = (patch["khatmaPlanDays"] as? Number)?.toLong() ?: base.khatmaPlanDays,
            onboardingCompleted = (patch["onboardingCompleted"] as? Boolean) ?: base.onboardingCompleted,
            kidsPin = (patch["kidsPin"] as? String) ?: base.kidsPin,
            smartNightMode = (patch["smartNightMode"] as? Boolean) ?: base.smartNightMode,
            ramadanModeAuto = (patch["ramadanModeAuto"] as? Boolean) ?: base.ramadanModeAuto,
            notificationsEnabled = (patch["notificationsEnabled"] as? Boolean) ?: base.notificationsEnabled
        )
    }

    val profile: StateFlow<UserSettingsProfile> = if (isCloudSyncEnabled) {
        combine(
            firestoreRepo.observeProfile(currentUserId)
                .map { it ?: localStore.loadProfile().copy(id = currentUserId, userId = currentUserId, displayName = initialDisplayName) }
                .catch { err ->
                    unwrapFirestoreOrThrow(err)
                    emit(_localProfile.value)
                },
            _optimisticProfilePatch
        ) { remote, patch ->
            applyProfilePatch(remote, patch)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = localStore.loadProfile().copy(id = currentUserId, userId = currentUserId, displayName = initialDisplayName)
        )
    } else {
        _localProfile.asStateFlow()
    }

    val readingProgress: StateFlow<ReadingProgress> = if (isCloudSyncEnabled) {
        combine(
            firestoreRepo.observeReadingProgress(currentUserId)
                .catch { err ->
                    unwrapFirestoreOrThrow(err)
                    emit(null)
                },
            _localProgress,
            _preferLocalProgress
        ) { remote, local, preferLocal ->
            if (preferLocal || remote == null) {
                local.copy(id = "reading", userId = currentUserId)
            } else {
                remote
            }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = localStore.loadProgress().copy(id = "reading", userId = currentUserId)
            )
    } else {
        _localProgress.asStateFlow()
    }

    val bookmarks: StateFlow<List<AyahBookmark>> = if (isCloudSyncEnabled) {
        firestoreRepo.observeBookmarks(currentUserId)
            .catch { err ->
                unwrapFirestoreOrThrow(err)
                emit(_localBookmarks.value)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), _localBookmarks.value)
    } else {
        _localBookmarks.asStateFlow()
    }

    private val _activeTab = MutableStateFlow(RattelTab.HOME)
    val activeTab: StateFlow<RattelTab> = _activeTab.asStateFlow()

    private val _toolsSection = MutableStateFlow(ToolsSection.HUB)
    val toolsSection: StateFlow<ToolsSection> = _toolsSection.asStateFlow()

    private val _currentSurahNumber = MutableStateFlow(1)
    val currentSurahNumber: StateFlow<Int> = _currentSurahNumber.asStateFlow()

    private val _currentAyahs = MutableStateFlow<List<AyahData>>(emptyList())
    val currentAyahs: StateFlow<List<AyahData>> = _currentAyahs.asStateFlow()

    private val _allMushafPages = MutableStateFlow<List<MushafPageData>>(emptyList())
    val allMushafPages: StateFlow<List<MushafPageData>> = _allMushafPages.asStateFlow()

    private var scrollTokenCounter = 0L
    private val _scrollRequest = MutableStateFlow<ReaderScrollRequest?>(null)
    val scrollRequest: StateFlow<ReaderScrollRequest?> = _scrollRequest.asStateFlow()

    private val _isLoadingSurah = MutableStateFlow(false)
    val isLoadingSurah: StateFlow<Boolean> = _isLoadingSurah.asStateFlow()

    private val _isMushafMode = MutableStateFlow(true)
    val isMushafMode: StateFlow<Boolean> = _isMushafMode.asStateFlow()

    private val _ramadanPreviewOverride = MutableStateFlow(false)
    val ramadanPreviewOverride: StateFlow<Boolean> = _ramadanPreviewOverride.asStateFlow()

    private val _blueLightFilterEnabled = MutableStateFlow(false)
    val blueLightFilterEnabled: StateFlow<Boolean> = _blueLightFilterEnabled.asStateFlow()

    private val _keepScreenOnEnabled = MutableStateFlow(true)
    val keepScreenOnEnabled: StateFlow<Boolean> = _keepScreenOnEnabled.asStateFlow()

    private val _autoScrollEnabled = MutableStateFlow(false)
    val autoScrollEnabled: StateFlow<Boolean> = _autoScrollEnabled.asStateFlow()

    private val _autoScrollSpeed = MutableStateFlow(1)
    val autoScrollSpeed: StateFlow<Int> = _autoScrollSpeed.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahData>>(emptyList())
    val searchResults: StateFlow<List<AyahData>> = _searchResults.asStateFlow()

    private val _tafsirMode = MutableStateFlow(
        when (localStore.loadTafsirModeId()) {
            TafsirDisplayMode.MUYASSAR.id -> TafsirDisplayMode.MUYASSAR
            TafsirDisplayMode.BOTH.id -> TafsirDisplayMode.BOTH
            else -> TafsirDisplayMode.MUKHTASAR
        }
    )
    val tafsirMode: StateFlow<TafsirDisplayMode> = _tafsirMode.asStateFlow()

    private val _comparisonSurahNumber = MutableStateFlow(1)
    val comparisonSurahNumber: StateFlow<Int> = _comparisonSurahNumber.asStateFlow()

    private val _comparisonAyahs = MutableStateFlow<List<AyahData>>(QuranSeedData.bundledAyahs[1].orEmpty())
    val comparisonAyahs: StateFlow<List<AyahData>> = _comparisonAyahs.asStateFlow()

    private val _voiceComparisonState = MutableStateFlow<VoiceComparisonUiState>(VoiceComparisonUiState.Idle)
    val voiceComparisonState: StateFlow<VoiceComparisonUiState> = _voiceComparisonState.asStateFlow()

    private val _isSyncPlaying = MutableStateFlow(false)
    val isSyncPlaying: StateFlow<Boolean> = _isSyncPlaying.asStateFlow()

    private val initialLocationSettings = localStore.loadSavedLocationSettings()

    private val _userLatitude = MutableStateFlow(initialLocationSettings.latitude)
    private val _userLongitude = MutableStateFlow(initialLocationSettings.longitude)
    private val _locationTimeZoneId = MutableStateFlow(initialLocationSettings.timeZoneId)
    private val _locationLabel = MutableStateFlow(initialLocationSettings.label)
    val locationLabel: StateFlow<String> = _locationLabel.asStateFlow()

    private val _calculationMethodId = MutableStateFlow(initialLocationSettings.calculationMethodId)
    val calculationMethodId: StateFlow<String> = _calculationMethodId.asStateFlow()

    private val _asrMadhhabId = MutableStateFlow(initialLocationSettings.asrMadhhabId)
    val asrMadhhabId: StateFlow<String> = _asrMadhhabId.asStateFlow()

    private val _isFetchingGps = MutableStateFlow(false)
    val isFetchingGps: StateFlow<Boolean> = _isFetchingGps.asStateFlow()

    private val _gpsAccuracyMeters = MutableStateFlow<Float?>(null)
    val gpsAccuracyMeters: StateFlow<Float?> = _gpsAccuracyMeters.asStateFlow()

    private val _prayerTimes = MutableStateFlow(computeCurrentPrayerTimes())
    val prayerTimes: StateFlow<PrayerTimesResult> = _prayerTimes.asStateFlow()

    private val _hijriDate = MutableStateFlow(AstronomicalCalculator.getHijriDateInfo())
    val hijriDate: StateFlow<HijriDateInfo> = _hijriDate.asStateFlow()

    private val _qiblaBearing = MutableStateFlow(
        AstronomicalCalculator.calculateQiblaBearing(
            initialLocationSettings.latitude,
            initialLocationSettings.longitude
        )
    )
    val qiblaBearing: StateFlow<Float> = _qiblaBearing.asStateFlow()

    private val _distanceToKaabaKm = MutableStateFlow(
        AstronomicalCalculator.calculateDistanceToKaabaKm(
            initialLocationSettings.latitude,
            initialLocationSettings.longitude
        )
    )
    val distanceToKaabaKm: StateFlow<Int> = _distanceToKaabaKm.asStateFlow()

    private fun computeCurrentPrayerTimes(): PrayerTimesResult {
        val tz = _locationTimeZoneId.value?.let { TimeZone.getTimeZone(it) }
        return AstronomicalCalculator.calculatePrayerTimes(
            latitude = _userLatitude.value,
            longitude = _userLongitude.value,
            timeZone = tz,
            calculationMethod = PrayerCalculationMethod.fromId(_calculationMethodId.value),
            asrMadhhab = AsrMadhhab.fromId(_asrMadhhabId.value)
        )
    }

    private val _notificationToggles = MutableStateFlow(
        SpiritualSeedData.notificationTypes.associate { it.id to true }
    )
    val notificationToggles: StateFlow<Map<String, Boolean>> = _notificationToggles.asStateFlow()

    private val _quietHoursEnabled = MutableStateFlow(true)
    val quietHoursEnabled: StateFlow<Boolean> = _quietHoursEnabled.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val audioArchiveManager = QuranAudioArchiveManager(applicationContext)

    private val audioManager: QuranAudioPlayerManager = QuranAudioPlayerManager(
        context = applicationContext,
        scope = viewModelScope,
        archiveManager = audioArchiveManager,
        nextAyahProvider = { surah, ayah, repeatSurah ->
            val activeRange = _hifzPlaybackRange.value
            val next = if (activeRange != null && activeRange.ayahs.isNotEmpty()) {
                resolveNextAyahInHifzRange(activeRange, surah, ayah)
            } else {
                val currentList = _currentAyahs.value.takeIf { it.firstOrNull()?.surahNumber == surah }
                    ?: quranContentRepo.getSurahAyahs(surah)
                currentList.firstOrNull { it.ayahNumber == ayah + 1 }
                    ?: if (repeatSurah) currentList.firstOrNull()
                    else quranContentRepo.getNextAyahAcrossQuran(surah, ayah)
            }
            next?.let { QueuedAyahDescriptor(it.surahNumber, it.ayahNumber, it.textArabic) }
        },
        onActiveAyahChanged = { surah, ayah ->
            saveLastListenedPosition(surah, ayah)
            if (surah != _currentSurahNumber.value) {
                viewModelScope.launch {
                    _currentSurahNumber.value = surah
                    _currentAyahs.value = quranContentRepo.getSurahAyahs(surah)
                }
            }
        },
        onAyahCompleted = { surah, ayah ->
            viewModelScope.launch {
                val activeRange = _hifzPlaybackRange.value
                if (activeRange != null && activeRange.ayahs.isNotEmpty()) {
                    val idx = activeRange.ayahs.indexOfFirst { it.surahNumber == surah && it.ayahNumber == ayah }
                    if (idx >= 0) {
                        val nextInRange = activeRange.ayahs.getOrNull(idx + 1)
                        if (nextInRange != null) {
                            audioManager.playAyah(nextInRange.surahNumber, nextInRange.ayahNumber, nextInRange.textArabic, "husary")
                            return@launch
                        } else if (activeRange.loopWholeRange) {
                            val firstInRange = activeRange.ayahs.first()
                            audioManager.playAyah(firstInRange.surahNumber, firstInRange.ayahNumber, firstInRange.textArabic, "husary")
                            return@launch
                        } else {
                            _hifzPlaybackRange.value = null
                            _snackbarMessage.value = "أتممت تكرار الورد المحدد بنجاح"
                            return@launch
                        }
                    }
                }

                val isSurahRepeat = audioManager.state.value.repeatMode == AudioRepeatMode.REPEAT_SURAH
                val stopAfterSurah = audioManager.state.value.stopAfterCurrentSurah
                val currentList = _currentAyahs.value.takeIf { it.firstOrNull()?.surahNumber == surah }
                    ?: quranContentRepo.getSurahAyahs(surah)
                val sameSurahNext = currentList.firstOrNull { it.ayahNumber == ayah + 1 }
                if (sameSurahNext == null && stopAfterSurah) {
                    audioManager.stop()
                    return@launch
                }
                val nextAyah = if (sameSurahNext != null) {
                    sameSurahNext
                } else if (isSurahRepeat) {
                    currentList.firstOrNull()
                } else {
                    quranContentRepo.getNextAyahAcrossQuran(surah, ayah)
                }
                if (nextAyah != null) {
                    if (nextAyah.surahNumber != _currentSurahNumber.value) {
                        _currentSurahNumber.value = nextAyah.surahNumber
                        _currentAyahs.value = quranContentRepo.getSurahAyahs(nextAyah.surahNumber)
                    }
                    audioManager.playAyah(nextAyah.surahNumber, nextAyah.ayahNumber, nextAyah.textArabic, "husary")
                }
            }
        }
    )
    val audioState: StateFlow<AudioPlaybackState> = audioManager.state

    private var cloudInitJob: Job? = null

    init {
        audioManager.setClarityBoost(_userExtras.value.clarityBoostEnabled)
        audioManager.setInterAyahPauseMs(_userExtras.value.interAyahPauseMs)
        audioManager.setShadowingGapEnabled(_userExtras.value.shadowingGapEnabled)
        if (isCloudSyncEnabled) {
            cloudInitJob = viewModelScope.launch {
                try {
                    firestoreRepo.ensureProfileInitialized(currentUserId, initialDisplayName)
                    firestoreRepo.ensureProgressInitialized(currentUserId)
                } catch (e: Exception) {
                    Log.w(TAG, "Initial Firestore sync warning", e)
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { TajweedRulesRegistry.initialize(applicationContext) }
            runCatching { quranContentRepo.ensureRoomDatabaseSeeded() }
            _allMushafPages.value = quranContentRepo.getAllPagesGrouped()
        }
        val resumeSurah = _localProgress.value.lastSurahNumber.toInt().coerceIn(1, 114)
        val resumeAyah = _localProgress.value.lastAyahNumber.toInt().coerceAtLeast(1)
        loadSurah(resumeSurah, resumeAyah, recordProgress = false)
        loadComparisonSurah(1)

        // Keep prayer countdown & Hijri day accurate automatically every minute
        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                _prayerTimes.value = computeCurrentPrayerTimes()
                _hijriDate.value = AstronomicalCalculator.getHijriDateInfo()
            }
        }

        // Seed/sync Room prayer time settings on startup and refresh widget
        viewModelScope.launch {
            runCatching {
                val roomSettings = roomRepo.getOrSeedPrayerSettings(localStore)
                _userLatitude.value = roomSettings.latitude
                _userLongitude.value = roomSettings.longitude
                _locationTimeZoneId.value = roomSettings.timeZoneId
                _locationLabel.value = roomSettings.locationLabel
                _calculationMethodId.value = roomSettings.calculationMethodId
                _asrMadhhabId.value = roomSettings.asrMadhhabId
                _prayerTimes.value = computeCurrentPrayerTimes()
                _qiblaBearing.value = AstronomicalCalculator.calculateQiblaBearing(
                    roomSettings.latitude,
                    roomSettings.longitude
                )
                _distanceToKaabaKm.value = AstronomicalCalculator.calculateDistanceToKaabaKm(
                    roomSettings.latitude,
                    roomSettings.longitude
                )
            }
        }

        // Automatically refresh live GPS location if permission is already granted and user uses GPS/default
        if (GlobalLocationHelper.hasLocationPermission(applicationContext) &&
            (!initialLocationSettings.hasExplicitSelection || initialLocationSettings.label.contains("GPS"))
        ) {
            fetchLiveGpsLocation(notifyUser = false)
        }
    }

    fun toggleFavoriteDhikr(categoryId: String, categoryTitleArabic: String, dhikr: DhikrItem) {
        viewModelScope.launch {
            val added = roomRepo.toggleFavoriteDhikr(categoryId, categoryTitleArabic, dhikr)
            _snackbarMessage.value = if (added) "تمت إضافة الذكر إلى المفضلة" else "تمت إزالة الذكر من المفضلة"
        }
    }

    fun setTafsirMode(mode: TafsirDisplayMode) {
        _tafsirMode.value = mode
        localStore.saveTafsirModeId(mode.id)
    }

    fun prepareAyahStudyData(ayah: AyahData) {
        studyAyahObserverJob?.cancel()
        studyAyahObserverJob = viewModelScope.launch {
            launch(Dispatchers.IO) {
                runCatching {
                    roomRepo.getOrStoreStructuredTafsirsForAyah(ayah, quranContentRepo::normalizeArabicForSearch)
                    roomRepo.getOrComputeAndStoreAyahIrab(ayah)
                }
            }
            launch {
                roomRepo.observeStructuredTafsirsForAyah(ayah.surahNumber, ayah.ayahNumber)
                    .collect { _selectedStudyAyahTafsirs.value = it }
            }
            launch {
                roomRepo.observeAyahIrab(ayah.surahNumber, ayah.ayahNumber)
                    .collect { _selectedStudyAyahIrab.value = it }
            }
        }
    }

    fun loadComparisonSurah(surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        _comparisonSurahNumber.value = safeSurah
        viewModelScope.launch {
            _comparisonAyahs.value = quranContentRepo.getSurahAyahs(safeSurah)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectTab(tab: RattelTab) {
        _activeTab.value = tab
    }

    fun selectToolsSection(section: ToolsSection) {
        _activeTab.value = RattelTab.TOOLS
        _toolsSection.value = section
    }

    fun saveContemplationStudy(
        entryId: String,
        isStudied: Boolean,
        quizAnsweredCorrectly: Boolean,
        confidenceLevel: Int,
        notes: String
    ) {
        val prev = _contemplationRecords.value[entryId]
        val updated = ContemplationStudyRecord(
            entryId = entryId,
            isStudied = isStudied || quizAnsweredCorrectly || notes.isNotBlank(),
            quizAnsweredCorrectly = quizAnsweredCorrectly || (prev?.quizAnsweredCorrectly == true),
            confidenceLevel = confidenceLevel.coerceIn(1, 3),
            notes = notes,
            updatedAtMillis = System.currentTimeMillis()
        )
        _contemplationRecords.value = localStore.upsertContemplationRecord(updated)
    }

    fun toggleContemplationStudied(entryId: String) {
        val prev = _contemplationRecords.value[entryId]
        val nextStudied = !(prev?.isStudied ?: false)
        val updated = ContemplationStudyRecord(
            entryId = entryId,
            isStudied = nextStudied,
            quizAnsweredCorrectly = prev?.quizAnsweredCorrectly ?: false,
            confidenceLevel = prev?.confidenceLevel ?: if (nextStudied) 2 else 1,
            notes = prev?.notes ?: "",
            updatedAtMillis = System.currentTimeMillis()
        )
        _contemplationRecords.value = localStore.upsertContemplationRecord(updated)
    }

    fun openQuranAyahFromStudy(surahNumber: Int, ayahNumber: Int, autoPlay: Boolean = false) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceAtLeast(1)
        _activeTab.value = RattelTab.READER
        viewModelScope.launch {
            if (_allMushafPages.value.isEmpty()) {
                _allMushafPages.value = quranContentRepo.getAllPagesGrouped()
            }
            val ayahs = quranContentRepo.getSurahAyahs(safeSurah)
            _currentSurahNumber.value = safeSurah
            _currentAyahs.value = ayahs
            val target = ayahs.firstOrNull { it.ayahNumber == safeAyah } ?: ayahs.firstOrNull()
            val page = target?.pageNumber
                ?: QuranSeedData.allSurahs.firstOrNull { it.number == safeSurah }?.startPage
                ?: 1
            _scrollRequest.value = ReaderScrollRequest(
                pageNumber = page,
                surahNumber = safeSurah,
                ayahNumber = target?.ayahNumber ?: safeAyah,
                token = ++scrollTokenCounter
            )
            if (autoPlay && target != null) {
                playAyah(target)
            }
        }
    }

    fun toggleMushafMode(mushaf: Boolean) {
        _isMushafMode.value = mushaf
    }

    fun toggleRamadanPreview(enabled: Boolean) {
        _ramadanPreviewOverride.value = enabled
    }

    fun toggleBlueLightFilter(enabled: Boolean) {
        _blueLightFilterEnabled.value = enabled
    }

    fun toggleKeepScreenOn(enabled: Boolean) {
        _keepScreenOnEnabled.value = enabled
    }

    fun toggleAutoScroll(enabled: Boolean) {
        _autoScrollEnabled.value = enabled
    }

    fun cycleAutoScrollSpeed() {
        _autoScrollSpeed.value = when (_autoScrollSpeed.value) {
            1 -> 2
            2 -> 3
            else -> 1
        }
    }

    fun consumeScrollRequest() {
        _scrollRequest.value = null
    }

    fun onVisibleMushafPageChanged(pageNumber: Int) {
        val pageData = _allMushafPages.value.firstOrNull { it.pageNumber == pageNumber } ?: return
        val primarySurah = pageData.primarySurahNumber
        val firstAyah = pageData.ayahs.firstOrNull()?.ayahNumber ?: 1
        if (primarySurah != _currentSurahNumber.value) {
            _currentSurahNumber.value = primarySurah
            viewModelScope.launch {
                _currentAyahs.value = quranContentRepo.getSurahAyahs(primarySurah)
            }
        }
        val curProgress = _localProgress.value
        if (curProgress.lastPageNumber.toInt() != pageNumber || curProgress.lastSurahNumber.toInt() != primarySurah) {
            _localProgress.value = localStore.updateProgress(
                surahNumber = primarySurah,
                ayahNumber = firstAyah,
                pageNumber = pageNumber,
                incrementPages = 0L,
                incrementAyat = 0L,
                incrementMinutes = 0L
            )
            _preferLocalProgress.value = true
        }
    }

    private fun syncSurahStudyCacheInBackground(ayahs: List<AyahData>) {
        if (ayahs.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                roomRepo.syncQuranAyahs(ayahs, quranContentRepo::normalizeArabicForSearch)
                roomRepo.syncStructuredTafsirsForSurah(ayahs, quranContentRepo::normalizeArabicForSearch)
                roomRepo.syncStructuredIrabForSurah(ayahs)
            }
        }
    }

    fun loadSurah(surahNumber: Int, targetAyah: Int = 1, recordProgress: Boolean = true) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        _currentSurahNumber.value = safeSurah
        viewModelScope.launch {
            _isLoadingSurah.value = true
            if (_allMushafPages.value.isEmpty()) {
                _allMushafPages.value = quranContentRepo.getAllPagesGrouped()
            }
            val ayahs = quranContentRepo.getSurahAyahs(safeSurah)
            _currentAyahs.value = ayahs
            _isLoadingSurah.value = false
            syncSurahStudyCacheInBackground(ayahs)
            val targetAyahObj = ayahs.firstOrNull { it.ayahNumber == targetAyah } ?: ayahs.firstOrNull()
            val page = targetAyahObj?.pageNumber
                ?: QuranSeedData.allSurahs.firstOrNull { it.number == safeSurah }?.startPage
                ?: 1
            _scrollRequest.value = ReaderScrollRequest(
                pageNumber = page,
                surahNumber = safeSurah,
                ayahNumber = targetAyahObj?.ayahNumber ?: targetAyah,
                token = ++scrollTokenCounter
            )
            if (recordProgress) {
                recordReadingProgress(safeSurah, targetAyah, page, incrementPages = 0L, incrementAyat = 0L)
            }
        }
    }

    fun openPage(pageNumber: Int) {
        val safePage = pageNumber.coerceIn(1, 604)
        _activeTab.value = RattelTab.READER
        viewModelScope.launch {
            if (_allMushafPages.value.isEmpty()) {
                _allMushafPages.value = quranContentRepo.getAllPagesGrouped()
            }
            val pageData = _allMushafPages.value.firstOrNull { it.pageNumber == safePage }
            val primarySurah = pageData?.primarySurahNumber ?: QuranSeedData.getSurahByPage(safePage).number
            val firstAyahOnPage = pageData?.ayahs?.firstOrNull()?.ayahNumber ?: 1
            if (primarySurah != _currentSurahNumber.value || _currentAyahs.value.isEmpty()) {
                _currentSurahNumber.value = primarySurah
                val loadedAyahs = quranContentRepo.getSurahAyahs(primarySurah)
                _currentAyahs.value = loadedAyahs
                syncSurahStudyCacheInBackground(loadedAyahs)
            }
            _scrollRequest.value = ReaderScrollRequest(
                pageNumber = safePage,
                surahNumber = primarySurah,
                ayahNumber = firstAyahOnPage,
                token = ++scrollTokenCounter
            )
            recordReadingProgress(primarySurah, firstAyahOnPage, safePage, incrementPages = 1L, incrementAyat = 5L, incrementMinutes = 2L)
        }
    }

    fun recordReadingProgress(
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int,
        incrementPages: Long = 1L,
        incrementAyat: Long = 5L,
        incrementMinutes: Long = 2L
    ) {
        viewModelScope.launch {
            _localProgress.value = localStore.updateProgress(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                incrementPages = incrementPages,
                incrementAyat = incrementAyat,
                incrementMinutes = incrementMinutes
            )
            if (incrementPages > 0L || incrementAyat > 0L) {
                _monthlyHeatmap.value = extrasStore.recordDailyActivity(incrementPages.coerceAtLeast(1L).toInt())
            }
            _preferLocalProgress.value = true
            if (!isCloudSyncEnabled) {
                return@launch
            }
            try {
                cloudInitJob?.join()
                firestoreRepo.updateReadingProgress(
                    userId = currentUserId,
                    current = readingProgress.value,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    pageNumber = pageNumber,
                    incrementPages = incrementPages,
                    incrementAyat = incrementAyat,
                    incrementMinutes = incrementMinutes
                )
                _preferLocalProgress.value = false
            } catch (e: Exception) {
                _preferLocalProgress.value = true
                Log.w(TAG, "Cloud progress sync deferred locally: ${e.message}")
            }
        }
    }

    fun searchQuran(query: String) {
        viewModelScope.launch {
            _searchResults.value = quranContentRepo.searchQuran(query)
        }
    }

    fun completeOnboarding(themeId: String, fontSizeSp: Long, dailyWirdPages: Long) {
        val safeTheme = ProgressDateHelper.sanitizeThemeId(themeId)
        val updates = mapOf(
            "themeId" to safeTheme,
            "customBgHex" to "",
            "quranFontSizeSp" to fontSizeSp.coerceIn(16L, 48L),
            "dailyWirdPages" to dailyWirdPages.coerceIn(1L, 60L),
            "onboardingCompleted" to true
        )
        _optimisticProfilePatch.value = _optimisticProfilePatch.value + updates
        _localProfile.value = localStore.updateProfile(updates)
        viewModelScope.launch {
            if (!isCloudSyncEnabled) {
                return@launch
            }
            try {
                cloudInitJob?.join()
                firestoreRepo.updateProfileFields(currentUserId, updates)
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "تعذّر حفظ الإعدادات سحابيًا، تم الحفظ محليًا"
            }
        }
    }

    fun updateSettings(updates: Map<String, Any>) {
        val sanitized = mutableMapOf<String, Any>()
        updates.forEach { (k, v) ->
            when (k) {
                "displayName" -> sanitized[k] = ProgressDateHelper.sanitizeDisplayName(v as? String)
                "themeId" -> {
                    sanitized["themeId"] = ProgressDateHelper.sanitizeThemeId(v as? String)
                    sanitized["customBgHex"] = ""
                }
                "customBgHex" -> sanitized[k] = ProgressDateHelper.sanitizeHexColor(v as? String)
                "customTextHex" -> sanitized[k] = ProgressDateHelper.sanitizeHexColor(v as? String)
                "fontFamilyId" -> sanitized[k] = ProgressDateHelper.sanitizeFontFamilyId(v as? String)
                "kidsPin" -> sanitized[k] = ProgressDateHelper.sanitizeKidsPin(v as? String)
                "quranFontSizeSp" -> (v as? Number)?.toLong()?.coerceIn(16L, 48L)?.let { sanitized[k] = it }
                "uiFontSizeSp" -> (v as? Number)?.toLong()?.coerceIn(12L, 24L)?.let { sanitized[k] = it }
                "lineSpacingLevel" -> (v as? Number)?.toLong()?.coerceIn(1L, 3L)?.let { sanitized[k] = it }
                "dailyWirdPages" -> (v as? Number)?.toLong()?.coerceIn(1L, 60L)?.let { sanitized[k] = it }
                "khatmaPlanDays" -> (v as? Number)?.toLong()?.coerceIn(7L, 365L)?.let { sanitized[k] = it }
                "tajweedColorsEnabled",
                "onboardingCompleted",
                "ramadanModeAuto",
                "smartNightMode",
                "notificationsEnabled" -> (v as? Boolean)?.let { sanitized[k] = it }
                else -> Unit
            }
        }
        if (sanitized.isEmpty()) return

        _optimisticProfilePatch.value = _optimisticProfilePatch.value + sanitized
        _localProfile.value = localStore.updateProfile(sanitized)

        if (!isCloudSyncEnabled) return

        settingsCloudSyncJob?.cancel()
        settingsCloudSyncJob = viewModelScope.launch {
            delay(280L)
            val payload = _optimisticProfilePatch.value
            if (payload.isEmpty()) return@launch
            try {
                cloudInitJob?.join()
                firestoreRepo.updateProfileFields(currentUserId, payload)
            } catch (e: Exception) {
                Log.w(TAG, "Cloud settings sync skipped, kept locally: ${e.message}")
            }
        }
    }

    fun addBookmark(ayah: AyahData, folderName: String = "مفضلة") {
        val safeSurah = ayah.surahNumber.coerceIn(1, 114)
        val safeAyah = ayah.ayahNumber.coerceIn(1, 286)
        val safePage = ayah.pageNumber.coerceIn(1, 604)
        val surahName = QuranSeedData.allSurahs.firstOrNull { it.number == safeSurah }?.arabicName ?: "القرآن"
        val safeFolder = folderName.trim().ifBlank { "مفضلة" }.take(40)
        val safePreview = ayah.textArabic.trim().ifBlank { "آية كريمة" }.take(240)
        viewModelScope.launch {
            if (!isCloudSyncEnabled) {
                _localBookmarks.value = localStore.addBookmark(
                    AyahBookmark(
                        surahNumber = safeSurah.toLong(),
                        ayahNumber = safeAyah.toLong(),
                        pageNumber = safePage.toLong(),
                        surahName = surahName,
                        ayahTextPreview = safePreview,
                        folderName = safeFolder
                    )
                )
                _snackbarMessage.value = "تمت إضافة الآية إلى $safeFolder"
                return@launch
            }
            try {
                cloudInitJob?.join()
                firestoreRepo.addBookmark(
                    userId = currentUserId,
                    surahNumber = safeSurah,
                    ayahNumber = safeAyah,
                    pageNumber = safePage,
                    surahName = surahName,
                    ayahTextPreview = safePreview,
                    folderName = safeFolder
                )
                _snackbarMessage.value = "تمت إضافة الآية إلى $safeFolder"
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "تعذّر حفظ العلامة"
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            if (!isCloudSyncEnabled) {
                _localBookmarks.value = localStore.deleteBookmark(bookmarkId)
                return@launch
            }
            try {
                cloudInitJob?.join()
                firestoreRepo.deleteBookmark(currentUserId, bookmarkId)
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "تعذّر حذف العلامة"
            }
        }
    }


    fun toggleMemorizedSurah(surahNumber: Int) {
        viewModelScope.launch {
            _localProgress.value = localStore.toggleMemorizedSurah(surahNumber)
            _preferLocalProgress.value = true
            if (!isCloudSyncEnabled) {
                return@launch
            }
            try {
                cloudInitJob?.join()
                firestoreRepo.toggleMemorizedSurah(currentUserId, readingProgress.value, surahNumber)
                _preferLocalProgress.value = false
            } catch (e: Exception) {
                _preferLocalProgress.value = true
                Log.w(TAG, "Cloud memorized surah sync deferred locally: ${e.message}")
            }
        }
    }

    // Complete Memorization & Repetition Studio Controls
    fun loadHifzTargetAyahs(
        scope: MemorizationScope,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        juzNumber: Int,
        mushafPage: Int = 1
    ) {
        viewModelScope.launch {
            _isLoadingHifzAyahs.value = true
            try {
                val loaded = when (scope) {
                    MemorizationScope.AYAH -> {
                        val list = quranContentRepo.getSurahAyahs(surahNumber.coerceIn(1, 114))
                        val from = minOf(startAyah, endAyah).coerceAtLeast(1)
                        val to = maxOf(startAyah, endAyah).coerceAtLeast(from)
                        list.filter { it.ayahNumber in from..to }.ifEmpty { list.take(1) }
                    }
                    MemorizationScope.SURAH -> {
                        quranContentRepo.getSurahAyahs(surahNumber.coerceIn(1, 114))
                    }
                    MemorizationScope.JUZ -> {
                        quranContentRepo.getJuzAyahs(juzNumber.coerceIn(1, 30))
                    }
                    MemorizationScope.FULL_QURAN -> {
                        quranContentRepo.getPageAyahs(mushafPage.coerceIn(1, 604))
                    }
                }
                _hifzTargetAyahs.value = loaded
            } finally {
                _isLoadingHifzAyahs.value = false
            }
        }
    }

    fun startHifzRepetitionPlayback(
        ayahs: List<AyahData>,
        startAyahIndex: Int = 0,
        perAyahRepeatCount: Int = 5,
        continuousSingleAyah: Boolean = false,
        loopWholeRange: Boolean = true
    ) {
        if (ayahs.isEmpty()) return
        val startItem = ayahs.getOrNull(startAyahIndex.coerceIn(0, ayahs.lastIndex)) ?: return
        _hifzPlaybackRange.value = HifzPlaybackRange(ayahs = ayahs, loopWholeRange = loopWholeRange)
        audioManager.setHifzRepeatConfig(
            repeatCount = perAyahRepeatCount,
            continuousSingleAyah = continuousSingleAyah
        )
        audioManager.selectReciter("husary")
        audioManager.playAyah(
            surahNumber = startItem.surahNumber,
            ayahNumber = startItem.ayahNumber,
            ayahText = startItem.textArabic,
            reciterId = "husary"
        )
    }

    fun updateHifzRepeatConfig(repeatCount: Int?, continuousSingleAyah: Boolean, loopWholeRange: Boolean) {
        _hifzPlaybackRange.value = _hifzPlaybackRange.value?.copy(loopWholeRange = loopWholeRange)
        audioManager.setHifzRepeatConfig(repeatCount = repeatCount, continuousSingleAyah = continuousSingleAyah)
    }

    fun setHifzPlaybackSpeed(speed: Float) {
        audioManager.setPlaybackSpeed(speed)
    }

    fun setFullMushafDailyPace(paceId: String) {
        _fullMushafDailyPace.value = paceId
        localStore.saveFullMushafDailyPace(paceId)
    }

    fun confirmHifzTarget(
        scope: MemorizationScope,
        titleArabic: String,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        juzNumber: Int,
        dailyPaceLabel: String,
        ayahCount: Int,
        isTasmiPassed: Boolean
    ) {
        val targetId = when (scope) {
            MemorizationScope.AYAH -> "ayah_${surahNumber}_${startAyah}_$endAyah"
            MemorizationScope.SURAH -> "surah_$surahNumber"
            MemorizationScope.JUZ -> "juz_$juzNumber"
            MemorizationScope.FULL_QURAN -> "full_quran_$dailyPaceLabel"
        }
        val record = HifzTargetRecord(
            id = targetId,
            scope = scope,
            titleArabic = titleArabic,
            surahNumber = surahNumber,
            startAyah = startAyah,
            endAyah = endAyah,
            juzNumber = juzNumber,
            dailyPaceLabel = dailyPaceLabel,
            ayahCount = ayahCount,
            isTasmiPassed = isTasmiPassed,
            isConfirmed = true,
            confirmedAtMillis = System.currentTimeMillis()
        )
        _hifzTargets.value = localStore.upsertHifzTarget(record)

        if (scope == MemorizationScope.SURAH) {
            val updatedLocal = localStore.markSurahMemorized(surahNumber, true)
            _localProgress.value = updatedLocal
            if (isCloudSyncEnabled && !readingProgress.value.memorizedSurahs.contains(surahNumber.toLong())) {
                viewModelScope.launch {
                    cloudInitJob?.join()
                    runCatching {
                        firestoreRepo.toggleMemorizedSurah(currentUserId, readingProgress.value, surahNumber)
                    }
                }
            }
        } else if (scope == MemorizationScope.JUZ) {
            _memorizedJuz.value = localStore.toggleMemorizedJuz(juzNumber, forceState = true)
        }
        _snackbarMessage.value = "تم تأكيد المطلوب حفظه وتثبيته: $titleArabic ✓"
    }

    fun recordHifzReview(id: String, scorePercent: Int) {
        _hifzTargets.value = localStore.recordHifzReview(id, scorePercent)
        _snackbarMessage.value = "تم تسجيل مراجعة الورد وتحديث نسبة الإتقان ✓"
    }

    fun deleteHifzTarget(id: String) {
        _hifzTargets.value = localStore.deleteHifzTarget(id)
    }

    fun toggleMemorizedJuz(juzNumber: Int) {
        _memorizedJuz.value = localStore.toggleMemorizedJuz(juzNumber)
    }

    // Audio Controls (Recitation Companion + Sheikh Mahmoud Khalil Al-Husary Offline Default)
    fun playAyah(ayah: AyahData) {
        _hifzPlaybackRange.value = null
        saveLastListenedPosition(ayah.surahNumber, ayah.ayahNumber)
        audioManager.playAyah(ayah.surahNumber, ayah.ayahNumber, ayah.textArabic, "husary")
    }

    fun playSurahFromStart(surahNumber: Int) {
        _hifzPlaybackRange.value = null
        viewModelScope.launch {
            val ayahs = quranContentRepo.getSurahAyahs(surahNumber)
            _currentSurahNumber.value = surahNumber
            _currentAyahs.value = ayahs
            audioManager.selectReciter("husary")
            ayahs.firstOrNull()?.let {
                saveLastListenedPosition(it.surahNumber, it.ayahNumber)
                audioManager.playAyah(it.surahNumber, it.ayahNumber, it.textArabic, "husary")
            }
        }
    }

    fun playAyahRangeLoop(surahNumber: Int, startAyah: Int, endAyah: Int) {
        viewModelScope.launch {
            val ayahs = quranContentRepo.getSurahAyahs(surahNumber)
            val from = minOf(startAyah, endAyah).coerceAtLeast(1)
            val to = maxOf(startAyah, endAyah).coerceAtLeast(from)
            val slice = ayahs.filter { it.ayahNumber in from..to }
            if (slice.isNotEmpty()) {
                startHifzRepetitionPlayback(slice, 0, perAyahRepeatCount = 1, continuousSingleAyah = false, loopWholeRange = true)
                _snackbarMessage.value = "تم تفعيل تكرار المقطع من آية $from إلى آية $to 🔁"
            }
        }
    }

    fun playThematicAudioPlaylist(playlist: com.example.core.ThematicAudioPlaylist) {
        viewModelScope.launch {
            val loaded = playlist.ayahRefs.mapNotNull { (s, a) ->
                quranContentRepo.getSurahAyahs(s).firstOrNull { it.ayahNumber == a }
            }
            if (loaded.isNotEmpty()) {
                startHifzRepetitionPlayback(loaded, 0, perAyahRepeatCount = 1, continuousSingleAyah = false, loopWholeRange = true)
                _snackbarMessage.value = "جارٍ تشغيل قائمة: ${playlist.titleArabic}"
            }
        }
    }

    fun saveLastListenedPosition(surahNumber: Int, ayahNumber: Int) {
        val name = QuranSeedData.allSurahs.firstOrNull { it.number == surahNumber }?.arabicName ?: "الفاتحة"
        _lastListened.value = extrasStore.saveLastListened(
            com.example.core.LastListenedState(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                surahName = name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun resumeLastListenedAudio() {
        val last = _lastListened.value
        openQuranAyahFromStudy(last.surahNumber, last.ayahNumber, autoPlay = true)
    }

    fun setMushafStyle(style: com.example.core.MushafDisplayStyle) {
        _mushafStyle.value = style
        extrasStore.saveMushafStyle(style)
        when (style) {
            com.example.core.MushafDisplayStyle.MADINAH -> updateSettings(mapOf("tajweedColorsEnabled" to false))
            com.example.core.MushafDisplayStyle.TAJWEED -> updateSettings(mapOf("tajweedColorsEnabled" to true))
            com.example.core.MushafDisplayStyle.LARGE_CLEAR -> updateSettings(
                mapOf("quranFontSizeSp" to maxOf(profile.value.quranFontSizeSp, 30L), "lineSpacingLevel" to 3L)
            )
        }
    }

    fun updateUserExtras(transform: (com.example.core.UserExtrasSettings) -> com.example.core.UserExtrasSettings) {
        val next = extrasStore.updateUserExtras(transform)
        _userExtras.value = next
        audioManager.setClarityBoost(next.clarityBoostEnabled)
        audioManager.setInterAyahPauseMs(next.interAyahPauseMs)
        audioManager.setShadowingGapEnabled(next.shadowingGapEnabled)
    }

    fun recordMistakeEntries(entries: List<com.example.core.HifzMistakeEntry>) {
        if (entries.isEmpty()) return
        _mistakesBank.value = extrasStore.upsertMistakes(entries)
    }

    fun toggleMistakeResolved(id: String) {
        _mistakesBank.value = extrasStore.toggleMistakeResolved(id)
    }

    fun deleteMistakeEntry(id: String) {
        _mistakesBank.value = extrasStore.deleteMistake(id)
    }

    fun updateParallelBookmark(slotId: String, ayah: AyahData) {
        val existing = _parallelBookmarks.value.firstOrNull { it.slotId == slotId } ?: return
        val name = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: "الفاتحة"
        val updated = existing.copy(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            pageNumber = ayah.pageNumber,
            surahName = name,
            updatedAtMillis = System.currentTimeMillis()
        )
        _parallelBookmarks.value = extrasStore.updateParallelBookmark(updated)
        _snackbarMessage.value = "تم تحديث موضع «${existing.labelArabic}» إلى سورة $name (${ayah.ayahNumber})"
    }

    fun updateSunnahLog(transform: (com.example.core.SunnahPrayerDayLog) -> com.example.core.SunnahPrayerDayLog) {
        val next = extrasStore.saveSunnahLog(transform(_sunnahLog.value))
        _sunnahLog.value = next
        _monthlyHeatmap.value = extrasStore.recordDailyActivity(1)
    }

    fun updateQadaBalance(transform: (com.example.core.QadaPrayerBalance) -> com.example.core.QadaPrayerBalance) {
        _qadaBalance.value = extrasStore.saveQadaBalance(transform(_qadaBalance.value))
    }

    fun updateHomeShortcuts(list: List<com.example.core.HomeShortcutId>) {
        _homeShortcuts.value = extrasStore.saveHomeShortcuts(list)
        _snackbarMessage.value = "تم تحديث اختصارات الشاشة الرئيسية ✓"
    }

    fun skipToNextAyah() {
        val cur = audioManager.state.value
        viewModelScope.launch {
            val next = quranContentRepo.getNextAyahAcrossQuran(cur.surahNumber, cur.ayahNumber)
            if (next != null) {
                if (next.surahNumber != _currentSurahNumber.value) {
                    _currentSurahNumber.value = next.surahNumber
                    _currentAyahs.value = quranContentRepo.getSurahAyahs(next.surahNumber)
                }
                playAyah(next)
            }
        }
    }

    fun skipToPreviousAyah() {
        val cur = audioManager.state.value
        viewModelScope.launch {
            val prev = quranContentRepo.getPreviousAyahAcrossQuran(cur.surahNumber, cur.ayahNumber)
            if (prev != null) {
                if (prev.surahNumber != _currentSurahNumber.value) {
                    _currentSurahNumber.value = prev.surahNumber
                    _currentAyahs.value = quranContentRepo.getSurahAyahs(prev.surahNumber)
                }
                playAyah(prev)
            }
        }
    }

    fun togglePlayPause() = audioManager.togglePlayPause()
    fun stopAudio() {
        _hifzPlaybackRange.value = null
        audioManager.stop()
    }
    fun clearAudioError() = audioManager.clearError()
    fun retryAudio() = audioManager.retryLastAyah()
    fun seekAudioTo(ms: Long) = audioManager.seekTo(ms)
    fun seekAudioRelative(deltaMs: Long) = audioManager.seekRelative(deltaMs)
    fun cycleAudioSpeed() = audioManager.cycleSpeed()
    fun setAudioSpeed(speed: Float) = audioManager.setPlaybackSpeed(speed)
    fun toggleAudioRepeat() = audioManager.toggleRepeatAyah()
    fun cycleHifzRepeatTarget() = audioManager.cycleHifzRepeatTarget()
    fun selectReciter(reciterId: String) = audioManager.selectReciter(reciterId)
    fun setSleepTimerMinutes(minutes: Int) = audioManager.setSleepTimerMinutes(minutes)
    fun setSleepAfterCurrentSurah(enabled: Boolean) = audioManager.setSleepAfterCurrentSurah(enabled)

    // Voice Comparison Controls
    fun startVoiceComparisonRecording() {
        if (audioManager.state.value.isPlaying || audioManager.state.value.isPreparing) {
            audioManager.stop()
        }
        syncPlayer.stopAll()
        _isSyncPlaying.value = false
        _voiceComparisonState.value = VoiceComparisonUiState.Idle
        voiceRecorder.startRecording(viewModelScope)
    }

    fun stopVoiceComparisonRecording(
        autoAnalyzeAyah: AyahData? = null,
        reciterId: String = "husary"
    ) {
        viewModelScope.launch {
            voiceRecorder.stopRecording()
            if (autoAnalyzeAyah != null) {
                evaluateRecitationLocally(autoAnalyzeAyah, reciterId)
            }
        }
    }

    fun playComparisonSynchronized(
        surahNumber: Int,
        ayahNumber: Int,
        reciterId: String,
        playUser: Boolean,
        playSheikh: Boolean
    ) {
        if (audioManager.state.value.isPlaying || audioManager.state.value.isPreparing) {
            audioManager.stop()
        }
        val wavFile = voiceRecorder.lastWavFile.value
        if (playUser && (wavFile == null || !wavFile.exists())) {
            _snackbarMessage.value = "سجّل تلاوتك أولًا للمقارنة"
            return
        }
        val reciter = QuranSeedData.reciters.firstOrNull { it.id == reciterId } ?: QuranSeedData.reciters.first()
        _isSyncPlaying.value = true
        viewModelScope.launch {
            val sheikhFile = if (playSheikh) {
                when (val res = audioArchiveManager.resolveOrFetchAudioFile(reciter, surahNumber, ayahNumber)) {
                    is AudioFetchResult.Success -> res.file
                    is AudioFetchResult.Failure -> null
                }
            } else null

            syncPlayer.playBothSynchronized(
                userWavFile = wavFile ?: File(applicationContext.cacheDir, "empty"),
                sheikhLocalFile = sheikhFile,
                playUser = playUser,
                playSheikh = playSheikh,
                onError = { msg -> _snackbarMessage.value = msg },
                onFinished = { _isSyncPlaying.value = false }
            )
        }
    }

    fun stopComparisonPlayback() {
        syncPlayer.stopAll()
        _isSyncPlaying.value = false
    }

    fun evaluateRecitationLocally(ayah: AyahData, reciterId: String) {
        val wavBytes = voiceRecorder.getLastWavBytes()
        if (wavBytes == null || wavBytes.size <= 44) {
            _voiceComparisonState.value = VoiceComparisonUiState.Error("سجّل صوتك أثناء قراءة الآية أولًا.")
            return
        }
        val reciterName = QuranSeedData.reciters.firstOrNull { it.id == reciterId }?.arabicName ?: "الشيخ محمود خليل الحصري"
        _voiceComparisonState.value = VoiceComparisonUiState.Analyzing
        viewModelScope.launch {
            val analysis = withContext(Dispatchers.IO) {
                val sheikhFile = runCatching {
                    audioArchiveManager.resolveOfflineAudioFile(reciterId, ayah.surahNumber, ayah.ayahNumber)
                }.getOrNull()
                val timings = precomputedWordTimings["${ayah.surahNumber}:${ayah.ayahNumber}"]
                OfflineRecitationComparator.compareOffline(
                    wavBytes = wavBytes,
                    ayah = ayah,
                    sheikhName = reciterName,
                    sheikhAudioFile = sheikhFile,
                    precomputedTimings = timings
                )
            }
            _voiceComparisonState.value = VoiceComparisonUiState.Success(analysis)
            // Automatically record detected Tajweed & Hifz mistakes into the Personal Mistakes Bank (#1)
            val sName = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: "الفاتحة"
            val autoMistakes = analysis.wordEvaluations.mapNotNull { we ->
                if (we.status == RecitationWordStatus.PASS) null
                else {
                    val cat = when {
                        we.status == RecitationWordStatus.HIFZ_ISSUE -> "hifz"
                        we.noteArabic.contains("مد") -> "mad"
                        we.noteArabic.contains("غن") -> "ghunnah"
                        we.noteArabic.contains("قلقل") -> "qalqalah"
                        else -> "tajweed"
                    }
                    com.example.core.HifzMistakeEntry(
                        id = "mk_${ayah.surahNumber}_${ayah.ayahNumber}_${we.wordIndex}",
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        surahName = sName,
                        wordText = we.wordText,
                        categoryId = cat,
                        noteArabic = we.noteArabic.ifBlank { "راجع نطق الكلمة ومقارنتها بالتلاوة المرجعية" }
                    )
                }
            }
            if (autoMistakes.isNotEmpty()) {
                recordMistakeEntries(autoMistakes)
            }
            _monthlyHeatmap.value = extrasStore.recordDailyActivity(1)
        }
    }

    // Location & Astronomy Updates
    fun updateLocation(
        lat: Double,
        lng: Double,
        label: String = "موقعك الحالي",
        timeZoneId: String? = null,
        accuracyMeters: Float? = null
    ) {
        val safeLat = lat.coerceIn(-89.9, 89.9)
        val safeLng = lng.coerceIn(-180.0, 180.0)
        _userLatitude.value = safeLat
        _userLongitude.value = safeLng
        _locationTimeZoneId.value = timeZoneId
        _locationLabel.value = label
        _gpsAccuracyMeters.value = accuracyMeters
        localStore.saveLocation(safeLat, safeLng, label, timeZoneId)
        _prayerTimes.value = computeCurrentPrayerTimes()
        _qiblaBearing.value = AstronomicalCalculator.calculateQiblaBearing(safeLat, safeLng)
        _distanceToKaabaKm.value = AstronomicalCalculator.calculateDistanceToKaabaKm(safeLat, safeLng)
        viewModelScope.launch {
            runCatching {
                roomRepo.savePrayerSettings(
                    PrayerTimeSettingsEntity(
                        latitude = safeLat,
                        longitude = safeLng,
                        locationLabel = label,
                        timeZoneId = timeZoneId,
                        hasExplicitSelection = true,
                        calculationMethodId = _calculationMethodId.value,
                        asrMadhhabId = _asrMadhhabId.value,
                        gpsAccuracyMeters = accuracyMeters,
                        autoGpsEnabled = label.contains("GPS")
                    )
                )
            }
        }
        PrayerTimesWidgetProvider.updateAllWidgets(applicationContext)
    }

    fun selectGlobalCity(city: GlobalCityPreset) {
        updateLocation(
            lat = city.latitude,
            lng = city.longitude,
            label = city.displayLabel,
            timeZoneId = city.timeZoneId,
            accuracyMeters = null
        )
        showMessage("تم ضبط المواقيت والقبلة لمدينة ${city.nameArabic}")
    }

    fun updatePrayerCalculationSettings(methodId: String, asrMadhhabId: String) {
        _calculationMethodId.value = methodId
        _asrMadhhabId.value = asrMadhhabId
        localStore.savePrayerCalculationSettings(methodId, asrMadhhabId)
        _prayerTimes.value = computeCurrentPrayerTimes()
        viewModelScope.launch {
            runCatching {
                roomRepo.savePrayerSettings(
                    PrayerTimeSettingsEntity(
                        latitude = _userLatitude.value,
                        longitude = _userLongitude.value,
                        locationLabel = _locationLabel.value,
                        timeZoneId = _locationTimeZoneId.value,
                        hasExplicitSelection = true,
                        calculationMethodId = methodId,
                        asrMadhhabId = asrMadhhabId,
                        gpsAccuracyMeters = _gpsAccuracyMeters.value,
                        autoGpsEnabled = _locationLabel.value.contains("GPS")
                    )
                )
            }
        }
        PrayerTimesWidgetProvider.updateAllWidgets(applicationContext)
    }

    fun fetchLiveGpsLocation(notifyUser: Boolean = true) {
        if (_isFetchingGps.value) return
        viewModelScope.launch {
            _isFetchingGps.value = true
            try {
                when (val result = GlobalLocationHelper.resolveCurrentGpsLocation(applicationContext)) {
                    is GpsFixResult.Success -> {
                        updateLocation(
                            lat = result.latitude,
                            lng = result.longitude,
                            label = result.label,
                            timeZoneId = null, // Always track live device local timezone for physical GPS
                            accuracyMeters = result.accuracyMeters
                        )
                        if (notifyUser) {
                            val accSuffix = result.accuracyMeters?.let { " (دقة ±${it.toInt()} م)" }.orEmpty()
                            showMessage("تم تحديث المواقيت والقبلة عبر GPS (${result.label})$accSuffix")
                        }
                    }
                    is GpsFixResult.Unavailable -> {
                        if (notifyUser) {
                            showMessage(result.reasonArabic)
                        }
                    }
                }
            } finally {
                _isFetchingGps.value = false
            }
        }
    }

    fun toggleNotificationType(id: String, enabled: Boolean) {
        _notificationToggles.value = _notificationToggles.value.toMutableMap().apply { put(id, enabled) }
    }

    fun toggleQuietHours(enabled: Boolean) {
        _quietHoursEnabled.value = enabled
    }

    // Share Ayah as Beautiful Islamic Card Bitmap
    fun shareAyahAsImage(context: Context, surahName: String, ayah: AyahData) {
        viewModelScope.launch {
            try {
                val outFile = withContext(Dispatchers.IO) {
                    val width = 1080
                    val height = 1350
                    val bitmap = createBitmap(width, height)
                    try {
                        val canvas = Canvas(bitmap)

                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, 0f, width.toFloat(), height.toFloat(),
                                intArrayOf(0xFF0A4735.toInt(), 0xFF0E5944.toInt(), 0xFF167B5E.toInt()),
                                null,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 6f
                            color = 0xFFC89B3C.toInt()
                        }
                        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 40f, 40f, borderPaint)

                        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFFFAF6EE.toInt()
                        }
                        canvas.drawRoundRect(RectF(72f, 160f, width - 72f, height - 200f), 32f, 32f, cardPaint)

                        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
                        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFFF9EED2.toInt()
                            textSize = 42f
                            typeface = amiri
                            textAlign = Paint.Align.CENTER
                        }
                        canvas.drawText("سُورَةُ $surahName  •  آية ${ayah.ayahNumber}", width / 2f, 120f, headerPaint)

                        val ayahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFF1A1D1B.toInt()
                            textSize = 54f
                            typeface = amiri
                        }
                        val layout = StaticLayout.Builder
                            .obtain(ayah.textArabic, 0, ayah.textArabic.length, ayahPaint, width - 240)
                            .setAlignment(Layout.Alignment.ALIGN_CENTER)
                            .setTextDirection(TextDirectionHeuristics.RTL)
                            .setLineSpacing(14f, 1.25f)
                            .build()
                        canvas.withSave {
                            val textTop = (height / 2f) - (layout.height / 2f) - 40f
                            translate(120f, textTop.coerceAtLeast(220f))
                            layout.draw(this)
                        }

                        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFFC89B3C.toInt()
                            textSize = 36f
                            typeface = amiri
                            textAlign = Paint.Align.CENTER
                        }
                        canvas.drawText("تطبيق رتّل للقرآن الكريم", width / 2f, height - 105f, footerPaint)

                        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                        val target = File(dir, "rattel_ayah_${ayah.surahNumber}_${ayah.ayahNumber}.png")
                        FileOutputStream(target).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                        }
                        target
                    } finally {
                        bitmap.recycle()
                    }
                }

                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "${ayah.textArabic}\n[سورة $surahName: ${ayah.ayahNumber}]")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(sendIntent, "مشاركة الآية كصورة").apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val started = runCatching { context.startActivity(chooser) }.isSuccess
                if (!started) {
                    _snackbarMessage.value = "لا يوجد تطبيق متاح لمشاركة الصورة حاليًا"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = "تعذّر إنشاء بطاقة الصورة: ${e.localizedMessage}"
            }
        }
    }


    private fun unwrapFirestoreOrThrow(error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Firestore stream warning", fsError ?: error)
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
        syncPlayer.stopAll()
        voiceRecorder.releaseImmediately()
    }

    private companion object {
        const val TAG = "RattelViewModel"
    }
}
