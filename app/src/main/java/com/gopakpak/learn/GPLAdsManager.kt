package com.gopakpak.learn

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

object GPLAdsManager {

    enum class BannerPlacement {
        MAIN,
        PELAJARAN_DASAR,
        PERCAKAPAN,
        KUIS,
        TEBAK_ARTI,
        BACA_TULIS,
        GAME
    }

    fun bannerAdUnitId(placement: BannerPlacement): String {
        return when (placement) {
            BannerPlacement.MAIN -> BuildConfig.ADMOB_BANNER_MAIN_ID
            BannerPlacement.PELAJARAN_DASAR -> BuildConfig.ADMOB_BANNER_PELAJARAN_DASAR_ID
            BannerPlacement.PERCAKAPAN -> BuildConfig.ADMOB_BANNER_PERCAKAPAN_ID
            BannerPlacement.KUIS -> BuildConfig.ADMOB_BANNER_KUIS_ID
            BannerPlacement.TEBAK_ARTI -> BuildConfig.ADMOB_BANNER_TEBAK_ARTI_ID
            BannerPlacement.BACA_TULIS -> BuildConfig.ADMOB_BANNER_BACA_TULIS_ID
            BannerPlacement.GAME -> BuildConfig.ADMOB_BANNER_GAME_ID
        }
    }

    val interstitialAdUnitId: String
        get() = BuildConfig.ADMOB_INTERSTITIAL_ID

    val rewardedAdUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_ID

    @Volatile
    private var initialized = false

    @Volatile
    private var initializing = false

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var loadingInterstitial = false

    @Volatile
    private var loadingRewarded = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingCallbacks = mutableListOf<() -> Unit>()

    private const val INTERSTITIAL_COOLDOWN_MS = 3 * 60 * 1000L
    private var lastInterstitialShownAt = 0L

    fun requestConsentAndInitialize(
        activity: Activity,
        onComplete: (() -> Unit)? = null
    ) {
        val consentInformation =
            UserMessagingPlatform.getConsentInformation(activity)

        val parameters =
            ConsentRequestParameters.Builder().build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            parameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    initializeIfAllowed(
                        activity.applicationContext,
                        consentInformation,
                        onComplete
                    )
                }
            },
            {
                initializeIfAllowed(
                    activity.applicationContext,
                    consentInformation,
                    onComplete
                )
            }
        )
    }

    private fun initializeIfAllowed(
        context: Context,
        consentInformation: ConsentInformation,
        onComplete: (() -> Unit)?
    ) {
        if (!consentInformation.canRequestAds()) {
            onComplete?.let { mainHandler.post(it) }
            return
        }

        synchronized(this) {
            if (initialized) {
                onComplete?.let { mainHandler.post(it) }
                return
            }

            onComplete?.let { pendingCallbacks.add(it) }

            if (initializing) return
            initializing = true
        }

        Thread {
            try {
                MobileAds.initialize(
                    context,
                    InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()
                )

                synchronized(this) {
                    initialized = true
                    initializing = false
                }
            } catch (_: Exception) {
                synchronized(this) {
                    initializing = false
                }
            }

            val callbacks = synchronized(this) {
                pendingCallbacks.toList().also { pendingCallbacks.clear() }
            }

            callbacks.forEach { callback -> mainHandler.post(callback) }
        }.start()
    }

    fun isInitialized(): Boolean = initialized

    fun preloadFullscreenAds(context: Context) {
        if (!initialized) return
        loadInterstitial(context.applicationContext)
        loadRewarded(context.applicationContext)
    }

    fun loadInterstitial(context: Context) {
        if (!initialized || interstitialAd != null || loadingInterstitial) return

        synchronized(this) {
            if (interstitialAd != null || loadingInterstitial) return
            loadingInterstitial = true
        }

        val request = AdRequest.Builder(interstitialAdUnitId).build()

        InterstitialAd.load(
            request,
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    loadingInterstitial = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    loadingInterstitial = false
                }
            }
        )
    }

    fun showInterstitialIfReady(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return

        val now = SystemClock.elapsedRealtime()
        if (lastInterstitialShownAt > 0L &&
            now - lastInterstitialShownAt < INTERSTITIAL_COOLDOWN_MS
        ) {
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity.applicationContext)
            return
        }

        interstitialAd = null
        lastInterstitialShownAt = now

        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                loadInterstitial(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(
                error: FullScreenContentError
            ) {
                loadInterstitial(activity.applicationContext)
            }
        }

        try {
            ad.show(activity)
        } catch (_: Exception) {
            loadInterstitial(activity.applicationContext)
        }
    }

    fun loadRewarded(context: Context) {
        if (!initialized || rewardedAd != null || loadingRewarded) return

        synchronized(this) {
            if (rewardedAd != null || loadingRewarded) return
            loadingRewarded = true
        }

        val request = AdRequest.Builder(rewardedAdUnitId).build()

        RewardedAd.load(
            request,
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    loadingRewarded = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    loadingRewarded = false
                }
            }
        )
    }

    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val ad = rewardedAd
        if (ad == null) {
            loadRewarded(activity.applicationContext)
            onUnavailable()
            return
        }

        rewardedAd = null
        var rewardEarned = false
        var adDismissed = false
        var rewardDelivered = false
        var sessionEnded = false

        val mainHandler = Handler(Looper.getMainLooper())

        fun deliverRewardIfReady() {
            if (rewardEarned && adDismissed &&
                !rewardDelivered && !sessionEnded
            ) {
                rewardDelivered = true
                sessionEnded = true
                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        onRewardEarned()
                    }
                }
            }
        }

        fun notifyUnavailable() {
            if (!sessionEnded) {
                sessionEnded = true
                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        onUnavailable()
                    }
                }
            }
        }

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                adDismissed = true
                loadRewarded(activity.applicationContext)

                // Beri waktu singkat jika callback reward terlambat diterima.
                mainHandler.postDelayed({
                    if (rewardEarned) {
                        deliverRewardIfReady()
                    } else {
                        notifyUnavailable()
                    }
                }, 1500L)
            }

            override fun onAdFailedToShowFullScreenContent(
                error: FullScreenContentError
            ) {
                loadRewarded(activity.applicationContext)
                notifyUnavailable()
            }
        }

        try {
            ad.show(
                activity,
                object : OnUserEarnedRewardListener {
                    override fun onUserEarnedReward(
                        reward: com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
                    ) {
                        if (sessionEnded) return
                        rewardEarned = true
                        deliverRewardIfReady()
                    }
                }
            )
        } catch (_: Exception) {
            loadRewarded(activity.applicationContext)
            notifyUnavailable()
        }
    }
}
