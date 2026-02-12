package com.example.healthsetu

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.NotificationAdapter
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.Notification
import com.example.healthsetu.models.NotificationType
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Notifications Activity
 * Displays all notifications for the current user
 * Requirements: 8 - Notifications Feature
 */
class NotificationsActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var chipGroup: ChipGroup
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateText: TextView
    
    private lateinit var notificationAdapter: NotificationAdapter
    private val allNotifications = mutableListOf<Notification>()
    private val displayedNotifications = mutableListOf<Notification>()
    
    private var currentFilter: NotificationType? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        initializeViews()
        setupToolbar()
        setupRecyclerView()
        setupFilterChips()
        loadNotifications()
    }

    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        chipGroup = findViewById(R.id.chipGroup)
        recyclerView = findViewById(R.id.notificationsRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyStateText = findViewById(R.id.emptyStateText)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Notifications"
    }

    private fun setupRecyclerView() {
        notificationAdapter = NotificationAdapter(
            onNotificationClick = { notification ->
                markAsRead(notification)
            }
        )
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@NotificationsActivity)
            adapter = notificationAdapter
        }
    }

    private fun setupFilterChips() {
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) {
                // No filter selected, show all
                currentFilter = null
            } else {
                val checkedId = checkedIds.first()
                currentFilter = when (checkedId) {
                    R.id.chipHealthAlert -> NotificationType.HEALTH_ALERT
                    R.id.chipAppointment -> NotificationType.APPOINTMENT
                    R.id.chipMedicine -> NotificationType.MEDICINE_REMINDER
                    R.id.chipVaccination -> NotificationType.VACCINATION_DUE
                    R.id.chipFollowUp -> NotificationType.FOLLOW_UP
                    else -> null
                }
            }
            filterNotifications()
        }
    }

    private fun loadNotifications() {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        showLoading(true)
        lifecycleScope.launch {
            try {
                android.util.Log.d("Notifications", "Loading notifications for user: $userId")
                
                val snapshot = FirebaseManager.getInstance()
                    .getCollection("notifications")
                    .whereEqualTo("userId", userId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get()
                    .await()

                android.util.Log.d("Notifications", "Query successful. Documents found: ${snapshot.size()}")
                
                val loadedNotifications = snapshot.toObjects(Notification::class.java)
                allNotifications.clear()
                allNotifications.addAll(loadedNotifications)
                
                android.util.Log.d("Notifications", "Loaded ${allNotifications.size} notifications")
                
                filterNotifications()
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                android.util.Log.e("Notifications", "Firestore error loading notifications", e)
                showErrorDialog(
                    "Failed to load notifications",
                    "Firestore error: ${e.message}\n\nPlease check your internet connection and try again."
                )
            } catch (e: Exception) {
                android.util.Log.e("Notifications", "Error loading notifications", e)
                showErrorDialog(
                    "Failed to load notifications",
                    "Error: ${e.message ?: "Unknown error occurred"}\n\nPlease try again."
                )
            } finally {
                showLoading(false)
            }
        }
    }
    
    private fun showErrorDialog(title: String, message: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Retry") { _, _ ->
                loadNotifications()
            }
            .setNegativeButton("Close") { _, _ ->
                finish()
            }
            .show()
    }

    private fun filterNotifications() {
        displayedNotifications.clear()
        
        if (currentFilter == null) {
            displayedNotifications.addAll(allNotifications)
        } else {
            displayedNotifications.addAll(
                allNotifications.filter { it.type == currentFilter }
            )
        }
        
        updateUI()
    }

    private fun markAsRead(notification: Notification) {
        if (notification.isRead) {
            // Already read, just handle click action
            handleNotificationAction(notification)
            return
        }
        
        lifecycleScope.launch {
            try {
                FirebaseManager.getInstance()
                    .getCollection("notifications")
                    .document(notification.id)
                    .update("isRead", true)
                    .await()
                
                // Update local list
                val index = allNotifications.indexOfFirst { it.id == notification.id }
                if (index != -1) {
                    allNotifications[index] = notification.copy(isRead = true)
                    filterNotifications()
                }
                
                handleNotificationAction(notification)
            } catch (e: Exception) {
                android.util.Log.e("Notifications", "Error marking notification as read", e)
                Toast.makeText(
                    this@NotificationsActivity,
                    "Error updating notification",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun handleNotificationAction(notification: Notification) {
        // Handle notification action based on actionUrl
        notification.actionUrl?.let { url ->
            // Parse URL and navigate to appropriate screen
            android.util.Log.d("Notifications", "Notification action URL: $url")
            // TODO: Implement navigation based on actionUrl
        }
    }

    private fun updateUI() {
        if (displayedNotifications.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyStateText.visibility = View.VISIBLE
            
            emptyStateText.text = if (currentFilter != null) {
                "No ${NotificationType.getDisplayName(currentFilter!!).lowercase()} notifications"
            } else {
                "No notifications"
            }
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyStateText.visibility = View.GONE
            notificationAdapter.updateNotifications(displayedNotifications)
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
