
package com.liquidcaller.app

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.liquidcaller.app.ads.AdManager

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var indicatorsContainer: LinearLayout
    private lateinit var nextButton: MaterialButton
    private lateinit var skipButton: TextView
    private lateinit var nativeAdContainer: FrameLayout
    private lateinit var fullScreenNativeAdContainer: FrameLayout

    private var isFinishingOnboarding = false
    private var isShowingFullScreenNativeAd = false

    private val pages = listOf(
        OnboardingPage(
            R.drawable.onboarding_illustration_1,
            "Make Every Call Beautiful",
            "Give every incoming call a beautiful new look with stunning caller themes and wallpapers."
        ),
        OnboardingPage(
            R.drawable.onboarding_illustration_2,
            "Your Contacts, Your Style",
            "Personalize your contacts with custom photos, avatars and a look that feels like you."
        ),
        OnboardingPage(
            R.drawable.onboarding_illustration_3,
            "Customize Your Call Buttons",
            "Choose your favorite answer and decline button styles, colors and animations."
        ),
        OnboardingPage(
            R.drawable.onboarding_illustration_4,
            "Stay Connected, Stay in Control",
            "Manage your calls, call history and notifications with a simple and beautiful experience."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        applySystemBarInsets()

        viewPager = findViewById(R.id.onboardingViewPager)
        indicatorsContainer = findViewById(R.id.onboardingIndicators)
        nextButton = findViewById(R.id.onboardingNextButton)
        skipButton = findViewById(R.id.onboardingSkipButton)

        nativeAdContainer =
            findViewById(R.id.onboardingNativeAdContainer)

        fullScreenNativeAdContainer =
            findViewById(R.id.onboardingFullScreenNativeAdContainer)

        // Preload onboarding completion Interstitial Ad.
        AdManager.loadInterstitial(
            this,
            R.string.admob_onboarding_interstitial_id
        )

        setupViewPager()
        setupIndicators()
        updateBottomControls(0)

        nextButton.setOnClickListener {

            if (isFinishingOnboarding || isShowingFullScreenNativeAd) {
                return@setOnClickListener
            }

            val currentPage = viewPager.currentItem

            when {
                // Page 2 -> Full Screen Native Ad -> Page 3
                currentPage == 1 -> {
                    showFullScreenNativeAd()
                }

                // Last page -> Interstitial -> MainActivity
                currentPage == pages.lastIndex -> {
                    finishOnboardingWithAd()
                }

                // Normal page navigation
                else -> {
                    viewPager.currentItem = currentPage + 1
                }
            }
        }

        skipButton.setOnClickListener {
            openMainActivity()
        }
    }

    // ---------------- FULL SCREEN NATIVE AD ----------------

    private fun showFullScreenNativeAd() {

        Log.d(
            "FullNativeDebug",
            "ONBOARDING: Next clicked on page ${viewPager.currentItem}"
        )

        if (isShowingFullScreenNativeAd) {
            Log.d("FullNativeDebug", "ONBOARDING: Ad already showing/loading")
            return
        }

        isShowingFullScreenNativeAd = true
        nextButton.isEnabled = false

        fullScreenNativeAdContainer.visibility = View.VISIBLE
        fullScreenNativeAdContainer.bringToFront()

        Log.d(
            "FullNativeDebug",
            "ONBOARDING: Full screen container made visible. Width=${fullScreenNativeAdContainer.width}, Height=${fullScreenNativeAdContainer.height}"
        )

        AdManager.loadFullScreenNativeAd(
            this,
            fullScreenNativeAdContainer
        ) {

            Log.d(
                "FullNativeDebug",
                "ONBOARDING: Full screen ad callback received"
            )

            if (isFinishing || isDestroyed) {
                return@loadFullScreenNativeAd
            }

            isShowingFullScreenNativeAd = false
            nextButton.isEnabled = true

            fullScreenNativeAdContainer.visibility = View.GONE
            fullScreenNativeAdContainer.removeAllViews()

            if (viewPager.currentItem == 1) {
                Log.d(
                    "FullNativeDebug",
                    "ONBOARDING: Moving to page 3"
                )

                viewPager.currentItem = 2
            }
        }
    }

    // ---------------- INTERSTITIAL AD ----------------

    private fun finishOnboardingWithAd() {

        if (isFinishingOnboarding) return

        isFinishingOnboarding = true
        nextButton.isEnabled = false

        AdManager.showInterstitial(this) { _ ->

            if (!isFinishing && !isDestroyed) {
                openMainActivity()
            }
        }
    }

    // ---------------- SYSTEM BAR INSETS ----------------

    private fun applySystemBarInsets() {

        val root = findViewById<View>(R.id.onboardingRoot)

        val initialLeft = root.paddingLeft
        val initialTop = root.paddingTop
        val initialRight = root.paddingRight
        val initialBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                initialLeft + systemBars.left,
                initialTop + systemBars.top,
                initialRight + systemBars.right,
                initialBottom + systemBars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)
    }

    // ---------------- VIEW PAGER ----------------

    private fun setupViewPager() {

        viewPager.adapter = OnboardingAdapter(pages)
        viewPager.orientation = ViewPager2.ORIENTATION_HORIZONTAL

        viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {

                override fun onPageSelected(position: Int) {
                    updateIndicators(position)
                    updateBottomControls(position)
                }
            }
        )
    }

    // ---------------- PAGE INDICATORS ----------------

    private fun setupIndicators() {

        indicatorsContainer.removeAllViews()

        pages.indices.forEach { index ->

            val indicator = View(this).apply {
                contentDescription = "Page ${index + 1}"
            }

            val params = LinearLayout.LayoutParams(
                dpToPx(8),
                dpToPx(8)
            ).apply {
                marginEnd = dpToPx(6)
            }

            indicatorsContainer.addView(indicator, params)
        }

        updateIndicators(0)
    }

    private fun updateIndicators(selectedPosition: Int) {

        for (index in 0 until indicatorsContainer.childCount) {

            val indicator = indicatorsContainer.getChildAt(index)
            val isSelected = index == selectedPosition

            val color = if (isSelected) {
                ContextCompat.getColor(this, R.color.accent_purple)
            } else {
                ContextCompat.getColor(this, R.color.text_muted)
            }

            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(color)
                cornerRadius = dpToPx(20).toFloat()
            }

            indicator.background = drawable

            val params = indicator.layoutParams

            params.width = if (isSelected) {
                dpToPx(26)
            } else {
                dpToPx(8)
            }

            params.height = dpToPx(8)
            indicator.layoutParams = params

            indicator.alpha = if (isSelected) 1f else 0.35f

            indicator.contentDescription = if (isSelected) {
                "Page ${index + 1}, selected"
            } else {
                "Page ${index + 1}"
            }
        }
    }

    // ---------------- BOTTOM CONTROLS ----------------

    private fun updateBottomControls(position: Int) {

        val isLastPage = position == pages.lastIndex

        nextButton.text = if (isLastPage) {
            "Get Started"
        } else {
            "Next"
        }

        skipButton.visibility = View.GONE

        // Medium Native Ad only on Page 1 and Page 4.
        updateNativeAd(position)
    }

    // ---------------- MEDIUM NATIVE AD ----------------

    private fun updateNativeAd(position: Int) {

        val adUnitId = when (position) {

            // Page 1 Native Ad
            0 -> R.string.admob_onboarding_native_1_id

            // Page 4 Native Ad
            3 -> R.string.admob_onboarding_native_4_id

            else -> {
                AdManager.destroyNativeAd(nativeAdContainer)
                nativeAdContainer.visibility = View.GONE
                return
            }
        }

        nativeAdContainer.visibility = View.VISIBLE

        Log.d(
            "OnboardingNativeAd",
            "Loading Native Ad on page ${position + 1}, resource ID=$adUnitId"
        )

        AdManager.loadNativeAd(
            this,
            nativeAdContainer,
            adUnitId
        )
    }

    // ---------------- ACTIVITY DESTROY ----------------

    override fun onDestroy() {

        if (::nativeAdContainer.isInitialized) {
            AdManager.destroyNativeAd(nativeAdContainer)
        }

        super.onDestroy()
    }

    // ---------------- HELPERS ----------------

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun openMainActivity() {

        startActivity(
            Intent(this, MainActivity::class.java)
        )

        finish()
    }
}
