package com.example.committeemanager.ui.qura

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.committeemanager.R
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.databinding.FragmentQuraBinding
import com.example.committeemanager.databinding.ItemWinnerBinding
import com.example.committeemanager.ui.committee.CommitteeDetailsActivity
import com.example.committeemanager.ui.committee.CommitteeViewModel
import com.example.committeemanager.utils.matchStatusBarHeight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class QuraFragment : Fragment() {

    private var _binding: FragmentQuraBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CommitteeViewModel by activityViewModels()
    private var committees: List<Committee> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQuraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.statusBarSpace.matchStatusBarHeight()

        viewModel.committees.observe(viewLifecycleOwner) { list ->
            committees = list
            if (list.none { it.id == viewModel.selectedCommitteeId }) {
                viewModel.selectedCommitteeId = list.firstOrNull()?.id
            }
            render()
        }

        binding.btnCommitteePicker.setOnClickListener { showCommitteePicker() }
        binding.btnDraw.setOnClickListener {
            selectedCommittee()?.let { startActivity(QuraDrawActivity.intent(requireContext(), it.id)) }
        }
        binding.btnOpenCommittee.setOnClickListener {
            val committee = selectedCommittee() ?: return@setOnClickListener
            startActivity(
                Intent(requireContext(), CommitteeDetailsActivity::class.java)
                    .putExtra(CommitteeDetailsActivity.EXTRA_COMMITTEE_ID, committee.id)
                    .putExtra(CommitteeDetailsActivity.EXTRA_START_SUB_TAB, CommitteeDetailsActivity.SUB_TAB_QURA),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshCommittees()
    }

    private fun selectedCommittee(): Committee? = committees.firstOrNull { it.id == viewModel.selectedCommitteeId }

    private fun render() {
        val committee = selectedCommittee()
        binding.btnDraw.isEnabled = committee != null
        binding.btnOpenCommittee.isEnabled = committee != null
        if (committee == null) {
            binding.tvCommitteeName.setText(R.string.no_committees_yet)
            binding.tvDrawMonth.text = ""
            binding.tvDrawStatus.setText(R.string.no_committees_yet)
            binding.tvDrawSubtitle.text = ""
            binding.tvInDrawCount.text = "0"
            binding.tvWonCount.text = "0"
            renderWinners(null)
            return
        }

        val month = QuraLogic.currentMonthIndex(committee)
        val winner = committee.winnersByMonth[month]
        binding.tvCommitteeName.text = committee.name
        binding.tvDrawMonth.text = getString(R.string.qura_this_month, monthLabel(committee, month))
        binding.tvDrawStatus.text = winner?.let { getString(R.string.winner_prefix, it) } ?: getString(R.string.qura_ready)
        binding.tvDrawSubtitle.text = winner?.let { getString(R.string.qura_winner_subtitle, it) }
            ?: getString(R.string.qura_subtitle)
        binding.tvInDrawCount.text = QuraLogic.remainingCandidates(committee).size.toString()
        binding.tvWonCount.text = committee.winnersByMonth.size.toString()

        binding.btnDraw.isEnabled = winner == null
        binding.btnDraw.alpha = if (winner == null) 1f else 0.6f
        binding.btnDraw.text = winner?.let { getString(R.string.winner_selected_button, it) }
            ?: getString(R.string.btn_draw_parchi)

        renderWinners(committee)
    }

    private fun renderWinners(committee: Committee?) {
        binding.layoutWinners.removeAllViews()
        val winners = committee?.winnersByMonth?.toSortedMap(compareByDescending { it }).orEmpty()
        binding.layoutWinners.visibility = if (winners.isEmpty()) View.GONE else View.VISIBLE
        binding.tvNoWinners.visibility = if (winners.isEmpty()) View.VISIBLE else View.GONE

        val avatars = listOf(R.drawable.bg_avatar_yellow, R.drawable.bg_avatar_pink, R.drawable.bg_avatar_blue)
        winners.entries.forEachIndexed { index, (month, name) ->
            val row = ItemWinnerBinding.inflate(layoutInflater, binding.layoutWinners, false)
            row.tvInitial.text = name.take(1).uppercase()
            row.layoutAvatar.setBackgroundResource(avatars[index % avatars.size])
            row.tvWinnerName.text = name
            row.tvWinnerMonth.text = monthLabel(committee!!, month)
            binding.layoutWinners.addView(row.root)
        }
    }

    private fun showCommitteePicker() {
        if (committees.isEmpty()) return
        PopupMenu(requireContext(), binding.btnCommitteePicker).apply {
            committees.forEachIndexed { index, committee -> menu.add(0, index, index, committee.name) }
            setOnMenuItemClickListener { item ->
                viewModel.selectedCommitteeId = committees[item.itemId].id
                render()
                true
            }
        }.show()
    }

    private fun monthLabel(committee: Committee, monthIndex: Int): String {
        val calendar = Calendar.getInstance()
        runCatching { SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).parse(committee.startDate) }
            .getOrNull()?.let { calendar.time = it }
        calendar.add(Calendar.MONTH, monthIndex)
        return SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
