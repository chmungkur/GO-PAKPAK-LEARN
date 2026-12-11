package com.gopakpak.learn

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LegacyMigrationHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GplDatabaseMigrationAndRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: GplDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GplDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun legacySharedPreferencesMigrateNonDestructivelyIntoRoom() = runBlocking {
        // Seed legacy prefs matching prior GPL versions
        context.getSharedPreferences("gpl_features_v1", Context.MODE_PRIVATE).edit()
            .putString("profile_name", "Beru Pakpak")
            .putString("profile_avatar", "🦁")
            .commit()
        context.getSharedPreferences("gpl_settings", Context.MODE_PRIVATE).edit()
            .putBoolean("sound", false)
            .putInt("font_size", 2)
            .putBoolean("notifications", true)
            .commit()
        context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE).edit()
            .putInt("balance", 275)
            .commit()
        context.getSharedPreferences("learning_progress", Context.MODE_PRIVATE).edit()
            .putBoolean("completed_0", true)
            .commit()
        context.getSharedPreferences("gpl_word_quest_progress_v1", Context.MODE_PRIVATE).edit()
            .putBoolean("w1_l1_completed", true)
            .putInt("w1_l1_stars", 3)
            .putInt("w1_l1_score", 620)
            .commit()

        LegacyMigrationHelper.migrateIfNeeded(context, db)

        val profile = db.profileDao().getProfile()
        assertNotNull(profile)
        assertEquals("Beru Pakpak", profile!!.displayName)
        assertEquals("🦁", profile.avatarEmoji)
        assertEquals(275, profile.coins)

        val settings = db.settingsDao().getSettings()
        assertNotNull(settings)
        assertFalse(settings!!.soundEnabled)
        assertEquals(2, settings.fontScalePreset)
        assertTrue(settings.remindersEnabled)
        assertTrue(settings.legacyMigrated)

        val lesson0 = db.lessonProgressDao().getById("kosakata")
        assertTrue(lesson0?.completed == true)

        val wqLevel = db.wordQuestDao().getLevel("w1_l1")
        assertTrue(wqLevel?.completed == true)
        assertEquals(3, wqLevel?.bestStars)
        assertEquals(620, wqLevel?.bestScore)

        // Verify legacy preferences were preserved (non-destructive)
        assertEquals(
            275,
            context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE)
                .getInt("balance", 0)
        )
    }

    @Test
    fun repositoryXpLevelCoinAndAchievementHelpersWorkCorrectly() = runBlocking {
        assertEquals(1, GplRepository.levelFromXp(0))
        assertEquals(2, GplRepository.levelFromXp(200))
        assertEquals("Tunas Bahasa", GplRepository.titleForLevel(1))
        assertEquals("Empu Budaya Pakpak", GplRepository.titleForLevel(12))

        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        val beforeBalance = repo.earnCoins(50, "Uji Test Koin")
        assertTrue(beforeBalance >= 50)
        assertTrue(repo.spendCoins(20, "Uji Belanja Koin"))
        assertFalse(repo.spendCoins(999_999, "Harus Gagal"))
    }
}
