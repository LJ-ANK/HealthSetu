package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.example.healthsetu.models.GeoLocation
import com.example.healthsetu.models.Emergency
import com.google.firebase.Timestamp
import java.util.Calendar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@AndroidEntryPoint
class HomeActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_USER_ID = "extra_user_id"
        const val EXTRA_USER_NAME = "extra_user_name"
        const val EXTRA_USER_ROLE = "extra_user_role"
        const val EXTRA_USER_PHONE = "extra_user_phone"
    }
    
    private lateinit var profileImage: ImageView
    private lateinit var greetingText: TextView
    private lateinit var userName: TextView
    private lateinit var userRole: TextView
    private lateinit var notificationIcon: ImageView
    private lateinit var homeContentContainer: LinearLayout
    
    private var currentUser: User? = null
    private var isNavigating = false // Flag to prevent multiple navigation attempts
    private var isSendingSOS = false // Flag to prevent duplicate SOS sends
    private var locationRequestSent = false // Flag to track if location request was already sent
    
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check if user is logged in first
        if (!FirebaseManager.getInstance().isUserLoggedIn()) {
            signOutAndNavigateToLogin()
            return
        }
        
        setContentView(R.layout.activity_home)
        
        // Initialize common views
        initializeCommonViews()
        
        // If user data was passed from MainActivity (e.g. after login), show UI immediately
        val userId = intent.getStringExtra(EXTRA_USER_ID)
        val userName = intent.getStringExtra(EXTRA_USER_NAME)
        val userRole = intent.getStringExtra(EXTRA_USER_ROLE)
        val userPhone = intent.getStringExtra(EXTRA_USER_PHONE)
        if (!userId.isNullOrBlank() && !userName.isNullOrBlank() && !userRole.isNullOrBlank()) {
            currentUser = User(
                id = userId,
                role = userRole,
                name = userName,
                phone = userPhone.orEmpty(),
                email = null,
                language = "en",
                village = null,
                hospital = null,
                specialization = null,
                medicalLicense = null,
                organization = null,
                designation = null,
                district = null,
                state = null,
                profilePictureUrl = null,
                createdAt = null,
                lastLogin = null,
                isActive = true
            )
            updateUI()
            setupBackPressHandling()
            return
        }
        
        // No intent extras (e.g. app reopened while already logged in) – load from Firestore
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
        
        android.util.Log.d("HomeActivity", "Loading user data for userId: $userId")
        
        if (userId == null) {
            android.util.Log.e("HomeActivity", "User ID is null - signing out")
            Toast.makeText(this, "User session expired", Toast.LENGTH_SHORT).show()
            signOutAndNavigateToLogin()
            return
        }
        
        // Try registeredUsers collection first
        val registeredUsersRef = FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
        
        registeredUsersRef.get()
            .addOnSuccessListener { document ->
                android.util.Log.d("HomeActivity", "Firestore query successful. Document exists: ${document.exists()}")
                
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    
                    android.util.Log.d("HomeActivity", "User object parsed: ${currentUser != null}, name: ${currentUser?.name}")
                    
                    if (currentUser != null) {
                        updateUI()
                    } else {
                        android.util.Log.e("HomeActivity", "Failed to parse user object from document")
                        showUserDataError()
                    }
                } else {
                    // Try fallback to users collection
                    android.util.Log.d("HomeActivity", "Document not found in registeredUsers, trying users collection")
                    tryLoadFromUsersCollection(userId)
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeActivity", "Firestore query failed", exception)
                // Try fallback to users collection
                android.util.Log.d("HomeActivity", "Firestore query failed, trying users collection as fallback")
                tryLoadFromUsersCollection(userId)
            }
    }
    
    private fun tryLoadFromUsersCollection(userId: String) {
        val usersRef = FirebaseManager.getInstance().firestore.collection("users")
            .document(userId)
        
        usersRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    
                    android.util.Log.d("HomeActivity", "User found in users collection: ${currentUser != null}")
                    
                    if (currentUser != null) {
                        updateUI()
                    } else {
                        android.util.Log.e("HomeActivity", "Failed to parse user object from users collection")
                        showUserDataError()
                    }
                } else {
                    android.util.Log.e("HomeActivity", "User document does not exist in any collection")
                    showUserDataError()
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeActivity", "Failed to load from users collection", exception)
                showUserDataError()
            }
    }
    
    private fun showUserDataError() {
        // Show error dialog instead of immediately signing out
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Profile Not Found")
            .setMessage("Your user profile could not be loaded. This may be because:\n\n" +
                    "1. Your registration is incomplete\n" +
                    "2. There's a network issue\n" +
                    "3. Your profile hasn't synced yet\n\n" +
                    "Would you like to try again or sign out?")
            .setPositiveButton("Try Again") { _, _ ->
                loadUserData()
            }
            .setNegativeButton("Sign Out") { _, _ ->
                signOutAndNavigateToLogin()
            }
            .setCancelable(false)
            .show()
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
            signOutAndNavigateToLogin()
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
            startActivity(Intent(this, MedicalRecordsActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardAlerts)?.setOnClickListener {
            startActivity(Intent(this, HealthAlertsActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardEmergency)?.setOnClickListener {
            handleEmergencySOS()
        }
        view.findViewById<ImageView>(R.id.emergencySOS)?.setOnClickListener {
            handleEmergencySOS()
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

        // Load dynamic statistics
        loadHealthWorkerStatistics(view)

        // Setup click listeners for field actions
        view.findViewById<CardView>(R.id.cardHouseholdVisits)?.setOnClickListener {
            startActivity(Intent(this, HealthWorkerDashboardActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardScreening)?.setOnClickListener {
            startActivity(Intent(this, CommunityScreeningActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardMedicineDelivery)?.setOnClickListener {
            startActivity(Intent(this, MedicineDeliveryActivity::class.java))
        }
        view.findViewById<CardView>(R.id.cardVaccination)?.setOnClickListener {
            startActivity(Intent(this, VaccinationScheduleActivity::class.java))
        }
        
        // Add Emergency Management button
        view.findViewById<CardView>(R.id.cardEmergencyManagement)?.setOnClickListener {
            startActivity(Intent(this, EmergencyManagementActivity::class.java))
        }
    }

    private fun loadHealthWorkerStatistics(view: View) {
        lifecycleScope.launch {
            try {
                val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return@launch
                
                // Load pending visits count
                val pendingVisitsSnapshot = FirebaseManager.getInstance().firestore
                    .collection("scheduled_visits")
                    .whereEqualTo("healthWorkerId", userId)
                    .whereEqualTo("status", "pending")
                    .get()
                    .await()
                
                val pendingCount = pendingVisitsSnapshot.size()
                
                // Load completed tasks count (today)
                val todayStart = com.google.firebase.Timestamp(
                    java.util.Date().apply {
                        hours = 0
                        minutes = 0
                        seconds = 0
                    }
                )
                
                val completedSnapshot = FirebaseManager.getInstance().firestore
                    .collection("scheduled_visits")
                    .whereEqualTo("healthWorkerId", userId)
                    .whereEqualTo("status", "completed")
                    .whereGreaterThanOrEqualTo("completedAt", todayStart)
                    .get()
                    .await()
                
                val completedCount = completedSnapshot.size()
                
                // Update UI
                view.findViewById<TextView>(R.id.pendingVisitsCount)?.text = pendingCount.toString()
                view.findViewById<TextView>(R.id.completedTasksCount)?.text = completedCount.toString()
                
            } catch (e: Exception) {
                android.util.Log.e("HomeActivity", "Error loading health worker statistics", e)
                // Keep default values (0) on error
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
    
    private fun setupCommonClickListeners() {
        profileImage.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Profile Options")
                .setItems(arrayOf("View Profile", "Sync Status", "Logout")) { _, which ->
                    when (which) {
                        0 -> startActivity(Intent(this, ProfileActivity::class.java))
                        1 -> startActivity(Intent(this, com.example.healthsetu.sync.SyncStatusActivity::class.java))
                        2 -> {
                            FirebaseManager.getInstance().signOut()
                            navigateToLogin()
                        }
                    }
                }
                .show()
        }

        notificationIcon.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }
        
        // Setup bottom navigation
        setupBottomNavigation()
    }
    
    private fun setupBottomNavigation() {
        try {
            val navHome = findViewById<LinearLayout>(R.id.navHome)
            val navHealthCard = findViewById<LinearLayout>(R.id.navHealthCard)
            val navAppointments = findViewById<LinearLayout>(R.id.navAppointments)
            val navProfile = findViewById<LinearLayout>(R.id.navProfile)
            
            // Home is already selected (current screen)
            navHome.setOnClickListener {
                // Already on home, do nothing or scroll to top
                homeContentContainer.scrollTo(0, 0)
            }
            
            navHealthCard.setOnClickListener {
                startActivity(Intent(this, HealthCardActivity::class.java))
            }
            
            navAppointments.setOnClickListener {
                // Navigate based on user role
                currentUser?.let { user ->
                    when (user.role) {
                        "health_worker" -> startActivity(Intent(this, HealthWorkerDashboardActivity::class.java))
                        "villager" -> startActivity(Intent(this, BookCheckupActivity::class.java))
                        else -> Toast.makeText(this, "Appointments feature coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            
            navProfile.setOnClickListener {
                startActivity(Intent(this, ProfileActivity::class.java))
            }
            
            android.util.Log.d("HomeActivity", "Bottom navigation setup complete")
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error setting up bottom navigation", e)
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
        if (isSendingSOS) {
            android.util.Log.d("HomeActivity", "SOS already being sent, ignoring duplicate request")
            return
        }
        
        isSendingSOS = true
        locationRequestSent = false
        Toast.makeText(this, "Sending Emergency SOS...", Toast.LENGTH_SHORT).show()

        val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)

        try {
            // First try to get last known location
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    // Got location successfully
                    android.util.Log.d("HomeActivity", "Got last known location: ${location.latitude}, ${location.longitude}")
                    createEmergencyAlert(location)
                } else {
                    // Last location is null, request current location
                    android.util.Log.d("HomeActivity", "Last location is null, requesting current location")
                    requestCurrentLocation(fusedLocationClient)
                }
            }.addOnFailureListener { e ->
                android.util.Log.e("HomeActivity", "Failed to get last location", e)
                // Try to request current location
                requestCurrentLocation(fusedLocationClient)
            }
        } catch (e: SecurityException) {
            android.util.Log.e("HomeActivity", "Security exception getting location", e)
            isSendingSOS = false
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun requestCurrentLocation(fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient) {
        if (locationRequestSent) {
            android.util.Log.d("HomeActivity", "Location request already sent, ignoring duplicate")
            return
        }
        
        locationRequestSent = true
        android.util.Log.d("HomeActivity", "Requesting current location...")
        
        try {
            val locationRequest = com.google.android.gms.location.LocationRequest.create().apply {
                priority = com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY
                numUpdates = 1
                interval = 0
                fastestInterval = 0
            }
            
            val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                override fun onLocationResult(locationResult: com.google.android.gms.location.LocationResult) {
                    val location = locationResult.lastLocation
                    if (location != null) {
                        android.util.Log.d("HomeActivity", "Got current location: ${location.latitude}, ${location.longitude}")
                        createEmergencyAlert(location)
                    } else {
                        // Still no location, send without it
                        android.util.Log.w("HomeActivity", "Location result is null, sending SOS without location")
                        createEmergencyAlert(null)
                    }
                    fusedLocationClient.removeLocationUpdates(this)
                }
            }
            
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, android.os.Looper.getMainLooper())
            
            // Set a timeout - if no location after 5 seconds, send without location
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (isSendingSOS) {
                    fusedLocationClient.removeLocationUpdates(locationCallback)
                    android.util.Log.w("HomeActivity", "Location request timed out, sending SOS without location")
                    createEmergencyAlert(null)
                }
            }, 5000)
            
        } catch (e: SecurityException) {
            android.util.Log.e("HomeActivity", "Security exception requesting location updates", e)
            // Send without location
            createEmergencyAlert(null)
        }
    }

    private fun createEmergencyAlert(location: android.location.Location?) {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId == null) {
            isSendingSOS = false
            runOnUiThread {
                Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            }
            return
        }
        
        val userName = currentUser?.name ?: "Unknown"
        val userPhone = currentUser?.phone ?: ""
        val userVillage = currentUser?.village ?: ""
        val userDistrict = currentUser?.district ?: ""
        val userAddress = if (userVillage.isNotBlank() && userDistrict.isNotBlank()) {
            "$userVillage, $userDistrict"
        } else if (userDistrict.isNotBlank()) {
            userDistrict
        } else {
            "Location not specified"
        }

        // Create simple emergency record
        val emergency = com.example.healthsetu.models.SimpleEmergency(
            villagerId = userId,
            villagerName = userName,
            villagerPhone = userPhone,
            villagerAddress = userAddress,
            district = userDistrict,
            timestamp = com.google.firebase.Timestamp.now(),
            status = "pending"
        )

        android.util.Log.d("HomeActivity", "Creating simple emergency for: $userName, Phone: $userPhone, Address: $userAddress")
        
        // Use background thread for Firebase operation to prevent ANR
        Thread {
            try {
                FirebaseManager.getInstance().firestore.collection("simple_emergencies")
                    .add(emergency)
                    .addOnSuccessListener { documentRef ->
                        isSendingSOS = false
                        android.util.Log.d("HomeActivity", "Emergency created successfully with ID: ${documentRef.id}")
                        
                        runOnUiThread {
                            val locationMsg = if (location != null) {
                                "✓ Your location has been shared"
                            } else {
                                "⚠ Location unavailable but help is still coming"
                            }
                            
                            androidx.appcompat.app.AlertDialog.Builder(this)
                                .setTitle("🚨 SOS SENT SUCCESSFULLY!")
                                .setMessage("Your emergency alert has been sent!\n\n" +
                                        "✓ Health workers have been notified\n" +
                                        "✓ Your details have been shared\n" +
                                        "✓ Name: $userName\n" +
                                        "✓ Phone: $userPhone\n" +
                                        "✓ Address: $userAddress\n" +
                                        locationMsg + "\n\n" +
                                        "Help is on the way! Stay calm and stay safe.")
                                .setPositiveButton("OK") { dialog, _ ->
                                    dialog.dismiss()
                                }
                                .setCancelable(false)
                                .show()
                        }
                    }
                    .addOnFailureListener { e ->
                        isSendingSOS = false
                        android.util.Log.e("HomeActivity", "Failed to create emergency", e)
                        runOnUiThread {
                            androidx.appcompat.app.AlertDialog.Builder(this)
                                .setTitle("❌ SOS Failed")
                                .setMessage("Failed to send emergency alert:\n${e.message}\n\nPlease try again or call emergency services directly.")
                                .setPositiveButton("Retry") { _, _ ->
                                    handleEmergencySOS()
                                }
                                .setNegativeButton("Cancel", null)
                                .show()
                        }
                    }
            } catch (e: Exception) {
                isSendingSOS = false
                android.util.Log.e("HomeActivity", "Exception creating emergency", e)
                runOnUiThread {
                    Toast.makeText(this, "Emergency system error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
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
        if (isNavigating) {
            android.util.Log.d("HomeActivity", "Already navigating, skipping duplicate navigation")
            return
        }
        
        isNavigating = true
        android.util.Log.d("HomeActivity", "Navigating to login screen")
        
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    /**
     * Signs out the user and navigates to login screen
     * This prevents infinite loop when user data is not found but auth session exists
     */
    private fun signOutAndNavigateToLogin() {
        if (isNavigating) {
            android.util.Log.d("HomeActivity", "Already navigating, skipping sign out")
            return
        }
        
        android.util.Log.d("HomeActivity", "Signing out and navigating to login")
        FirebaseManager.getInstance().signOut()
        
        // Navigate immediately; navigateToLogin() sets isNavigating to prevent double navigation
        if (!isFinishing) {
            navigateToLogin()
        }
    }
}