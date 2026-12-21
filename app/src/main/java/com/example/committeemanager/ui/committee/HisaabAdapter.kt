package com.example.committeemanager.ui.committee

import com.example.committeemanager.utils.themeColor

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.HisaabItem
import com.example.committeemanager.databinding.ItemHisaabMemberBinding

class HisaabAdapter(
    private var items: List<HisaabItem>
) : RecyclerView.Adapter<HisaabAdapter.ViewHolder>() {

    fun updateData(newItems: List<HisaabItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHisaabMemberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemHisaabMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HisaabItem) {
            val context = binding.root.context
            binding.tvMemberName.text = item.memberName
            binding.tvPaymentDate.text = item.paymentDate
            binding.tvAmount.text = item.amountText

            if (item.isOwed) {
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.status_unpaid_text))
            } else {
                binding.tvAmount.setTextColor(context.themeColor(R.attr.appInkBrand))
            }
        }
    }
}
