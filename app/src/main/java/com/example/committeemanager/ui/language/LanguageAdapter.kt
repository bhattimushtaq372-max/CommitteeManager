package com.example.committeemanager.ui.language

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.LanguageItem
import com.example.committeemanager.databinding.ItemLanguageBinding

class LanguageAdapter(
    private var items: List<LanguageItem>,
    private val onItemClick: (LanguageItem) -> Unit,
) : RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder>() {

    fun updateData(newItems: List<LanguageItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val binding = ItemLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LanguageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LanguageViewHolder(private val binding: ItemLanguageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LanguageItem) {
            binding.tvLanguageTitle.text = item.title
            binding.imgFlagIcon.setImageResource(item.flagIconRes)

            // Native name only when it differs from the English name.
            val showSubtitle = !item.subtitle.equals(item.title, ignoreCase = true)
            binding.tvLanguageSubtitle.text = item.subtitle
            binding.tvLanguageSubtitle.visibility = if (showSubtitle) View.VISIBLE else View.GONE

            binding.imgRadioButton.setImageResource(
                if (item.isSelected) R.drawable.ic_radio_brand_on else R.drawable.ic_radio_brand_off,
            )
            binding.layoutContainer.setBackgroundResource(
                if (item.isSelected) R.drawable.bg_language_row_selected else R.drawable.bg_language_row,
            )
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }
}
