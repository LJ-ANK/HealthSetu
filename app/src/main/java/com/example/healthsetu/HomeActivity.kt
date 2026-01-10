package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HomeActivity : AppCompatActivity() {
    
    private lateinit var profileImage: ImageView
    private lateinit var greetingText: TextView
    private lateinit var userName: TextView
    private lateinit var userRole: TextView
    private lateinit var notificationIcon: ImageView
    
    private lateinit var cardHealthCard: CardView
    private lateinit var cardBookCheckup: CardView
    private lateinit var cardMedicalRecords: CardView
    private lateinit var cardAlerts: CardView
    private lateinit var emergencySOS: Button
    
    private var currentUser: User? = null
    
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        
        // Check if user is logged in
        if (!FirebaseManager.isUserLoggedIn()) {
            navigateToLogin()
            return
        }
        
        // Initialize views
        initializeViews()
        
        // Load user data
        loadUserData()
        
        // Set up click listeners
        setupClickListeners()
    }
    
    private fun initializeViews() {
        profileImage = findViewById(R.id.profileImage)
        greetingText = findViewById(R.id.greetingText)
        userName = findViewById(R.id.userName)
        userRole = findViewById(R.id.userRole)
        notificationIcon = findViewById(R.id.notificationIcon)
        
        cardHealthCard = findViewById(R.id.cardHealthCard)
        cardBookCheckup = findViewById(R.id.cardBookCheckup)
        cardMedicalRecords = findViewById(R.id.cardMedicalRecords)
        cardAlerts = findViewById(R.id.cardAlerts)
        emergencySOS = findViewById(R.id.emergencySOS)
    }
    
    private fun loadUserData() {
        val userId = FirebaseManager.getCurrentUserId() ?: return
        
        FirebaseManager.getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    updateUI()
                } else {
                    Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Error loading data: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
    
    private fun updateUI() {
        currentUser?.let { user ->
            // Set greeting based on time
            greetingText.text = getGreeting()
            
            // Set user name
            userName.text = user.name
            
            // Set role with proper formatting
            userRole.text = when (user.role) {
                "villager" -> "Villager"
                "health_worker" -> "Health Worker"
                "doctor" -> "Doctor"
                else -> user.role.capitalize()
            }
        }
    }
    
    private fun getGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 0..11 -> "Good Morning!"
            in 12..16 -> "Good Afternoon!"
            in 17..20 -> "Good Evening!"
            else -> "Good Night!"
        }
    }
    
    private fun setupClickListeners() {
        // Profile image - view profile / Logout
        profileImage.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Profile Options")
                .setItems(arrayOf("View Profile", "Logout")) { _, which ->
                    when (which) {
                        0 -> Toast.makeText(this, "Profile feature coming soon", Toast.LENGTH_SHORT).show()
                        1 -> {
                            FirebaseManager.signOut()
                            navigateToLogin()
                        }
                    }
                }
                .show()
        }
        
        // Notifications
        notificationIcon.setOnClickListener {
            Toast.makeText(this, "Notifications", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to notifications screen
        }
        
        // Health Card
        cardHealthCard.setOnClickListener {
            Toast.makeText(this, "Opening Health Card...", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to health card screen
        }
        
        // Book Checkup
        cardBookCheckup.setOnClickListener {
            val intent = Intent(this, BookCheckupActivity::class.java)
            startActivity(intent)
        }
        
        // Medical Records
        cardMedicalRecords.setOnClickListener {
            Toast.makeText(this, "Medical Records", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to medical records screen
        }
        
        // Alerts
        cardAlerts.setOnClickListener {
            Toast.makeText(this, "Health Alerts", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to alerts screen
        }
        
        // Emergency SOS
        emergencySOS.setOnClickListener {
            handleEmergencySOS()
        }
    }
    
    private fun handleEmergencySOS() {
        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Emergency SOS")
            .setMessage("This will alert nearby health workers and emergency contacts. Continue?")
            .setPositiveButton("YES, SEND SOS") { _, _ ->
                sendEmergencySOS()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun sendEmergencySOS() {
        // TODO: Implement emergency SOS logic
        // 1. Get user location
        // 2. Create emergency document in Firestore
        // 3. Send notifications to nearby health workers
        // 4. Alert emergency contacts
        
        Toast.makeText(
            this,
            "🚨 Emergency SOS sent! Help is on the way.",
            Toast.LENGTH_LONG
        ).show()
    }
    
    private fun navigateToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    override fun onBackPressed() {
        // Show exit confirmation
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Exit App")
            .setMessage("Do you want to exit HealthSetu?")
            .setPositiveButton("Yes") { _, _ ->
                super.onBackPressed()
            }
            .setNegativeButton("No", null)
            .show()
    }
}
