
package com.liquidcaller.app

import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.liquidcaller.app.databinding.ItemThemeBinding
import java.io.File

class ThemeAdapter(
    private var themeList: List<ThemeModel>,
    private val onThemeClick: (ThemeModel) -> Unit
) : RecyclerView.Adapter<ThemeAdapter.ThemeViewHolder>() {

    init {
        setHasStableIds(true)
    }

    inner class ThemeViewHolder(
        val binding: ItemThemeBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ThemeViewHolder {

        val binding = ItemThemeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return ThemeViewHolder(binding)
    }

    override fun getItemId(position: Int): Long {
        return themeList[position].key.hashCode().toLong()
    }

    override fun onBindViewHolder(
        holder: ThemeViewHolder,
        position: Int
    ) {

        val theme = themeList[position]
        val imageView = holder.binding.themeWallpaper
        val context = holder.itemView.context

        val imageModel: Any? = when {

            theme.isCustom -> {
                theme.customWallpaperPath
                    ?.takeIf { it.isNotBlank() }
                    ?.let { File(it) }
            }

            theme.isOnline -> {
                theme.thumbnailUrl ?: theme.wallpaperUrl
            }

            else -> {
                theme.wallpaperRes
            }
        }

        val placeholder = ColorDrawable(
            ContextCompat.getColor(
                context,
                R.color.card_background
            )
        )

        // Clear previous Glide request.
        Glide.with(holder.itemView).clear(imageView)

        // Show placeholder while loading.
        imageView.setImageDrawable(placeholder)

        if (imageModel != null) {

            Glide.with(holder.itemView)
                .load(imageModel)
                .centerCrop()
                .placeholder(placeholder)
                .error(placeholder)
                .dontAnimate()
                .into(imageView)
        }

        holder.itemView.isClickable = true
        holder.itemView.isFocusable = true

        holder.itemView.setOnClickListener {

            onThemeClick(theme)
        }
    }

    override fun getItemCount(): Int {
        return themeList.size
    }

    override fun onViewRecycled(holder: ThemeViewHolder) {

        // Let Glide release the previous image safely.
        Glide.with(holder.itemView)
            .clear(holder.binding.themeWallpaper)

        super.onViewRecycled(holder)
    }

    fun updateThemes(newThemes: List<ThemeModel>) {

        val oldList = themeList
        val updatedList = newThemes.toList()

        val diffCallback = object : DiffUtil.Callback() {

            override fun getOldListSize() = oldList.size

            override fun getNewListSize() = updatedList.size

            override fun areItemsTheSame(
                oldPosition: Int,
                newPosition: Int
            ): Boolean {

                return oldList[oldPosition].key ==
                        updatedList[newPosition].key
            }

            override fun areContentsTheSame(
                oldPosition: Int,
                newPosition: Int
            ): Boolean {

                return oldList[oldPosition] ==
                        updatedList[newPosition]
            }
        }

        val diffResult = DiffUtil.calculateDiff(diffCallback)

        themeList = updatedList

        diffResult.dispatchUpdatesTo(this)
    }
}
