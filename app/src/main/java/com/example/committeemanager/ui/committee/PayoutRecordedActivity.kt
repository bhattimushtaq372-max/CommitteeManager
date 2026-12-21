package com.example.committeemanager.ui.committee

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.databinding.ActivityPayoutRecordedBinding
import com.example.committeemanager.ui.qura.MediaExport
import com.example.committeemanager.ui.qura.QuraLogic
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.padForNavigationBar
import java.text.DateFormat
import java.util.Date

class PayoutRecordedActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPayoutRecordedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false, darkNavIcons = false)
        binding = ActivityPayoutRecordedBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.content.padForNavigationBar()

        val committeeId = intent.getStringExtra(EXTRA_COMMITTEE_ID) ?: return finish()
        val month = intent.getIntExtra(EXTRA_MONTH, 0)
        val winner = intent.getStringExtra(EXTRA_WINNER) ?: return finish()
        val amount = QuraLogic.formatRs(intent.getLongExtra(EXTRA_AMOUNT, 0))
        val committee = CommitteeRepository(this).getCommittees().firstOrNull { it.id == committeeId }

        binding.tvAmountPaid.text = getString(R.string.amount_paid_to, amount, winner)
        binding.tvMessage.text = getString(R.string.payout_recorded_message, winner)

        binding.btnShareReceipt.setOnClickListener {
            val receipt = getString(
                R.string.payout_receipt,
                committee?.name.orEmpty(),
                month + 1,
                committee?.let { QuraLogic.format(QuraLogic.dueDate(it, month), "MMM yyyy") }.orEmpty(),
                winner,
                amount,
                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(committee?.payoutDates?.get(month) ?: System.currentTimeMillis())),
            )
            MediaExport.share(this, null, "text/plain", receipt, preferWhatsApp = true)
        }
        binding.btnBackToQura.setOnClickListener { backToQura(committeeId) }
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = backToQura(committeeId)
        })

        binding.ivSuccess.scaleX = 0.3f
        binding.ivSuccess.scaleY = 0.3f
        binding.ivSuccess.animate().scaleX(1f).scaleY(1f).setDuration(600).setInterpolator(OvershootInterpolator(2f)).start()
    }

    private fun backToQura(committeeId: String) {
        startActivity(
            Intent(this, CommitteeDetailsActivity::class.java)
                .putExtra(CommitteeDetailsActivity.EXTRA_COMMITTEE_ID, committeeId)
                .putExtra(CommitteeDetailsActivity.EXTRA_START_SUB_TAB, CommitteeDetailsActivity.SUB_TAB_QURA)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }

    companion object {
        private const val EXTRA_COMMITTEE_ID = "extra_committee_id"
        private const val EXTRA_MONTH = "extra_month"
        private const val EXTRA_WINNER = "extra_winner"
        private const val EXTRA_AMOUNT = "extra_amount"

        fun intent(context: Context, committeeId: String, month: Int, winner: String, amount: Long) =
            Intent(context, PayoutRecordedActivity::class.java)
                .putExtra(EXTRA_COMMITTEE_ID, committeeId)
                .putExtra(EXTRA_MONTH, month)
                .putExtra(EXTRA_WINNER, winner)
                .putExtra(EXTRA_AMOUNT, amount)
    }
}
