
package com.liquidcaller.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class CallNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == LiquidInCallService.ACTION_END_CALL) {
            Log.d("CallNotificationReceiver", "End call requested")
            LiquidInCallService.endCurrentCall()
        }
    }
}
