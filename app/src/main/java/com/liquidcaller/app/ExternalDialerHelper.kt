
package com.liquidcaller.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

object ExternalDialerHelper {

    fun openDialer(
        context: Context,
        phoneNumber: String? = null
    ) {
        try {
            val dialUri = if (phoneNumber.isNullOrBlank()) {
                Uri.parse("tel:")
            } else {
                Uri.fromParts("tel", phoneNumber, null)
            }

            val dialerIntent = Intent(
                Intent.ACTION_DIAL,
                dialUri
            )

            val dialerApps = context.packageManager.queryIntentActivities(
                dialerIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )

            // Exclude Liquid Caller itself.
            val externalDialers = dialerApps.filter { resolveInfo ->
                resolveInfo.activityInfo.packageName != context.packageName
            }

            // Prefer a system phone dialer.
            val selectedDialer = externalDialers
                .sortedByDescending { resolveInfo ->
                    val appInfo = resolveInfo.activityInfo.applicationInfo

                    (appInfo.flags and
                            android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                }
                .firstOrNull()

            if (selectedDialer == null) {
                Toast.makeText(
                    context,
                    "No other phone dialer app found on your device.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val externalIntent = Intent(
                Intent.ACTION_DIAL,
                dialUri
            ).apply {
                setClassName(
                    selectedDialer.activityInfo.packageName,
                    selectedDialer.activityInfo.name
                )

                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            context.startActivity(externalIntent)

        } catch (exception: Exception) {
            Toast.makeText(
                context,
                "Unable to open phone dialer.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
