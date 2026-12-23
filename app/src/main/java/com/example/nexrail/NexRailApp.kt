package com.example.nexrail

import android.app.Application
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

class NexRailApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val gelap = getSharedPreferences("nexrail_tampilan", MODE_PRIVATE)
            .getBoolean("gelap", false) && Build.VERSION.SDK_INT >= 29
        AppCompatDelegate.setDefaultNightMode(
            if (gelap) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}
