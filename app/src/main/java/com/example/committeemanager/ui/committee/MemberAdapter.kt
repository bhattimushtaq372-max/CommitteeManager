package com.example.committeemanager.ui.committee

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.databinding.ItemMemberBinding

class MemberAdapter(
    private var members: List<CommitteeMember>,
    private val onRemoveClick: (CommitteeMember) -> Unit
) : RecyclerView.Adapter<MemberAdapter.MemberViewHolder>() {

    fun updateMembers(newMembers: List<CommitteeMember>) {
        members = newMembers
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(members[position])
    }

    override fun getItemCount(): Int = members.size

    inner class MemberViewHolder(private val binding: ItemMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(member: CommitteeMember) {
            binding.tvMemberName.text = member.name
            binding.tvMemberPhone.text = member.phone
            binding.tvAvatarInitial.text = member.initial

            val bgRes = when (member.avatarColorType) {
                AvatarColorType.YELLOW -> R.drawable.bg_avatar_yellow
                AvatarColorType.RED -> R.drawable.bg_avatar_pink
                AvatarColorType.BLUE -> R.drawable.bg_avatar_blue
            }
            binding.layoutAvatar.setBackgroundResource(bgRes)

            binding.btnRemoveMember.setOnClickListener {
                onRemoveClick(member)
            }
        }
    }
}
