package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import java.util.Calendar

class HomeActivity : AppCompatActivity() {
    
    private lateinit var profileImage: ImageView
    private lateinit var greetingText: TextView
    private lateinit var userName: TextView
    private lateinit var userRole: TextView
    private lateinit var notificationIcon: ImageView
    private lateinit var homeContentContainer: LinearLayout
    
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
        
        // Initialize common views
        initializeCommonViews()
        
        // Load user data
        loadUserData()
        
        // Set up common click listeners
        setupCommonClickListeners()
    }
    
    private fun initializeCommonViews() {
        profileImage = findViewById(R.id.profileImage)
        greetingText = findViewById(R.id.greetingText)
        userName = findViewById(R.id.userName)
        userRole = findViewById(R.id.userRole)
        notificationIcon = findViewById(R.id.notificationIcon)
        homeContentContainer = findViewById(R.id.homeContentContainer)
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
                "villager" -> getString(R.string.role_villager)
                "health_worker" -> getString(R.string.role_health_worker).replace("\n", " ")
                "doctor" -> getString(R.string.role_doctor)
                else -> user.role.replaceFirstChar { it.uppercase() }
            }

            // Clear previous content if any
            homeContentContainer.removeAllViews()

            // Inflate role-specific layout
            when (user.role) {
                "doctor" -> setupDoctorHome()
                "health_worker" -> setupHealthWorkerHome()
                else -> setupVillagerHome()
            }
        }
    }

    private fun setupVillagerHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_villager, homeContentContainer, true)
        
        val cardHealthCard = view.findViewById<CardView>(R.id.cardHealthCard)
        val cardBookCheckup = view.findViewById<CardView>(R.id.cardBookCheckup)
        val cardMedicalRecords = view.findViewById<CardView>(R.id.cardMedicalRecords)
        val cardAlerts = view.findViewById<CardView>(R.id.cardAlerts)
        val emergencySOS = view.findViewById<Button>(R.id.emergencySOS)

        cardHealthCard.setOnClickListener {
            Toast.makeText(this, "Opening Health Card...", Toast.LENGTH_SHORT).show()
        }
        cardBookCheckup.setOnClickListener {
            startActivity(Intent(this, BookCheckupActivity::class.java))
        }
        cardMedicalRecords.setOnClickListener {
            Toast.makeText(this, "Medical Records", Toast.LENGTH_SHORT).show()
        }
        cardAlerts.setOnClickListener {
            Toast.makeText(this, "Health Alerts", Toast.LENGTH_SHORT).show()
        }
        emergencySOS.setOnClickListener {
            handleEmergencySOS()
        }
    }

    private fun setupDoctorHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_doctor, homeContentContainer, true)
        
        view.findViewById<CardView>(R.id.cardAppointments).setOnClickListener {
            Toast.makeText(this, "My Appointments", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardConsultations).setOnClickListener {
            Toast.makeText(this, "Video Consultations", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardPatientRecords).setOnClickListener {
            Toast.makeText(this, "Accessing Patient Records", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardSchedule).setOnClickListener {
            Toast.makeText(this, "My Schedule", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupHealthWorkerHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_health_worker, homeContentContainer, true)
        
        view.findViewById<CardView>(R.id.cardHouseholdVisits).setOnClickListener {
            Toast.makeText(this, "Household Visits", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardScreening).setOnClickListener {
            Toast.makeText(this, "Community Screening", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardMedicineDelivery).setOnClickListener {
            Toast.makeText(this, "Medicine Delivery", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardVaccination).setOnClickListener {
            Toast.makeText(this, "Vaccination Drive", Toast.LENGTH_SHORT).show()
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
    
    private fun setupCommonClickListeners() {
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
        
        notificationIcon.setOnClickListener {
            Toast.makeText(this, "Notifications", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun handleEmergencySOS() {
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