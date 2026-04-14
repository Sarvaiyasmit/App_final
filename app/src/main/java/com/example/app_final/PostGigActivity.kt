package com.example.app_final

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class PostGigActivity : BaseActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_gig)

        findViewById<Button>(R.id.btnSubmit).setOnClickListener {
            val title    = findViewById<EditText>(R.id.etGigTitle).text.toString().trim()
            val desc     = findViewById<EditText>(R.id.etDescription).text.toString().trim()
            val tag      = findViewById<EditText>(R.id.etCategory).text.toString().trim()
            val location = findViewById<EditText>(R.id.etLocation).text.toString().trim()
            val amount   = findViewById<EditText>(R.id.etAmount).text.toString().trim()

            if (title.isEmpty() || desc.isEmpty() || tag.isEmpty() || amount.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val uid = auth.currentUser?.uid ?: run {
                Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            db.collection("users").document(uid).get()
                .addOnSuccessListener { userDoc ->
                    // Handle case where user doc doesn't exist (registered before fix)
                    val userName = if (userDoc.exists()) {
                        userDoc.getString("name") ?: "Unknown"
                    } else {
                        // Create missing user doc on the fly
                        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
                        val authUser = auth.currentUser
                        val fallbackData = hashMapOf(
                            "name"        to (authUser?.displayName ?: authUser?.email?.substringBefore("@") ?: "User"),
                            "email"       to (authUser?.email ?: ""),
                            "phone"       to "",
                            "memberSince" to year,
                            "tasksDone"   to 0,
                            "tasksPosted" to 0
                        )
                        db.collection("users").document(uid).set(fallbackData)
                        fallbackData["name"] as String
                    }
                    val gig = hashMapOf(
                        "title"      to title,
                        "desc"       to desc,
                        "tag"        to tag,
                        "location"   to location,
                        "amount"     to amount,
                        "userId"     to uid,
                        "userName"   to userName,
                        "status"     to "open",
                        "acceptedBy" to "",
                        "createdAt"  to FieldValue.serverTimestamp()
                    )
                    db.collection("gigs").add(gig)
                        .addOnSuccessListener {
                            db.collection("users").document(uid)
                                .update("tasksPosted", FieldValue.increment(1))
                            Toast.makeText(this, "Gig posted!", Toast.LENGTH_SHORT).show()
                            go(MyGigsActivity::class.java)
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Could not load user info: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }

        findViewById<View>(R.id.navHome).setOnClickListener { go(HomeActivity::class.java) }
        findViewById<View>(R.id.navGigs).setOnClickListener { go(MyGigsActivity::class.java) }
        findViewById<View>(R.id.navProfile).setOnClickListener { go(ProfileActivity::class.java) }
    }

    private fun go(cls: Class<*>) = startActivity(Intent(this, cls))
}
