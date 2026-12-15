package com.gopakpak.learn.ui.components

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesView
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.VideoOptions
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.gopakpak.learn.BuildConfig
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.ui.theme.GplSemanticColors
import com.gopakpak.learn.ui.theme.LocalGplColors
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private class NativeAdHolder(
    val ad: NativeAd,
    val viewAttached: AtomicBoolean = AtomicBoolean(false),
    val destroyed: AtomicBoolean = AtomicBoolean(false)
)

@Composable
fun GplNativeAd(modifier: Modifier = Modifier) {
    val gplColors = LocalGplColors.current
    val initialized by GPLAdsManager.initializedFlow.collectAsState()
    val adState = remember { mutableStateOf<NativeAdHolder?>(null) }
    val active = remember { AtomicBoolean(true) }
    val loading = remember { AtomicBoolean(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(Unit) {
        active.set(true)
        onDispose {
            active.set(false)
            loading.set(false)
            mainHandler.removeCallbacksAndMessages(null)
            val current = adState.value
            adState.value = null
            if (current != null && !current.viewAttached.get() && current.destroyed.compareAndSet(false, true)) {
                runCatching { current.ad.destroy() }
            }
        }
    }

    val adsEnabled = GPLAdsManager.isAdsServingEnabled()

    LaunchedEffect(initialized, adsEnabled) {
        if (
            !adsEnabled ||
            BuildConfig.ADMOB_NATIVE_ID.isBlank() ||
            !initialized ||
            adState.value != null ||
            !loading.compareAndSet(false, true)
        ) {
            return@LaunchedEffect
        }

        val request = NativeAdRequest.Builder(
            BuildConfig.ADMOB_NATIVE_ID,
            listOf(NativeAd.NativeAdType.NATIVE)
        )
            .setMediaAspectRatio(NativeAd.NativeMediaAspectRatio.LANDSCAPE)
            .setVideoOptions(
                VideoOptions.Builder()
                    .setStartMuted(true)
                    .setCustomControlsRequested(false)
                    .build()
            )
            .build()

        NativeAdLoader.load(request, object : NativeAdLoaderCallback {
            override fun onNativeAdLoaded(nativeAd: NativeAd) {
                mainHandler.post {
                    loading.set(false)
                    if (active.get()) {
                        val previous = adState.value
                        adState.value = NativeAdHolder(nativeAd)
                        if (previous != null && !previous.viewAttached.get() && previous.destroyed.compareAndSet(false, true)) {
                            runCatching { previous.ad.destroy() }
                        }
                    } else {
                        runCatching { nativeAd.destroy() }
                    }
                }
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                mainHandler.post {
                    if (active.get()) {
                        loading.set(false)
                    }
                }
                // Gagal memuat: jangan tampilkan placeholder kosong.
            }
        })
    }

    if (adsEnabled) {
        adState.value?.let { holder ->
            key(holder.ad) {
                AndroidView(
                    factory = { viewContext ->
                        holder.viewAttached.set(true)
                        createGplNativeAdView(viewContext, holder.ad, gplColors)
                    },
                update = { view ->
                    applyNativeAdTheme(view, gplColors)
                },
                onRelease = { view ->
                    runCatching { view.destroy() }
                    if (holder.destroyed.compareAndSet(false, true)) {
                        runCatching { holder.ad.destroy() }
                    }
                },
                    modifier = modifier.fillMaxWidth()
                )
            }
        }
    }
}

private class NativeAdThemeRefs(
    val attribution: TextView,
    val headline: TextView,
    val advertiser: TextView,
    val starRating: TextView,
    val store: TextView,
    val price: TextView,
    val body: TextView,
    val cta: TextView
)

private fun dpToPx(context: Context, value: Int): Int =
    (value * context.resources.displayMetrics.density).toInt()

private fun createGplNativeAdView(
    context: Context,
    ad: NativeAd,
    colors: GplSemanticColors
): NativeAdView {
    fun dp(value: Int): Int = dpToPx(context, value)

    fun textView(
        text: String,
        sizeSp: Float,
        bold: Boolean = false
    ) = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    val nativeView = NativeAdView(context).apply {
        setPadding(dp(14), dp(12), dp(14), dp(14))
    }

    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    val topRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    val attribution = textView("IKLAN", 10f, true).apply {
        setPadding(dp(8), dp(3), dp(8), dp(3))
    }
    val topSpacer = View(context)
    topRow.addView(
        attribution,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    )
    topRow.addView(
        topSpacer,
        LinearLayout.LayoutParams(0, 1, 1f)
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
        setPadding(0, dp(10), 0, dp(6))
    }

    val iconDrawable = ad.icon?.drawable
    val iconView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setImageDrawable(iconDrawable)
        visibility = if (iconDrawable != null) View.VISIBLE else View.GONE
    }
    nativeView.iconView = iconView
    mainRow.addView(
        iconView,
        LinearLayout.LayoutParams(dp(50), dp(50)).apply {
            marginEnd = dp(12)
        }
    )

    val textColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    val headlineView = textView(ad.headline.orEmpty(), 15.5f, true)
    nativeView.headlineView = headlineView
    textColumn.addView(headlineView)

    val advertiserText = ad.advertiser.orEmpty()
    val advertiserView = textView(advertiserText, 12f).apply {
        visibility = if (advertiserText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.advertiserView = advertiserView
    textColumn.addView(advertiserView)

    val metaRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val starValue = ad.starRating
    val starText = if (starValue != null && starValue > 0.0) {
        String.format(Locale.US, "★ %.1f", starValue)
    } else {
        ""
    }
    val starRatingView = textView(starText, 11.5f, true).apply {
        visibility = if (starText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.starRatingView = starRatingView
    metaRow.addView(
        starRatingView,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8) }
    )

    val storeText = ad.store.orEmpty()
    val storeView = textView(storeText, 11.5f).apply {
        visibility = if (storeText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.storeView = storeView
    metaRow.addView(
        storeView,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8) }
    )

    val priceText = ad.price.orEmpty()
    val priceView = textView(priceText, 11.5f, true).apply {
        visibility = if (priceText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.priceView = priceView
    metaRow.addView(priceView)

    val hasMeta = starText.isNotBlank() || storeText.isNotBlank() || priceText.isNotBlank()
    metaRow.visibility = if (hasMeta) View.VISIBLE else View.GONE
    if (hasMeta) {
        textColumn.addView(
            metaRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        )
    }

    mainRow.addView(
        textColumn,
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    )
    content.addView(mainRow)

    val mediaContent = ad.mediaContent
    val hasMedia = mediaContent != null && (
        mediaContent.hasVideoContent ||
            mediaContent.mainImage != null ||
            mediaContent.aspectRatio > 0f ||
            ad.image?.drawable != null
        )

    val mediaView = MediaView(context).apply {
        imageScaleType = ImageView.ScaleType.CENTER_CROP
        if (mediaContent != null) {
            this.mediaContent = mediaContent
        }
        visibility = if (hasMedia) View.VISIBLE else View.GONE
    }

    if (hasMedia) {
        val ratio = mediaContent?.aspectRatio ?: 16f / 9f
        val mediaHeightDp = if (ratio > 0f) {
            (280f / ratio).toInt().coerceIn(150, 230)
        } else {
            180
        }
        content.addView(
            mediaView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(mediaHeightDp)
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(8)
            }
        )
    }

    val bodyText = ad.body.orEmpty()
    val bodyView = textView(bodyText, 13f).apply {
        visibility = if (bodyText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.bodyView = bodyView
    content.addView(bodyView)

    val ctaText = ad.callToAction.orEmpty()
    val ctaView = textView(ctaText, 13.5f, true).apply {
        gravity = Gravity.CENTER
        minHeight = dp(48)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        visibility = if (ctaText.isNotBlank()) View.VISIBLE else View.GONE
    }
    nativeView.callToActionView = ctaView

    content.addView(
        ctaView,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
        }
    )

    nativeView.addView(
        content,
        FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    )

    nativeView.tag = NativeAdThemeRefs(
        attribution = attribution,
        headline = headlineView,
        advertiser = advertiserView,
        starRating = starRatingView,
        store = storeView,
        price = priceView,
        body = bodyView,
        cta = ctaView
    )
    applyNativeAdTheme(nativeView, colors)

    nativeView.registerNativeAd(ad, if (hasMedia) mediaView else null)
    return nativeView
}

private fun applyNativeAdTheme(
    nativeView: NativeAdView,
    colors: GplSemanticColors
) {
    val context = nativeView.context
    val surfaceColor = colors.surface.toArgb()
    val borderColor = colors.border.toArgb()
    val goldSoftColor = colors.goldSoft.toArgb()
    val onGoldSoftColor = colors.onGoldSoft.toArgb()
    val textPrimaryColor = colors.textPrimary.toArgb()
    val textSecondaryColor = colors.textSecondary.toArgb()
    val accentColor = colors.brandAccent.toArgb()
    val actionBgColor = colors.actionContainer.toArgb()
    val onActionColor = colors.onActionContainer.toArgb()

    nativeView.background = GradientDrawable().apply {
        setColor(surfaceColor)
        cornerRadius = dpToPx(context, 16).toFloat()
        setStroke(dpToPx(context, 1), borderColor)
    }

    val refs = nativeView.tag as? NativeAdThemeRefs ?: return
    refs.attribution.background = GradientDrawable().apply {
        setColor(goldSoftColor)
        cornerRadius = dpToPx(context, 6).toFloat()
    }
    refs.attribution.setTextColor(onGoldSoftColor)
    refs.headline.setTextColor(textPrimaryColor)
    refs.advertiser.setTextColor(textSecondaryColor)
    refs.starRating.setTextColor(accentColor)
    refs.store.setTextColor(textSecondaryColor)
    refs.price.setTextColor(textPrimaryColor)
    refs.body.setTextColor(textSecondaryColor)
    refs.cta.background = GradientDrawable().apply {
        setColor(actionBgColor)
        cornerRadius = dpToPx(context, 12).toFloat()
    }
    refs.cta.setTextColor(onActionColor)
}
