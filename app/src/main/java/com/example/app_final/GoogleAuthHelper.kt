package com.example.app_final

import android.app.Activity
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

const val RC_GOOGLE_SIGN_IN = 9001

fun buildGoogleClient(activity: Activity): GoogleSignInClient {
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(activity.getString(R.string.default_web_client_id))
        .requestEmail()
        .build()
    return GoogleSignIn.getClient(activity, gso)
}

fun handleGoogleResult(
    data: Intent?,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    val task = GoogleSignIn.getSignedInAccountFromIntent(data)
    try {
        val account = task.getResult(Exception::class.java)
        val credential = GoogleAuthProvider.getCredential(account.idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                val user = result.user ?: return@addOnSuccessListener
                val isNew = result.additionalUserInfo?.isNewUser == true
                if (isNew) {
                    val userData = hashMapOf(
                        "name" to (user.displayName ?: "User"),
                        "email" to (user.email ?: ""),
                        "phone" to "",
                        "memberSince" to "2025",
                        "tasksDone" to 0,
                        "tasksPosted" to 0
                    )
                    db.collection("users").document(user.uid).set(userData)
                        .addOnSuccessListener { onSuccess() }
                } else {
                    onSuccess()
                }
            }
            .addOnFailureListener { onFailure(it.message ?: "Google sign-in failed") }
    } catch (e: Exception) {
        onFailure(e.message ?: "Google sign-in failed")
    }
}
