package com.example.committeemanager.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.MainActivity
import com.example.committeemanager.databinding.FragmentHomeBinding
import com.example.committeemanager.ui.committee.CommitteeDetailsActivity
import com.example.committeemanager.ui.committee.CommitteeViewModel
import com.example.committeemanager.ui.committee.NewCommitteeActivity
import com.example.committeemanager.utils.matchStatusBarHeight

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CommitteeViewModel by activityViewModels()
    private lateinit var adapter: CommitteeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.statusBarSpace.matchStatusBarHeight()

        setupRecyclerView()
        observeViewModel()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        adapter = CommitteeAdapter(emptyList()) { committee ->
            val intent = Intent(requireContext(), CommitteeDetailsActivity::class.java).apply {
                putExtra(CommitteeDetailsActivity.EXTRA_COMMITTEE_ID, committee.id)
            }
            startActivity(intent)
        }
        binding.rvActiveCommittees.layoutManager = LinearLayoutManager(requireContext())
        binding.rvActiveCommittees.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.committees.observe(viewLifecycleOwner) { committees ->
            adapter.updateData(committees)
            binding.tvActiveCommitteesCount.text = committees.size.toString()
            renderSummary(committees)
        }
    }

    private fun renderSummary(committees: List<com.example.committeemanager.data.model.Committee>) {
        val collected = committees.sumOf { com.example.committeemanager.ui.qura.QuraLogic.collectedAmount(it) }
        binding.tvCollectedAmount.text = com.example.committeemanager.ui.qura.QuraLogic.formatRs(collected)
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        val next = committees
            .map { com.example.committeemanager.ui.qura.QuraLogic.dueDate(it, com.example.committeemanager.ui.qura.QuraLogic.currentMonthIndex(it)) }
            .filter { !it.before(today) }
            .minByOrNull { it.timeInMillis }
        binding.tvNextPaymentDate.text = next?.let { com.example.committeemanager.ui.qura.QuraLogic.format(it, "d MMM") } ?: "—"
    }

    private fun setupClickListeners() {
        binding.fabAddCommittee.setOnClickListener {
            val intent = Intent(requireContext(), NewCommitteeActivity::class.java)
            startActivity(intent)
        }

        binding.btnSeeAll.setOnClickListener {
            (activity as? MainActivity)?.showCommittees()
        }

        binding.btnNotification.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), com.example.committeemanager.ui.reminders.RemindersActivity::class.java))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) viewModel.refreshCommittees()
    }
}
