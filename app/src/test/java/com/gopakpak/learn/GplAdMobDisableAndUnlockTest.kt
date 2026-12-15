package com.gopakpak.learn

import android.content.Context
import android.os.Looper
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GplRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GplAdMobDisableAndUnlockTest {

    @Test
    fun adsServingIsDisabledByDefaultWhileProductionAndDebugIdsRemainIntact() {
        assertFalse(BuildConfig.ADMOB_ADS_ENABLED)
        assertFalse(GPLAdsManager.isAdsServingEnabled())

        assertTrue(BuildConfig.ADMOB_APP_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_MAIN_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_PELAJARAN_DASAR_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_PERCAKAPAN_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_KUIS_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_TEBAK_ARTI_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_BACA_TULIS_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_BANNER_GAME_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_INTERSTITIAL_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_REWARDED_ID.isNotBlank())
        assertTrue(BuildConfig.ADMOB_NATIVE_ID.isNotBlank())
    }

    @Test
    fun adsManagerAndBannerDoNotInitializeOrServeWhenDisabled() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()

        var consentCallbackCalled = false
        GPLAdsManager.requestConsentAndInitialize(activity) {
            consentCallbackCalled = true
        }
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(consentCallbackCalled)
        assertFalse(GPLAdsManager.isInitialized())
        assertFalse(GPLAdsManager.initializedFlow.value)

        GPLAdsManager.preloadFullscreenAds(activity)
        GPLAdsManager.loadInterstitial(activity)
        GPLAdsManager.showInterstitialIfReady(activity)
        GPLAdsManager.startRewardedPreloader(activity)
        assertFalse(GPLAdsManager.rewardedAdReadyFlow.value)

        var unavailableCalled = false
        var rewardEarnedCalled = false
        GPLAdsManager.showRewarded(
            activity = activity,
            onRewardEarned = { rewardEarnedCalled = true },
            onUnavailable = { unavailableCalled = true }
        )
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(unavailableCalled)
        assertFalse(rewardEarnedCalled)

        val container = FrameLayout(activity)
        GPLBannerAd.load(
            activity = activity,
            container = container,
            adUnitId = GPLAdsManager.bannerAdUnitId(GPLAdsManager.BannerPlacement.MAIN),
            lifecycleOwner = activity
        )
        assertEquals(0, container.childCount)
        assertEquals(android.view.View.GONE, container.visibility)
    }

    @Test
    fun repositoryUnlocksAllBonusGamesOnFreshInstall() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("gpl_unlocked_bonus_games_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val repo = GplRepository.getInstance(context)
        val unlocked = repo.unlockedBonusGamesFlow.value
        assertTrue(unlocked.containsAll(setOf("tebak_gambar", "puzzle_gambar", "teka_teki")))
    }
}
