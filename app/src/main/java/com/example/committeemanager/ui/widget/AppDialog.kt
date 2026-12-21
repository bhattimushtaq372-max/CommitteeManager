package com.example.committeemanager.ui.widget

import com.example.committeemanager.utils.themeColor

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import com.example.committeemanager.R
import com.example.committeemanager.databinding.DialogAppBinding

/** The app's rounded confirm dialog: coloured icon, title, message, outlined Cancel and a filled action. */
class AppDialog(private val context: Context) {

    enum class Style(@DrawableRes val circle: Int, @DrawableRes val icon: Int, @DrawableRes val button: Int, @androidx.annotation.AttrRes val buttonTextAttr: Int) {
        DANGER(R.drawable.bg_circle_soft_red, R.drawable.ic_alert_red, R.drawable.bg_button_red, 0),
        WARNING(R.drawable.bg_circle_soft_amber, R.drawable.ic_alert_amber, R.drawable.bg_button_yellow, R.attr.onAccent),
        SUCCESS(R.drawable.bg_circle_soft_green, R.drawable.ic_check_circle_green, R.drawable.bg_button_navy_gradient, R.attr.onBrand),
        INFO(R.drawable.bg_circle_soft_blue, R.drawable.ic_people_blue, R.drawable.bg_button_navy_gradient, R.attr.onBrand),
        QUESTION(R.drawable.bg_circle_yellow, R.drawable.ic_question_navy, R.drawable.bg_button_yellow, R.attr.onAccent),
    }

    private var style = Style.DANGER
    private var title: CharSequence = ""
    private var message: CharSequence? = null
    private var positive: CharSequence = context.getString(R.string.ok)
    @DrawableRes private var positiveIcon: Int = 0
    private var negative: CharSequence? = context.getString(R.string.cancel)
    private var inputHint: CharSequence? = null
    private var onPositive: (String) -> Unit = {}
    private var validate: () -> Boolean = { true }
    private var extraView: View? = null
    @DrawableRes private var iconOverride: Int = 0

    fun style(value: Style) = apply { style = value }
    fun title(value: CharSequence) = apply { title = value }
    fun message(value: CharSequence) = apply { message = value }
    fun positive(text: CharSequence, @DrawableRes icon: Int = 0, action: (String) -> Unit = {}) = apply {
        positive = text; positiveIcon = icon; onPositive = action
    }
    /** null hides the Cancel button (for simple notices). */
    fun negative(text: CharSequence?) = apply { negative = text }
    /** Shows a multi-line text box; its text is passed to the positive action. */
    fun input(hint: CharSequence) = apply { inputHint = hint }
    /** Adds a custom form under the message. */
    fun view(value: View) = apply { extraView = value }
    /** Runs before the positive action; returning false keeps the dialog open. */
    fun validate(check: () -> Boolean) = apply { validate = check }
    fun icon(@DrawableRes value: Int) = apply { iconOverride = value }

    fun show(): AlertDialog {
        val binding = DialogAppBinding.inflate(LayoutInflater.from(context))
        binding.iconCircle.setBackgroundResource(style.circle)
        binding.ivIcon.setImageResource(if (iconOverride != 0) iconOverride else style.icon)
        binding.tvTitle.text = title
        binding.tvMessage.text = message
        binding.tvMessage.visibility = if (message.isNullOrEmpty()) View.GONE else View.VISIBLE
        binding.btnPositive.setBackgroundResource(style.button)
        binding.tvPositive.text = positive
        val buttonTextColor = if (style.buttonTextAttr == 0) Color.WHITE else context.themeColor(style.buttonTextAttr)
        binding.tvPositive.setTextColor(buttonTextColor)
        if (positiveIcon != 0) {
            binding.ivPositiveIcon.setImageResource(positiveIcon)
            binding.ivPositiveIcon.imageTintList = android.content.res.ColorStateList.valueOf(buttonTextColor)
        } else binding.ivPositiveIcon.visibility = View.GONE
        binding.btnNegative.text = negative
        binding.btnNegative.visibility = if (negative == null) View.GONE else View.VISIBLE
        extraView?.let { form ->
            val parent = binding.etInput.parent as android.view.ViewGroup
            parent.addView(form, parent.indexOfChild(binding.etInput))
        }
        inputHint?.let {
            binding.etInput.visibility = View.VISIBLE
            binding.etInput.hint = it
        }

        val dialog = AlertDialog.Builder(context).setView(binding.root).create()
        val inset = (20 * context.resources.displayMetrics.density).toInt()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.InsetDrawable(ColorDrawable(Color.TRANSPARENT), inset, 0, inset, 0))
        binding.btnNegative.setOnClickListener { dialog.dismiss() }
        binding.btnPositive.setOnClickListener {
            if (!validate()) return@setOnClickListener
            dialog.dismiss()
            onPositive(binding.etInput.text.toString())
        }
        dialog.show()
        return dialog
    }
}
