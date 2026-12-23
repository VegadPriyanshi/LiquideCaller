
package com.liquidcaller.app

import android.app.Application
import android.app.UiModeManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.gms.ads.MobileAds
import com.liquidcaller.app.ads.RemoteConfigManager

class LiquidCallerApp : Application() {

    override fun onCreate() {
        super.onCreate()

        applySavedTheme()

        // Initialize Firebase Remote Config.
        RemoteConfigManager.initialize(this)

        // Initialize Google Mobile Ads only once.
        MobileAds.initialize(this)
    }

    private fun applySavedTheme() {

        val preferences = getSharedPreferences(
            "liquid_caller_appearance",
            MODE_PRIVATE
        )

        val selectedAppearance = preferences.getString(
            "selected_appearance",
            "light"
        )

        val nightMode = when (selectedAppearance) {

            "dark" -> AppCompatDelegate.MODE_NIGHT_YES

            "light" -> AppCompatDelegate.MODE_NIGHT_NO

            "system" -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

            else -> AppCompatDelegate.MODE_NIGHT_NO
        }

        // Apply selected appearance to Android system splash screen.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            val uiModeManager =
                getSystemService(UiModeManager::class.java)

            val systemNightMode = when (selectedAppearance) {

                "dark" -> UiModeManager.MODE_NIGHT_YES

                "light" -> UiModeManager.MODE_NIGHT_NO

                "system" -> UiModeManager.MODE_NIGHT_AUTO

                else -> UiModeManager.MODE_NIGHT_NO
            }

            uiModeManager.setApplicationNightMode(systemNightMode)
        }

        // Apply selected appearance to app activities.
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }
}
