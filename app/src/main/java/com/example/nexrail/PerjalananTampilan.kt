package com.example.nexrail

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Susunan ringkas perjalanan pada halaman pemesanan dan ringkasan. */
object PerjalananTampilan {
    fun pasang(detail: TextView, tanggal: String, durasi: String, kereta: String,
               asal: String, tujuan: String, berangkat: String, tiba: String) {
        val context = detail.context
        val parent = detail.parent as? LinearLayout ?: return
        fun dp(n: Int) = (n * context.resources.displayMetrics.density).toInt()
        fun teks(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(context).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) setTypeface(null, Typeface.BOLD)
            }
        val section = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(4))
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        section.addView(teks("$tanggal   •   $durasi", 13f, 0xFF64748B.toInt()))
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(16), 0, dp(8))
        }
        fun kolom(time: String, station: String, kanan: Boolean): LinearLayout {
            return LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = if (kanan) Gravity.END else Gravity.START
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(teks(time, 20f, 0xFF151D28.toInt(), true).apply {
                    maxLines = 1
                    androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                        this, 13, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP
                    )
                })
                addView(teks(station, 12f, 0xFF64748B.toInt()).apply {
                    setPadding(0, dp(5), 0, 0)
                    maxLines = 2
                    if (kanan) gravity = Gravity.END
                })
            }
        }
        row.addView(kolom(berangkat, asal, false))
        row.addView(teks("›  $kereta  ›", 12f, 0xFF9A7236.toInt(), true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = GradientDrawable().apply {
                setColor(0xFFFBF6EE.toInt()); cornerRadius = dp(18).toFloat()
            }
        })
        row.addView(kolom(tiba, tujuan, true))
        section.addView(row)
        parent.addView(section, parent.indexOfChild(detail))
    }
}
