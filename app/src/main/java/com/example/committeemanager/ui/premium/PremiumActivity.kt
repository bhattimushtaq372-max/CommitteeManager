package com.example.committeemanager.ui.premium

import com.example.committeemanager.utils.isLightBrand

import android.content.Intent
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.committeemanager.MainActivity
import com.example.committeemanager.R
import com.example.committeemanager.databinding.ActivityPremiumBinding

class PremiumActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPremiumBinding
    private val viewModel: PremiumViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivityPremiumBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLightBrand
            isAppearanceLightNavigationBars = isLightBrand
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.scrollPremium) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }

        applyGoldGradientTitle()
        setupListeners()
        observeViewModel()
    }

    /** Vertical gold gradient on the large "Premium" word. */
    private fun applyGoldGradientTitle() {
        val title = binding.tvPremiumTitle
        title.post {
            title.paint.shader = LinearGradient(
                0f, 0f, 0f, title.height.toFloat(),
                intArrayOf(0xFFFFE27A.toInt(), 0xFFFFC72C.toInt(), 0xFFF0A000.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            title.invalidate()
        }
    }

    private fun setupListeners() {
        // Back and "Maybe later" both skip the paywall and continue into the app.
        binding.btnBack.setOnClickListener { openHome() }
        binding.tvMaybeLater.setOnClickListener { openHome() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = openHome()
        })

        binding.cardMonthly.setOnClickListener { viewModel.selectPlan(PlanType.MONTHLY) }
        binding.cardYearly.setOnClickListener { viewModel.selectPlan(PlanType.YEARLY) }

        binding.btnStartPremium.setOnClickListener {
            val plan = if (viewModel.selectedPlan.value == PlanType.YEARLY) {
                getString(R.string.plan_yearly_label)
            } else {
                getString(R.string.plan_monthly_label)
            }
            Toast.makeText(this, getString(R.string.subscribing_plan, plan), Toast.LENGTH_SHORT).show()
            openHome()
        }
    }

    private fun observeViewModel() {
        viewModel.selectedPlan.observe(this) { plan ->
            val yearly = plan == PlanType.YEARLY
            binding.cardYearly.setBackgroundKeepingPadding(
                if (yearly) R.drawable.bg_premium_plan_selected else R.drawable.bg_premium_plan,
            )
            binding.cardMonthly.setBackgroundKeepingPadding(
                if (yearly) R.drawable.bg_premium_plan else R.drawable.bg_premium_plan_selected,
            )
            binding.imgRadioYearly.setImageResource(
                if (yearly) R.drawable.ic_radio_gold_on else R.drawable.ic_radio_gold_off,
            )
            binding.imgRadioMonthly.setImageResource(
                if (yearly) R.drawable.ic_radio_gold_off else R.drawable.ic_radio_gold_on,
            )
        }
    }

    /** setBackgroundResource() resets padding to the drawable's own; keep the layout padding. */
    private fun android.view.View.setBackgroundKeepingPadding(res: Int) {
        val start = paddingStart; val top = paddingTop; val end = paddingEnd; val bottom = paddingBottom
        setBackgroundResource(res)
        setPaddingRelative(start, top, end, bottom)
    }

    private fun openHome() {
        if (intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)) {
            finish()
            return
        }
        com.example.committeemanager.utils.AppPrefs.setIntroDone(this)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        /** Opened from Settings: closing returns to Settings instead of restarting Home. */
        const val EXTRA_FROM_SETTINGS = "extra_from_settings"
    }
}
