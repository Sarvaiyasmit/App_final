package com.example.app_final

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import com.google.firebase.auth.FirebaseAuth

class splash_screen : BaseActivity() {

    // Full-screen splash — no inset padding needed
    override val applySystemBarInsets: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // True full-screen: hide status bar and nav bar for splash
        @Suppress("DEPRECATION")
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        setContentView(R.layout.activity_splash_screen)

        Handler(Looper.getMainLooper()).postDelayed({
            val user = FirebaseAuth.getInstance().currentUser
            val dest = if (user != null) HomeActivity::class.java else RegisterActivity::class.java
            startActivity(Intent(this, dest))
            finish()
        }, 2000)
    }
}
