
package com.liquidcaller.app

import android.Manifest
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.liquidcaller.app.databinding.ActivityPermissionsPrivacyBinding

class PermissionsPrivacyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPermissionsPrivacyBinding

    private val contactsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updatePermissionStatuses()
        }

    private val callLogPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updatePermissionStatuses()
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            updatePermissionStatuses()
        }

    private val dialerRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            updatePermissionStatuses()

            if (isDefaultDialer()) {
                Toast.makeText(
                    this,
                    "Liquid Caller is now your default phone app.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPermissionsPrivacyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupClickListeners()
        updatePermissionStatuses()
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.permissionsRoot) { view, insets ->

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

    private fun setupClickListeners() {

        binding.permissionsBackButton.setOnClickListener {
            finish()
        }

        binding.contactsPermissionRow.setOnClickListener {
            handleRuntimePermission(
                Manifest.permission.READ_CONTACTS,
                contactsPermissionLauncher
            )
        }

        binding.callLogPermissionRow.setOnClickListener {
            handleRuntimePermission(
                Manifest.permission.READ_CALL_LOG,
                callLogPermissionLauncher
            )
        }

        binding.notificationsPermissionRow.setOnClickListener {
            handleNotificationPermission()
        }

        binding.defaultPhoneRow.setOnClickListener {
            requestDefaultDialer()
        }

        binding.privacyInformationRow.setOnClickListener {
            showPrivacyInformation()
        }
    }

    private fun handleRuntimePermission(
        permission: String,
        launcher: androidx.activity.result.ActivityResultLauncher<String>
    ) {
        val granted = ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            openAppSettings()
        } else {
            launcher.launch(permission)
        }
    }

    private fun handleNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
                return
            }
        }

        openNotificationSettings()
    }

    private fun requestDefaultDialer() {

        try {
            if (isDefaultDialer()) {
                Toast.makeText(
                    this,
                    "Liquid Caller is already your default phone app.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                val roleManager = getSystemService(RoleManager::class.java)

                if (
                    roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
                ) {
                    val intent = roleManager.createRequestRoleIntent(
                        RoleManager.ROLE_DIALER
                    )
                    dialerRoleLauncher.launch(intent)
                } else {
                    Toast.makeText(
                        this,
                        "Default Phone App role is not available.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } else {

                val intent = Intent(
                    TelecomManager.ACTION_CHANGE_DEFAULT_DIALER
                ).putExtra(
                    TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                    packageName
                )

                dialerRoleLauncher.launch(intent)
            }

        } catch (exception: Exception) {
            Toast.makeText(
                this,
                "Unable to open Default Phone App selection.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun isDefaultDialer(): Boolean {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            val roleManager = getSystemService(RoleManager::class.java)

            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true

        } else {

            val telecomManager =
                getSystemService(TELECOM_SERVICE) as TelecomManager

            telecomManager.defaultDialerPackage == packageName
        }
    }

    private fun updatePermissionStatuses() {

        val contactsGranted = isPermissionGranted(
            Manifest.permission.READ_CONTACTS
        )

        val callLogGranted = isPermissionGranted(
            Manifest.permission.READ_CALL_LOG
        )

        val notificationsGranted = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        binding.contactsPermissionStatus.text =
            if (contactsGranted) "Permission granted · Tap to manage"
            else "Permission not granted · Tap to enable"

        binding.callLogPermissionStatus.text =
            if (callLogGranted) "Permission granted · Tap to manage"
            else "Permission not granted · Tap to enable"

        binding.notificationsPermissionStatus.text =
            if (notificationsGranted) "Notifications allowed · Tap to manage"
            else "Notifications not allowed · Tap to enable"

        binding.defaultPhoneStatus.text =
            if (isDefaultDialer()) {
                "Liquid Caller is your default phone app"
            } else {
                "Another app is currently your default phone app"
            }

        binding.contactsPermissionStatus.setTextColor(
            statusColor(contactsGranted)
        )

        binding.callLogPermissionStatus.setTextColor(
            statusColor(callLogGranted)
        )

        binding.notificationsPermissionStatus.setTextColor(
            statusColor(notificationsGranted)
        )

        binding.defaultPhoneStatus.setTextColor(
            statusColor(isDefaultDialer())
        )
    }

    private fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun statusColor(granted: Boolean): Int {
        return ContextCompat.getColor(
            this,
            if (granted) R.color.permission_granted
            else R.color.permission_denied
        )
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }

    private fun showPrivacyInformation() {

        AlertDialog.Builder(this)
            .setTitle("Privacy Information")
            .setMessage(
                "Liquid Caller uses the following permissions to provide its features:\n\n" +
                        "• Contacts: To display contact names and related contact information.\n\n" +
                        "• Call Log: To display call history and recent call details.\n\n" +
                        "• Notifications: To show missed call and ongoing call notifications.\n\n" +
                        "• Default Phone App: To provide the calling experience through Liquid Caller.\n\n" +
                        "You can manage or revoke permissions anytime from your device settings. " +
                        "Some app features may not work without the required permissions."
            )
            .setPositiveButton("Got it", null)
            .show()
    }

    override fun onResume() {
        super.onResume()

        if (::binding.isInitialized) {
            updatePermissionStatuses()
        }
    }
}
