
package com.liquidcaller.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.liquidcaller.app.databinding.ActivityCallHistoryBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CallHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallHistoryBinding
    private lateinit var callHistoryAdapter: CallHistoryAdapter

    private var showMissedOnly = false

    private val callLogPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->

            if (granted) {
                loadCallHistory()
            } else {
                showPermissionRequired()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCallHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupFilters()

        binding.btnGrantPermission.setOnClickListener {
            requestCallLogPermission()
        }

        checkPermissionAndLoad()
    }

    override fun onResume() {
        super.onResume()

        if (::binding.isInitialized && hasCallLogPermission()) {
            loadCallHistory()
        }
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        callHistoryAdapter = CallHistoryAdapter { phoneNumber ->
            openDialer(phoneNumber)
        }

        binding.recyclerCallHistory.apply {
            layoutManager = LinearLayoutManager(this@CallHistoryActivity)
            adapter = callHistoryAdapter
        }
    }

    private fun setupFilters() {
        binding.btnRecentCalls.setOnClickListener {
            showMissedOnly = false
            updateFilterButtons()
            checkPermissionAndLoad()
        }

        binding.btnMissedCalls.setOnClickListener {
            showMissedOnly = true
            updateFilterButtons()
            checkPermissionAndLoad()
        }

        updateFilterButtons()
    }

    private fun updateFilterButtons() {

        val selectedBackground = ContextCompat.getColor(
            this,
            R.color.accent_purple
        )

        val unselectedBackground = ContextCompat.getColor(
            this,
            R.color.card_background
        )

        val selectedText = ContextCompat.getColor(
            this,
            android.R.color.white
        )

        val unselectedText = ContextCompat.getColor(
            this,
            R.color.text_primary
        )

        if (showMissedOnly) {

            // Missed Calls Selected
            binding.btnMissedCalls.backgroundTintList =
                android.content.res.ColorStateList.valueOf(selectedBackground)

            binding.btnMissedCalls.setTextColor(selectedText)

            // All Unselected
            binding.btnRecentCalls.backgroundTintList =
                android.content.res.ColorStateList.valueOf(unselectedBackground)

            binding.btnRecentCalls.setTextColor(unselectedText)

        } else {

            // All Selected
            binding.btnRecentCalls.backgroundTintList =
                android.content.res.ColorStateList.valueOf(selectedBackground)

            binding.btnRecentCalls.setTextColor(selectedText)

            // Missed Calls Unselected
            binding.btnMissedCalls.backgroundTintList =
                android.content.res.ColorStateList.valueOf(unselectedBackground)

            binding.btnMissedCalls.setTextColor(unselectedText)
        }
    }

    private fun checkPermissionAndLoad() {
        if (hasCallLogPermission()) {
            loadCallHistory()
        } else {
            showPermissionRequired()
        }
    }

    private fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCallLogPermission() {
        callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
    }

    private fun showPermissionRequired() {
        binding.permissionPanel.visibility = View.VISIBLE
        binding.recyclerCallHistory.visibility = View.GONE
        binding.emptyState.visibility = View.GONE
    }

    private fun loadCallHistory() {
        binding.permissionPanel.visibility = View.GONE
        binding.emptyState.visibility = View.GONE
        binding.recyclerCallHistory.visibility = View.VISIBLE

        lifecycleScope.launch {
            val calls = withContext(Dispatchers.IO) {
                readCallHistory()
            }

            callHistoryAdapter.submitList(calls)

            if (calls.isEmpty()) {
                binding.recyclerCallHistory.visibility = View.GONE
                binding.emptyState.visibility = View.VISIBLE

                binding.tvEmptyMessage.text = if (showMissedOnly) {
                    "No missed calls found"
                } else {
                    "No calls found"
                }
            } else {
                binding.recyclerCallHistory.visibility = View.VISIBLE
                binding.emptyState.visibility = View.GONE
            }
        }
    }

    private fun readCallHistory(): List<CallHistoryItem> {
        val result = mutableListOf<CallHistoryItem>()

        if (!hasCallLogPermission()) return result

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )

        val selection: String?
        val selectionArgs: Array<String>?

        if (showMissedOnly) {
            selection = "${CallLog.Calls.TYPE} = ?"
            selectionArgs = arrayOf(CallLog.Calls.MISSED_TYPE.toString())
        } else {
            selection = null
            selectionArgs = null
        }

        val uri = CallLog.Calls.CONTENT_URI.buildUpon()
            .appendQueryParameter("limit", "100")
            .build()

        try {
            contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durationIndex = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val number = cursor.getString(numberIndex).orEmpty()
                    val name = cursor.getString(nameIndex)
                    val type = cursor.getInt(typeIndex)
                    val date = cursor.getLong(dateIndex)
                    val duration = cursor.getLong(durationIndex)

                    val displayName = name?.takeIf { it.isNotBlank() }
                        ?: number.takeIf { it.isNotBlank() }
                        ?: "Unknown Caller"

                    val callType = when (type) {
                        CallLog.Calls.INCOMING_TYPE -> "Incoming call"
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing call"
                        CallLog.Calls.MISSED_TYPE -> "Missed call"
                        CallLog.Calls.REJECTED_TYPE -> "Rejected call"
                        CallLog.Calls.BLOCKED_TYPE -> "Blocked call"
                        else -> "Call"
                    }

                    result.add(
                        CallHistoryItem(
                            id = id,
                            name = displayName,
                            number = number,
                            type = type,
                            typeLabel = callType,
                            date = date,
                            duration = duration
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return result
    }


    private fun openDialer(phoneNumber: String) {

        if (phoneNumber.isBlank()) {
            return
        }

        try {

            val dialerIntent = Intent(
                Intent.ACTION_DIAL,
                Uri.fromParts("tel", phoneNumber, null)
            )

            val dialerApps = packageManager.queryIntentActivities(
                dialerIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )

            // Liquid Caller સિવાયના Phone Dialer શોધો.
            val externalDialers = dialerApps.filter { resolveInfo ->

                resolveInfo.activityInfo.packageName != packageName
            }

            val selectedDialer = externalDialers
                .sortedByDescending { resolveInfo ->

                    val appInfo = resolveInfo.activityInfo.applicationInfo

                    (appInfo.flags and
                            android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                }
                .firstOrNull()

            if (selectedDialer != null) {

                val externalIntent = Intent(
                    Intent.ACTION_DIAL,
                    Uri.fromParts("tel", phoneNumber, null)
                ).apply {

                    setClassName(
                        selectedDialer.activityInfo.packageName,
                        selectedDialer.activityInfo.name
                    )
                }

                startActivity(externalIntent)

            } else {

                Toast.makeText(
                    this,
                    "No external Phone Dialer found.",
                    Toast.LENGTH_LONG
                ).show()
            }

        } catch (exception: Exception) {

            exception.printStackTrace()

            Toast.makeText(
                this,
                "Unable to open Phone Dialer.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

}
