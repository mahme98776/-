package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RattelRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun profileAndProgress_ownerCrud_succeeds() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repo = RattelFirestoreRepository(firestore)

        val profile = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureProfileInitialized(uid, "أحمد")
        }
        assertEquals(uid, profile.userId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.updateProfileFields(uid, mapOf("themeId" to "sepia", "dailyWirdPages" to 6L))
        }

        val observedProfile = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeProfile(uid).first { it?.themeId == "sepia" }
        }
        assertNotNull(observedProfile)
        assertEquals(6L, observedProfile?.dailyWirdPages)

        val progress = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureProgressInitialized(uid)
        }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.updateReadingProgress(uid, progress, 18, 10, 294, incrementPages = 2L, incrementAyat = 10L)
        }
        val updatedProgress = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeReadingProgress(uid).first { (it?.lastSurahNumber ?: 0L) == 18L }
        }
        assertEquals(294L, updatedProgress?.lastPageNumber)
    }

    @Test
    fun bookmarksAndJournal_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repo = RattelFirestoreRepository(firestore)

        val bmId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.addBookmark(aliceUid, 1, 1, 1, "الفاتحة", "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "مفضلة")
        }
        assertTrue(bmId.isNotBlank())

        signInTestUser(BOB_EMAIL)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeBookmarks(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED for cross-user bookmark read")
        } catch (e: Exception) {
            val fsEx = e.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $e", fsEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice_rattel@test.com"
        const val BOB_EMAIL = "bob_rattel@test.com"
        const val DEFAULT_TIMEOUT_MS = 6000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
