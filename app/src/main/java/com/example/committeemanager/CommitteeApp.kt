package com.example.committeemanager

import android.app.Application
import com.example.committeemanager.utils.ThemeManager

class CommitteeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeManager.init(this)
    }
}
