
package com.liquidcaller.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.liquidcaller.app.databinding.ActivityContactDetailsBinding

class ContactDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactDetailsBinding

    private var contactId: String = ""
    private var contactName: String = ""
    private var phoneNumber: String = ""

    private val editContactLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == Activity.RESULT_OK) {

                val data = result.data

                contactName = data?.getStringExtra(
                    EditContactActivity.EXTRA_UPDATED_NAME
                ) ?: contactName

                phoneNumber = data?.getStringExtra(
                    EditContactActivity.EXTRA_UPDATED_PHONE_NUMBER
                ) ?: phoneNumber

                setupContactDetails()

                // Inform MainActivity that its Contacts list must refresh.
                setResult(Activity.RESULT_OK)

                Toast.makeText(
                    this,
                    "Contact details updated.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityContactDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        contactId = intent.getStringExtra(EXTRA_CONTACT_ID).orEmpty()
        contactName = intent.getStringExtra(EXTRA_CONTACT_NAME).orEmpty()
        phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()

        if (contactId.isBlank() || contactName.isBlank()) {
            Toast.makeText(
                this,
                "Unable to load contact details.",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        setupContactDetails()
        setupClickListeners()
    }

    private fun setupContactDetails() {

        binding.contactName.text = contactName

        binding.contactNumberDetail.text =
            if (phoneNumber.isBlank()) {
                "No phone number available"
            } else {
                phoneNumber
            }

        binding.avatarInitials.text = getInitials(contactName)

        loadContactAvatar()
    }

    private fun loadContactAvatar() {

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
                    binding.contactAvatar.setImageURI(
                        Uri.parse(galleryAvatar)
                    )

                    if (binding.contactAvatar.drawable != null) {
                        binding.contactAvatar.visibility = View.VISIBLE
                        binding.avatarInitials.visibility = View.GONE
                    } else {
                        showInitials()
                    }

                } catch (exception: Exception) {
                    showInitials()
                }
            }

            savedAvatar != 0 -> {

                try {
                    binding.contactAvatar.setImageResource(savedAvatar)
                    binding.contactAvatar.visibility = View.VISIBLE
                    binding.avatarInitials.visibility = View.GONE

                } catch (exception: Exception) {
                    showInitials()
                }
            }

            else -> showInitials()
        }
    }

    private fun showInitials() {
        binding.contactAvatar.setImageDrawable(null)
        binding.contactAvatar.visibility = View.GONE
        binding.avatarInitials.visibility = View.VISIBLE
    }

    private fun setupClickListeners() {

        binding.backButton.setOnClickListener {
            finish()
        }

        binding.callButton.setOnClickListener {
            callContact()
        }

        binding.editContactButton.setOnClickListener {
            editContact()
        }
    }

    private fun callContact() {

        if (phoneNumber.isBlank()) {
            Toast.makeText(
                this,
                "This contact has no phone number.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        ExternalDialerHelper.openDialer(
            this,
            phoneNumber
        )
    }

    private fun editContact() {

        val editIntent = Intent(
            this,
            EditContactActivity::class.java
        ).apply {

            putExtra(
                EditContactActivity.EXTRA_CONTACT_ID,
                contactId
            )

            putExtra(
                EditContactActivity.EXTRA_CONTACT_NAME,
                contactName
            )

            putExtra(
                EditContactActivity.EXTRA_PHONE_NUMBER,
                phoneNumber
            )
        }

        editContactLauncher.launch(editIntent)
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

    companion object {
        const val EXTRA_CONTACT_ID = "extra_contact_id"
        const val EXTRA_CONTACT_NAME = "extra_contact_name"
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
    }
}
