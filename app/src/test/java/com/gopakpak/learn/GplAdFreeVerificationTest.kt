package com.gopakpak.learn

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.audio.GplVoiceClip
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GplAdFreeVerificationTest {

    @Test
    fun noAdOrUmpClassesOrBuildConfigFieldsExist() {
        val removedClasses = listOf(
            "com.gopakpak.learn.GPLAdsManager",
            "com.gopakpak.learn.GPLBannerAd",
            "com.gopakpak.learn.GPLRewardLimitManager",
            "com.gopakpak.learn.ui.components.GplNativeAdKt",
            "com.google.android.gms.ads.MobileAds",
            "com.google.android.libraries.ads.mobile.sdk.MobileAds",
            "com.google.android.ump.UserMessagingPlatform"
        )
        removedClasses.forEach { className ->
            val found = runCatching { Class.forName(className) }.isSuccess
            assertFalse("Ad/UMP class $className must not exist", found)
        }

        val buildConfigFields = BuildConfig::class.java.declaredFields.map { it.name }
        assertTrue(
            "BuildConfig must not contain ADMOB_* fields",
            buildConfigFields.none { it.startsWith("ADMOB_") }
        )
        assertEquals("com.gopakpak.learn.debug", BuildConfig.APPLICATION_ID)
        assertEquals(6, BuildConfig.VERSION_CODE)
        assertEquals("1.5.2", BuildConfig.VERSION_NAME)
    }

    @Test
    fun manifestHasNoAdMobMetadataAndAllSevenGamesPlusCoinsAndVoiceAssetsWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        assertNull(appInfo.metaData?.get("com.google.android.gms.ads.APPLICATION_ID"))

        val db = GplDatabase.getInstance(context)
        assertEquals(4, db.openHelper.readableDatabase.version)
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()

        val unlocked = repo.unlockedBonusGamesFlow.first()
        assertEquals(GplRepository.ALL_BONUS_GAME_IDS, unlocked)

        val initialCoins = repo.profileFlow.first().coins
        repo.earnCoins(25, "Bonus Belajar Bebas Iklan")
        assertEquals(initialCoins + 25, repo.profileFlow.first().coins)
        assertTrue(repo.spendCoins(15, "Petunjuk Game"))
        assertEquals(initialCoins + 10, repo.profileFlow.first().coins)

        assertEquals(42, GplVoiceClip.entries.size)
        GplVoiceClip.entries.forEach { clip ->
            val resId = context.resources.getIdentifier(clip.rawResName, "raw", context.packageName)
            assertTrue("Missing raw clip ${clip.rawResName}", resId != 0)
        }
    }
}
