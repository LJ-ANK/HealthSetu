package com.example.healthsetu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.SimpleEmergency
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class EmergencyManagementActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var filterSpinner: Spinner
    
    private lateinit var adapter: EmergencyAdapter
    private var allEmergencies = mutableListOf<SimpleEmergency>()
    private var filteredEmergencies = mutableListOf<SimpleEmergency>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_management)
        
        supportActionBar?.title = "Emergency Management"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        initViews()
        setupRecyclerView()
        setupFilter()
        loadEmergencies()
    }
    
    private fun initViews() {
        recyclerView = findViewById(R.id.emergencyRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyText = findViewById(R.id.emptyText)
        filterSpinner = findViewById(R.id.filterSpinner)
    }
    
    private fun setupRecyclerView() {
        adapter = EmergencyAdapter(
            onCallClick = { emergency ->
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:${emergency.villagerPhone}")
                startActivity(intent)
            },
            onMarkVisitedClick = { emergency ->
                markAsVisited(emergency)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }
    
    private fun setupFilter() {
        val filters = arrayOf("All", "Pending", "Visited")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filters)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        filterSpinner.adapter = spinnerAdapter
        
        filterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilter(filters[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
    
    private fun loadEmergencies() {
        progressBar.visibility = View.VISIBLE
        
        FirebaseManager.getInstance().firestore.collection("simple_emergencies")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                progressBar.visibility = View.GONE
                
                if (error != null) {
                    Toast.makeText(this, "Error loading emergencies: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                
                allEmergencies.clear()
                snapshots?.documents?.forEach { doc ->
                    val emergency = doc.toObject(SimpleEmergency::class.java)
                    if (emergency != null) {
                        allEmergencies.add(emergency.copy(id = doc.id))
                    }
                }
                
                applyFilter("All") // Default filter
            }
    }
    
    private fun applyFilter(filter: String) {
        filteredEmergencies.clear()
        
        when (filter) {
            "All" -> filteredEmergencies.addAll(allEmergencies)
            "Pending" -> filteredEmergencies.addAll(allEmergencies.filter { it.status == "pending" })
            "Visited" -> filteredEmergencies.addAll(allEmergencies.filter { it.status == "visited" })
        }
        
        adapter.updateEmergencies(filteredEmergencies)
        
        if (filteredEmergencies.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            emptyText.text = "No $filter emergencies found"
            recyclerView.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }
    
    private fun markAsVisited(emergency: SimpleEmergency) {
        val currentUserId = FirebaseManager.getInstance().getCurrentUserId()
        
        FirebaseManager.getInstance().firestore.collection("simple_emergencies")
            .document(emergency.id)
            .update(
                mapOf(
                    "status" to "visited",
                    "healthWorkerId" to currentUserId,
                    "healthWorkerName" to "Health Worker",
                    "visitedAt" to Timestamp.now()
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Marked as visited!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}

class EmergencyAdapter(
    private val onCallClick: (SimpleEmergency) -> Unit,
    private val onMarkVisitedClick: (SimpleEmergency) -> Unit
) : RecyclerView.Adapter<EmergencyAdapter.ViewHolder>() {
    
    private var emergencies = listOf<SimpleEmergency>()
    
    fun updateEmergencies(newEmergencies: List<SimpleEmergency>) {
        emergencies = newEmergencies
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_emergency, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(emergencies[position])
    }
    
    override fun getItemCount() = emergencies.size
    
    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.villagerName)
        private val phoneText: TextView = itemView.findViewById(R.id.villagerPhone)
        private val addressText: TextView = itemView.findViewById(R.id.villagerAddress)
        private val timeText: TextView = itemView.findViewById(R.id.emergencyTime)
        private val statusText: TextView = itemView.findViewById(R.id.emergencyStatus)
        private val callButton: Button = itemView.findViewById(R.id.callButton)
        private val visitedButton: Button = itemView.findViewById(R.id.visitedButton)
        
        fun bind(emergency: SimpleEmergency) {
            nameText.text = emergency.villagerName
            phoneText.text = emergency.villagerPhone
            addressText.text = emergency.villagerAddress
            
            val timeFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            timeText.text = timeFormat.format(emergency.timestamp.toDate())
            
            statusText.text = emergency.status.uppercase()
            statusText.setTextColor(
                if (emergency.status == "pending") 
                    android.graphics.Color.RED 
                else 
                    android.graphics.Color.GREEN
            )
            
            callButton.setOnClickListener { onCallClick(emergency) }
            
            if (emergency.status == "pending") {
                visitedButton.visibility = View.VISIBLE
                visitedButton.setOnClickListener { onMarkVisitedClick(emergency) }
            } else {
                visitedButton.visibility = View.GONE
            }
        }
    }
}