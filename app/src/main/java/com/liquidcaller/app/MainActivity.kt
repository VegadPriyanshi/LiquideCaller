
package com.liquidcaller.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.liquidcaller.app.ads.AdManager
import com.liquidcaller.app.databinding.ActivityMainBinding
import com.yalantis.ucrop.UCrop
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.ceil
import android.provider.Settings

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Separate adapters for Templates and Saved.
    private lateinit var themeAdapter: ThemeAdapter
    private lateinit var savedThemeAdapter: ThemeAdapter

    private lateinit var contactAdapter: ContactAdapter

    private var selectedCategory = ThemeRepository.CATEGORY_ALL
    private var isSavedTab = false
    private var isContactsTab = false

    private var selectedContactLetter: Char? = null

    private val contactsExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var contactsLoaded = false
    private var contactsLoading = false
    private var shouldRefreshContacts = false

    private var templateTabClickCount = 0

    private var currentThemes: List<ThemeModel> = ThemeRepository.themes

    private val activeColor: Int
        get() = ContextCompat.getColor(this, R.color.accent_purple)

    private val inactiveColor: Int
        get() = ContextCompat.getColor(this, R.color.text_muted)

    private val defaultDialerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            updateDefaultButton()

            if (isDefaultDialer()) {
                Toast.makeText(
                    this,
                    "Liquid Caller is now your default phone app!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // ---------------- TEMPLATE CLICK ----------------

    private fun handleThemeClick(themeKey: String) {
        openThemePreview(themeKey)
    }

    private val contactDetailsLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                shouldRefreshContacts = true
                contactsLoaded = false

                if (isContactsTab && hasContactsPermission()) {

                    if (!contactsLoading) {
                        shouldRefreshContacts = false
                        loadContacts()
                    }
                }
            }
        }

    private val requestContactsPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                loadContacts()
            } else {
                binding.emptyContactState.text =
                    "Contacts permission is required to display your contacts."

                binding.emptyContactState.visibility = View.VISIBLE
            }
        }

    private var pendingGalleryContactId: String? = null

    // ---------------- CUSTOM THEME GALLERY PICKER ----------------

    private val pickCustomThemePhoto =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {
                launchCustomThemeCrop(uri)
            }
        }

    // ---------------- CUSTOM THEME CROP RESULT ----------------

    private val cropCustomThemePhoto =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK && result.data != null) {

                val croppedUri = UCrop.getOutput(result.data!!)

                if (croppedUri != null) {

                    val imageFile = File(croppedUri.path ?: "")

                    if (imageFile.exists()) {

                        val customTheme = CustomThemeStorage.addTheme(
                            this,
                            imageFile.absolutePath
                        )

                        val prefs = getSharedPreferences(
                            ThemePreviewActivity.PREFS_NAME,
                            MODE_PRIVATE
                        )

                        val savedKeys = prefs.getStringSet(
                            ThemePreviewActivity.KEY_SAVED_THEMES,
                            emptySet()
                        )?.toMutableSet() ?: mutableSetOf()

                        savedKeys.add(customTheme.key)

                        prefs.edit()
                            .putStringSet(
                                ThemePreviewActivity.KEY_SAVED_THEMES,
                                savedKeys
                            )
                            .apply()

                        Toast.makeText(
                            this,
                            "Custom theme added to Saved!",
                            Toast.LENGTH_SHORT
                        ).show()

                        showSavedThemes()

                    } else {

                        Toast.makeText(
                            this,
                            "Unable to save custom photo.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {

                    Toast.makeText(
                        this,
                        "Unable to crop photo.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {

                val error = result.data?.let {
                    UCrop.getError(it)
                }

                if (error != null) {
                    Log.e("LiquidCustomTheme", "Crop error", error)
                }
            }
        }

    // ---------------- LAUNCH CUSTOM THEME CROP ----------------

    private fun launchCustomThemeCrop(sourceUri: Uri) {

        try {

            val customThemeDirectory = File(
                filesDir,
                "custom_themes"
            )

            if (!customThemeDirectory.exists()) {
                customThemeDirectory.mkdirs()
            }

            val outputFile = File(
                customThemeDirectory,
                "custom_theme_${System.currentTimeMillis()}.jpg"
            )

            val destinationUri = Uri.fromFile(outputFile)

            val options = UCrop.Options().apply {

                setToolbarTitle("Create Custom Theme")

                setToolbarColor(
                    Color.parseColor("#171522")
                )

                setToolbarWidgetColor(Color.WHITE)

                setCompressionFormat(Bitmap.CompressFormat.JPEG)
                setCompressionQuality(92)
                setShowCropFrame(true)
                setShowCropGrid(true)
            }

            val cropIntent = UCrop.of(
                sourceUri,
                destinationUri
            )
                .withAspectRatio(9f, 16f)
                .withMaxResultSize(1080, 1920)
                .withOptions(options)
                .getIntent(this)

            cropCustomThemePhoto.launch(cropIntent)

        } catch (exception: Exception) {

            Log.e(
                "LiquidCustomTheme",
                "Unable to open custom theme editor",
                exception
            )

            Toast.makeText(
                this,
                "Unable to open photo editor.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val pickContactAvatar =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (exception: Exception) {
                    Log.w(
                        "LiquidAvatar",
                        "Persistable URI permission unavailable",
                        exception
                    )
                }

                launchAvatarCrop(uri)

            } else {
                pendingGalleryContactId = null
            }
        }

    // ---------------- AVATAR PHOTO EDITOR ----------------

    private fun launchAvatarCrop(sourceUri: Uri) {

        val contactId = pendingGalleryContactId ?: return

        try {

            val avatarDirectory = File(
                filesDir,
                "contact_avatars"
            )

            if (!avatarDirectory.exists()) {
                avatarDirectory.mkdirs()
            }

            val outputFile = File(
                avatarDirectory,
                "avatar_${contactId}_${System.currentTimeMillis()}.jpg"
            )

            val destinationUri = Uri.fromFile(outputFile)

            val options = UCrop.Options().apply {

                setToolbarTitle("Edit Contact Photo")

                setToolbarColor(
                    Color.parseColor("#171522")
                )

                setToolbarWidgetColor(Color.WHITE)

                setCompressionFormat(Bitmap.CompressFormat.JPEG)
                setCompressionQuality(90)
                setCircleDimmedLayer(true)
                setShowCropFrame(true)
                setShowCropGrid(true)
            }

            val cropIntent = UCrop.of(
                sourceUri,
                destinationUri
            )
                .withAspectRatio(1f, 1f)
                .withMaxResultSize(1024, 1024)
                .withOptions(options)
                .getIntent(this)

            cropContactAvatar.launch(cropIntent)

        } catch (exception: Exception) {

            pendingGalleryContactId = null

            Log.e(
                "LiquidAvatar",
                "Unable to launch photo editor: ${exception.message}",
                exception
            )

            Toast.makeText(
                this,
                "Crop Error: ${exception.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val cropContactAvatar =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            val contactId = pendingGalleryContactId
            pendingGalleryContactId = null

            if (result.resultCode == RESULT_OK && result.data != null) {

                val croppedUri = UCrop.getOutput(result.data!!)

                if (croppedUri != null && contactId != null) {

                    AvatarPreferences.saveGalleryAvatar(
                        this,
                        contactId,
                        croppedUri.toString()
                    )

                    contactAdapter.refreshAvatar(contactId)

                    Toast.makeText(
                        this,
                        "Contact photo updated successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    Toast.makeText(
                        this,
                        "Unable to save cropped photo.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } else {

                val error = result.data?.let {
                    UCrop.getError(it)
                }

                if (error != null) {
                    Log.e(
                        "LiquidAvatar",
                        "Crop error",
                        error
                    )
                }

                Toast.makeText(
                    this,
                    "Photo editing cancelled.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val requestNotificationPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                Log.d(
                    "LiquidCaller",
                    "Notification permission granted"
                )
            } else {
                Log.d(
                    "LiquidCaller",
                    "Notification permission denied"
                )
            }
        }

    private fun requestNotificationPermissionIfNeeded() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    // ---------------- ON CREATE ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Log.e("TemplateAdDebug", "MAIN ACTIVITY STARTED")

        AdManager.loadTemplateInterstitial(this)

        requestNotificationPermissionIfNeeded()

        ThemeRepository.initialize(applicationContext)

        setupWindowInsets()
        setupThemeRecyclerView()
        setupContactRecyclerView()
        setupCategories()
        setupNavigation()
        setupClickListeners()
        setupDefaultButton()
        setupBackButton()

        updateCategorySelection()
        updateNavigationSelection(binding.navTemplate)

        binding.topTitle.text = "Templates"

        updateDefaultButton()

        selectCategory(ThemeRepository.CATEGORY_ALL)
    }

    override fun onResume() {
        super.onResume()

        updateDefaultButton()

        AdManager.loadTemplateInterstitial(this)

        if (::savedThemeAdapter.isInitialized && isSavedTab) {
            showSavedThemes()
        }

        if (
            ::contactAdapter.isInitialized &&
            isContactsTab &&
            hasContactsPermission() &&
            shouldRefreshContacts
        ) {
            contactsLoaded = false
            shouldRefreshContacts = false
            loadContacts()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        contactsExecutor.shutdown()
    }

    // ---------------- HEADER ACTION ICON ----------------

    private fun updateHeaderActionIcon() {

        if (isContactsTab) {

            binding.settingsIcon.visibility = View.GONE
            binding.callHistoryIcon.visibility = View.VISIBLE

        } else {

            binding.settingsIcon.visibility = View.VISIBLE
            binding.callHistoryIcon.visibility = View.GONE
        }
    }

    // ---------------- DEFAULT PHONE APP ----------------

    private fun setupDefaultButton() {
        binding.defaultButton.setOnClickListener {
            showDefaultPhoneBottomSheet()
        }
    }

    private fun updateDefaultButton() {

        binding.defaultButtonText.text = "Set as Default"

        binding.defaultButton.setCardBackgroundColor(
            ContextCompat.getColor(
                this,
                R.color.default_button_background
            )
        )

        binding.defaultButton.strokeColor =
            ContextCompat.getColor(
                this,
                R.color.card_stroke
            )

        binding.defaultButtonText.setTextColor(
            ContextCompat.getColor(
                this,
                R.color.accent_light
            )
        )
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

    private fun showDefaultPhoneBottomSheet() {

        val dialog = BottomSheetDialog(this)

        val backgroundColor = ContextCompat.getColor(
            this,
            R.color.card_background
        )

        val primaryTextColor = ContextCompat.getColor(
            this,
            R.color.text_primary
        )

        val secondaryTextColor = ContextCompat.getColor(
            this,
            R.color.text_secondary
        )

        val accentColor = ContextCompat.getColor(
            this,
            R.color.accent_purple
        )

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(24),
                dp(24),
                dp(28)
            )

            setBackgroundColor(backgroundColor)
        }

        val handle = View(this).apply {

            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(secondaryTextColor)
                cornerRadius = dp(10).toFloat()
            }

            layoutParams = LinearLayout.LayoutParams(
                dp(42),
                dp(4)
            ).apply {
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(22)
            }
        }

        val icon = TextView(this).apply {
            text = "☎"
            textSize = 30f
            setTextColor(accentColor)
            gravity = android.view.Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "Default Phone App"
            textSize = 20f
            setTextColor(primaryTextColor)
            gravity = android.view.Gravity.CENTER

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )

            setPadding(0, dp(10), 0, 0)
        }

        val description = TextView(this).apply {

            text = if (isDefaultDialer()) {
                "Liquid Caller is already your default phone app."
            } else {
                "Set Liquid Caller as your default phone app to use your selected caller themes for incoming calls."
            }

            textSize = 13f
            setTextColor(secondaryTextColor)
            gravity = android.view.Gravity.CENTER

            setLineSpacing(
                dp(4).toFloat(),
                1f
            )

            setPadding(
                dp(4),
                dp(12),
                dp(4),
                dp(22)
            )
        }

        val actionButton = MaterialButton(this).apply {

            text = if (isDefaultDialer()) {
                "Already Selected"
            } else {
                "Set as Default Phone App"
            }

            isEnabled = true

            setTextColor(Color.WHITE)

            backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    accentColor
                )

            cornerRadius = dp(14)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )

            setOnClickListener {
                dialog.dismiss()
                requestDefaultDialer()
            }
        }

        container.addView(handle)
        container.addView(icon)
        container.addView(title)
        container.addView(description)
        container.addView(actionButton)

        dialog.setContentView(container)
        dialog.show()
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

                        val intent = Intent(
                            Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
                        )

                        startActivity(intent)

                        return
                    }

                    val intent =
                        roleManager.createRequestRoleIntent(
                            RoleManager.ROLE_DIALER
                        )

                    defaultDialerLauncher.launch(intent)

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
                ).apply {
                    putExtra(
                        TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                        packageName
                    )
                }

                defaultDialerLauncher.launch(intent)
            }

        } catch (exception: Exception) {

            Log.e(
                "LiquidDefaultDialer",
                "Unable to open default dialer settings",
                exception
            )

            Toast.makeText(
                this,
                "Unable to open Default Apps Settings.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // ---------------- BACK BUTTON ----------------

    private fun setupBackButton() {

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    if (selectedContactLetter != null) {

                        selectedContactLetter = null

                        contactAdapter.filterContacts(
                            binding.contactSearch.text.toString(),
                            null
                        )

                        updateAlphabetSelection()

                    } else {

                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    // ---------------- WINDOW INSETS ----------------

    private fun setupWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->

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

    // ---------------- THEME GRID ----------------

    private fun setupThemeRecyclerView() {

        // Templates adapter.
        themeAdapter = ThemeAdapter(
            themeList = ThemeRepository.themes,
            onThemeClick = { theme ->
                Log.d(
                    "TemplateAdDebug",
                    "MainActivity received click: ${theme.key}"
                )
                handleThemeClick(theme.key)
            }
        )

        // Separate Saved adapter.
        savedThemeAdapter = ThemeAdapter(
            themeList = emptyList(),
            onThemeClick = { theme ->
                Log.d(
                    "TemplateAdDebug",
                    "Saved theme clicked: ${theme.key}"
                )
                handleThemeClick(theme.key)
            }
        )

        binding.themeRecyclerView.apply {

            layoutManager = GridLayoutManager(
                this@MainActivity,
                2
            )

            adapter = themeAdapter
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
            itemAnimator = null
            setItemViewCacheSize(6)

            setLayerType(View.LAYER_TYPE_HARDWARE, null)
        }

        binding.savedThemeRecyclerView.apply {

            layoutManager = GridLayoutManager(
                this@MainActivity,
                2
            )

            adapter = savedThemeAdapter
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
            itemAnimator = null
            setItemViewCacheSize(6)

            setLayerType(View.LAYER_TYPE_HARDWARE, null)
        }

        currentThemes = ThemeRepository.themes

        updateGridHeight()
        updateThemeCount()
    }

    private fun updateGridHeight() {

        val themeCount = currentThemes.size
        val columns = 2
        val rows = ceil(themeCount / columns.toDouble()).toInt()

        val itemHeight =
            (200 * resources.displayMetrics.density).toInt()

        val bottomPadding =
            (8 * resources.displayMetrics.density).toInt()

        val targetRecyclerView = if (isSavedTab) {
            binding.savedThemeRecyclerView
        } else {
            binding.themeRecyclerView
        }

        targetRecyclerView.layoutParams =
            targetRecyclerView.layoutParams.apply {

                height = if (themeCount == 0) {
                    0
                } else {
                    (rows * itemHeight) + bottomPadding
                }
            }

        targetRecyclerView.requestLayout()
    }

    // ---------------- CONTACTS ----------------

    private fun setupContactRecyclerView() {

        contactAdapter = ContactAdapter(

            onContactClick = { contact ->

                val intent = Intent(
                    this,
                    ContactDetailsActivity::class.java
                ).apply {
                    putExtra(
                        ContactDetailsActivity.EXTRA_CONTACT_ID,
                        contact.id
                    )

                    putExtra(
                        ContactDetailsActivity.EXTRA_CONTACT_NAME,
                        contact.name
                    )

                    putExtra(
                        ContactDetailsActivity.EXTRA_PHONE_NUMBER,
                        contact.phoneNumber
                    )
                }

                contactDetailsLauncher.launch(intent)
            },

            onAvatarClick = { contact ->

                AvatarChooserBottomSheet(
                    context = this,
                    contact = contact,
                    onAvatarSelected = { selectedAvatar ->

                        contactAdapter.refreshAvatar(contact.id)

                        Toast.makeText(
                            this,
                            "Avatar updated for ${contact.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onGalleryClick = { selectedContact ->

                        pendingGalleryContactId = selectedContact.id

                        pickContactAvatar.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
                ).show()
            }
        )

        binding.contactRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = contactAdapter
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
        }

        setupAlphabetIndex()

        binding.contactSearch.addTextChangedListener(
            object : android.text.TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) = Unit

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    contactAdapter.filterContacts(
                        s.toString(),
                        selectedContactLetter
                    )

                    updateContactEmptyState()
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) = Unit
            }
        )

        binding.addContactHeaderButton.setOnClickListener {
            openAddContact()
        }

        binding.dialerButton.setOnClickListener {
            openDialer()
        }
    }

    // ---------------- A-Z ALPHABET INDEX ----------------

    private fun setupAlphabetIndex() {

        binding.alphabetIndex.removeAllViews()

        binding.alphabetIndex.setPadding(
            0,
            dp(10),
            0,
            dp(10)
        )

        updateAlphabetIndex()
    }

    private fun updateAlphabetIndex() {

        binding.alphabetIndex.removeAllViews()

        val availableLetters = contactAdapter.getAvailableLetters()

        for (letter in availableLetters) {

            val letterView = TextView(this).apply {

                text = letter.toString()

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(20)
                )

                gravity = android.view.Gravity.CENTER

                textSize = 10f
                setTextColor(inactiveColor)

                setOnClickListener {

                    selectedContactLetter = letter

                    contactAdapter.filterContacts(
                        binding.contactSearch.text.toString(),
                        letter
                    )

                    updateAlphabetSelection()
                    updateContactEmptyState()

                    binding.contactRecyclerView.smoothScrollToPosition(0)
                }
            }

            binding.alphabetIndex.addView(letterView)
        }

        updateAlphabetSelection()
    }

    private fun updateAlphabetSelection() {

        for (index in 0 until binding.alphabetIndex.childCount) {

            val letterView =
                binding.alphabetIndex.getChildAt(index) as TextView

            val letter = letterView.text.first()

            if (letter == selectedContactLetter) {

                letterView.setTextColor(activeColor)

                letterView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

            } else {

                letterView.setTextColor(inactiveColor)

                letterView.setTypeface(
                    null,
                    android.graphics.Typeface.NORMAL
                )
            }
        }
    }

    // ---------------- SHOW CONTACTS ----------------

    private fun showContacts() {

        isSavedTab = false
        isContactsTab = true

        updateHeaderActionIcon()

        selectedContactLetter = null

        if (::contactAdapter.isInitialized) {
            contactAdapter.filterContacts("", null)
        }

        updateAlphabetSelection()
        updateNavigationSelection(binding.navContact)

        binding.topTitle.text = "Contacts"

        binding.addContactHeaderButton.visibility = View.VISIBLE
        binding.savedGalleryButton.visibility = View.GONE
        binding.dialerButton.visibility = View.VISIBLE
        binding.defaultButton.visibility = View.GONE

        binding.categoryScroll.visibility = View.GONE
        binding.galleryHeader.visibility = View.GONE

        // Hide both theme grids on Contacts.
        binding.themeRecyclerView.visibility = View.GONE
        binding.savedThemeRecyclerView.visibility = View.GONE

        binding.emptySavedState.visibility = View.GONE

        binding.contactSection.visibility = View.VISIBLE

        binding.contactSearch.setText("")

        binding.homeScrollView.smoothScrollTo(0, 0)

        if (hasContactsPermission()) {

            if (shouldRefreshContacts) {
                contactsLoaded = false
                shouldRefreshContacts = false
            }

            if (!contactsLoaded) {
                loadContacts()
            }

        } else {

            binding.emptyContactState.text =
                "Allow Contacts permission to see your phone contacts."

            binding.emptyContactState.visibility = View.VISIBLE

            requestContactsPermission.launch(
                Manifest.permission.READ_CONTACTS
            )
        }
    }

    private fun hasContactsPermission(): Boolean {

        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    // ---------------- LOAD CONTACTS ----------------

    private fun loadContacts() {

        if (!hasContactsPermission()) return

        if (contactsLoading || contactsLoaded) return

        contactsLoading = true

        contactsExecutor.execute {

            val contacts = mutableListOf<ContactModel>()
            var loadError: Exception? = null

            try {

                val phoneNumbers = mutableMapOf<String, String>()

                val phoneProjection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone.IS_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone._ID
                )

                val phoneSortOrder =
                    "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                            "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC, " +
                            "${ContactsContract.CommonDataKinds.Phone._ID} ASC"

                contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    phoneProjection,
                    null,
                    null,
                    phoneSortOrder
                )?.use { cursor ->

                    val idIndex = cursor.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                    )

                    val numberIndex = cursor.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    )

                    while (cursor.moveToNext()) {

                        val contactId = cursor.getString(idIndex) ?: continue
                        val number = cursor.getString(numberIndex) ?: ""

                        if (
                            number.isNotBlank() &&
                            !phoneNumbers.containsKey(contactId)
                        ) {
                            phoneNumbers[contactId] = number
                        }
                    }
                }

                val projection = arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                )

                val sortOrder =
                    "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

                contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    projection,
                    null,
                    null,
                    sortOrder
                )?.use { cursor ->

                    Log.d(
                        "LiquidContacts",
                        "Cursor total contacts: ${cursor.count}"
                    )

                    val idIndex = cursor.getColumnIndexOrThrow(
                        ContactsContract.Contacts._ID
                    )

                    val nameIndex = cursor.getColumnIndexOrThrow(
                        ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                    )

                    while (cursor.moveToNext()) {

                        val contactId = cursor.getString(idIndex) ?: continue

                        val name = cursor.getString(nameIndex)
                            ?.takeIf { it.isNotBlank() }
                            ?: "Unknown"

                        contacts.add(
                            ContactModel(
                                id = contactId,
                                name = name,
                                phoneNumber = phoneNumbers[contactId] ?: ""
                            )
                        )
                    }
                }

            } catch (exception: Exception) {
                loadError = exception
            }

            mainHandler.post {

                contactsLoading = false

                if (isFinishing || isDestroyed) return@post

                if (loadError != null) {

                    Log.e(
                        "LiquidContacts",
                        "Error loading contacts",
                        loadError
                    )

                    Toast.makeText(
                        this,
                        if (loadError is SecurityException) {
                            "Unable to access contacts."
                        } else {
                            "Something went wrong while loading contacts."
                        },
                        Toast.LENGTH_SHORT
                    ).show()

                    return@post
                }

                Log.d(
                    "LiquidContacts",
                    "Loaded contacts: ${contacts.size}"
                )

                contactAdapter.setContacts(contacts)

                val availableLetters = contactAdapter.getAvailableLetters()

                if (
                    selectedContactLetter != null &&
                    selectedContactLetter !in availableLetters
                ) {
                    selectedContactLetter = null
                }

                updateAlphabetIndex()

                contactAdapter.filterContacts(
                    binding.contactSearch.text.toString(),
                    selectedContactLetter
                )

                updateContactEmptyState()

                contactsLoaded = true
            }
        }
    }

    // ---------------- CONTACT PHONE NUMBER ----------------

    private fun getContactPhoneNumber(contactId: String): String {

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val selection =
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"

        val selectionArgs = arrayOf(contactId)

        val sortOrder =
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone._ID} ASC"

        return try {

            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->

                if (cursor.moveToFirst()) {
                    cursor.getString(
                        cursor.getColumnIndexOrThrow(
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        )
                    ) ?: ""
                } else {
                    ""
                }

            } ?: ""

        } catch (exception: Exception) {

            Log.e(
                "LiquidContacts",
                "Error reading phone number for contact ID: $contactId",
                exception
            )

            ""
        }
    }

    // ---------------- CONTACT EMPTY STATE ----------------

    private fun updateContactRecyclerViewHeight() {
        binding.contactRecyclerView.requestLayout()
    }

    private fun updateContactEmptyState() {

        val isEmpty = contactAdapter.itemCount == 0

        updateContactRecyclerViewHeight()

        binding.emptyContactState.visibility =
            if (isEmpty) View.VISIBLE else View.GONE

        if (isEmpty) {

            binding.emptyContactState.text =
                if (binding.contactSearch.text.isNotEmpty()) {
                    "No contacts found."
                } else if (selectedContactLetter != null) {
                    "No contacts found for ${selectedContactLetter}."
                } else {
                    "No contacts available on your phone."
                }
        }
    }

    // ---------------- ADD CONTACT ----------------

    private fun openAddContact() {

        try {

            val intent = Intent(
                Intent.ACTION_INSERT,
                ContactsContract.Contacts.CONTENT_URI
            )

            shouldRefreshContacts = true
            startActivity(intent)

        } catch (exception: Exception) {

            Toast.makeText(
                this,
                "Unable to open Add Contact screen.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ---------------- DIALER ----------------

    private fun openDialer() {
        ExternalDialerHelper.openDialer(this)
    }

    // ---------------- CATEGORIES ----------------

    private fun setupCategories() {

        binding.categoryAll.setOnClickListener {
            selectCategory(ThemeRepository.CATEGORY_ALL)
        }

        binding.categoryNature.setOnClickListener {
            selectCategory(ThemeRepository.CATEGORY_NATURE)
        }

        binding.categoryNeon.setOnClickListener {
            selectCategory(ThemeRepository.CATEGORY_NEON)
        }

        binding.categoryLove.setOnClickListener {
            selectCategory(ThemeRepository.CATEGORY_LOVE)
        }

        binding.categoryMinimal.setOnClickListener {
            selectCategory(ThemeRepository.CATEGORY_MINIMAL)
        }
    }

    private fun selectCategory(category: String) {

        isSavedTab = false
        isContactsTab = false

        updateHeaderActionIcon()

        selectedCategory = category

        binding.topTitle.text = "Templates"

        binding.addContactHeaderButton.visibility = View.GONE
        binding.dialerButton.visibility = View.GONE
        binding.defaultButton.visibility = View.VISIBLE

        updateDefaultButton()

        binding.categoryScroll.visibility = View.VISIBLE
        binding.galleryHeader.visibility = View.VISIBLE
        binding.savedGalleryButton.visibility = View.GONE

        // Show Templates grid and hide Saved grid.
        binding.themeRecyclerView.visibility = View.VISIBLE
        binding.savedThemeRecyclerView.visibility = View.GONE

        binding.contactSection.visibility = View.GONE
        binding.emptySavedState.visibility = View.GONE

        currentThemes =
            ThemeRepository.getThemesByCategory(category) +
                    ThemeRepository.getCachedOnlineThemes(category)

        // Update only Templates adapter.
        themeAdapter.updateThemes(currentThemes)

        binding.galleryTitle.text = "Explore themes"

        updateThemeCount()
        updateGridHeight()
        updateCategorySelection()

        loadOnlineThemes(category)

        binding.homeScrollView.smoothScrollTo(0, 0)
    }

    // ---------------- ONLINE THEMES ----------------

    private fun loadOnlineThemes(category: String) {

        if (category == ThemeRepository.CATEGORY_ALL) {

            val categories = listOf(
                ThemeRepository.CATEGORY_LOVE,
                ThemeRepository.CATEGORY_NEON,
                ThemeRepository.CATEGORY_NATURE,
                ThemeRepository.CATEGORY_MINIMAL
            )

            for (itemCategory in categories) {

                val cachedThemes =
                    ThemeRepository.getCachedOnlineThemes(itemCategory)

                if (cachedThemes.isNotEmpty()) {
                    continue
                }

                ThemeRepository.fetchOnlineThemes(itemCategory) { _, error ->

                    if (isFinishing || isDestroyed) {
                        return@fetchOnlineThemes
                    }

                    if (error != null) {
                        Log.w(
                            "LiquidThemes",
                            "Unable to load $itemCategory themes: $error"
                        )
                        return@fetchOnlineThemes
                    }

                    if (
                        selectedCategory == ThemeRepository.CATEGORY_ALL &&
                        !isSavedTab &&
                        !isContactsTab
                    ) {
                        currentThemes =
                            ThemeRepository.getThemesByCategory(
                                ThemeRepository.CATEGORY_ALL
                            ) + ThemeRepository.getCachedOnlineThemes(
                                ThemeRepository.CATEGORY_ALL
                            )

                        themeAdapter.updateThemes(currentThemes)
                        updateThemeCount()
                        updateGridHeight()
                    }

                    Log.d(
                        "LiquidThemes",
                        "Updated All tab with $itemCategory themes"
                    )
                }
            }

            return
        }

        val cachedThemes =
            ThemeRepository.getCachedOnlineThemes(category)

        if (cachedThemes.isNotEmpty()) {
            return
        }

        ThemeRepository.fetchOnlineThemes(category) { _, error ->

            if (isFinishing || isDestroyed) {
                return@fetchOnlineThemes
            }

            if (
                selectedCategory != category ||
                isSavedTab ||
                isContactsTab
            ) {
                return@fetchOnlineThemes
            }

            if (error != null) {
                Log.w(
                    "LiquidThemes",
                    "Unable to load online themes: $error"
                )
                return@fetchOnlineThemes
            }

            currentThemes =
                ThemeRepository.getThemesByCategory(category) +
                        ThemeRepository.getCachedOnlineThemes(category)

            themeAdapter.updateThemes(currentThemes)

            updateThemeCount()
            updateGridHeight()

            Log.d(
                "LiquidThemes",
                "Loaded ${currentThemes.size} themes for $category"
            )
        }
    }

    // ---------------- SAVED THEMES ----------------

    private fun showSavedThemes() {

        isSavedTab = true
        isContactsTab = false

        updateHeaderActionIcon()

        binding.topTitle.text = "Saved"

        binding.addContactHeaderButton.visibility = View.GONE
        binding.dialerButton.visibility = View.GONE
        binding.defaultButton.visibility = View.GONE

        updateNavigationSelection(binding.navSaved)

        binding.categoryScroll.visibility = View.GONE
        binding.galleryHeader.visibility = View.VISIBLE
        binding.savedGalleryButton.visibility = View.VISIBLE

        // Hide Templates grid.
        binding.themeRecyclerView.visibility = View.GONE

        // Show separate Saved grid.
        binding.savedThemeRecyclerView.visibility = View.VISIBLE

        binding.contactSection.visibility = View.GONE

        val prefs = getSharedPreferences(
            ThemePreviewActivity.PREFS_NAME,
            MODE_PRIVATE
        )

        val savedKeys = prefs.getStringSet(
            ThemePreviewActivity.KEY_SAVED_THEMES,
            emptySet()
        ) ?: emptySet()

        currentThemes = ThemeRepository.getAllAvailableThemes().filter { theme ->
            theme.key in savedKeys
        }

        // Update only Saved adapter.
        savedThemeAdapter.updateThemes(currentThemes)

        binding.galleryTitle.text = "Saved themes"
        binding.themeCount.text = "${currentThemes.size} saved"

        binding.emptySavedState.visibility =
            if (currentThemes.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }

        updateGridHeight()

        binding.homeScrollView.smoothScrollTo(0, 0)
    }

    private fun updateThemeCount() {
        binding.themeCount.text = "${currentThemes.size} themes"
    }

    // ---------------- CATEGORY SELECTION ----------------

    private fun updateCategorySelection() {

        val categories = listOf(
            binding.categoryAll,
            binding.categoryNature,
            binding.categoryNeon,
            binding.categoryLove,
            binding.categoryMinimal
        )

        categories.forEach { categoryView ->

            val isSelected =
                categoryView.text.toString() == selectedCategory

            if (isSelected) {

                categoryView.setBackgroundResource(
                    R.drawable.bg_category_selected
                )

                categoryView.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.white
                    )
                )

                categoryView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

            } else {

                categoryView.setBackgroundResource(
                    R.drawable.bg_glass_pill
                )

                categoryView.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.text_secondary
                    )
                )

                categoryView.setTypeface(
                    null,
                    android.graphics.Typeface.NORMAL
                )
            }
        }
    }

    // ---------------- BOTTOM NAVIGATION ----------------

    private fun updateNavigationSelection(
        selectedItem: MaterialCardView
    ) {

        val navigationItems = listOf(
            binding.navContact,
            binding.navTemplate,
            binding.navSaved
        )

        navigationItems.forEach { item ->

            val isSelected = item == selectedItem

            item.setCardBackgroundColor(
                ContextCompat.getColor(
                    this,
                    R.color.navigation_item_background
                )
            )

            item.strokeWidth = 0

            val contentLayout = item.getChildAt(0) as? LinearLayout
                ?: return@forEach

            for (index in 0 until contentLayout.childCount) {

                val child = contentLayout.getChildAt(index)

                when (child) {

                    is ImageView -> {

                        child.setColorFilter(
                            if (isSelected) {
                                activeColor
                            } else {
                                inactiveColor
                            }
                        )
                    }

                    is TextView -> {

                        child.setTextColor(
                            if (isSelected) {
                                activeColor
                            } else {
                                inactiveColor
                            }
                        )

                        child.setTypeface(
                            null,
                            if (isSelected) {
                                android.graphics.Typeface.BOLD
                            } else {
                                android.graphics.Typeface.NORMAL
                            }
                        )
                    }
                }
            }
        }
    }

    private fun setupNavigation() {

        binding.navContact.setOnClickListener {
            showContacts()
        }

        binding.navTemplate.setOnClickListener {

            templateTabClickCount++

            Log.d(
                "TemplateTabAd",
                "Template Tab Click: $templateTabClickCount"
            )

            if (templateTabClickCount % 3 == 0) {

                Log.d(
                    "TemplateTabAd",
                    "3rd Template Tab Click - Showing Interstitial"
                )

                AdManager.showTemplateInterstitial(this) {

                    Log.d(
                        "TemplateTabAd",
                        "Interstitial finished - Returning to Templates"
                    )

                    if (!isFinishing && !isDestroyed) {

                        updateNavigationSelection(binding.navTemplate)

                        selectCategory(selectedCategory)

                        AdManager.loadTemplateInterstitial(this)
                    }
                }

            } else {

                updateNavigationSelection(binding.navTemplate)

                selectCategory(selectedCategory)
            }
        }

        binding.navSaved.setOnClickListener {
            showSavedThemes()
        }
    }

    // ---------------- CLICK LISTENERS ----------------

    private fun setupClickListeners() {

        binding.settingsButton.setOnClickListener {

            if (isContactsTab) {

                startActivity(
                    Intent(
                        this,
                        CallHistoryActivity::class.java
                    )
                )

            } else {

                startActivity(
                    Intent(
                        this,
                        SettingsActivity::class.java
                    )
                )
            }
        }

        binding.savedGalleryButton.setOnClickListener {

            pickCustomThemePhoto.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
    }

    // ---------------- THEME PREVIEW ----------------

    private fun openThemePreview(themeKey: String) {

        val intent = Intent(
            this,
            ThemePreviewActivity::class.java
        )

        intent.putExtra(
            ThemePreviewActivity.EXTRA_THEME_KEY,
            themeKey
        )

        startActivity(intent)
    }

    // ---------------- COMING SOON ----------------

    private fun showComingSoon(feature: String) {

        Toast.makeText(
            this,
            "$feature will be added in the next step.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
