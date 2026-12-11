package com.gopakpak.learn.ui.components

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.fillMaxWidth
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesView
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.gopakpak.learn.BuildConfig
import com.gopakpak.learn.GPLAdsManager
import java.util.concurrent.atomic.AtomicBoolean



@Composable
fun GplNativeAd(modifier: Modifier = Modifier) {
    val initialized by GPLAdsManager.initializedFlow.collectAsState()
    val adState = remember { mutableStateOf<NativeAd?>(null) }
    val active = remember { AtomicBoolean(true) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(Unit) {
        active.set(true)
        onDispose {
            active.set(false)
            adState.value?.destroy()
            adState.value = null
        }
    }

    LaunchedEffect(initialized) {
        if (!initialized || adState.value != null) return@LaunchedEffect

        val request = NativeAdRequest.Builder(
            BuildConfig.ADMOB_NATIVE_ID,
            listOf(NativeAd.NativeAdType.NATIVE)
        ).build()

        NativeAdLoader.load(request, object : NativeAdLoaderCallback {
            override fun onNativeAdLoaded(nativeAd: NativeAd) {
                mainHandler.post {
                    if (active.get()) {
                        adState.value?.destroy()
                        adState.value = nativeAd
                    } else {
                        nativeAd.destroy()
                    }
                }
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                // Gagal memuat: jangan tampilkan placeholder kosong.
            }
        })
    }

    adState.value?.let { ad ->
        AndroidView(
            factory = { viewContext ->
                createGplNativeAdView(viewContext, ad)
            },
            modifier = modifier.fillMaxWidth()
        )
    }
}

private fun createGplNativeAdView(
    context: Context,
    ad: NativeAd
): NativeAdView {
    fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun textView(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    val navy = Color.rgb(10, 27, 61)
    val cream = Color.rgb(248, 246, 237)
    val gold = Color.rgb(205, 164, 76)

    val nativeView = NativeAdView(context).apply {
        background = GradientDrawable().apply {
            setColor(cream)
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), gold)
        }
        setPadding(dp(14), dp(12), dp(14), dp(14))
    }

    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    val topRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val attribution = textView("IKLAN", 10f, navy, true)
    topRow.addView(
        attribution,
        LinearLayout.LayoutParams(0, dp(24), 1f)
    )

    val adChoices = AdChoicesView(context)
    nativeView.adChoicesView = adChoices
    topRow.addView(
        adChoices,
        LinearLayout.LayoutParams(dp(24), dp(24))
    )
    content.addView(topRow)

    val mainRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, dp(8))
    }

    val iconView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon?.drawable != null) android.view.View.VISIBLE
        else android.view.View.GONE
    }
    nativeView.iconView = iconView
    mainRow.addView(
        iconView,
        LinearLayout.LayoutParams(dp(52), dp(52)).apply {
            marginEnd = dp(12)
        }
    )

    val textColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    val headlineView = textView(ad.headline.orEmpty(), 15f, navy, true)
    nativeView.headlineView = headlineView
    textColumn.addView(headlineView)

    val advertiserView = textView(ad.advertiser.orEmpty(), 11f, navy)
    nativeView.advertiserView = advertiserView
    textColumn.addView(advertiserView)

    mainRow.addView(
        textColumn,
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    )
    content.addView(mainRow)

    val bodyView = textView(ad.body.orEmpty(), 13f, navy)
    nativeView.bodyView = bodyView
    if (!ad.body.isNullOrBlank()) {
        content.addView(bodyView)
    }

    val ctaView = textView(ad.callToAction.orEmpty(), 13f, navy, true).apply {
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            setColor(gold)
            cornerRadius = dp(10).toFloat()
        }
        setPadding(dp(16), dp(10), dp(16), dp(10))
    }
    nativeView.callToActionView = ctaView

    if (!ad.callToAction.isNullOrBlank()) {
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
        }
        content.addView(ctaView, params)
    }

    nativeView.addView(
        content,
        FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    )

    nativeView.registerNativeAd(ad, null)
    return nativeView
}
