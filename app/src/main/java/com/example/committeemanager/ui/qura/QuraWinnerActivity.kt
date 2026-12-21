package com.example.committeemanager.ui.qura

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.databinding.ActivityQuraWinnerBinding
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The revealed winner. Before confirming, Back returns to the bowl and nothing is saved.
 * Also used (confirmed = true) to replay a past result.
 */
class QuraWinnerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuraWinnerBinding
    private lateinit var committee: Committee
    private lateinit var data: WinnerCardData
    private var confirmed = false
    private var pendingSave: (() -> Unit)? = null

    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingSave?.invoke() else toast(R.string.storage_permission_needed)
        pendingSave = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false, darkNavIcons = false)
        binding = ActivityQuraWinnerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.content.padForNavigationBar()

        val id = intent.getStringExtra(EXTRA_COMMITTEE_ID)
        committee = CommitteeRepository(this).getCommittees().firstOrNull { it.id == id } ?: return finish()
        val winner = intent.getStringExtra(EXTRA_WINNER) ?: return finish()
        val month = intent.getIntExtra(EXTRA_MONTH, QuraLogic.currentMonthIndex(committee))
        confirmed = intent.getBooleanExtra(EXTRA_CONFIRMED, false)
        data = WinnerCardData.from(committee, winner, month)

        binding.tvSubtitle.text = getString(
            R.string.qura_draw_subtitle, committee.name, month + 1,
            QuraLogic.format(QuraLogic.dueDate(committee, month), "MMM"),
        )
        WinnerCard.bind(binding.card, data, shareStyle = false)
        binding.tvNote.text = if (confirmed) {
            getString(R.string.winner_confirmed_note, winner, data.monthYear)
        } else {
            getString(R.string.winner_confirm_note, winner)
        }
        // Already confirmed (a replay): nothing left to confirm, so the button is hidden.
        binding.btnConfirm.visibility = if (confirmed) android.view.View.GONE else android.view.View.VISIBLE

        binding.btnBack.setOnClickListener { finish() }
        binding.btnConfirm.setOnClickListener { confirmWinner() }
        binding.btnShareWhatsapp.setOnClickListener { shareToWhatsApp() }
        binding.btnSaveVideo.setOnClickListener { withStorage(::saveVideo) }

        playReveal()
    }

    private fun playReveal() {
        val card = binding.card.root
        card.scaleX = 0.2f
        card.scaleY = 0.2f
        card.alpha = 0f
        card.rotation = -25f
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).rotation(-3f)
            .setStartDelay(150).setDuration(700).setInterpolator(OvershootInterpolator(1.6f)).start()
        binding.ivConfetti.alpha = 0f
        binding.ivConfetti.translationY = -200f
        binding.ivConfetti.animate().alpha(1f).translationY(0f).setStartDelay(350).setDuration(1100).start()
    }

    private fun confirmWinner() {
        val repository = CommitteeRepository(this)
        val latest = repository.getCommittees().firstOrNull { it.id == committee.id } ?: committee
        if (!latest.winnersByMonth.containsKey(data.monthIndex)) {
            repository.saveCommittee(latest.copy(winnersByMonth = latest.winnersByMonth + (data.monthIndex to data.winnerName)))
        }
        setResult(Activity.RESULT_OK)
        finish()
    }

    private fun shareToWhatsApp() {
        lifecycleScope.launch {
            val picture = WinnerCard.renderSharePicture(this@QuraWinnerActivity, data)
            val file = withContext(Dispatchers.IO) { MediaExport.cacheImage(this@QuraWinnerActivity, picture, "qura_winner") }
            MediaExport.share(this@QuraWinnerActivity, file, "image/png", resultMessage(this@QuraWinnerActivity, data), preferWhatsApp = true)
        }
    }

    private fun saveVideo() {
        binding.btnSaveVideo.isEnabled = false
        toast(R.string.saving)
        lifecycleScope.launch {
            val maker = WinnerVideoMaker(this@QuraWinnerActivity)
            val card = maker.renderCard(data)
            val ok = withContext(Dispatchers.Default) {
                runCatching {
                    val video = maker.make(card, data, QuraLogic.candidatesForMonth(committee, data.monthIndex))
                    MediaExport.saveVideo(this@QuraWinnerActivity, video, fileName(data))
                }.isSuccess
            }
            binding.btnSaveVideo.isEnabled = true
            toast(if (ok) R.string.video_saved else R.string.save_failed)
        }
    }

    private fun withStorage(action: () -> Unit) {
        if (MediaExport.needsStoragePermission() &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingSave = action
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private const val EXTRA_COMMITTEE_ID = "extra_committee_id"
        private const val EXTRA_WINNER = "extra_winner"
        private const val EXTRA_MONTH = "extra_month"
        private const val EXTRA_CONFIRMED = "extra_confirmed"

        fun intent(context: Context, committeeId: String, winner: String, monthIndex: Int, confirmed: Boolean) =
            Intent(context, QuraWinnerActivity::class.java)
                .putExtra(EXTRA_COMMITTEE_ID, committeeId)
                .putExtra(EXTRA_WINNER, winner)
                .putExtra(EXTRA_MONTH, monthIndex)
                .putExtra(EXTRA_CONFIRMED, confirmed)

        fun resultMessage(context: Context, data: WinnerCardData) = context.getString(
            R.string.result_message, data.committeeName, data.monthYear, data.winnerName, QuraLogic.formatRs(data.amount),
        )

        fun fileName(data: WinnerCardData) =
            "qura_${data.committeeName}_month${data.monthIndex + 1}_${System.currentTimeMillis()}"
                .replace(Regex("[^A-Za-z0-9_]"), "_")
    }
}
