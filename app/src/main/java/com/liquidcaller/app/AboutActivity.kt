
package com.liquidcaller.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.liquidcaller.app.databinding.ActivityAboutBinding
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupVersion()
        setupClickListeners()
    }

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(binding.aboutRoot) { view, insets ->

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

    private fun setupVersion() {

        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            null
        }

        binding.aboutVersionText.text =
            "Version ${versionName ?: "1.0"}"
    }

    private fun setupClickListeners() {

        binding.aboutBackButton.setOnClickListener {
            finish()
        }

        binding.shareAppButton.setOnClickListener {
            shareApp()
        }
    }




    private fun shareApp() {
        try {
            // Installed APK location
            val apkFile = File(applicationInfo.sourceDir)

            // Copy APK into cache directory
            val shareDirectory = File(cacheDir, "shared_apk")
            if (!shareDirectory.exists()) {
                shareDirectory.mkdirs()
            }

            val sharedApk = File(shareDirectory, "LiquidCaller.apk")

            apkFile.inputStream().use { input ->
                sharedApk.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Generate secure APK URI
            val apkUri: Uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                sharedApk
            )

            // Share APK
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, apkUri)
                putExtra(Intent.EXTRA_SUBJECT, "Liquid Caller App")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Install Liquid Caller and enjoy a fresh calling experience!"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(
                Intent.createChooser(shareIntent, "Share Liquid Caller")
            )

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
