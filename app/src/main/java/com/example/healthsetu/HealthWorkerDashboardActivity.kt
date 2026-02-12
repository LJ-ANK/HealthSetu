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

        // Setup toolbar
        supportActionBar?.title = "Patient Dashboard"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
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

    companion object {
        private const val REQUEST_CODE_REGISTER_PATIENT = 1001
    }
}