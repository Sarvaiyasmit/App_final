package com.example.app_final

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfileActivity : BaseActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        val uid = auth.currentUser?.uid
        val etEmail = findViewById<EditText>(R.id.etEmail)

        // Email is read-only — changing email requires Firebase re-authentication
        etEmail.isEnabled = false
        etEmail.alpha = 0.5f

        if (uid != null) {
            db.collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    findViewById<EditText>(R.id.etUsername).setText(doc.getString("name") ?: "")
                    etEmail.setText(doc.getString("email") ?: "")
                    findViewById<EditText>(R.id.etMobile).setText(doc.getString("phone") ?: "")
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
                }
        }

        findViewById<TextView>(R.id.btnClose).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnUpdate).setOnClickListener {
            val name  = findViewById<EditText>(R.id.etUsername).text.toString().trim()
            val phone = findViewById<EditText>(R.id.etMobile).text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (uid != null) {
                db.collection("users").document(uid)
                    .update("name", name, "phone", phone)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }
}
