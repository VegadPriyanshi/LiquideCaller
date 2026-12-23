
package com.liquidcaller.app

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.liquidcaller.app.databinding.ActivityDefaultPhonePermissionBinding

class DefaultPhonePermissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDefaultPhonePermissionBinding

    private var mainActivityOpened = false

    private val dialerRoleLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (isDefaultDialer()) {
                openMainActivity()
            } else {
                Toast.makeText(
                    this,
                    "Please select Liquid Caller as your default phone app.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding =
            ActivityDefaultPhonePermissionBinding.inflate(layoutInflater)

        setContentView(binding.root)

        if (isDefaultDialer()) {
            openMainActivity()
            return
        }

        binding.dialerPermissionButton.setOnClickListener {
            requestDefaultDialer()
        }
    }

    override fun onResume() {
        super.onResume()

        if (
            ::binding.isInitialized &&
            isDefaultDialer()
        ) {
            openMainActivity()
        }
    }

    private fun requestDefaultDialer() {

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                val roleManager =
                    getSystemService(RoleManager::class.java)

                if (
                    roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
                ) {

                    if (roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                        openMainActivity()
                        return
                    }

                    val intent =
                        roleManager.createRequestRoleIntent(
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
                "Unable to open Default Phone App settings.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun isDefaultDialer(): Boolean {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            val roleManager =
                getSystemService(RoleManager::class.java)

            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true

        } else {

            val telecomManager =
                getSystemService(TELECOM_SERVICE) as TelecomManager

            telecomManager.defaultDialerPackage == packageName
        }
    }

    private fun openMainActivity() {

        if (mainActivityOpened) return

        mainActivityOpened = true

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        startActivity(intent)
        finish()
    }
}
