package com.gopakpak.learn

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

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

    private val _initializedFlow = MutableStateFlow(false)
    val initializedFlow: StateFlow<Boolean> = _initializedFlow.asStateFlow()

    private val _rewardedAdReadyFlow = MutableStateFlow(false)
    val rewardedAdReadyFlow: StateFlow<Boolean> =
        _rewardedAdReadyFlow.asStateFlow()

    private val _rewardedSessionActiveFlow = MutableStateFlow(false)
    val rewardedSessionActiveFlow: StateFlow<Boolean> =
        _rewardedSessionActiveFlow.asStateFlow()

    private var rewardedPreloaderStarted = false
    private val rewardedSessionLock = Any()

    @Volatile
    internal var testAdsEnabledOverride: Boolean? = null

    fun isAdsServingEnabled(): Boolean =
        (testAdsEnabledOverride ?: BuildConfig.ADMOB_ADS_ENABLED) &&
            !BuildConfig.ADMOB_SCREENSHOT_MODE

    @Volatile
    private var initialized = false

    @Volatile
    private var initializing = false

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var loadingInterstitial = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val initExecutor = Executors.newSingleThreadExecutor()
    private val consentInFlight = AtomicBoolean(false)
    private val pendingConsentCallbacks = mutableListOf<() -> Unit>()
    private val pendingCallbacks = mutableListOf<() -> Unit>()

    private const val INTERSTITIAL_COOLDOWN_MS = 3 * 60 * 1000L
    private const val INTERSTITIAL_PREFS = "gpl_interstitial_cooldown"
    private const val KEY_LAST_INTERSTITIAL_SHOWN = "last_shown_at"

    @Volatile
    private var lastInterstitialShownAt = 0L

    fun requestConsentAndInitialize(
        activity: Activity,
        onComplete: (() -> Unit)? = null
    ) {
        if (!isAdsServingEnabled()) {
            onComplete?.let { mainHandler.post(it) }
            return
        }

        if (initialized) {
            onComplete?.let { mainHandler.post(it) }
            return
        }

        if (onComplete != null) {
            synchronized(pendingConsentCallbacks) {
                pendingConsentCallbacks.add(onComplete)
            }
        }

        if (!consentInFlight.compareAndSet(false, true)) {
            return
        }

        val appContext = activity.applicationContext
        val activityRef = WeakReference(activity)
        val consentInformation =
            UserMessagingPlatform.getConsentInformation(appContext)

        if (activity.isFinishing || activity.isDestroyed) {
            consentInFlight.set(false)
            drainConsentCallbacksAndInitialize(appContext, consentInformation)
            return
        }

        val parameters =
            ConsentRequestParameters.Builder().build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            parameters,
            {
                val currentActivity = activityRef.get()
                if (currentActivity == null || currentActivity.isFinishing || currentActivity.isDestroyed) {
                    consentInFlight.set(false)
                    drainConsentCallbacksAndInitialize(appContext, consentInformation)
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(currentActivity) {
                    consentInFlight.set(false)
                    drainConsentCallbacksAndInitialize(appContext, consentInformation)
                }
            },
            {
                consentInFlight.set(false)
                drainConsentCallbacksAndInitialize(appContext, consentInformation)
            }
        )
    }

    private fun drainConsentCallbacksAndInitialize(
        context: Context,
        consentInformation: ConsentInformation
    ) {
        val callbacks = synchronized(pendingConsentCallbacks) {
            pendingConsentCallbacks.toList().also { pendingConsentCallbacks.clear() }
        }
        val combinedCallback: (() -> Unit)? = if (callbacks.isEmpty()) {
            null
        } else {
            { callbacks.forEach { it() } }
        }
        initializeIfAllowed(context.applicationContext, consentInformation, combinedCallback)
    }

    private fun initializeIfAllowed(
        context: Context,
        consentInformation: ConsentInformation,
        onComplete: (() -> Unit)?
    ) {
        if (!isAdsServingEnabled() || !consentInformation.canRequestAds()) {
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

        initExecutor.execute {
            try {
                MobileAds.initialize(
                    context,
                    InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()
                )

                synchronized(this) {
                    initialized = true
                    initializing = false
                }
                _initializedFlow.value = true
            } catch (_: Exception) {
                synchronized(this) {
                    initializing = false
                }
            }

            val callbacks = synchronized(this) {
                pendingCallbacks.toList().also { pendingCallbacks.clear() }
            }

            callbacks.forEach { callback -> mainHandler.post(callback) }
        }
    }

    fun isInitialized(): Boolean = initialized

    fun preloadFullscreenAds(context: Context) {
        if (!isAdsServingEnabled() || !initialized) return
        loadInterstitial(context.applicationContext)
        startRewardedPreloader(context.applicationContext)
    }

    fun loadInterstitial(context: Context) {
        if (
            !isAdsServingEnabled() ||
            interstitialAdUnitId.isBlank() ||
            !initialized ||
            interstitialAd != null ||
            loadingInterstitial
        ) return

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
        if (!isAdsServingEnabled()) return
        if (activity.isFinishing || activity.isDestroyed) return

        val appContext = activity.applicationContext
        val preferences = appContext.getSharedPreferences(
            INTERSTITIAL_PREFS,
            Context.MODE_PRIVATE
        )

        val lastShownAt = preferences.getLong(
            KEY_LAST_INTERSTITIAL_SHOWN,
            lastInterstitialShownAt
        )
        lastInterstitialShownAt = lastShownAt

        val now = System.currentTimeMillis()
        if (lastShownAt > 0L &&
            (now < lastShownAt ||
                now - lastShownAt < INTERSTITIAL_COOLDOWN_MS)
        ) {
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity.applicationContext)
            return
        }

        interstitialAd = null

        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                val shownAt = System.currentTimeMillis()
                lastInterstitialShownAt = shownAt
                preferences.edit {
                    putLong(KEY_LAST_INTERSTITIAL_SHOWN, shownAt)
                }
            }

            override fun onAdDismissedFullScreenContent() {
                ad.adEventCallback = null
                loadInterstitial(appContext)
            }

            override fun onAdFailedToShowFullScreenContent(
                error: FullScreenContentError
            ) {
                ad.adEventCallback = null
                loadInterstitial(appContext)
            }
        }

        try {
            ad.show(activity)
        } catch (_: Exception) {
            ad.adEventCallback = null
            loadInterstitial(appContext)
        }
    }

    fun startRewardedPreloader(context: Context) {
        if (!isAdsServingEnabled() || rewardedAdUnitId.isBlank() || !initialized) return

        synchronized(rewardedSessionLock) {
            if (rewardedPreloaderStarted) {
                _rewardedAdReadyFlow.value =
                    RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
                return
            }
            rewardedPreloaderStarted = true
        }

        val request = AdRequest.Builder(rewardedAdUnitId).build()
        val configuration = PreloadConfiguration(request, 1)

        val started = RewardedAdPreloader.start(
            rewardedAdUnitId,
            configuration,
            object : PreloadCallback {
                override fun onAdPreloaded(
                    adUnitId: String,
                    responseInfo: com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
                ) {
                    _rewardedAdReadyFlow.value =
                        RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
                }

                override fun onAdsExhausted(adUnitId: String) {
                    _rewardedAdReadyFlow.value = false
                }

                override fun onAdFailedToPreload(
                    adUnitId: String,
                    error: LoadAdError
                ) {
                    _rewardedAdReadyFlow.value = false
                }
            }
        )

        if (!started) {
            synchronized(rewardedSessionLock) {
                rewardedPreloaderStarted = false
            }
            _rewardedAdReadyFlow.value = false
        } else {
            _rewardedAdReadyFlow.value =
                RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
        }
    }

    // Kompatibilitas untuk pemanggil lama selama migrasi layar.
    fun loadRewarded(context: Context) {
        startRewardedPreloader(context.applicationContext)
    }

    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (!isAdsServingEnabled() || activity.isFinishing || activity.isDestroyed) {
            mainHandler.post(onUnavailable)
            return
        }

        val ad = synchronized(rewardedSessionLock) {
            if (_rewardedSessionActiveFlow.value) {
                null
            } else if (!initialized ||
                !RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
            ) {
                null
            } else {
                val polled = RewardedAdPreloader.pollAd(rewardedAdUnitId)
                if (polled != null) {
                    _rewardedSessionActiveFlow.value = true
                    _rewardedAdReadyFlow.value =
                        RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
                }
                polled
            }
        }

        if (ad == null) {
            _rewardedAdReadyFlow.value =
                RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
            startRewardedPreloader(activity.applicationContext)
            mainHandler.post(onUnavailable)
            return
        }

        val rewardDelivered = AtomicBoolean(false)
        val sessionEnded = AtomicBoolean(false)

        fun finishSession() {
            if (!sessionEnded.compareAndSet(false, true)) return

            synchronized(rewardedSessionLock) {
                _rewardedSessionActiveFlow.value = false
                _rewardedAdReadyFlow.value =
                    RewardedAdPreloader.isAdAvailable(rewardedAdUnitId)
            }
        }

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                ad.adEventCallback = null
                finishSession()
            }

            override fun onAdFailedToShowFullScreenContent(
                error: FullScreenContentError
            ) {
                ad.adEventCallback = null
                finishSession()
                mainHandler.post(onUnavailable)
            }
        }

        try {
            ad.show(
                activity,
                object : OnUserEarnedRewardListener {
                    override fun onUserEarnedReward(
                        reward: com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
                    ) {
                        if (rewardDelivered.compareAndSet(false, true)) {
                            // Reward diberikan tepat saat callback SDK diterima.
                            // Tidak bergantung pada Activity masih aktif atau belum.
                            mainHandler.post(onRewardEarned)
                        }
                    }
                }
            )
        } catch (_: Exception) {
            ad.adEventCallback = null
            finishSession()
            mainHandler.post(onUnavailable)
        }
    }

}
