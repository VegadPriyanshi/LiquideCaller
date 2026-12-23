
package com.liquidcaller.app

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallHistoryItem(
    val id: Long,
    val name: String,
    val number: String,
    val type: Int,
    val typeLabel: String,
    val date: Long,
    val duration: Long
)

class CallHistoryAdapter(
    private val onCallBack: (String) -> Unit
) : RecyclerView.Adapter<CallHistoryAdapter.CallViewHolder>() {

    private val items = mutableListOf<CallHistoryItem>()

    fun submitList(newItems: List<CallHistoryItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CallViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_call_history, parent, false)

        return CallViewHolder(view)
    }

    override fun onBindViewHolder(holder: CallViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CallViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        private val card: MaterialCardView =
            itemView.findViewById(R.id.callCard)

        private val tvInitial: TextView =
            itemView.findViewById(R.id.tvCallerInitial)

        private val tvName: TextView =
            itemView.findViewById(R.id.tvCallerName)

        private val tvNumber: TextView =
            itemView.findViewById(R.id.tvCallerNumber)

        private val tvType: TextView =
            itemView.findViewById(R.id.tvCallType)

        private val tvDate: TextView =
            itemView.findViewById(R.id.tvCallDate)

        private val btnCallBack: MaterialButton =
            itemView.findViewById(R.id.btnCallBack)

        fun bind(item: CallHistoryItem) {
            val context = itemView.context

            tvName.text = item.name
            tvNumber.text = item.number.ifBlank { "Number unavailable" }

            tvInitial.text = item.name.firstOrNull()
                ?.uppercaseChar()
                ?.toString() ?: "?"

            tvType.text = item.typeLabel
            tvDate.text = SimpleDateFormat(
                "dd MMM, hh:mm a",
                Locale.getDefault()
            ).format(Date(item.date))

            if (item.type == android.provider.CallLog.Calls.MISSED_TYPE) {
                tvType.setTextColor(Color.parseColor("#E05A68"))
            } else {
                tvType.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )
            }

            btnCallBack.setOnClickListener {
                onCallBack(item.number)
            }

            card.setOnClickListener {
                if (item.number.isNotBlank()) {
                    onCallBack(item.number)
                }
            }
        }
    }
}
