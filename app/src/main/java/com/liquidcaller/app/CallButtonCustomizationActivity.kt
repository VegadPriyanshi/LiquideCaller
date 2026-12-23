
package com.liquidcaller.app

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.liquidcaller.app.databinding.ActivityCallButtonCustomizationBinding

class CallButtonCustomizationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallButtonCustomizationBinding

    private var themeKey: String = "purple"

    private var selectedStyle = "circle"
    private var selectedColor = "#24B875"
    private var selectedAnimation = "none"
    private var selectedIconPair = "classic"

    private val previewAnimators = mutableListOf<Animator>()

    private val colorOptions = listOf(
        "#24B875",
        "#3988F5",
        "#9474F5",
        "#E85DAB",
        "#F39A42",
        "#E9ECF5"
    )

    // ---------------------------------------------------------
    // PREMIUM ICON PAIRS
    // ---------------------------------------------------------

    private data class IconPair(
        val answer: Int,
        val decline: Int
    )

    private val iconPairs = mapOf(
        "classic" to IconPair(
            R.drawable.ic_call_answer_classic,
            R.drawable.ic_call_decline_classic
        ),
        "modern" to IconPair(
            R.drawable.ic_call_answer_modern,
            R.drawable.ic_call_decline_modern
        ),
        "outline" to IconPair(
            R.drawable.ic_call_answer_outline,
            R.drawable.ic_call_decline_outline
        ),
        "solid" to IconPair(
            R.drawable.ic_call_answer_solid,
            R.drawable.ic_call_decline_solid
        ),
        "neon" to IconPair(
            R.drawable.ic_call_answer_neon,
            R.drawable.ic_call_decline_neon
        ),
        "glossy" to IconPair(
            R.drawable.ic_call_answer_glossy,
            R.drawable.ic_call_decline_glossy
        ),
        "liquid" to IconPair(
            R.drawable.ic_call_answer_liquid,
            R.drawable.ic_call_decline_liquid
        ),
        "gradient" to IconPair(
            R.drawable.ic_call_answer_gradient,
            R.drawable.ic_call_decline_gradient
        )
    )

    // ---------------------------------------------------------
    // ANIMATION OPTIONS
    // ---------------------------------------------------------

    private val animationCards: List<Pair<MaterialCardView, String>>
        get() = listOf(
            binding.animationNoneCard to "none",
            binding.animationNeonPulseCard to "neon_pulse",
            binding.animationSoftGlowCard to "soft_glow",
            binding.animationLiquidRippleCard to "liquid_ripple",
            binding.animationSmoothPressCard to "smooth_press",
            binding.animationBounceCard to "bounce",
            binding.animationBreathingGlowCard to "breathing_glow",
            binding.animationWaveEffectCard to "wave_effect",
            binding.animation3DPressCard to "3d_press"
        )

    // ---------------------------------------------------------
    // ACTIVITY
    // ---------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCallButtonCustomizationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        themeKey = intent.getStringExtra(
            ThemePreviewActivity.EXTRA_THEME_KEY
        ) ?: "purple"

        loadSavedCustomization()
        setupClickListeners()
        updatePreview()
    }

    // ---------------------------------------------------------
    // LOAD SAVED CUSTOMIZATION
    // ---------------------------------------------------------

    private fun loadSavedCustomization() {

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        selectedStyle = prefs.getString(
            "style_$themeKey",
            "circle"
        ) ?: "circle"

        selectedColor = prefs.getString(
            "color_$themeKey",
            "#24B875"
        ) ?: "#24B875"

        selectedAnimation = prefs.getString(
            "animation_$themeKey",
            "none"
        ) ?: "none"

        // Old animation compatibility
        selectedAnimation = when (selectedAnimation) {
            "pulse" -> "neon_pulse"
            "glow" -> "soft_glow"
            else -> selectedAnimation
        }

        selectedIconPair = prefs.getString(
            "icon_pair_$themeKey",
            "classic"
        ) ?: "classic"

        if (!iconPairs.containsKey(selectedIconPair)) {
            selectedIconPair = "classic"
        }

        val validAnimations = animationCards.map { it.second }

        if (selectedAnimation !in validAnimations) {
            selectedAnimation = "none"
        }

        prefs.edit()
            .remove("preset_$themeKey")
            .apply()
    }

    // ---------------------------------------------------------
    // CLICK LISTENERS
    // ---------------------------------------------------------

    private fun setupClickListeners() {

        binding.backButton.setOnClickListener {
            finish()
        }

        // Button styles

        binding.styleCircle.setOnClickListener {
            selectedStyle = "circle"
            updatePreview()
        }

        binding.styleRounded.setOnClickListener {
            selectedStyle = "rounded"
            updatePreview()
        }

        binding.styleGlass.setOnClickListener {
            selectedStyle = "glass"
            updatePreview()
        }

        binding.styleOutline.setOnClickListener {
            selectedStyle = "outline"
            updatePreview()
        }

        // Button colors

        binding.colorGreen.setOnClickListener {
            selectedColor = colorOptions[0]
            updatePreview()
        }

        binding.colorBlue.setOnClickListener {
            selectedColor = colorOptions[1]
            updatePreview()
        }

        binding.colorPurple.setOnClickListener {
            selectedColor = colorOptions[2]
            updatePreview()
        }

        binding.colorPink.setOnClickListener {
            selectedColor = colorOptions[3]
            updatePreview()
        }

        binding.colorOrange.setOnClickListener {
            selectedColor = colorOptions[4]
            updatePreview()
        }

        binding.colorWhite.setOnClickListener {
            selectedColor = colorOptions[5]
            updatePreview()
        }

        // Premium Icon Pair selection

        binding.iconPairClassic.setOnClickListener {
            selectIconPair("classic")
        }

        binding.iconPairModern.setOnClickListener {
            selectIconPair("modern")
        }

        binding.iconPairOutline.setOnClickListener {
            selectIconPair("outline")
        }

        binding.iconPairSolid.setOnClickListener {
            selectIconPair("solid")
        }

        binding.iconPairNeon.setOnClickListener {
            selectIconPair("neon")
        }

        binding.iconPairGlossy.setOnClickListener {
            selectIconPair("glossy")
        }

        binding.iconPairLiquid.setOnClickListener {
            selectIconPair("liquid")
        }

        binding.iconPairGradient.setOnClickListener {
            selectIconPair("gradient")
        }

        // Premium animation selection

        animationCards.forEach { (card, animation) ->

            card.setOnClickListener {
                selectedAnimation = animation
                updatePreview()
            }
        }

        // Save customization

        binding.saveButton.setOnClickListener {
            saveCustomization()
        }
    }

    // ---------------------------------------------------------
    // ICON PAIR SELECTION
    // ---------------------------------------------------------

    private fun selectIconPair(pair: String) {

        if (!iconPairs.containsKey(pair)) return

        selectedIconPair = pair
        updatePreview()
    }

    private fun updateIconPairPreview() {

        val pair = iconPairs[selectedIconPair]
            ?: iconPairs["classic"]!!

        binding.previewAnswerIcon.setImageResource(pair.answer)
        binding.previewDeclineIcon.setImageResource(pair.decline)

        val pairCards = listOf(
            binding.iconPairClassic to "classic",
            binding.iconPairModern to "modern",
            binding.iconPairOutline to "outline",
            binding.iconPairSolid to "solid",
            binding.iconPairNeon to "neon",
            binding.iconPairGlossy to "glossy",
            binding.iconPairLiquid to "liquid",
            binding.iconPairGradient to "gradient"
        )

        pairCards.forEach { (card, pairName) ->

            val cardPair = iconPairs[pairName] ?: return@forEach

            val imageViews = findImageViews(card)

            if (imageViews.size >= 2) {
                imageViews[0].setImageResource(cardPair.answer)
                imageViews[1].setImageResource(cardPair.decline)
            }
        }
    }

    private fun findImageViews(view: View): List<ImageView> {

        val result = mutableListOf<ImageView>()

        if (view is ImageView) {
            result.add(view)
        }

        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                result.addAll(
                    findImageViews(view.getChildAt(index))
                )
            }
        }

        return result
    }

    private fun updateIconPairSelection() {

        val pairCards = listOf(
            binding.iconPairClassic to "classic",
            binding.iconPairModern to "modern",
            binding.iconPairOutline to "outline",
            binding.iconPairSolid to "solid",
            binding.iconPairNeon to "neon",
            binding.iconPairGlossy to "glossy",
            binding.iconPairLiquid to "liquid",
            binding.iconPairGradient to "gradient"
        )

        pairCards.forEach { (card, pair) ->

            val isSelected = selectedIconPair == pair

            card.strokeWidth = if (isSelected) dp(2) else dp(1)

            card.setStrokeColor(
                ColorStateList.valueOf(
                    if (isSelected) {
                        Color.parseColor("#8B7CFF")
                    } else {
                        Color.parseColor("#35394C")
                    }
                )
            )
        }
    }

    // ---------------------------------------------------------
    // LIVE PREVIEW
    // ---------------------------------------------------------

    private fun updatePreview() {

        updateButtonStyle(
            binding.previewAnswerButton,
            selectedColor
        )

        updateButtonStyle(
            binding.previewDeclineButton,
            "#E54855"
        )

        updateIconPairPreview()
        updateStyleSelection()
        updateColorSelection()
        updateIconPairSelection()
        updateAnimationSelection()
        updateAnimation()
    }

    private fun updateButtonStyle(
        button: MaterialCardView,
        color: String
    ) {

        val parsedColor = Color.parseColor(color)

        when (selectedStyle) {

            "circle" -> {
                button.radius = dp(31).toFloat()
                button.setCardBackgroundColor(parsedColor)
                button.strokeWidth = 0
            }

            "rounded" -> {
                button.radius = dp(20).toFloat()
                button.setCardBackgroundColor(parsedColor)
                button.strokeWidth = 0
            }

            "glass" -> {
                button.radius = dp(24).toFloat()

                button.setCardBackgroundColor(
                    Color.argb(
                        125,
                        Color.red(parsedColor),
                        Color.green(parsedColor),
                        Color.blue(parsedColor)
                    )
                )

                button.strokeWidth = dp(1)

                button.setStrokeColor(
                    ColorStateList.valueOf(
                        Color.argb(180, 255, 255, 255)
                    )
                )
            }

            "outline" -> {
                button.radius = dp(31).toFloat()
                button.setCardBackgroundColor(Color.TRANSPARENT)
                button.strokeWidth = dp(2)

                button.setStrokeColor(
                    ColorStateList.valueOf(parsedColor)
                )
            }
        }

        button.cardElevation = 0f
    }

    // ---------------------------------------------------------
    // STYLE SELECTION
    // ---------------------------------------------------------

    private fun updateStyleSelection() {

        val styleCards = listOf(
            binding.styleCircle to "circle",
            binding.styleRounded to "rounded",
            binding.styleGlass to "glass",
            binding.styleOutline to "outline"
        )

        styleCards.forEach { (card, style) ->

            val isSelected = selectedStyle == style

            card.strokeWidth = if (isSelected) dp(2) else dp(1)

            card.setStrokeColor(
                ColorStateList.valueOf(
                    if (isSelected) {
                        Color.parseColor("#8B7CFF")
                    } else {
                        Color.parseColor("#35394C")
                    }
                )
            )
        }
    }

    // ---------------------------------------------------------
    // COLOR SELECTION
    // ---------------------------------------------------------

    private fun updateColorSelection() {

        val colorCards = listOf(
            binding.colorGreen to colorOptions[0],
            binding.colorBlue to colorOptions[1],
            binding.colorPurple to colorOptions[2],
            binding.colorPink to colorOptions[3],
            binding.colorOrange to colorOptions[4],
            binding.colorWhite to colorOptions[5]
        )

        colorCards.forEach { (card, color) ->

            val isSelected = selectedColor.equals(
                color,
                ignoreCase = true
            )

            card.strokeWidth = if (isSelected) dp(3) else 0

            card.setStrokeColor(
                ColorStateList.valueOf(Color.WHITE)
            )
        }
    }

    // ---------------------------------------------------------
    // ANIMATION CARD SELECTION
    // ---------------------------------------------------------

    private fun updateAnimationSelection() {

        animationCards.forEach { (card, animation) ->

            val isSelected = selectedAnimation == animation

            card.strokeWidth = if (isSelected) dp(2) else dp(1)

            card.setStrokeColor(
                ColorStateList.valueOf(
                    if (isSelected) {
                        Color.parseColor("#8B7CFF")
                    } else {
                        Color.parseColor("#35394C")
                    }
                )
            )
        }
    }

    // ---------------------------------------------------------
    // PREMIUM ANIMATIONS
    // ---------------------------------------------------------

    private fun updateAnimation() {

        stopPreviewAnimations()

        val buttons = listOf(
            binding.previewAnswerButton,
            binding.previewDeclineButton
        )

        buttons.forEach { button ->
            button.scaleX = 1f
            button.scaleY = 1f
            button.alpha = 1f
            button.rotation = 0f
            button.rotationX = 0f
            button.translationY = 0f
        }

        when (selectedAnimation) {

            "none" -> {
                // No continuous animation
            }

            "neon_pulse" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "scaleX",
                        1f,
                        1.13f,
                        700
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        1f,
                        1.13f,
                        700
                    )

                    animateProperty(
                        button,
                        "alpha",
                        0.78f,
                        1f,
                        700
                    )
                }
            }

            "soft_glow" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "alpha",
                        0.65f,
                        1f,
                        1100
                    )

                    animateProperty(
                        button,
                        "scaleX",
                        0.97f,
                        1.04f,
                        1100
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        0.97f,
                        1.04f,
                        1100
                    )
                }
            }

            "liquid_ripple" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "scaleX",
                        0.92f,
                        1.12f,
                        950
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        0.92f,
                        1.12f,
                        950
                    )

                    animateProperty(
                        button,
                        "alpha",
                        0.75f,
                        1f,
                        950
                    )
                }
            }

            "smooth_press" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "scaleX",
                        1f,
                        0.94f,
                        600
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        1f,
                        0.94f,
                        600
                    )
                }
            }

            "bounce" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "translationY",
                        0f,
                        -12f,
                        650
                    )

                    animateProperty(
                        button,
                        "scaleX",
                        1f,
                        1.04f,
                        650
                    )
                }
            }

            "breathing_glow" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "scaleX",
                        0.96f,
                        1.08f,
                        1600
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        0.96f,
                        1.08f,
                        1600
                    )

                    animateProperty(
                        button,
                        "alpha",
                        0.72f,
                        1f,
                        1600
                    )
                }
            }

            "wave_effect" -> {

                buttons.forEachIndexed { index, button ->

                    val rotation = ObjectAnimator.ofFloat(
                        button,
                        "rotation",
                        -7f,
                        7f
                    ).apply {
                        duration = 850
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                        startDelay = index * 250L
                    }

                    previewAnimators.add(rotation)
                    rotation.start()
                }
            }

            "3d_press" -> {

                buttons.forEach { button ->
                    animateProperty(
                        button,
                        "rotationX",
                        0f,
                        18f,
                        800
                    )

                    animateProperty(
                        button,
                        "scaleY",
                        1f,
                        0.92f,
                        800
                    )

                    animateProperty(
                        button,
                        "scaleX",
                        1f,
                        1.04f,
                        800
                    )
                }
            }
        }
    }

    private fun animateProperty(
        view: View,
        property: String,
        from: Float,
        to: Float,
        duration: Long
    ) {

        val animator = ObjectAnimator.ofFloat(
            view,
            property,
            from,
            to
        ).apply {
            this.duration = duration
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }

        previewAnimators.add(animator)
        animator.start()
    }

    // ---------------------------------------------------------
    // STOP PREVIEW ANIMATIONS
    // ---------------------------------------------------------

    private fun stopPreviewAnimations() {

        previewAnimators.forEach { animator ->
            animator.cancel()
        }

        previewAnimators.clear()

        if (::binding.isInitialized) {

            val buttons = listOf(
                binding.previewAnswerButton,
                binding.previewDeclineButton
            )

            buttons.forEach { button ->
                button.scaleX = 1f
                button.scaleY = 1f
                button.alpha = 1f
                button.rotation = 0f
                button.rotationX = 0f
                button.translationY = 0f
            }
        }
    }

    // ---------------------------------------------------------
    // SAVE CUSTOMIZATION
    // ---------------------------------------------------------

    private fun saveCustomization() {

        val prefs = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        prefs.edit().apply {

            putString("style_$themeKey", selectedStyle)
            putString("color_$themeKey", selectedColor)
            putString("animation_$themeKey", selectedAnimation)
            putString("icon_pair_$themeKey", selectedIconPair)

            remove("preset_$themeKey")

            apply()
        }

        Toast.makeText(
            this,
            "Call button customization saved!",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    // ---------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        stopPreviewAnimations()
        super.onDestroy()
    }

    companion object {
        private const val PREFS_NAME =
            "liquid_caller_button_preferences"
    }
}
