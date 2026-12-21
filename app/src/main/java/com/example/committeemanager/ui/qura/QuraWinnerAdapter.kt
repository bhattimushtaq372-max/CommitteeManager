package com.example.committeemanager.ui.qura

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.databinding.ItemQuraWinnerBinding

/** One confirmed Qura result. [monthIndex] is 0-based. */
data class QuraResult(val monthIndex: Int, val winnerName: String, val drawnLabel: String)

class QuraWinnerAdapter(
    private val onReplay: (QuraResult) -> Unit,
    private val onDownload: (QuraResult) -> Unit,
) : RecyclerView.Adapter<QuraWinnerAdapter.Holder>() {

    private var items: List<QuraResult> = emptyList()

    fun submit(newItems: List<QuraResult>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemQuraWinnerBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    override fun getItemCount() = items.size

    inner class Holder(private val binding: ItemQuraWinnerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(result: QuraResult) {
            val context = binding.root.context
            binding.tvCode.text = QuraLogic.nameCode(result.winnerName)
            binding.tvWinnerName.text = result.winnerName
            binding.tvDrawnIn.text = context.getString(R.string.drawn_in, result.drawnLabel)
            binding.tvMonthNumber.text = context.getString(R.string.month_number, result.monthIndex + 1)
            binding.btnReplay.setOnClickListener { onReplay(result) }
            binding.btnDownload.setOnClickListener { onDownload(result) }
        }
    }
}
