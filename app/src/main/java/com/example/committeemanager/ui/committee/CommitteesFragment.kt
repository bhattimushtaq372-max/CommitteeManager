package com.example.committeemanager.ui.committee

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.databinding.FragmentCommitteesBinding
import com.example.committeemanager.ui.home.CommitteeAdapter
import com.example.committeemanager.utils.matchStatusBarHeight

class CommitteesFragment : Fragment() {

    private val viewModel: CommitteeViewModel by activityViewModels()
    private var _binding: FragmentCommitteesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: CommitteeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCommitteesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.statusBarSpace.matchStatusBarHeight()

        adapter = CommitteeAdapter(emptyList()) { committee ->
            startActivity(Intent(requireContext(), CommitteeDetailsActivity::class.java).apply {
                putExtra(CommitteeDetailsActivity.EXTRA_COMMITTEE_ID, committee.id)
            })
        }
        binding.rvCommittees.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCommittees.adapter = adapter
        viewModel.committees.observe(viewLifecycleOwner) { committees ->
            adapter.updateData(committees)
            val hasCommittees = committees.isNotEmpty()
            binding.layoutEmptyState.visibility = if (hasCommittees) View.GONE else View.VISIBLE
            binding.rvCommittees.visibility = if (hasCommittees) View.VISIBLE else View.GONE
            binding.btnCreateCommittee.visibility = if (hasCommittees) View.VISIBLE else View.GONE
            binding.tvListTitle.visibility = if (hasCommittees) View.VISIBLE else View.GONE
        }

        val openCreateCommittee = {
            val intent = Intent(requireContext(), NewCommitteeActivity::class.java)
            startActivity(intent)
        }
        binding.btnCreateFirstCommittee.setOnClickListener { openCreateCommittee() }
        binding.btnCreateCommittee.setOnClickListener { openCreateCommittee() }

        binding.btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshCommittees()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
