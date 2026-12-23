package com.example.nexrail

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView

/** Menjaga pilihan pada bidang berlatar terang tetap mudah dibaca. */
class NexRailSpinnerAdapter(context: Context, values: List<String>) :
    ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, values) {
    init { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        return super.getView(position, convertView, parent).also {
            (it as TextView).setTextColor(0xFF151D28.toInt())
        }
    }
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        return super.getDropDownView(position, convertView, parent).also {
            (it as TextView).setTextColor(0xFF151D28.toInt())
            it.setBackgroundColor(0xFFFFFFFF.toInt())
            val dp = context.resources.displayMetrics.density
            it.setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
        }
    }
}
