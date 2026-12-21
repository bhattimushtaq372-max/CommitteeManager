package com.example.committeemanager.ui.backup

import com.example.committeemanager.utils.isLightBrand

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.Formatter
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.committeemanager.ui.widget.AppDialog
import com.example.committeemanager.ui.widget.NoInternetScreen
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.R
import com.example.committeemanager.data.BackupInfo
import com.example.committeemanager.data.BackupManager
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.databinding.ActivityBackupBinding
import com.example.committeemanager.ui.premium.PremiumActivity
import com.example.committeemanager.utils.isDarkTheme
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding
    private lateinit var backupManager: BackupManager
    private lateinit var adapter: BackupAdapter

    private val pickBackupFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore { restoreFromUri(uri) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLightBrand
            isAppearanceLightNavigationBars = !isDarkTheme
        }
        binding.statusBarSpace.matchStatusBarHeight()
        binding.scrollBackup.padForNavigationBar()

        backupManager = BackupManager(this)
        adapter = BackupAdapter(
            onRestore = { backup -> confirmRestore { restoreBackup(backup) } },
            onShare = ::shareBackup,
        )
        binding.rvBackups.layoutManager = LinearLayoutManager(this)
        binding.rvBackups.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnBackupNow.setOnClickListener { createBackup() }
        binding.btnRestoreFromFile.setOnClickListener {
            pickBackupFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        }

        // Auto backup is a Premium feature: the switch leads to the upgrade screen.
        binding.switchAutoBackup.isChecked = false
        binding.switchAutoBackup.setOnCheckedChangeListener { toggle, checked ->
            if (checked) {
                toggle.isChecked = false
                startActivity(Intent(this, PremiumActivity::class.java).putExtra(PremiumActivity.EXTRA_FROM_SETTINGS, true))
            }
        }

        refresh()
        if (savedInstanceState == null) NoInternetScreen(this).showIfOffline()
    }

    private fun refresh() {
        lifecycleScope.launch {
            val backups = withContext(Dispatchers.IO) { backupManager.listBackups() }
            val committeeCount = withContext(Dispatchers.IO) { CommitteeRepository(this@BackupActivity).getCommittees().size }
            val latest = backups.firstOrNull()

            binding.tvBackupStatus.setText(if (latest != null) R.string.backup_safe else R.string.backup_none)
            binding.tvLastBackup.text = latest?.let { formatBackupTime(this@BackupActivity, it.createdAt) }
                ?: getString(R.string.backup_never)
            binding.tvSavedSummary.text = if (latest != null) {
                getString(
                    R.string.saved_summary,
                    latest.committeeCount,
                    Formatter.formatShortFileSize(this@BackupActivity, latest.sizeBytes),
                )
            } else {
                getString(R.string.committees_count, committeeCount)
            }

            adapter.submit(backups)
            binding.tvNoBackups.visibility = if (backups.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun createBackup() {
        binding.btnBackupNow.isEnabled = false
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { backupManager.createBackup() } }
            binding.btnBackupNow.isEnabled = true
            toast(if (result.isSuccess) R.string.backup_done else R.string.export_failed)
            refresh()
        }
    }

    private fun confirmRestore(onConfirm: () -> Unit) {
        AppDialog(this)
            .style(AppDialog.Style.WARNING)
            .title(getString(R.string.restore_confirm_title))
            .message(getString(R.string.restore_confirm_message))
            .positive(getString(R.string.restore)) { onConfirm() }
            .show()
    }

    private fun restoreBackup(backup: BackupInfo) = runRestore { backupManager.restore(backup) }

    private fun restoreFromUri(uri: Uri) = runRestore {
        val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalArgumentException("File could not be opened")
        backupManager.restoreFromJson(json)
    }

    private fun runRestore(block: () -> Int) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching(block) }
            toast(if (result.isSuccess) R.string.restore_done else R.string.restore_failed)
            refresh()
        }
    }

    private fun shareBackup(backup: BackupInfo) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", backup.file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_backup)))
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
