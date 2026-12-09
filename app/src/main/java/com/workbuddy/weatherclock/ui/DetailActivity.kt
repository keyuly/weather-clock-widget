package com.workbuddy.weatherclock.ui

import android.app.Activity
import android.view.View
import com.workbuddy.weatherclock.R

/** Shared "tap outside to dismiss" behaviour for the three widget detail panels. */
abstract class DetailActivity : Activity() {

    protected fun bindOverlay() {
        val overlay = findViewById<View>(R.id.detail_overlay)
        val card = findViewById<View>(R.id.detail_card)
        card.isClickable = true
        overlay.setOnClickListener { finish() }
    }
}
