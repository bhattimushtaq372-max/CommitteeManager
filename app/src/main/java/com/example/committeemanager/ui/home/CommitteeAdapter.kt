package com.example.committeemanager.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.IconType
import com.example.committeemanager.data.model.ProgressColorType
import com.example.committeemanager.databinding.ItemCommitteeBinding
import java.text.NumberFormat
import java.util.Locale

class CommitteeAdapter(
    private var committees: List<Committee>,
    private val onItemClick: (Committee) -> Unit = {}
) : RecyclerView.Adapter<CommitteeAdapter.CommitteeViewHolder>() {

    fun updateData(newCommittees: List<Committee>) {
        committees = newCommittees
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommitteeViewHolder {
        val binding = ItemCommitteeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CommitteeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CommitteeViewHolder, position: Int) {
        holder.bind(committees[position])
    }

    override fun getItemCount(): Int = committees.size

    inner class CommitteeViewHolder(private val binding: ItemCommitteeBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(committee: Committee) {
            binding.tvCommitteeName.text = committee.name
            val amount = committee.monthlyAmount.filter(Char::isDigit).toLongOrNull() ?: 0L
            binding.tvCommitteeDetails.text = binding.root.context.getString(
                R.string.committee_card_details,
                NumberFormat.getIntegerInstance(Locale.US).format(amount),
                binding.root.context.getString(
                    R.string.next_payment_short,
                    com.example.committeemanager.ui.qura.QuraLogic.format(
                        com.example.committeemanager.ui.qura.QuraLogic.dueDate(committee, com.example.committeemanager.ui.qura.QuraLogic.currentMonthIndex(committee)),
                        "d MMM",
                    ),
                ),
            )
            val activeMonth = (0 until (committee.durationMonths.toIntOrNull() ?: 12))
                .firstOrNull { it !in committee.paidOutMonths } ?: 0
            val paidCount = committee.paymentDates.keys.count { it.startsWith("$activeMonth:") }
            val progressPercent = if (committee.members.isEmpty()) 0 else paidCount * 100 / committee.members.size
            binding.progressBar.progress = progressPercent
            binding.tvPaidPercent.text = binding.root.context.getString(R.string.paid_suffix, progressPercent)

            // Set Icon
            val iconRes = when (committee.iconType) {
                IconType.FAMILY -> R.drawable.ic_family
                IconType.OFFICE -> R.drawable.ic_office
                IconType.MASJID -> R.drawable.ic_masjid
            }
            binding.imgCommitteeIcon.setImageResource(iconRes)

            // Set Progress Drawable Color
            val progressDrawableRes = when (committee.progressColorType) {
                ProgressColorType.YELLOW -> R.drawable.bg_progress_bar_yellow
                ProgressColorType.BLUE -> R.drawable.bg_progress_bar_blue
                ProgressColorType.NAVY -> R.drawable.bg_progress_bar_navy
            }
            binding.progressBar.progressDrawable = ContextCompat.getDrawable(
                binding.root.context,
                progressDrawableRes
            )

            binding.root.setOnClickListener {
                onItemClick(committee)
            }
        }
    }
}
