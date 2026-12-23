
package com.liquidcaller.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OnboardingAdapter(
    private val pages: List<OnboardingPage>
) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    class OnboardingViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val illustration: ImageView =
            itemView.findViewById(R.id.onboardingIllustration)

        val illustrationContainer: FrameLayout =
            itemView.findViewById(R.id.onboardingIllustrationContainer)

        val title: TextView =
            itemView.findViewById(R.id.onboardingTitle)

        val description: TextView =
            itemView.findViewById(R.id.onboardingDescription)

        val adSpacer: View =
            itemView.findViewById(R.id.onboardingAdSpacer)

        val nativeAdContainer: FrameLayout =
            itemView.findViewById(R.id.onboardingNativeAdContainer)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OnboardingViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_onboarding_page,
                parent,
                false
            )

        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OnboardingViewHolder,
        position: Int
    ) {

        val page = pages[position]

        holder.illustration.setImageResource(page.image)
        holder.title.text = page.title
        holder.description.text = page.description

        val isAdPage = position == 0 || position == 3

        // Hide old page-level ad container.
        holder.nativeAdContainer.visibility = View.GONE
        holder.adSpacer.visibility = View.GONE

        // Keep illustration size suitable for available page space.
        holder.illustrationContainer.layoutParams =
            holder.illustrationContainer.layoutParams.apply {
                height = dpToPx(
                    holder.itemView,
                    if (isAdPage) 190 else 280
                )
            }
    }

    override fun getItemCount(): Int = pages.size

    private fun dpToPx(view: View, dp: Int): Int {
        return (dp * view.resources.displayMetrics.density).toInt()
    }
}
