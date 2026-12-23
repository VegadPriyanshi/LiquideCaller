
package com.liquidcaller.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.liquidcaller.app.databinding.ItemAvatarOptionBinding

class AvatarChooserAdapter(
    private val avatarList: List<Int>,
    private val selectedAvatar: Int,
    private val onAvatarClick: (Int) -> Unit
) : RecyclerView.Adapter<AvatarChooserAdapter.AvatarViewHolder>() {

    inner class AvatarViewHolder(
        val binding: ItemAvatarOptionBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): AvatarViewHolder {

        val binding = ItemAvatarOptionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return AvatarViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: AvatarViewHolder,
        position: Int
    ) {
        val avatar = avatarList[position]
        val binding = holder.binding

        binding.avatarOptionImage.setImageResource(avatar)

        binding.avatarSelectedIndicator.visibility =
            if (avatar == selectedAvatar) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }

        binding.root.setOnClickListener {
            onAvatarClick(avatar)
        }
    }

    override fun getItemCount(): Int = avatarList.size
}
