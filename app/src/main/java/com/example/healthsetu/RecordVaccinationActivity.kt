package com.example.healthsetu

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.InjectionSite
import com.example.healthsetu.models.VaccinationRecord
import com.example.healthsetu.services.VaccinationTrackingService
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Record Vaccination Activity
 * Allows health workers to record administered vaccinations with QR code scanning
 * Requirements: 9.2, 9.3
 */
@AndroidEntryPoint
class RecordVaccinationActivity : AppCompatActivity() {

    @Inject
    lateinit var vaccinationService: VaccinationTrackingService

    // Patient Information
    private lateinit var patientNameText: TextView
    private lateinit var patientIdText: TextView

    // Vaccination Form
    private lateinit var vaccineNameEditText: TextInputEditText
    private lateinit var vaccineNameLayout: TextInputLayout
    private lateinit var administeredDateEditText: TextInputEditText
    private lateinit var administeredDateLayout: TextInputLayout
    private lateinit var administeredTimeEditText: TextInputEditText
    private lateinit var administeredTimeLayout: TextInputLayout
    private lateinit var batchNumberEditText: TextInputEditText
    private lateinit var batchNumberLayout: TextInputLayout
    private lateinit var manufacturerEditText: TextInputEditText
    private lateinit var manufacturerLayout: TextInputLayout
    private lateinit var healthFacilityEditText: TextInputEditText
    private lateinit var healthFacilityLayout: TextInputLayout
    private lateinit var injectionSiteSpinner: Spinner
    private lateinit var notesEditText: TextInputEditText

    // Action Buttons
    private lateinit var btnScanQR: MaterialButton
    private lateinit var btnSaveVaccination: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data
    private var patientId: String = ""
    private var patientName: String = ""
    private var recordId: String? = null
    private var vaccineName: String? = null
    private var selectedDate: Calendar = Calendar.getInstance()
    private var selectedTime: Calendar = Calendar.getInstance()
    private var healthWorkerId: String = "hw_current" // TODO: Get from auth
    private var healthWorkerName: String = "Current Health Worker" // TODO: Get from auth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record_vaccination)

        // Get data from intent
        patientId = intent.getStringExtra("patient_id") ?: ""
        patientName = intent.getStringExtra("patient_name") ?: ""
        recordId = intent.getStringExtra("record_id")
        vaccineName = intent.getStringExtra("vaccine_name")

        initializeViews()
        setupSpinners()
        setupClickListeners()

        // Pre-fill vaccine name if provided
        vaccineName?.let {
            vaccineNameEditText.setText(it)
        }

        // Setup toolbar
        supportActionBar?.title = "Record Vaccination"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        // Patient Information
        patientNameText = findViewById(R.id.patientNameText)
        patientIdText = findViewById(R.id.patientIdText)

        // Vaccination Form
        vaccineNameEditText = findViewById(R.id.vaccineNameEditText)
        vaccineNameLayout = findViewById(R.id.vaccineNameLayout)
        administeredDateEditText = findViewById(R.id.administeredDateEditText)
        administeredDateLayout = findViewById(R.id.administeredDateLayout)
        administeredTimeEditText = findViewById(R.id.administeredTimeEditText)
        administeredTimeLayout = findViewById(R.id.administeredTimeLayout)
        batchNumberEditText = findViewById(R.id.batchNumberEditText)
        batchNumberLayout = findViewById(R.id.batchNumberLayout)
        manufacturerEditText = findViewById(R.id.manufacturerEditText)
        manufacturerLayout = findViewById(R.id.manufacturerLayout)
        healthFacilityEditText = findViewById(R.id.healthFacilityEditText)
        healthFacilityLayout = findViewById(R.id.healthFacilityLayout)
        injectionSiteSpinner = findViewById(R.id.injectionSiteSpinner)
        notesEditText = findViewById(R.id.notesEditText)

        // Action Buttons
        btnScanQR = findViewById(R.id.btnScanQR)
        btnSaveVaccination = findViewById(R.id.btnSaveVaccination)
        btnCancel = findViewById(R.id.btnCancel)
        progressBar = findViewById(R.id.progressBar)

        // Set patient information
        patientNameText.text = patientName
        patientIdText.text = "ID: $patientId"

        // Set default date and time to now
        updateDateDisplay()
        updateTimeDisplay()
    }

    private fun setupSpinners() {
        // Injection Site Spinner
        val injectionSites = arrayOf(
            "Left Arm",
            "Right Arm",
            "Left Thigh",
            "Right Thigh",
            "Oral",
            "Nasal",
            "Other"
        )
        val injectionSiteAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            injectionSites
        )
        injectionSiteAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        injectionSiteSpinner.adapter = injectionSiteAdapter
    }

    private fun setupClickListeners() {
        // Date picker
        administeredDateEditText.setOnClickListener {
            showDatePicker()
        }

        // Time picker
        administeredTimeEditText.setOnClickListener {
            showTimePicker()
        }

        // Scan QR button
        btnScanQR.setOnClickListener {
            openQRScanner()
        }

        // Save button
        btnSaveVaccination.setOnClickListener {
            if (validateForm()) {
                saveVaccination()
            }
        }

        // Cancel button
        btnCancel.setOnClickListener {
            finish()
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

        // Set maximum date to today
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun showTimePicker() {
        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedTime.set(Calendar.MINUTE, minute)
                updateTimeDisplay()
            },
            selectedTime.get(Calendar.HOUR_OF_DAY),
            selectedTime.get(Calendar.MINUTE),
            false
        )
        timePickerDialog.show()
    }

    private fun updateDateDisplay() {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy (EEEE)", Locale.getDefault())
        administeredDateEditText.setText(dateFormat.format(selectedDate.time))
    }

    private fun updateTimeDisplay() {
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        administeredTimeEditText.setText(timeFormat.format(selectedTime.time))
    }

    private fun openQRScanner() {
        val intent = Intent(this, QRCodeScannerActivity::class.java)
        intent.putExtra("scan_mode", "vaccination")
        startActivityForResult(intent, QR_SCAN_REQUEST_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == QR_SCAN_REQUEST_CODE && resultCode == RESULT_OK) {
            data?.let {
                val scannedData = it.getStringExtra("qr_data")
                // Parse scanned data and populate form
                scannedData?.let { qrData ->
                    parseQRData(qrData)
                }
            }
        }
    }

    private fun parseQRData(qrData: String) {
        // Parse QR code data and populate form fields
        // This is a simplified implementation
        Toast.makeText(this, "QR Code scanned: $qrData", Toast.LENGTH_SHORT).show()
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate vaccine name
        if (vaccineNameEditText.text.isNullOrBlank()) {
            vaccineNameLayout.error = "Vaccine name is required"
            isValid = false
        } else {
            vaccineNameLayout.error = null
        }

        // Validate batch number
        if (batchNumberEditText.text.isNullOrBlank()) {
            batchNumberLayout.error = "Batch number is required"
            isValid = false
        } else {
            batchNumberLayout.error = null
        }

        // Validate manufacturer
        if (manufacturerEditText.text.isNullOrBlank()) {
            manufacturerLayout.error = "Manufacturer is required"
            isValid = false
        } else {
            manufacturerLayout.error = null
        }

        // Validate health facility
        if (healthFacilityEditText.text.isNullOrBlank()) {
            healthFacilityLayout.error = "Health facility is required"
            isValid = false
        } else {
            healthFacilityLayout.error = null
        }

        return isValid
    }

    private fun saveVaccination() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val administeredDateTime = Calendar.getInstance()
                administeredDateTime.set(Calendar.YEAR, selectedDate.get(Calendar.YEAR))
                administeredDateTime.set(Calendar.MONTH, selectedDate.get(Calendar.MONTH))
                administeredDateTime.set(Calendar.DAY_OF_MONTH, selectedDate.get(Calendar.DAY_OF_MONTH))
                administeredDateTime.set(Calendar.HOUR_OF_DAY, selectedTime.get(Calendar.HOUR_OF_DAY))
                administeredDateTime.set(Calendar.MINUTE, selectedTime.get(Calendar.MINUTE))

                val injectionSite = when (injectionSiteSpinner.selectedItemPosition) {
                    0 -> InjectionSite.LEFT_ARM
                    1 -> InjectionSite.RIGHT_ARM
                    2 -> InjectionSite.LEFT_THIGH
                    3 -> InjectionSite.RIGHT_THIGH
                    4 -> InjectionSite.ORAL
                    5 -> InjectionSite.NASAL
                    else -> InjectionSite.OTHER
                }

                val id = recordId
                val result = if (id != null) {
                    // Update existing vaccination record
                    vaccinationService.recordVaccinationGiven(
                        recordId = id,
                        administeredDate = Timestamp(administeredDateTime.time),
                        administeredBy = healthWorkerId,
                        administeredByName = healthWorkerName,
                        healthFacility = healthFacilityEditText.text.toString().trim(),
                        batchNumber = batchNumberEditText.text.toString().trim(),
                        manufacturer = manufacturerEditText.text.toString().trim(),
                        siteOfInjection = injectionSite,
                        notes = notesEditText.text.toString().trim()
                    )
                } else {
                    // Create new vaccination record
                    // This would require a different service method
                    // For now, show a message
                    Toast.makeText(
                        this@RecordVaccinationActivity,
                        "Creating new vaccination records not yet implemented",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                result.onSuccess {
                    Toast.makeText(
                        this@RecordVaccinationActivity,
                        "Vaccination recorded successfully!",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }.onFailure { error ->
                    Toast.makeText(
                        this@RecordVaccinationActivity,
                        "Failed to record vaccination: ${error.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@RecordVaccinationActivity,
                    "Error recording vaccination: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnSaveVaccination.isEnabled = !show
        btnCancel.isEnabled = !show
        btnScanQR.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    companion object {
        private const val QR_SCAN_REQUEST_CODE = 1001
    }
}
