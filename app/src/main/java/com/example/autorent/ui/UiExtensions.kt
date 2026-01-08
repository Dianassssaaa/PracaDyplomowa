package com.example.autorent.ui

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.TextView
import android.widget.Toast
import com.example.autorent.R

fun Context.showAutoRentToast(message: String) {
    val inflater = LayoutInflater.from(this)
    val view = inflater.inflate(R.layout.toast_autorent, null)
    view.findViewById<TextView>(R.id.tvToastText).text = message

    val yOffsetPx = (80 * resources.displayMetrics.density).toInt()

    Toast(this).apply {
        duration = Toast.LENGTH_SHORT
        this.view = view
        setGravity(
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            0,
            yOffsetPx
        )
    }.show()
}
