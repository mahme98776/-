package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import com.example.core.QuranGrammarAnalyzer
import com.example.core.WordGrammarAnalysis
import java.util.Locale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRepeatMode
import com.example.core.TajweedAnalyzer
import com.example.core.TajweedRulesRegistry
import com.example.data.local.MushafPageData
import com.example.data.local.QuranSeedData
import com.example.data.local.room.StructuredAyahIrabRecord
import com.example.data.local.room.StructuredTafsirRecord
import com.example.data.model.AyahBookmark
import com.example.data.model.AyahData
import com.example.data.model.ReadingProgress
import com.example.data.model.SurahMeta
import com.example.data.model.TafsirDisplayMode
import com.example.data.model.UserSettingsProfile
import com.example.ui.components.BackgroundColorControlBar
import com.example.ui.components.DualTafsirViewContent
import com.example.ui.components.FontColorSpectrumBar
import com.example.ui.components.OrnamentalSurahHeaderBanner
import com.example.ui.components.SegmentedTafsirModeBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AyahHighlightNight
import com.example.ui.theme.AyahHighlightSunny
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MushafPaperNight
import com.example.ui.theme.MushafPaperSunny
import com.example.ui.theme.NightInk
import com.example.ui.theme.OliveGoldBorder
import com.example.ui.theme.SunnyInk
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.quranFontFamilyFor
import com.example.ui.theme.quranLineHeightFor
import com.example.ui.theme.resolveReadableFontColor
import com.example.ui.theme.tajweedPaletteFor
import com.example.ui.viewmodel.ReaderScrollRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private sealed interface ReaderFeedItem {
    val key: String
    val surahNumber: Int
    val pageNumber: Int

    data class SurahBanner(
        val surah: SurahMeta
    ) : ReaderFeedItem {
        override val key: String = "surah_header_${surah.number}"
        override val surahNumber: Int = surah.number
        override val pageNumber: Int = surah.startPage
    }

    data class AyahCard(
        val ayah: AyahData,
        val surah: SurahMeta
    ) : ReaderFeedItem {
        override val key: String = "ayah_${ayah.surahNumber}_${ayah.ayahNumber}"
        override val surahNumber: Int = ayah.surahNumber
        override val pageNumber: Int = ayah.pageNumber
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    ayahs: List<AyahData>,
    allMushafPages: List<MushafPageData> = emptyList(),
    scrollRequest: ReaderScrollRequest? = null,
    isLoading: Boolean,
    isMushafMode: Boolean,
    profile: UserSettingsProfile,
    progress: ReadingProgress,
    audioState: AudioPlaybackState,
    searchResults: List<AyahData>,
    onToggleMushafMode: (Boolean) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectAyah: (Int, Int) -> Unit = { s, _ -> onSelectSurah(s) },
    onOpenPage: (Int) -> Unit,
    onConsumeScrollRequest: () -> Unit = {},
    onVisiblePageChanged: (Int) -> Unit = {},
    onMarkPageRead: (surah: Int, ayah: Int, page: Int) -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onPlayAyah: (AyahData) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAudio: () -> Unit = {},
    onClearAudioError: () -> Unit = {},
    onRetryAudio: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onSetSpeed: (Float) -> Unit = { onCycleSpeed() },
    onToggleRepeat: () -> Unit,
    onCycleHifzRepeat: () -> Unit = {},
    onSelectReciter: (String) -> Unit = {},
    onBookmarkAyah: (AyahData, folder: String) -> Unit,
    onSearchQuran: (String) -> Unit,
    onShareAyahImage: (surahName: String, AyahData) -> Unit,
    onNotify: (String) -> Unit,
    onBackHome: () -> Unit = {},
    blueLightFilterEnabled: Boolean = false,
    keepScreenOnEnabled: Boolean = true,
    autoScrollEnabled: Boolean = false,
    autoScrollSpeed: Int = 1,
    onToggleBlueLightFilter: (Boolean) -> Unit = {},
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onToggleAutoScroll: (Boolean) -> Unit = {},
    onCycleAutoScrollSpeed: () -> Unit = {},
    tafsirMode: TafsirDisplayMode = TafsirDisplayMode.MUKHTASAR,
    onSelectTafsirMode: (TafsirDisplayMode) -> Unit = {},
    studyAyahTafsirs: List<StructuredTafsirRecord> = emptyList(),
    studyAyahIrab: StructuredAyahIrabRecord? = null,
    onOpenAyahStudy: (AyahData) -> Unit = {},
    bookmarks: List<AyahBookmark> = emptyList(),
    onDeleteBookmark: (String) -> Unit = {},
    mushafStyle: com.example.core.MushafDisplayStyle = com.example.core.MushafDisplayStyle.MADINAH,
    onSelectMushafStyle: (com.example.core.MushafDisplayStyle) -> Unit = {},
    userExtras: com.example.core.UserExtrasSettings = com.example.core.UserExtrasSettings(),
    onUpdateUserExtras: ((com.example.core.UserExtrasSettings) -> com.example.core.UserExtrasSettings) -> Unit = {},
    parallelBookmarks: List<com.example.core.ParallelBookmarkSlot> = com.example.core.ParallelBookmarkSlot.defaults(),
    onUpdateParallelBookmark: (String, AyahData) -> Unit = { _, _ -> },
    onPlayAyahRangeLoop: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepAfterCurrentSurah: (Boolean) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val mushafListState = rememberLazyListState()
    val ayahListState = rememberLazyListState()
    val surahMetaByNumber = remember { QuranSeedData.allSurahs.associateBy { it.number } }
    val surahMeta = remember(surahNumber) {
        surahMetaByNumber[surahNumber] ?: QuranSeedData.allSurahs.first()
    }
    val isContinuousAyahCatalog = allMushafPages.isNotEmpty()
    val readerFeedItems = remember(allMushafPages, ayahs, surahMeta) {
        if (allMushafPages.isNotEmpty()) {
            val list = ArrayList<ReaderFeedItem>(6400)
            var lastSurahSeen = -1
            for (page in allMushafPages) {
                for (ayah in page.ayahs) {
                    val sMeta = surahMetaByNumber[ayah.surahNumber] ?: surahMeta
                    if (ayah.surahNumber != lastSurahSeen) {
                        lastSurahSeen = ayah.surahNumber
                        list.add(ReaderFeedItem.SurahBanner(sMeta))
                    }
                    list.add(ReaderFeedItem.AyahCard(ayah = ayah, surah = sMeta))
                }
            }
            list
        } else {
            buildList {
                add(ReaderFeedItem.SurahBanner(surahMeta))
                ayahs.forEach { ayah ->
                    add(ReaderFeedItem.AyahCard(ayah = ayah, surah = surahMeta))
                }
            }
        }
    }
    val mushafPages = remember(allMushafPages, ayahs, surahNumber) {
        if (allMushafPages.isNotEmpty()) {
            allMushafPages
        } else {
            ayahs.groupBy { it.pageNumber }
                .entries
                .sortedBy { it.key }
                .map { (pNum, pAyahs) ->
                    MushafPageData(
                        pageNumber = pNum,
                        juzNumber = pAyahs.firstOrNull()?.juzNumber ?: QuranSeedData.getJuzByPage(pNum),
                        primarySurahNumber = pAyahs.firstOrNull()?.surahNumber ?: surahNumber,
                        ayahs = pAyahs
                    )
                }
        }
    }

    val isNightTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val quranFont = remember(profile.fontFamilyId) { quranFontFamilyFor(profile.fontFamilyId) }
    val lineHeightSp = remember(profile.fontFamilyId, profile.quranFontSizeSp, profile.lineSpacingLevel) {
        quranLineHeightFor(profile.fontFamilyId, profile.quranFontSizeSp, profile.lineSpacingLevel)
    }
    val activeReciter = remember(audioState.reciterId) {
        QuranSeedData.reciters.firstOrNull { it.id == audioState.reciterId } ?: QuranSeedData.reciters.first()
    }

    val mushafPageByNumber = remember(mushafPages) { mushafPages.associateBy { it.pageNumber } }
    var isFullscreenRead by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showReaderControlsSheet by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showExpandedAudio by remember { mutableStateOf(false) }
    var showWaqfGuide by remember { mutableStateOf(false) }
    var showTajweedStandardsGuide by remember { mutableStateOf(false) }
    var selectedWordAnalysis by remember { mutableStateOf<WordGrammarAnalysis?>(null) }
    var selectedTafsirAyah by remember { mutableStateOf<AyahData?>(null) }
    var selectedTajweedIrabAyah by remember { mutableStateOf<AyahData?>(null) }
    var bookmarkDialogAyah by remember { mutableStateOf<AyahData?>(null) }
    var selectedMushafAyah by remember { mutableStateOf<AyahData?>(null) }
    var showParallelAndStudySheet by remember { mutableStateOf(false) }
    var showDrivingAudioSheet by remember { mutableStateOf(false) }
    var sessionSeconds by remember { mutableIntStateOf(0) }
    val isMushafDragged by mushafListState.interactionSource.collectIsDraggedAsState()
    val isAyahDragged by ayahListState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000L)
            sessionSeconds++
        }
    }

    LaunchedEffect(autoScrollEnabled, autoScrollSpeed, isMushafMode, isMushafDragged, isAyahDragged) {
        if (autoScrollEnabled && !isMushafDragged && !isAyahDragged) {
            val targetState = if (isMushafMode) mushafListState else ayahListState
            while (isActive) {
                targetState.scrollBy(autoScrollSpeed * 1.4f)
                delay(40L)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useMirrorSplit = false
        val pageRows = remember(mushafPages) {
            mushafPages.map { listOf(it) }
        }

        val currentPage by remember(isMushafMode, pageRows, readerFeedItems, surahMeta.startPage) {
            derivedStateOf {
                if (isMushafMode && pageRows.isNotEmpty()) {
                    val idx = mushafListState.firstVisibleItemIndex.coerceIn(0, pageRows.lastIndex)
                    pageRows[idx].firstOrNull()?.pageNumber ?: surahMeta.startPage
                } else if (!isMushafMode && readerFeedItems.isNotEmpty()) {
                    val idx = ayahListState.firstVisibleItemIndex.coerceIn(0, readerFeedItems.lastIndex)
                    readerFeedItems[idx].pageNumber
                } else {
                    surahMeta.startPage
                }
            }
        }

        val visiblePageData by remember(mushafPageByNumber, currentPage) {
            derivedStateOf { mushafPageByNumber[currentPage] }
        }
        val visibleSurahNumber by remember(isMushafMode, visiblePageData, readerFeedItems, surahNumber) {
            derivedStateOf {
                if (isMushafMode) {
                    visiblePageData?.primarySurahNumber ?: surahNumber
                } else if (readerFeedItems.isNotEmpty()) {
                    val idx = ayahListState.firstVisibleItemIndex.coerceIn(0, readerFeedItems.lastIndex)
                    readerFeedItems[idx].surahNumber
                } else {
                    surahNumber
                }
            }
        }
        val visibleSurahMeta = remember(visibleSurahNumber, surahMetaByNumber, surahMeta) {
            surahMetaByNumber[visibleSurahNumber] ?: surahMeta
        }
        val visibleJuz = remember(visiblePageData, currentPage) {
            visiblePageData?.juzNumber ?: QuranSeedData.getJuzByPage(currentPage)
        }

        var lastReportedPage by remember { mutableIntStateOf(-1) }
        var didInitialAlign by remember { mutableStateOf(false) }
        LaunchedEffect(currentPage, isMushafMode, allMushafPages.size, didInitialAlign, scrollRequest) {
            if (allMushafPages.isNotEmpty() && didInitialAlign && scrollRequest == null) {
                lastReportedPage = currentPage
                onVisiblePageChanged(currentPage)
            }
        }

        LaunchedEffect(scrollRequest?.token, isMushafMode, pageRows.size, readerFeedItems.size, isLoading) {
            val req = scrollRequest ?: return@LaunchedEffect
            if (isMushafMode) {
                if (pageRows.isEmpty()) return@LaunchedEffect
                val targetRowIndex = pageRows.indexOfFirst { row -> row.any { it.pageNumber == req.pageNumber } }
                if (targetRowIndex >= 0) {
                    mushafListState.scrollToItem(targetRowIndex)
                }
                onConsumeScrollRequest()
            } else {
                if (readerFeedItems.isEmpty()) return@LaunchedEffect
                if (!isContinuousAyahCatalog && (isLoading || ayahs.isEmpty() || ayahs.first().surahNumber != req.surahNumber)) {
                    return@LaunchedEffect
                }
                val targetIndex = if (req.ayahNumber <= 1) {
                    readerFeedItems.indexOfFirst {
                        it is ReaderFeedItem.SurahBanner && it.surahNumber == req.surahNumber
                    }.takeIf { it >= 0 }
                } else {
                    readerFeedItems.indexOfFirst {
                        it is ReaderFeedItem.AyahCard &&
                            it.ayah.surahNumber == req.surahNumber &&
                            it.ayah.ayahNumber == req.ayahNumber
                    }.takeIf { it >= 0 }
                } ?: readerFeedItems.indexOfFirst {
                    it.surahNumber == req.surahNumber && it.pageNumber >= req.pageNumber
                }.takeIf { it >= 0 } ?: 0
                ayahListState.scrollToItem(targetIndex)
                onConsumeScrollRequest()
            }
        }

        // Sync initial or explicit external surahNumber changes without overriding user scroll on multi-Surah pages
        var lastHandledSurahProp by remember { mutableIntStateOf(surahNumber) }
        LaunchedEffect(surahNumber, isMushafMode, pageRows.size, readerFeedItems.size) {
            val shouldAlignInitial = !didInitialAlign && surahNumber > 1
            val explicitExternalChange = surahNumber != lastHandledSurahProp && currentPage != lastReportedPage
            lastHandledSurahProp = surahNumber
            if ((shouldAlignInitial || explicitExternalChange) && scrollRequest == null && visibleSurahNumber != surahNumber) {
                val targetPage = surahMetaByNumber[surahNumber]?.startPage ?: 1
                if (isMushafMode && pageRows.isNotEmpty()) {
                    val rowIdx = pageRows.indexOfFirst { row -> row.any { it.pageNumber == targetPage } }
                    if (rowIdx >= 0) {
                        mushafListState.scrollToItem(rowIdx)
                        didInitialAlign = true
                    }
                } else if (!isMushafMode && readerFeedItems.isNotEmpty()) {
                    val feedIdx = readerFeedItems.indexOfFirst {
                        it is ReaderFeedItem.SurahBanner && it.surahNumber == surahNumber
                    }.takeIf { it >= 0 } ?: readerFeedItems.indexOfFirst { it.surahNumber == surahNumber }
                    if (feedIdx >= 0) {
                        ayahListState.scrollToItem(feedIdx)
                        didInitialAlign = true
                    }
                }
            } else if (!didInitialAlign && (pageRows.isNotEmpty() || readerFeedItems.isNotEmpty())) {
                didInitialAlign = true
            }
        }

        // Keep reading position aligned when toggling between Mushaf and Ayah+Tafsir modes
        var previousModeIsMushaf by remember { mutableStateOf(isMushafMode) }
        var lastSyncedFeedPage by remember { mutableIntStateOf(surahMeta.startPage) }
        var lastSyncedMushafPage by remember { mutableIntStateOf(surahMeta.startPage) }
        LaunchedEffect(isMushafMode, currentPage) {
            if (isMushafMode) {
                if (previousModeIsMushaf == isMushafMode) {
                    lastSyncedMushafPage = currentPage
                }
            } else {
                if (previousModeIsMushaf == isMushafMode) {
                    lastSyncedFeedPage = currentPage
                }
            }
        }
        LaunchedEffect(isMushafMode, pageRows.size, readerFeedItems.size) {
            if (previousModeIsMushaf != isMushafMode) {
                val cameFromMushaf = previousModeIsMushaf
                previousModeIsMushaf = isMushafMode
                if (scrollRequest == null) {
                    if (!isMushafMode && cameFromMushaf && readerFeedItems.isNotEmpty()) {
                        val targetPage = lastSyncedMushafPage
                        val targetSurah = mushafPages.firstOrNull { it.pageNumber == targetPage }?.primarySurahNumber ?: surahNumber
                        val targetIdx = readerFeedItems.indexOfFirst {
                            it.surahNumber == targetSurah && it.pageNumber >= targetPage
                        }.takeIf { it >= 0 }
                            ?: readerFeedItems.indexOfFirst { it.pageNumber >= targetPage }.takeIf { it >= 0 }
                            ?: readerFeedItems.indexOfFirst { it.surahNumber == targetSurah }
                        if (targetIdx >= 0) {
                            ayahListState.scrollToItem(targetIdx)
                            lastSyncedFeedPage = targetPage
                        }
                    } else if (isMushafMode && !cameFromMushaf && pageRows.isNotEmpty()) {
                        val targetPage = lastSyncedFeedPage
                        val rowIdx = pageRows.indexOfFirst { row -> row.any { it.pageNumber == targetPage } }
                        if (rowIdx >= 0) {
                            mushafListState.scrollToItem(rowIdx)
                            lastSyncedMushafPage = targetPage
                        }
                    }
                }
            }
        }

        // Keep recited Ayah text automatically in view across pages & surahs while audio is playing
        LaunchedEffect(
            audioState.surahNumber,
            audioState.ayahNumber,
            audioState.isPlaying,
            isMushafMode,
            pageRows.size,
            readerFeedItems.size
        ) {
            if (!audioState.isPlaying) return@LaunchedEffect
            if (isMushafMode) {
                if (pageRows.isEmpty()) return@LaunchedEffect
                val targetRowIndex = pageRows.indexOfFirst { row ->
                    row.any { page ->
                        page.ayahs.any { it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber }
                    }
                }
                if (targetRowIndex >= 0) {
                    val visibleIndices = mushafListState.layoutInfo.visibleItemsInfo.map { it.index }
                    if (targetRowIndex !in visibleIndices) {
                        mushafListState.animateScrollToItem(targetRowIndex)
                    }
                }
            } else {
                if (readerFeedItems.isEmpty()) return@LaunchedEffect
                val itemIdx = readerFeedItems.indexOfFirst { item ->
                    item is ReaderFeedItem.AyahCard &&
                        item.ayah.surahNumber == audioState.surahNumber &&
                        item.ayah.ayahNumber == audioState.ayahNumber
                }
                if (itemIdx >= 0) {
                    val visibleIndices = ayahListState.layoutInfo.visibleItemsInfo.map { it.index }
                    if (itemIdx !in visibleIndices) {
                        ayahListState.animateScrollToItem(itemIdx)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Single Clean Top Bar for Senior Simplicity (رجوع · السورة والصفحة · ليلي/نهاري)
                AnimatedVisibility(visible = !isFullscreenRead) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onBackHome,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_back_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "رجوع",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showSurahPicker = true },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_surah_selector")
                                ) {
                                    Text(
                                        text = "سورة ${visibleSurahMeta.arabicName} • ص ${toArabicIndicDigits(currentPage)}",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val nextTheme = if (isNightTheme) "light" else "night"
                                        onUpdateSettings(
                                            mapOf(
                                                "themeId" to nextTheme,
                                                "customBgHex" to ""
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isNightTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isNightTheme) "نهاري" else "ليلي",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))
                        }
                    }
                }

                // Main Reading Viewport (occupies nearly the entire screen)
                val showLoadingSpinner = if (isMushafMode) mushafPages.isEmpty() && isLoading else readerFeedItems.isEmpty() && isLoading
                if (showLoadingSpinner) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("جاري تحميل المصحف الشريف كاملًا للقراءة دون إنترنت...")
                        }
                    }
                } else if (isMushafMode) {
                    LazyColumn(
                        state = mushafListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(
                            items = pageRows,
                            key = { row -> "page_row_${row.first().pageNumber}" }
                        ) { rowPages ->
                            if (rowPages.size == 2) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 980.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowPages.forEach { pageData ->
                                        MushafPageCard(
                                            pageData = pageData,
                                            surahMetaByNumber = surahMetaByNumber,
                                            audioState = audioState,
                                            tajweedEnabled = profile.tajweedColorsEnabled,
                                            isNightTheme = isNightTheme,
                                            customBgHex = profile.customBgHex,
                                            customTextHex = profile.customTextHex,
                                            quranFont = quranFont,
                                            fontSizeSp = profile.quranFontSizeSp,
                                            lineHeight = lineHeightSp,
                                            modifier = Modifier.weight(1f),
                                            onAyahTapped = { tapped ->
                                                onOpenAyahStudy(tapped)
                                                selectedMushafAyah = tapped
                                            },
                                            onPlayPage = {
                                                val isActiveOnPage = pageData.ayahs.any {
                                                    it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber
                                                } && (audioState.isPlaying || audioState.isPreparing || audioState.durationMs > 0L)
                                                if (isActiveOnPage) onTogglePlayPause()
                                                else pageData.ayahs.firstOrNull()?.let(onPlayAyah)
                                            },
                                            onMarkPageRead = {
                                                val lastAyah = pageData.ayahs.lastOrNull()
                                                onMarkPageRead(
                                                    lastAyah?.surahNumber ?: pageData.primarySurahNumber,
                                                    lastAyah?.ayahNumber ?: 1,
                                                    pageData.pageNumber
                                                )
                                                onNotify("تم تسجيل قراءة صفحة ${pageData.pageNumber} في وردك اليومي 🌿")
                                            }
                                        )
                                    }
                                }
                            } else {
                                val pageData = rowPages.first()
                                MushafPageCard(
                                    pageData = pageData,
                                    surahMetaByNumber = surahMetaByNumber,
                                    audioState = audioState,
                                    tajweedEnabled = profile.tajweedColorsEnabled,
                                    isNightTheme = isNightTheme,
                                    customBgHex = profile.customBgHex,
                                    customTextHex = profile.customTextHex,
                                    quranFont = quranFont,
                                    fontSizeSp = profile.quranFontSizeSp,
                                    lineHeight = lineHeightSp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 820.dp),
                                    onAyahTapped = { tapped ->
                                        onOpenAyahStudy(tapped)
                                        selectedMushafAyah = tapped
                                    },
                                    onPlayPage = {
                                        val isActiveOnPage = pageData.ayahs.any {
                                            it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber
                                        } && (audioState.isPlaying || audioState.isPreparing || audioState.durationMs > 0L)
                                        if (isActiveOnPage) onTogglePlayPause()
                                        else pageData.ayahs.firstOrNull()?.let(onPlayAyah)
                                    },
                                    onMarkPageRead = {
                                        val lastAyah = pageData.ayahs.lastOrNull()
                                        onMarkPageRead(
                                            lastAyah?.surahNumber ?: pageData.primarySurahNumber,
                                            lastAyah?.ayahNumber ?: 1,
                                            pageData.pageNumber
                                        )
                                        onNotify("تم تسجيل قراءة صفحة ${pageData.pageNumber} في وردك اليومي 🌿")
                                    }
                                )
                            }
                        }

                        item {
                            Spacer(
                                modifier = Modifier.height(
                                    if (audioState.isPlaying || audioState.positionMs > 0L || audioState.errorMessage != null) 72.dp
                                    else 16.dp
                                )
                            )
                        }
                    }
                } else {
                    // Continuous Cross-Surah Ayah-by-Ayah + Two-Tafsir Mode
                    LazyColumn(
                        state = ayahListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("ayah_tafsir_feed_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items(readerFeedItems, key = { it.key }) { feedItem ->
                            when (feedItem) {
                                is ReaderFeedItem.SurahBanner -> {
                                    val bannerSurah = feedItem.surah
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                            .testTag("feed_surah_banner_${bannerSurah.number}"),
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.background
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "سُورَةُ ${bannerSurah.arabicName}",
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 26.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "سورة ${toArabicIndicDigits(bannerSurah.number)} • ${if (bannerSurah.isMeccan) "مكية" else "مدنية"} • ${toArabicIndicDigits(bannerSurah.ayahCount)} آية • ص ${toArabicIndicDigits(bannerSurah.startPage)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (bannerSurah.number != 9 && bannerSurah.number != 1) {
                                                Text(
                                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                                    fontFamily = quranFont,
                                                    fontSize = 23.sp,
                                                    lineHeight = lineHeightSp,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        }
                                    }
                                }

                                is ReaderFeedItem.AyahCard -> {
                                    val ayah = feedItem.ayah
                                    val itemSurahMeta = feedItem.surah
                                    val isPlayingThisAyah = audioState.surahNumber == ayah.surahNumber &&
                                        audioState.ayahNumber == ayah.ayahNumber &&
                                        (audioState.isPlaying || audioState.isPreparing)
                                    val activeWordForCard = if (isPlayingThisAyah) audioState.currentWordIndex else -1

                                    val annotated = remember(
                                        ayah.surahNumber,
                                        ayah.ayahNumber,
                                        ayah.textArabic,
                                        profile.tajweedColorsEnabled,
                                        isNightTheme,
                                        isPlayingThisAyah,
                                        activeWordForCard
                                    ) {
                                        buildAyahAnnotatedString(
                                            text = ayah.textArabic,
                                            tajweedEnabled = profile.tajweedColorsEnabled,
                                            highlightedWordIndex = activeWordForCard,
                                            isNightTheme = isNightTheme,
                                            surahNumber = ayah.surahNumber,
                                            ayahNumber = ayah.ayahNumber
                                        )
                                    }

                                    val cardSurfaceColor = MaterialTheme.colorScheme.background
                                    val defaultCardInk = MaterialTheme.colorScheme.onBackground
                                    val ayahCardInkColor = remember(profile.customTextHex, cardSurfaceColor, defaultCardInk) {
                                        resolveReadableFontColor(
                                            candidate = parseHexColorOrNull(profile.customTextHex),
                                            surfaceBg = cardSurfaceColor,
                                            fallback = defaultCardInk
                                        )
                                    }

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(
                                            width = if (isPlayingThisAyah) 2.dp else 1.dp,
                                            color = if (isPlayingThisAyah) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        colors = CardDefaults.cardColors(containerColor = cardSurfaceColor)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = "${itemSurahMeta.arabicName} • آية ${toArabicIndicDigits(ayah.ayahNumber)}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                    )
                                                }
                                                if (ayah.textArabic.contains('\u06E9')) {
                                                    Surface(color = GoldContainer, shape = CircleShape) {
                                                        Text(
                                                            text = "۩ سجدة تلاوة",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = EmeraldPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "ص ${toArabicIndicDigits(ayah.pageNumber)} • جزء ${toArabicIndicDigits(ayah.juzNumber)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Text(
                                                text = annotated,
                                                fontFamily = quranFont,
                                                fontSize = profile.quranFontSizeSp.toInt().sp,
                                                lineHeight = lineHeightSp,
                                                color = ayahCardInkColor,
                                                textAlign = TextAlign.Start,
                                                style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            if (profile.tajweedColorsEnabled) {
                                                val ayahTajweedRules = remember(
                                                    ayah.textArabic,
                                                    ayah.surahNumber,
                                                    ayah.ayahNumber,
                                                    isNightTheme
                                                ) {
                                                    QuranGrammarAnalyzer.analyzeAyahTajweedRules(
                                                        ayahText = ayah.textArabic,
                                                        isNightTheme = isNightTheme,
                                                        surahNumber = ayah.surahNumber,
                                                        ayahNumber = ayah.ayahNumber
                                                    )
                                                }
                                                if (ayahTajweedRules.isNotEmpty()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("ayah_tajweed_rules_row_${ayah.ayahNumber}")
                                                    ) {
                                                        ayahTajweedRules.forEach { rule ->
                                                            val shortTitle = rule.titleArabic.substringBefore(" (").trim()
                                                            val badgeText = if (rule.harakatLabel.isNotBlank()) {
                                                                "$shortTitle • ${rule.harakatLabel}"
                                                            } else {
                                                                shortTitle
                                                            }
                                                            Surface(
                                                                color = rule.color.copy(alpha = 0.12f),
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .border(0.75.dp, rule.color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                                    .clickable {
                                                                        onOpenAyahStudy(ayah)
                                                                        selectedTajweedIrabAyah = ayah
                                                                    }
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(7.dp)
                                                                            .clip(CircleShape)
                                                                            .background(rule.color)
                                                                    )
                                                                    Text(
                                                                        text = badgeText,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = rule.color,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            DualTafsirViewContent(
                                                ayah = ayah,
                                                tafsirMode = tafsirMode,
                                                studyTafsirs = studyAyahTafsirs.takeIf {
                                                    it.firstOrNull()?.surahNumber == ayah.surahNumber &&
                                                        it.firstOrNull()?.ayahNumber == ayah.ayahNumber
                                                }.orEmpty()
                                            )

                                            val isCurrentAudioAyah = audioState.surahNumber == ayah.surahNumber &&
                                                audioState.ayahNumber == ayah.ayahNumber &&
                                                (audioState.isPlaying || audioState.isPreparing || audioState.durationMs > 0L)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                IconButton(onClick = {
                                                    if (isCurrentAudioAyah) onTogglePlayPause() else onPlayAyah(ayah)
                                                }) {
                                                    Icon(
                                                        if (isCurrentAudioAyah && audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = if (isCurrentAudioAyah && audioState.isPlaying) "إيقاف مؤقت" else "تلاوة الآية"
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    onOpenAyahStudy(ayah)
                                                    selectedTafsirAyah = ayah
                                                }) {
                                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "التفسير الكامل", tint = GoldAccent)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        onOpenAyahStudy(ayah)
                                                        selectedTajweedIrabAyah = ayah
                                                    },
                                                    modifier = Modifier.testTag("ayah_tajweed_irab_${ayah.ayahNumber}")
                                                ) {
                                                    Icon(Icons.Default.Spellcheck, contentDescription = "التجويد والإعراب", tint = MaterialTheme.colorScheme.secondary)
                                                }
                                                IconButton(onClick = { bookmarkDialogAyah = ayah }) {
                                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "إضافة علامة")
                                                }
                                                IconButton(onClick = {
                                                    clipboard.setText(AnnotatedString("${ayah.textArabic} [${itemSurahMeta.arabicName}: ${ayah.ayahNumber}]"))
                                                    onNotify("تم نسخ الآية")
                                                }) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الآية")
                                                }
                                                IconButton(onClick = { onShareAyahImage(itemSurahMeta.arabicName, ayah) }) {
                                                    Icon(Icons.Default.Share, contentDescription = "مشاركة الآية كصورة")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Surah/Page Navigation Footer at bottom of Ayah list
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "أنت في صفحة ${toArabicIndicDigits(currentPage)} من ٦٠٤ (${((currentPage / 604f) * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    LinearProgressIndicator(
                                        progress = { (currentPage / 604f).coerceIn(0.01f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                    if (isContinuousAyahCatalog) {
                                        OutlinedButton(
                                            onClick = { onSelectSurah(1) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("العودة إلى سورة الفاتحة (بداية المصحف)")
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { if (surahNumber > 1) onSelectSurah(surahNumber - 1) },
                                                enabled = surahNumber > 1,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                                Text("السورة السابقة")
                                            }
                                            OutlinedButton(
                                                onClick = { if (surahNumber < 114) onSelectSurah(surahNumber + 1) },
                                                enabled = surahNumber < 114,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Text("السورة التالية")
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(if (audioState.isPlaying || audioState.positionMs > 0) 72.dp else 16.dp))
                        }
                    }
                }

                // Senior Fixed Bottom Bar: Compact Audio Status (if active) + Prev/Next Page + (تشغيل · علامة · تكبير · تصغير)
                AnimatedVisibility(visible = !isFullscreenRead) {
                    val activeAyahForActions = remember(
                        isMushafMode,
                        visiblePageData,
                        ayahs,
                        readerFeedItems,
                        ayahListState.firstVisibleItemIndex
                    ) {
                        if (isMushafMode) {
                            visiblePageData?.ayahs?.firstOrNull() ?: ayahs.firstOrNull()
                        } else {
                            val firstCard = readerFeedItems
                                .drop(ayahListState.firstVisibleItemIndex.coerceIn(0, readerFeedItems.lastIndex.coerceAtLeast(0)))
                                .filterIsInstance<ReaderFeedItem.AyahCard>()
                                .firstOrNull()
                            firstCard?.ayah ?: ayahs.firstOrNull()
                        }
                    }
                    val showAudioStrip = audioState.isPlaying ||
                        audioState.isPreparing ||
                        audioState.errorMessage != null

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                            AnimatedVisibility(visible = showAudioStrip) {
                                val activeSurah = QuranSeedData.allSurahs
                                    .firstOrNull { it.number == audioState.surahNumber }?.arabicName ?: ""
                                if (audioState.errorMessage != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("audio_error_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = audioState.errorMessage ?: "تعذّر تشغيل الصوت",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(onClick = onRetryAudio) {
                                                Text("إعادة", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            }
                                            TextButton(onClick = onClearAudioError) {
                                                Text("إغلاق", fontSize = 16.sp)
                                            }
                                        }
                                    }
                                } else {
                                    val sleepSuffix = when {
                                        audioState.stopAfterCurrentSurah -> " • نهاية السورة"
                                        audioState.sleepTimerRemainingMs > 0L -> " • ⏱ ${((audioState.sleepTimerRemainingMs + 59_999L) / 60_000L)}د"
                                        else -> ""
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showExpandedAudio = true }
                                            .testTag("mini_audio_player")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (audioState.isPreparing) {
                                                    "جاري تشغيل سورة $activeSurah..."
                                                } else {
                                                    "▶ $activeSurah • آية ${toArabicIndicDigits(audioState.ayahNumber)} (${activeReciter.arabicName})$sleepSuffix"
                                                },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            FilterChip(
                                                selected = audioState.playbackSpeed < 0.95f,
                                                onClick = {
                                                    val nextSpeed = if (audioState.playbackSpeed < 0.95f) 1.0f else 0.85f
                                                    onSetSpeed(nextSpeed)
                                                },
                                                label = {
                                                    Text(
                                                        text = if (audioState.playbackSpeed < 0.95f) "بطيء" else "عادي",
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                },
                                                modifier = Modifier.testTag("mini_audio_speed_button")
                                            )
                                            OutlinedButton(
                                                onClick = onStopAudio,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("mini_audio_stop")
                                            ) {
                                                Icon(
                                                    Icons.Default.Stop,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إنهاء", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { if (currentPage > 1) onOpenPage(currentPage - 1) },
                                    enabled = currentPage > 1,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_prev_page_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("السابق", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .clickable { showPageJumpDialog = true }
                                        .testTag("quick_page_indicator_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "ص ${toArabicIndicDigits(currentPage)} / ٦٠٤",
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { if (currentPage < 604) onOpenPage(currentPage + 1) },
                                    enabled = currentPage < 604,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_next_page_button")
                                ) {
                                    Text("التالي", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val isPausedOnVisiblePage = !audioState.isPlaying &&
                                            audioState.durationMs > 0L &&
                                            (
                                                (visiblePageData?.ayahs?.any {
                                                    it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber
                                                } == true) ||
                                                    (visiblePageData == null && audioState.surahNumber == visibleSurahMeta.number)
                                                )
                                        if (audioState.isPlaying || isPausedOnVisiblePage) {
                                            onTogglePlayPause()
                                        } else {
                                            activeAyahForActions?.let { onPlayAyah(it) }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_bottom_play")
                                ) {
                                    Icon(
                                        imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (audioState.isPlaying) "إيقاف" else "تشغيل",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = { activeAyahForActions?.let { onBookmarkAyah(it, "وصلت هنا") } },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_bottom_bookmark")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "علامة",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val next = (profile.quranFontSizeSp + 2L).coerceAtMost(48L)
                                        onUpdateSettings(mapOf("quranFontSizeSp" to next))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_bottom_zoom_in")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "تكبير",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val next = (profile.quranFontSizeSp - 2L).coerceAtLeast(20L)
                                        onUpdateSettings(mapOf("quranFontSizeSp" to next))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_bottom_zoom_out")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "تصغير",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }

            // Fullscreen Focus Exit Pill
            if (isFullscreenRead) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 4.dp,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clickable { isFullscreenRead = false }
                        .testTag("exit_fullscreen_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.FullscreenExit,
                            contentDescription = "إظهار الأدوات",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "إظهار الأدوات",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Consolidated Reader Controls Bottom Sheet (keeps main Mushaf viewport uncluttered)
    if (showReaderControlsSheet) {
        ModalBottomSheet(onDismissRequest = { showReaderControlsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "أدوات وتخصيص القارئ",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Reading Mode
                Text("وضع القراءة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isMushafMode,
                        onClick = { onToggleMushafMode(true) },
                        label = { Text("وضع المصحف الكامل") },
                        modifier = Modifier.weight(1f).testTag("mode_mushaf_chip")
                    )
                    FilterChip(
                        selected = !isMushafMode,
                        onClick = { onToggleMushafMode(false) },
                        label = { Text("وضع الآيات والتفسير") },
                        modifier = Modifier.weight(1f).testTag("mode_ayah_chip")
                    )
                }

                // Strictly TWO Background Modes ONLY
                Text("نمط الخلفية (وضعان فقط)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isNightTheme,
                        onClick = {
                            onUpdateSettings(mapOf("themeId" to "light", "customBgHex" to ""))
                        },
                        label = { Text("النمط الشمسي") },
                        leadingIcon = { Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).testTag("reader_sunny_mode_chip")
                    )
                    FilterChip(
                        selected = isNightTheme,
                        onClick = {
                            onUpdateSettings(mapOf("themeId" to "night", "customBgHex" to ""))
                        },
                        label = { Text("النمط الليلي") },
                        leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).testTag("reader_night_mode_chip")
                    )
                }

                // Tajweed toggle + Theme-aware Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("تلوين أحكام التجويد", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(
                        checked = profile.tajweedColorsEnabled,
                        onCheckedChange = { onUpdateSettings(mapOf("tajweedColorsEnabled" to it)) },
                        modifier = Modifier.testTag("toggle_tajweed_chip")
                    )
                }
                AnimatedVisibility(visible = profile.tajweedColorsEnabled) {
                    TajweedColorLegendRow(
                        isNightTheme = isNightTheme,
                        onOpenStandardsGuide = {
                            showReaderControlsSheet = false
                            showTajweedStandardsGuide = true
                        }
                    )
                }

                HorizontalDivider()

                // Font Family Selection
                Text("خط المصحف الشريف", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "scheherazade" to "شهرزاد العثماني (موصى به)",
                        "amiri" to "أميري الواضح",
                        "amiri_quran" to "أميري قرآن"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = profile.fontFamilyId == id,
                            onClick = { onUpdateSettings(mapOf("fontFamilyId" to id)) },
                            label = { Text(label) }
                        )
                    }
                }

                // Font Size & Spacing
                Text(
                    text = "حجم خط الآيات: ${profile.quranFontSizeSp} sp",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = (profile.quranFontSizeSp - 2L).coerceAtLeast(16L)
                            onUpdateSettings(mapOf("quranFontSizeSp" to next))
                        },
                        modifier = Modifier.testTag("font_decrease_chip")
                    ) { Text("A-") }

                    Slider(
                        value = profile.quranFontSizeSp.toFloat().coerceIn(16f, 48f),
                        onValueChange = { onUpdateSettings(mapOf("quranFontSizeSp" to it.toLong())) },
                        valueRange = 16f..48f,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = {
                            val next = (profile.quranFontSizeSp + 2L).coerceAtMost(48L)
                            onUpdateSettings(mapOf("quranFontSizeSp" to next))
                        },
                        modifier = Modifier.testTag("font_increase_chip")
                    ) { Text("A+") }
                }

                Text("تباعد الأسطر في المصحف", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1L to "مضغوط", 2L to "متوسط", 3L to "واسع مريح").forEach { (lvl, lbl) ->
                        FilterChip(
                            selected = profile.lineSpacingLevel == lvl,
                            onClick = { onUpdateSettings(mapOf("lineSpacingLevel" to lvl)) },
                            label = { Text(lbl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Unified Background Color Bar
                BackgroundColorControlBar(
                    currentBgHex = profile.customBgHex,
                    onSelectBgHex = { hex -> onUpdateSettings(mapOf("customBgHex" to hex)) }
                )

                // Font Color Spectrum Bar
                FontColorSpectrumBar(
                    currentColorHex = profile.customTextHex,
                    onSelectColorHex = { hex -> onUpdateSettings(mapOf("customTextHex" to hex)) },
                    customBgHex = profile.customBgHex
                )

                // Tafsir Display Mode
                Text("عرض التفسير المعتمد", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TafsirDisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = tafsirMode == mode,
                            onClick = { onSelectTafsirMode(mode) },
                            label = { Text(mode.labelArabic) },
                            modifier = Modifier.testTag("tafsir_mode_${mode.id}")
                        )
                    }
                }

                HorizontalDivider()

                // Audio Tools
                Text("التلاوة الصوتية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val sameSurahPaused = !audioState.isPlaying &&
                                audioState.durationMs > 0L &&
                                audioState.surahNumber == surahNumber
                            if (audioState.isPlaying || sameSurahPaused) {
                                onTogglePlayPause()
                            } else {
                                ayahs.firstOrNull()?.let(onPlayAyah)
                            }
                            showReaderControlsSheet = false
                        },
                        label = { Text(if (audioState.isPlaying) "إيقاف مؤقت (${activeReciter.arabicName})" else "استماع (${activeReciter.arabicName})") },
                        leadingIcon = { Icon(if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = {
                            showReaderControlsSheet = false
                            showExpandedAudio = true
                        },
                        label = { Text("مشغل التلاوة والسرعة") },
                        leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) }
                    )
                }

                // Comfort & Navigation Utilities
                Text("أدوات الراحة والوصول السريع", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val target = ayahs.firstOrNull()
                            target?.let { onBookmarkAyah(it, "وصلت هنا") }
                            showReaderControlsSheet = false
                        },
                        label = { Text("وصلت هنا") },
                        leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                        modifier = Modifier.testTag("reached_here_chip")
                    )
                    FilterChip(
                        selected = autoScrollEnabled,
                        onClick = {
                            if (!autoScrollEnabled) onToggleAutoScroll(true) else onCycleAutoScrollSpeed()
                        },
                        label = { Text(if (autoScrollEnabled) "تمرير ${autoScrollSpeed}x" else "تمرير تلقائي") },
                        leadingIcon = { Icon(Icons.Default.SwipeVertical, contentDescription = null) }
                    )
                    if (autoScrollEnabled) {
                        AssistChip(
                            onClick = { onToggleAutoScroll(false) },
                            label = { Text("إيقاف التمرير") }
                        )
                    }
                    FilterChip(
                        selected = blueLightFilterEnabled,
                        onClick = { onToggleBlueLightFilter(!blueLightFilterEnabled) },
                        label = { Text("حماية العين") },
                        leadingIcon = { Icon(Icons.Default.RemoveRedEye, contentDescription = null) }
                    )
                    FilterChip(
                        selected = keepScreenOnEnabled,
                        onClick = { onToggleKeepScreenOn(!keepScreenOnEnabled) },
                        label = { Text("الشاشة مضاءة") },
                        leadingIcon = { Icon(Icons.Default.ScreenLockPortrait, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = {
                            showReaderControlsSheet = false
                            showWaqfGuide = true
                        },
                        label = { Text("علامات الوقف") }
                    )
                    AssistChip(
                        onClick = {
                            showReaderControlsSheet = false
                            showSurahPicker = true
                        },
                        label = { Text("فهرس السور والأجزاء") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        modifier = Modifier.testTag("reader_index_button")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Selected Ayah quick action sheet in Mushaf mode (Audio + Text + Tajweed + I'rab)
    selectedMushafAyah?.let { ayah ->
        val ayahSurahMeta = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber } ?: surahMeta
        val isPlayingThisSheetAyah = audioState.surahNumber == ayah.surahNumber &&
            audioState.ayahNumber == ayah.ayahNumber &&
            (audioState.isPlaying || audioState.isPreparing)
        val highlightedWord = if (isPlayingThisSheetAyah) audioState.currentWordIndex else -1
        val tajweedAnnotated = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textArabic, highlightedWord, isNightTheme) {
            buildAyahAnnotatedString(
                text = ayah.textArabic,
                tajweedEnabled = true,
                highlightedWordIndex = highlightedWord,
                isNightTheme = isNightTheme,
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber
            )
        }
        val ayahTajweedRules = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textArabic, isNightTheme) {
            QuranGrammarAnalyzer.analyzeAyahTajweedRules(
                ayahText = ayah.textArabic,
                isNightTheme = isNightTheme,
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber
            )
        }
        val matchingStudyTafsirs = remember(studyAyahTafsirs, ayah.surahNumber, ayah.ayahNumber) {
            studyAyahTafsirs.filter { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }
        }
        val matchingStudyIrab = remember(studyAyahIrab, ayah.surahNumber, ayah.ayahNumber) {
            studyAyahIrab?.takeIf { it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber }
        }
        var showAllWordsIrab by remember(ayah.surahNumber, ayah.ayahNumber) { mutableStateOf(false) }

        ModalBottomSheet(onDismissRequest = { selectedMushafAyah = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "سورة ${ayahSurahMeta.arabicName} • آية ${toArabicIndicDigits(ayah.ayahNumber)} (ص ${toArabicIndicDigits(ayah.pageNumber)})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tajweedAnnotated,
                    fontFamily = quranFont,
                    fontSize = 23.sp,
                    lineHeight = quranLineHeightFor(profile.fontFamilyId, 23L, 1L),
                    textAlign = TextAlign.Start,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )
                SegmentedTafsirModeBar(
                    selectedMode = tafsirMode,
                    onSelectMode = onSelectTafsirMode,
                    tagPrefix = "mushaf_sheet_tafsir_mode"
                )
                DualTafsirViewContent(
                    ayah = ayah,
                    tafsirMode = tafsirMode,
                    studyTafsirs = matchingStudyTafsirs
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            if (isPlayingThisSheetAyah) onTogglePlayPause() else onPlayAyah(ayah)
                        },
                        label = { Text(if (isPlayingThisSheetAyah && audioState.isPlaying) "إيقاف التلاوة" else "استمع للآية (الشيخ محمود خليل الحصري)") },
                        leadingIcon = { Icon(if (isPlayingThisSheetAyah && audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = {
                            onOpenAyahStudy(ayah)
                            selectedTafsirAyah = ayah
                            selectedMushafAyah = null
                        },
                        label = { Text("التفسير الكامل") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = {
                            bookmarkDialogAyah = ayah
                            selectedMushafAyah = null
                        },
                        label = { Text("إضافة علامة") },
                        leadingIcon = { Icon(Icons.Default.BookmarkAdd, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = {
                            onShareAyahImage(ayahSurahMeta.arabicName, ayah)
                            selectedMushafAyah = null
                        },
                        label = { Text("مشاركة كصورة") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }
                    )
                }

                com.example.ui.components.AyahStudyExtrasSection(
                    ayah = ayah,
                    onQuickTouchedBookmark = { target ->
                        onBookmarkAyah(target, "آيات أثرت فيّ")
                    }
                )

                HorizontalDivider()
                Text(
                    text = "أحكام التجويد المستخرجة في هذه الآية:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (ayahTajweedRules.isEmpty()) {
                    Text(
                        text = "مدود طبيعية وتحقيق الحركات في مخارجها دون أحكام فرعية مركّبة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ayahTajweedRules.forEach { rule ->
                            Surface(
                                color = rule.color.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rule.titleArabic,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = rule.color,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (rule.harakatLabel.isNotBlank()) {
                                            Surface(
                                                color = rule.color.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = rule.harakatLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = rule.color,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = rule.ruleExplanation,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "أمثلة من الآية: ${rule.matchingWords.joinToString(" • ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = quranFont
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                val ayahIrab = remember(matchingStudyIrab, ayah.surahNumber, ayah.ayahNumber, ayah.textArabic) {
                    matchingStudyIrab?.analysis ?: QuranGrammarAnalyzer.analyzeAyah(ayah.textArabic, ayah.surahNumber, ayah.ayahNumber)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الإعراب والتصريف لكلمات الآية:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ayahIrab.sourceReference,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showAllWordsIrab = !showAllWordsIrab }) {
                        Text(if (showAllWordsIrab) "إخفاء الإعراب التفصيلي" else "عرض إعراب الآية كاملًا")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ayahIrab.words.take(36).forEach { wa ->
                        FilterChip(
                            selected = selectedWordAnalysis == wa,
                            onClick = { selectedWordAnalysis = wa },
                            label = { Text(wa.rawWord, fontFamily = quranFont, fontSize = 18.sp) }
                        )
                    }
                }
                selectedWordAnalysis?.let { analysis ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "إعراب كلمة: ${analysis.rawWord} (${analysis.wordCategory})",
                                fontWeight = FontWeight.Bold
                            )
                            if (analysis.syntacticRole.isNotBlank() || analysis.inflectionSign.isNotBlank()) {
                                val meta = listOfNotNull(
                                    analysis.syntacticRole.takeIf { it.isNotBlank() }?.let { "الموقع: $it" },
                                    analysis.inflectionSign.takeIf { it.isNotBlank() }?.let { "العلامة: $it" }
                                ).joinToString(" • ")
                                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("• الإعراب: ${analysis.irabCase}", style = MaterialTheme.typography.bodyMedium)
                            Text("• التصريف والبنية: ${analysis.morphologicalBreakdown}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            com.example.core.QuranStudyExtrasCatalog.lookupSingleWord(analysis.rawWord)?.let { gharib ->
                                Text(
                                    text = "• معنى الكلمة (غريب القرآن): ${gharib.meaning}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                if (showAllWordsIrab) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ayahIrab.words.forEach { itemAnalysis ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${itemAnalysis.rawWord} [${itemAnalysis.wordCategory}]: ${itemAnalysis.irabCase}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (ayahIrab.sentenceClauses.isNotEmpty() || ayahIrab.ilmAlMaani.isNotEmpty() || !ayahIrab.rhetoricalNote.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("إعراب الجمل وعلم المعاني والبيان:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    ayahIrab.sentenceClauses.forEach { clause ->
                                        Text("• «${clause.clauseText}»: ${clause.grammaticalPosition}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (ayahIrab.ilmAlMaani.isNotEmpty()) {
                                        Text("علم المعاني والبيان:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 2.dp))
                                        ayahIrab.ilmAlMaani.forEach { point ->
                                            Text("• $point", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    ayahIrab.rhetoricalNote?.takeIf { it.isNotBlank() }?.let { note ->
                                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showPageJumpDialog) {
        var pageInput by remember { mutableStateOf("") }
        val parsedPage = pageInput.trim().toIntOrNull()
        AlertDialog(
            onDismissRequest = { showPageJumpDialog = false },
            title = { Text("الانتقال المباشر إلى صفحة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل رقم الصفحة في مصحف المدينة المنورة (من 1 إلى 604):")
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { ch ->
                            pageInput = com.example.core.ProgressDateHelper
                                .normalizeDigitsToAscii(ch)
                                .filter { it.isDigit() }
                                .take(3)
                        },
                        label = { Text("رقم الصفحة (1 - 604)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("page_jump_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = parsedPage != null && parsedPage in 1..604,
                    onClick = {
                        parsedPage?.let { onOpenPage(it) }
                        showPageJumpDialog = false
                    }
                ) { Text("انتقال") }
            },
            dismissButton = {
                TextButton(onClick = { showPageJumpDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showWaqfGuide) {
        AlertDialog(
            onDismissRequest = { showWaqfGuide = false },
            title = { Text("دليل علامات الوقف في المصحف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• مـ : الوقف اللازم (يلزم الوقف هنا لاكتمال المعنى).")
                    Text("• ج : الوقف الجائز (يجوز الوقف ويجوز الوصل).")
                    Text("• صلى : الوصل أولى مع جواز الوقف.")
                    Text("• قلى : الوقف أولى مع جواز الوصل.")
                    Text("• لا : لا تقف (تجنّب الوقف لتعلّق المعنى بما بعده).")
                    Text("• ۛ ۛ : تعانق الوقف (تقف على أحد الموضعين دون الآخر).")
                    Text("• ۩ : موضع سجدة تلاوة مسنونة عند قراءتها.")
                }
            },
            confirmButton = { TextButton(onClick = { showWaqfGuide = false }) { Text("فهمت") } }
        )
    }

    if (showTajweedStandardsGuide) {
        val catalogRules = remember { TajweedRulesRegistry.getCatalog() }
        AlertDialog(
            onDismissRequest = { showTajweedStandardsGuide = false },
            title = { Text("دليل معايير التجويد المعتمدة (حفص عن عاصم)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    catalogRules.forEach { rule ->
                        val ruleColor = remember(rule.code, isNightTheme) {
                            TajweedRulesRegistry.colorForRuleCode(rule.code, isNightTheme)
                        }.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.primary
                        Surface(
                            color = ruleColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rule.titleArabic,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ruleColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (rule.harakatCount.isNotBlank()) {
                                        Text(
                                            text = rule.harakatCount,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ruleColor
                                        )
                                    }
                                }
                                Text(
                                    text = rule.accreditedDescription,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (rule.exampleArabic.isNotBlank()) {
                                    Text(
                                        text = "مثال: ${rule.exampleArabic}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = quranFont,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTajweedStandardsGuide = false }) { Text("إغلاق") }
            }
        )
    }

    if (showSurahPicker) {
        SurahPickerSheet(
            bookmarks = bookmarks,
            onDismiss = { showSurahPicker = false },
            onSelectSurah = {
                showSurahPicker = false
                onSelectSurah(it)
            },
            onSelectAyah = { s, a ->
                showSurahPicker = false
                onSelectAyah(s, a)
            },
            onOpenPage = { page ->
                showSurahPicker = false
                onOpenPage(page)
            },
            onDeleteBookmark = onDeleteBookmark
        )
    }

    if (showSearchDialog) {
        var searchQuery by remember { mutableStateOf("") }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            onSearchQuran("")
        }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("بحث في القرآن والتفسير") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            onSearchQuran(it)
                        },
                        label = { Text("اكتب كلمة أو آية...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val typoSuggestion = remember(searchQuery) {
                        com.example.core.FuzzyArabicSearch.suggestCorrection(searchQuery)
                    }
                    if (typoSuggestion != null) {
                        AssistChip(
                            onClick = {
                                searchQuery = typoSuggestion
                                onSearchQuran(typoSuggestion)
                            },
                            label = { Text("هل تقصد: $typoSuggestion ؟") },
                            modifier = Modifier.testTag("fuzzy_search_suggestion_chip")
                        )
                    }
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(searchResults, key = { "${it.surahNumber}:${it.ayahNumber}" }) { res ->
                            val sName = QuranSeedData.allSurahs.firstOrNull { it.number == res.surahNumber }?.arabicName ?: ""
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSearchDialog = false
                                        onSelectAyah(res.surahNumber, res.ayahNumber)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("$sName : ${res.ayahNumber}", fontWeight = FontWeight.Bold)
                                    Text(res.textArabic, maxLines = 2, fontFamily = quranFont)
                                    val snippet = res.tafsirMukhtasar.ifBlank { res.tafsirMuyassar }
                                    if (snippet.isNotBlank()) {
                                        Text(
                                            text = snippet,
                                            maxLines = 2,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showExpandedAudio) {
        val activeExpandedAyahText = remember(
            audioState.surahNumber,
            audioState.ayahNumber,
            ayahs,
            mushafPages
        ) {
            ayahs.firstOrNull {
                it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber
            }?.textArabic
                ?: mushafPages.asSequence()
                    .flatMap { it.ayahs.asSequence() }
                    .firstOrNull { it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber }
                    ?.textArabic
                ?: QuranSeedData.bundledAyahs[audioState.surahNumber]
                    ?.firstOrNull { it.ayahNumber == audioState.ayahNumber }
                    ?.textArabic
                ?: ""
        }
        ExpandedAudioPlayerSheet(
            audioState = audioState,
            activeAyahText = activeExpandedAyahText,
            quranFont = quranFont,
            tajweedEnabled = profile.tajweedColorsEnabled,
            isNightTheme = isNightTheme,
            onDismiss = { showExpandedAudio = false },
            onTogglePlayPause = onTogglePlayPause,
            onStopAudio = {
                onStopAudio()
                showExpandedAudio = false
            },
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onSeekTo = onSeekTo,
            onSeekRelative = onSeekRelative,
            onCycleSpeed = onCycleSpeed,
            onToggleRepeat = onToggleRepeat,
            onCycleHifzRepeat = onCycleHifzRepeat,
            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
            onSetSleepAfterCurrentSurah = onSetSleepAfterCurrentSurah
        )
    }

    selectedTafsirAyah?.let { ayah ->
        val ayahSurahName = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: surahMeta.arabicName
        AuthenticTafsirBottomSheet(
            surahName = ayahSurahName,
            ayah = ayah,
            quranFont = quranFont,
            tafsirMode = tafsirMode,
            onSelectTafsirMode = onSelectTafsirMode,
            studyTafsirs = studyAyahTafsirs.filter {
                it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
            },
            onDismiss = { selectedTafsirAyah = null }
        )
    }

    selectedTajweedIrabAyah?.let { ayah ->
        val ayahSurahName = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: surahMeta.arabicName
        val matchingStudyIrab = studyAyahIrab?.takeIf {
            it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
        }
        TajweedAndIrabSheet(
            surahName = ayahSurahName,
            ayah = ayah,
            audioState = audioState,
            quranFont = quranFont,
            isNightTheme = isNightTheme,
            studyIrab = matchingStudyIrab,
            onCopyStructuredIrab = { summaryText ->
                clipboard.setText(AnnotatedString(summaryText))
                onNotify("تم نسخ الإعراب والتصريف المنظم")
            },
            onOpenStandardsGuide = {
                selectedTajweedIrabAyah = null
                showTajweedStandardsGuide = true
            },
            onPlayAyah = { onPlayAyah(ayah) },
            onTogglePlayPause = onTogglePlayPause,
            onDismiss = { selectedTajweedIrabAyah = null }
        )
    }

    bookmarkDialogAyah?.let { ayah ->
        val ayahSurahName = QuranSeedData.allSurahs.firstOrNull { it.number == ayah.surahNumber }?.arabicName ?: surahMeta.arabicName
        var folder by remember { mutableStateOf("آيات السكينة") }
        AlertDialog(
            onDismissRequest = { bookmarkDialogAyah = null },
            title = { Text("حفظ في مجلد العلامات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر مجلدًا لحفظ سورة $ayahSurahName آية ${ayah.ayahNumber}:")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("آيات أثرت فيّ", "مفضلة", "آيات السكينة", "أحكام", "تلاوة يومية").forEach { f ->
                            FilterChip(selected = folder == f, onClick = { folder = f }, label = { Text(f) })
                        }
                    }
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text("اسم المجلد") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onBookmarkAyah(ayah, folder)
                    bookmarkDialogAyah = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { bookmarkDialogAyah = null }) { Text("إلغاء") }
            }
        )
    }


    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الفواصل والعلامات المحفوظة (${toArabicIndicDigits(bookmarks.size)})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showBookmarksSheet = false }) {
                        Text("إغلاق")
                    }
                }
                if (bookmarks.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "لا توجد فواصل محفوظة بعد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اضغط على أيقونة العلامة أعلى القارئ أو على أي آية لحفظ موضع قراءتك محليًا والرجوع إليه في أي وقت بدون إنترنت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    var selectedFolderFilter by remember { mutableStateOf("الكل") }
                    val folders = remember(bookmarks) {
                        listOf("الكل", "آيات أثرت فيّ") + bookmarks.map { it.folderName }.distinct().filter { it != "آيات أثرت فيّ" }
                    }
                    val filteredBookmarks = remember(bookmarks, selectedFolderFilter) {
                        if (selectedFolderFilter == "الكل") bookmarks else bookmarks.filter { it.folderName == selectedFolderFilter }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        folders.forEach { fld ->
                            FilterChip(
                                selected = selectedFolderFilter == fld,
                                onClick = { selectedFolderFilter = fld },
                                label = { Text(fld, fontSize = 11.sp) },
                                modifier = Modifier.testTag("bookmark_folder_filter_$fld")
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .testTag("reader_bookmarks_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredBookmarks, key = { it.id }) { bm ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showBookmarksSheet = false
                                        onSelectAyah(bm.surahNumber.toInt(), bm.ayahNumber.toInt())
                                    }
                                    .testTag("reader_bookmark_item_${bm.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "سورة ${bm.surahName} • آية ${toArabicIndicDigits(bm.ayahNumber.toInt())} (ص ${toArabicIndicDigits(bm.pageNumber.toInt())})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (bm.ayahTextPreview.isNotBlank()) {
                                            Text(
                                                text = bm.ayahTextPreview,
                                                fontFamily = quranFont,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        Text(
                                            text = "المجلد: ${bm.folderName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteBookmark(bm.id) },
                                        modifier = Modifier.testTag("reader_delete_bookmark_${bm.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "حذف الفاصل",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showParallelAndStudySheet) {
        com.example.ui.components.ParallelBookmarksAndStudySheet(
            currentSurahNumber = surahMeta.number,
            currentAyahs = ayahs,
            currentPage = ayahs.firstOrNull()?.pageNumber ?: surahMeta.startPage,
            parallelSlots = parallelBookmarks,
            onUpdateParallelSlot = onUpdateParallelBookmark,
            onJumpToAyah = { s, a -> onSelectAyah(s, a) },
            onPlayAyahRangeLoop = onPlayAyahRangeLoop,
            onDismiss = { showParallelAndStudySheet = false }
        )
    }

    if (showDrivingAudioSheet) {
        com.example.ui.components.DrivingAudioModeSheet(
            audioState = audioState,
            clarityBoostEnabled = userExtras.clarityBoostEnabled,
            interAyahPauseMs = userExtras.interAyahPauseMs,
            onToggleClarityBoost = { en -> onUpdateUserExtras { it.copy(clarityBoostEnabled = en) } },
            onSelectInterAyahPause = { ms -> onUpdateUserExtras { it.copy(interAyahPauseMs = ms) } },
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onStopAudio = onStopAudio,
            onDismiss = { showDrivingAudioSheet = false }
        )
    }
}

private fun toArabicIndicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

private fun groupConsecutiveSurahRuns(ayahs: List<AyahData>): List<Pair<Int, List<AyahData>>> {
    if (ayahs.isEmpty()) return emptyList()
    val runs = mutableListOf<Pair<Int, List<AyahData>>>()
    var currentSurah = ayahs.first().surahNumber
    var currentList = mutableListOf<AyahData>()
    for (ayah in ayahs) {
        if (ayah.surahNumber != currentSurah) {
            runs.add(currentSurah to currentList)
            currentSurah = ayah.surahNumber
            currentList = mutableListOf(ayah)
        } else {
            currentList.add(ayah)
        }
    }
    if (currentList.isNotEmpty()) {
        runs.add(currentSurah to currentList)
    }
    return runs
}

private fun formatDurationLabel(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

@Composable
private fun MushafPageCard(
    pageData: MushafPageData,
    surahMetaByNumber: Map<Int, SurahMeta>,
    audioState: AudioPlaybackState,
    tajweedEnabled: Boolean,
    isNightTheme: Boolean,
    customBgHex: String,
    customTextHex: String,
    quranFont: FontFamily,
    fontSizeSp: Long,
    lineHeight: TextUnit,
    modifier: Modifier = Modifier,
    onAyahTapped: (AyahData) -> Unit,
    onPlayPage: () -> Unit,
    onMarkPageRead: () -> Unit
) {
    val pageAyahs = pageData.ayahs
    val hasSajdahOnPage = pageAyahs.any { it.textArabic.contains('\u06E9') }
    val primarySurahName = surahMetaByNumber[pageData.primarySurahNumber]?.arabicName ?: ""
    val surahRuns = remember(pageAyahs) { groupConsecutiveSurahRuns(pageAyahs) }
    val pagePaperBg = parseHexColorOrNull(customBgHex) ?: MaterialTheme.colorScheme.background
    val isDarkPaper = pagePaperBg.luminance() < 0.5f
    val defaultInk = MaterialTheme.colorScheme.onBackground
    val pageInkColor = remember(customTextHex, pagePaperBg, defaultInk) {
        resolveReadableFontColor(
            candidate = parseHexColorOrNull(customTextHex),
            surfaceBg = pagePaperBg,
            fallback = defaultInk
        )
    }
    val highlightBg = if (isDarkPaper) AyahHighlightNight else AyahHighlightSunny
    val markerTint = if (customTextHex.isNotBlank()) pageInkColor.copy(alpha = 0.85f)
    else if (isDarkPaper) GoldAccent else Color(0xFF9F7A29)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pagePaperBg)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasSajdahOnPage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(color = GoldContainer, shape = CircleShape) {
                    Text(
                        text = "۩ سجدة",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Consecutive Surah Runs on this page
        surahRuns.forEach { (runSurahNum, runAyahs) ->
            val runSurahMeta = surahMetaByNumber[runSurahNum]
            val startsNewSurah = runAyahs.firstOrNull()?.ayahNumber == 1

            if (startsNewSurah && runSurahMeta != null) {
                OrnamentalSurahHeaderBanner(
                    surahName = runSurahMeta.arabicName,
                    ayahCountArabic = toArabicIndicDigits(runSurahMeta.ayahCount),
                    isMeccan = runSurahMeta.isMeccan,
                    showBasmala = runSurahNum != 1 && runSurahNum != 9,
                    quranFont = quranFont,
                    lineHeight = lineHeight,
                    pagePaperTextColor = pageInkColor,
                    isNightTheme = isNightTheme
                )
            }

            // Precompute static Tajweed/Uthmani spans once per page run so playback only updates the single active ayah
            val baseAyahAnnotatedList = remember(runAyahs, tajweedEnabled, isNightTheme) {
                runAyahs.map { ayah ->
                    buildAyahAnnotatedString(
                        text = ayah.textArabic,
                        tajweedEnabled = tajweedEnabled,
                        highlightedWordIndex = -1,
                        isNightTheme = isNightTheme,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber
                    )
                }
            }
            val isRunPlaying = (audioState.isPlaying || audioState.isPreparing) &&
                runAyahs.any { it.surahNumber == audioState.surahNumber && it.ayahNumber == audioState.ayahNumber }
            val activeSurahForRun = if (isRunPlaying) audioState.surahNumber else -1
            val activeAyahForRun = if (isRunPlaying) audioState.ayahNumber else -1
            val activeWordForRun = if (isRunPlaying) audioState.currentWordIndex else -1

            // Contiguous AnnotatedString + Tap offset detection (preserves Arabic cursive ligatures cleanly)
            val (runAnnotated, ayahRanges) = remember(
                runAyahs,
                baseAyahAnnotatedList,
                tajweedEnabled,
                isNightTheme,
                pageInkColor,
                markerTint,
                activeSurahForRun,
                activeAyahForRun,
                activeWordForRun,
                highlightBg
            ) {
                val ranges = mutableListOf<Triple<Int, Int, AyahData>>()
                val annotated = buildAnnotatedString {
                    runAyahs.forEachIndexed { idx, ayah ->
                        val startOffset = length
                        val isPlaying = ayah.surahNumber == activeSurahForRun &&
                            ayah.ayahNumber == activeAyahForRun

                        val ayahAnnotated = if (isPlaying) {
                            buildAyahAnnotatedString(
                                text = ayah.textArabic,
                                tajweedEnabled = tajweedEnabled,
                                highlightedWordIndex = activeWordForRun,
                                isNightTheme = isNightTheme,
                                surahNumber = ayah.surahNumber,
                                ayahNumber = ayah.ayahNumber
                            )
                        } else {
                            baseAyahAnnotatedList[idx]
                        }

                        if (isPlaying) {
                            withStyle(SpanStyle(background = highlightBg)) {
                                append(ayahAnnotated)
                            }
                        } else {
                            append(ayahAnnotated)
                        }
                        append(" ")
                        withStyle(SpanStyle(color = markerTint)) {
                            append("\u06DD${toArabicIndicDigits(ayah.ayahNumber)}")
                        }
                        val endOffset = length
                        ranges.add(Triple(startOffset, endOffset, ayah))
                        if (idx < runAyahs.lastIndex) {
                            append(" ")
                        }
                    }
                }
                annotated to ranges
            }

            var textLayoutResult by remember(runAnnotated) { mutableStateOf<TextLayoutResult?>(null) }

            Text(
                text = runAnnotated,
                fontFamily = quranFont,
                fontSize = fontSizeSp.toInt().sp,
                lineHeight = lineHeight,
                color = pageInkColor,
                textAlign = if (pageData.pageNumber == 1) TextAlign.Center else TextAlign.Start,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(runAnnotated, ayahRanges) {
                        detectTapGestures { offset ->
                            val layout = textLayoutResult ?: return@detectTapGestures
                            val pos = layout.getOffsetForPosition(offset)
                            ayahRanges.firstOrNull { pos in it.first until it.second }?.third?.let(onAyahTapped)
                        }
                    }
            )
        }

        Text(
            text = "صفحة ${toArabicIndicDigits(pageData.pageNumber)} • الجزء ${toArabicIndicDigits(pageData.juzNumber)}",
            style = MaterialTheme.typography.labelLarge,
            color = pageInkColor.copy(alpha = 0.68f),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        HorizontalDivider(color = pageInkColor.copy(alpha = 0.16f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TajweedColorLegendRow(
    isNightTheme: Boolean,
    onOpenStandardsGuide: (() -> Unit)? = null
) {
    val palette = remember(isNightTheme) { tajweedPaletteFor(isNightTheme) }
    val rules = remember(palette) {
        listOf(
            "المد" to palette.madd,
            "الغنة" to palette.ghunnah,
            "القلقلة" to palette.qalqalah,
            "التفخيم" to palette.tafkheem,
            "الإدغام والإخفاء" to palette.idgham,
            "الإقلاب" to palette.iqlab,
            "لا يُلفظ" to palette.silent
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rules.forEach { (label, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (onOpenStandardsGuide != null) {
            OutlinedButton(
                onClick = onOpenStandardsGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tajweed_standards_guide_button")
            ) {
                Text("دليل معايير التجويد المعتمدة (حفص عن عاصم)")
            }
        }
    }
}

/**
 * Combines Recitation Companion real-time word highlighting with accurate theme-aware Hafs 'an 'Asim Tajweed rules.
 */
fun buildAyahAnnotatedString(
    text: String,
    tajweedEnabled: Boolean,
    highlightedWordIndex: Int,
    isNightTheme: Boolean = false,
    surahNumber: Int = 0,
    ayahNumber: Int = 0
): AnnotatedString = TajweedAnalyzer.buildAnnotatedAyah(
    text = text,
    tajweedEnabled = tajweedEnabled,
    highlightedWordIndex = highlightedWordIndex,
    isNightTheme = isNightTheme,
    surahNumber = surahNumber,
    ayahNumber = ayahNumber
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExpandedAudioPlayerSheet(
    audioState: AudioPlaybackState,
    activeAyahText: String = "",
    quranFont: FontFamily = AmiriFontFamily,
    tajweedEnabled: Boolean = false,
    isNightTheme: Boolean = false,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleRepeat: () -> Unit,
    onCycleHifzRepeat: () -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepAfterCurrentSurah: (Boolean) -> Unit = {}
) {
    val surahName = QuranSeedData.allSurahs.firstOrNull { it.number == audioState.surahNumber }?.arabicName ?: "الفاتحة"
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_audio_cover),
                contentDescription = "غلاف التلاوة",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = "سورة $surahName • آية ${audioState.ayahNumber}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "تلاوة الشيخ محمود خليل الحصري (المرتل)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            if (activeAyahText.isNotBlank()) {
                val highlightedAyah = remember(
                    audioState.surahNumber,
                    audioState.ayahNumber,
                    activeAyahText,
                    tajweedEnabled,
                    audioState.currentWordIndex,
                    isNightTheme
                ) {
                    buildAyahAnnotatedString(
                        text = activeAyahText,
                        tajweedEnabled = tajweedEnabled,
                        highlightedWordIndex = audioState.currentWordIndex,
                        isNightTheme = isNightTheme,
                        surahNumber = audioState.surahNumber,
                        ayahNumber = audioState.ayahNumber
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = highlightedAyah,
                        fontFamily = quranFont,
                        fontSize = 20.sp,
                        lineHeight = 38.sp,
                        textAlign = TextAlign.Center,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            val maxDur = audioState.durationMs.coerceAtLeast(1000L).toFloat()
            var isDraggingExpandedSlider by remember(audioState.surahNumber, audioState.ayahNumber) {
                mutableStateOf(false)
            }
            var expandedSliderDragPos by remember(audioState.surahNumber, audioState.ayahNumber) {
                mutableFloatStateOf(0f)
            }
            val expandedSliderValue = if (isDraggingExpandedSlider) {
                expandedSliderDragPos.coerceIn(0f, maxDur)
            } else {
                audioState.positionMs.toFloat().coerceIn(0f, maxDur)
            }
            Slider(
                value = expandedSliderValue,
                onValueChange = {
                    isDraggingExpandedSlider = true
                    expandedSliderDragPos = it
                },
                onValueChangeFinished = {
                    onSeekTo(expandedSliderDragPos.toLong())
                    isDraggingExpandedSlider = false
                },
                valueRange = 0f..maxDur
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDurationLabel(expandedSliderValue.toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDurationLabel(audioState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSkipPrevious, modifier = Modifier.testTag("expanded_skip_previous")) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة")
                }
                IconButton(onClick = { onSeekRelative(-10_000L) }) {
                    Icon(Icons.Default.Replay10, contentDescription = "ترجيع 10 ثوانٍ")
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                ) {
                    if (audioState.isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    } else {
                        Icon(
                            if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "تشغيل / إيقاف مؤقت",
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                IconButton(onClick = { onSeekRelative(10_000L) }) {
                    Icon(Icons.Default.Forward10, contentDescription = "تقديم 10 ثوانٍ")
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.testTag("expanded_skip_next")) {
                    Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية")
                }
                IconButton(onClick = onStopAudio) {
                    Icon(Icons.Default.Stop, contentDescription = "إيقاف التلاوة")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = audioState.repeatMode != AudioRepeatMode.NONE,
                    onClick = onToggleRepeat,
                    label = {
                        Text(
                            if (audioState.repeatMode == AudioRepeatMode.CUSTOM_HIFZ) {
                                "حفظ (${audioState.hifzCurrentPass}/${audioState.hifzRepeatTarget})"
                            } else {
                                audioState.repeatMode.labelArabic
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("expanded_repeat_mode_chip")
                )
                FilterChip(
                    selected = audioState.repeatMode == AudioRepeatMode.CUSTOM_HIFZ,
                    onClick = onCycleHifzRepeat,
                    label = { Text("تكرار الحفظ (${audioState.hifzRepeatTarget}×)") },
                    modifier = Modifier.testTag("expanded_hifz_target_chip")
                )
                AssistChip(
                    onClick = onCycleSpeed,
                    label = { Text(if (audioState.playbackSpeed < 0.95f) "السرعة: بطيء (0.85x)" else "السرعة: عادي (${audioState.playbackSpeed}x)") },
                    modifier = Modifier.testTag("expanded_speed_chip")
                )
            }

            val remainingMin = ((audioState.sleepTimerRemainingMs + 59_999L) / 60_000L).toInt()
            Text(
                text = when {
                    audioState.stopAfterCurrentSurah -> "مؤقت النوم: يتوقف بنهاية السورة الحالية"
                    audioState.sleepTimerRemainingMs > 0L -> "مؤقت النوم: يتوقف بعد $remainingMin دقيقة"
                    else -> "مؤقت النوم:"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = audioState.sleepTimerRemainingMs <= 0L && !audioState.stopAfterCurrentSurah,
                    onClick = {
                        onSetSleepTimerMinutes(0)
                        onSetSleepAfterCurrentSurah(false)
                    },
                    label = { Text("إيقاف") },
                    modifier = Modifier.testTag("expanded_sleep_off")
                )
                FilterChip(
                    selected = audioState.sleepTimerRemainingMs in 1L..(15L * 60_000L + 1000L) && !audioState.stopAfterCurrentSurah,
                    onClick = {
                        onSetSleepAfterCurrentSurah(false)
                        onSetSleepTimerMinutes(15)
                    },
                    label = { Text("١٥ د") },
                    modifier = Modifier.testTag("expanded_sleep_15")
                )
                FilterChip(
                    selected = audioState.sleepTimerRemainingMs > (15L * 60_000L + 1000L) && !audioState.stopAfterCurrentSurah,
                    onClick = {
                        onSetSleepAfterCurrentSurah(false)
                        onSetSleepTimerMinutes(30)
                    },
                    label = { Text("٣٠ د") },
                    modifier = Modifier.testTag("expanded_sleep_30")
                )
                FilterChip(
                    selected = audioState.stopAfterCurrentSurah,
                    onClick = {
                        onSetSleepTimerMinutes(0)
                        onSetSleepAfterCurrentSurah(true)
                    },
                    label = { Text("نهاية السورة") },
                    modifier = Modifier.testTag("expanded_sleep_surah")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticTafsirBottomSheet(
    surahName: String,
    ayah: AyahData,
    quranFont: FontFamily,
    tafsirMode: TafsirDisplayMode,
    onSelectTafsirMode: (TafsirDisplayMode) -> Unit,
    studyTafsirs: List<StructuredTafsirRecord> = emptyList(),
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = GoldAccent)
                Text(
                    text = "التفسير المعتمد — $surahName (${toArabicIndicDigits(ayah.ayahNumber)})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "صفحة ${toArabicIndicDigits(ayah.pageNumber)} • الجزء ${toArabicIndicDigits(ayah.juzNumber)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "﴿${ayah.textArabic}﴾",
                fontFamily = quranFont,
                fontSize = 21.sp,
                lineHeight = 44.sp,
                textAlign = TextAlign.Start,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                modifier = Modifier.fillMaxWidth()
            )
            SegmentedTafsirModeBar(
                selectedMode = tafsirMode,
                onSelectMode = onSelectTafsirMode,
                tagPrefix = "sheet_tafsir_mode"
            )
            DualTafsirViewContent(
                ayah = ayah,
                tafsirMode = tafsirMode,
                studyTafsirs = studyTafsirs
            )
            com.example.core.QuranStudyExtrasCatalog.findGharibInAyah(ayah.textArabic).takeIf { it.isNotEmpty() }?.let { gharib ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("غريب الكلمات:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        gharib.forEach { Text("• ${it.word}: ${it.meaning}", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            com.example.core.QuranStudyExtrasCatalog.findAsbabNuzul(ayah.surahNumber, ayah.ayahNumber)?.let { asbab ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("سبب النزول (${asbab.sourceArabic}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(asbab.narrationArabic, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TajweedAndIrabSheet(
    surahName: String,
    ayah: AyahData,
    audioState: AudioPlaybackState,
    quranFont: FontFamily,
    isNightTheme: Boolean,
    studyIrab: StructuredAyahIrabRecord? = null,
    onCopyStructuredIrab: (String) -> Unit = {},
    onOpenStandardsGuide: () -> Unit = {},
    onPlayAyah: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPlayingThis = audioState.surahNumber == ayah.surahNumber &&
        audioState.ayahNumber == ayah.ayahNumber &&
        (audioState.isPlaying || audioState.isPreparing)
    val highlightedWord = if (isPlayingThis) audioState.currentWordIndex else -1
    val tajweedAnnotated = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textArabic, highlightedWord, isNightTheme) {
        buildAyahAnnotatedString(
            text = ayah.textArabic,
            tajweedEnabled = true,
            highlightedWordIndex = highlightedWord,
            isNightTheme = isNightTheme,
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber
        )
    }
    val tajweedRules = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textArabic, isNightTheme) {
        QuranGrammarAnalyzer.analyzeAyahTajweedRules(
            ayahText = ayah.textArabic,
            isNightTheme = isNightTheme,
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber
        )
    }
    val ayahIrab = remember(studyIrab, ayah.surahNumber, ayah.ayahNumber, ayah.textArabic) {
        studyIrab?.analysis ?: QuranGrammarAnalyzer.analyzeAyah(ayah.textArabic, ayah.surahNumber, ayah.ayahNumber)
    }
    val formattedIrabSummary = remember(studyIrab, ayah.surahNumber, ayah.ayahNumber, ayahIrab) {
        studyIrab?.formattedSummary ?: com.example.data.local.room.TafsirAndIrabFormatter.formatAyahIrabSummary(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            analysis = ayahIrab
        )
    }
    var selectedAnalysis by remember(ayah.surahNumber, ayah.ayahNumber, ayahIrab) {
        mutableStateOf<WordGrammarAnalysis?>(ayahIrab.words.firstOrNull())
    }
    var showAllWords by remember(ayah.surahNumber, ayah.ayahNumber) { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التلاوة والتجويد والإعراب — $surahName (${toArabicIndicDigits(ayah.ayahNumber)})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "الشيخ محمود خليل الحصري • صفحة ${toArabicIndicDigits(ayah.pageNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = { if (isPlayingThis) onTogglePlayPause() else onPlayAyah() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GoldAccent)
                ) {
                    Icon(
                        imageVector = if (isPlayingThis && audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "تلاوة الآية",
                        tint = Color(0xFF1F1908)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tajweedAnnotated,
                    fontFamily = quranFont,
                    fontSize = 23.sp,
                    lineHeight = 44.sp,
                    textAlign = TextAlign.Start,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أحكام التجويد في الآية (${tajweedRules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                TextButton(onClick = onOpenStandardsGuide) {
                    Text("دليل المعايير")
                }
            }
            if (tajweedRules.isEmpty()) {
                Text(
                    text = "قراءة طبيعية من غير مدود فرعية أو غنن مركبة؛ مع مراعاة إتمام الحركات والمد الطبيعي حركتين.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                tajweedRules.forEach { rule ->
                    Surface(
                        color = rule.color.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rule.titleArabic,
                                    fontWeight = FontWeight.Bold,
                                    color = rule.color,
                                    modifier = Modifier.weight(1f)
                                )
                                if (rule.harakatLabel.isNotBlank()) {
                                    Surface(
                                        color = rule.color.copy(alpha = 0.16f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = rule.harakatLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rule.color,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(rule.ruleExplanation, style = MaterialTheme.typography.bodySmall)
                            Text("المواضع: ${rule.matchingWords.joinToString(" • ")}", fontFamily = quranFont, fontSize = 18.sp)
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الإعراب والتصريف القرآني",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ayahIrab.sourceReference,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onCopyStructuredIrab(formattedIrabSummary) },
                        modifier = Modifier.testTag("copy_structured_irab_button")
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "نسخ الإعراب المنظم"
                        )
                    }
                    TextButton(onClick = { showAllWords = !showAllWords }) {
                        Text(if (showAllWords) "عرض كلمة محددة" else "عرض إعراب كل الكلمات")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ayahIrab.words.forEach { wa ->
                    FilterChip(
                        selected = selectedAnalysis == wa,
                        onClick = { selectedAnalysis = wa },
                        label = { Text(wa.rawWord, fontFamily = quranFont, fontSize = 18.sp) }
                    )
                }
            }

            selectedAnalysis?.let { analysis ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "تحليل كلمة: ${analysis.rawWord} • [${analysis.wordCategory}]",
                            fontWeight = FontWeight.Bold
                        )
                        if (analysis.syntacticRole.isNotBlank() || analysis.inflectionSign.isNotBlank()) {
                            val meta = listOfNotNull(
                                analysis.syntacticRole.takeIf { it.isNotBlank() }?.let { "الموقع: $it" },
                                analysis.inflectionSign.takeIf { it.isNotBlank() }?.let { "العلامة: $it" }
                            ).joinToString(" • ")
                            Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("الإعراب: ${analysis.irabCase}", style = MaterialTheme.typography.bodyMedium)
                        Text("التصريف والبنية: ${analysis.morphologicalBreakdown}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (ayahIrab.sentenceClauses.isNotEmpty() || ayahIrab.ilmAlMaani.isNotEmpty() || !ayahIrab.rhetoricalNote.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "إعراب الجمل وعلم المعاني والبيان (${ayahIrab.sourceReference})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ayahIrab.sentenceClauses.forEach { clause ->
                            Text("• «${clause.clauseText}»: ${clause.grammaticalPosition}", style = MaterialTheme.typography.bodySmall)
                            if (clause.explanation.isNotBlank()) {
                                Text("  ${clause.explanation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (ayahIrab.ilmAlMaani.isNotEmpty()) {
                            Text(
                                text = "لفتات علم المعاني والبيان:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            ayahIrab.ilmAlMaani.forEach { point ->
                                Text("• $point", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        ayahIrab.rhetoricalNote?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            if (showAllWords) {
                ayahIrab.words.forEach { wa ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${wa.rawWord} (${wa.wordCategory}): ${wa.irabCase}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahPickerSheet(
    bookmarks: List<AyahBookmark> = emptyList(),
    onDismiss: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectAyah: (Int, Int) -> Unit = { s, _ -> onSelectSurah(s) },
    onOpenPage: (Int) -> Unit,
    onDeleteBookmark: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = السور والصفحة, 1 = الفواصل
    var surahQuery by remember { mutableStateOf("") }
    var pageQuery by remember { mutableStateOf("") }

    val filteredSurahs = remember(surahQuery) {
        val q = surahQuery.trim()
        if (q.isBlank()) QuranSeedData.allSurahs
        else QuranSeedData.allSurahs.filter {
            it.arabicName.contains(q) || it.number.toString() == q
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("السور والصفحة", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("picker_tab_surahs")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("الفواصل (${toArabicIndicDigits(bookmarks.size)})", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("picker_tab_bookmarks")
                )
            }

            if (activeTab == 1) {
                if (bookmarks.isEmpty()) {
                    Text(
                        text = "لا توجد علامات محفوظة بعد. اضغط «علامة» في الأسفل لحفظ موضع قراءتك.",
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .testTag("reader_bookmarks_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectAyah(bm.surahNumber.toInt(), bm.ayahNumber.toInt()) }
                                    .testTag("reader_bookmark_item_${bm.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "سورة ${bm.surahName} • آية ${toArabicIndicDigits(bm.ayahNumber.toInt())}",
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "صفحة ${toArabicIndicDigits(bm.pageNumber.toInt())}",
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteBookmark(bm.id) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("reader_delete_bookmark_${bm.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("حذف", fontSize = 16.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pageQuery,
                        onValueChange = { raw ->
                            pageQuery = com.example.core.ProgressDateHelper
                                .normalizeDigitsToAscii(raw)
                                .filter { it.isDigit() }
                                .take(3)
                        },
                        label = { Text("رقم الصفحة (1-604)", fontSize = 18.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = pageQuery.toIntOrNull()?.let { it in 1..604 } == true,
                        onClick = {
                            pageQuery.toIntOrNull()?.takeIf { it in 1..604 }?.let(onOpenPage)
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("انتقال", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = surahQuery,
                    onValueChange = { surahQuery = it },
                    label = { Text("ابحث عن اسم السورة أو رقمها...", fontSize = 18.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable { onSelectSurah(surah.number) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${surah.number}. سورة ${surah.arabicName}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ص ${surah.startPage} • ${surah.ayahCount} آية",
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

