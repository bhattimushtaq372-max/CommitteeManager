package com.example.committeemanager.ui.qura

import com.example.committeemanager.utils.themeColor

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import com.example.committeemanager.ui.widget.AppDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.databinding.ActivityQuraDrawBinding
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar

/** The bowl screen: shows who is still in the draw, shakes the slips and picks a winner. */
class QuraDrawActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuraDrawBinding
    private lateinit var committee: Committee
    private val chips = mutableMapOf<String, TextView>()
    private val handler = Handler(Looper.getMainLooper())
    private var drawing = false
    private var shake: AnimatorSet? = null

    private val winnerScreen = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        // Confirmed: the result screen has opened, so the bowl is done. Back: allow drawing again.
        if (result.resultCode == Activity.RESULT_OK) finish() else resetDraw()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false, darkNavIcons = false)
        binding = ActivityQuraDrawBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.content.padForNavigationBar()

        committee = loadCommittee() ?: return finish()
        val month = QuraLogic.currentMonthIndex(committee)
        binding.tvSubtitle.text = getString(
            R.string.qura_draw_subtitle,
            committee.name,
            month + 1,
            QuraLogic.format(QuraLogic.dueDate(committee, month), "MMM"),
        )
        binding.btnBack.setOnClickListener { finish() }
        binding.btnStart.setOnClickListener { confirmStart() }
        buildChips()
        idleFloat()
    }

    private fun loadCommittee(): Committee? {
        val id = intent.getStringExtra(EXTRA_COMMITTEE_ID)
        return CommitteeRepository(this).getCommittees().firstOrNull { it.id == id }
    }

    private fun buildChips() {
        val wonNames = committee.winnersByMonth.values.toSet()
        val remaining = QuraLogic.remainingCandidates(committee)
        binding.tvDrawCounts.text = getString(R.string.draw_left_won, remaining.size, wonNames.size)
        binding.chipsDraw.removeAllViews()
        chips.clear()
        // Members still in the draw first, then those who already won.
        val ordered = remaining + committee.members.filter { it.name in wonNames }
        ordered.forEach { member ->
            val inDraw = member.name !in wonNames
            val chip = TextView(this).apply {
                text = member.name
                setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(com.intuit.ssp.R.dimen._12ssp))
                setPadding(dp(18), dp(8), dp(18), dp(8))
                setBackgroundResource(if (inDraw) R.drawable.bg_chip_white else R.drawable.bg_chip_dim)
                setTextColor(if (inDraw) themeColor(R.attr.appInk) else themeColor(R.attr.brand200))
                if (inDraw) setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            binding.chipsDraw.addView(chip, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            if (inDraw) chips[member.name] = chip
        }
        val canDraw = remaining.isNotEmpty() && !committee.winnersByMonth.containsKey(QuraLogic.currentMonthIndex(committee))
        binding.btnStart.isEnabled = canDraw
        binding.btnStart.alpha = if (canDraw) 1f else 0.6f
    }

    /** Slips bob gently while waiting. */
    private fun idleFloat() {
        ObjectAnimator.ofFloat(binding.ivSlips, "translationY", 0f, -dp(4).toFloat(), 0f).apply {
            duration = 2200
            repeatCount = ObjectAnimator.INFINITE
            start()
        }
    }

    private fun confirmStart() {
        if (drawing) return
        if (QuraLogic.remainingCandidates(committee).isEmpty()) return startDraw()
        val month = QuraLogic.currentMonthIndex(committee)
        AppDialog(this)
            .style(AppDialog.Style.QUESTION)
            .title(getString(R.string.start_qura_title, QuraLogic.format(QuraLogic.dueDate(committee, month), "MMM")))
            .message(getString(R.string.start_qura_message))
            .positive(getString(R.string.start_draw), R.drawable.ic_qura) { startDraw() }
            .show()
    }

    private fun startDraw() {
        if (drawing) return
        val candidates = QuraLogic.remainingCandidates(committee)
        if (candidates.isEmpty()) {
            AppDialog(this).style(AppDialog.Style.SUCCESS).title(getString(R.string.qura_winner_title))
                .message(getString(R.string.all_members_drawn)).negative(null).positive(getString(R.string.ok)).show()
            return
        }
        drawing = true
        binding.btnStart.isEnabled = false
        binding.tvStart.setText(R.string.drawing)
        val winner = candidates.random().name

        // Shake the bowl and the slips.
        val slips = ObjectAnimator.ofFloat(binding.ivSlips, "rotation", 0f, -7f, 7f, -6f, 6f, -4f, 4f, 0f).apply {
            duration = 450
            repeatCount = 4
            interpolator = LinearInterpolator()
        }
        val bowl = ObjectAnimator.ofFloat(binding.ivBowl, "rotation", 0f, -3f, 3f, -2f, 2f, 0f).apply {
            duration = 450
            repeatCount = 4
        }
        shake = AnimatorSet().apply {
            playTogether(slips, bowl)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (drawing) liftSlip(winner)
                }
            })
            start()
        }
        cycleHighlight(candidates.map { it.name }, winner, step = 0, delay = 70L)
    }

    /** Highlights names one after another, slowing down, and stops on the winner. */
    private fun cycleHighlight(names: List<String>, winner: String, step: Int, delay: Long) {
        if (!drawing) return
        val finalStep = step >= 18
        val name = if (finalStep) winner else names[step % names.size]
        chips.forEach { (n, chip) -> highlight(chip, n == name) }
        if (!finalStep) handler.postDelayed({ cycleHighlight(names, winner, step + 1, (delay * 1.12).toLong()) }, delay)
    }

    private fun highlight(chip: TextView, on: Boolean) {
        chip.setBackgroundResource(if (on) R.drawable.bg_chip_highlight else R.drawable.bg_chip_white)
        chip.animate().scaleX(if (on) 1.08f else 1f).scaleY(if (on) 1.08f else 1f).setDuration(80).start()
    }

    /** One slip flies up out of the bowl, then the winner screen opens. */
    private fun liftSlip(winner: String) {
        val slip = binding.ivFlyingSlip
        slip.alpha = 1f
        slip.scaleX = 0.6f
        slip.scaleY = 0.6f
        slip.translationY = dp(10).toFloat()
        slip.visibility = android.view.View.VISIBLE
        slip.animate()
            .translationY(-dp(70).toFloat())
            .scaleX(2.4f).scaleY(2.4f)
            .rotation(360f)
            .setDuration(650)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                if (!drawing) return@withEndAction
                winnerScreen.launch(QuraWinnerActivity.intent(this, committee.id, winner, QuraLogic.currentMonthIndex(committee), confirmed = false))
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
            .start()
    }

    private fun resetDraw() {
        drawing = false
        handler.removeCallbacksAndMessages(null)
        binding.ivFlyingSlip.visibility = android.view.View.INVISIBLE
        binding.ivFlyingSlip.rotation = 0f
        binding.tvStart.setText(R.string.start_qura)
        committee = loadCommittee() ?: return finish()
        buildChips()
    }

    override fun onDestroy() {
        drawing = false
        handler.removeCallbacksAndMessages(null)
        shake?.cancel()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_COMMITTEE_ID = "extra_committee_id"

        fun intent(context: Context, committeeId: String) =
            Intent(context, QuraDrawActivity::class.java).putExtra(EXTRA_COMMITTEE_ID, committeeId)
    }
}
