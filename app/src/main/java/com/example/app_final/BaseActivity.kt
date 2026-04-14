package com.example.app_final

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

open class BaseActivity : AppCompatActivity() {

    protected open val applySystemBarInsets: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        if (applySystemBarInsets) applyInsets()
    }

    private fun applyInsets() {
        val root = window.decorView.findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            // Find the view tagged "appbar" and pad its top with status bar height
            val appBar = root.findViewWithTag<View>("appbar")
            if (appBar != null) {
                appBar.setPadding(
                    appBar.paddingLeft,
                    bars.top,
                    appBar.paddingRight,
                    appBar.paddingBottom
                )
            }
            // Apply bottom inset to root so nav bar doesn't overlap bottom nav
            root.setPadding(bars.left, 0, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }
}
