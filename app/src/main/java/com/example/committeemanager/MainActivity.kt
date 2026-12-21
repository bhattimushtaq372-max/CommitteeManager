package com.example.committeemanager

import com.example.committeemanager.utils.isLightBrand

import com.example.committeemanager.utils.isDarkTheme

import com.example.committeemanager.utils.themeColor

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.committeemanager.databinding.ActivityMainBinding
import com.example.committeemanager.ui.committee.CommitteesFragment
import com.example.committeemanager.ui.home.HomeFragment
import com.example.committeemanager.ui.qura.QuraFragment
import com.example.committeemanager.ui.reports.ReportsFragment
import com.example.committeemanager.ui.settings.SettingsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentTab = TAB_HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Top inset is handled by each screen so its header art can sit under the status bar.
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        setupBottomNavigation()
        // Payment dates move as committees change; keep the next reminder alarm current.
        com.example.committeemanager.ui.reminders.ReminderScheduler.scheduleNext(this)

        if (savedInstanceState == null) {
            selectTab(intent.getIntExtra(EXTRA_START_TAB, TAB_HOME))
        } else {
            selectTab(savedInstanceState.getInt(KEY_CURRENT_TAB, TAB_HOME), replaceFragment = false)
        }
    }

    private fun setupBottomNavigation() {
        binding.tabHome.setOnClickListener { selectTab(TAB_HOME) }
        binding.tabQura.setOnClickListener { selectTab(TAB_QURA) }
        binding.tabReports.setOnClickListener { selectTab(TAB_REPORTS) }
        binding.tabSettings.setOnClickListener { selectTab(TAB_SETTINGS) }
    }

    fun selectTab(position: Int, replaceFragment: Boolean = true) {
        currentTab = position
        val selectedColor = themeColor(R.attr.accent500)
        val unselectedIconColor = this.themeColor(R.attr.appInk)
        val unselectedTextColor = ContextCompat.getColor(this, R.color.text_dark)

        val tabs = listOf(
            Triple(binding.tabHome, binding.iconHome, binding.textHome),
            Triple(binding.tabQura, binding.iconQura, binding.textQura),
            Triple(binding.tabReports, binding.iconReports, binding.textReports),
            Triple(binding.tabSettings, binding.iconSettings, binding.textSettings),
        )
        tabs.forEachIndexed { index, (tab, icon, label) ->
            val selected = index == position
            tab.setBackgroundResource(if (selected) R.drawable.bg_nav_pill_selected else 0)
            icon.imageTintList = ColorStateList.valueOf(if (selected) selectedColor else unselectedIconColor)
            label.setTextColor(if (selected) selectedColor else unselectedTextColor)
            label.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
        }

        // Home has a light top; Draw, Reports and Settings have a header in the theme colour.
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = if (position == TAB_HOME) !isDarkTheme else isLightBrand
            isAppearanceLightNavigationBars = !isDarkTheme
        }

        if (!replaceFragment) return

        val fragment: Fragment = when (position) {
            TAB_QURA -> QuraFragment()
            TAB_REPORTS -> ReportsFragment()
            TAB_SETTINGS -> SettingsFragment()
            else -> HomeFragment()
        }

        // Leaving a pushed screen (e.g. the committees list) when switching tabs.
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    /** Opens the full committees list on top of Home; Back returns to Home. */
    fun showCommittees() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, CommitteesFragment())
            .addToBackStack(BACK_STACK_COMMITTEES)
            .commit()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT_TAB, currentTab)
    }

    companion object {
        const val EXTRA_START_TAB = "extra_start_tab"
        const val TAB_HOME = 0
        const val TAB_QURA = 1
        const val TAB_REPORTS = 2
        const val TAB_SETTINGS = 3
        private const val KEY_CURRENT_TAB = "current_tab"
        private const val BACK_STACK_COMMITTEES = "committees"
    }
}
