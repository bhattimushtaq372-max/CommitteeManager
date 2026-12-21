package com.example.committeemanager.ui.committee

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.databinding.ActivityManageMembersBinding
import com.example.committeemanager.databinding.ItemMemberSelectBinding
import com.example.committeemanager.ui.widget.AppDialog
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar

/** Select members to mark active, pause, or delete in one go. */
class ManageMembersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityManageMembersBinding
    private lateinit var repository: CommitteeRepository
    private lateinit var committee: Committee
    private val selected = linkedSetOf<String>()
    private val adapter = SelectAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false)
        binding = ActivityManageMembersBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.layoutActions.padForNavigationBar()

        repository = CommitteeRepository(this)
        val id = intent.getStringExtra(EXTRA_COMMITTEE_ID)
        committee = repository.getCommittees().firstOrNull { it.id == id } ?: return finish()
        intent.getStringExtra(EXTRA_PRESELECT)?.let { selected += it }

        binding.rvMembers.layoutManager = LinearLayoutManager(this)
        binding.rvMembers.adapter = adapter
        binding.btnBack.setOnClickListener { finish() }
        binding.btnMarkActive.setOnClickListener { setActive(true) }
        binding.btnPause.setOnClickListener { setActive(false) }
        binding.btnDelete.setOnClickListener { confirmDelete() }
        renderButtons()
    }

    private fun renderButtons() {
        binding.tvPause.text = getString(R.string.pause_selected, selected.size)
        binding.tvDelete.text = getString(R.string.delete_selected, selected.size)
        val any = selected.isNotEmpty()
        listOf(binding.btnMarkActive, binding.btnPause, binding.btnDelete).forEach { it.alpha = if (any) 1f else 0.55f }
    }

    private fun setActive(active: Boolean) {
        if (selected.isEmpty()) return toast(getString(R.string.select_members_first))
        val count = selected.size
        save(committee.copy(members = committee.members.map { if (it.id in selected) it.copy(isActive = active) else it }))
        toast(getString(if (active) R.string.members_marked_active else R.string.members_paused, count))
    }

    private fun confirmDelete() {
        if (selected.isEmpty()) return toast(getString(R.string.select_members_first))
        AppDialog(this)
            .style(AppDialog.Style.DANGER)
            .title(getString(R.string.delete_members_title, selected.size))
            .message(getString(R.string.delete_members_message, committee.name))
            .positive(getString(R.string.delete), R.drawable.ic_trash_white) {
                val remaining = committee.members.filterNot { it.id in selected }
                val ids = remaining.map { it.id }.toSet()
                save(committee.copy(members = remaining, paymentDates = committee.paymentDates.filterKeys { it.substringAfter(':', "") in ids }))
            }
            .show()
    }

    private fun save(updated: Committee) {
        committee = updated
        repository.saveCommittee(updated)
        selected.clear()
        adapter.notifyDataSetChanged()
        renderButtons()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private inner class SelectAdapter : RecyclerView.Adapter<SelectAdapter.Holder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemMemberSelectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount() = committee.members.size

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(committee.members[position])

        inner class Holder(private val row: ItemMemberSelectBinding) : RecyclerView.ViewHolder(row.root) {
            fun bind(member: CommitteeMember) {
                val (bg, color) = when (member.avatarColorType) {
                    AvatarColorType.YELLOW -> R.drawable.bg_avatar_soft_yellow to 0xFF8A5A00.toInt()
                    AvatarColorType.RED -> R.drawable.bg_avatar_soft_pink to 0xFFC0392B.toInt()
                    AvatarColorType.BLUE -> R.drawable.bg_avatar_soft_blue to 0xFF1F55C4.toInt()
                }
                row.layoutAvatar.setBackgroundResource(bg)
                row.tvInitial.text = member.initial
                row.tvInitial.setTextColor(color)
                row.tvName.text = member.name
                row.tvPaused.visibility = if (member.isActive) View.GONE else View.VISIBLE
                row.cbSelect.isChecked = member.id in selected
                row.root.setOnClickListener {
                    if (!selected.remove(member.id)) selected += member.id
                    row.cbSelect.isChecked = member.id in selected
                    renderButtons()
                }
            }
        }
    }

    companion object {
        private const val EXTRA_COMMITTEE_ID = "extra_committee_id"
        private const val EXTRA_PRESELECT = "extra_preselect"

        fun intent(context: Context, committeeId: String, preselectMemberId: String? = null) =
            Intent(context, ManageMembersActivity::class.java)
                .putExtra(EXTRA_COMMITTEE_ID, committeeId)
                .putExtra(EXTRA_PRESELECT, preselectMemberId)
    }
}
