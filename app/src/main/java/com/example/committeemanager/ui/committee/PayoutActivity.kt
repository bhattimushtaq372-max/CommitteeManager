package com.example.committeemanager.ui.committee

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.databinding.ActivityPayoutBinding
import com.example.committeemanager.ui.qura.QuraLogic
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar

/** Settles this month's pot with the Qura winner. */
class PayoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPayoutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false)
        binding = ActivityPayoutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.layoutActions.padForNavigationBar()

        val repository = CommitteeRepository(this)
        val id = intent.getStringExtra(EXTRA_COMMITTEE_ID)
        val committee = repository.getCommittees().firstOrNull { it.id == id } ?: return finish()
        val month = QuraLogic.currentMonthIndex(committee)
        val winner = committee.winnersByMonth[month] ?: return finish()

        val pot = QuraLogic.potAmount(committee)
        val collected = QuraLogic.collectedAmount(committee)
        val potText = QuraLogic.formatRs(pot)
        binding.tvWinnerInitial.text = winner.take(1).uppercase()
        binding.tvWinnerName.text = winner
        binding.tvWinnerMonth.text = getString(R.string.winner_month_line, month + 1, QuraLogic.format(QuraLogic.dueDate(committee, month), "MMM"))
        binding.tvReceives.text = potText
        binding.tvCollected.text = QuraLogic.formatRs(collected)
        binding.tvPending.text = QuraLogic.formatRs((pot - collected).coerceAtLeast(0))
        binding.tvKeyInfo.text = getString(R.string.key_information_text, winner, potText)
        binding.tvPayNow.text = getString(R.string.pay_now, potText)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPayNow.setOnClickListener {
            val latest = repository.getCommittees().firstOrNull { it.id == committee.id } ?: committee
            if (month !in latest.paidOutMonths) {
                repository.saveCommittee(
                    latest.copy(
                        paidOutMonths = latest.paidOutMonths + month,
                        payoutDates = latest.payoutDates + (month to System.currentTimeMillis()),
                    ),
                )
            }
            startActivity(PayoutRecordedActivity.intent(this, committee.id, month, winner, pot))
            finish()
        }
        binding.btnAddPending.setOnClickListener {
            // Nothing is paid yet: the payout stays open in Hisaab until "Pay now".
            Toast.makeText(this, getString(R.string.payout_kept_pending, winner), Toast.LENGTH_LONG).show()
            finish()
        }
    }

    companion object {
        private const val EXTRA_COMMITTEE_ID = "extra_committee_id"

        fun intent(context: Context, committeeId: String) =
            Intent(context, PayoutActivity::class.java).putExtra(EXTRA_COMMITTEE_ID, committeeId)
    }
}
