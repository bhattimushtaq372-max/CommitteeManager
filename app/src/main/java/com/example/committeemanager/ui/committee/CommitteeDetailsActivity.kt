package com.example.committeemanager.ui.committee

import com.example.committeemanager.utils.themeColor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.R
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.data.model.HisaabItem
import com.example.committeemanager.data.model.ScheduleItem
import com.example.committeemanager.data.model.ScheduleStatusType
import com.example.committeemanager.databinding.ActivityCommitteeDetailsBinding
import com.example.committeemanager.ui.qura.MediaExport
import com.example.committeemanager.ui.qura.QuraDrawActivity
import com.example.committeemanager.ui.qura.QuraLogic
import com.example.committeemanager.ui.qura.QuraResult
import com.example.committeemanager.ui.qura.QuraWinnerActivity
import com.example.committeemanager.ui.qura.QuraWinnerAdapter
import com.example.committeemanager.ui.qura.WinnerCard
import com.example.committeemanager.ui.qura.WinnerCardData
import com.example.committeemanager.ui.widget.AppDialog
import com.example.committeemanager.utils.enableEdgeToEdge
import com.example.committeemanager.utils.matchStatusBarHeight
import com.example.committeemanager.utils.padForNavigationBar
import java.text.NumberFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CommitteeDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCommitteeDetailsBinding
    private lateinit var repository: CommitteeRepository
    private lateinit var committee: Committee
    private val memberStatusList = mutableListOf<MemberStatusAdapter.MemberStatusData>()
    private lateinit var memberStatusAdapter: MemberStatusAdapter
    private lateinit var scheduleAdapter: ScheduleTimelineAdapter
    private lateinit var hisaabAdapter: HisaabAdapter
    private lateinit var quraAdapter: QuraWinnerAdapter
    private var pendingSave: (() -> Unit)? = null
    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingSave?.invoke() else Toast.makeText(this, R.string.storage_permission_needed, Toast.LENGTH_SHORT).show()
        pendingSave = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(darkStatusIcons = false)
        binding = ActivityCommitteeDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusBarSpace.matchStatusBarHeight()
        binding.contentContainer.padForNavigationBar()

        repository = CommitteeRepository(this)
        val committees = repository.getCommittees()
        val committeeId = intent.getStringExtra(EXTRA_COMMITTEE_ID)
        val committeeName = intent.getStringExtra(EXTRA_COMMITTEE_NAME)
        committee = committees.firstOrNull { it.id == committeeId }
            ?: committees.firstOrNull { it.name == committeeName }
            ?: run {
                Toast.makeText(this, R.string.committee_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return
            }

        binding.tvCommitteeName.text = committee.name
        setupSubTabs()
        setupMembersTab()
        setupScheduleTab()
        setupHisaabTab()
        setupQuraTab()
        binding.btnBack.setOnClickListener { finish() }
        selectSubTab(intent.getIntExtra(EXTRA_START_SUB_TAB, 0))
        renderCommittee()
    }

    private fun setupSubTabs() {
        binding.subTabMembers.setOnClickListener { selectSubTab(0) }
        binding.subTabSchedule.setOnClickListener { selectSubTab(1) }
        binding.subTabHisaab.setOnClickListener { selectSubTab(2) }
        binding.subTabQura.setOnClickListener { selectSubTab(3) }
    }

    private fun selectSubTab(position: Int) {
        val activeColor = themeColor(R.attr.onBrand)
        val inactiveColor = this.themeColor(R.attr.appInk)
        val tabs = listOf(
            Triple(binding.subTabMembers, binding.iconTabMembers, binding.textTabMembers),
            Triple(binding.subTabSchedule, binding.iconTabSchedule, binding.textTabSchedule),
            Triple(binding.subTabHisaab, binding.iconTabHisaab, binding.textTabHisaab),
            Triple(binding.subTabQura, binding.iconTabQura, binding.textTabQura)
        )
        val content = listOf(
            binding.layoutTabMembers,
            binding.rvSchedule,
            binding.layoutTabHisaab,
            binding.layoutTabQura
        )
        tabs.forEachIndexed { index, (tab, icon, text) ->
            val selected = index == position
            tab.setBackgroundResource(if (selected) R.drawable.bg_subtab_selected else 0)
            icon.imageTintList = ColorStateList.valueOf(if (selected) activeColor else inactiveColor)
            text.setTextColor(if (selected) activeColor else inactiveColor)
            content[index].visibility = if (selected) View.VISIBLE else View.GONE
        }
    }

    private fun setupMembersTab() {
        memberStatusAdapter = MemberStatusAdapter(
            memberStatusList,
            onWhatsappClick = ::sendPaymentReminder,
            onRemoveClick = ::confirmRemoveMember,
            onPaymentStatusClick = ::confirmPaymentStatusChange,
            onLongPress = { startActivity(ManageMembersActivity.intent(this, committee.id, it.member.id)) },
        )
        binding.rvMembersStatus.layoutManager = LinearLayoutManager(this)
        binding.rvMembersStatus.adapter = memberStatusAdapter
        binding.btnAddMember.setOnClickListener { showAddMemberDialog() }
        binding.btnAddFirstMember.setOnClickListener { showAddMemberDialog() }
        binding.btnAddManyMembers.setOnClickListener { showAddManyDialog() }
        binding.btnManageMembers.setOnClickListener { startActivity(ManageMembersActivity.intent(this, committee.id)) }
        binding.btnAddManyMembers.paintFlags = binding.btnAddManyMembers.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
    }

    private fun setupScheduleTab() {
        scheduleAdapter = ScheduleTimelineAdapter(emptyList()) { showSetWinnerDialog(it.monthNumber - 1) }
        binding.rvSchedule.layoutManager = LinearLayoutManager(this)
        binding.rvSchedule.adapter = scheduleAdapter
    }

    private fun setupHisaabTab() {
        hisaabAdapter = HisaabAdapter(emptyList())
        binding.rvHisaab.layoutManager = LinearLayoutManager(this)
        binding.rvHisaab.adapter = hisaabAdapter
        binding.btnSendPayout.setOnClickListener { confirmPayout() }
    }

    private fun setupQuraTab() {
        quraAdapter = QuraWinnerAdapter(
            onReplay = { result ->
                startActivity(QuraWinnerActivity.intent(this, committee.id, result.winnerName, result.monthIndex, confirmed = true))
            },
            onDownload = ::saveResultPicture,
        )
        binding.rvQuraWinners.layoutManager = LinearLayoutManager(this)
        binding.rvQuraWinners.adapter = quraAdapter
        binding.btnStartQura.setOnClickListener {
            val month = currentMonthIndex()
            val winner = committee.winnersByMonth[month]
            if (winner != null) {
                startActivity(QuraWinnerActivity.intent(this, committee.id, winner, month, confirmed = true))
            } else if (QuraLogic.remainingCandidates(committee).isEmpty()) {
                AppDialog(this).style(AppDialog.Style.SUCCESS).title(getString(R.string.qura_winner_title))
                    .message(getString(R.string.all_members_drawn)).negative(null).positive(getString(R.string.ok)).show()
            } else {
                startActivity(QuraDrawActivity.intent(this, committee.id))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // A draw confirmed on the Qura screens changes the saved committee.
        if (::committee.isInitialized) {
            repository.getCommittees().firstOrNull { it.id == committee.id }?.let {
                committee = it
                renderCommittee()
            }
        }
    }

    private fun renderQuraTab() {
        val results = committee.winnersByMonth.toSortedMap(compareByDescending { it }).map { (month, name) ->
            QuraResult(month, name, QuraLogic.format(QuraLogic.dueDate(committee, month), "MMM yyyy"))
        }
        quraAdapter.submit(results)
        binding.rvQuraWinners.visibility = if (results.isEmpty()) View.GONE else View.VISIBLE
        binding.tvNoQuraWinners.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
        val winner = committee.winnersByMonth[currentMonthIndex()]
        binding.tvStartQura.text = winner?.let { getString(R.string.qura_done_for, it) } ?: getString(R.string.start_qura)
    }

    private fun saveResultPicture(result: QuraResult) {
        val save = {
            val data = WinnerCardData.from(committee, result.winnerName, result.monthIndex)
            val ok = runCatching {
                MediaExport.saveImage(this, WinnerCard.renderSharePicture(this, data), QuraWinnerActivity.fileName(data))
            }.isSuccess
            Toast.makeText(this, if (ok) R.string.image_saved else R.string.save_failed, Toast.LENGTH_SHORT).show()
        }
        if (MediaExport.needsStoragePermission() &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingSave = save
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            save()
        }
    }

    private fun renderCommittee() {
        val months = monthCount()
        val monthIndex = currentMonthIndex()
        val monthlyAmount = monthlyAmount()
        val active = QuraLogic.activeMembers(committee)
        val paidCount = active.count { committee.paymentDates.containsKey(paymentKey(monthIndex, it.id)) }
        val pendingCount = active.size - paidCount
        val collected = monthlyAmount * paidCount
        val pending = monthlyAmount * pendingCount
        val percent = if (active.isEmpty()) 0 else paidCount * 100 / active.size
        val moneyFormat = NumberFormat.getIntegerInstance(Locale.US)

        binding.tvTotalPot.text = getString(R.string.amount_rs, moneyFormat.format(monthlyAmount * active.size))
        binding.tvMembersCount.text = active.size.toString()
        binding.tvMonthsLeft.text = (months - committee.paidOutMonths.size).coerceAtLeast(0).toString()
        binding.tvPaidPercent.text = getString(R.string.percent_value, percent)
        binding.progressHisaab.progress = percent
        binding.tvPaidCount.text = getString(R.string.paid_stat_count, paidCount, active.size)
        binding.tvPendingCount.text = getString(R.string.still_pending_count, pendingCount)
        binding.tvCollectedAmount.text = getString(R.string.amount_rs, moneyFormat.format(collected))
        binding.tvPendingAmount.text = getString(R.string.amount_rs, moneyFormat.format(pending))
        binding.tvPayoutAmount.text = getString(R.string.amount_rs, moneyFormat.format(monthlyAmount * active.size))
        binding.tvCollectionWinner.text = committee.winnersByMonth[monthIndex]
            ?.let { getString(R.string.collection_open_winner, it) }
            ?: getString(R.string.collection_open_all)
        val daysLeft = QuraLogic.daysUntilDue(committee)
        binding.tvDaysLeft.text = when {
            daysLeft > 0 -> getString(R.string.days_left, daysLeft)
            daysLeft == 0 -> getString(R.string.due_today)
            else -> getString(R.string.overdue)
        }

        memberStatusList.clear()
        memberStatusList.addAll(committee.members.map { member ->
            MemberStatusAdapter.MemberStatusData(
                member = member,
                isPaid = committee.paymentDates.containsKey(paymentKey(monthIndex, member.id))
            )
        })
        memberStatusAdapter.updateMembers(memberStatusList.toList())
        val noMembers = committee.members.isEmpty()
        binding.btnManageMembers.visibility = if (noMembers) View.GONE else View.VISIBLE
        binding.layoutEmptyMembers.visibility = if (noMembers) View.VISIBLE else View.GONE
        binding.cardCollectionBanner.visibility = if (noMembers) View.GONE else View.VISIBLE
        binding.rvMembersStatus.visibility = if (noMembers) View.GONE else View.VISIBLE
        binding.btnAddMember.visibility = if (noMembers) View.GONE else View.VISIBLE

        scheduleAdapter.updateSchedule((0 until months).map { index ->
            val winner = committee.winnersByMonth[index]
            ScheduleItem(
                monthNumber = index + 1,
                monthName = monthName(index),
                winnerName = winner,
                statusType = when {
                    index < monthIndex -> ScheduleStatusType.COMPLETED
                    index == monthIndex -> ScheduleStatusType.CURRENT
                    else -> ScheduleStatusType.UPCOMING
                }
            )
        })

        hisaabAdapter.updateData(active.map { member ->
            val paymentDate = committee.paymentDates[paymentKey(monthIndex, member.id)]
            HisaabItem(
                memberName = member.name,
                paymentDate = paymentDate?.let { getString(R.string.paid_on_date, formatDate(it)) }
                    ?: getString(R.string.pending_payment),
                amountText = if (paymentDate == null) {
                    getString(R.string.owes_amount, moneyFormat.format(monthlyAmount))
                } else {
                    getString(R.string.amount_rs, moneyFormat.format(monthlyAmount))
                },
                isOwed = paymentDate == null
            )
        })
        renderQuraTab()
        updatePayoutButton(monthIndex)
    }

    private fun confirmPaymentStatusChange(data: MemberStatusAdapter.MemberStatusData) {
        val key = paymentKey(currentMonthIndex(), data.member.id)
        val dialog = AppDialog(this)
        if (data.isPaid) {
            dialog.style(AppDialog.Style.WARNING)
                .title(getString(R.string.mark_pending_title, data.member.name))
                .message(getString(R.string.mark_pending_message))
                .positive(getString(R.string.mark_pending_action)) { updatePayment(key, paid = false) }
        } else {
            dialog.style(AppDialog.Style.SUCCESS)
                .title(getString(R.string.mark_paid_title, data.member.name))
                .message(getString(R.string.mark_paid_message, QuraLogic.formatRs(monthlyAmount())))
                .positive(getString(R.string.mark_paid_action)) { updatePayment(key, paid = true) }
        }
        dialog.show()
    }

    private fun updatePayment(key: String, paid: Boolean) {
        val payments = committee.paymentDates.toMutableMap()
        if (paid) payments[key] = System.currentTimeMillis() else payments.remove(key)
        saveCommittee(committee.copy(paymentDates = payments))
    }

    private fun confirmRemoveMember(data: MemberStatusAdapter.MemberStatusData) {
        AppDialog(this)
            .style(AppDialog.Style.DANGER)
            .title(getString(R.string.remove_member_title, data.member.name))
            .message(getString(R.string.remove_member_message, data.member.name, committee.name))
            .positive(getString(R.string.remove), R.drawable.ic_trash_white) {
                val remaining = committee.members.filterNot { it.id == data.member.id }
                val ids = remaining.map { it.id }.toSet()
                val payments = committee.paymentDates.filterKeys { it.substringAfter(':', "") in ids }
                saveCommittee(committee.copy(members = remaining, paymentDates = payments))
            }
            .show()
    }

    private fun showAddMemberDialog() {
        val density = resources.displayMetrics.density
        fun field(hintRes: Int, type: Int) = EditText(this).apply {
            hint = getString(hintRes)
            inputType = type
            setBackgroundResource(R.drawable.bg_edit_box)
            setPadding((12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt())
            textSize = 15f
            setTextColor(getColor(R.color.text_dark))
        }
        val nameInput = field(R.string.member_name_hint, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        val phoneInput = field(R.string.phone_optional_hint, InputType.TYPE_CLASS_PHONE)
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(nameInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (14 * density).toInt()
            })
            addView(phoneInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (10 * density).toInt()
            })
        }
        AppDialog(this)
            .style(AppDialog.Style.INFO)
            .title(getString(R.string.add_member))
            .view(form)
            .validate {
                val ok = nameInput.text.toString().isNotBlank()
                if (!ok) nameInput.error = getString(R.string.member_name_hint)
                ok
            }
            .positive(getString(R.string.add), R.drawable.ic_plus_bold) {
                addMembers(listOf(nameInput.text.toString().trim() to phoneInput.text.toString().trim()))
            }
            .show()
        nameInput.requestFocus()
    }

    private fun showAddManyDialog() {
        AppDialog(this)
            .style(AppDialog.Style.INFO)
            .title(getString(R.string.add_many_title))
            .message(getString(R.string.add_many_message))
            .input(getString(R.string.add_many_hint))
            .positive(getString(R.string.add), R.drawable.ic_plus_bold) { text ->
                val names = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                if (names.isNotEmpty()) {
                    addMembers(names.map { it to "" })
                    Toast.makeText(this, getString(R.string.members_added, names.size), Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun addMembers(entries: List<Pair<String, String>>) {
        val colors = AvatarColorType.values()
        var members = committee.members
        entries.forEach { (name, phone) ->
            members = members + CommitteeMember(name = name, phone = phone, avatarColorType = colors[members.size % colors.size])
        }
        saveCommittee(committee.copy(members = members))
    }

    private fun sendPaymentReminder(data: MemberStatusAdapter.MemberStatusData) {
        RemindSheet(this, committee, data.member).show()
    }

    private fun confirmPayout() {
        val monthIndex = currentMonthIndex()
        val winner = committee.winnersByMonth[monthIndex]
        if (winner == null) {
            Toast.makeText(this, R.string.draw_winner_before_payout, Toast.LENGTH_SHORT).show()
            return
        }
        if (monthIndex in committee.paidOutMonths) {
            Toast.makeText(this, R.string.payout_already_recorded, Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(PayoutActivity.intent(this, committee.id))
    }

    private fun updatePayoutButton(monthIndex: Int) {
        val payoutRecorded = monthIndex in committee.paidOutMonths
        binding.btnSendPayout.isEnabled = !payoutRecorded
        binding.btnSendPayout.alpha = if (payoutRecorded) 0.7f else 1f
        if (payoutRecorded) {
            binding.btnSendPayoutText.text = getString(R.string.payout_recorded_button)
        } else {
            binding.btnSendPayoutText.text = getString(R.string.send_payout_to_winner)
        }
    }

    /**
     * Records who received [month] (for draws done outside the app, or to correct one).
     * The month is marked paid out with everyone's instalment paid, so the next month becomes current.
     */
    private fun showSetWinnerDialog(month: Int) {
        val current = committee.winnersByMonth[month]
        val taken = committee.winnersByMonth.filterKeys { it != month }.values.toSet()
        val choices = committee.members.filter { it.isActive && it.name !in taken }.map { it.name }
        if (choices.isEmpty()) {
            Toast.makeText(this, R.string.all_members_drawn, Toast.LENGTH_SHORT).show()
            return
        }
        val density = resources.displayMetrics.density
        val group = android.widget.RadioGroup(this)
        choices.forEachIndexed { index, name ->
            group.addView(android.widget.RadioButton(this).apply {
                id = index + 1
                text = name
                textSize = 16f
                setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.text_dark))
                buttonTintList = android.content.res.ColorStateList.valueOf(context.themeColor(R.attr.appInkBrand))
                minHeight = (46 * density).toInt()
                isChecked = name == current
            })
        }
        val scroll = android.widget.ScrollView(this).apply {
            addView(group)
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                minOf(choices.size * 46, 280).times(density).toInt(),
            )
        }
        AppDialog(this)
            .style(AppDialog.Style.INFO)
            .icon(R.drawable.ic_qura)
            .title(getString(R.string.set_winner_title, month + 1, monthName(month)))
            .view(scroll)
            .validate { group.checkedRadioButtonId != -1 }
            .positive(getString(R.string.save)) {
                val name = choices[group.checkedRadioButtonId - 1]
                val due = QuraLogic.dueDate(committee, month).timeInMillis
                val payments = committee.paymentDates.toMutableMap()
                if (month !in committee.paidOutMonths) {
                    QuraLogic.activeMembers(committee).forEach { payments.putIfAbsent(paymentKey(month, it.id), due) }
                }
                saveCommittee(
                    committee.copy(
                        winnersByMonth = committee.winnersByMonth + (month to name),
                        paidOutMonths = committee.paidOutMonths + month,
                        payoutDates = committee.payoutDates + (month to (committee.payoutDates[month] ?: due)),
                        paymentDates = payments,
                    ),
                )
                Toast.makeText(this, getString(R.string.winner_recorded, name, month + 1), Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun saveCommittee(updated: Committee) {
        committee = updated
        repository.saveCommittee(committee)
        renderCommittee()
    }

    private fun currentMonthIndex(): Int = QuraLogic.currentMonthIndex(committee)

    private fun monthCount(): Int = QuraLogic.monthCount(committee)

    private fun monthlyAmount(): Long = committee.monthlyAmount.filter(Char::isDigit).toLongOrNull() ?: 0L

    private fun paymentKey(monthIndex: Int, memberId: String): String = "$monthIndex:$memberId"

    private fun monthName(monthIndex: Int): String {
        val calendar = startCalendar()
        calendar.add(Calendar.MONTH, monthIndex)
        return calendar.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault())
            ?: calendar.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault()).orEmpty()
    }

    private fun startCalendar(): Calendar {
        val calendar = Calendar.getInstance()
        val parsed = try {
            SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).apply { isLenient = false }.parse(committee.startDate)
        } catch (_: ParseException) {
            null
        }
        if (parsed != null) calendar.time = parsed
        return calendar
    }

    private fun formatDate(timestamp: Long): String =
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestamp))

    companion object {
        const val EXTRA_COMMITTEE_ID = "extra_committee_id"
        const val EXTRA_COMMITTEE_NAME = "extra_committee_name"
        const val EXTRA_START_SUB_TAB = "extra_start_sub_tab"
        const val SUB_TAB_QURA = 3
    }
}
