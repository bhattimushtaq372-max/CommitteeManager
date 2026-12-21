package com.example.committeemanager.ui.committee

import com.example.committeemanager.utils.themeColor

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import com.example.committeemanager.R
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.databinding.SheetRemindBinding
import com.example.committeemanager.ui.qura.MediaExport
import com.example.committeemanager.ui.qura.QuraLogic
import com.google.android.material.bottomsheet.BottomSheetDialog

/** Bottom sheet to send one member (or everyone pending) a WhatsApp payment reminder. */
class RemindSheet(private val activity: Activity, private val committee: Committee, private val member: CommitteeMember) {

    private enum class Tone(@StringRes val label: Int, @StringRes val template: Int) {
        FRIENDLY(R.string.tone_friendly, R.string.reminder_friendly),
        POLITE(R.string.tone_polite, R.string.reminder_polite),
        URGENT(R.string.tone_urgent, R.string.reminder_urgent),
        URDU(R.string.tone_urdu, R.string.reminder_urdu),
    }

    private val binding = SheetRemindBinding.inflate(LayoutInflater.from(activity))
    private val dialog = BottomSheetDialog(activity)
    private val amount = QuraLogic.formatRs(QuraLogic.monthlyAmount(committee))
    private val due = QuraLogic.format(QuraLogic.dueDate(committee, QuraLogic.currentMonthIndex(committee)), "d MMM")
    private var tone = Tone.FRIENDLY

    fun show() {
        binding.tvRemindTitle.text = activity.getString(R.string.remind_name, member.name)
        binding.tvRemindSubtitle.text = activity.getString(R.string.pending_due, amount, due)
        binding.btnClose.setOnClickListener { dialog.dismiss() }
        buildToneChips()
        applyTone(Tone.FRIENDLY)

        binding.btnSendWhatsapp.setOnClickListener {
            sendToMember(binding.etMessage.text.toString())
            dialog.dismiss()
        }

        val pending = QuraLogic.pendingMembers(committee)
        if (pending.isEmpty()) {
            binding.layoutPendingStrip.visibility = View.GONE
        } else {
            binding.tvPendingCountLine.text = activity.getString(R.string.members_still_pending, pending.size)
            val names = pending.map { it.name }
            binding.tvPendingNames.text = if (names.size <= 3) names.joinToString(", ")
            else activity.getString(R.string.pending_names_more, names.take(2).joinToString(", "), names.size - 2)
            binding.btnRemindAll.setOnClickListener {
                val text = activity.getString(R.string.reminder_all_message, committee.name, amount, due, names.joinToString(", "))
                MediaExport.share(activity, null, "text/plain", text, preferWhatsApp = true)
                dialog.dismiss()
            }
        }

        dialog.setContentView(binding.root)
        // Let the rounded sheet background show instead of the default white box.
        (binding.root.parent as? View)?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        dialog.show()
    }

    private fun buildToneChips() {
        val density = activity.resources.displayMetrics.density
        Tone.entries.forEachIndexed { index, item ->
            val chip = TextView(activity).apply {
                tag = item
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_PX, activity.resources.getDimension(com.intuit.ssp.R.dimen._11ssp))
                setPadding((13 * density).toInt(), (7 * density).toInt(), (13 * density).toInt(), (7 * density).toInt())
                compoundDrawablePadding = (6 * density).toInt()
                setOnClickListener { applyTone(item) }
            }
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            if (index > 0) params.marginStart = (8 * density).toInt()
            binding.layoutTones.addView(chip, params)
        }
    }

    private fun applyTone(selected: Tone) {
        tone = selected
        for (i in 0 until binding.layoutTones.childCount) {
            val chip = binding.layoutTones.getChildAt(i) as TextView
            val item = chip.tag as Tone
            val on = item == selected
            chip.text = activity.getString(item.label)
            chip.setBackgroundResource(if (on) R.drawable.bg_tone_chip_selected else R.drawable.bg_tone_chip)
            chip.setTextColor(if (on) activity.themeColor(R.attr.onBrand) else activity.themeColor(R.attr.appInk))
            chip.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            chip.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, if (on) R.drawable.ic_check_small_white else 0, 0)
        }
        binding.etMessage.setText(activity.getString(selected.template, member.name, committee.name, amount, due))
        binding.etMessage.textDirection = if (selected == Tone.URDU) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
    }

    private fun sendToMember(message: String) {
        val digits = member.phone.filter(Char::isDigit)
        val phone = when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "92${digits.drop(1)}"
            else -> digits
        }
        if (phone.isEmpty()) {
            MediaExport.share(activity, null, "text/plain", message, preferWhatsApp = true)
            return
        }
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")))
        } catch (_: ActivityNotFoundException) {
            MediaExport.share(activity, null, "text/plain", message, preferWhatsApp = false)
        }
    }
}
