
package com.liquidcaller.app.ads

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import com.facebook.shimmer.Shimmer
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.liquidcaller.app.R

object AdManager {

    private const val TAG = "LiquidCallerAds"

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false
    private var interstitialAdEnabledKey: String? = null
    private var interstitialLoadingEnabledKey: String? = null

    // Template Interstitial Ad
    private var templateInterstitialAd: InterstitialAd? = null
    private var isTemplateInterstitialLoading = false

    // ---------------- BANNER AD ----------------

    fun loadBanner(
        activity: Activity,
        container: FrameLayout,
        onAdFinished: (Boolean) -> Unit = {}
    ) {
        var callbackCalled = false

        fun finishCallback(success: Boolean) {
            if (!callbackCalled) {
                callbackCalled = true
                onAdFinished(success)
            }
        }

        if (activity.isFinishing || activity.isDestroyed) {
            finishCallback(false)
            return
        }

        if (!RemoteConfigManager.isAdEnabled(
                RemoteConfigManager.Keys.SPLASH_BANNER_ENABLED
            )
        ) {
            container.removeAllViews()
            container.visibility = View.GONE
            Log.d(TAG, "Splash banner disabled by Remote Config")
            finishCallback(false)
            return
        }

        container.removeAllViews()
        container.visibility = View.GONE

        container.post {
            if (activity.isFinishing || activity.isDestroyed) {
                finishCallback(false)
                return@post
            }

            val displayMetrics = activity.resources.displayMetrics

            val availableWidthPx = if (container.width > 0) {
                container.width
            } else {
                displayMetrics.widthPixels
            }

            val widthDp =
                (availableWidthPx / displayMetrics.density).toInt()

            if (widthDp <= 0) {
                finishCallback(false)
                return@post
            }

            val adSize =
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    activity,
                    widthDp
                )

            val adHeightPx = adSize.getHeightInPixels(activity)

            if (adHeightPx <= 0) {
                finishCallback(false)
                return@post
            }

            container.layoutParams =
                container.layoutParams.apply {
                    height = adHeightPx
                }

            container.visibility = View.VISIBLE

            val shimmer = ShimmerFrameLayout(activity).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    adHeightPx
                )

                setShimmer(
                    Shimmer.AlphaHighlightBuilder()
                        .setDuration(1200)
                        .setBaseAlpha(0.7f)
                        .setHighlightAlpha(1f)
                        .setDirection(Shimmer.Direction.LEFT_TO_RIGHT)
                        .setAutoStart(true)
                        .build()
                )

                val placeholder = View(activity).apply {
                    background = GradientDrawable().apply {
                        setColor(
                            ContextCompat.getColor(
                                activity,
                                R.color.card_background_alt
                            )
                        )
                        cornerRadius = 12f * displayMetrics.density
                    }
                }

                addView(
                    placeholder,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }

            container.addView(shimmer)
            shimmer.startShimmer()

            val adView = AdView(activity).apply {
                adUnitId = activity.getString(R.string.admob_banner_id)
                setAdSize(adSize)

                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    adHeightPx
                )
            }

            adView.adListener = object : AdListener() {

                override fun onAdLoaded() {
                    if (activity.isFinishing || activity.isDestroyed) {
                        adView.destroy()
                        finishCallback(false)
                        return
                    }

                    shimmer.stopShimmer()
                    container.removeAllViews()
                    container.addView(adView)
                    container.visibility = View.VISIBLE

                    finishCallback(true)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    shimmer.stopShimmer()
                    adView.destroy()

                    container.removeAllViews()
                    container.visibility = View.GONE

                    Log.e(
                        TAG,
                        "Banner failed: ${error.code} - ${error.message}"
                    )

                    finishCallback(false)
                }
            }

            adView.loadAd(AdRequest.Builder().build())
        }
    }

    // ---------------- TEMPLATE INTERSTITIAL AD ----------------

    fun loadTemplateInterstitial(activity: Activity) {

        Log.d(TAG, "TEMPLATE AD: Load function called")

        if (activity.isFinishing || activity.isDestroyed) {
            Log.e(TAG, "TEMPLATE AD: Activity unavailable")
            return
        }

        if (!RemoteConfigManager.isAdEnabled(
                RemoteConfigManager.Keys.TEMPLATE_INTERSTITIAL_ENABLED
            )
        ) {
            templateInterstitialAd = null
            isTemplateInterstitialLoading = false

            Log.d(TAG, "TEMPLATE AD: Disabled by Remote Config")
            return
        }

        if (templateInterstitialAd != null) {
            Log.d(TAG, "TEMPLATE AD: Already loaded")
            return
        }

        if (isTemplateInterstitialLoading) {
            Log.d(TAG, "TEMPLATE AD: Already loading")
            return
        }

        isTemplateInterstitialLoading = true

        val adUnitId = activity.getString(R.string.template_interstitial)

        Log.d(TAG, "TEMPLATE AD: Request started")
        Log.d(TAG, "TEMPLATE AD: Ad Unit ID = $adUnitId")

        InterstitialAd.load(
            activity,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {

                    isTemplateInterstitialLoading = false

                    if (activity.isFinishing || activity.isDestroyed) {
                        Log.e(TAG, "TEMPLATE AD: Activity destroyed after loading")
                        return
                    }

                    if (!RemoteConfigManager.isAdEnabled(
                            RemoteConfigManager.Keys.TEMPLATE_INTERSTITIAL_ENABLED
                        )
                    ) {
                        ad.fullScreenContentCallback =
                            object : FullScreenContentCallback() {}
                        Log.d(TAG, "TEMPLATE AD: Disabled after loading")
                        return
                    }

                    templateInterstitialAd = ad

                    Log.d(TAG, "TEMPLATE AD: LOAD SUCCESSFUL")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {

                    isTemplateInterstitialLoading = false
                    templateInterstitialAd = null

                    Log.e(
                        TAG,
                        "TEMPLATE AD LOAD FAILED: Code=${error.code}, Domain=${error.domain}, Message=${error.message}"
                    )
                }
            }
        )
    }

    fun showTemplateInterstitial(
        activity: Activity,
        onAdFinished: () -> Unit
    ) {

        Log.d(TAG, "TEMPLATE AD: Show function called")

        if (activity.isFinishing || activity.isDestroyed) {
            onAdFinished()
            return
        }

        if (!RemoteConfigManager.isAdEnabled(
                RemoteConfigManager.Keys.TEMPLATE_INTERSTITIAL_ENABLED
            )
        ) {
            templateInterstitialAd = null
            Log.d(TAG, "TEMPLATE AD: Disabled. Skipping.")
            onAdFinished()
            return
        }

        val ad = templateInterstitialAd

        if (ad == null) {

            Log.e(TAG, "TEMPLATE AD: NOT READY - Cannot show")

            onAdFinished()
            return
        }

        templateInterstitialAd = null

        var callbackCalled = false

        fun finishAd() {
            if (callbackCalled) return

            callbackCalled = true

            Log.d(TAG, "TEMPLATE AD: Finished. Loading next ad.")

            onAdFinished()
        }

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "TEMPLATE AD: DISPLAYED SUCCESSFULLY")
                }

                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "TEMPLATE AD: DISMISSED")
                    finishAd()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {

                    Log.e(
                        TAG,
                        "TEMPLATE AD SHOW FAILED: ${error.message}"
                    )

                    finishAd()
                }
            }

        try {
            ad.show(activity)
        } catch (exception: Exception) {

            Log.e(TAG, "TEMPLATE AD SHOW EXCEPTION", exception)

            finishAd()
        }
    }

    // ---------------- NORMAL INTERSTITIAL AD ----------------

    private fun getInterstitialEnabledKey(adUnitId: Int): String {
        return if (adUnitId == R.string.admob_onboarding_interstitial_id) {
            RemoteConfigManager.Keys.ONBOARDING_INTERSTITIAL_ENABLED
        } else {
            RemoteConfigManager.Keys.SPLASH_INTERSTITIAL_ENABLED
        }
    }

    fun loadInterstitial(
        activity: Activity,
        adUnitId: Int = R.string.admob_interstitial_id
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val enabledKey = getInterstitialEnabledKey(adUnitId)

        if (!RemoteConfigManager.isAdEnabled(enabledKey)) {
            if (interstitialAdEnabledKey == enabledKey) {
                interstitialAd = null
                interstitialAdEnabledKey = null
            }

            Log.d(TAG, "Interstitial disabled: $enabledKey")
            return
        }

        if (interstitialAd != null) {
            if (interstitialAdEnabledKey == enabledKey) {
                return
            }

            Log.d(TAG, "Different Interstitial requested. Clearing old cache.")
            interstitialAd = null
            interstitialAdEnabledKey = null
        }

        if (isInterstitialLoading) {
            if (interstitialLoadingEnabledKey == enabledKey) {
                return
            }

            Log.d(
                TAG,
                "Another Interstitial request is already loading: $interstitialLoadingEnabledKey"
            )
            return
        }

        isInterstitialLoading = true
        interstitialLoadingEnabledKey = enabledKey

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            activity,
            activity.getString(adUnitId),
            adRequest,
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    isInterstitialLoading = false
                    interstitialLoadingEnabledKey = null

                    if (activity.isFinishing || activity.isDestroyed) {
                        return
                    }

                    if (!RemoteConfigManager.isAdEnabled(enabledKey)) {
                        Log.d(TAG, "Interstitial disabled after loading: $enabledKey")
                        return
                    }

                    interstitialAd = ad
                    interstitialAdEnabledKey = enabledKey

                    Log.d(
                        TAG,
                        "Interstitial loaded successfully: $enabledKey"
                    )
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isInterstitialLoading = false
                    interstitialLoadingEnabledKey = null
                    interstitialAd = null
                    interstitialAdEnabledKey = null

                    Log.e(
                        TAG,
                        "Interstitial failed: ${error.code} - ${error.message}"
                    )
                }
            }
        )
    }

    fun showInterstitial(
        activity: Activity,
        onAdFinished: (Boolean) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onAdFinished(false)
            return
        }

        val enabledKey = interstitialAdEnabledKey

        if (
            enabledKey == null ||
            !RemoteConfigManager.isAdEnabled(enabledKey)
        ) {
            interstitialAd = null
            interstitialAdEnabledKey = null

            Log.d(TAG, "Interstitial disabled or not ready. Skipping.")
            onAdFinished(false)
            return
        }

        val ad = interstitialAd

        if (ad == null) {
            Log.d(TAG, "Interstitial not ready. Skipping ad.")
            onAdFinished(false)
            return
        }

        interstitialAd = null
        interstitialAdEnabledKey = null

        var callbackCalled = false

        fun finishCallback(success: Boolean) {
            if (!callbackCalled) {
                callbackCalled = true
                onAdFinished(success)
            }
        }

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial displayed")
                }

                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Interstitial dismissed")
                    finishCallback(true)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.e(
                        TAG,
                        "Interstitial show failed: ${error.message}"
                    )

                    finishCallback(false)
                }
            }

        try {
            ad.show(activity)
        } catch (exception: Exception) {
            Log.e(TAG, "Unable to show Interstitial", exception)
            finishCallback(false)
        }
    }

    // ---------------- NATIVE AD ----------------

    fun loadNativeAd(
        activity: Activity,
        container: FrameLayout,
        adUnitId: Int
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val enabledKey = when (adUnitId) {
            R.string.admob_onboarding_native_1_id ->
                RemoteConfigManager.Keys.ONBOARDING_NATIVE_1_ENABLED

            R.string.admob_onboarding_native_4_id ->
                RemoteConfigManager.Keys.ONBOARDING_NATIVE_4_ENABLED

            R.string.admob_contacts_native_id ->
                RemoteConfigManager.Keys.CONTACTS_NATIVE_ENABLED

            R.string.admob_incoming_call_native_id ->
                RemoteConfigManager.Keys.SETTINGS_INCOMING_NATIVE_ENABLED

            else -> null
        }

        if (
            enabledKey != null &&
            !RemoteConfigManager.isAdEnabled(enabledKey)
        ) {
            destroyNativeAd(container)
            Log.d(TAG, "Native Ad disabled: $enabledKey")
            return
        }

        // Prevent duplicate requests for the same container.
        if (container.tag != null) return

        val requestToken = Any()
        container.tag = requestToken

        container.removeAllViews()
        container.visibility = View.VISIBLE

        val shimmer = activity.layoutInflater.inflate(
            R.layout.layout_shimmer_native_medium,
            container,
            false
        ) as ShimmerFrameLayout

        container.addView(shimmer)
        shimmer.startShimmer()

        val adLoader = AdLoader.Builder(
            activity,
            activity.getString(adUnitId)
        )
            .forNativeAd { nativeAd ->

                if (
                    activity.isFinishing ||
                    activity.isDestroyed ||
                    container.tag !== requestToken
                ) {
                    nativeAd.destroy()
                    return@forNativeAd
                }

                if (
                    enabledKey != null &&
                    !RemoteConfigManager.isAdEnabled(enabledKey)
                ) {
                    nativeAd.destroy()
                    destroyNativeAd(container)
                    Log.d(TAG, "Native Ad disabled while loading: $enabledKey")
                    return@forNativeAd
                }

                shimmer.stopShimmer()
                container.removeAllViews()

                val adView = activity.layoutInflater.inflate(
                    R.layout.custom_native_admob_medium,
                    container,
                    false
                ) as NativeAdView

                populateNativeAdView(nativeAd, adView)

                container.addView(adView)
                container.tag = nativeAd
                container.visibility = View.VISIBLE
            }
            .withNativeAdOptions(
                NativeAdOptions.Builder().build()
            )
            .withAdListener(
                object : AdListener() {

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (container.tag !== requestToken) return

                        shimmer.stopShimmer()
                        container.removeAllViews()
                        container.visibility = View.GONE
                        container.tag = null

                        Log.e(
                            TAG,
                            "Native failed: ${error.code} - ${error.message}"
                        )
                    }
                }
            )
            .build()

        adLoader.loadAd(AdRequest.Builder().build())
    }

    // ---------------- FULL SCREEN NATIVE AD ----------------

    fun loadFullScreenNativeAd(
        activity: Activity,
        container: FrameLayout,
        onAdClosed: () -> Unit
    ) {
        Log.d("FullNativeDebug", "1. loadFullScreenNativeAd() CALLED")

        Log.d(
            "FullNativeDebug",
            "Activity finishing=${activity.isFinishing}, destroyed=${activity.isDestroyed}"
        )

        if (activity.isFinishing || activity.isDestroyed) {
            Log.e("FullNativeDebug", "Activity is not available")
            onAdClosed()
            return
        }

        if (!RemoteConfigManager.isAdEnabled(
                RemoteConfigManager.Keys.ONBOARDING_FULL_NATIVE_ENABLED
            )
        ) {
            container.tag = null
            container.removeAllViews()
            container.visibility = View.GONE

            Log.d("FullNativeDebug", "Full screen native disabled by Remote Config")
            onAdClosed()
            return
        }

        if (container.tag != null) {
            Log.e(
                "FullNativeDebug",
                "Container already has tag: ${container.tag}"
            )
            return
        }

        var callbackCalled = false

        fun finishAd() {
            if (callbackCalled) return

            callbackCalled = true

            Log.d("FullNativeDebug", "Ad flow finished. Callback invoked.")

            val loadedAd = container.tag as? NativeAd
            loadedAd?.destroy()

            container.tag = null
            container.removeAllViews()
            container.visibility = View.GONE

            onAdClosed()
        }

        val requestToken = Any()

        container.tag = requestToken
        container.removeAllViews()
        container.visibility = View.GONE

        val adUnitId = activity.getString(
            R.string.admob_onboarding_full_native_id
        )

        Log.d(
            "FullNativeDebug",
            "2. Starting Native Ad request. AdUnitId=$adUnitId"
        )

        val adLoader = AdLoader.Builder(
            activity,
            adUnitId
        )
            .forNativeAd { nativeAd ->

                Log.d(
                    "FullNativeDebug",
                    "3. onNativeAdLoaded() CALLBACK RECEIVED"
                )

                if (
                    activity.isFinishing ||
                    activity.isDestroyed ||
                    container.tag !== requestToken
                ) {
                    Log.e(
                        "FullNativeDebug",
                        "Activity destroyed or request token mismatch. Destroying ad."
                    )

                    nativeAd.destroy()
                    return@forNativeAd
                }

                if (!RemoteConfigManager.isAdEnabled(
                        RemoteConfigManager.Keys.ONBOARDING_FULL_NATIVE_ENABLED
                    )
                ) {
                    nativeAd.destroy()
                    finishAd()
                    Log.d("FullNativeDebug", "Full native disabled while loading")
                    return@forNativeAd
                }

                try {
                    Log.d(
                        "FullNativeDebug",
                        "4. Inflating custom_native_admob_full.xml"
                    )

                    val adView = activity.layoutInflater.inflate(
                        R.layout.custom_native_admob_full,
                        container,
                        false
                    ) as NativeAdView

                    Log.d(
                        "FullNativeDebug",
                        "5. Calling populateNativeAdView()"
                    )

                    populateNativeAdView(nativeAd, adView)

                    val closeButton = adView.findViewById<ImageView>(
                        R.id.ad_close_btn
                    )

                    if (closeButton == null) {
                        Log.e(
                            "FullNativeDebug",
                            "Close button NOT FOUND"
                        )
                    } else {
                        closeButton.setOnClickListener {
                            Log.d(
                                "FullNativeDebug",
                                "Close button clicked"
                            )

                            finishAd()
                        }
                    }

                    container.removeAllViews()
                    container.addView(adView)

                    container.tag = nativeAd
                    container.visibility = View.VISIBLE

                    Log.d(
                        "FullNativeDebug",
                        "6. FULL SCREEN NATIVE AD DISPLAYED SUCCESSFULLY"
                    )

                } catch (e: Exception) {
                    Log.e(
                        "FullNativeDebug",
                        "ERROR while displaying Native Ad",
                        e
                    )

                    nativeAd.destroy()
                    container.tag = null
                    container.removeAllViews()
                    container.visibility = View.GONE

                    finishAd()
                }
            }
            .withNativeAdOptions(
                NativeAdOptions.Builder().build()
            )
            .withAdListener(
                object : AdListener() {

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.e(
                            "FullNativeDebug",
                            """
                            NATIVE AD FAILED
                            Code: ${error.code}
                            Message: ${error.message}
                            Domain: ${error.domain}
                            Cause: ${error.cause}
                            ResponseInfo: ${error.responseInfo}
                            """.trimIndent()
                        )

                        if (container.tag !== requestToken) return

                        container.tag = null
                        container.removeAllViews()
                        container.visibility = View.GONE

                        finishAd()
                    }

                    override fun onAdClicked() {
                        Log.d(
                            "FullNativeDebug",
                            "Native Ad clicked"
                        )
                    }

                    override fun onAdImpression() {
                        Log.d(
                            "FullNativeDebug",
                            "Native Ad impression recorded"
                        )
                    }
                }
            )
            .build()

        Log.d(
            "FullNativeDebug",
            "7. AdLoader created. Calling loadAd()"
        )

        adLoader.loadAd(AdRequest.Builder().build())

        Log.d(
            "FullNativeDebug",
            "8. loadAd() request submitted"
        )
    }

    // ---------------- POPULATE NATIVE AD ----------------

    private fun populateNativeAdView(
        nativeAd: NativeAd,
        adView: NativeAdView
    ) {
        val iconView = adView.findViewById<ImageView>(
            R.id.ad_app_icon
        )

        val headlineView = adView.findViewById<TextView>(
            R.id.ad_headline
        )

        val advertiserView = adView.findViewById<TextView>(
            R.id.ad_advertiser
        )

        val bodyView = adView.findViewById<TextView>(
            R.id.ad_body
        )

        val mediaView = adView.findViewById<MediaView>(
            R.id.ad_media
        )

        val callToActionView = adView.findViewById<AppCompatButton>(
            R.id.ad_call_to_action
        )

        adView.headlineView = headlineView
        headlineView.text = nativeAd.headline

        adView.iconView = iconView

        if (nativeAd.icon != null) {
            iconView.setImageDrawable(nativeAd.icon?.drawable)
            iconView.visibility = View.VISIBLE
        } else {
            iconView.visibility = View.GONE
        }

        adView.advertiserView = advertiserView

        if (!nativeAd.advertiser.isNullOrBlank()) {
            advertiserView.text = nativeAd.advertiser
            advertiserView.visibility = View.VISIBLE
        } else {
            advertiserView.visibility = View.GONE
        }

        adView.bodyView = bodyView

        if (!nativeAd.body.isNullOrBlank()) {
            bodyView.text = nativeAd.body
            bodyView.visibility = View.VISIBLE
        } else {
            bodyView.visibility = View.GONE
        }

        adView.mediaView = mediaView
        mediaView.setMediaContent(nativeAd.mediaContent)

        adView.callToActionView = callToActionView

        if (!nativeAd.callToAction.isNullOrBlank()) {
            callToActionView.text = nativeAd.callToAction
            callToActionView.visibility = View.VISIBLE
        } else {
            callToActionView.visibility = View.GONE
        }

        adView.setNativeAd(nativeAd)
    }

    // ---------------- DESTROY NATIVE AD ----------------

    fun destroyNativeAd(container: FrameLayout?) {
        container ?: return

        val nativeAd = container.tag as? NativeAd
        nativeAd?.destroy()

        container.tag = null

        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)

            if (child is ShimmerFrameLayout) {
                child.stopShimmer()
            }
        }

        container.removeAllViews()
        container.visibility = View.GONE
    }

    // ---------------- DESTROY BANNER ----------------

    fun destroyBanner(container: FrameLayout?) {
        container ?: return

        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index)

            if (child is AdView) {
                child.destroy()
            }

            if (child is ShimmerFrameLayout) {
                child.stopShimmer()
            }
        }

        container.removeAllViews()
    }
}
