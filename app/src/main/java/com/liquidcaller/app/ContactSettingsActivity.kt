
package com.liquidcaller.app

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.liquidcaller.app.ads.AdManager
import com.liquidcaller.app.databinding.ActivityContactSettingsBinding

class ContactSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactSettingsBinding

    companion object {
        private const val PREFS_NAME = "liquid_caller_contact_settings"

        private const val KEY_CONTACT_PHOTOS = "contact_photos_enabled"
        private const val KEY_CONTACT_NAME = "contact_name_enabled"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityContactSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        loadPreferences()
        setupClickListeners()
        updatePermissionStatus()

        // Load Contacts Settings Native Media Ad
        AdManager.loadNativeAd(
            this,
            binding.contactsNativeAdContainer,
            R.string.admob_contacts_native_id
        )
    }

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.contactSettingsRoot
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

    private fun loadPreferences() {

        val preferences = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        binding.contactPhotoSwitch.isChecked =
            preferences.getBoolean(KEY_CONTACT_PHOTOS, true)

        binding.contactNameSwitch.isChecked =
            preferences.getBoolean(KEY_CONTACT_NAME, true)
    }

    private fun setupClickListeners() {

        binding.contactSettingsBackButton.setOnClickListener {
            finish()
        }

        binding.contactPhotoSwitch.setOnCheckedChangeListener { _, isChecked ->

            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_CONTACT_PHOTOS, isChecked)
                .apply()
        }

        binding.contactNameSwitch.setOnCheckedChangeListener { _, isChecked ->

            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_CONTACT_NAME, isChecked)
                .apply()
        }

        binding.contactsPermissionCard.setOnClickListener {
            openAppSettings()
        }
    }

    private fun updatePermissionStatus() {

        val permissionGranted = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (permissionGranted) {
            binding.contactsPermissionStatus.text =
                "Permission granted · Tap to manage"
        } else {
            binding.contactsPermissionStatus.text =
                "Permission not granted · Tap to manage"
        }
    }

    private fun openAppSettings() {

        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        ).apply {
            data = Uri.fromParts(
                "package",
                packageName,
                null
            )
        }

        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()

        if (::binding.isInitialized) {
            updatePermissionStatus()
        }
    }

    override fun onDestroy() {
        if (::binding.isInitialized) {
            AdManager.destroyNativeAd(
                binding.contactsNativeAdContainer
            )
        }

        super.onDestroy()
    }
}
