package com.example.committeemanager.ui.committee

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.databinding.ItemMemberStatusBinding

class MemberStatusAdapter(
    private var members: List<MemberStatusData>,
    private val onWhatsappClick: (MemberStatusData) -> Unit,
    private val onRemoveClick: (MemberStatusData) -> Unit,
    private val onPaymentStatusClick: (MemberStatusData) -> Unit,
    private val onLongPress: (MemberStatusData) -> Unit = {},
) : RecyclerView.Adapter<MemberStatusAdapter.ViewHolder>() {

    data class MemberStatusData(
        val member: CommitteeMember,
        val isPaid: Boolean
    )

    fun updateMembers(newMembers: List<MemberStatusData>) {
        members = newMembers
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMemberStatusBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(members[position])
    }

    override fun getItemCount(): Int = members.size

    inner class ViewHolder(private val binding: ItemMemberStatusBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(data: MemberStatusData) {
            binding.tvMemberName.text = data.member.name
            binding.tvAvatarInitial.text = data.member.initial

            val (bgRes, letterColor) = when (data.member.avatarColorType) {
                AvatarColorType.YELLOW -> R.drawable.bg_avatar_soft_yellow to 0xFF8A5A00.toInt()
                AvatarColorType.RED -> R.drawable.bg_avatar_soft_pink to 0xFFC0392B.toInt()
                AvatarColorType.BLUE -> R.drawable.bg_avatar_soft_blue to 0xFF1F55C4.toInt()
            }
            binding.layoutAvatar.setBackgroundResource(bgRes)
            binding.tvAvatarInitial.setTextColor(letterColor)

            binding.root.alpha = if (data.member.isActive) 1f else 0.7f
            if (!data.member.isActive) {
                binding.tvStatusBadge.text = binding.root.context.getString(R.string.paused)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_paused)
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(binding.root.context, R.color.text_muted))
                binding.btnWhatsappShare.visibility = View.GONE
            } else if (data.isPaid) {
                binding.tvStatusBadge.text = binding.root.context.getString(R.string.paid)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_active)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(binding.root.context, R.color.status_paid_text)
                )
                binding.btnWhatsappShare.visibility = View.GONE
            } else {
                binding.tvStatusBadge.text = binding.root.context.getString(R.string.pending)
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(binding.root.context, R.color.status_unpaid_text)
                )
                binding.btnWhatsappShare.visibility = View.VISIBLE
            }

            binding.btnWhatsappShare.setOnClickListener {
                onWhatsappClick(data)
            }

            binding.btnRemoveMember.setOnClickListener {
                onRemoveClick(data)
            }

            binding.tvStatusBadge.setOnClickListener {
                if (data.member.isActive) onPaymentStatusClick(data)
            }
            binding.root.setOnLongClickListener {
                onLongPress(data)
                true
            }
        }
    }
}
