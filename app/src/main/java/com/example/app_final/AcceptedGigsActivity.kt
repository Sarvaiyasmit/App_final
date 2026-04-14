package com.example.app_final

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AcceptedGigsActivity : BaseActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val gigList = mutableListOf<GigItem>()
    private lateinit var adapter: ArrayAdapter<GigItem>
    private var listenerReg: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_accepted_gigs)

        val listView = findViewById<ListView>(R.id.listAcceptedGigs)
        adapter = object : ArrayAdapter<GigItem>(this, R.layout.item_gig, gigList) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = convertView ?: layoutInflater.inflate(R.layout.item_gig, parent, false)
                val item = gigList[position]
                v.findViewById<TextView>(R.id.tvGigTitle).text = item.title
                v.findViewById<TextView>(R.id.tvGigDesc).text = item.desc
                v.findViewById<TextView>(R.id.tvGigTag).text = item.tag
                v.findViewById<TextView>(R.id.tvGigAmount).text = "₹${item.amount}"
                return v
            }
        }
        listView.adapter = adapter

        val uid = auth.currentUser?.uid ?: return

        listenerReg = db.collection("gigs")
            .whereEqualTo("acceptedBy", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("AcceptedGigs", "Firestore error: ${error.message}", error)
                    return@addSnapshotListener
                }
                gigList.clear()
                snapshot?.documents?.forEach { doc ->
                    gigList.add(
                        GigItem(
                            id         = doc.id,
                            title      = doc.getString("title") ?: "",
                            desc       = doc.getString("desc") ?: "",
                            tag        = doc.getString("tag") ?: "",
                            amount     = doc.getString("amount") ?: "",
                            location   = doc.getString("location") ?: "",
                            userId     = doc.getString("userId") ?: "",
                            userName   = doc.getString("userName") ?: "",
                            acceptedBy = doc.getString("acceptedBy") ?: ""
                        )
                    )
                }
                adapter.notifyDataSetChanged()
            }

        // Long press → show full details + poster's phone
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showGigDetails(gigList[position])
            true
        }

        findViewById<TextView>(R.id.btnClose).setOnClickListener { finish() }
        findViewById<View>(R.id.navHome).setOnClickListener { go(HomeActivity::class.java) }
        findViewById<View>(R.id.navPlus).setOnClickListener { go(PostGigActivity::class.java) }
        findViewById<View>(R.id.navProfile).setOnClickListener { go(ProfileActivity::class.java) }
    }

    private fun showGigDetails(gig: GigItem) {
        // Fetch poster's phone from users collection
        db.collection("users").document(gig.userId).get()
            .addOnSuccessListener { doc ->
                val posterPhone = doc.getString("phone")?.takeIf { it.isNotBlank() } ?: "Not provided"
                val message = """
                    📋 ${gig.title}
                    
                    📝 Description:
                    ${gig.desc}
                    
                    🏷️ Category: ${gig.tag}
                    📍 Location: ${gig.location.ifBlank { "Not specified" }}
                    💰 Amount: ₹${gig.amount}
                    
                    👤 Posted by: ${gig.userName}
                    📞 Phone: $posterPhone
                """.trimIndent()

                AlertDialog.Builder(this)
                    .setTitle("Gig Details")
                    .setMessage(message)
                    .setPositiveButton("Close", null)
                    .show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Could not load poster details", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerReg?.remove()
    }

    private fun go(cls: Class<*>) = startActivity(Intent(this, cls))
}
