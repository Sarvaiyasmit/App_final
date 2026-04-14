package com.example.app_final

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : BaseActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val googleClient by lazy { buildGoogleClient(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Email/password registration
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            val name     = findViewById<EditText>(R.id.etFullName).text.toString().trim()
            val email    = findViewById<EditText>(R.id.etEmail).text.toString().trim()
            val phone    = findViewById<EditText>(R.id.etPhone).text.toString().trim()
            val password = findViewById<EditText>(R.id.etPassword).text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid ?: return@addOnSuccessListener
                    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
                    val userData = hashMapOf(
                        "name"        to name,
                        "email"       to email,
                        "phone"       to phone,
                        "memberSince" to year,
                        "tasksDone"   to 0,
                        "tasksPosted" to 0
                    )
                    db.collection("users").document(uid).set(userData)
                        .addOnSuccessListener {
                            startActivity(Intent(this, HomeActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Account created but profile save failed: ${it.message}", Toast.LENGTH_LONG).show()
                            startActivity(Intent(this, HomeActivity::class.java))
                            finish()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, it.message ?: "Registration failed", Toast.LENGTH_LONG).show()
                }
        }

        // Google Sign-Up
        findViewById<Button>(R.id.btnGoogle).setOnClickListener {
            startActivityForResult(googleClient.signInIntent, RC_GOOGLE_SIGN_IN)
        }

        findViewById<TextView>(R.id.tvSignIn).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_GOOGLE_SIGN_IN) {
            handleGoogleResult(data, auth, db,
                onSuccess = { startActivity(Intent(this, HomeActivity::class.java)); finish() },
                onFailure = { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
            )
        }
    }
}
