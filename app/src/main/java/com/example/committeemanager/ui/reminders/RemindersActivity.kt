package com.example.committeemanager.ui.reminders

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.databinding.ActivityRemindersBinding
import com.example.committeemanager.ui.qura.QuraLogic
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import java.util.Locale

class RemindersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRemindersBinding
    private var hour = 9
    private var minute = 0

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(this, R.string.reminders_need_permission, Toast.LENGTH_LONG).show()
        saveAndClose()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false)
        binding = ActivityRemindersBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.btnSave.padForNavigationBarMargin()

        val settings = ReminderSettings.load(this)
        binding.switchTwoDays.isChecked = settings.twoDaysBefore
        binding.switchOneDay.isChecked = settings.oneDayBefore
        binding.switchQuraDay.isChecked = settings.quraDay
        hour = settings.hour
        minute = settings.minute
        renderTime()

        // Preview uses the committee whose payment is due soonest.
        CommitteeRepository(this).getCommittees().minByOrNull { QuraLogic.daysUntilDue(it).let { d -> if (d < 0) Int.MAX_VALUE else d } }
            ?.let { committee ->
                binding.tvPreviewBody.text = getString(
                    R.string.reminder_preview_body,
                    committee.name,
                    QuraLogic.formatRs(QuraLogic.monthlyAmount(committee)),
                    QuraLogic.format(QuraLogic.dueDate(committee, QuraLogic.currentMonthIndex(committee)), "d MMM"),
                )
            }

        binding.btnBack.setOnClickListener { finish() }
        listOf(binding.tvHourBox, binding.tvMinuteBox, binding.tvAmPmBox).forEach { box ->
            box.setOnClickListener { pickTime() }
        }
        binding.btnSave.setOnClickListener { onSave() }
    }

    private fun pickTime() {
        TimePickerDialog(this, { _, h, m ->
            hour = h
            minute = m
            renderTime()
        }, hour, minute, false).show()
    }

    /** Big number with the next value faded underneath, like a wheel. */
    private fun renderTime() {
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val nextHour = if (hour12 == 12) 1 else hour12 + 1
        val am = hour < 12
        binding.tvHour.text = String.format(Locale.US, "%02d", hour12)
        binding.tvHourNext.text = String.format(Locale.US, "%02d", nextHour)
        binding.tvMinute.text = String.format(Locale.US, "%02d", minute)
        binding.tvMinuteNext.text = String.format(Locale.US, "%02d", (minute + 1) % 60)
        binding.tvAmPm.text = if (am) "AM" else "PM"
        binding.tvAmPmNext.text = if (am) "PM" else "AM"
    }

    private fun onSave() {
        val anyOn = binding.switchTwoDays.isChecked || binding.switchOneDay.isChecked || binding.switchQuraDay.isChecked
        if (anyOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            saveAndClose()
        }
    }

    private fun saveAndClose() {
        ReminderSettings.save(
            this,
            ReminderSettings(
                twoDaysBefore = binding.switchTwoDays.isChecked,
                oneDayBefore = binding.switchOneDay.isChecked,
                quraDay = binding.switchQuraDay.isChecked,
                hour = hour,
                minute = minute,
            ),
        )
        ReminderScheduler.ensureChannel(this)
        ReminderScheduler.scheduleNext(this)
        Toast.makeText(this, R.string.reminders_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    /** Lifts the save button above the navigation bar. */
    private fun android.view.View.padForNavigationBarMargin() {
        val base = (layoutParams as android.view.ViewGroup.MarginLayoutParams).bottomMargin
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val bottom = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom
            (view.layoutParams as android.view.ViewGroup.MarginLayoutParams).bottomMargin = base + bottom
            view.requestLayout()
            insets
        }
    }
}
