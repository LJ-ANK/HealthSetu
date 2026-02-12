package com.example.healthsetu

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.VaccinationDriveAdapter
import com.example.healthsetu.models.VaccinationRecord
import com.example.healthsetu.services.VaccinationTrackingService
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Vaccination Drive Activity
 * Manages vaccination drives with batch processing and TabLayout interface
 * Requirements: 9.5
 */
@AndroidEntryPoint
class VaccinationDriveActivity : AppCompatActivity() {

    @Inject
    lateinit var vaccinationService: VaccinationTrackingService

    // UI Components
    private lateinit var tabLayout: TabLayout
    private lateinit var driveNameEditText: TextInputEditText
    private lateinit var driveNameLayout: TextInputLayout
    private lateinit var driveDateEditText: TextInputEditText
    private lateinit var driveDateLayout: TextInputLayout
    private lateinit var driveLocationEditText: TextInputEditText
    private lateinit var driveLocationLayout: TextInputLayout
    private lateinit var vaccineTypeSpinner: Spinner
    private lateinit var btnScanQR: MaterialButton
    private lateinit var btnManualEntry: MaterialButton
    private lateinit var vaccinationListRecyclerView: RecyclerView
    private lateinit var emptyStateText: TextView
    private lateinit var countText: TextView
    private lateinit var btnSaveDrive: MaterialButton
    private lateinit var btnClearAll: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data
    private var selectedDate: Calendar = Calendar.getInstance()
    private lateinit var vaccinationAdapter: VaccinationDriveAdapter
    private val vaccinationList = mutableListOf<VaccinationRecord>()
    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vaccination_drive)

        initializeViews()
        setupTabLayout()
        setupSpinners()
        setupRecyclerView()
        setupClickListeners()

        // Setup toolbar
        supportActionBar?.title = "Vaccination Drive"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        tabLayout = findViewById(R.id.tabLayout)
        driveNameEditText = findViewById(R.id.driveNameEditText)
        driveNameLayout = findViewById(R.id.driveNameLayout)
        driveDateEditText = findViewById(R.id.driveDateEditText)
        driveDateLayout = findViewById(R.id.driveDateLayout)
        driveLocationEditText = findViewById(R.id.driveLocationEditText)
        driveLocationLayout = findViewById(R.id.driveLocationLayout)
        vaccineTypeSpinner = findViewById(R.id.vaccineTypeSpinner)
        btnScanQR = findViewById(R.id.btnScanQR)
        btnManualEntry = findViewById(R.id.btnManualEntry)
        vaccinationListRecyclerView = findViewById(R.id.vaccinationListRecyclerView)
        emptyStateText = findViewById(R.id.emptyStateText)
        countText = findViewById(R.id.countText)
        btnSaveDrive = findViewById(R.id.btnSaveDrive)
        btnClearAll = findViewById(R.id.btnClearAll)
        progressBar = findViewById(R.id.progressBar)

        // Set default date to today
        updateDateDisplay()
    }

    private fun setupTabLayout() {
        tabLayout.addTab(tabLayout.newTab().setText("Setup Drive"))
        tabLayout.addTab(tabLayout.newTab().setText("Record Vaccinations"))
        tabLayout.addTab(tabLayout.newTab().setText("Summary"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                updateUIForTab(currentTab)
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupSpinners() {
        // Vaccine Type Spinner
        val vaccineTypes = arrayOf(
            "Select Vaccine Type",
            "BCG",
            "Hepatitis B",
            "OPV (Oral Polio)",
            "IPV (Injectable Polio)",
            "DPT",
            "Pentavalent",
            "Rotavirus",
            "PCV (Pneumococcal)",
            "Measles-Rubella",
            "JE (Japanese Encephalitis)",
            "Vitamin A",
            "DT",
            "TT (Tetanus Toxoid)",
            "HPV",
            "COVID-19"
        )
        val vaccineTypeAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            vaccineTypes
        )
        vaccineTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        vaccineTypeSpinner.adapter = vaccineTypeAdapter
    }

    private fun setupRecyclerView() {
        vaccinationAdapter = VaccinationDriveAdapter(
            onRemoveClick = { record ->
                removeVaccination(record)
            }
        )

        vaccinationListRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@VaccinationDriveActivity)
            adapter = vaccinationAdapter
        }
    }

    private fun setupClickListeners() {
        // Date picker
        driveDateEditText.setOnClickListener {
            showDatePicker()
        }

        // Scan QR button
        btnScanQR.setOnClickListener {
            scanPatientQR()
        }

        // Manual entry button
        btnManualEntry.setOnClickListener {
            manualPatientEntry()
        }

        // Save drive button
        btnSaveDrive.setOnClickListener {
            if (validateForm()) {
                saveDrive()
            }
        }

        // Clear all button
        btnClearAll.setOnClickListener {
            clearAllVaccinations()
        }
    }

    private fun updateUIForTab(tabPosition: Int) {
        when (tabPosition) {
            0 -> {
                // Setup Drive tab
                findViewById<View>(R.id.setupDriveLayout).visibility = View.VISIBLE
                findViewById<View>(R.id.recordVaccinationsLayout).visibility = View.GONE
                findViewById<View>(R.id.summaryLayout).visibility = View.GONE
            }
            1 -> {
                // Record Vaccinations tab
                findViewById<View>(R.id.setupDriveLayout).visibility = View.GONE
                findViewById<View>(R.id.recordVaccinationsLayout).visibility = View.VISIBLE
                findViewById<View>(R.id.summaryLayout).visibility = View.GONE
            }
            2 -> {
                // Summary tab
                findViewById<View>(R.id.setupDriveLayout).visibility = View.GONE
                findViewById<View>(R.id.recordVaccinationsLayout).visibility = View.GONE
                findViewById<View>(R.id.summaryLayout).visibility = View.VISIBLE
                updateSummary()
            }
        }
    }

    private fun showDatePicker() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate.set(Calendar.YEAR, year)
                selectedDate.set(Calendar.MONTH, month)
                selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                updateDateDisplay()
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    private fun updateDateDisplay() {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy (EEEE)", Locale.getDefault())
        driveDateEditText.setText(dateFormat.format(selectedDate.time))
    }

    private fun scanPatientQR() {
        val intent = Intent(this, QRCodeScannerActivity::class.java)
        intent.putExtra("scan_mode", "vaccination_drive")
        startActivityForResult(intent, QR_SCAN_REQUEST_CODE)
    }

    private fun manualPatientEntry() {
        // Open dialog or activity for manual patient entry
        Toast.makeText(this, "Manual entry not yet implemented", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == QR_SCAN_REQUEST_CODE && resultCode == RESULT_OK) {
            data?.let {
                val patientId = it.getStringExtra("patient_id")
                val patientName = it.getStringExtra("patient_name")
                
                if (patientId != null && patientName != null) {
                    addVaccinationRecord(patientId, patientName)
                }
            }
        }
    }

    private fun addVaccinationRecord(patientId: String, patientName: String) {
        if (vaccineTypeSpinner.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select a vaccine type first", Toast.LENGTH_SHORT).show()
            return
        }

        val vaccineName = vaccineTypeSpinner.selectedItem.toString()
        
        // Create vaccination record
        val record = VaccinationRecord(
            patientId = patientId,
            vaccineName = vaccineName,
            dueDate = Timestamp(selectedDate.time),
            administeredDate = Timestamp(selectedDate.time)
        )

        vaccinationList.add(record)
        updateVaccinationList()
        
        Toast.makeText(
            this,
            "Added $vaccineName for $patientName",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun removeVaccination(record: VaccinationRecord) {
        vaccinationList.remove(record)
        updateVaccinationList()
    }

    private fun clearAllVaccinations() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Clear All")
            .setMessage("Are you sure you want to clear all vaccination records?")
            .setPositiveButton("Clear") { _, _ ->
                vaccinationList.clear()
                updateVaccinationList()
                Toast.makeText(this, "All records cleared", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateVaccinationList() {
        countText.text = "Total: ${vaccinationList.size} vaccinations"
        
        if (vaccinationList.isEmpty()) {
            vaccinationListRecyclerView.visibility = View.GONE
            emptyStateText.visibility = View.VISIBLE
        } else {
            vaccinationListRecyclerView.visibility = View.VISIBLE
            emptyStateText.visibility = View.GONE
            vaccinationAdapter.updateVaccinations(vaccinationList)
        }
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate drive name
        if (driveNameEditText.text.isNullOrBlank()) {
            driveNameLayout.error = "Drive name is required"
            isValid = false
        } else {
            driveNameLayout.error = null
        }

        // Validate location
        if (driveLocationEditText.text.isNullOrBlank()) {
            driveLocationLayout.error = "Location is required"
            isValid = false
        } else {
            driveLocationLayout.error = null
        }

        // Validate vaccination list
        if (vaccinationList.isEmpty()) {
            Toast.makeText(this, "Please add at least one vaccination", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun saveDrive() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val result = vaccinationService.recordVaccinationDrive(
                    driveName = driveNameEditText.text.toString().trim(),
                    driveDate = Timestamp(selectedDate.time),
                    location = driveLocationEditText.text.toString().trim(),
                    vaccinations = vaccinationList
                )

                result.onSuccess { driveResult ->
                    Toast.makeText(
                        this@VaccinationDriveActivity,
                        "Vaccination drive saved! ${driveResult.successfulVaccinations}/${driveResult.totalVaccinations} successful",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }.onFailure { error ->
                    Toast.makeText(
                        this@VaccinationDriveActivity,
                        "Failed to save drive: ${error.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@VaccinationDriveActivity,
                    "Error saving drive: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateSummary() {
        // Update summary tab with statistics
        findViewById<TextView>(R.id.summaryDriveNameText).text = 
            driveNameEditText.text.toString().ifBlank { "Unnamed Drive" }
        findViewById<TextView>(R.id.summaryDateText).text = 
            driveDateEditText.text.toString()
        findViewById<TextView>(R.id.summaryLocationText).text = 
            driveLocationEditText.text.toString().ifBlank { "No location" }
        findViewById<TextView>(R.id.summaryTotalText).text = 
            "Total Vaccinations: ${vaccinationList.size}"
        
        // Group by vaccine type
        val vaccineGroups = vaccinationList.groupBy { it.vaccineName }
        val summaryText = buildString {
            vaccineGroups.forEach { (vaccine, records) ->
                append("$vaccine: ${records.size}\n")
            }
        }
        findViewById<TextView>(R.id.summaryBreakdownText).text = 
            summaryText.ifBlank { "No vaccinations recorded" }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnSaveDrive.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    companion object {
        private const val QR_SCAN_REQUEST_CODE = 1002
    }
}
