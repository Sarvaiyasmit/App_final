package com.example.app_final

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class HomeActivity : BaseActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val allGigs = mutableListOf<GigItem>()
    private val filteredGigs = mutableListOf<GigItem>()
    private lateinit var adapter: ArrayAdapter<GigItem>
    private var listenerReg: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val listView = findViewById<ListView>(R.id.listChats)
        val etSearch = findViewById<EditText>(R.id.etSearch)

        adapter = object : ArrayAdapter<GigItem>(this, R.layout.item_chat, filteredGigs) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = convertView ?: layoutInflater.inflate(R.layout.item_chat, parent, false)
                val item = filteredGigs[position]
                v.findViewById<TextView>(R.id.tvAvatar).text = item.userName.firstOrNull()?.toString() ?: "?"
                v.findViewById<TextView>(R.id.tvName).text = item.userName
                v.findViewById<TextView>(R.id.tvMessage).text = item.title
                v.findViewById<TextView>(R.id.tvTag).text = item.tag
                v.findViewById<TextView>(R.id.tvTime).text = "₹${item.amount}"
                return v
            }
        }
        listView.adapter = adapter

        // Search filter
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { applyFilter(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Short tap → accept gig
        listView.setOnItemClickListener { _, _, position, _ ->
            val gig = filteredGigs[position]
            val uid = auth.currentUser?.uid ?: return@setOnItemClickListener
            if (gig.userId == uid) {
                Toast.makeText(this, "You cannot accept your own gig", Toast.LENGTH_SHORT).show()
                return@setOnItemClickListener
            }
            AlertDialog.Builder(this)
                .setTitle(gig.title)
                .setMessage("Accept this gig for ₹${gig.amount}?\n\nLocation: ${gig.location}\n\n${gig.desc}")
                .setPositiveButton("Accept") { _, _ -> acceptGig(gig, uid) }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Long press → show full details + poster's phone number
        listView.setOnItemLongClickListener { _, _, position, _ ->
            val gig = filteredGigs[position]
            showGigDetails(gig)
            true
        }

        listenerReg = db.collection("gigs")
            .whereEqualTo("status", "open")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("HomeActivity", "Firestore error: ${error.message}", error)
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                allGigs.clear()
                snapshot?.documents?.forEach { doc ->
                    allGigs.add(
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
                applyFilter(etSearch.text.toString())
            }

        findViewById<View>(R.id.navGigs).setOnClickListener { go(MyGigsActivity::class.java) }
        findViewById<View>(R.id.navPlus).setOnClickListener { go(PostGigActivity::class.java) }
        findViewById<View>(R.id.navProfile).setOnClickListener { go(ProfileActivity::class.java) }
    }

    private fun showGigDetails(gig: GigItem) {
        // Fetch poster's phone from users collection
        db.collection("users").document(gig.userId).get()
            .addOnSuccessListener { doc ->
                val phone = doc.getString("phone")?.takeIf { it.isNotBlank() } ?: "Not provided"
                val message = """
                    📋 ${gig.title}
                    
                    📝 Description:
                    ${gig.desc}
                    
                    🏷️ Category: ${gig.tag}
                    📍 Location: ${gig.location.ifBlank { "Not specified" }}
                    💰 Amount: ₹${gig.amount}
                    
                    👤 Posted by: ${gig.userName}
                    📞 Phone: $phone
                """.trimIndent()

                AlertDialog.Builder(this)
                    .setTitle("Gig Details")
                    .setMessage(message)
                    .setPositiveButton("Accept") { _, _ ->
                        val uid = auth.currentUser?.uid ?: return@setPositiveButton
                        if (gig.userId == uid) {
                            Toast.makeText(this, "You cannot accept your own gig", Toast.LENGTH_SHORT).show()
                        } else {
                            acceptGig(gig, uid)
                        }
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Could not load poster details", Toast.LENGTH_SHORT).show()
            }
    }

    private fun applyFilter(query: String) {
        filteredGigs.clear()
        if (query.isBlank()) {
            filteredGigs.addAll(allGigs)
        } else {
            val q = query.lowercase()
            filteredGigs.addAll(allGigs.filter {
                it.title.lowercase().contains(q) ||
                it.tag.lowercase().contains(q) ||
                it.userName.lowercase().contains(q) ||
                it.location.lowercase().contains(q)
            })
        }
        adapter.notifyDataSetChanged()
    }

    private fun acceptGig(gig: GigItem, uid: String) {
        val gigRef  = db.collection("gigs").document(gig.id)
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(gigRef)
            if (snap.getString("status") != "open") throw Exception("This gig has already been accepted")
            tx.update(gigRef, mapOf("status" to "accepted", "acceptedBy" to uid))
            tx.update(userRef, "tasksDone", FieldValue.increment(1))
        }.addOnSuccessListener {
            Toast.makeText(this, "Gig accepted!", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener {
            Toast.makeText(this, it.message ?: "Failed to accept gig", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        listenerReg?.remove()
    }

    private fun go(cls: Class<*>) = startActivity(Intent(this, cls))
}
