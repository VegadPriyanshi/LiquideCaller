
package com.liquidcaller.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.liquidcaller.app.ads.AdManager
import com.liquidcaller.app.databinding.ActivityIncomingCallSettingsBinding
import java.io.File

class IncomingCallSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIncomingCallSettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityIncomingCallSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        loadActiveTheme()

        binding.settingsBackButton.setOnClickListener {
            finish()
        }

        binding.previewCallButton.setOnClickListener {

            val intent = Intent(
                this,
                IncomingCallActivity::class.java
            ).apply {
                putExtra(IncomingCallActivity.EXTRA_PREVIEW_MODE, true)
                putExtra(IncomingCallActivity.EXTRA_CALLER_NAME, "John Davis")
                putExtra(IncomingCallActivity.EXTRA_CALLER_NUMBER, "+1 234 567 890")
            }

            startActivity(intent)
        }

        // Load Incoming Call Settings Native Media Ad
        AdManager.loadNativeAd(
            this,
            binding.incomingCallNativeAdContainer,
            R.string.admob_incoming_call_native_id
        )
    }

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.incomingSettingsRoot
        ) { view, insets ->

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

    private fun loadActiveTheme() {

        ThemeRepository.initialize(applicationContext)

        val prefs = getSharedPreferences(
            ThemePreviewActivity.PREFS_NAME,
            MODE_PRIVATE
        )

        val selectedThemeKey = prefs.getString(
            ThemePreviewActivity.KEY_SELECTED_THEME,
            "purple"
        ) ?: "purple"

        val theme = ThemeRepository.getThemeByKey(selectedThemeKey)
            ?: ThemeRepository.getThemeByKey("purple")

        if (theme == null) {

            binding.activeThemeName.text = "Purple Dream"
            binding.activeThemeCategory.text = "Default theme"

            loadWallpaper(R.drawable.wallpaper_purple_neon)
            return
        }

        binding.activeThemeName.text = theme.name

        binding.activeThemeCategory.text =
            if (theme.isCustom) "Custom gallery theme"
            else if (theme.isOnline) "Online theme"
            else theme.category

        when {

            !theme.thumbnailUrl.isNullOrBlank() -> {
                loadWallpaper(theme.thumbnailUrl!!)
            }

            theme.isCustom &&
                    !theme.customWallpaperPath.isNullOrBlank() -> {

                val file = File(theme.customWallpaperPath!!)

                if (file.exists()) {
                    loadWallpaper(file)
                } else {
                    loadWallpaper(R.drawable.wallpaper_purple_neon)
                }
            }

            theme.isOnline &&
                    !theme.wallpaperUrl.isNullOrBlank() -> {

                loadWallpaper(theme.wallpaperUrl!!)
            }

            theme.wallpaperRes != 0 -> {
                loadWallpaper(theme.wallpaperRes)
            }

            else -> {
                loadWallpaper(R.drawable.wallpaper_purple_neon)
            }
        }
    }

    private fun loadWallpaper(source: Any) {

        Glide.with(this)
            .load(source)
            .override(900, 1200)
            .centerCrop()
            .error(R.drawable.wallpaper_purple_neon)
            .into(binding.activeThemeWallpaper)
    }

    override fun onDestroy() {

        if (::binding.isInitialized) {
            AdManager.destroyNativeAd(
                binding.incomingCallNativeAdContainer
            )
        }

        super.onDestroy()
    }
}
