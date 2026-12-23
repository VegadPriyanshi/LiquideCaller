
package com.liquidcaller.app

import android.Manifest
import android.animation.Animator
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.VideoProfile
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.google.android.material.card.MaterialCardView
import com.liquidcaller.app.databinding.ActivityIncomingCallBinding
import java.io.File

class IncomingCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIncomingCallBinding

    private var currentCall: Call? = null

    private var callStartTime = 0L

    private var isMuted = false
    private var isSpeakerOn = false

    private var selectedThemeKey = "purple"

    private var isPreviewMode = false

    private val buttonAnimators = mutableListOf<Animator>()

    private var pendingAnimationRunnable: Runnable? = null

    private val timerHandler = Handler(Looper.getMainLooper())

    private val timerRunnable = object : Runnable {
        override fun run() {

            if (callStartTime == 0L) return

            val elapsedSeconds =
                (SystemClock.elapsedRealtime() - callStartTime) / 1000

            val minutes = elapsedSeconds / 60
            val seconds = elapsedSeconds % 60

            binding.activeCallDuration.text =
                String.format("%02d:%02d", minutes, seconds)

            timerHandler.postDelayed(this, 1000)
        }
    }

    private val callListener = object : Call.Callback() {

        override fun onStateChanged(call: Call, state: Int) {

            runOnUiThread {

                Log.d(TAG, "Call state changed: $state")

                when (state) {

                    Call.STATE_ACTIVE -> {
                        showActiveCallScreen()
                    }

                    Call.STATE_DISCONNECTED -> {
                        stopButtonAnimations()
                        timerHandler.removeCallbacks(timerRunnable)
                        finish()
                    }

                    Call.STATE_RINGING -> {
                        showIncomingCallScreen()
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------
    // ACTIVITY CREATE
    // ---------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        isPreviewMode = intent.getBooleanExtra(
            EXTRA_PREVIEW_MODE,
            false
        )

        Log.d(TAG, "Activity created | Preview Mode = $isPreviewMode")

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        if (!isPreviewMode) {

            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        }

        binding = ActivityIncomingCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setupWindowInsets()
        setupPreviewMode()

        ThemeRepository.initialize(applicationContext)

        loadSelectedTheme()
        applyCallButtonCustomization()
        setupCallerInformation()
        setupCallButtons()
        setupActiveCallButtons()

        if (isPreviewMode) {
            showIncomingCallScreen()
        } else {
            observeCurrentCall()
        }
    }

    // ---------------------------------------------------------
    // PREVIEW MODE
    // ---------------------------------------------------------

    private fun setupPreviewMode() {

        if (!::binding.isInitialized) return

        if (isPreviewMode) {

            intent.putExtra(
                EXTRA_CALLER_NAME,
                "Jordan Smith"
            )

            intent.putExtra(
                EXTRA_CALLER_NUMBER,
                "+1 234 567 890"
            )

            // Hide normal incoming call top bar.
            binding.incomingTopBar.visibility = View.GONE

            // Show preview title and close button in one row.
            binding.previewHeader.visibility = View.VISIBLE

            binding.previewCloseButton.setOnClickListener {
                finish()
            }

        } else {

            // Restore normal incoming call header.
            binding.incomingTopBar.visibility = View.VISIBLE

            // Hide preview header.
            binding.previewHeader.visibility = View.GONE
        }
    }

    // ---------------------------------------------------------
    // NEW INTENT
    // ---------------------------------------------------------

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        isPreviewMode = intent.getBooleanExtra(
            EXTRA_PREVIEW_MODE,
            false
        )

        Log.d(TAG, "New intent | Preview Mode = $isPreviewMode")

        setupPreviewMode()
        loadSelectedTheme()
        applyCallButtonCustomization()
        setupCallerInformation()

        if (isPreviewMode) {
            showIncomingCallScreen()
        } else {
            observeCurrentCall()
        }
    }

    // ---------------------------------------------------------
    // WINDOW INSETS
    // ---------------------------------------------------------

    private fun setupWindowInsets() {

        val baseTopMargin = dpToPx(28)
        val baseBottomMargin = dpToPx(42)

        ViewCompat.setOnApplyWindowInsetsListener(
            binding.incomingCallRoot
        ) { _, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or
                        WindowInsetsCompat.Type.displayCutout()
            )

            val navigationBars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars()
            )

            binding.incomingTopBar.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                topMargin = baseTopMargin + systemBars.top
            }

            binding.previewHeader.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                topMargin = baseTopMargin + systemBars.top
            }

            binding.incomingCallActions.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                bottomMargin = baseBottomMargin + navigationBars.bottom
            }

            binding.activeCallActions.updateLayoutParams<
                    androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                    > {
                bottomMargin = baseBottomMargin + navigationBars.bottom
            }

            insets
        }

        ViewCompat.requestApplyInsets(binding.incomingCallRoot)
    }

    private fun dpToPx(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // ---------------------------------------------------------
    // LOAD SELECTED THEME
    // ---------------------------------------------------------

    private fun loadSelectedTheme() {

        val prefs = getSharedPreferences(
            ThemePreviewActivity.PREFS_NAME,
            MODE_PRIVATE
        )

        selectedThemeKey = prefs.getString(
            ThemePreviewActivity.KEY_SELECTED_THEME,
            "purple"
        ) ?: "purple"

        Log.d(TAG, "Selected Theme = $selectedThemeKey")

        val theme = ThemeRepository.getThemeByKey(selectedThemeKey)
            ?: ThemeRepository.getThemeByKey("purple")

        if (theme == null) {

            Glide.with(this)
                .clear(binding.incomingWallpaper)

            WallpaperLoader.loadInto(
                this,
                binding.incomingWallpaper,
                R.drawable.wallpaper_purple_neon
            )

            return
        }

        when {

            theme.isCustom -> {

                Glide.with(this)
                    .load(File(theme.customWallpaperPath!!))
                    .centerCrop()
                    .error(R.drawable.wallpaper_purple_neon)
                    .into(binding.incomingWallpaper)
            }

            theme.isOnline -> {

                Glide.with(this)
                    .load(theme.wallpaperUrl)
                    .centerCrop()
                    .error(R.drawable.wallpaper_purple_neon)
                    .into(binding.incomingWallpaper)
            }

            else -> {

                Glide.with(this)
                    .clear(binding.incomingWallpaper)

                WallpaperLoader.loadInto(
                    this,
                    binding.incomingWallpaper,
                    theme.wallpaperRes
                )
            }
        }
    }

    // ---------------------------------------------------------
    // CALL BUTTON CUSTOMIZATION
    // ---------------------------------------------------------

    private fun getSelectedButtonAnimation(): String {

        val prefs = getSharedPreferences(
            BUTTON_PREFS,
            MODE_PRIVATE
        )

        val savedAnimation = prefs.getString(
            "animation_$selectedThemeKey",
            "none"
        ) ?: "none"

        Log.d(
            ANIMATION_TAG,
            "================================"
        )

        Log.d(
            ANIMATION_TAG,
            "THEME KEY = $selectedThemeKey"
        )

        Log.d(
            ANIMATION_TAG,
            "PREFERENCE KEY = animation_$selectedThemeKey"
        )

        Log.d(
            ANIMATION_TAG,
            "SAVED ANIMATION = $savedAnimation"
        )

        val finalAnimation = when (savedAnimation) {

            "pulse" -> "neon_pulse"
            "glow" -> "soft_glow"

            "none",
            "neon_pulse",
            "soft_glow",
            "liquid_ripple",
            "smooth_press",
            "bounce",
            "breathing_glow",
            "wave_effect",
            "3d_press" -> savedAnimation

            else -> "none"
        }

        Log.d(
            ANIMATION_TAG,
            "FINAL ANIMATION = $finalAnimation"
        )

        Log.d(
            ANIMATION_TAG,
            "================================"
        )

        return finalAnimation
    }

    private fun applyCallButtonCustomization() {

        val prefs = getSharedPreferences(
            BUTTON_PREFS,
            MODE_PRIVATE
        )

        applySelectedIconPair(prefs)

        val style = prefs.getString(
            "style_$selectedThemeKey",
            "circle"
        ) ?: "circle"

        val savedColor = prefs.getString(
            "color_$selectedThemeKey",
            "#24B875"
        ) ?: "#24B875"

        Log.d(
            ANIMATION_TAG,
            "APPLY CUSTOMIZATION | Theme = $selectedThemeKey | Style = $style | Color = $savedColor"
        )

        val selectedColor = try {
            Color.parseColor(savedColor)
        } catch (e: Exception) {
            Log.e(ANIMATION_TAG, "Invalid button color: $savedColor", e)
            Color.parseColor("#24B875")
        }

        val declineColor = Color.parseColor("#E54855")

        applyButtonStyle(
            binding.incomingAnswerButton,
            selectedColor,
            style
        )

        applyButtonStyle(
            binding.incomingDeclineButton,
            declineColor,
            style
        )

        stopButtonAnimations()

        Log.d(
            ANIMATION_TAG,
            "CUSTOMIZATION APPLIED | Animation start delegated to incoming screen"
        )
    }

    // ---------------------------------------------------------
    // PREMIUM ANSWER / DECLINE ICON PAIRS
    // ---------------------------------------------------------

    private data class IconPair(
        val answer: Int,
        val decline: Int
    )

    private val iconPairs = mapOf(

        "classic" to IconPair(
            R.drawable.ic_call_answer_classic,
            R.drawable.ic_call_decline_classic
        ),

        "modern" to IconPair(
            R.drawable.ic_call_answer_modern,
            R.drawable.ic_call_decline_modern
        ),

        "outline" to IconPair(
            R.drawable.ic_call_answer_outline,
            R.drawable.ic_call_decline_outline
        ),

        "solid" to IconPair(
            R.drawable.ic_call_answer_solid,
            R.drawable.ic_call_decline_solid
        ),

        "neon" to IconPair(
            R.drawable.ic_call_answer_neon,
            R.drawable.ic_call_decline_neon
        ),

        "glossy" to IconPair(
            R.drawable.ic_call_answer_glossy,
            R.drawable.ic_call_decline_glossy
        ),

        "liquid" to IconPair(
            R.drawable.ic_call_answer_liquid,
            R.drawable.ic_call_decline_liquid
        ),

        "gradient" to IconPair(
            R.drawable.ic_call_answer_gradient,
            R.drawable.ic_call_decline_gradient
        )
    )

    private fun applySelectedIconPair(
        prefs: android.content.SharedPreferences
    ) {

        val selectedPair = prefs.getString(
            "icon_pair_$selectedThemeKey",
            "classic"
        ) ?: "classic"

        Log.d(
            ANIMATION_TAG,
            "ICON PAIR = $selectedPair"
        )

        val pair = iconPairs[selectedPair]
            ?: iconPairs["classic"]!!

        binding.incomingAnswerIcon.apply {

            setImageResource(pair.answer)
            imageTintList = null

            rotation = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            elevation = 0f
        }

        binding.incomingDeclineIcon.apply {

            setImageResource(pair.decline)
            imageTintList = null

            rotation = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            elevation = 0f
        }
    }

    // ---------------------------------------------------------
    // BUTTON STYLE
    // ---------------------------------------------------------

    private fun applyButtonStyle(
        button: MaterialCardView,
        color: Int,
        style: String
    ) {

        when (style) {

            "circle" -> {

                button.radius = dpToPx(34).toFloat()
                button.setCardBackgroundColor(color)
                button.strokeWidth = 0
            }

            "rounded" -> {

                button.radius = dpToPx(20).toFloat()
                button.setCardBackgroundColor(color)
                button.strokeWidth = 0
            }

            "glass" -> {

                button.radius = dpToPx(24).toFloat()

                button.setCardBackgroundColor(
                    Color.argb(
                        125,
                        Color.red(color),
                        Color.green(color),
                        Color.blue(color)
                    )
                )

                button.strokeWidth = dpToPx(1)

                button.setStrokeColor(
                    android.content.res.ColorStateList.valueOf(
                        Color.WHITE
                    )
                )
            }

            "outline" -> {

                button.radius = dpToPx(34).toFloat()
                button.setCardBackgroundColor(Color.TRANSPARENT)
                button.strokeWidth = dpToPx(2)

                button.setStrokeColor(
                    android.content.res.ColorStateList.valueOf(color)
                )
            }

            else -> {

                button.radius = dpToPx(34).toFloat()
                button.setCardBackgroundColor(color)
                button.strokeWidth = 0
            }
        }
    }

    // ---------------------------------------------------------
    // BUTTON ANIMATIONS
    // ---------------------------------------------------------

    private fun startButtonAnimations(animation: String) {

        Log.d(
            ANIMATION_TAG,
            "START REQUEST | Animation = $animation | " +
                    "Answer Visibility = ${binding.incomingAnswerButton.visibility} | " +
                    "Decline Visibility = ${binding.incomingDeclineButton.visibility} | " +
                    "Actions Visibility = ${binding.incomingCallActions.visibility} | " +
                    "Answer LaidOut = ${binding.incomingAnswerButton.isLaidOut} | " +
                    "Decline LaidOut = ${binding.incomingDeclineButton.isLaidOut}"
        )

        stopButtonAnimations()

        if (animation == "none") {
            Log.w(
                ANIMATION_TAG,
                "ANIMATION IS NONE. No animation started."
            )
            return
        }

        if (binding.incomingCallActions.visibility != View.VISIBLE) {
            Log.w(
                ANIMATION_TAG,
                "INCOMING ACTIONS NOT VISIBLE. Animation skipped."
            )
            return
        }

        val startRunnable = Runnable {

            pendingAnimationRunnable = null

            if (isFinishing || isDestroyed) {
                Log.w(
                    ANIMATION_TAG,
                    "ACTIVITY DESTROYED. Animation skipped."
                )
                return@Runnable
            }

            if (binding.incomingCallActions.visibility != View.VISIBLE) {
                Log.w(
                    ANIMATION_TAG,
                    "INCOMING SCREEN HIDDEN. Animation skipped."
                )
                return@Runnable
            }

            val answer = binding.incomingAnswerButton
            val decline = binding.incomingDeclineButton

            if (!answer.isLaidOut || !decline.isLaidOut) {
                Log.w(
                    ANIMATION_TAG,
                    "BUTTONS NOT LAID OUT. Animation skipped."
                )
                return@Runnable
            }

            if (!answer.isAttachedToWindow || !decline.isAttachedToWindow) {
                Log.w(
                    ANIMATION_TAG,
                    "BUTTONS NOT ATTACHED TO WINDOW. Animation skipped."
                )
                return@Runnable
            }

            Log.d(
                ANIMATION_TAG,
                "ANIMATION VIEWS READY | " +
                        "Answer Size = ${answer.width}x${answer.height} | " +
                        "Decline Size = ${decline.width}x${decline.height} | " +
                        "Attached = ${answer.isAttachedToWindow && decline.isAttachedToWindow}"
            )

            fun addAnimation(
                view: View,
                property: String,
                from: Float,
                to: Float,
                duration: Long,
                delay: Long = 0L
            ) {

                val viewName = try {
                    view.resources.getResourceEntryName(view.id)
                } catch (e: Exception) {
                    "Unknown View"
                }

                Log.d(
                    ANIMATION_TAG,
                    "CREATE ANIMATOR | View = $viewName | " +
                            "Property = $property | From = $from | To = $to | " +
                            "Duration = $duration | Delay = $delay"
                )

                val animator = ObjectAnimator.ofFloat(
                    view,
                    property,
                    from,
                    to
                ).apply {

                    this.duration = duration
                    startDelay = delay
                    repeatCount = ObjectAnimator.INFINITE
                    repeatMode = ObjectAnimator.REVERSE

                    addListener(object : Animator.AnimatorListener {

                        override fun onAnimationStart(animation: Animator) {
                            Log.d(
                                ANIMATION_TAG,
                                "ANIMATION STARTED | View = $viewName | Property = $property"
                            )
                        }

                        override fun onAnimationEnd(animation: Animator) {
                            Log.d(
                                ANIMATION_TAG,
                                "ANIMATION ENDED | View = $viewName | Property = $property"
                            )
                        }

                        override fun onAnimationCancel(animation: Animator) {
                            Log.d(
                                ANIMATION_TAG,
                                "ANIMATION CANCELLED | View = $viewName | Property = $property"
                            )
                        }

                        override fun onAnimationRepeat(animation: Animator) {
                            Log.v(
                                ANIMATION_TAG,
                                "ANIMATION REPEATED | View = $viewName | Property = $property"
                            )
                        }
                    })
                }

                buttonAnimators.add(animator)
                animator.start()
            }

            when (animation) {

                "neon_pulse" -> {

                    Log.d(ANIMATION_TAG, "APPLYING NEON PULSE")

                    addAnimation(answer, "scaleX", 1f, 1.12f, 650)
                    addAnimation(answer, "scaleY", 1f, 1.12f, 650)

                    addAnimation(decline, "scaleX", 1f, 1.12f, 650)
                    addAnimation(decline, "scaleY", 1f, 1.12f, 650)
                }

                "soft_glow" -> {

                    Log.d(ANIMATION_TAG, "APPLYING SOFT GLOW")

                    addAnimation(answer, "alpha", 1f, 0.65f, 900)
                    addAnimation(decline, "alpha", 1f, 0.65f, 900)
                }

                "liquid_ripple" -> {

                    Log.d(ANIMATION_TAG, "APPLYING LIQUID RIPPLE")

                    addAnimation(answer, "scaleX", 1f, 1.18f, 1100)
                    addAnimation(answer, "scaleY", 1f, 1.18f, 1100)
                    addAnimation(answer, "alpha", 1f, 0.72f, 1100)

                    addAnimation(decline, "scaleX", 1f, 1.18f, 1100)
                    addAnimation(decline, "scaleY", 1f, 1.18f, 1100)
                    addAnimation(decline, "alpha", 1f, 0.72f, 1100)
                }

                "smooth_press" -> {

                    Log.d(ANIMATION_TAG, "APPLYING SMOOTH PRESS")

                    addAnimation(answer, "scaleX", 1f, 0.93f, 1000)
                    addAnimation(answer, "scaleY", 1f, 0.93f, 1000)

                    addAnimation(decline, "scaleX", 1f, 0.93f, 1000)
                    addAnimation(decline, "scaleY", 1f, 0.93f, 1000)
                }

                "bounce" -> {

                    Log.d(ANIMATION_TAG, "APPLYING BOUNCE")

                    addAnimation(answer, "translationY", 0f, -14f, 500)
                    addAnimation(decline, "translationY", 0f, -14f, 500)
                }

                "breathing_glow" -> {

                    Log.d(ANIMATION_TAG, "APPLYING BREATHING GLOW")

                    addAnimation(answer, "scaleX", 1f, 1.08f, 1500)
                    addAnimation(answer, "scaleY", 1f, 1.08f, 1500)
                    addAnimation(answer, "alpha", 1f, 0.82f, 1500)

                    addAnimation(decline, "scaleX", 1f, 1.08f, 1500)
                    addAnimation(decline, "scaleY", 1f, 1.08f, 1500)
                    addAnimation(decline, "alpha", 1f, 0.82f, 1500)
                }

                "wave_effect" -> {

                    Log.d(ANIMATION_TAG, "APPLYING WAVE EFFECT")

                    val waveDistance = dpToPx(18).toFloat()

                    addAnimation(
                        answer,
                        "translationY",
                        0f,
                        -waveDistance,
                        500
                    )

                    addAnimation(
                        decline,
                        "translationY",
                        0f,
                        -waveDistance,
                        500,
                        250
                    )
                }

                "3d_press" -> {

                    Log.d(ANIMATION_TAG, "APPLYING 3D PRESS")

                    answer.cameraDistance = 12000f
                    decline.cameraDistance = 12000f

                    addAnimation(answer, "rotationX", 0f, 18f, 750)
                    addAnimation(decline, "rotationX", 0f, 18f, 750)
                }

                else -> {

                    Log.e(
                        ANIMATION_TAG,
                        "UNKNOWN ANIMATION = $animation"
                    )

                    stopButtonAnimations()
                }
            }

            Log.d(
                ANIMATION_TAG,
                "ANIMATION SETUP FINISHED | Active Animators = ${buttonAnimators.size}"
            )
        }

        pendingAnimationRunnable = startRunnable

        binding.incomingCallActions.post(startRunnable)

        Log.d(
            ANIMATION_TAG,
            "ANIMATION SCHEDULED | Waiting for incoming buttons layout"
        )
    }

    private fun stopButtonAnimations() {

        Log.d(
            ANIMATION_TAG,
            "STOP ANIMATIONS | Current Animator Count = ${buttonAnimators.size}"
        )

        pendingAnimationRunnable?.let { runnable ->

            if (::binding.isInitialized) {
                binding.incomingCallActions.removeCallbacks(runnable)
            }

            Log.d(
                ANIMATION_TAG,
                "PENDING ANIMATION CANCELLED"
            )
        }

        pendingAnimationRunnable = null

        buttonAnimators.forEach { animator ->
            animator.cancel()
        }

        buttonAnimators.clear()

        if (::binding.isInitialized) {

            binding.incomingAnswerButton.apply {
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
                translationY = 0f
                rotationX = 0f
            }

            binding.incomingDeclineButton.apply {
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
                translationY = 0f
                rotationX = 0f
            }

            Log.d(
                ANIMATION_TAG,
                "BUTTON ANIMATION PROPERTIES RESET"
            )
        }
    }

    // ---------------------------------------------------------
    // CONTACT SETTINGS
    // ---------------------------------------------------------

    private fun isContactPhotosEnabled(): Boolean {

        return getSharedPreferences(
            CONTACT_SETTINGS_PREFS,
            MODE_PRIVATE
        ).getBoolean(KEY_CONTACT_PHOTOS, true)
    }

    private fun isContactNameEnabled(): Boolean {

        return getSharedPreferences(
            CONTACT_SETTINGS_PREFS,
            MODE_PRIVATE
        ).getBoolean(KEY_CONTACT_NAME, true)
    }

    // ---------------------------------------------------------
    // CALLER INFORMATION
    // ---------------------------------------------------------

    private fun setupCallerInformation() {

        val number = intent.getStringExtra(EXTRA_CALLER_NUMBER)
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown number"

        val providedName = intent.getStringExtra(EXTRA_CALLER_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: "Unknown Caller"

        binding.callerAvatarImage.visibility = View.GONE
        binding.callerInitials.visibility = View.VISIBLE

        Glide.with(this).clear(binding.callerAvatarImage)

        if (isPreviewMode) {

            binding.incomingCallerName.text = providedName
            binding.incomingCallerNumber.text = number
            binding.callerInitials.text = getInitials(providedName)

            return
        }

        val showContactName = isContactNameEnabled()
        val showContactPhotos = isContactPhotosEnabled()

        var displayName = if (showContactName) {
            providedName
        } else {
            number
        }

        var contactDetails: ContactDetails? = null

        if (
            number != "Unknown number" &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            contactDetails = findContactDetailsByPhoneNumber(number)
        }

        if (showContactName) {

            contactDetails?.displayName
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    displayName = it
                }
        }

        binding.incomingCallerName.text = displayName
        binding.incomingCallerNumber.text = number
        binding.callerInitials.text = getInitials(displayName)

        if (showContactPhotos && contactDetails != null) {
            loadContactAvatar(contactDetails.contactId)
        }
    }

    private fun getInitials(name: String): String {

        if (name == "Unknown Caller" || name == "Unknown number") {
            return "?"
        }

        return name.trim()
            .split("\\s+".toRegex())
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "?" }
    }

    // ---------------------------------------------------------
    // FIND CONTACT DETAILS
    // ---------------------------------------------------------

    private data class ContactDetails(
        val contactId: String,
        val displayName: String
    )

    private fun findContactDetailsByPhoneNumber(
        phoneNumber: String
    ): ContactDetails? {

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        )

        return try {

            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->

                val contactIdIndex = cursor.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                )

                val numberIndex = cursor.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )

                val nameIndex = cursor.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                )

                if (
                    contactIdIndex == -1 ||
                    numberIndex == -1 ||
                    nameIndex == -1
                ) {
                    return@use null
                }

                while (cursor.moveToNext()) {

                    val savedNumber = cursor.getString(numberIndex)
                        ?: continue

                    if (arePhoneNumbersMatching(phoneNumber, savedNumber)) {

                        return@use ContactDetails(
                            contactId = cursor.getString(contactIdIndex),
                            displayName = cursor.getString(nameIndex) ?: ""
                        )
                    }
                }

                null
            }

        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------
    // FIND CONTACT AVATAR
    // ---------------------------------------------------------

    private fun loadContactAvatar(contactId: String) {

        if (!isContactPhotosEnabled()) return

        val galleryAvatar = AvatarPreferences.getGalleryAvatar(
            this,
            contactId
        )

        val builtInAvatar = AvatarPreferences.getAvatar(
            this,
            contactId
        )

        when {

            !galleryAvatar.isNullOrBlank() -> {
                loadAvatarImage(Uri.parse(galleryAvatar))
            }

            builtInAvatar != 0 -> {
                loadAvatarImage(builtInAvatar)
            }

            else -> {
                binding.callerAvatarImage.visibility = View.GONE
                binding.callerInitials.visibility = View.VISIBLE
            }
        }
    }

    private fun arePhoneNumbersMatching(
        firstNumber: String,
        secondNumber: String
    ): Boolean {

        val first = firstNumber.filter { it.isDigit() }
        val second = secondNumber.filter { it.isDigit() }

        if (first.isBlank() || second.isBlank()) {
            return false
        }

        if (first == second) {
            return true
        }

        return first.length >= 10 &&
                second.length >= 10 &&
                first.takeLast(10) == second.takeLast(10)
    }

    // ---------------------------------------------------------
    // LOAD ROUND AVATAR IMAGE
    // ---------------------------------------------------------

    private fun loadAvatarImage(imageSource: Any) {

        if (!isContactPhotosEnabled()) {
            binding.callerAvatarImage.visibility = View.GONE
            binding.callerInitials.visibility = View.VISIBLE
            return
        }

        binding.callerAvatarImage.visibility = View.VISIBLE
        binding.callerInitials.visibility = View.GONE

        Glide.with(this)
            .load(imageSource)
            .circleCrop()
            .listener(object : RequestListener<Drawable> {

                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean
                ): Boolean {

                    binding.callerAvatarImage.visibility = View.GONE
                    binding.callerInitials.visibility = View.VISIBLE

                    return false
                }

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {

                    binding.callerAvatarImage.visibility = View.VISIBLE
                    binding.callerInitials.visibility = View.GONE

                    return false
                }
            })
            .into(binding.callerAvatarImage)
    }

    // ---------------------------------------------------------
    // INCOMING CALL BUTTONS
    // ---------------------------------------------------------

    private fun setupCallButtons() {

        binding.incomingAnswerButton.setOnClickListener {

            if (isPreviewMode) {
                Toast.makeText(
                    this,
                    "Preview only",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val call = currentCall

            if (call == null) {
                Toast.makeText(
                    this,
                    "Call is not available yet.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            try {
                call.answer(VideoProfile.STATE_AUDIO_ONLY)

                binding.incomingCallStatus.text = "Connecting..."

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to answer call.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.incomingDeclineButton.setOnClickListener {

            if (isPreviewMode) {
                Toast.makeText(
                    this,
                    "Preview only",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val call = currentCall

            if (call == null) {
                finish()
                return@setOnClickListener
            }

            try {
                call.reject(false, null)

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to decline call.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ---------------------------------------------------------
    // ACTIVE CALL BUTTONS
    // ---------------------------------------------------------

    private fun setupActiveCallButtons() {

        binding.activeSpeakerButton.setOnClickListener {

            if (isPreviewMode) {
                Toast.makeText(
                    this,
                    "Preview only",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            isSpeakerOn = !isSpeakerOn

            LiquidInCallService.setSpeaker(isSpeakerOn)

            binding.activeSpeakerButton.text =
                if (isSpeakerOn) "Speaker On" else "Speaker"
        }

        binding.activeMuteButton.setOnClickListener {

            if (isPreviewMode) {
                Toast.makeText(
                    this,
                    "Preview only",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            isMuted = !isMuted

            LiquidInCallService.setMute(isMuted)

            binding.activeMuteButton.text =
                if (isMuted) "Unmute" else "Mute"
        }

        binding.activeEndCallButton.setOnClickListener {

            if (isPreviewMode) {
                Toast.makeText(
                    this,
                    "Preview only",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val call = currentCall

            if (call == null) {
                finish()
                return@setOnClickListener
            }

            try {
                call.disconnect()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to end call.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ---------------------------------------------------------
    // CALL SCREEN STATES
    // ---------------------------------------------------------

    private fun showIncomingCallScreen() {

        Log.d(TAG, "Showing incoming call screen")

        binding.incomingCallTitle.text =
            if (isPreviewMode) "CALL SCREEN PREVIEW" else "INCOMING CALL"

        binding.incomingCallStatus.text =
            if (isPreviewMode) "Preview mode" else "Calling..."

        binding.incomingCallActions.visibility = View.VISIBLE
        binding.activeCallActions.visibility = View.GONE

        Log.d(
            ANIMATION_TAG,
            "INCOMING SCREEN VISIBLE | Actions = ${binding.incomingCallActions.visibility}"
        )

        startButtonAnimations(getSelectedButtonAnimation())
    }

    private fun showActiveCallScreen() {

        if (isPreviewMode) {
            showIncomingCallScreen()
            return
        }

        Log.d(TAG, "Showing active call screen")

        stopButtonAnimations()

        binding.incomingCallTitle.text = "ONGOING CALL"
        binding.incomingCallStatus.text = "Connected"

        binding.incomingCallActions.visibility = View.GONE
        binding.activeCallActions.visibility = View.VISIBLE

        isMuted = LiquidInCallService.isMuted()
        isSpeakerOn = LiquidInCallService.isSpeakerOn()

        binding.activeMuteButton.text =
            if (isMuted) "Unmute" else "Mute"

        binding.activeSpeakerButton.text =
            if (isSpeakerOn) "Speaker On" else "Speaker"

        if (callStartTime == 0L) {
            callStartTime = SystemClock.elapsedRealtime()
            timerHandler.post(timerRunnable)
        }
    }

    // ---------------------------------------------------------
    // OBSERVE CURRENT CALL
    // ---------------------------------------------------------

    private fun observeCurrentCall() {

        if (isPreviewMode) return

        currentCall?.unregisterCallback(callListener)

        currentCall = LiquidInCallService.currentCall

        val call = currentCall

        if (call == null) {
            Log.e(TAG, "No current call found")
            finish()
            return
        }

        Log.d(TAG, "Observing current call | State = ${call.state}")

        call.registerCallback(callListener)

        when (call.state) {

            Call.STATE_ACTIVE -> {
                showActiveCallScreen()
            }

            Call.STATE_RINGING -> {
                showIncomingCallScreen()
            }

            Call.STATE_DISCONNECTED -> {
                stopButtonAnimations()
                finish()
            }
        }
    }

    // ---------------------------------------------------------
    // ACTIVITY LIFECYCLE
    // ---------------------------------------------------------

    override fun onStart() {
        super.onStart()

        if (!isPreviewMode) {

            isActivityVisible = true

            LiquidInCallService.cancelNotification()
        }
    }

    override fun onStop() {
        super.onStop()

        if (!isPreviewMode) {

            isActivityVisible = false

            LiquidInCallService.showNotificationIfNeeded()
        }
    }

    override fun onDestroy() {

        Log.d(TAG, "Activity destroyed")

        stopButtonAnimations()

        timerHandler.removeCallbacks(timerRunnable)

        currentCall?.unregisterCallback(callListener)

        if (::binding.isInitialized) {

            try {
                Glide.with(applicationContext)
                    .clear(binding.incomingWallpaper)

                Glide.with(applicationContext)
                    .clear(binding.callerAvatarImage)

            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Glide cleanup failed",
                    e
                )
            }
        }

        currentCall = null

        super.onDestroy()
    }

    // ---------------------------------------------------------
    // COMPANION OBJECT
    // ---------------------------------------------------------

    companion object {

        private const val TAG = "IncomingCallActivity"

        private const val ANIMATION_TAG = "ButtonAnimation"

        private const val BUTTON_PREFS =
            "liquid_caller_button_preferences"

        const val EXTRA_CALLER_NAME = "extra_caller_name"
        const val EXTRA_CALLER_NUMBER = "extra_caller_number"
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"

        private const val CONTACT_SETTINGS_PREFS =
            "liquid_caller_contact_settings"

        private const val KEY_CONTACT_PHOTOS =
            "contact_photos_enabled"

        private const val KEY_CONTACT_NAME =
            "contact_name_enabled"

        @Volatile
        var isActivityVisible = false
            private set
    }
}
