package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.VaccinationScheduleAdapter
import com.example.healthsetu.models.ImmunizationSchedule
import com.example.healthsetu.models.VaccinationRecord
import com.example.healthsetu.models.VaccinationStatus
import com.example.healthsetu.services.VaccinationTrackingService
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Vaccination Schedule Activity
 * Displays vaccination schedule with due date highlighting
 * Requirements: 9.2, 9.3
 */
@AndroidEntryPoint
class VaccinationScheduleActivity : AppCompatActivity() {

    @Inject
    lateinit var vaccinationService: VaccinationTrackingService

    // Patient Information
    private lateinit var patientNameText: TextView
    private lateinit var patientIdText: TextView
    private lateinit var coverageText: TextView
    private lateinit var coverageProgressBar: ProgressBar

    // Filter Buttons
    private lateinit var btnFilterAll: MaterialButton
    private lateinit var btnFilterScheduled: MaterialButton
    private lateinit var btnFilterOverdue: MaterialButton
    private lateinit var btnFilterCompleted: MaterialButton

    // RecyclerView
    private lateinit var vaccinationRecyclerView: RecyclerView
    private lateinit var emptyStateText: TextView
    private lateinit var progressBar: ProgressBar

    // FAB
    private lateinit var fabRecordVaccination: FloatingActionButton
    private lateinit var fabViewCertificate: FloatingActionButton

    // Data
    private var patientId: String = ""
    private var patientName: String = ""
    private lateinit var vaccinationAdapter: VaccinationScheduleAdapter
    private var allVaccinations = listOf<VaccinationRecord>()
    private var currentFilter = VaccinationFilter.ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vaccination_schedule)

        // Get patient information from intent
        patientId = intent.getStringExtra("patient_id") ?: ""
        patientName = intent.getStringExtra("patient_name") ?: ""

        initializeViews()
        setupRecyclerView()
        setupClickListeners()
        loadVaccinationSchedule()

        // Setup toolbar
        supportActionBar?.title = "Vaccination Schedule"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_vaccination_schedule, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_vaccination_drive -> {
                startActivity(Intent(this, VaccinationDriveActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun initializeViews() {
        // Patient Information
        patientNameText = findViewById(R.id.patientNameText)
        patientIdText = findViewById(R.id.patientIdText)
        coverageText = findViewById(R.id.coverageText)
        coverageProgressBar = findViewById(R.id.coverageProgressBar)

        // Filter Buttons
        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterScheduled = findViewById(R.id.btnFilterScheduled)
        btnFilterOverdue = findViewById(R.id.btnFilterOverdue)
        btnFilterCompleted = findViewById(R.id.btnFilterCompleted)

        // RecyclerView
        vaccinationRecyclerView = findViewById(R.id.vaccinationRecyclerView)
        emptyStateText = findViewById(R.id.emptyStateText)
        progressBar = findViewById(R.id.progressBar)

        // FAB
        fabRecordVaccination = findViewById(R.id.fabRecordVaccination)
        fabViewCertificate = findViewById(R.id.fabViewCertificate)

        // Set patient information
        patientNameText.text = patientName
        patientIdText.text = "ID: $patientId"
    }

    private fun setupRecyclerView() {
        vaccinationAdapter = VaccinationScheduleAdapter(
            onRecordClick = { record ->
                openVaccinationDetails(record)
            },
            onRecordVaccinationClick = { record ->
                recordVaccination(record)
            }
        )

        vaccinationRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@VaccinationScheduleActivity)
            adapter = vaccinationAdapter
        }
    }

    private fun setupClickListeners() {
        // Filter buttons
        btnFilterAll.setOnClickListener {
            applyFilter(VaccinationFilter.ALL)
        }

        btnFilterScheduled.setOnClickListener {
            applyFilter(VaccinationFilter.SCHEDULED)
        }

        btnFilterOverdue.setOnClickListener {
            applyFilter(VaccinationFilter.OVERDUE)
        }

        btnFilterCompleted.setOnClickListener {
            applyFilter(VaccinationFilter.COMPLETED)
        }

        // FAB buttons
        fabRecordVaccination.setOnClickListener {
            openRecordVaccinationActivity()
        }

        fabViewCertificate.setOnClickListener {
            openVaccinationCertificate()
        }
    }

    private fun loadVaccinationSchedule() {
        showLoading(true)
        lifecycleScope.launch {
            try {
                val result = vaccinationService.getVaccinationRecordsForPatient(patientId)
                result.onSuccess { records ->
                    allVaccinations = records

                    // Show empty state if no records
                    if (allVaccinations.isEmpty()) {
                        showEmptyState(true)
                        showRecyclerView(false)
                        emptyStateText.text = "No vaccinations scheduled for this patient."
                    } else {
                        showEmptyState(false)
                        showRecyclerView(true)
                        applyFilter(currentFilter)
                        updateCoverageDisplay(allVaccinations)
                    }
                }.onFailure { error ->
                    showError("Failed to load vaccination schedule: ${error.message}")
                    showEmptyState(true)
                    showRecyclerView(false)
                    emptyStateText.text = "Failed to load schedule. Please try again."
                }
            } catch (e: Exception) {
                android.util.Log.e("VaccinationSchedule", "Error loading schedule", e)
                showError("Error loading schedule: ${e.message}")
                showEmptyState(true)
                showRecyclerView(false)
                emptyStateText.text = "An unexpected error occurred."
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateCoverageDisplay(records: List<VaccinationRecord>) {
        val totalScheduled = records.size
        val completed = records.count { it.status == VaccinationStatus.GIVEN }
        val coverage = if (totalScheduled > 0) {
            (completed.toDouble() / totalScheduled.toDouble() * 100).toInt()
        } else {
            0
        }

        coverageText.text = "Coverage: $coverage% ($completed/$totalScheduled)"
        coverageProgressBar.progress = coverage
    }

    private fun applyFilter(filter: VaccinationFilter) {
        currentFilter = filter

        // Update button states
        btnFilterAll.isSelected = filter == VaccinationFilter.ALL
        btnFilterScheduled.isSelected = filter == VaccinationFilter.SCHEDULED
        btnFilterOverdue.isSelected = filter == VaccinationFilter.OVERDUE
        btnFilterCompleted.isSelected = filter == VaccinationFilter.COMPLETED

        // Filter vaccinations
        val filteredRecords = when (filter) {
            VaccinationFilter.ALL -> allVaccinations
            VaccinationFilter.SCHEDULED -> allVaccinations.filter {
                it.status == VaccinationStatus.SCHEDULED
            }
            VaccinationFilter.OVERDUE -> allVaccinations.filter { it.isOverdue() }
            VaccinationFilter.COMPLETED -> allVaccinations.filter {
                it.status == VaccinationStatus.GIVEN
            }
        }

        // Handle empty filter results
        if (filteredRecords.isEmpty()) {
            showRecyclerView(false)
            showEmptyState(true)
            emptyStateText.text = when (filter) {
                VaccinationFilter.ALL -> "No vaccinations scheduled"
                VaccinationFilter.SCHEDULED -> "No scheduled vaccinations"
                VaccinationFilter.OVERDUE -> "No overdue vaccinations"
                VaccinationFilter.COMPLETED -> "No completed vaccinations"
            }
        } else {
            showRecyclerView(true)
            showEmptyState(false)
            vaccinationAdapter.updateVaccinations(filteredRecords)
        }
    }

    private fun openVaccinationDetails(record: VaccinationRecord) {
        // Open detailed view of vaccination record
        Toast.makeText(this, "Opening details for ${record.vaccineName}", Toast.LENGTH_SHORT).show()
    }

    private fun recordVaccination(record: VaccinationRecord) {
        val intent = Intent(this, RecordVaccinationActivity::class.java)
        intent.putExtra("record_id", record.recordId)
        intent.putExtra("patient_id", patientId)
        intent.putExtra("patient_name", patientName)
        intent.putExtra("vaccine_name", record.vaccineName)
        startActivity(intent)
    }

    private fun openRecordVaccinationActivity() {
        val intent = Intent(this, RecordVaccinationActivity::class.java)
        intent.putExtra("patient_id", patientId)
        intent.putExtra("patient_name", patientName)
        startActivity(intent)
    }

    private fun openVaccinationCertificate() {
        val intent = Intent(this, VaccinationCertificateActivity::class.java)
        intent.putExtra("patient_id", patientId)
        intent.putExtra("patient_name", patientName)
        startActivity(intent)
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showEmptyState(show: Boolean) {
        emptyStateText.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showRecyclerView(show: Boolean) {
        vaccinationRecyclerView.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onResume() {
        super.onResume()
        // Reload schedule when returning to this activity
        loadVaccinationSchedule()
    }
}

enum class VaccinationFilter {
    ALL, SCHEDULED, OVERDUE, COMPLETED
}
