
package com.liquidcaller.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.InCallService
import android.util.Log

class LiquidInCallService : InCallService() {

    private var observedCall: Call? = null

    // Incoming calls which have not yet been answered.
    private val incomingCalls: MutableSet<Call> = mutableSetOf()

    // Calls currently receiving incoming alerts.
    private val ringingCalls: MutableSet<Call> = mutableSetOf()

    // Calls which have reached the active state.
    private val activeCalls: MutableSet<Call> = mutableSetOf()

    private val callCallback = object : Call.Callback() {

        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)

            when (state) {

                Call.STATE_RINGING -> {

                    incomingCalls.add(call)

                    if (ringingCalls.add(call)) {
                        CallSoundManager.startIncoming(applicationContext)
                    }

                    Log.d(TAG, "Incoming call is ringing")
                }

                Call.STATE_ACTIVE -> {

                    incomingCalls.remove(call)

                    // Stop ringtone and vibration.
                    if (ringingCalls.remove(call)) {
                        CallSoundManager.stopIncoming()
                    }

                    // Play connected sound only once.
                    if (activeCalls.add(call)) {
                        CallSoundManager.playConnectedSound(applicationContext)
                    }

                    Log.d(TAG, "Call became active")

                    if (!IncomingCallActivity.isActivityVisible) {
                        showOngoingCallNotification(call)
                    }
                }

                Call.STATE_DISCONNECTED -> {

                    Log.d(TAG, "Call disconnected")

                    val wasRinging = ringingCalls.remove(call)

                    if (wasRinging) {
                        CallSoundManager.stopIncoming()
                    }

                    // Only notify for genuinely missed incoming calls.
                    val wasIncoming = incomingCalls.remove(call)

                    if (
                        wasIncoming &&
                        call.details.disconnectCause.code == DisconnectCause.MISSED
                    ) {
                        Log.d(TAG, "Missed incoming call detected")
                        showMissedCallNotification(call)
                    }

                    // Play ended sound only if call was active.
                    val wasActive = activeCalls.remove(call)

                    if (wasActive) {
                        CallSoundManager.playEndedSound(applicationContext)
                    }

                    cancelOngoingCallNotification()
                }
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)

        Log.d(TAG, "Call added")

        currentCall = call
        serviceInstance = this

        observedCall?.unregisterCallback(callCallback)

        observedCall = call
        call.registerCallback(callCallback)

        when (call.state) {

            Call.STATE_RINGING -> {

                incomingCalls.add(call)

                if (ringingCalls.add(call)) {
                    CallSoundManager.startIncoming(applicationContext)
                }

                showIncomingCallScreen(call)
            }

            Call.STATE_ACTIVE -> {

                // Mark as active without playing connected sound.
                activeCalls.add(call)

                if (!IncomingCallActivity.isActivityVisible) {
                    showOngoingCallNotification(call)
                }
            }
        }
    }

    private fun showIncomingCallScreen(call: Call) {

        val phoneNumber =
            call.details.handle?.schemeSpecificPart ?: ""

        val callerName = call.details.callerDisplayName
            ?.takeIf { it.isNotBlank() }
            ?: phoneNumber.ifBlank { "Unknown Caller" }

        val intent = Intent(
            this,
            IncomingCallActivity::class.java
        ).apply {

            putExtra(
                IncomingCallActivity.EXTRA_CALLER_NAME,
                callerName
            )

            putExtra(
                IncomingCallActivity.EXTRA_CALLER_NUMBER,
                phoneNumber
            )

            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

        try {
            startActivity(intent)
            Log.d(TAG, "Incoming call screen opened")
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open incoming call screen", e)
        }
    }

    // ----------------------------------------------------
    // ONGOING CALL NOTIFICATION
    // ----------------------------------------------------

    fun showOngoingCallNotification(call: Call) {

        val soundPrefs = getSharedPreferences(
            SoundSettingsActivity.PREFS_NAME,
            MODE_PRIVATE
        )

        val notificationEnabled = soundPrefs.getBoolean(
            SoundSettingsActivity.KEY_ONGOING_NOTIFICATION,
            true
        )

        if (!notificationEnabled) {
            cancelOngoingCallNotification()
            Log.d(TAG, "Ongoing notification disabled by user")
            return
        }

        createNotificationChannel()

        val phoneNumber =
            call.details.handle?.schemeSpecificPart ?: ""

        val callerName = call.details.callerDisplayName
            ?.takeIf { it.isNotBlank() }
            ?: phoneNumber.ifBlank { "Ongoing call" }

        val openCallIntent = Intent(
            this,
            IncomingCallActivity::class.java
        ).apply {

            putExtra(
                IncomingCallActivity.EXTRA_CALLER_NAME,
                callerName
            )

            putExtra(
                IncomingCallActivity.EXTRA_CALLER_NUMBER,
                phoneNumber
            )

            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_CALL,
            openCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val endCallIntent = Intent(
            this,
            CallNotificationReceiver::class.java
        ).apply {
            action = ACTION_END_CALL
        }

        val endCallPendingIntent = PendingIntent.getBroadcast(
            this,
            REQUEST_END_CALL,
            endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_outgoing)
            .setContentTitle(callerName)
            .setContentText("Ongoing call")
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setPriority(Notification.PRIORITY_HIGH)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "End call",
                endCallPendingIntent
            )
            .build()

        try {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, notification)

            Log.d(TAG, "Ongoing call notification displayed")

        } catch (e: Exception) {
            Log.e(TAG, "Unable to display ongoing call notification", e)
        }
    }

    // ----------------------------------------------------
    // MISSED CALL NOTIFICATION
    // ----------------------------------------------------

    private fun showMissedCallNotification(call: Call) {

        val soundPrefs = getSharedPreferences(
            SoundSettingsActivity.PREFS_NAME,
            MODE_PRIVATE
        )

        val notificationEnabled = soundPrefs.getBoolean(
            SoundSettingsActivity.KEY_MISSED_NOTIFICATION,
            true
        )

        if (!notificationEnabled) {
            Log.d(TAG, "Missed call notification disabled by user")
            return
        }

        createMissedCallNotificationChannel()

        val phoneNumber =
            call.details.handle?.schemeSpecificPart ?: ""

        val callerName = call.details.callerDisplayName
            ?.takeIf { it.isNotBlank() }
            ?: phoneNumber.ifBlank { "Unknown Caller" }

        val openAppIntent = Intent(
            this,
            CallHistoryActivity::class.java
        ).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_MISSED_CALL,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notificationText = if (phoneNumber.isNotBlank()) {
            "Missed call · $phoneNumber"
        } else {
            "You have a missed call"
        }

        val notification = Notification.Builder(
            this,
            MISSED_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_call_missed)
            .setContentTitle(callerName)
            .setContentText(notificationText)
            .setCategory(Notification.CATEGORY_MISSED_CALL)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setPriority(Notification.PRIORITY_DEFAULT)
            .build()

        try {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_MISSED_CALL, notification)

            Log.d(TAG, "Missed call notification displayed")

        } catch (e: Exception) {
            Log.e(TAG, "Unable to display missed call notification", e)
        }
    }

    private fun createMissedCallNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                MISSED_CHANNEL_ID,
                "Missed calls",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for missed incoming calls"
                setShowBadge(true)
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    // ----------------------------------------------------
    // ONGOING NOTIFICATION CHANNEL
    // ----------------------------------------------------

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ongoing calls",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for active phone calls"
                setSound(null, null)
                enableVibration(false)
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun cancelOngoingCallNotification() {
        getSystemService(NotificationManager::class.java)
            .cancel(NOTIFICATION_ID)
    }

    // ----------------------------------------------------
    // SPEAKER AND MUTE
    // ----------------------------------------------------

    fun setSpeakerEnabled(enabled: Boolean) {
        try {
            setAudioRoute(
                if (enabled) {
                    CallAudioState.ROUTE_SPEAKER
                } else {
                    CallAudioState.ROUTE_EARPIECE
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unable to change speaker route", e)
        }
    }

    fun setCallMuted(muted: Boolean) {
        try {
            setMuted(muted)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to change mute state", e)
        }
    }

    fun isSpeakerEnabled(): Boolean {
        val route = callAudioState?.route ?: 0
        return (route and CallAudioState.ROUTE_SPEAKER) != 0
    }

    fun isCallMuted(): Boolean =
        callAudioState?.isMuted ?: false

    // ----------------------------------------------------
    // CALL REMOVED
    // ----------------------------------------------------

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)

        Log.d(TAG, "Call removed")

        call.unregisterCallback(callCallback)

        incomingCalls.remove(call)

        if (ringingCalls.remove(call)) {
            CallSoundManager.stopIncoming()
        }

        activeCalls.remove(call)

        if (observedCall == call) {
            observedCall = null
        }

        if (currentCall == call) {
            currentCall = null
        }

        cancelOngoingCallNotification()

        if (currentCall == null) {
            serviceInstance = null
        }
    }

    override fun onDestroy() {

        CallSoundManager.stopIncoming()

        observedCall?.unregisterCallback(callCallback)
        observedCall = null

        incomingCalls.clear()
        ringingCalls.clear()
        activeCalls.clear()

        if (serviceInstance == this) {
            serviceInstance = null
        }

        super.onDestroy()
    }

    // ----------------------------------------------------
    // COMPANION
    // ----------------------------------------------------

    companion object {

        private const val TAG = "LiquidInCallService"

        const val ACTION_END_CALL =
            "com.liquidcaller.app.ACTION_END_CALL"

        private const val CHANNEL_ID = "liquid_ongoing_calls"
        private const val MISSED_CHANNEL_ID = "liquid_missed_calls"

        private const val NOTIFICATION_ID = 2001
        private const val REQUEST_OPEN_CALL = 2002
        private const val REQUEST_END_CALL = 2003

        private const val NOTIFICATION_MISSED_CALL = 2004
        private const val REQUEST_MISSED_CALL = 2005

        @Volatile
        var currentCall: Call? = null
            private set

        @Volatile
        private var serviceInstance: LiquidInCallService? = null

        fun setSpeaker(enabled: Boolean) {
            serviceInstance?.setSpeakerEnabled(enabled)
        }

        fun setMute(muted: Boolean) {
            serviceInstance?.setCallMuted(muted)
        }

        fun isSpeakerOn(): Boolean =
            serviceInstance?.isSpeakerEnabled() ?: false

        fun isMuted(): Boolean =
            serviceInstance?.isCallMuted() ?: false

        fun endCurrentCall() {
            try {
                currentCall?.disconnect()
            } catch (e: Exception) {
                Log.e(TAG, "Unable to end call", e)
            }
        }

        fun showNotificationIfNeeded() {

            val service = serviceInstance ?: return
            val call = currentCall ?: return

            val enabled = service.getSharedPreferences(
                SoundSettingsActivity.PREFS_NAME,
                MODE_PRIVATE
            ).getBoolean(
                SoundSettingsActivity.KEY_ONGOING_NOTIFICATION,
                true
            )

            if (!enabled) {
                service.cancelOngoingCallNotification()
                return
            }

            if (IncomingCallActivity.isActivityVisible) {
                return
            }

            if (call.state == Call.STATE_ACTIVE) {
                service.showOngoingCallNotification(call)
            }
        }

        fun cancelNotification() {
            serviceInstance?.cancelOngoingCallNotification()
        }
    }
}
