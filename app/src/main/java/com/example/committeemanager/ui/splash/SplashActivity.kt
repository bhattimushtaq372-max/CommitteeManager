package com.example.committeemanager.ui.splash

import com.example.committeemanager.utils.isLightBrand

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.committeemanager.R
import com.example.committeemanager.databinding.ActivitySplashBinding
import com.example.committeemanager.ui.language.LanguageActivity
import com.example.committeemanager.utils.LanguageManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val viewModel: SplashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageManager.applySavedLanguage(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Dark background: use light status/navigation bar icons.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = isLightBrand
            isAppearanceLightNavigationBars = isLightBrand
        }

        playIntroAnimation()
        animateLoadingDots()

        viewModel.navigateToNext.observe(this) { navigate ->
            if (navigate == true) {
                // First launch: language → onboarding → premium. After that, straight to Home.
                val next = if (com.example.committeemanager.utils.AppPrefs.isIntroDone(this)) {
                    com.example.committeemanager.MainActivity::class.java
                } else {
                    LanguageActivity::class.java
                }
                startActivity(Intent(this, next))
                finish()
            }
        }
    }

    private fun playIntroAnimation() {
        binding.layoutCenter.apply {
            alpha = 0f
            translationY = 40f
            animate().alpha(1f).translationY(0f).setDuration(700).start()
        }
        binding.imgLogo.apply {
            scaleX = 0.8f
            scaleY = 0.8f
            animate().scaleX(1f).scaleY(1f).setDuration(700).start()
        }
    }

    private fun animateLoadingDots() {
        val dots = listOf(binding.dot1, binding.dot2, binding.dot3)
        lifecycleScope.launch {
            var active = 0
            while (isActive) {
                dots.forEachIndexed { index, dot ->
                    dot.setBackgroundResource(
                        if (index == active) R.drawable.bg_dot_splash_active else R.drawable.bg_dot_splash,
                    )
                }
                active = (active + 1) % dots.size
                delay(400)
            }
        }
    }
}
