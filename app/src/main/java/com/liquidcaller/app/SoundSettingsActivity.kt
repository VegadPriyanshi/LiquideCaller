
package com.liquidcaller.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.liquidcaller.app.databinding.ActivitySoundSettingsBinding
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SoundSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySoundSettingsBinding

    private val prefs by lazy {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
    }

    private val ringtonePicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->

            if (result.resultCode == Activity.RESULT_OK) {
                val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    result.data?.getParcelableExtra(
                        RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                        Uri::class.java
                    )
                } else {
                    @Suppress("DEPRECATION")
                    result.data?.getParcelableExtra(
                        RingtoneManager.EXTRA_RINGTONE_PICKED_URI
                    )
                }

                prefs.edit()
                    .putString(KEY_RINGTONE_URI, uri?.toString())
                    .apply()

                updateRingtoneText()
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updateNotificationPermissionStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySoundSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()

        setupBackButton()
        setupSwitches()
        setupRingtoneSelection()
        setupNotificationPermission()
    }


    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun setupBackButton() {
        binding.soundSettingsBackButton.setOnClickListener {
            finish()
        }
    }

    private fun setupSwitches() {

        binding.vibrationSwitch.isChecked =
            prefs.getBoolean(KEY_VIBRATION, true)

        binding.callConnectedSwitch.isChecked =
            prefs.getBoolean(KEY_CONNECTED_SOUND, true)

        binding.callEndedSwitch.isChecked =
            prefs.getBoolean(KEY_ENDED_SOUND, true)

        binding.missedCallSwitch.isChecked =
            prefs.getBoolean(KEY_MISSED_NOTIFICATION, true)

        binding.ongoingCallSwitch.isChecked =
            prefs.getBoolean(KEY_ONGOING_NOTIFICATION, true)

        binding.vibrationSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(KEY_VIBRATION, checked).apply()
        }

        binding.callConnectedSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(KEY_CONNECTED_SOUND, checked).apply()
        }

        binding.callEndedSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(KEY_ENDED_SOUND, checked).apply()
        }

        binding.missedCallSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(KEY_MISSED_NOTIFICATION, checked).apply()
        }

        binding.ongoingCallSwitch.setOnCheckedChangeListener { _, checked ->

            prefs.edit()
                .putBoolean(KEY_ONGOING_NOTIFICATION, checked)
                .apply()

            if (checked) {
                LiquidInCallService.showNotificationIfNeeded()
            } else {
                LiquidInCallService.cancelNotification()
            }
        }
    }

    private fun setupRingtoneSelection() {
        updateRingtoneText()

        binding.ringtoneSelection.setOnClickListener {

            val savedUri = prefs.getString(KEY_RINGTONE_URI, null)

            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                    RingtoneManager.TYPE_RINGTONE
                )

                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_TITLE,
                    "Select Call Ringtone"
                )

                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,
                    true
                )

                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,
                    false
                )

                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                    savedUri?.let { Uri.parse(it) }
                        ?: RingtoneManager.getDefaultUri(
                            RingtoneManager.TYPE_RINGTONE
                        )
                )
            }

            ringtonePicker.launch(intent)
        }
    }

    private fun updateRingtoneText() {

        val savedUri = prefs.getString(KEY_RINGTONE_URI, null)

        val ringtoneUri = savedUri?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val ringtone = RingtoneManager.getRingtone(this, ringtoneUri)

        binding.selectedRingtoneText.text =
            ringtone?.getTitle(this) ?: "Default ringtone"
    }

    private fun setupNotificationPermission() {

        binding.notificationPermissionRow.setOnClickListener {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                val granted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

                if (!granted) {
                    notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                } else {
                    openNotificationSettings()
                }

            } else {
                openNotificationSettings()
            }
        }

        updateNotificationPermissionStatus()
    }

    private fun updateNotificationPermissionStatus() {

        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        binding.notificationPermissionStatus.text =
            if (granted) {
                "Permission granted · Tap to manage"
            } else {
                "Permission not granted · Tap to enable"
            }
    }

    private fun openNotificationSettings() {

        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }

        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        updateNotificationPermissionStatus()
    }

    companion object {

        const val PREFS_NAME = "liquid_caller_sound_settings"

        const val KEY_RINGTONE_URI = "ringtone_uri"
        const val KEY_VIBRATION = "vibration_enabled"
        const val KEY_CONNECTED_SOUND = "call_connected_sound"
        const val KEY_ENDED_SOUND = "call_ended_sound"
        const val KEY_MISSED_NOTIFICATION = "missed_call_notification"
        const val KEY_ONGOING_NOTIFICATION = "ongoing_call_notification"
    }
}
