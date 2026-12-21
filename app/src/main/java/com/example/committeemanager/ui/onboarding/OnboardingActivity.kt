package com.example.committeemanager.ui.onboarding

import com.example.committeemanager.utils.isDarkTheme

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.viewpager2.widget.ViewPager2
import com.example.committeemanager.R
import com.example.committeemanager.data.model.OnboardingPage
import com.example.committeemanager.databinding.ActivityOnboardingBinding
import com.example.committeemanager.ui.premium.PremiumActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private val viewModel: OnboardingViewModel by viewModels()
    private var pages: List<OnboardingPage> = emptyList()
    private val dots = mutableListOf<View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutContent) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        observeViewModel()
        setupListeners()
    }

    private fun observeViewModel() {
        viewModel.pages.observe(this) { list ->
            pages = list
            binding.viewPager.adapter = OnboardingAdapter(list)
            createDots(list.size)

            binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    viewModel.onPageChanged(position)
                    updateUiForPage(position)
                }
            })

            val start = viewModel.currentPageIndex.value ?: 0
            binding.viewPager.setCurrentItem(start, false)
            updateUiForPage(start)
        }
    }

    private fun setupListeners() {
        binding.tvSkip.setOnClickListener { navigateNext() }

        binding.btnActionButton.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < pages.lastIndex) {
                binding.viewPager.currentItem = current + 1
            } else {
                navigateNext()
            }
        }
    }

    private fun createDots(count: Int) {
        val size = resources.getDimensionPixelSize(R.dimen.onboarding_dot_size)
        val gap = resources.getDimensionPixelSize(R.dimen.onboarding_dot_gap)
        binding.layoutDots.removeAllViews()
        dots.clear()
        repeat(count) { index ->
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    if (index > 0) marginStart = gap
                }
                setBackgroundResource(R.drawable.bg_dot_onboarding_inactive)
            }
            binding.layoutDots.addView(dot)
            dots.add(dot)
        }
    }

    private fun updateUiForPage(position: Int) {
        if (pages.isEmpty()) return
        dots.forEachIndexed { index, dot ->
            dot.setBackgroundResource(
                if (index == position) R.drawable.bg_dot_onboarding_active else R.drawable.bg_dot_onboarding_inactive,
            )
        }
        binding.tvButtonText.setText(pages[position].buttonTextRes)
        binding.tvSkip.visibility = if (position == pages.lastIndex) View.INVISIBLE else View.VISIBLE
    }

    private fun navigateNext() {
        startActivity(Intent(this, PremiumActivity::class.java))
        finish()
    }
}
