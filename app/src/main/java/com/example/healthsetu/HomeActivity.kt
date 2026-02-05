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
        
        try {
            setContentView(R.layout.activity_home)
            
            // Check if user is logged in
            if (!FirebaseManager.getInstance().isUserLoggedIn()) {
                android.util.Log.w("HomeActivity", "User not logged in, redirecting to login")
                navigateToLogin()
                return
            }
            
            // Initialize common views
            initializeCommonViews()
            
            // Load user data
            loadUserData()
            
            // Setup back press handling
            setupBackPressHandling()
            
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error in onCreate", e)
            Toast.makeText(this, "Error loading home screen", Toast.LENGTH_SHORT).show()
            
            // Try to recover by navigating to login
            try {
                navigateToLogin()
            } catch (navError: Exception) {
                android.util.Log.e("HomeActivity", "Failed to navigate to login", navError)
                finish()
            }
        }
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
            android.util.Log.w("HomeActivity", "No user ID found")
            Toast.makeText(this, "User session expired", Toast.LENGTH_SHORT).show()
            navigateToLogin()
            return
        }
        
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                try {
                    if (document.exists()) {
                        currentUser = document.toObject(User::class.java)
                        if (currentUser != null) {
                            updateUI()
                        } else {
                            android.util.Log.e("HomeActivity", "Failed to parse user data")
                            Toast.makeText(this, "Error loading user data", Toast.LENGTH_SHORT).show()
                            navigateToLogin()
                        }
                    } else {
                        // Try fallback collection
                        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.USERS)
                            .document(userId)
                            .get()
                            .addOnSuccessListener { altDocument ->
                                try {
                                    if (altDocument.exists()) {
                                        currentUser = altDocument.toObject(User::class.java)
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
                                } catch (e: Exception) {
                                    android.util.Log.e("HomeActivity", "Error processing fallback user data", e)
                                    Toast.makeText(this, "Error loading user data", Toast.LENGTH_SHORT).show()
                                    navigateToLogin()
                                }
                            }
                            .addOnFailureListener { exception ->
                                android.util.Log.e("HomeActivity", "Fallback user data fetch failed", exception)
                                Toast.makeText(this, "Error loading data: ${exception.message}", Toast.LENGTH_SHORT).show()
                                navigateToLogin()
                            }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HomeActivity", "Error processing user data", e)
                    Toast.makeText(this, "Error loading user data", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeActivity", "User data fetch failed", exception)
                Toast.makeText(
                    this,
                    "Error loading data: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
                navigateToLogin()
            }
    }
    
    private fun updateUI() {
        try {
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
                android.util.Log.e("HomeActivity", "Current user is null in updateUI")
                Toast.makeText(this, "User data is missing", Toast.LENGTH_SHORT).show()
                navigateToLogin()
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error updating UI", e)
            Toast.makeText(this, "Error updating interface", Toast.LENGTH_SHORT).show()
            // Try to show a basic interface
            try {
                greetingText.text = "Welcome!"
                userName.text = "User"
                userRole.text = "Villager"
                setupVillagerHome()
            } catch (fallbackError: Exception) {
                android.util.Log.e("HomeActivity", "Fallback UI setup failed", fallbackError)
                navigateToLogin()
            }
        }
    }

    private fun setupVillagerHome() {
        try {
            android.util.Log.d("HomeActivity", "Setting up villager home")
            val view = LayoutInflater.from(this).inflate(R.layout.layout_home_villager, homeContentContainer, true)
            android.util.Log.d("HomeActivity", "Villager layout inflated successfully")

            val cardHealthCard = view.findViewById<CardView>(R.id.cardHealthCard)
            val cardBookCheckup = view.findViewById<CardView>(R.id.cardBookCheckup)
            val cardMedicalRecords = view.findViewById<CardView>(R.id.cardMedicalRecords)
            val cardAlerts = view.findViewById<CardView>(R.id.cardAlerts)
            val cardEmergency = view.findViewById<CardView>(R.id.cardEmergency)
            val emergencySOS = view.findViewById<ImageView>(R.id.emergencySOS)

            android.util.Log.d("HomeActivity", "Found views: cardHealthCard=${cardHealthCard != null}, cardBookCheckup=${cardBookCheckup != null}")

            cardHealthCard?.setOnClickListener {
                try {
                    android.util.Log.d("HomeActivity", "Health Card clicked, starting HealthCardActivity")
                    val intent = Intent(this, HealthCardActivity::class.java)
                    startActivity(intent)
                    android.util.Log.d("HomeActivity", "HealthCardActivity started successfully")
                } catch (e: Exception) {
                    android.util.Log.e("HomeActivity", "Error opening Health Card", e)
                    Toast.makeText(this, "Error opening Health Card: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            cardBookCheckup?.setOnClickListener {
                try {
                    android.util.Log.d("HomeActivity", "Book Checkup clicked, starting BookCheckupActivity")
                    val intent = Intent(this, BookCheckupActivity::class.java)
                    startActivity(intent)
                    android.util.Log.d("HomeActivity", "BookCheckupActivity started successfully")
                } catch (e: Exception) {
                    android.util.Log.e("HomeActivity", "Error opening Book Checkup", e)
                    Toast.makeText(this, "Error opening Book Checkup: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            cardMedicalRecords?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Medical Records clicked")
                Toast.makeText(this, "Medical Records feature coming soon", Toast.LENGTH_SHORT).show()
            }
            cardAlerts?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Health Alerts clicked")
                Toast.makeText(this, "Health Alerts feature coming soon", Toast.LENGTH_SHORT).show()
            }
            cardEmergency?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Emergency SOS clicked")
                handleEmergencySOS()
            }
            emergencySOS?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Emergency SOS image clicked")
                handleEmergencySOS()
            }
            
            android.util.Log.d("HomeActivity", "Villager home setup completed successfully")
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error setting up villager home", e)
            Toast.makeText(this, "Error loading villager interface: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupDoctorHome() {
        try {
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
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error setting up doctor home", e)
            Toast.makeText(this, "Error loading doctor interface", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupHealthWorkerHome() {
        try {
            android.util.Log.d("HomeActivity", "Setting up health worker home")
            val view = LayoutInflater.from(this).inflate(R.layout.layout_home_health_worker, homeContentContainer, true)
            android.util.Log.d("HomeActivity", "Health worker layout inflated successfully")

            val cardHouseholdVisits = view.findViewById<CardView>(R.id.cardHouseholdVisits)
            android.util.Log.d("HomeActivity", "Found cardHouseholdVisits: ${cardHouseholdVisits != null}")

            cardHouseholdVisits?.setOnClickListener {
                try {
                    android.util.Log.d("HomeActivity", "Household Visits clicked, starting HealthWorkerDashboardActivity")
                    // Open Health Worker Dashboard
                    val intent = Intent(this, HealthWorkerDashboardActivity::class.java)
                    startActivity(intent)
                    android.util.Log.d("HomeActivity", "HealthWorkerDashboardActivity started successfully")
                } catch (e: Exception) {
                    android.util.Log.e("HomeActivity", "Error opening Health Worker Dashboard", e)
                    Toast.makeText(this, "Error opening Dashboard: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            view.findViewById<CardView>(R.id.cardScreening)?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Community Screening clicked")
                Toast.makeText(this, "Community Screening feature coming soon", Toast.LENGTH_SHORT).show()
            }
            view.findViewById<CardView>(R.id.cardMedicineDelivery)?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Medicine Delivery clicked")
                Toast.makeText(this, "Medicine Delivery feature coming soon", Toast.LENGTH_SHORT).show()
            }
            view.findViewById<CardView>(R.id.cardVaccination)?.setOnClickListener {
                android.util.Log.d("HomeActivity", "Vaccination Drive clicked")
                Toast.makeText(this, "Vaccination Drive feature coming soon", Toast.LENGTH_SHORT).show()
            }
            
            android.util.Log.d("HomeActivity", "Health worker home setup completed successfully")
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error setting up health worker home", e)
            Toast.makeText(this, "Error loading health worker interface: ${e.message}", Toast.LENGTH_LONG).show()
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
    
    private var isNavigating = false
    
    private fun navigateToLogin() {
        if (isNavigating) {
            android.util.Log.w("HomeActivity", "Already navigating, skipping duplicate navigation")
            return
        }
        
        isNavigating = true
        try {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error navigating to login", e)
            isNavigating = false
            finish()
        }
    }
}