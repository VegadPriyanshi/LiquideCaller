
package com.liquidcaller.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.text.method.DigitsKeyListener
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.liquidcaller.app.databinding.ActivityEditContactBinding
import com.yalantis.ucrop.UCrop
import java.io.File

class EditContactActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditContactBinding

    private var contactId = ""
    private var originalName = ""
    private var originalPhoneNumber = ""

    private var originalAvatar = 0
    private var originalGalleryAvatar: String? = null

    private var isSaved = false

    private val requestWritePermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                performSave()
            } else {
                Toast.makeText(
                    this,
                    "Contacts permission is required to save changes.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val pickContactPhoto =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {
                launchAvatarCrop(uri)
            }
        }

    private val cropContactPhoto =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK && result.data != null) {

                val croppedUri = UCrop.getOutput(result.data!!)

                if (croppedUri != null) {

                    AvatarPreferences.saveGalleryAvatar(
                        this,
                        contactId,
                        croppedUri.toString()
                    )

                    loadAvatarPreview()

                    Toast.makeText(
                        this,
                        "Contact photo selected.",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {
                    showPhotoError()
                }

            } else {

                val error = result.data?.let {
                    UCrop.getError(it)
                }

                if (error != null) {
                    Log.e("LiquidEditContact", "Crop error", error)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEditContactBinding.inflate(layoutInflater)
        setContentView(binding.root)

        contactId = intent.getStringExtra(EXTRA_CONTACT_ID).orEmpty()
        originalName = intent.getStringExtra(EXTRA_CONTACT_NAME).orEmpty()
        originalPhoneNumber =
            intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()

        if (contactId.isBlank() || originalName.isBlank()) {
            Toast.makeText(
                this,
                "Unable to load contact.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        originalAvatar = AvatarPreferences.getAvatar(this, contactId)
        originalGalleryAvatar =
            AvatarPreferences.getGalleryAvatar(this, contactId)

        setupScreen()
        setupClickListeners()
        setupBackHandling()
    }

    private fun setupScreen() {

        setupPhoneNumberInput()

        binding.editContactNameInput.setText(originalName)
        binding.editPhoneNumberInput.setText(originalPhoneNumber)

        loadAvatarPreview()
    }

    private fun setupPhoneNumberInput() {

        binding.editPhoneNumberInput.apply {

            // Only allow numeric digits.
            keyListener = DigitsKeyListener.getInstance("0123456789")

            // Maximum 10 characters.
            filters = arrayOf(
                InputFilter.LengthFilter(10)
            )

            // Show numeric keyboard.
            inputType = InputType.TYPE_CLASS_NUMBER
        }
    }

    private fun setupClickListeners() {

        binding.editBackButton.setOnClickListener {
            finish()
        }

        binding.editAvatarButton.setOnClickListener {
            openAvatarChooser()
        }

        binding.saveContactButton.setOnClickListener {
            saveChanges()
        }
    }

    private fun setupBackHandling() {

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {
                    finish()
                }
            }
        )
    }

    private fun openAvatarChooser() {

        val currentContact = ContactModel(
            id = contactId,
            name = binding.editContactNameInput.text
                ?.toString()
                ?.trim()
                .orEmpty()
                .ifBlank { originalName },
            phoneNumber = binding.editPhoneNumberInput.text
                ?.toString()
                ?.trim()
                .orEmpty()
        )

        AvatarChooserBottomSheet(
            context = this,
            contact = currentContact,
            onAvatarSelected = {
                loadAvatarPreview()
            },
            onGalleryClick = {
                pickContactPhoto.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            }
        ).show()
    }

    private fun loadAvatarPreview() {

        val galleryAvatar = AvatarPreferences.getGalleryAvatar(
            this,
            contactId
        )

        val savedAvatar = AvatarPreferences.getAvatar(
            this,
            contactId
        )

        when {

            !galleryAvatar.isNullOrBlank() -> {
                try {
                    binding.editContactAvatar.setImageURI(
                        Uri.parse(galleryAvatar)
                    )

                    if (binding.editContactAvatar.drawable != null) {
                        binding.editContactAvatar.visibility = View.VISIBLE
                        binding.editAvatarInitials.visibility = View.GONE
                    } else {
                        showInitials()
                    }

                } catch (exception: Exception) {
                    showInitials()
                }
            }

            savedAvatar != 0 -> {
                try {
                    binding.editContactAvatar.setImageResource(savedAvatar)
                    binding.editContactAvatar.visibility = View.VISIBLE
                    binding.editAvatarInitials.visibility = View.GONE
                } catch (exception: Exception) {
                    showInitials()
                }
            }

            else -> showInitials()
        }

        val currentName = binding.editContactNameInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        binding.editAvatarInitials.text = getInitials(
            currentName.ifBlank { originalName }
        )
    }

    private fun showInitials() {
        binding.editContactAvatar.setImageDrawable(null)
        binding.editContactAvatar.visibility = View.GONE
        binding.editAvatarInitials.visibility = View.VISIBLE
    }

    private fun launchAvatarCrop(sourceUri: Uri) {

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

            val options = UCrop.Options().apply {
                setToolbarTitle("Edit Contact Photo")
                setToolbarColor(android.graphics.Color.parseColor("#171522"))
                setToolbarWidgetColor(android.graphics.Color.WHITE)
                setCompressionFormat(Bitmap.CompressFormat.JPEG)
                setCompressionQuality(90)
                setCircleDimmedLayer(true)
                setShowCropFrame(true)
                setShowCropGrid(true)
            }

            val cropIntent = UCrop.of(
                sourceUri,
                Uri.fromFile(outputFile)
            )
                .withAspectRatio(1f, 1f)
                .withMaxResultSize(1024, 1024)
                .withOptions(options)
                .getIntent(this)

            cropContactPhoto.launch(cropIntent)

        } catch (exception: Exception) {

            Log.e(
                "LiquidEditContact",
                "Unable to open photo editor",
                exception
            )

            showPhotoError()
        }
    }

    private fun validatePhoneNumber(): String? {

        val phoneNumber = binding.editPhoneNumberInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        binding.editPhoneNumberInput.error = null

        if (phoneNumber.length != 10 || phoneNumber.any { !it.isDigit() }) {

            binding.editPhoneNumberInput.error =
                "Enter exactly 10 digits."

            binding.editPhoneNumberInput.requestFocus()

            return null
        }

        return phoneNumber
    }

    private fun saveChanges() {

        val newName = binding.editContactNameInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        if (newName.isBlank()) {
            binding.editContactNameInput.error =
                "Contact name is required."
            binding.editContactNameInput.requestFocus()
            return
        }

        val newPhoneNumber = validatePhoneNumber() ?: return

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            performSave()
        } else {
            requestWritePermission.launch(
                Manifest.permission.WRITE_CONTACTS
            )
        }
    }

    private fun performSave() {

        val newName = binding.editContactNameInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        val newPhoneNumber = validatePhoneNumber() ?: return

        if (newName.isBlank()) {
            binding.editContactNameInput.error =
                "Contact name is required."
            binding.editContactNameInput.requestFocus()
            return
        }

        binding.saveContactButton.isEnabled = false

        try {

            val updated = ContactEditorRepository.updateContact(
                context = this,
                contactId = contactId,
                oldPhoneNumber = originalPhoneNumber,
                newName = newName,
                newPhoneNumber = newPhoneNumber
            )

            if (!updated) {
                Toast.makeText(
                    this,
                    "Unable to update this contact. It may be read-only.",
                    Toast.LENGTH_LONG
                ).show()

                binding.saveContactButton.isEnabled = true
                return
            }

            isSaved = true

            val resultIntent = Intent().apply {
                putExtra(EXTRA_UPDATED_NAME, newName)
                putExtra(EXTRA_UPDATED_PHONE_NUMBER, newPhoneNumber)
            }

            setResult(Activity.RESULT_OK, resultIntent)

            Toast.makeText(
                this,
                "Contact updated successfully!",
                Toast.LENGTH_SHORT
            ).show()

            finish()

        } catch (exception: Exception) {

            Log.e(
                "LiquidEditContact",
                "Unable to update contact",
                exception
            )

            Toast.makeText(
                this,
                "Unable to save contact changes. Please try again.",
                Toast.LENGTH_LONG
            ).show()

            binding.saveContactButton.isEnabled = true
        }
    }

    private fun restoreOriginalAvatar() {

        if (isSaved || contactId.isBlank()) return

        getSharedPreferences(
            "liquid_caller_avatars",
            MODE_PRIVATE
        ).edit().apply {

            putInt(
                "avatar_$contactId",
                originalAvatar
            )

            if (originalGalleryAvatar.isNullOrBlank()) {
                remove("gallery_avatar_$contactId")
            } else {
                putString(
                    "gallery_avatar_$contactId",
                    originalGalleryAvatar
                )
            }

            apply()
        }
    }

    override fun onDestroy() {
        if (!isSaved && !isChangingConfigurations) {
            restoreOriginalAvatar()
        }

        super.onDestroy()
    }

    private fun getInitials(name: String): String {

        val words = name.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }

        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words.first().first()}${words.last().first()}".uppercase()
        }
    }

    private fun showPhotoError() {
        Toast.makeText(
            this,
            "Unable to edit contact photo.",
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        const val EXTRA_CONTACT_ID = "edit_contact_id"
        const val EXTRA_CONTACT_NAME = "edit_contact_name"
        const val EXTRA_PHONE_NUMBER = "edit_contact_phone"

        const val EXTRA_UPDATED_NAME = "updated_contact_name"
        const val EXTRA_UPDATED_PHONE_NUMBER = "updated_contact_phone"
    }
}
