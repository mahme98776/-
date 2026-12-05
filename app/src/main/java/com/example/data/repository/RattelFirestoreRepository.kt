package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.ProgressDateHelper
import com.example.core.handleFirestoreError
import com.example.data.model.AyahBookmark
import com.example.data.model.JournalEntry
import com.example.data.model.ReadingProgress
import com.example.data.model.UserSettingsProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RattelFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeProfile(userId: String): Flow<UserSettingsProfile?> {
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserSettingsProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, docRef.path)
                throw error
            }
    }

    suspend fun ensureProfileInitialized(userId: String, displayName: String): UserSettingsProfile {
        val docRef = db.collection("users").document(userId)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                snap.toObject(
                    UserSettingsProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserSettingsProfile(id = userId, userId = userId, displayName = displayName)
            } else {
                val cleanName = displayName.ifBlank { "القارئ" }.take(100)
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "themeId" to "light",
                    "customBgHex" to "",
                    "customTextHex" to "",
                    "fontFamilyId" to "scheherazade",
                    "quranFontSizeSp" to 24L,
                    "uiFontSizeSp" to 16L,
                    "lineSpacingLevel" to 2L,
                    "tajweedColorsEnabled" to true,
                    "mushafMirrorMode" to false,
                    "dailyWirdPages" to 4L,
                    "khatmaPlanDays" to 30L,
                    "onboardingCompleted" to false,
                    "kidsPin" to "1234",
                    "ramadanModeAuto" to true,
                    "smartNightMode" to false,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                UserSettingsProfile(id = userId, userId = userId, displayName = cleanName)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>) {
        val docRef = db.collection("users").document(userId)
        val payload = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        try {
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                try {
                    ensureProfileInitialized(userId, (updates["displayName"] as? String) ?: "القارئ")
                    docRef.update(payload).await()
                    return
                } catch (inner: CancellationException) {
                    throw inner
                } catch (inner: Exception) {
                    handleFirestoreError(inner, OperationType.UPDATE, docRef.path)
                    throw inner
                }
            }
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    fun observeReadingProgress(userId: String): Flow<ReadingProgress?> {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        ReadingProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, docRef.path)
                throw error
            }
    }

    suspend fun ensureProgressInitialized(userId: String): ReadingProgress {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                snap.toObject(
                    ReadingProgress::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: ReadingProgress(id = "reading", userId = userId)
            } else {
                val today = ProgressDateHelper.todayIsoDate()
                val payload = mapOf(
                    "userId" to userId,
                    "lastSurahNumber" to 1L,
                    "lastAyahNumber" to 1L,
                    "lastPageNumber" to 1L,
                    "pagesReadToday" to 0L,
                    "ayatReadToday" to 0L,
                    "readingMinutesToday" to 0L,
                    "totalPagesRead" to 0L,
                    "completedKhatmas" to 0L,
                    "currentStreak" to 1L,
                    "longestStreak" to 1L,
                    "activeDays" to 1L,
                    "lastActiveDate" to today,
                    "weeklyPages" to listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
                    "memorizedSurahs" to emptyList<Long>(),
                    "unlockedAchievements" to emptyList<String>(),
                    "kidsStars" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                ReadingProgress(id = "reading", userId = userId, lastActiveDate = today)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    private suspend fun fetchAuthoritativeProgress(userId: String, fallback: ReadingProgress): ReadingProgress {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        val snap = docRef.get().await()
        return if (snap.exists()) {
            snap.toObject(
                ReadingProgress::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: fallback
        } else {
            ensureProgressInitialized(userId)
        }
    }

    suspend fun updateReadingProgress(
        userId: String,
        current: ReadingProgress,
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int,
        incrementPages: Long = 0L,
        incrementAyat: Long = 0L,
        incrementMinutes: Long = 0L
    ) {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        try {
            val base = fetchAuthoritativeProgress(userId, current)
            val today = ProgressDateHelper.todayIsoDate()
            val safeIncPages = incrementPages.coerceIn(0L, 604L)
            val safeIncAyat = incrementAyat.coerceIn(0L, 6236L)
            val safeIncMinutes = incrementMinutes.coerceIn(0L, 1440L)

            val dayDelta = if (base.lastActiveDate.isBlank()) {
                0L
            } else {
                ProgressDateHelper.daysBetweenIsoDates(base.lastActiveDate, today)
            }
            val isNewDay = dayDelta > 0L

            val newPagesToday = if (isNewDay) {
                safeIncPages
            } else {
                (base.pagesReadToday + safeIncPages).coerceAtMost(604L)
            }
            val newAyatToday = if (isNewDay) {
                safeIncAyat
            } else {
                (base.ayatReadToday + safeIncAyat).coerceAtMost(6236L)
            }
            val newMinsToday = if (isNewDay) {
                safeIncMinutes
            } else {
                (base.readingMinutesToday + safeIncMinutes).coerceAtMost(1440L)
            }
            val newTotalPages = (base.totalPagesRead + safeIncPages).coerceAtLeast(0L)
            val newStreak = when {
                dayDelta <= 0L -> base.currentStreak.coerceAtLeast(1L)
                dayDelta == 1L -> base.currentStreak.coerceAtLeast(0L) + 1L
                else -> 1L
            }
            val newLongest = maxOf(base.longestStreak, newStreak)
            val newActiveDays = if (isNewDay) {
                base.activeDays.coerceAtLeast(0L) + 1L
            } else {
                base.activeDays.coerceAtLeast(1L)
            }

            val weekly = base.weeklyPages.toMutableList()
            while (weekly.size < 7) weekly.add(0, 0L)
            while (weekly.size > 7) weekly.removeAt(0)
            if (isNewDay) {
                val shift = dayDelta.coerceIn(1L, 7L).toInt()
                repeat(shift - 1) {
                    weekly.removeAt(0)
                    weekly.add(0L)
                }
                weekly.removeAt(0)
                weekly.add(safeIncPages)
            } else {
                weekly[6] = (weekly[6] + safeIncPages).coerceAtMost(604L)
            }

            val achievements = base.unlockedAchievements.toMutableSet()
            if (newTotalPages >= 10L) achievements.add("beginner_10")
            if (newTotalPages >= 100L) achievements.add("intermediate_100")
            if (newTotalPages >= 1000L) achievements.add("advanced_1000")
            if (newStreak >= 7L) achievements.add("streak_7")
            if (newStreak >= 30L) achievements.add("streak_30")
            if (base.memorizedSurahs.size >= 10) achievements.add("hafiz_10")
            if (base.memorizedSurahs.size >= 114) achievements.add("alim_30")
            val khatmas = newTotalPages / 604L
            if (khatmas >= 1L) achievements.add("khatim_1")

            val payload = mapOf(
                "lastSurahNumber" to surahNumber.toLong().coerceIn(1L, 114L),
                "lastAyahNumber" to ayahNumber.toLong().coerceIn(1L, 286L),
                "lastPageNumber" to pageNumber.toLong().coerceIn(1L, 604L),
                "pagesReadToday" to newPagesToday,
                "ayatReadToday" to newAyatToday,
                "readingMinutesToday" to newMinsToday,
                "totalPagesRead" to newTotalPages,
                "completedKhatmas" to khatmas,
                "currentStreak" to newStreak,
                "longestStreak" to newLongest,
                "activeDays" to newActiveDays,
                "lastActiveDate" to today,
                "weeklyPages" to weekly.take(7),
                "unlockedAchievements" to achievements.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun toggleMemorizedSurah(userId: String, current: ReadingProgress, surahNumber: Int) {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        try {
            val base = fetchAuthoritativeProgress(userId, current)
            val list = base.memorizedSurahs
                .mapNotNull { it.takeIf { s -> s in 1L..114L } }
                .distinct()
                .toMutableList()
            val target = surahNumber.toLong().coerceIn(1L, 114L)
            if (list.contains(target)) list.remove(target) else if (list.size < 114) list.add(target)
            val achievements = base.unlockedAchievements.toMutableSet()
            if (list.size >= 10) achievements.add("hafiz_10")
            if (list.size >= 114) achievements.add("alim_30")
            val payload = mapOf(
                "memorizedSurahs" to list.sorted(),
                "unlockedAchievements" to achievements.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun addKidsStars(userId: String, current: ReadingProgress, starsToAdd: Long) {
        val docRef = db.collection("users").document(userId).collection("progress").document("reading")
        try {
            val base = fetchAuthoritativeProgress(userId, current)
            val payload = mapOf(
                "kidsStars" to (base.kidsStars + starsToAdd).coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    fun observeBookmarks(userId: String): Flow<List<AyahBookmark>> {
        val colRef = db.collection("users").document(userId).collection("bookmarks")
        return colRef.snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AyahBookmark::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, colRef.path)
                throw error
            }
    }

    suspend fun addBookmark(
        userId: String,
        surahNumber: Int,
        ayahNumber: Int,
        pageNumber: Int,
        surahName: String,
        ayahTextPreview: String,
        folderName: String
    ): String {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceIn(1, 286)
        val safePage = pageNumber.coerceIn(1, 604)
        val colRef = db.collection("users").document(userId).collection("bookmarks")
        val docId = "bm_${safeSurah}_${safeAyah}_${UUID.randomUUID().toString().take(6)}"
        val docRef = colRef.document(docId)
        val payload = mapOf(
            "userId" to userId,
            "surahNumber" to safeSurah.toLong(),
            "ayahNumber" to safeAyah.toLong(),
            "pageNumber" to safePage.toLong(),
            "surahName" to surahName.trim().ifBlank { "القرآن" }.take(60),
            "ayahTextPreview" to ayahTextPreview.trim().ifBlank { "آية كريمة" }.take(240),
            "folderName" to folderName.trim().ifBlank { "مفضلة" }.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            return docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateBookmarkFolder(userId: String, bookmarkId: String, newFolder: String) {
        val docRef = db.collection("users").document(userId).collection("bookmarks").document(bookmarkId)
        try {
            docRef.update(
                mapOf(
                    "folderName" to newFolder.trim().ifBlank { "مفضلة" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteBookmark(userId: String, bookmarkId: String) {
        val docRef = db.collection("users").document(userId).collection("bookmarks").document(bookmarkId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> {
        val colRef = db.collection("users").document(userId).collection("journal")
        return colRef.snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    JournalEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, colRef.path)
                throw error
            }
    }

    suspend fun addJournalEntry(
        userId: String,
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        title: String,
        reflection: String,
        tag: String
    ): String {
        val colRef = db.collection("users").document(userId).collection("journal")
        val docId = "jn_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docRef = colRef.document(docId)
        val payload = mapOf(
            "userId" to userId,
            "surahNumber" to surahNumber.toLong().coerceIn(1L, 114L),
            "ayahNumber" to ayahNumber.toLong().coerceIn(1L, 286L),
            "surahName" to surahName.trim().ifBlank { "الفاتحة" }.take(60),
            "title" to title.trim().ifBlank { "خاطرة تدبرية" }.take(120),
            "reflection" to reflection.trim().ifBlank { "تدبر في كتاب الله" }.take(4000),
            "tag" to tag.trim().take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            return docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteJournalEntry(userId: String, entryId: String) {
        val docRef = db.collection("users").document(userId).collection("journal").document(entryId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        handleFirestoreError(firestoreError ?: error, op, path)
    }
}
