package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SpiritualSeedData
import com.example.data.model.ContemplationStudyRecord
import com.example.ui.screens.AdhkarView
import com.example.ui.screens.ContemplationScreen
import com.example.ui.theme.RattelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhkarAndContemplationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `adhkar categories contain rich verified hisn al muslim entries without duplicate ids`() {
        val categories = SpiritualSeedData.adhkarCategories
        assertTrue("Expected 10 rich adhkar categories", categories.size >= 10)
        assertEquals("Duplicate category IDs", categories.size, categories.map { it.id }.toSet().size)

        val allItems = categories.flatMap { it.items }
        assertTrue("Expected comprehensive adhkar library", allItems.size >= 50)
        assertEquals("Duplicate dhikr IDs", allItems.size, allItems.map { it.id }.toSet().size)

        allItems.forEach { dhikr ->
            assertTrue("Blank dhikr text for ${dhikr.id}", dhikr.text.isNotBlank())
            assertTrue("Blank reference for ${dhikr.id}", dhikr.reference.isNotBlank())
            assertTrue("Invalid targetCount for ${dhikr.id}", dhikr.targetCount >= 1)
            assertTrue("Missing fadl for ${dhikr.id}", dhikr.fadl.isNotBlank())
        }
    }

    @Test
    fun `adhkar view supports tasbih counting, cross-category search, and incomplete filtering`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()

        var lastNotification: String? = null
        var favorites by mutableStateOf(emptySet<String>())

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                AdhkarView(
                    favoriteIds = favorites,
                    favoriteItems = emptyList(),
                    onToggleFavorite = { _, _, dhikr ->
                        favorites = if (dhikr.id in favorites) favorites - dhikr.id else favorites + dhikr.id
                    },
                    onNotify = { lastNotification = it }
                )
            }
        }

        composeRule.waitForIdle()
        // Default morning category renders Ayat al-Kursi (targetCount = 1)
        composeRule.onNodeWithTag("dhikr_tap_m_kursi").assertIsDisplayed()
        composeRule.onNodeWithTag("dhikr_tap_m_kursi").performClick()
        composeRule.waitForIdle()

        assertEquals("تقبّل الله ذكرك!", lastNotification)
        composeRule.onNodeWithTag("dhikr_tap_m_kursi").assertTextContains("مكتمل (1 / 1) ✓")

        // Filtering incomplete hides finished m_kursi
        composeRule.onNodeWithTag("adhkar_filter_incomplete").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_tap_m_kursi").assertDoesNotExist()
        composeRule.onNodeWithTag("adhkar_filter_incomplete").performClick()
        composeRule.waitForIdle()

        // Cross-category normalized search finds distress / travel / sunnah duas without tashkeel
        composeRule.onNodeWithTag("adhkar_search_input").performTextInput("سفرنا هذا البر")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_tap_pl5").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `contemplation screen supports spotlight rotation, status filters, inline expand, and quran jump`() {
        val records = mutableStateMapOf<String, ContemplationStudyRecord>(
            "q_cosmos_expansion" to ContemplationStudyRecord(
                entryId = "q_cosmos_expansion",
                isStudied = true,
                quizAnsweredCorrectly = true,
                confidenceLevel = 3
            )
        )
        var openedAyah: Triple<Int, Int, Boolean>? = null

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                ContemplationScreen(
                    studyRecords = records,
                    onSaveStudyRecord = { id, studied, quizOk, conf, notes ->
                        records[id] = ContemplationStudyRecord(id, studied, quizOk, conf, notes)
                    },
                    onToggleStudied = { id ->
                        val prev = records[id]
                        records[id] = (prev ?: ContemplationStudyRecord(id)).copy(isStudied = prev?.isStudied != true)
                    },
                    onOpenAyahInQuran = { s, a, play -> openedAyah = Triple(s, a, play) },
                    onNotify = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contemplation_spotlight_card").assertIsDisplayed()
        composeRule.onNodeWithTag("contemplation_next_spotlight").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contemplation_spotlight_card").assertIsDisplayed()

        // Filter to mastered topics (quiz passed) -> shows only q_cosmos_expansion
        composeRule.onNodeWithTag("contemplation_status_mastered").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("miracle_card_q_cosmos_expansion").performScrollTo().assertIsDisplayed()

        // Expand inline details & verify beautyOfContemplation becomes visible
        composeRule.onNodeWithTag("expand_miracle_q_cosmos_expansion").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("طيّ التفاصيل").performScrollTo().assertIsDisplayed()

        // Quick Quran Ayah jump triggers callback with Surah 51 Ayah 47
        composeRule.onNodeWithTag("miracle_open_quran_q_cosmos_expansion").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNotNull(openedAyah)
        assertEquals(Triple(51, 47, false), openedAyah)
    }
}
