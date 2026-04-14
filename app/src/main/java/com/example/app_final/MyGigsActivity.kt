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

class MyGigsActivity : BaseActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val gigList = mutableListOf<GigItem>()
    private lateinit var adapter: ArrayAdapter<GigItem>
    private var listenerReg: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_gigs)

        val listView = findViewById<ListView>(R.id.listMyGigs)
        adapter = gigAdapter(gigList)
        listView.adapter = adapter

        val uid = auth.currentUser?.uid ?: return

        listenerReg = db.collection("gigs")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("MyGigsActivity", "Firestore error: ${error.message}", error)
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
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

        // Long press → show full details + accepter's phone if accepted
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showGigDetails(gigList[position])
            true
        }

        findViewById<TextView>(R.id.tabAccepted).setOnClickListener { go(AcceptedGigsActivity::class.java) }
        findViewById<View>(R.id.navHome).setOnClickListener { go(HomeActivity::class.java) }
        findViewById<View>(R.id.navPlus).setOnClickListener { go(PostGigActivity::class.java) }
        findViewById<View>(R.id.navProfile).setOnClickListener { go(ProfileActivity::class.java) }
    }

    private fun showGigDetails(gig: GigItem) {
        val statusLabel = when (gig.acceptedBy.isNotBlank()) {
            true  -> "✅ Accepted"
            false -> "🟢 Open"
        }

        if (gig.acceptedBy.isNotBlank()) {
            // Fetch accepter's phone from users collection
            db.collection("users").document(gig.acceptedBy).get()
                .addOnSuccessListener { doc ->
                    val accepterName  = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Unknown"
                    val accepterPhone = doc.getString("phone")?.takeIf { it.isNotBlank() } ?: "Not provided"
                    val message = """
                        📋 ${gig.title}
                        
                        📝 Description:
                        ${gig.desc}
                        
                        🏷️ Category: ${gig.tag}
                        📍 Location: ${gig.location.ifBlank { "Not specified" }}
                        💰 Amount: ₹${gig.amount}
                        📌 Status: $statusLabel
                        
                        👤 Accepted by: $accepterName
                        📞 Phone: $accepterPhone
                    """.trimIndent()

                    AlertDialog.Builder(this)
                        .setTitle("Gig Details")
                        .setMessage(message)
                        .setPositiveButton("Close", null)
                        .show()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Could not load accepter details", Toast.LENGTH_SHORT).show()
                }
        } else {
            // Not yet accepted — just show gig info
            val message = """
                📋 ${gig.title}
                
                📝 Description:
                ${gig.desc}
                
                🏷️ Category: ${gig.tag}
                📍 Location: ${gig.location.ifBlank { "Not specified" }}
                💰 Amount: ₹${gig.amount}
                📌 Status: $statusLabel
                
                ⏳ Waiting for someone to accept
            """.trimIndent()

            AlertDialog.Builder(this)
                .setTitle("Gig Details")
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show()
        }
    }

    private fun gigAdapter(list: MutableList<GigItem>) =
        object : ArrayAdapter<GigItem>(this, R.layout.item_gig, list) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = convertView ?: layoutInflater.inflate(R.layout.item_gig, parent, false)
                val item = list[position]
                v.findViewById<TextView>(R.id.tvGigTitle).text = item.title
                v.findViewById<TextView>(R.id.tvGigDesc).text = item.desc
                v.findViewById<TextView>(R.id.tvGigTag).text = item.tag
                v.findViewById<TextView>(R.id.tvGigAmount).text = "₹${item.amount}"
                return v
            }
        }

    override fun onDestroy() {
        super.onDestroy()
        listenerReg?.remove()
    }

    private fun go(cls: Class<*>) = startActivity(Intent(this, cls))
}
