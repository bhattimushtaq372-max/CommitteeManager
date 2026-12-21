package com.example.committeemanager.ui.widget

import com.example.committeemanager.utils.isLightBrand

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.WindowCompat
import com.example.committeemanager.R
import com.example.committeemanager.databinding.ScreenNoInternetBinding
import com.example.committeemanager.utils.padForNavigationBar

object Network {
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

/**
 * Full-screen "No internet connection" page shown over the current screen.
 * Try again closes it once a connection is back; Continue offline just closes it.
 */
class NoInternetScreen(private val activity: Activity, private val onOnline: () -> Unit = {}) {

    /** Shows the page only when offline. Returns true if it was shown. */
    fun showIfOffline(): Boolean {
        if (Network.isOnline(activity)) return false
        show()
        return true
    }

    private fun show() {
        val binding = ScreenNoInternetBinding.inflate(activity.layoutInflater)
        val dialog = Dialog(activity, R.style.Theme_CommitteeManager_FullScreenDialog)
        dialog.setContentView(binding.root)
        dialog.window?.let {
            it.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            WindowCompat.setDecorFitsSystemWindows(it, false)
            WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars = activity.isLightBrand
        }
        binding.content.padForNavigationBar()
        binding.btnTryAgain.setOnClickListener {
            if (Network.isOnline(activity)) {
                dialog.dismiss()
                onOnline()
            } else {
                binding.btnTryAgain.animate().translationX(12f).setDuration(60).withEndAction {
                    binding.btnTryAgain.animate().translationX(0f).setDuration(60).start()
                }.start()
                Toast.makeText(activity, R.string.still_offline, Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnContinueOffline.setOnClickListener { dialog.dismiss() }
        dialog.setOnCancelListener { activity.finish() }
        dialog.show()
    }
}
