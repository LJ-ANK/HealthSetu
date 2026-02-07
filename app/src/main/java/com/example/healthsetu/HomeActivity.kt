package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.example.healthsetu.models.GeoLocation
import com.example.healthsetu.models.Emergency
import com.google.firebase.Timestamp
import java.util.Calendar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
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
        if (!FirebaseManager.getInstance().isUserLoggedIn()) {
            navigateToLogin()
            return
        }
        
        // Initialize common views
        initializeCommonViews()
        
        // Load user data
        loadUserData()
        
        // Setup back press handling
        setupBackPressHandling()
    }
    
    private fun setupBackPressHandling() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                androidx.appcompat.app.AlertDialog.Builder(this@HomeActivity)
                    .setTitle("Exit App")
                    .setMessage("Do you want to exit HealthSetu?")
                    .setPositiveButton("Yes") { _, _ ->
                        finish()
                    }
                    .setNegativeButton("No", null)
                    .show()
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
        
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
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId == null) {
            Toast.makeText(this, "User session expired", Toast.LENGTH_SHORT).show()
            navigateToLogin()
            return
        }
        
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    if (currentUser != null) {
                        updateUI()
                    } else {
                        Toast.makeText(this, "Error loading user data", Toast.LENGTH_SHORT).show()
                        navigateToLogin()
                    }
                } else {
                    Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error loading data: ${exception.message}", Toast.LENGTH_SHORT).show()
                navigateToLogin()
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
        } ?: run {
            Toast.makeText(this, "User data is missing", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }

    private fun setupVillagerHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_villager, homeContentContainer, true)

        view.findViewById<CardView>(R.id.cardHealthCard)?.setOnClickListener {
            startActivity(Intent(this, HealthCardActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardBookCheckup)?.setOnClickListener {
            startActivity(Intent(this, BookCheckupActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardMedicalRecords)?.setOnClickListener {
            Toast.makeText(this, "Medical Records feature coming soon", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardAlerts)?.setOnClickListener {
            Toast.makeText(this, "Health Alerts feature coming soon", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardEmergency)?.setOnClickListener {
            startActivity(Intent(this, EmergencyResponseActivity::class.java))
        }
        view.findViewById<ImageView>(R.id.emergencySOS)?.setOnClickListener {
            startActivity(Intent(this, EmergencyResponseActivity::class.java))
        }
    }

    private fun setupDoctorHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_doctor, homeContentContainer, true)

        view.findViewById<CardView>(R.id.cardAppointments)?.setOnClickListener {
            Toast.makeText(this, "My Appointments", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardConsultations)?.setOnClickListener {
            Toast.makeText(this, "Video Consultations", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardPatientRecords)?.setOnClickListener {
            Toast.makeText(this, "Accessing Patient Records", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardSchedule)?.setOnClickListener {
            Toast.makeText(this, "My Schedule", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupHealthWorkerHome() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_home_health_worker, homeContentContainer, true)

        view.findViewById<CardView>(R.id.cardHouseholdVisits)?.setOnClickListener {
            startActivity(Intent(this, HealthWorkerDashboardActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardScreening)?.setOnClickListener {
            Toast.makeText(this, "Community Screening feature coming soon", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardMedicineDelivery)?.setOnClickListener {
            Toast.makeText(this, "Medicine Delivery feature coming soon", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<CardView>(R.id.cardVaccination)?.setOnClickListener {
            Toast.makeText(this, "Vaccination Drive feature coming soon", Toast.LENGTH_SHORT).show()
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
                            FirebaseManager.getInstance().signOut()
                            navigateToLogin()
                        }
                    }
                }
                .show()
            // TODO: Navigate to profile
        }

        notificationIcon.setOnClickListener {
            Toast.makeText(this, "Notifications", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to notifications
        }
    }
    
    private fun handleEmergencySOS() {
        // Check permissions first
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION),
                1001
            )
            return
        }

        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("SEND EMERGENCY SOS?")
            .setMessage("This will alert nearby health workers and your emergency contacts with your current location.")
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
        Toast.makeText(this, "Getting location...", Toast.LENGTH_SHORT).show()

        val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)

        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                createEmergencyAlert(location)
            }.addOnFailureListener {
                // Failed to get location, send alert anyway with null location
                createEmergencyAlert(null)
            }
        } catch (e: SecurityException) {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createEmergencyAlert(location: android.location.Location?) {
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return
        val userName = currentUser?.name ?: "Unknown"
        val userPhone = currentUser?.phone ?: ""

        val geoLocation = if (location != null) {
            GeoLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.accuracy
            )
        } else null

        val emergency = Emergency(
            userId = userId,
            userName = userName,
            userPhone = userPhone,
            location = geoLocation,
            timestamp = Timestamp.now(),
            status = "active"
        )

        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.EMERGENCIES)
            .add(emergency)
            .addOnSuccessListener {
                Toast.makeText(this, "🚨 SOS SENT SUCCESSFULLY! 🚨\nHelp is being notified.", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to send SOS: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                handleEmergencySOS()
            } else {
                Toast.makeText(this, "Location permission needed for SOS", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun navigateToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}