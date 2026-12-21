package com.example.committeemanager.ui.backup

import android.text.format.DateFormat
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.BackupInfo
import com.example.committeemanager.databinding.ItemBackupBinding
import java.util.Date

class BackupAdapter(
    private val onRestore: (BackupInfo) -> Unit,
    private val onShare: (BackupInfo) -> Unit,
) : RecyclerView.Adapter<BackupAdapter.BackupViewHolder>() {

    private var items: List<BackupInfo> = emptyList()

    fun submit(newItems: List<BackupInfo>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        BackupViewHolder(ItemBackupBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: BackupViewHolder, position: Int) = holder.bind(items[position])

    override fun getItemCount() = items.size

    inner class BackupViewHolder(private val binding: ItemBackupBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(backup: BackupInfo) {
            val context = binding.root.context
            binding.tvBackupDate.text = formatBackupTime(context, backup.createdAt)
            binding.tvBackupSummary.text = context.getString(
                R.string.backup_item_summary,
                backup.committeeCount,
                backup.memberCount,
            )
            binding.btnRestore.setOnClickListener { onRestore(backup) }
            binding.btnShareBackup.setOnClickListener { onShare(backup) }
        }
    }
}

/** "Today, 9:41 AM" for today, otherwise "2 Aug, 8:19 PM". */
fun formatBackupTime(context: android.content.Context, time: Long): String {
    val clock = DateFormat.getTimeFormat(context).format(Date(time))
    return if (DateUtils.isToday(time)) {
        context.getString(R.string.today_at, clock)
    } else {
        val day = DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR)
        "$day, $clock"
    }
}
