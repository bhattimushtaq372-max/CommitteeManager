package com.example.committeemanager.ui.committee

import com.example.committeemanager.utils.themeColor

import android.content.res.ColorStateList
import android.view.View
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.utils.isDarkTheme
import com.example.committeemanager.data.model.ScheduleItem
import com.example.committeemanager.data.model.ScheduleStatusType
import com.example.committeemanager.databinding.ItemScheduleTimelineBinding

class ScheduleTimelineAdapter(
    private var scheduleItems: List<ScheduleItem>,
    /** Months up to the current one can be tapped to set who received them. */
    private val onMonthClick: (ScheduleItem) -> Unit = {},
) : RecyclerView.Adapter<ScheduleTimelineAdapter.ViewHolder>() {

    fun updateSchedule(newItems: List<ScheduleItem>) {
        scheduleItems = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScheduleTimelineBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(scheduleItems[position], position, itemCount)
    }

    override fun getItemCount(): Int = scheduleItems.size

    inner class ViewHolder(private val binding: ItemScheduleTimelineBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ScheduleItem, position: Int, totalCount: Int) {
            val context = binding.root.context
            binding.tvMonthName.text = context.getString(R.string.month_label, item.monthNumber, item.monthName)
            binding.lineTop.visibility = if (position == 0) View.INVISIBLE else View.VISIBLE
            binding.lineBottom.visibility = if (position == totalCount - 1) View.INVISIBLE else View.VISIBLE

            val green = "#1F9D55".toColorInt()
            val yellow = context.themeColor(R.attr.accent500)
            val grey = if (context.isDarkTheme) context.themeColor(R.attr.appBorder) else "#BFC9D9".toColorInt()
            val dotColor: Int
            when (item.statusType) {
                ScheduleStatusType.COMPLETED -> {
                    dotColor = green
                    binding.lineTop.setBackgroundColor(green)
                    binding.lineBottom.setBackgroundColor(green)
                    binding.tvWinnerStatus.text = context.getString(R.string.winner_prefix, item.winnerName ?: "-")
                    binding.layoutCardContent.setBackgroundResource(R.drawable.bg_timeline_card)
                }
                ScheduleStatusType.CURRENT -> {
                    dotColor = yellow
                    binding.lineTop.setBackgroundColor(if (position == 0) grey else green)
                    binding.lineBottom.setBackgroundColor(grey)
                    binding.tvWinnerStatus.text = item.winnerName?.let { context.getString(R.string.winner_prefix, it) }
                        ?: context.getString(R.string.next_qura_draw)
                    binding.layoutCardContent.setBackgroundResource(R.drawable.bg_timeline_current)
                }
                ScheduleStatusType.UPCOMING -> {
                    dotColor = grey
                    binding.lineTop.setBackgroundColor(grey)
                    binding.lineBottom.setBackgroundColor(grey)
                    binding.tvWinnerStatus.text = context.getString(R.string.not_drawn_yet)
                    binding.layoutCardContent.setBackgroundResource(R.drawable.bg_timeline_card)
                }
            }
            binding.nodeCircle.backgroundTintList = ColorStateList.valueOf(dotColor)
            val editable = item.statusType != ScheduleStatusType.UPCOMING
            binding.ivEdit.visibility = if (editable) View.VISIBLE else View.GONE
            binding.layoutCardContent.isClickable = editable
            if (editable) binding.layoutCardContent.setOnClickListener { onMonthClick(item) }
            else binding.layoutCardContent.setOnClickListener(null)
            binding.tvWinnerStatus.setTextColor(
                ContextCompat.getColor(context, if (item.statusType == ScheduleStatusType.CURRENT) R.color.text_dark else R.color.text_muted)
            )
        }
    }
}
