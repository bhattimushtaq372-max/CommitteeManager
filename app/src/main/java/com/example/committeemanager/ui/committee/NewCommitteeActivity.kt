package com.example.committeemanager.ui.committee

import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.R
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.databinding.ActivityNewCommitteeBinding
import com.example.committeemanager.utils.isDarkTheme
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar

class NewCommitteeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewCommitteeBinding
    private val memberList = mutableListOf<CommitteeMember>()
    private lateinit var memberAdapter: MemberAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivityNewCommitteeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }
        binding.statusBarSpace.matchStatusBarHeight()
        binding.scrollForm.padForNavigationBar()

        setupDefaultValues()
        setupSpinner()
        setupMembersList()
        setupListeners()
    }

    private fun setupDefaultValues() {
        // Only the dates are filled in (today); everything else is typed by the user.
        setStartDate(startDate)
    }

    /** Stored in "d MMM yyyy" (English) because the rest of the app reads the start date in that format. */
    private val dateFormat = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ENGLISH)
    private var startDate: java.util.Calendar = java.util.Calendar.getInstance()
    private var dueDayPicked = false

    private fun setStartDate(calendar: java.util.Calendar) {
        startDate = calendar
        binding.etStartDate.setText(dateFormat.format(calendar.time))
        // Until a payment day is picked separately, payments fall on the start date's day.
        if (!dueDayPicked) setDueDay(calendar.get(java.util.Calendar.DAY_OF_MONTH))
    }

    private fun setDueDay(day: Int) {
        val dayText = if (resources.configuration.locales[0].language == "en") ordinal(day) else day.toString()
        binding.etEndOfMonth.setText(getString(R.string.due_day_each_month, dayText))
    }

    private fun ordinal(day: Int): String = day.toString() + when {
        day % 100 in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }

    private fun pickDate(initial: java.util.Calendar, onPicked: (java.util.Calendar) -> Unit) {
        // Close the keyboard so the calendar is not shown over it.
        currentFocus?.let { focused ->
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)?.hideSoftInputFromWindow(focused.windowToken, 0)
            focused.clearFocus()
        }
        android.app.DatePickerDialog(
            this,
            { _, year, month, day -> onPicked(java.util.Calendar.getInstance().apply { set(year, month, day) }) },
            initial.get(java.util.Calendar.YEAR),
            initial.get(java.util.Calendar.MONTH),
            initial.get(java.util.Calendar.DAY_OF_MONTH),
        ).show()
    }

    private fun setupSpinner() {
        val types = resources.getStringArray(R.array.committee_types)
        val spinnerAdapter = ArrayAdapter(this, R.layout.item_spinner_text, types)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_text)
        binding.spinnerCommitteeType.adapter = spinnerAdapter
    }

    private fun setupMembersList() {

        memberAdapter = MemberAdapter(memberList) { memberToRemove ->
            val index = memberList.indexOf(memberToRemove)
            if (index != -1) {
                memberList.removeAt(index)
                memberAdapter.updateMembers(memberList)
            }
        }

        binding.rvMembers.layoutManager = LinearLayoutManager(this)
        binding.rvMembers.adapter = memberAdapter
    }

    private fun setupListeners() {
        binding.etStartDate.setOnClickListener { pickDate(startDate, ::setStartDate) }
        binding.etEndOfMonth.setOnClickListener {
            pickDate(startDate) { picked ->
                dueDayPicked = true
                setDueDay(picked.get(java.util.Calendar.DAY_OF_MONTH))
            }
        }
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnAddMember.setOnClickListener {
            addMemberFromInput()
        }

        binding.btnAddMemberPill.setOnClickListener {
            addMemberFromInput()
        }

        binding.layoutAddMembersOrPurpose.setOnClickListener {
            addMemberFromInput()
        }

        binding.btnSaveCommittee.setOnClickListener {
            val name = binding.etCommitteeName.text.toString().trim()
            val amount = binding.etMonthlyAmount.text.toString().filter(Char::isDigit)
            val duration = binding.etDurationMonths.text.toString().trim().toIntOrNull()

            if (name.isEmpty()) {
                binding.etCommitteeName.error = getString(R.string.committee_name_required)
                binding.etCommitteeName.requestFocus()
                return@setOnClickListener
            }
            if (amount.toLongOrNull() == null || amount.toLong() <= 0L) {
                binding.etMonthlyAmount.error = getString(R.string.valid_amount_error)
                return@setOnClickListener
            }
            if (duration == null || duration !in 1..60) {
                binding.etDurationMonths.error = getString(R.string.valid_duration_error)
                return@setOnClickListener
            }
            if (memberList.isEmpty()) {
                Toast.makeText(this, getString(R.string.add_at_least_one_member), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val startDate = binding.etStartDate.text.toString().trim().ifEmpty { java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ENGLISH).format(java.util.Date()) }
            val committee = Committee(
                name = name,
                monthlyAmount = amount,
                nextPayment = "Next: $startDate",
                durationMonths = duration.toString(),
                startDate = startDate,
                endOfMonth = binding.etEndOfMonth.text.toString().trim().ifEmpty { "5th of each month" },
                type = binding.spinnerCommitteeType.selectedItem.toString(),
                members = memberList.toList()
            )
            CommitteeRepository(this).saveCommittee(committee)
            Toast.makeText(this, getString(R.string.committee_saved), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun addMemberFromInput() {
        val name = binding.etMemberName.text.toString().trim()
        val phone = binding.etMemberPhone.text.toString().trim()

        if (name.isNotEmpty()) {
            val avatarTypes = listOf(AvatarColorType.YELLOW, AvatarColorType.RED, AvatarColorType.BLUE)
            val selectedType = avatarTypes[memberList.size % avatarTypes.size]
            val newMember = CommitteeMember(
                name = name,
                phone = phone,
                avatarColorType = selectedType,
                initial = name.take(1).uppercase()
            )
            memberList.add(newMember)
            memberAdapter.updateMembers(memberList)
            binding.etMemberName.text.clear()
            binding.etMemberPhone.text.clear()
        } else {
            Toast.makeText(this, getString(R.string.member_name_hint), Toast.LENGTH_SHORT).show()
        }
    }
}
