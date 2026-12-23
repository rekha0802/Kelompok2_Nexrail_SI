package com.example.nexrail

import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object NexRailTampilan {
    fun gelap(context: Context): Boolean = Build.VERSION.SDK_INT >= 29 &&
        context.getSharedPreferences("nexrail_tampilan", Context.MODE_PRIVATE)
            .getBoolean("gelap", false)

    fun pilih(activity: AppCompatActivity, setelahDipilih: ((Boolean) -> Unit)? = null) {
        val pilihan = if (gelap(activity)) 1 else 0
        MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
            .setTitle("Tampilan aplikasi")
            .setSingleChoiceItems(arrayOf("Terang", "Gelap"), pilihan) { dialog, which ->
                if (which == 1 && Build.VERSION.SDK_INT < 29) {
                    dialog.dismiss()
                    MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_NexRail_Dialog)
                        .setTitle("Mode gelap belum tersedia")
                        .setMessage("Mode gelap memerlukan Android 10 atau lebih baru.")
                        .setPositiveButton("Mengerti", null).show()
                } else {
                    val night = which == 1
                    val sebelumnya = gelap(activity)
                    dialog.dismiss()
                    if (night != sebelumnya) {
                        activity.getSharedPreferences("nexrail_tampilan", Context.MODE_PRIVATE)
                            .edit().putBoolean("gelap", night).apply()
                        setelahDipilih?.invoke(night)
                        AppCompatDelegate.setDefaultNightMode(
                            if (night) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                        )
                        // AppCompat normally recreates the current page. If a device does not,
                        // refresh that same page once after the theme has been changed.
                        activity.window.decorView.postDelayed({
                            if (!activity.isFinishing && !activity.isDestroyed &&
                                !activity.isChangingConfigurations && activity.hasWindowFocus()) {
                                activity.recreate()
                            }
                        }, 350L)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
