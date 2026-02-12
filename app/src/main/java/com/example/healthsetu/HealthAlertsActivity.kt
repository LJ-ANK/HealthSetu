package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.AlertCategory
import com.example.healthsetu.models.AlertSeverity
import com.example.healthsetu.models.HealthAlert
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class HealthAlertsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateView: View
    private lateinit var progressBar: View
    private lateinit var chipGroup: ChipGroup
    private lateinit var adapter: HealthAlertsAdapter
    private val allAlerts = mutableListOf<HealthAlert>()
    private val displayedAlerts = mutableListOf<HealthAlert>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_alerts)

        initializeViews()
        setupRecyclerView()
        loadAlerts()
    }

    private fun initializeViews() {
        recyclerView = findViewById(R.id.alertsRecyclerView)
        emptyStateView = findViewById(R.id.emptyStateView)
        progressBar = findViewById(R.id.progressBar)
        chipGroup = findViewById(R.id.filterChipGroup)

        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressed() }

        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            filterAlerts(checkedIds.firstOrNull())
        }
    }

    private fun setupRecyclerView() {
        adapter = HealthAlertsAdapter(displayedAlerts) { alert ->
            markAsRead(alert)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun loadAlerts() {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId == null) {
            android.util.Log.e("HealthAlerts", "User not logged in")
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        showLoading(true)
        lifecycleScope.launch {
            try {
                android.util.Log.d("HealthAlerts", "Loading health alerts for user: $userId")
                
                val snapshot = FirebaseManager.getInstance()
                    .getCollection("health_alerts")
                    .whereEqualTo("userId", userId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get()
                    .await()

                android.util.Log.d("HealthAlerts", "Query successful. Documents found: ${snapshot.size()}")
                
                val loadedAlerts = snapshot.toObjects(HealthAlert::class.java)
                allAlerts.clear()
                allAlerts.addAll(loadedAlerts)
                
                android.util.Log.d("HealthAlerts", "Loaded ${allAlerts.size} health alerts")
                
                withContext(Dispatchers.Main) {
                    filterAlerts(R.id.chipAll) // Default to All
                }

            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                android.util.Log.e("HealthAlerts", "Firestore error loading alerts", e)
                withContext(Dispatchers.Main) {
                    showErrorDialog(
                        "Failed to load health alerts",
                        "Firestore error: ${e.message}\n\nPlease check your internet connection and try again.",
                        canRetry = true
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthAlerts", "Error loading alerts", e)
                withContext(Dispatchers.Main) {
                    showErrorDialog(
                        "Failed to load health alerts",
                        "Error: ${e.message ?: "Unknown error occurred"}\n\nPlease try again.",
                        canRetry = true
                    )
                }
            } finally {
                showLoading(false)
            }
        }
    }
    
    private fun showErrorDialog(title: String, message: String, canRetry: Boolean) {
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
        
        if (canRetry) {
            builder.setPositiveButton("Retry") { _, _ ->
                loadAlerts()
            }
        }
        
        builder.show()
    }

    private fun filterAlerts(checkedId: Int?) {
        displayedAlerts.clear()
        when (checkedId) {
            R.id.chipCritical -> displayedAlerts.addAll(allAlerts.filter { it.severity == AlertSeverity.CRITICAL })
            R.id.chipUnread -> displayedAlerts.addAll(allAlerts.filter { !it.isRead })
            else -> displayedAlerts.addAll(allAlerts) // Default All
        }
        updateUI()
    }

    private fun updateUI() {
        if (displayedAlerts.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyStateView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyStateView.visibility = View.GONE
            adapter.notifyDataSetChanged()
        }
    }

    private fun markAsRead(alert: HealthAlert) {
        if (alert.isRead) return

        lifecycleScope.launch {
            try {
                FirebaseManager.getInstance()
                    .getCollection("health_alerts")
                    .document(alert.id)
                    .update("isRead", true)
                    .await()

                // Update local list
                val index = allAlerts.indexOfFirst { it.id == alert.id }
                if (index != -1) {
                    allAlerts[index].isRead = true
                    adapter.notifyDataSetChanged()
                }
                
                // If filtering by unread, refresh list
                if (chipGroup.checkedChipId == R.id.chipUnread) {
                    filterAlerts(R.id.chipUnread)
                }

                // If action URL exists, navigate
                if (!alert.actionUrl.isNullOrEmpty()) {
                    // Logic to handle navigation based on actionUrl
                    // For now, simpler implementation
                    Toast.makeText(this@HealthAlertsActivity, "Opening details...", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                // Ignore error for now, UI updated optimistically would be better but simple is fine
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    // Adapter
    class HealthAlertsAdapter(
        private val alerts: List<HealthAlert>,
        private val onClick: (HealthAlert) -> Unit
    ) : RecyclerView.Adapter<HealthAlertsAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val titleText: TextView = view.findViewById(R.id.alertTitle)
            val messageText: TextView = view.findViewById(R.id.alertMessage)
            val dateText: TextView = view.findViewById(R.id.alertDate)
            val icon: ImageView = view.findViewById(R.id.alertIcon)
            val statusDot: View = view.findViewById(R.id.unreadDot)
            val card: MaterialCardView = view.findViewById(R.id.alertCard)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_health_alert, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val alert = alerts[position]
            holder.titleText.text = alert.title
            holder.messageText.text = alert.message
            
            holder.dateText.text = if (alert.createdAt != null) {
                SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(alert.createdAt.toDate())
            } else "Just now"

            holder.statusDot.visibility = if (!alert.isRead) View.VISIBLE else View.GONE

            // Style based on severity
            val context = holder.itemView.context
            when (alert.severity) {
                AlertSeverity.CRITICAL -> {
                    holder.icon.setImageResource(R.drawable.ic_warning)
                    holder.icon.setColorFilter(ContextCompat.getColor(context, R.color.accent_red))
                    holder.card.strokeColor = ContextCompat.getColor(context, R.color.accent_red)
                    holder.card.strokeWidth = 2
                }
                AlertSeverity.WARNING -> {
                    holder.icon.setImageResource(R.drawable.ic_warning)
                    holder.icon.setColorFilter(ContextCompat.getColor(context, R.color.warning_orange))
                    holder.card.strokeWidth = 0
                }
                else -> {
                    holder.icon.setImageResource(R.drawable.ic_medical_record) // using generic icon
                    holder.icon.setColorFilter(ContextCompat.getColor(context, R.color.primary))
                    holder.card.strokeWidth = 0
                }
            }

            holder.itemView.setOnClickListener { onClick(alert) }
        }

        override fun getItemCount() = alerts.size
    }
}
