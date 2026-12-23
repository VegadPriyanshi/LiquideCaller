package com.liquidcaller.app.ads

import android.content.Context
import android.util.Log
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

object RemoteConfigManager {

    private const val TAG = "LiquidRemoteConfig"

    private val remoteConfig: FirebaseRemoteConfig by lazy {
        FirebaseRemoteConfig.getInstance()
    }

    @Volatile
    private var initializationComplete = false

    private var initializationStarted = false

    private val readyCallbacks = mutableListOf<() -> Unit>()

    object Keys {
        const val SPLASH_BANNER_ENABLED =
            "ad_splash_banner_enabled"

        const val SPLASH_INTERSTITIAL_ENABLED =
            "ad_splash_interstitial_enabled"

        const val ONBOARDING_NATIVE_1_ENABLED =
            "ad_onboarding_native_1_enabled"

        const val ONBOARDING_NATIVE_4_ENABLED =
            "ad_onboarding_native_4_enabled"

        const val ONBOARDING_FULL_NATIVE_ENABLED =
            "ad_onboarding_full_native_enabled"

        const val ONBOARDING_INTERSTITIAL_ENABLED =
            "ad_onboarding_interstitial_enabled"

        const val SETTINGS_INCOMING_NATIVE_ENABLED =
            "ad_settings_incoming_native_enabled"

        const val CONTACTS_NATIVE_ENABLED =
            "ad_contacts_native_enabled"

        const val TEMPLATE_INTERSTITIAL_ENABLED =
            "ad_template_interstitial_enabled"
    }

    fun initialize(context: Context) {

        if (initializationStarted || initializationComplete) {
            return
        }

        initializationStarted = true

        val defaults = mapOf(
            // Splash banner defaults to false.
            Keys.SPLASH_BANNER_ENABLED to false,

            Keys.SPLASH_INTERSTITIAL_ENABLED to true,
            Keys.ONBOARDING_NATIVE_1_ENABLED to true,
            Keys.ONBOARDING_NATIVE_4_ENABLED to true,
            Keys.ONBOARDING_FULL_NATIVE_ENABLED to true,
            Keys.ONBOARDING_INTERSTITIAL_ENABLED to true,
            Keys.SETTINGS_INCOMING_NATIVE_ENABLED to true,
            Keys.CONTACTS_NATIVE_ENABLED to true,
            Keys.TEMPLATE_INTERSTITIAL_ENABLED to true
        )

        val settings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(0)
            .build()

        remoteConfig.setConfigSettingsAsync(settings)
            .addOnCompleteListener { settingsTask ->

                if (!settingsTask.isSuccessful) {
                    Log.e(
                        TAG,
                        "Remote Config settings failed",
                        settingsTask.exception
                    )

                    markInitializationComplete()
                    return@addOnCompleteListener
                }

                remoteConfig.setDefaultsAsync(defaults)
                    .addOnCompleteListener { defaultsTask ->

                        if (!defaultsTask.isSuccessful) {
                            Log.e(
                                TAG,
                                "Remote Config defaults failed",
                                defaultsTask.exception
                            )
                        }

                        remoteConfig.fetchAndActivate()
                            .addOnCompleteListener { fetchTask ->

                                if (fetchTask.isSuccessful) {
                                    Log.d(
                                        TAG,
                                        "Remote Config activated: ${fetchTask.result}"
                                    )

                                    Log.d(
                                        TAG,
                                        "Splash banner enabled: ${
                                            remoteConfig.getBoolean(
                                                Keys.SPLASH_BANNER_ENABLED
                                            )
                                        }"
                                    )

                                } else {
                                    Log.e(
                                        TAG,
                                        "Remote Config fetch failed",
                                        fetchTask.exception
                                    )
                                }

                                markInitializationComplete()
                            }
                    }
            }
    }

    /**
     * Runs the callback only after Remote Config initialization
     * and fetchAndActivate have completed.
     */
    fun whenReady(onReady: () -> Unit) {

        if (initializationComplete) {
            onReady()
            return
        }

        readyCallbacks.add(onReady)

        // In case initialize() has not started for any reason.
        if (!initializationStarted) {
            Log.e(
                TAG,
                "Remote Config initialization has not started"
            )
        }
    }

    private fun markInitializationComplete() {

        initializationComplete = true

        Log.d(TAG, "Remote Config initialization completed")

        val callbacks = readyCallbacks.toList()
        readyCallbacks.clear()

        callbacks.forEach { callback ->
            callback()
        }
    }

    fun isAdEnabled(key: String): Boolean {

        if (!initializationComplete) {
            Log.w(
                TAG,
                "Remote Config not ready. Ad disabled for key: $key"
            )
            return false
        }

        val enabled = remoteConfig.getBoolean(key)

        Log.d(
            TAG,
            "Ad key: $key, enabled: $enabled"
        )

        return enabled
    }
}