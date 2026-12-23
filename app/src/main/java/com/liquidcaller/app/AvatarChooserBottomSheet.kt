package com.liquidcaller.app

import android.content.Context
import android.view.LayoutInflater
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.liquidcaller.app.databinding.BottomSheetAvatarChooserBinding

class AvatarChooserBottomSheet(
    private val context: Context,
    private val contact: ContactModel,
    private val onAvatarSelected: (Int) -> Unit,
    private val onGalleryClick: (ContactModel) -> Unit
) {

    private val avatarList = listOf(

        // Existing Avatars
        R.drawable.avatar_01,
        R.drawable.avatar_02,
        R.drawable.avatar_03,
        R.drawable.avatar_04,
        R.drawable.avatar_05,
        R.drawable.avatar_06,
        R.drawable.avatar_07,
        R.drawable.avatar_08,

        // Girls Avatars
        R.drawable.avatar_girl_01,
        R.drawable.avatar_girl_02,
        R.drawable.avatar_girl_03,
        R.drawable.avatar_girl_04,
        R.drawable.avatar_girl_05,
        R.drawable.avatar_girl_06,
        R.drawable.avatar_girl_07,
        R.drawable.avatar_girl_08,

        // Boys Avatars
        R.drawable.avatar_boy_01,
        R.drawable.avatar_boy_02,
        R.drawable.avatar_boy_03,
        R.drawable.avatar_boy_04,
        R.drawable.avatar_boy_05,
        R.drawable.avatar_boy_06,
        R.drawable.avatar_boy_07,
        R.drawable.avatar_boy_08,

        // Children Avatars
        R.drawable.avatar_child_01,
        R.drawable.avatar_child_02,
        R.drawable.avatar_child_03,
        R.drawable.avatar_child_04,
        R.drawable.avatar_child_05,
        R.drawable.avatar_child_06,
        R.drawable.avatar_child_07,
        R.drawable.avatar_child_08
    )

    fun show() {

        val dialog = BottomSheetDialog(context)

        val binding = BottomSheetAvatarChooserBinding.inflate(
            LayoutInflater.from(context)
        )

        binding.avatarContactName.text =
            "Choose a colorful avatar for ${contact.name}"

        val currentAvatar = AvatarPreferences.getAvatar(
            context,
            contact.id
        )

        binding.galleryAvatarButton.setOnClickListener {
            dialog.dismiss()
            onGalleryClick(contact)
        }

        binding.avatarOptionsRecyclerView.apply {

            layoutManager = GridLayoutManager(context, 4)

            adapter = AvatarChooserAdapter(
                avatarList = avatarList,
                selectedAvatar = currentAvatar
            ) { selectedAvatar ->

                AvatarPreferences.saveAvatar(
                    context,
                    contact.id,
                    selectedAvatar
                )

                onAvatarSelected(selectedAvatar)

                dialog.dismiss()
            }
        }

        dialog.setContentView(binding.root)
        dialog.show()
    }
}