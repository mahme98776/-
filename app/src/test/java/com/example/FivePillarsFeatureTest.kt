package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.TajweedRulesRegistry
import com.example.data.local.HadithCategory
import com.example.data.local.HadithSeedData
import com.example.data.local.LocalOfflineStore
import com.example.data.local.QuranSeedData
import com.example.ui.screens.HadithLibraryScreen
import com.example.ui.screens.TajweedGuideScreen
import com.example.ui.screens.ThematicTafsirView
import com.example.ui.theme.RattelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class FivePillarsFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `hadith catalog contains verified authentic entries across all categories`() {
        val all = HadithSeedData.allHadiths
        assertTrue("Expected at least 25 curated sahih hadiths", all.size >= 25)
        assertEquals("Duplicate hadith IDs found", all.size, all.map { it.id }.toSet().size)

        HadithCategory.entries.filter { it != HadithCategory.ALL }.forEach { cat ->
            assertTrue("Category ${cat.id} should have entries", HadithSeedData.countByCategory(cat) >= 4)
        }

        all.forEach { entry ->
            assertTrue("Blank title for ${entry.id}", entry.titleArabic.isNotBlank())
            assertTrue("Blank narrator for ${entry.id}", entry.narrator.isNotBlank())
            assertTrue("Blank arabicText for ${entry.id}", entry.arabicText.isNotBlank())
            assertTrue("Blank sourceReference for ${entry.id}", entry.sourceReference.isNotBlank())
            assertTrue("Blank authenticityGrade for ${entry.id}", entry.authenticityGrade.isNotBlank())
            assertTrue("Empty benefits for ${entry.id}", entry.benefitsArabic.isNotEmpty())
            assertTrue("Blank practicalLesson for ${entry.id}", entry.practicalLesson.isNotBlank())
        }
    }

    @Test
    fun `hadith library screen filters by normalized search, favorites persistence, and expands benefits`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rattel_offline_store", Context.MODE_PRIVATE).edit().clear().commit()

        var lastNotice: String? = null
        composeRule.setContent {
            RattelTheme(themeId = "light") {
                HadithLibraryScreen(onNotify = { lastNotice = it })
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hadith_spotlight_card").assertIsDisplayed()

        // Search without tashkeel for "الأعمال بالنيات"
        composeRule.onNodeWithTag("hadith_search_input").performTextInput("انما الاعمال بالنيات")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hadith_card_h_niyyah").assertIsDisplayed()
        composeRule.onNodeWithTag("hadith_expand_h_niyyah").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("فوائد الحديث وشرحه الميسر:").assertIsDisplayed()

        // Toggle favorite and confirm persistence in LocalOfflineStore
        composeRule.onNodeWithTag("hadith_fav_h_niyyah").performClick()
        composeRule.waitForIdle()
        assertEquals("تم حفظ الحديث في المفضلة", lastNotice)
        assertTrue("Favorite ID should persist", LocalOfflineStore(context).loadFavoriteHadithIds().contains("h_niyyah"))

        // Copy action triggers notification
        composeRule.onNodeWithTag("hadith_copy_h_niyyah").performClick()
        composeRule.waitForIdle()
        assertEquals("تم نسخ الحديث الشريف وتخريجه", lastNotice)
    }

    @Test
    fun `tajweed guide loads accredited rules, supports category filter, quiz, and opens mushaf`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        TajweedRulesRegistry.initialize(context)

        var openedMushaf = false
        composeRule.setContent {
            RattelTheme(themeId = "light") {
                TajweedGuideScreen(
                    themeId = "light",
                    tajweedAlreadyEnabled = false,
                    onEnableTajweedAndOpenReader = { openedMushaf = true },
                    onNotify = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tajweed_hero_card").assertIsDisplayed()
        composeRule.onNodeWithText("معايير التجويد الملون المعتمدة").assertIsDisplayed()

        // Toggle practice quiz and open quiz card
        composeRule.onNodeWithTag("tajweed_practice_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tajweed_quiz_card").assertIsDisplayed()

        // Filter Qalqalah / Tafkheem family and scroll LazyColumn to qalqalah_kubra rule card
        composeRule.onNodeWithTag("tajweed_guide_list")
            .performScrollToNode(hasTestTag("tajweed_filter_qalqalah_tafkheem"))
        composeRule.onNodeWithTag("tajweed_filter_qalqalah_tafkheem").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tajweed_guide_list")
            .performScrollToNode(hasTestTag("tajweed_rule_card_qalqalah_kubra"))
        composeRule.onNodeWithTag("tajweed_rule_card_qalqalah_kubra").assertIsDisplayed()

        // Scroll back to hero CTA and tap to enable Tajweed and open Mushaf
        composeRule.onNodeWithTag("tajweed_guide_list")
            .performScrollToNode(hasTestTag("tajweed_open_mushaf_button"))
        composeRule.onNodeWithTag("tajweed_open_mushaf_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Opening Mushaf CTA should trigger callback", openedMushaf)
    }

    @Test
    fun `thematic tafsir view searches without diacritics and switches cleanly to thematic tab`() {
        val fatihahAyahs = QuranSeedData.bundledAyahs[1].orEmpty()
        var lastNotice: String? = null

        composeRule.setContent {
            RattelTheme(themeId = "light") {
                ThematicTafsirView(
                    comparisonSurahNumber = 1,
                    comparisonAyahs = fatihahAyahs,
                    onSelectComparisonSurah = {},
                    onOpenSurah = {},
                    onOpenAyahInReader = { _, _ -> },
                    onNotify = { lastNotice = it }
                )
            }
        }

        composeRule.waitForIdle()
        // Normalized search without diacritics finds Al-Fatihah ayah 2 ("الحمد لله")
        composeRule.onNodeWithTag("tafsir_ayah_search").performTextInput("رب العالمين")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("thematic_tafsir_list")
            .performScrollToNode(hasTestTag("tafsir_ayah_card_1_2"))
        composeRule.onAllNodesWithTag("tafsir_ayah_card_1_2").onFirst().assertIsDisplayed()

        // Copy button formats and copies Tafsir
        composeRule.onNodeWithTag("tafsir_copy_1_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("تم نسخ الآية وتفسيرها", lastNotice)

        // Switch to Thematic Tafsir tab
        composeRule.onNodeWithTag("thematic_tafsir_list")
            .performScrollToNode(hasTestTag("tab_thematic_tafsir"))
        composeRule.onNodeWithTag("tab_thematic_tafsir").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("thematic_topic_search").assertIsDisplayed()
        composeRule.onNodeWithText("الصبر والفرج").assertIsDisplayed()
    }
}
