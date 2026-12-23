
package com.liquidcaller.app

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.liquidcaller.app.databinding.ItemContactBinding
import java.util.Locale

class ContactAdapter(
    private val onContactClick: (ContactModel) -> Unit,
    private val onAvatarClick: (ContactModel) -> Unit = {}
) : RecyclerView.Adapter<ContactAdapter.ContactViewHolder>() {

    private var allContacts = listOf<ContactModel>()
    private var displayedContacts = listOf<ContactModel>()

    private var currentQuery = ""
    private var currentLetter: Char? = null

    private val avatarColors = listOf(
        "#604A87",
        "#356D79",
        "#925D70",
        "#536C9A",
        "#927044",
        "#537D65",
        "#785B91",
        "#9A5D51"
    )

    inner class ContactViewHolder(
        val binding: ItemContactBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ContactViewHolder {

        val binding = ItemContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ContactViewHolder,
        position: Int
    ) {

        val contact = displayedContacts[position]
        val binding = holder.binding
        val context = binding.root.context

        binding.contactName.text = contact.name

        binding.contactNumber.text =
            if (contact.phoneNumber.isBlank()) {
                "No phone number"
            } else {
                contact.phoneNumber
            }

        // Contact initials
        binding.avatarInitials.text = getInitials(contact.name)

        // Unique background color for each contact
        val color = avatarColors[
            Math.floorMod(contact.id.hashCode(), avatarColors.size)
        ]

        val background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(color))
            setStroke(1, Color.parseColor("#80FFFFFF"))
        }

        binding.avatarContainer.background = background

        // Get saved Gallery photo
        val galleryAvatar = AvatarPreferences.getGalleryAvatar(
            context,
            contact.id
        )

        // Get saved built-in avatar
        val savedAvatar = AvatarPreferences.getAvatar(
            context,
            contact.id
        )

        // Display Gallery photo or built-in avatar
        when {

            !galleryAvatar.isNullOrBlank() -> {

                try {
                    binding.contactAvatar.setImageURI(
                        Uri.parse(galleryAvatar)
                    )

                    binding.contactAvatar.visibility = View.VISIBLE
                    binding.avatarInitials.visibility = View.GONE

                } catch (exception: Exception) {

                    binding.contactAvatar.setImageDrawable(null)
                    binding.contactAvatar.visibility = View.GONE
                    binding.avatarInitials.visibility = View.VISIBLE
                }
            }

            savedAvatar != 0 -> {

                binding.contactAvatar.setImageResource(savedAvatar)

                binding.contactAvatar.visibility = View.VISIBLE
                binding.avatarInitials.visibility = View.GONE
            }

            else -> {

                binding.contactAvatar.setImageDrawable(null)

                binding.contactAvatar.visibility = View.GONE
                binding.avatarInitials.visibility = View.VISIBLE
            }
        }

        // Whole contact row click
        binding.root.setOnClickListener {
            onContactClick(contact)
        }

        // Avatar click is separate from row click
        binding.avatarContainer.setOnClickListener {
            onAvatarClick(contact)
        }
    }

    override fun getItemCount(): Int {
        return displayedContacts.size
    }

    fun setContacts(contacts: List<ContactModel>) {

        allContacts = contacts.sortedBy {
            it.name.lowercase(Locale.getDefault())
        }

        applyFilters()
    }

    fun getAvailableLetters(): List<Char> {

        return allContacts
            .mapNotNull { contact ->
                contact.name
                    .trim()
                    .firstOrNull()
                    ?.uppercaseChar()
            }
            .filter { it in 'A'..'Z' }
            .distinct()
            .sorted()
    }

    fun filterContacts(
        query: String,
        letter: Char? = currentLetter
    ) {

        currentQuery = query.trim()
        currentLetter = letter?.uppercaseChar()

        applyFilters()
    }

    private fun applyFilters() {

        displayedContacts = allContacts.filter { contact ->

            val matchesSearch =
                currentQuery.isBlank() ||
                        contact.name.contains(
                            currentQuery,
                            ignoreCase = true
                        ) ||
                        contact.phoneNumber.contains(
                            currentQuery,
                            ignoreCase = true
                        )

            val matchesLetter =
                currentLetter == null ||
                        contact.name.trim()
                            .firstOrNull()
                            ?.uppercaseChar() == currentLetter

            matchesSearch && matchesLetter
        }

        notifyDataSetChanged()
    }

    private fun getInitials(name: String): String {

        val words = name.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }

        return when {

            words.isEmpty() -> "?"

            words.size == 1 -> {
                words[0].take(2).uppercase(Locale.getDefault())
            }

            else -> {
                "${words.first().first()}${words.last().first()}"
                    .uppercase(Locale.getDefault())
            }
        }
    }

    fun refreshAvatar(contactId: String) {

        val position = displayedContacts.indexOfFirst {
            it.id == contactId
        }

        if (position != -1) {
            notifyItemChanged(position)
        }
    }
}
