package com.example.committeemanager.ui.reports

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.committeemanager.R
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.databinding.FragmentReportsBinding
import com.example.committeemanager.ui.committee.CommitteeViewModel
import com.example.committeemanager.utils.lightThemed
import com.example.committeemanager.utils.matchStatusBarHeight
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

class ReportsFragment : Fragment() {

    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CommitteeViewModel by activityViewModels()
    private var committees: List<Committee> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.statusBarSpace.matchStatusBarHeight()

        viewModel.committees.observe(viewLifecycleOwner) { list ->
            committees = list
            if (list.none { it.id == viewModel.selectedCommitteeId }) viewModel.selectedCommitteeId = list.firstOrNull()?.id
            render()
        }

        binding.btnCommitteePicker.setOnClickListener { showCommitteePicker() }
        binding.btnExportPdf.setOnClickListener { export(asPdf = true) }
        binding.btnShareImage.setOnClickListener { export(asPdf = false) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshCommittees()
    }

    private fun selectedCommittee(): Committee? = committees.firstOrNull { it.id == viewModel.selectedCommitteeId }

    private fun render() {
        val committee = selectedCommittee()
        val hasData = committee != null
        binding.btnExportPdf.isEnabled = hasData
        binding.btnShareImage.isEnabled = hasData
        binding.btnExportPdf.alpha = if (hasData) 1f else 0.5f
        binding.btnShareImage.alpha = if (hasData) 1f else 0.5f

        if (committee == null) {
            binding.tvCommitteeName.setText(R.string.no_committees_yet)
            binding.barChart.setBars(emptyList())
            binding.splitProgress.fraction = 0f
            return
        }

        bindReport(binding, committee)
    }

    private fun bindReport(target: FragmentReportsBinding, committee: Committee) {
        val report = ReportCalculator.build(committee)
        val money = NumberFormat.getIntegerInstance(Locale.US)

        target.tvCommitteeName.text = committee.name
        target.tvChartUnit.text = getString(R.string.report_unit, report.yearLabel)
        target.barChart.setBars(report.bars)
        target.tvPaidVsPendingTitle.text = getString(R.string.paid_vs_pending, report.currentMonthLabel)
        target.tvPaidPercent.text = getString(R.string.percent_value, report.currentPercent)
        target.splitProgress.fraction = report.currentPercent / 100f
        target.tvPaidAmount.text = getString(R.string.paid_amount, money.format(report.currentPaid))
        target.tvPendingAmount.text = getString(R.string.pending_amount, money.format(report.currentPending))
    }

    /**
     * A light-theme copy of the report section, laid out at the on-screen width,
     * so exported images and PDFs look the same in light and dark mode.
     */
    private fun lightReportContent(committee: Committee): View {
        val lightInflater = layoutInflater.cloneInContext(requireContext().lightThemed())
        val copy = FragmentReportsBinding.inflate(lightInflater, null, false)
        bindReport(copy, committee)
        val content = copy.layoutReportContent
        (content.parent as ViewGroup).removeView(content)
        val width = binding.layoutReportContent.width
        content.layoutParams = ViewGroup.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        content.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        content.layout(0, 0, content.measuredWidth, content.measuredHeight)
        return content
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

    private fun export(asPdf: Boolean) {
        val committee = selectedCommittee() ?: return
        val title = getString(R.string.report_file_title, committee.name)
        val subtitle = getString(
            R.string.report_generated,
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date()),
        )
        val exporter = ReportExporter(requireContext())
        runCatching {
            val content = lightReportContent(committee)
            if (asPdf) {
                exporter.shareAsPdf(content, title, subtitle, getString(R.string.export_pdf))
            } else {
                exporter.shareAsImage(content, title, subtitle, getString(R.string.share_image))
            }
        }.onFailure {
            Toast.makeText(requireContext(), R.string.export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
