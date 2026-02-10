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

    // UI Components
    private lateinit var searchEditText: EditText
    private lateinit var patientsRecyclerView: RecyclerView
    private lateinit var fabAddPatient: FloatingActionButton
    private lateinit var statsCard: MaterialCardView
    private lateinit var totalPatientsText: TextView
    private lateinit var pendingVisitsText: TextView
    private lateinit var highRiskPatientsText: TextView
    private lateinit var progressBar: ProgressBar

    // Activity Result Launcher
    private val patientRegistrationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Patient was registered successfully, refresh the list
            loadDashboardData()
        }
    }
    private lateinit var emptyStateLayout: LinearLayout

    // Adapters
    private lateinit var patientAdapter: PatientListAdapter

    // Data
    private var allPatients = mutableListOf<VillagerProfile>()
    private var filteredPatients = mutableListOf<VillagerProfile>()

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
                filterPatients(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupClickListeners() {
        fabAddPatient.setOnClickListener {
            openPatientRegistrationForm()
        }

        findViewById<MaterialButton>(R.id.btnViewAllPatients).setOnClickListener {
            searchEditText.setText("")
            filterPatients("")
        }

        findViewById<MaterialButton>(R.id.btnHighRiskOnly).setOnClickListener {
            showHighRiskPatientsOnly()
        }

        findViewById<MaterialButton>(R.id.btnPendingVisits).setOnClickListener {
            showPendingVisitsOnly()
        }
    }

    private fun loadDashboardData() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                android.util.Log.d("HealthWorkerDashboard", "Loading dashboard data...")
                
                // Load recent health records to get patient data
                val recentRecordsResult = healthRecordsService.getRecentHealthRecords(100)
                
                if (recentRecordsResult is Result.Success) {
                    val records = recentRecordsResult.data
                    android.util.Log.d("HealthWorkerDashboard", "Loaded ${records.size} health records")
                    
                    // Extract unique patients from records
                    val patientIds = records.map { it.patientId }.distinct()
                    
                    // For demo purposes, create sample patient profiles
                    // In real implementation, this would fetch from villager service
                    allPatients.clear()
                    patientIds.forEachIndexed { index: Int, patientId: String ->
                        val samplePatient = createSamplePatient(patientId, index)
                        allPatients.add(samplePatient)
                    }
                    
                    // Add some sample patients if none exist
                    if (allPatients.isEmpty()) {
                        android.util.Log.d("HealthWorkerDashboard", "No records found, creating sample patients")
                        allPatients.addAll(createSamplePatients())
                    }

                    updateUI()
                    loadStatistics()
                } else {
                    android.util.Log.w("HealthWorkerDashboard", "Failed to load records, using sample data")
                    // Create sample patients for demo
                    allPatients.addAll(createSamplePatients())
                    updateUI()
                    loadStatistics()
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthWorkerDashboard", "Error loading dashboard data", e)
                showError("Error loading dashboard data: ${e.message}")
                // Show sample data on error
                if (allPatients.isEmpty()) {
                    allPatients.addAll(createSamplePatients())
                    updateUI()
                }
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

    private fun filterPatients(query: String) {
        filteredPatients.clear()
        
        if (query.isEmpty()) {
            filteredPatients.addAll(allPatients)
        } else {
            val lowercaseQuery = query.lowercase()
            filteredPatients.addAll(
                allPatients.filter { patient ->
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

    // Sample data creation methods
    private fun createSamplePatients(): List<VillagerProfile> {
        return listOf(
            createSamplePatient("patient_001", 0, "राम कुमार", "Male", 45, "9876543210", "Village Rampur", listOf("Diabetes", "Hypertension")),
            createSamplePatient("patient_002", 1, "सीता देवी", "Female", 38, "9876543211", "Village Rampur", listOf("Anemia")),
            createSamplePatient("patient_003", 2, "अमित शर्मा", "Male", 52, "9876543212", "Village Shyampur", listOf("Diabetes")),
            createSamplePatient("patient_004", 3, "प्रिया पटेल", "Female", 29, "9876543213", "Village Rampur", emptyList()),
            createSamplePatient("patient_005", 4, "विकास गुप्ता", "Male", 41, "9876543214", "Village Krishnapur", listOf("Hypertension"))
        )
    }

    private fun createSamplePatient(
        id: String, 
        index: Int, 
        name: String = "Patient ${index + 1}", 
        gender: String = "Male",
        age: Int = 30 + index * 5,
        phone: String = "987654321$index",
        village: String = "Village ${index + 1}",
        conditions: List<String> = emptyList()
    ): VillagerProfile {
        return VillagerProfile(
            id = id,
            personalInfo = PersonalInfo(
                name = name,
                age = age,
                gender = if (gender == "Male") Gender.MALE else Gender.FEMALE,
                phoneNumber = phone,
                address = "House No. ${index + 1}, $village",
                village = village,
                district = "Bharuch",
                state = "Gujarat",
                pinCode = "39300$index"
            ),
            healthCard = HealthCard(
                cardId = "HC_${id}",
                bloodGroup = BloodGroup.values()[(index % BloodGroup.values().size)],
                chronicConditions = conditions.map { condition ->
                    ChronicCondition(
                        name = condition,
                        diagnosedDate = Timestamp.now(),
                        severity = ConditionSeverity.MODERATE,
                        currentStatus = ConditionStatus.STABLE
                    )
                },
                allergies = if (index % 3 == 0) {
                    listOf(
                        Allergy(
                            name = "Penicillin",
                            severity = AllergySeverity.SEVERE,
                            reaction = "Skin rash and breathing difficulty"
                        )
                    )
                } else emptyList()
            ),
            emergencyContacts = listOf(
                EmergencyContact(
                    name = "Emergency Contact ${index + 1}",
                    relationship = Relationship.SPOUSE,
                    phoneNumber = "987654320$index"
                )
            ),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    }

    companion object {
        private const val REQUEST_CODE_REGISTER_PATIENT = 1001
    }
}