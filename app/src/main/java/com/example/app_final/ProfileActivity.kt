package com.example.app_final

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ProfileActivity : BaseActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var listenerReg: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val uid = auth.currentUser?.uid
        if (uid == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
            return
        }

        // Real-time listener so tasksDone / tasksPosted update instantly
        listenerReg = db.collection("users").document(uid)
            .addSnapshotListener { doc, error ->
                if (error != null || doc == null) return@addSnapshotListener

                if (!doc.exists()) {
                    // User registered before fix — create their missing Firestore doc
                    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
                    val authUser = auth.currentUser
                    val userData = hashMapOf(
                        "name"        to (authUser?.displayName ?: authUser?.email?.substringBefore("@") ?: "User"),
                        "email"       to (authUser?.email ?: ""),
                        "phone"       to "",
                        "memberSince" to year,
                        "tasksDone"   to 0,
                        "tasksPosted" to 0
                    )
                    db.collection("users").document(uid).set(userData)
                    return@addSnapshotListener
                }

                val name = doc.getString("name") ?: "User"
                findViewById<TextView>(R.id.tvProfileName).text = name
                findViewById<TextView>(R.id.tvProfileAvatar).text = name.firstOrNull()?.toString() ?: "?"
                findViewById<TextView>(R.id.tvProfileRole).text =
                    "Member Since ${doc.getString("memberSince") ?: "2025"}"
                findViewById<TextView>(R.id.tvTasksDone).text = "${doc.getLong("tasksDone") ?: 0}"
                findViewById<TextView>(R.id.tvTasksPosted).text = "${doc.getLong("tasksPosted") ?: 0}"
            }

        findViewById<TextView>(R.id.tvEditProfile).setOnClickListener { go(EditProfileActivity::class.java) }

        findViewById<TextView>(R.id.tvLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }

        findViewById<View>(R.id.navHome).setOnClickListener { go(HomeActivity::class.java) }
        findViewById<View>(R.id.navGigs).setOnClickListener { go(MyGigsActivity::class.java) }
        findViewById<View>(R.id.navPlus).setOnClickListener { go(PostGigActivity::class.java) }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerReg?.remove()
    }

    private fun go(cls: Class<*>) = startActivity(Intent(this, cls))
}
