package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserSettingsProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "القارئ",
    val themeId: String = "light",
    val customBgHex: String = "",
    val customTextHex: String = "",
    val fontFamilyId: String = "amiri_quran",
    val quranFontSizeSp: Long = 28L,
    val uiFontSizeSp: Long = 20L,
    val lineSpacingLevel: Long = 2L,
    val tajweedColorsEnabled: Boolean = false,
    val mushafMirrorMode: Boolean = false,
    val dailyWirdPages: Long = 4L,
    val khatmaPlanDays: Long = 30L,
    val onboardingCompleted: Boolean = true,
    val kidsPin: String = "1234",
    val ramadanModeAuto: Boolean = true,
    val smartNightMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lastSurahNumber: Long = 1L,
    val lastAyahNumber: Long = 1L,
    val lastPageNumber: Long = 1L,
    val pagesReadToday: Long = 0L,
    val ayatReadToday: Long = 0L,
    val readingMinutesToday: Long = 0L,
    val totalPagesRead: Long = 0L,
    val completedKhatmas: Long = 0L,
    val currentStreak: Long = 1L,
    val longestStreak: Long = 1L,
    val activeDays: Long = 1L,
    val lastActiveDate: String = "",
    val weeklyPages: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    val memorizedSurahs: List<Long> = emptyList(),
    val unlockedAchievements: List<String> = emptyList(),
    val kidsStars: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AyahBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val pageNumber: Long = 1L,
    val surahName: String = "الفاتحة",
    val ayahTextPreview: String = "",
    val folderName: String = "مفضلة",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val surahName: String = "الفاتحة",
    val title: String = "",
    val reflection: String = "",
    val tag: String = "تدبر",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
