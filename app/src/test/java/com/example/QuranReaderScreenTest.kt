package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackState
import com.example.data.local.QuranContentRepository
import com.example.data.model.ReadingProgress
import com.example.data.model.TafsirDisplayMode
import com.example.data.model.UserSettingsProfile
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.theme.RattelTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class QuranReaderScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `uncluttered senior mushaf reader renders single top row fixed bottom dock and triggers play zoom and theme`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = QuranContentRepository(context)
            val allPages = repo.getAllPagesGrouped()
            val fatihah = repo.getSurahAyahs(1)

            var selectedSurah by mutableIntStateOf(1)
            var currentPageOpened by mutableIntStateOf(1)
            var playedAyahNum by mutableIntStateOf(-1)
            var bookmarkedAyahNum by mutableIntStateOf(-1)
            var profileState by mutableStateOf(
                UserSettingsProfile(
                    id = "test",
                    userId = "test",
                    themeId = "light",
                    tajweedColorsEnabled = false,
                    quranFontSizeSp = 28L
                )
            )

            composeRule.setContent {
                RattelTheme(themeId = profileState.themeId) {
                    QuranReaderScreen(
                        surahNumber = selectedSurah,
                        ayahs = fatihah,
                        allMushafPages = allPages,
                        isLoading = false,
                        isMushafMode = true,
                        profile = profileState,
                        progress = ReadingProgress(id = "reading", userId = "test"),
                        audioState = AudioPlaybackState(),
                        searchResults = emptyList(),
                        onToggleMushafMode = {},
                        onSelectSurah = { selectedSurah = it },
                        onOpenPage = { currentPageOpened = it },
                        onMarkPageRead = { _, _, _ -> },
                        onUpdateSettings = { updates ->
                            (updates["quranFontSizeSp"] as? Long)?.let {
                                profileState = profileState.copy(quranFontSizeSp = it)
                            }
                            (updates["themeId"] as? String)?.let {
                                profileState = profileState.copy(themeId = it)
                            }
                        },
                        onPlayAyah = { playedAyahNum = it.ayahNumber },
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onSeekRelative = {},
                        onCycleSpeed = {},
                        onToggleRepeat = {},
                        onBookmarkAyah = { ayah, _ -> bookmarkedAyahNum = ayah.ayahNumber },
                        onSearchQuran = {},
                        onShareAyahImage = { _, _ -> },
                        onNotify = {}
                    )
                }
            }

            composeRule.waitForIdle()
            // Cluttered multi-row top toolbars must NOT exist
            composeRule.onNodeWithTag("surah_quick_strip").assertDoesNotExist()
            composeRule.onNodeWithTag("reader_daily_wird_pill").assertDoesNotExist()
            composeRule.onNodeWithTag("reader_session_timer").assertDoesNotExist()
            composeRule.onNodeWithTag("reader_palette_toggle").assertDoesNotExist()

            // Single clean top row & fixed senior bottom controls must all be displayed
            composeRule.onNodeWithTag("reader_back_button").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_surah_selector").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_theme_toggle").assertIsDisplayed()
            composeRule.onNodeWithTag("quick_prev_page_button").assertIsDisplayed()
            composeRule.onNodeWithTag("quick_page_indicator_button").assertIsDisplayed()
            composeRule.onNodeWithTag("quick_next_page_button").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_bottom_play").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_bottom_bookmark").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_bottom_zoom_in").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_bottom_zoom_out").assertIsDisplayed()

            // Zoom in & zoom out update font size cleanly
            composeRule.onNodeWithTag("reader_bottom_zoom_in").performClick()
            composeRule.waitForIdle()
            org.junit.Assert.assertEquals(30L, profileState.quranFontSizeSp)
            composeRule.onNodeWithTag("reader_bottom_zoom_out").performClick()
            composeRule.waitForIdle()
            org.junit.Assert.assertEquals(28L, profileState.quranFontSizeSp)

            // Play & Bookmark & Next Page & Night toggle actions trigger cleanly
            composeRule.onNodeWithTag("reader_bottom_play").performClick()
            org.junit.Assert.assertEquals(1, playedAyahNum)

            composeRule.onNodeWithTag("reader_bottom_bookmark").performClick()
            org.junit.Assert.assertEquals(1, bookmarkedAyahNum)

            composeRule.onNodeWithTag("quick_next_page_button").performClick()
            org.junit.Assert.assertEquals(2, currentPageOpened)

            composeRule.onNodeWithTag("reader_theme_toggle").performClick()
            org.junit.Assert.assertEquals("night", profileState.themeId)
        }
    }

    @Test
    fun `surah picker sheet exposes bookmarks tab for jumping and deleting offline bookmarks`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = QuranContentRepository(context)
            val allPages = repo.getAllPagesGrouped()
            val fatihah = repo.getSurahAyahs(1)

            var deletedBookmarkId: String? = null
            var jumpedSurah = -1
            var jumpedAyah = -1
            var bookmarksState by mutableStateOf(
                listOf(
                    com.example.data.model.AyahBookmark(
                        id = "bm_2_255",
                        userId = "test",
                        surahNumber = 2L,
                        ayahNumber = 255L,
                        pageNumber = 42L,
                        surahName = "البقرة",
                        ayahTextPreview = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ",
                        folderName = "المفضلة"
                    )
                )
            )

            composeRule.setContent {
                RattelTheme(themeId = "light") {
                    QuranReaderScreen(
                        surahNumber = 1,
                        ayahs = fatihah,
                        allMushafPages = allPages,
                        isLoading = false,
                        isMushafMode = true,
                        profile = UserSettingsProfile(id = "test", userId = "test", themeId = "light", quranFontSizeSp = 28L),
                        progress = ReadingProgress(id = "reading", userId = "test"),
                        audioState = AudioPlaybackState(),
                        searchResults = emptyList(),
                        onToggleMushafMode = {},
                        onSelectSurah = {},
                        onOpenPage = {},
                        onMarkPageRead = { _, _, _ -> },
                        onUpdateSettings = {},
                        onPlayAyah = {},
                        onTogglePlayPause = {},
                        onSeekTo = {},
                        onSeekRelative = {},
                        onCycleSpeed = {},
                        onToggleRepeat = {},
                        onBookmarkAyah = { _, _ -> },
                        onSearchQuran = {},
                        onShareAyahImage = { _, _ -> },
                        onNotify = {},
                        bookmarks = bookmarksState,
                        onDeleteBookmark = { id ->
                            deletedBookmarkId = id
                            bookmarksState = bookmarksState.filterNot { it.id == id }
                        },
                        onSelectAyah = { s, a ->
                            jumpedSurah = s
                            jumpedAyah = a
                        }
                    )
                }
            }

            composeRule.onNodeWithTag("reader_surah_selector").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("picker_tab_bookmarks").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("reader_bookmarks_list").assertIsDisplayed()
            composeRule.onNodeWithTag("reader_bookmark_item_bm_2_255").performClick()
            composeRule.waitForIdle()
            org.junit.Assert.assertEquals(2, jumpedSurah)
            org.junit.Assert.assertEquals(255, jumpedAyah)

            composeRule.onNodeWithTag("reader_surah_selector").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("picker_tab_bookmarks").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("reader_delete_bookmark_bm_2_255").performClick()
            composeRule.waitForIdle()
            org.junit.Assert.assertEquals("bm_2_255", deletedBookmarkId)
        }
    }
}
