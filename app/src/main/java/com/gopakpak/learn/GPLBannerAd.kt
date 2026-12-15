package com.gopakpak.learn

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.os.HandlerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import java.lang.ref.WeakReference
import java.util.IdentityHashMap

object GPLBannerAd {

    private class BannerState(
        activity: Activity,
        val container: FrameLayout,
        val adUnitId: String,
        val lifecycleOwner: LifecycleOwner
    ) {
        val activityRef = WeakReference(activity)
        var lastRequestedWidthDp = 0
        var isLoading = false
        var loadedAd: BannerAd? = null
        lateinit var layoutListener: View.OnLayoutChangeListener
        lateinit var lifecycleObserver: DefaultLifecycleObserver
    }

    private val states = IdentityHashMap<FrameLayout, BannerState>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun postForState(state: BannerState, action: () -> Unit) {
        HandlerCompat.postDelayed(mainHandler, Runnable { action() }, state, 0L)
    }

    fun load(
        activity: Activity,
        container: FrameLayout,
        adUnitId: String,
        lifecycleOwner: LifecycleOwner
    ) {
        states[container]?.let { oldState ->
            destroyState(container, oldState)
        }

        container.removeAllViews()

        if (
            !GPLAdsManager.isAdsServingEnabled() ||
            adUnitId.isBlank() ||
            !GPLAdsManager.isInitialized() ||
            lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED
        ) {
            container.visibility = View.GONE
            return
        }

        container.visibility = View.INVISIBLE

        val state = BannerState(
            activity,
            container,
            adUnitId,
            lifecycleOwner
        )

        state.layoutListener = View.OnLayoutChangeListener {
                _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) {
                requestForCurrentWidth(state)
            }
        }

        state.lifecycleObserver = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                destroyState(container, state)
            }
        }

        states[container] = state
        container.addOnLayoutChangeListener(state.layoutListener)
        lifecycleOwner.lifecycle.addObserver(state.lifecycleObserver)

        postForState(state) {
            requestForCurrentWidth(state)
        }
    }

    fun destroy(container: FrameLayout) {
        val existing = states[container]
        if (existing != null) {
            destroyState(container, existing)
        } else {
            container.removeAllViews()
            container.visibility = View.GONE
        }
    }

    private fun destroyState(
        container: FrameLayout,
        state: BannerState
    ) {
        if (states[container] !== state) return

        states.remove(container)
        mainHandler.removeCallbacksAndMessages(state)
        container.removeOnLayoutChangeListener(state.layoutListener)
        state.lifecycleOwner.lifecycle.removeObserver(state.lifecycleObserver)

        state.loadedAd?.let { ad ->
            container.removeAllViews()
            ad.destroy()
            state.loadedAd = null
        }

        state.isLoading = false
        container.removeAllViews()
        container.visibility = View.GONE
    }

    private fun requestForCurrentWidth(state: BannerState) {
        val activity = state.activityRef.get()
        val container = state.container

        if (
            !GPLAdsManager.isAdsServingEnabled() ||
            activity == null ||
            states[container] !== state ||
            state.lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED ||
            activity.isFinishing ||
            activity.isDestroyed ||
            !container.isAttachedToWindow
        ) return

        val density = activity.resources.displayMetrics.density
        if (density <= 0f) return

        val availableWidthPx =
            container.width - container.paddingLeft - container.paddingRight

        if (availableWidthPx <= 0) return

        val widthDp = (availableWidthPx / density).toInt().coerceAtLeast(1)

        if (state.isLoading || widthDp == state.lastRequestedWidthDp) return

        state.loadedAd?.let { oldAd ->
            container.removeAllViews()
            oldAd.destroy()
            state.loadedAd = null
        }

        state.lastRequestedWidthDp = widthDp
        state.isLoading = true
        container.visibility = View.INVISIBLE

        val adSize =
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                activity,
                widthDp
            )

        val request = BannerAdRequest.Builder(
            state.adUnitId,
            adSize
        ).build()

        BannerAd.load(request, object : AdLoadCallback<BannerAd> {

            override fun onAdLoaded(ad: BannerAd) {
                postForState(state) {
                    state.isLoading = false

                    if (
                        states[container] !== state ||
                        state.lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED ||
                        activity.isFinishing ||
                        activity.isDestroyed ||
                        !container.isAttachedToWindow
                    ) {
                        ad.destroy()
                        return@postForState
                    }

                    val currentWidthDp =
                        (
                            (container.width - container.paddingLeft - container.paddingRight) /
                                density
                        ).toInt().coerceAtLeast(1)

                    if (currentWidthDp != state.lastRequestedWidthDp) {
                        ad.destroy()
                        requestForCurrentWidth(state)
                        return@postForState
                    }

                    container.removeAllViews()
                    state.loadedAd = ad

                    container.addView(
                        ad.getView(activity),
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    )

                    container.visibility = View.VISIBLE
                }
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                postForState(state) {
                    state.isLoading = false

                    if (
                        states[container] !== state ||
                        state.lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED ||
                        activity.isFinishing ||
                        activity.isDestroyed
                    ) return@postForState

                    val currentWidthDp =
                        (
                            (container.width - container.paddingLeft - container.paddingRight) /
                                density
                        ).toInt().coerceAtLeast(1)

                    if (currentWidthDp != state.lastRequestedWidthDp) {
                        requestForCurrentWidth(state)
                    } else {
                        container.removeAllViews()
                        container.visibility = View.GONE
                    }
                }
            }
        })
    }
}
