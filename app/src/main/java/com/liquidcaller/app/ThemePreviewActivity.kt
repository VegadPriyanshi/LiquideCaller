
package com.liquidcaller.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.bumptech.glide.Glide
import com.liquidcaller.app.databinding.ActivityThemePreviewBinding
import java.io.File

class ThemePreviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityThemePreviewBinding

    private var selectedThemeKey: String = "purple"
    private var selectedThemeName: String = "Purple Dream"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val insetsController =
            WindowCompat.getInsetsController(window, window.decorView)

        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        binding = ActivityThemePreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()

        selectedThemeKey =
            intent.getStringExtra(EXTRA_THEME_KEY) ?: "purple"

        setupTheme()
        setupClickListeners()
        updateApplyButton()
    }

    private fun setupWindowInsets() {

        val topBarBaseMargin = dpToPx(22)
        val bottomActionsBaseMargin = dpToPx(42)

        ViewCompat.setOnApplyWindowInsetsListener(binding.previewRoot) { _, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            val navigationBars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars()
            )

            binding.previewTopBar.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                topMargin = topBarBaseMargin + systemBars.top
            }

            binding.callActions.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                bottomMargin = bottomActionsBaseMargin + navigationBars.bottom
            }

            insets
        }

        ViewCompat.requestApplyInsets(binding.previewRoot)
    }

    private fun dpToPx(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }


    private fun setupTheme() {

        val theme = ThemeRepository.getThemeByKey(selectedThemeKey)

        if (theme == null) {
            selectedThemeKey = "purple"
            selectedThemeName = "Purple Dream"
        } else {
            selectedThemeName = theme.name
        }

        val selectedTheme =
            ThemeRepository.getThemeByKey(selectedThemeKey)

        when {
            // CUSTOM GALLERY PHOTO
            selectedTheme?.isCustom == true -> {

                Glide.with(this)
                    .load(File(selectedTheme.customWallpaperPath!!))
                    .centerCrop()
                    .error(R.drawable.wallpaper_purple_neon)
                    .into(binding.previewWallpaper)
            }

            // ONLINE THEME
            selectedTheme?.isOnline == true -> {

                Glide.with(this)
                    .load(selectedTheme.wallpaperUrl)
                    .centerCrop()
                    .error(R.drawable.wallpaper_purple_neon)
                    .into(binding.previewWallpaper)
            }

            // DEFAULT LOCAL THEME
            else -> {

                Glide.with(this)
                    .clear(binding.previewWallpaper)

                val wallpaperRes = selectedTheme?.wallpaperRes
                    ?: R.drawable.wallpaper_purple_neon

                WallpaperLoader.loadInto(
                    this,
                    binding.previewWallpaper,
                    wallpaperRes
                )
            }
        }

        binding.previewThemeName.text = selectedThemeName
    }


    private fun setupClickListeners() {

        binding.backButton.setOnClickListener {
            finish()
        }

        binding.declineButton.setOnClickListener {
            Toast.makeText(
                this,
                "This is only a call screen preview.",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.answerButton.setOnClickListener {
            Toast.makeText(
                this,
                "This is only a call screen preview.",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.applyThemeButton.setOnClickListener {
            applySelectedTheme()
        }

        // Open Call Button Customization for current theme.
        binding.customizeCallButtonsButton.setOnClickListener {

            val intent = Intent(
                this,
                CallButtonCustomizationActivity::class.java
            ).apply {
                putExtra(EXTRA_THEME_KEY, selectedThemeKey)
            }

            startActivity(intent)
        }
    }

    private fun applySelectedTheme() {

        val prefs = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        val savedThemes = prefs
            .getStringSet(KEY_SAVED_THEMES, emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        savedThemes.add(selectedThemeKey)

        prefs.edit()
            .putString(KEY_SELECTED_THEME, selectedThemeKey)
            .putStringSet(KEY_SAVED_THEMES, savedThemes.toSet())
            .apply()

        updateApplyButton()

        Toast.makeText(
            this,
            "$selectedThemeName applied successfully!",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateApplyButton() {

        val prefs = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        val currentlyAppliedTheme = prefs.getString(
            KEY_SELECTED_THEME,
            ""
        )

        val isApplied = currentlyAppliedTheme == selectedThemeKey

        if (isApplied) {

            binding.applyThemeButton.text = "Applied"
            binding.applyThemeButton.backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#239B68")
                )

            binding.applyThemeButton.isEnabled = false
            binding.applyThemeButton.alpha = 1f

        } else {

            binding.applyThemeButton.text = "Apply"
            binding.applyThemeButton.backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#9675F5")
                )

            binding.applyThemeButton.isEnabled = true
            binding.applyThemeButton.alpha = 1f
        }
    }

    companion object {

        const val EXTRA_THEME_KEY = "extra_theme_key"

        const val PREFS_NAME = "liquid_caller_preferences"

        const val KEY_SELECTED_THEME = "selected_caller_theme"

        const val KEY_SAVED_THEMES = "saved_theme_keys"
    }
}
