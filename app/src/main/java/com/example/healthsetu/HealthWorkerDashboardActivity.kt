package com.example.healthsetu

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.PatientListAdapter
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthRecordsService
import com.example.healthsetu.services.Result
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Health Worker Dashboard Activity
 * Provides patient management, registration, vital signs recording, and visit scheduling
 * Requirements: 2.1, 2.2, 2.3
 */
@AndroidEntryPoint
class HealthWorkerDashboardActivity : AppCompatActivity() {

    @Inject
    lateinit var healthRecordsService: HealthRecordsService

    @Inject
    lateinit var healthCardService: com.example.healthsetu.services.HealthCardService

    // UI Components
    private lateinit var searchEditText: EditText
    private lateinit var patientsRecyclerView: RecyclerView
    private lateinit var fabAddPatient: FloatingActionButton
    private lateinit var fabScanQR: FloatingActionButton
    private lateinit var statsCard: MaterialCardView
    private lateinit var totalPatientsText: TextView
    private lateinit var pendingVisitsText: TextView
    private lateinit var highRiskPatientsText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var emergencyAlertBanner: MaterialCardView
    private lateinit var emergencyAlertText: TextView
    private lateinit var emergencyAlertButton: MaterialButton
    
    // Emergency monitoring
    private var emergencyListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var activeEmergencies = mutableListOf<Emergency>()

    // Activity Result Launcher
    private val patientRegistrationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Patient was registered successfully, refresh the list
            loadDashboardData()
        }
    }
    
    private val qrScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            val healthCardId = data?.getStringExtra(QRCodeScannerActivity.EXTRA_HEALTH_CARD_ID)
            
            if (!healthCardId.isNullOrEmpty()) {
                // Open Detailed Health Card view
                try {
                    val intent = Intent(this, DetailedHealthCardActivity::class.java)
                    intent.putExtra(DetailedHealthCardActivity.EXTRA_HEALTH_CARD_ID, healthCardId)
                    startActivity(intent)
                } catch (e: Exception) {
                    android.util.Log.e("HealthWorkerDashboard", "Error opening detailed health card", e)
                    Toast.makeText(this, "Error opening health card: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "No health card ID found in scan result", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Adapters
    private lateinit var patientAdapter: PatientListAdapter

    // Data
    private var allPatients = mutableListOf<VillagerProfile>()
    private var filteredPatients = mutableListOf<VillagerProfile>()
    private var currentSearchQuery: String = ""

    private enum class FilterMode { ALL, HIGH_RISK, PENDING }
    private var currentFilterMode: FilterMode = FilterMode.ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("HealthWorkerDashboard", "onCreate started")
        
        try {
            setContentView(R.layout.activity_health_worker_dashboard)
            android.util.Log.d("HealthWorkerDashboard", "Layout set successfully")

            initializeViews()
            android.util.Log.d("HealthWorkerDashboard", "Views initialized")
            
            setupRecyclerView()
            android.util.Log.d("HealthWorkerDashboard", "RecyclerView setup complete")
            
            setupSearchFunctionality()
            android.util.Log.d("HealthWorkerDashboard", "Search functionality setup complete")
            
            setupClickListeners()
            android.util.Log.d("HealthWorkerDashboard", "Click listeners setup complete")
            
            loadDashboardData()
            android.util.Log.d("HealthWorkerDashboard", "Loading dashboard data")
            
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error in onCreate", e)
            Toast.makeText(this, "Error initializing dashboard: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initializeViews() {
        searchEditText = findViewById(R.id.searchEditText)
        patientsRecyclerView = findViewById(R.id.patientsRecyclerView)
        fabAddPatient = findViewById(R.id.fabAddPatient)
        fabScanQR = findViewById(R.id.fabScanQR)
        statsCard = findViewById(R.id.statsCard)
        totalPatientsText = findViewById(R.id.totalPatientsText)
        pendingVisitsText = findViewById(R.id.pendingVisitsText)
        highRiskPatientsText = findViewById(R.id.highRiskPatientsText)
        progressBar = findViewById(R.id.progressBar)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        
        // Emergency alert banner (optional - will be null if not in layout)
        emergencyAlertBanner = findViewById(R.id.emergencyAlertBanner) ?: MaterialCardView(this).apply {
            visibility = View.GONE
        }
        emergencyAlertText = findViewById(R.id.emergencyAlertText) ?: TextView(this)
        emergencyAlertButton = findViewById(R.id.emergencyAlertButton) ?: MaterialButton(this)

        // Setup toolbar
        supportActionBar?.title = "Patient Dashboard"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Start monitoring emergencies
        startEmergencyMonitoring()
    }

    private fun setupRecyclerView() {
        patientAdapter = PatientListAdapter(
            onPatientClick = { patient ->
                openPatientDetails(patient)
            },
            onRecordVitalsClick = { patient ->
                openVitalSignsForm(patient)
            },
            onScheduleVisitClick = { patient ->
                openVisitScheduler(patient)
            }
        )

        patientsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@HealthWorkerDashboardActivity)
            adapter = patientAdapter
        }
    }

    private fun setupSearchFunctionality() {
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s?.toString().orEmpty()
                applyFilters()
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupClickListeners() {


        fabAddPatient.setOnClickListener {
            openPatientRegistrationForm()
        }
        
        fabScanQR.setOnClickListener {
            // Launch QR Code Scanner
            val intent = Intent(this, QRCodeScannerActivity::class.java)
            qrScannerLauncher.launch(intent)
        }

        findViewById<MaterialButton>(R.id.btnViewAllPatients).setOnClickListener {
            currentFilterMode = FilterMode.ALL
            if (currentSearchQuery.isNotEmpty()) {
                searchEditText.setText("")
            }
            currentSearchQuery = ""
            applyFilters()
            Toast.makeText(this, "Showing all patients", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.btnHighRiskOnly).setOnClickListener {
            currentFilterMode = FilterMode.HIGH_RISK
            applyFilters()
        }

        findViewById<MaterialButton>(R.id.btnPendingVisits).setOnClickListener {
            currentFilterMode = FilterMode.PENDING
            applyFilters()
        }

        // Community Screening button
        findViewById<MaterialButton>(R.id.btnCommunityScreening).setOnClickListener {
            try {
                val intent = Intent(this, CommunityScreeningActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error opening Community Screening", e)
                Toast.makeText(this, "Error opening screening: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // Medicine Delivery button
        findViewById<MaterialButton>(R.id.btnMedicineDelivery).setOnClickListener {
            try {
                val intent = Intent(this, MedicineDeliveryActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error opening Medicine Delivery", e)
                Toast.makeText(this, "Error opening medicine delivery: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadDashboardData() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                android.util.Log.d("HealthWorkerDashboard", "Loading villager profiles for dashboard...")

                val profilesResult = healthCardService.getAllVillagerProfiles()
                allPatients.clear()

                when (profilesResult) {
                    is Result.Success -> {
                        allPatients.addAll(profilesResult.data)
                        android.util.Log.d("HealthWorkerDashboard", "Loaded ${allPatients.size} villager profiles")
                        
                        // Show success message if profiles loaded
                        if (allPatients.isNotEmpty()) {
                            runOnUiThread {
                                Toast.makeText(this@HealthWorkerDashboardActivity, 
                                    "Loaded ${allPatients.size} patient(s)", 
                                    Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    is Result.Error -> {
                        android.util.Log.e("HealthWorkerDashboard", "Failed to load villager profiles: ${profilesResult.message}")
                        
                        // Show retry dialog
                        runOnUiThread {
                            androidx.appcompat.app.AlertDialog.Builder(this@HealthWorkerDashboardActivity)
                                .setTitle("Failed to Load Patients")
                                .setMessage("Unable to load patient data: ${profilesResult.message}\n\nWould you like to retry?")
                                .setPositiveButton("Retry") { _, _ ->
                                    loadDashboardData()
                                }
                                .setNegativeButton("Cancel") { _, _ ->
                                    showError("Failed to load villagers: ${profilesResult.message}")
                                }
                                .show()
                        }
                    }
                }

                // Default: All selected and list shown
                currentFilterMode = FilterMode.ALL
                currentSearchQuery = currentSearchQuery // keep whatever user typed
                applyFilters()
                loadStatistics()
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error loading dashboard data", e)
                
                // Show retry dialog for exceptions
                runOnUiThread {
                    androidx.appcompat.app.AlertDialog.Builder(this@HealthWorkerDashboardActivity)
                        .setTitle("Error Loading Dashboard")
                        .setMessage("An error occurred: ${e.message}\n\nWould you like to retry?")
                        .setPositiveButton("Retry") { _, _ ->
                            loadDashboardData()
                        }
                        .setNegativeButton("Cancel") { _, _ ->
                            showError("Error loading dashboard data: ${e.message}")
                        }
                        .show()
                }
                
                allPatients.clear()
                applyFilters()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun loadStatistics() {
        lifecycleScope.launch {
            try {
                android.util.Log.d("HealthWorkerDashboard", "Loading statistics...")
                val statsResult = healthRecordsService.getHealthRecordStatistics()
                
                if (statsResult is Result.Success) {
                    val stats = statsResult.data
                    android.util.Log.d("HealthWorkerDashboard", "Statistics loaded successfully")
                    updateStatistics(
                        totalPatients = allPatients.size,
                        pendingVisits = stats.pendingFollowUps,
                        highRiskPatients = stats.highRiskPatients
                    )
                } else {
                    android.util.Log.w("HealthWorkerDashboard", "Failed to load statistics, using defaults")
                    // Show default statistics
                    updateStatistics(
                        totalPatients = allPatients.size,
                        pendingVisits = 5,
                        highRiskPatients = 3
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error loading statistics", e)
                // Show default statistics on error
                updateStatistics(
                    totalPatients = allPatients.size,
                    pendingVisits = 5,
                    highRiskPatients = 3
                )
            }
        }
    }

    private fun updateStatistics(totalPatients: Int, pendingVisits: Int, highRiskPatients: Int) {
        totalPatientsText.text = totalPatients.toString()
        pendingVisitsText.text = pendingVisits.toString()
        highRiskPatientsText.text = highRiskPatients.toString()
    }

    private fun applyFilters() {
        val query = currentSearchQuery.trim()

        val baseList = when (currentFilterMode) {
            FilterMode.ALL -> allPatients
            FilterMode.HIGH_RISK -> allPatients.filter { patient ->
                patient.healthCard.chronicConditions.isNotEmpty() ||
                    patient.healthCard.allergies.any {
                        it.severity == AllergySeverity.SEVERE || it.severity == AllergySeverity.LIFE_THREATENING
                    }
            }
            FilterMode.PENDING -> {
                // Placeholder until visit scheduling is persisted:
                // treat follow-up-needed patients as those with chronic conditions.
                allPatients.filter { it.healthCard.chronicConditions.isNotEmpty() }
            }
        }

        filteredPatients.clear()

        if (query.isEmpty()) {
            filteredPatients.addAll(baseList)
        } else {
            val lowercaseQuery = query.lowercase()
            filteredPatients.addAll(
                baseList.filter { patient ->
                    patient.personalInfo.name.lowercase().contains(lowercaseQuery) ||
                        patient.personalInfo.phoneNumber.contains(query) ||
                        patient.personalInfo.village.lowercase().contains(lowercaseQuery) ||
                        patient.id.contains(query)
                }
            )
        }

        updateUI()
    }

    private fun showHighRiskPatientsOnly() {
        filteredPatients.clear()
        // In real implementation, this would filter based on actual risk assessment
        filteredPatients.addAll(
            allPatients.filter { patient ->
                patient.healthCard.chronicConditions.isNotEmpty() ||
                patient.healthCard.allergies.any { it.severity == AllergySeverity.SEVERE || it.severity == AllergySeverity.LIFE_THREATENING }
            }
        )
        updateUI()
    }

    private fun showPendingVisitsOnly() {
        // For demo purposes, show patients with follow-up needed
        filteredPatients.clear()
        filteredPatients.addAll(allPatients.take(3)) // Show first 3 as pending visits
        updateUI()
    }

    private fun updateUI() {
        if (filteredPatients.isEmpty()) {
            patientsRecyclerView.visibility = View.GONE
            emptyStateLayout.visibility = View.VISIBLE
        } else {
            patientsRecyclerView.visibility = View.VISIBLE
            emptyStateLayout.visibility = View.GONE
            patientAdapter.updatePatients(filteredPatients)
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        patientsRecyclerView.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openPatientDetails(patient: VillagerProfile) {
        try {
            val intent = Intent(this, PatientDetailsActivity::class.java)
            intent.putExtra("patient_id", patient.id)
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error opening patient details", e)
            Toast.makeText(this, "Error opening patient details: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openVitalSignsForm(patient: VillagerProfile) {
        try {
            val intent = Intent(this, VitalSignsFormActivity::class.java)
            intent.putExtra("patient_id", patient.id)
            intent.putExtra("patient_name", patient.personalInfo.name)
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error opening vital signs form", e)
            Toast.makeText(this, "Error opening vital signs form: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openVisitScheduler(patient: VillagerProfile) {
        try {
            val intent = Intent(this, VisitSchedulerActivity::class.java)
            intent.putExtra("patient_id", patient.id)
            intent.putExtra("patient_name", patient.personalInfo.name)
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error opening visit scheduler", e)
            Toast.makeText(this, "Error opening visit scheduler: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openPatientRegistrationForm() {
        try {
            val intent = Intent(this, PatientRegistrationActivity::class.java)
            patientRegistrationLauncher.launch(intent)
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error opening patient registration", e)
            Toast.makeText(this, "Error opening patient registration: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == REQUEST_CODE_REGISTER_PATIENT && resultCode == RESULT_OK) {
            // Refresh patient list after registration
            loadDashboardData()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Remove emergency listener
        emergencyListener?.remove()
    }
    
    private fun startEmergencyMonitoring() {
        val firestore = com.example.healthsetu.firebase.FirebaseManager.getInstance().firestore
        
        android.util.Log.d("HealthWorkerDashboard", "Starting emergency monitoring...")
        
        emergencyListener = firestore.collection("simple_emergencies")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    android.util.Log.e("HealthWorkerDashboard", "Error listening to emergencies", error)
                    return@addSnapshotListener
                }
                
                // Process in background thread to prevent ANR
                Thread {
                    try {
                        val newEmergencies = mutableListOf<Emergency>()
                        
                        if (snapshots != null && !snapshots.isEmpty) {
                            for (doc in snapshots.documents) {
                                try {
                                    val emergency = doc.toObject(com.example.healthsetu.models.SimpleEmergency::class.java)
                                    if (emergency != null) {
                                        // Convert to old Emergency format for compatibility
                                        val oldEmergency = Emergency(
                                            id = doc.id,
                                            userId = emergency.villagerId,
                                            userName = emergency.villagerName,
                                            userPhone = emergency.villagerPhone,
                                            location = null, // No location in simple emergency
                                            timestamp = emergency.timestamp,
                                            status = emergency.status
                                        )
                                        newEmergencies.add(oldEmergency)
                                        android.util.Log.d("HealthWorkerDashboard", "Found emergency: ${emergency.villagerName} - ${emergency.villagerPhone}")
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("HealthWorkerDashboard", "Error parsing emergency", e)
                                }
                            }
                        }
                        
                        // Update UI on main thread
                        runOnUiThread {
                            val hadEmergencies = activeEmergencies.isNotEmpty()
                            activeEmergencies.clear()
                            activeEmergencies.addAll(newEmergencies)
                            
                            if (activeEmergencies.isNotEmpty()) {
                                android.util.Log.d("HealthWorkerDashboard", "Showing ${activeEmergencies.size} active emergencies")
                                showEmergencyAlert()
                                
                                // Only play notification if this is a new emergency (not on initial load)
                                if (!hadEmergencies) {
                                    showEmergencyNotification()
                                }
                            } else {
                                android.util.Log.d("HealthWorkerDashboard", "No active emergencies, hiding alert")
                                hideEmergencyAlert()
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HealthWorkerDashboard", "Error processing emergencies", e)
                    }
                }.start()
            }
    }
    
    private fun showEmergencyAlert() {
        runOnUiThread {
            try {
                val count = activeEmergencies.size
                val latestEmergency = activeEmergencies.firstOrNull()
                
                emergencyAlertBanner.visibility = View.VISIBLE
                emergencyAlertText.text = "🚨 $count ACTIVE EMERGENCY ALERT${if (count > 1) "S" else ""}!\n" +
                        "Latest: ${latestEmergency?.userName ?: "Unknown"} - ${latestEmergency?.userPhone ?: ""}"
                
                emergencyAlertButton.text = "VIEW DETAILS"
                emergencyAlertButton.setOnClickListener {
                    // Open Emergency Management Activity instead of dialog
                    startActivity(Intent(this, EmergencyManagementActivity::class.java))
                }
                
                // Show notification
                showEmergencyNotification()
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error showing emergency alert", e)
            }
        }
    }
    
    private fun hideEmergencyAlert() {
        runOnUiThread {
            emergencyAlertBanner.visibility = View.GONE
        }
    }
    
    private fun showEmergencyDetailsDialog() {
        if (activeEmergencies.isEmpty()) {
            Toast.makeText(this, "No active emergencies", Toast.LENGTH_SHORT).show()
            return
        }
        
        val emergencyDetails = StringBuilder()
        emergencyDetails.append("PENDING EMERGENCIES:\n\n")
        
        activeEmergencies.forEachIndexed { index, emergency ->
            emergencyDetails.append("${index + 1}. ${emergency.userName}\n")
            emergencyDetails.append("   Phone: ${emergency.userPhone}\n")
            emergencyDetails.append("   Time: ${formatTimestamp(emergency.timestamp)}\n\n")
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("🚨 Emergency Alerts")
            .setMessage(emergencyDetails.toString())
            .setPositiveButton("CALL FIRST") { _, _ ->
                val firstEmergency = activeEmergencies.firstOrNull()
                if (firstEmergency != null && firstEmergency.userPhone.isNotBlank()) {
                    val intent = Intent(Intent.ACTION_DIAL)
                    intent.data = android.net.Uri.parse("tel:${firstEmergency.userPhone}")
                    startActivity(intent)
                }
            }
            .setNeutralButton("MARK VISITED") { _, _ ->
                markFirstEmergencyAsVisited()
            }
            .setNegativeButton("DISMISS", null)
            .show()
    }
    
    private fun markFirstEmergencyAsVisited() {
        val firstEmergency = activeEmergencies.firstOrNull()
        if (firstEmergency == null) {
            Toast.makeText(this, "No emergency to mark", Toast.LENGTH_SHORT).show()
            return
        }
        
        val firestore = com.example.healthsetu.firebase.FirebaseManager.getInstance().firestore
        val currentUserId = com.example.healthsetu.firebase.FirebaseManager.getInstance().getCurrentUserId()
        val currentUserName = "Health Worker" // You can get actual name if needed
        
        // Update the emergency status
        firestore.collection("simple_emergencies")
            .document(firstEmergency.id)
            .update(
                mapOf(
                    "status" to "visited",
                    "healthWorkerId" to currentUserId,
                    "healthWorkerName" to currentUserName,
                    "visitedAt" to com.google.firebase.Timestamp.now()
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Emergency marked as visited!", Toast.LENGTH_SHORT).show()
                android.util.Log.d("HealthWorkerDashboard", "Emergency ${firstEmergency.id} marked as visited")
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("HealthWorkerDashboard", "Failed to mark emergency as visited", e)
            }
    }
    
    private fun showEmergencyNotification() {
        // Play notification sound and vibrate
        try {
            // Use a background thread for media operations to prevent ANR
            Thread {
                try {
                    val notification = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                    val ringtone = android.media.RingtoneManager.getRingtone(applicationContext, notification)
                    ringtone?.play()
                    
                    // Small delay to let sound start
                    Thread.sleep(100)
                } catch (e: Exception) {
                    android.util.Log.e("HealthWorkerDashboard", "Error playing notification sound", e)
                }
            }.start()
            
            // Vibrate on main thread (it's quick)
            try {
                val vibrator = getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(500, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(500)
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error vibrating", e)
            }
        } catch (e: Exception) {
            android.util.Log.e("HealthWorkerDashboard", "Error in notification system", e)
        }
    }
    
    private fun formatTimestamp(timestamp: com.google.firebase.Timestamp?): String {
        if (timestamp == null) return "Unknown"
        val date = timestamp.toDate()
        val format = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        return format.format(date)
    }

    companion object {
        private const val REQUEST_CODE_REGISTER_PATIENT = 1001
    }
}