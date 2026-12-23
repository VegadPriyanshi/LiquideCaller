package com.liquidcaller.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.liquidcaller.app.ads.AdManager
import com.liquidcaller.app.ads.RemoteConfigManager

class SplashActivity : AppCompatActivity() {

    private val minimumSplashDuration = 5000L
    private val maximumSplashDuration = 10000L

    private lateinit var adContainer: FrameLayout

    private val splashHandler = Handler(Looper.getMainLooper())

    private var splashStartTime = 0L
    private var adFinished = false
    private var hasNavigated = false
    private var splashTransitionStarted = false
    private var adsStarted = false

    private val minimumTimeRunnable = Runnable {
        if (adFinished) {
            finishSplashAndShowInterstitial()
        }
    }

    private val maximumTimeRunnable = Runnable {
        finishSplashAndShowInterstitial()
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen()

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash)

        adContainer = findViewById(R.id.splashAdContainer)

        applySystemBarInsets()

        // Logo animation
        val logoAnimation = AnimationUtils.loadAnimation(
            this,
            R.anim.splash_logo_animation
        )

        findViewById<View>(R.id.splashLogo)
            .startAnimation(logoAnimation)

        // App name animation
        val titleAnimation = AnimationUtils.loadAnimation(
            this,
            R.anim.splash_logo_animation
        )

        findViewById<View>(R.id.splashTitle)
            .startAnimation(titleAnimation)

        // Tagline animation
        val subtitleAnimation = AnimationUtils.loadAnimation(
            this,
            R.anim.splash_logo_animation
        )

        findViewById<View>(R.id.splashSubtitle)
            .startAnimation(subtitleAnimation)

        // Wait until Firebase Remote Config is ready.
        RemoteConfigManager.whenReady {

            if (isFinishing || isDestroyed || adsStarted) {
                return@whenReady
            }

            adsStarted = true

            splashStartTime = SystemClock.elapsedRealtime()

            Log.d(
                "LiquidCallerAds",
                "Remote Config ready. Starting splash ads."
            )

            // Preload Splash Interstitial
            AdManager.loadInterstitial(this)

            // Minimum Splash duration
            splashHandler.postDelayed(
                minimumTimeRunnable,
                minimumSplashDuration
            )

            // Maximum Splash duration
            splashHandler.postDelayed(
                maximumTimeRunnable,
                maximumSplashDuration
            )

            // Load Splash Banner only after Remote Config is ready.
            AdManager.loadBanner(
                this,
                adContainer
            ) { success ->

                if (isFinishing || isDestroyed) {
                    return@loadBanner
                }

                adFinished = true

                Log.d(
                    "LiquidCallerAds",
                    "Splash banner finished. Success: $success"
                )

                if (splashTransitionStarted) {
                    return@loadBanner
                }

                val elapsedTime =
                    SystemClock.elapsedRealtime() - splashStartTime

                val remainingTime =
                    minimumSplashDuration - elapsedTime

                if (remainingTime <= 0) {
                    finishSplashAndShowInterstitial()
                } else {
                    splashHandler.postDelayed(
                        minimumTimeRunnable,
                        remainingTime
                    )
                }
            }
        }
    }

    // Splash -> Interstitial -> Onboarding
    private fun finishSplashAndShowInterstitial() {

        if (
            splashTransitionStarted ||
            hasNavigated ||
            isFinishing ||
            isDestroyed
        ) {
            return
        }

        splashTransitionStarted = true

        splashHandler.removeCallbacks(minimumTimeRunnable)
        splashHandler.removeCallbacks(maximumTimeRunnable)

        Log.d(
            "LiquidCallerAds",
            "Splash finished. Trying to show Interstitial."
        )

        AdManager.showInterstitial(this) { success ->

            Log.d(
                "LiquidCallerAds",
                "Interstitial finished. Success: $success"
            )

            openOnboarding()
        }
    }

    private fun openOnboarding() {

        if (hasNavigated || isFinishing || isDestroyed) {
            return
        }

        hasNavigated = true

        splashHandler.removeCallbacks(minimumTimeRunnable)
        splashHandler.removeCallbacks(maximumTimeRunnable)

        startActivity(
            Intent(this, OnboardingActivity::class.java)
        )

        finish()
    }

    private fun applySystemBarInsets() {

        val root = findViewById<View>(R.id.splashRoot)

        val adParams =
            adContainer.layoutParams as FrameLayout.LayoutParams

        val loadingText =
            findViewById<TextView>(R.id.splashLoadingText)

        val loadingBar =
            findViewById<ProgressBar>(R.id.splashLoading)

        val loadingTextParams =
            loadingText.layoutParams as FrameLayout.LayoutParams

        val loadingBarParams =
            loadingBar.layoutParams as FrameLayout.LayoutParams

        val density = resources.displayMetrics.density

        val dp8 = (8 * density).toInt()
        val dp143 = (143 * density).toInt()
        val dp165 = (165 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            adParams.bottomMargin = systemBars.bottom + dp8
            adContainer.layoutParams = adParams

            loadingTextParams.bottomMargin =
                systemBars.bottom + dp165

            loadingText.layoutParams = loadingTextParams

            loadingBarParams.bottomMargin =
                systemBars.bottom + dp143

            loadingBar.layoutParams = loadingBarParams

            insets
        }

        ViewCompat.requestApplyInsets(root)
    }

    override fun onDestroy() {

        splashHandler.removeCallbacksAndMessages(null)

        if (::adContainer.isInitialized) {
            AdManager.destroyBanner(adContainer)
        }

        super.onDestroy()
    }
}