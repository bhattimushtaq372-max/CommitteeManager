package com.example.committeemanager.ui.language

import com.example.committeemanager.utils.isLightBrand

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.committeemanager.MainActivity
import com.example.committeemanager.R
import com.example.committeemanager.databinding.ActivityLanguageBinding
import com.example.committeemanager.ui.onboarding.OnboardingActivity
import com.example.committeemanager.utils.LanguageManager
import com.example.committeemanager.utils.isDarkTheme

class LanguageActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FROM_SETTINGS = "extra_from_settings"
    }

    private lateinit var binding: ActivityLanguageBinding
    private val viewModel: LanguageViewModel by viewModels()
    private lateinit var adapter: LanguageAdapter
    private var isFromSettings = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivityLanguageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLightBrand
            isAppearanceLightNavigationBars = !isDarkTheme
        }
        applyInsets()

        isFromSettings = intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)

        // On first launch there is nothing to go back to, so hide the back arrow.
        binding.btnBack.visibility = if (isFromSettings) View.VISIBLE else View.GONE
        binding.btnBack.setOnClickListener { finish() }
        binding.btnDone.setOnClickListener { confirmSelection() }

        setupRecyclerView()
        setupSearch()
        observeViewModel()

        viewModel.initLanguages(this)
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLanguage) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.layoutTopBar.updatePadding(top = bars.top)
            binding.rvLanguages.updatePadding(
                bottom = maxOf(bars.bottom, ime.bottom) + resources.getDimensionPixelSize(R.dimen.onboarding_dot_gap) * 2,
            )
            insets
        }
    }

    private fun confirmSelection() {
        viewModel.saveAndApplyLanguage(this)
        if (isFromSettings) {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(MainActivity.EXTRA_START_TAB, MainActivity.TAB_SETTINGS)
            }
            startActivity(intent)
            finish()
        } else {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }
    }

    private fun setupRecyclerView() {
        adapter = LanguageAdapter(emptyList()) { selectedItem ->
            viewModel.selectLanguage(selectedItem)
        }
        binding.rvLanguages.layoutManager = LinearLayoutManager(this)
        binding.rvLanguages.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearchLanguage.doAfterTextChanged { text ->
            viewModel.filterLanguages(text?.toString().orEmpty())
        }
    }

    private fun observeViewModel() {
        viewModel.languages.observe(this) { list ->
            adapter.updateData(list)
            binding.tvEmptyLanguages.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.selectedLanguage.observe(this) { selected ->
            previewLanguageUi(selected.localeCode)
        }
    }

    private fun previewLanguageUi(localeCode: String) {
        val localizedContext = LanguageManager.getLocalizedContext(this, localeCode)
        binding.tvTitle.text = localizedContext.getString(R.string.select_language)
        binding.etSearchLanguage.hint = localizedContext.getString(R.string.search_language_hint)
        binding.tvEmptyLanguages.text = localizedContext.getString(R.string.no_languages_found)
        binding.btnBack.contentDescription = localizedContext.getString(R.string.back)
        binding.btnDone.contentDescription = localizedContext.getString(R.string.btn_continue)

        binding.root.layoutDirection = if (LanguageManager.isRtlLanguage(localeCode)) {
            View.LAYOUT_DIRECTION_RTL
        } else {
            View.LAYOUT_DIRECTION_LTR
        }
    }
}
