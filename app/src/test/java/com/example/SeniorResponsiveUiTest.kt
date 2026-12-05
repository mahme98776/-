package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.core.UserExtrasSettings
import com.example.data.local.QuranContentRepository
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsAndCustomizationScreen
import com.example.ui.theme.LocalUnifiedQuranFont
import com.example.ui.theme.RattelTheme
import com.example.ui.theme.ScheherazadeFontFamily
import com.example.ui.viewmodel.RattelTab
import com.example.ui.viewmodel.ToolsSection
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class SeniorResponsiveUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `compact viewport with large font scale renders 6 senior home cubes and routes cleanly`() {
        var openedTab: RattelTab? = null
        var continuedAt: Pair<Int, Int>? = null

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.3f)
            ) {
                RattelTheme(themeId = "light") {
                    HomeDashboardScreen(
                        progress = ReadingProgress(
                            lastSurahNumber = 18L,
                            lastAyahNumber = 10L,
                            lastPageNumber = 294L
                        ),
                        onContinueReading = { s, a -> continuedAt = s to a },
                        onOpenTab = { openedTab = it }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_quran"))
        composeRule.onNodeWithTag("home_tile_quran").assertIsDisplayed().performClick()
        assertEquals(18 to 10, continuedAt)

        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_index"))
        composeRule.onNodeWithTag("home_tile_index").assertIsDisplayed().performClick()
        assertEquals(RattelTab.INDEX, openedTab)

        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_search"))
        composeRule.onNodeWithTag("home_tile_search").assertIsDisplayed().performClick()
        assertEquals(RattelTab.SEARCH, openedTab)

        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_contemplation"))
        composeRule.onNodeWithTag("home_tile_contemplation").assertIsDisplayed().performClick()
        assertEquals(RattelTab.CONTEMPLATION, openedTab)

        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_sunnah_hadith"))
        composeRule.onNodeWithTag("home_tile_sunnah_hadith").assertIsDisplayed().performClick()
        assertEquals(RattelTab.SUNNAH_HADITH, openedTab)

        composeRule.onNodeWithTag("home_cubes_list").performScrollToNode(hasTestTag("home_tile_settings"))
        composeRule.onNodeWithTag("home_tile_settings").assertIsDisplayed().performClick()
        assertEquals(RattelTab.SETTINGS, openedTab)
    }

    @Test
    fun `search screen supports text input voice button and back navigation`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranContentRepository(context)
        var results by mutableStateOf(emptyList<com.example.data.model.AyahData>())
        var backedHome = false

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                SearchScreen(
                    searchResults = results,
                    onSearchQuran = { q ->
                        results = runBlocking { repo.searchQuran(q) }
                    },
                    onSelectSurah = {},
                    onSelectAyah = { _, _ -> },
                    onBackHome = { backedHome = true },
                    onNotify = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("search_voice_button").assertIsDisplayed()
        composeRule.onNodeWithTag("search_input_field").performTextInput("الإخلاص")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_surah_result_112").assertIsDisplayed()

        composeRule.onNodeWithTag("search_back_button").performClick()
        assertEquals(true, backedHome)
    }

    @Test
    fun `two-tier settings screen exposes essential senior controls sleep timer and memorization`() {
        var profile by mutableStateOf(UserSettingsProfile(quranFontSizeSp = 28L))
        var speed by mutableStateOf(1.0f)
        var sleepMinutesSet by mutableIntStateOf(0)
        var stopAfterSurahSet by mutableStateOf(false)
        var extras by mutableStateOf(UserExtrasSettings())
        var openedTool: ToolsSection? = null

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                SettingsAndCustomizationScreen(
                    profile = profile,
                    ramadanPreviewOverride = false,
                    audioSpeed = speed,
                    sleepTimerRemainingMs = if (sleepMinutesSet > 0) sleepMinutesSet * 60_000L else 0L,
                    stopAfterCurrentSurah = stopAfterSurahSet,
                    onUpdateSettings = { updates ->
                        (updates["quranFontSizeSp"] as? Long)?.let {
                            profile = profile.copy(quranFontSizeSp = it)
                        }
                    },
                    onSetAudioSpeed = { speed = it },
                    onSetSleepTimerMinutes = { sleepMinutesSet = it },
                    onSetSleepAfterCurrentSurah = { stopAfterSurahSet = it },
                    onToggleRamadanPreview = {},
                    onOpenTool = { openedTool = it },
                    onOpenStats = {},
                    onBackHome = {},
                    onSignOut = {},
                    isCloudSyncEnabled = false,
                    userExtras = extras,
                    onUpdateUserExtras = { fn -> extras = fn(extras) }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_font_inc").performClick()
        assertEquals(30L, profile.quranFontSizeSp)
        composeRule.onNodeWithText("١. حجم خط المصحف (30 sp)").assertIsDisplayed()

        // Cancelled features must NOT exist in Settings
        composeRule.onNodeWithText("دخول وضع الأطفال", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("النسخ الاحتياطي", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("المصحف المزدوج", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("تنبيهات القراءة", substring = true).assertDoesNotExist()

        // Scroll to Tier 1 Husary audio card, speed chips, & sleep timer chips
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_reciter_husary_card"))
        composeRule.onNodeWithTag("settings_reciter_husary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_speed_slow"))
        composeRule.onNodeWithTag("settings_speed_slow").performClick()
        assertEquals(0.85f, speed, 0.001f)

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_sleep_15"))
        composeRule.onNodeWithTag("settings_sleep_15").assertIsDisplayed().performClick()
        assertEquals(15, sleepMinutesSet)
        composeRule.onNodeWithTag("settings_sleep_surah").performClick()
        assertEquals(true, stopAfterSurahSet)

        // Scroll down to Tier 2 ordered extended tools and verify Memorization center
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_tool_memorization"))
        composeRule.onNodeWithTag("settings_tool_memorization").assertIsDisplayed().performClick()
        assertEquals(ToolsSection.MEMORIZATION, openedTool)
    }

    @Test
    fun `unified RattelTheme applies custom background, font color, and font family uniformly`() {
        var resolvedBg: Color? = null
        var resolvedSurface: Color? = null
        var resolvedOnBg: Color? = null
        var resolvedFont: androidx.compose.ui.text.font.FontFamily? = null

        composeRule.setContent {
            RattelTheme(
                themeId = "light",
                customBgHex = "#FFFFFF",
                customTextHex = "#0284C7",
                fontFamilyId = "scheherazade"
            ) {
                resolvedBg = MaterialTheme.colorScheme.background
                resolvedSurface = MaterialTheme.colorScheme.surface
                resolvedOnBg = MaterialTheme.colorScheme.onBackground
                resolvedFont = LocalUnifiedQuranFont.current
            }
        }

        composeRule.waitForIdle()
        assertEquals(Color.White, resolvedBg)
        assertEquals(Color.White, resolvedSurface)
        assertEquals(Color(0xFF0284C7), resolvedOnBg)
        assertEquals(ScheherazadeFontFamily, resolvedFont)
    }

    @Test
    fun `index screen renders back button voice search button and filters surahs on compact viewport`() {
        var backedHome = false
        var selectedSurah = -1
        composeRule.setContent {
            RattelTheme(themeId = "light") {
                com.example.ui.screens.IndexScreen(
                    searchResults = emptyList(),
                    onSearchQuran = {},
                    onSelectSurah = { selectedSurah = it },
                    onSelectAyah = { _, _ -> },
                    onOpenPage = {},
                    onBackHome = { backedHome = true },
                    onOpenSettings = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("index_voice_button").assertIsDisplayed()
        composeRule.onNodeWithTag("index_search_field").performTextInput("الفلق")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_surah_113").assertIsDisplayed().performClick()
        assertEquals(113, selectedSurah)

        composeRule.onNodeWithTag("index_back_button").performClick()
        assertEquals(true, backedHome)
    }
}
