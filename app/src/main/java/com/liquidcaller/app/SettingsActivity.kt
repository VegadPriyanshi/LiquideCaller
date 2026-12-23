
package com.liquidcaller.app

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.liquidcaller.app.ads.AdManager
import com.liquidcaller.app.databinding.ActivitySettingsBinding
import android.content.Intent

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    companion object {
        private const val PREFS_NAME = "liquid_caller_appearance"
        private const val KEY_APPEARANCE = "selected_appearance"

        private const val DARK = "dark"
        private const val LIGHT = "light"
        private const val SYSTEM = "system"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupClickListeners()
        loadSettingsNativeAd()
    }

    // ---------------- SETTINGS NATIVE AD ----------------

    private fun loadSettingsNativeAd() {

        AdManager.loadNativeAd(
            activity = this,
            container = binding.settingsNativeAdContainer,
            adUnitId = R.string.admob_incoming_call_native_id
        )
    }

    // ---------------- WINDOW INSETS ----------------

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsRoot) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }
    }

    // ---------------- CLICK LISTENERS ----------------

    private fun setupClickListeners() {

        binding.settingsBackButton.setOnClickListener {
            finish()
        }

        binding.appearanceSettings.setOnClickListener {
            showAppearanceBottomSheet()
        }

        binding.incomingCallSettings.setOnClickListener {
            startActivity(
                Intent(this, IncomingCallSettingsActivity::class.java)
            )
        }

        binding.contactSettings.setOnClickListener {
            startActivity(
                Intent(this, ContactSettingsActivity::class.java)
            )
        }

        binding.soundSettings.setOnClickListener {
            startActivity(
                Intent(this, SoundSettingsActivity::class.java)
            )
        }

        binding.permissionSettings.setOnClickListener {
            startActivity(
                Intent(this, PermissionsPrivacyActivity::class.java)
            )
        }

        binding.aboutSettings.setOnClickListener {
            startActivity(
                Intent(this, AboutActivity::class.java)
            )
        }
    }

    // ---------------- APPEARANCE BOTTOM SHEET ----------------

    private fun showAppearanceBottomSheet() {

        val dialog = BottomSheetDialog(this)

        val backgroundColor = ContextCompat.getColor(
            this,
            R.color.card_background
        )

        val primaryTextColor = ContextCompat.getColor(
            this,
            R.color.text_primary
        )

        val secondaryTextColor = ContextCompat.getColor(
            this,
            R.color.text_secondary
        )

        val accentColor = ContextCompat.getColor(
            this,
            R.color.accent_purple
        )

        val mutedColor = ContextCompat.getColor(
            this,
            R.color.text_muted
        )

        // MAIN CONTAINER

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(22),
                dp(22),
                dp(22),
                dp(24)
            )

            background = roundedBackground(
                backgroundColor,
                24
            )
        }

        // TOP HANDLE

        val dragHandle = View(this).apply {
            background = roundedBackground(
                mutedColor,
                50
            )
        }

        container.addView(
            dragHandle,
            LinearLayout.LayoutParams(
                dp(38),
                dp(4)
            ).apply {
                gravity = Gravity.CENTER
                bottomMargin = dp(22)
            }
        )

        // TITLE

        val title = TextView(this).apply {
            text = "Choose Appearance"
            textSize = 20f
            setTextColor(primaryTextColor)
            typeface = Typeface.DEFAULT_BOLD
        }

        container.addView(title)

        // SUBTITLE

        val subtitle = TextView(this).apply {
            text = "Select your preferred app theme"
            textSize = 12f
            setTextColor(secondaryTextColor)
        }

        container.addView(
            subtitle,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(20)
            }
        )

        // RADIO GROUP

        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }

        val preferences = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        val selectedAppearance = preferences.getString(
            KEY_APPEARANCE,
            DARK
        ) ?: DARK

        val options = listOf(
            Triple(DARK, "Dark Mode", "Elegant dark appearance"),
            Triple(LIGHT, "Light Mode", "Clean and bright appearance"),
            Triple(SYSTEM, "System Default", "Follow your device theme")
        )

        options.forEach { option ->

            val radioButton = RadioButton(this).apply {

                id = ViewCompat.generateViewId()
                tag = option.first

                text = "${option.second}\n${option.third}"
                textSize = 14f

                setTextColor(primaryTextColor)

                buttonTintList = ColorStateList.valueOf(
                    accentColor
                )

                setPadding(
                    dp(8),
                    dp(12),
                    dp(8),
                    dp(12)
                )

                isChecked = selectedAppearance == option.first
            }

            radioGroup.addView(
                radioButton,
                RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(66)
                )
            )
        }

        // APPEARANCE SELECTION

        radioGroup.setOnCheckedChangeListener { group, checkedId ->

            val selectedRadio =
                group.findViewById<RadioButton>(checkedId)
                    ?: return@setOnCheckedChangeListener

            val selectedValue = selectedRadio.tag.toString()

            preferences.edit()
                .putString(KEY_APPEARANCE, selectedValue)
                .apply()

            val nightMode = when (selectedValue) {

                DARK -> AppCompatDelegate.MODE_NIGHT_YES

                LIGHT -> AppCompatDelegate.MODE_NIGHT_NO

                SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

                else -> AppCompatDelegate.MODE_NIGHT_YES
            }

            dialog.dismiss()

            AppCompatDelegate.setDefaultNightMode(nightMode)
        }

        container.addView(radioGroup)

        dialog.setContentView(container)
        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )
    }

    // ---------------- BACKGROUND ----------------

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    // ---------------- DP ----------------

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // ---------------- DESTROY NATIVE AD ----------------

    override fun onDestroy() {

        if (::binding.isInitialized) {
            AdManager.destroyNativeAd(
                binding.settingsNativeAdContainer
            )
        }

        super.onDestroy()
    }
}
