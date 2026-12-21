package com.example.committeemanager.ui.settings

import com.example.committeemanager.utils.themeColor

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.committeemanager.ui.widget.AppDialog
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.committeemanager.R
import com.example.committeemanager.data.BackupManager
import com.example.committeemanager.databinding.FragmentSettingsBinding
import com.example.committeemanager.ui.backup.BackupActivity
import com.example.committeemanager.ui.language.LanguageActivity
import com.example.committeemanager.ui.premium.PremiumActivity
import com.example.committeemanager.ui.reminders.ReminderSettings
import com.example.committeemanager.ui.reminders.RemindersActivity
import com.example.committeemanager.utils.LanguageManager
import com.example.committeemanager.utils.ThemeManager
import com.example.committeemanager.utils.matchStatusBarHeight
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.statusBarSpace.matchStatusBarHeight()

        binding.btnGoPremium.setOnClickListener {
            startActivity(Intent(requireContext(), PremiumActivity::class.java).putExtra(PremiumActivity.EXTRA_FROM_SETTINGS, true))
        }
        binding.rowLanguage.setOnClickListener {
            startActivity(Intent(requireContext(), LanguageActivity::class.java).putExtra(LanguageActivity.EXTRA_FROM_SETTINGS, true))
        }
        showThemeChoice(ThemeManager.isDarkSaved(requireContext()))
        binding.btnThemeLight.setOnClickListener { chooseTheme(dark = false) }
        binding.btnThemeDark.setOnClickListener { chooseTheme(dark = true) }
        showColorThemes()
        binding.rowNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), RemindersActivity::class.java))
        }
        binding.rowBackup.setOnClickListener {
            startActivity(Intent(requireContext(), BackupActivity::class.java))
        }
        binding.rowRate.setOnClickListener { openStoreListing() }
        binding.rowPrivacy.setOnClickListener {
            Toast.makeText(requireContext(), R.string.privacy_soon, Toast.LENGTH_SHORT).show()
        }
        binding.rowAbout.setOnClickListener { showAbout() }
        binding.tvVersionValue.text = getString(R.string.version_format, versionName())
    }

    override fun onResume() {
        super.onResume()
        // These can change while the user is on another screen.
        val languageCode = LanguageManager.getSavedLanguage(requireContext())
        val locale = Locale.forLanguageTag(languageCode)
        binding.tvLanguageValue.text = locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }

        val notificationsOn = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled() &&
            ReminderSettings.load(requireContext()).anyEnabled
        binding.tvNotificationsValue.setText(if (notificationsOn) R.string.notifications_on else R.string.notifications_off)

        val latest = BackupManager(requireContext()).latestBackup()
        binding.tvBackupValue.text = when {
            latest == null -> getString(R.string.backup_never)
            DateUtils.isToday(latest.createdAt) -> getString(R.string.backup_today)
            else -> DateUtils.formatDateTime(requireContext(), latest.createdAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
        }
    }

    private fun chooseTheme(dark: Boolean) {
        if (ThemeManager.isDarkSaved(requireContext()) == dark) return
        showThemeChoice(dark)
        // Every open screen is recreated in the new theme.
        ThemeManager.setDark(requireContext(), dark)
    }

    private fun showThemeChoice(dark: Boolean) {
        val selected = if (dark) binding.btnThemeDark else binding.btnThemeLight
        val other = if (dark) binding.btnThemeLight else binding.btnThemeDark
        selected.setBackgroundResource(R.drawable.bg_segment_selected)
        selected.setTextColor(requireContext().themeColor(R.attr.onBrand))
        other.setBackgroundResource(0)
        other.setTextColor(requireContext().themeColor(R.attr.appInk))
    }

    /**
     * One circle per colour theme, painted like that theme's Home card; the chosen one has a tick and a ring,
     * and its name is shown below. Tapping a circle recolours the whole app.
     */
    private fun showColorThemes() {
        val context = requireContext()
        val density = resources.displayMetrics.density
        val size = (38 * density).toInt()
        val chosen = ThemeManager.savedColor(context)
        binding.tvColorThemeName.setText(chosen.label)
        binding.layoutColorThemes.removeAllViews()
        ThemeManager.ColorTheme.entries.forEach { theme ->
            val selected = theme == chosen
            // Read the theme's own colours from its overlay.
            val palette = android.view.ContextThemeWrapper(context, R.style.Theme_CommitteeManager).apply {
                this.theme.applyStyle(theme.overlay, true)
            }
            val circle = android.widget.ImageView(context).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(size, size).apply { marginEnd = (12 * density).toInt() }
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    intArrayOf(palette.themeColor(R.attr.heroStart), palette.themeColor(R.attr.heroEnd)),
                ).apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    // Accent ring (gold, rose gold, silver…); thicker on the chosen theme.
                    setStroke(((if (selected) 3 else 2) * density).toInt(), palette.themeColor(R.attr.accent500))
                }
                if (selected) {
                    setImageResource(R.drawable.ic_check_white)
                    imageTintList = android.content.res.ColorStateList.valueOf(palette.themeColor(R.attr.heroText))
                    scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                    val pad = (10 * density).toInt()
                    setPadding(pad, pad, pad, pad)
                }
                contentDescription = getString(theme.label)
                isSelected = selected
                setOnClickListener { ThemeManager.setColor(context, theme) }
            }
            binding.layoutColorThemes.addView(circle)
        }
    }

    private fun openStoreListing() {
        val packageName = requireContext().packageName
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }

    private fun showAbout() {
        AppDialog(requireContext())
            .style(AppDialog.Style.INFO)
            .icon(R.drawable.ic_info)
            .title(getString(R.string.about))
            .message(getString(R.string.about_message, getString(R.string.app_name), versionName()))
            .negative(null)
            .positive(getString(R.string.ok))
            .show()
    }

    private fun versionName(): String {
        val context = requireContext()
        return runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
