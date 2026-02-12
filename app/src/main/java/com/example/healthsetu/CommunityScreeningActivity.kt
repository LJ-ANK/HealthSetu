package com.example.healthsetu

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.components.HelpDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Community Screening Activity
 * Manages community health screening events with batch patient processing
 * Requirements: 2.4 - Community Health Screening
 */
@AndroidEntryPoint
class CommunityScreeningActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService

    @Inject
    lateinit var firestore: FirebaseFirestore

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // UI Components
    private lateinit var eventDateInput: TextInputEditText
    private lateinit var locationInput: TextInputEditText
    private lateinit var screeningTypeSpinner: AutoCompleteTextView
    private lateinit var btnScanPatientQR: MaterialButton
    private lateinit var btnManualPatientEntry: MaterialButton
    private lateinit var screenedPatientsRecyclerView: RecyclerView
    private lateinit var emptyPatientsState: LinearLayout
    private lateinit var patientCountText: TextView
    private lateinit var totalScreenedText: TextView
    private lateinit var highRiskCountText: TextView
    private lateinit var btnSaveEvent: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data
    private var selectedDate: Calendar = Calendar.getInstance()
    private lateinit var screeningAdapter: ScreenedPatientAdapter
    private val screenedPatients = mutableListOf<ScreeningRecord>()
    private var currentScreeningType: ScreeningType = ScreeningType.GENERAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_community_screening)

        initializeViews()
        setupSpinner()
        setupRecyclerView()
        setupClickListeners()

        // Setup toolbar
        supportActionBar?.title = "Community Screening"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        eventDateInput = findViewById(R.id.eventDateInput)
        locationInput = findViewById(R.id.locationInput)
        screeningTypeSpinner = findViewById(R.id.screeningTypeSpinner)
        btnScanPatientQR = findViewById(R.id.btnScanPatientQR)
        btnManualPatientEntry = findViewById(R.id.btnManualPatientEntry)
        screenedPatientsRecyclerView = findViewById(R.id.screenedPatientsRecyclerView)
        emptyPatientsState = findViewById(R.id.emptyPatientsState)
        patientCountText = findViewById(R.id.patientCountText)
        totalScreenedText = findViewById(R.id.totalScreenedText)
        highRiskCountText = findViewById(R.id.highRiskCountText)
        btnSaveEvent = findViewById(R.id.btnSaveEvent)
        progressBar = findViewById(R.id.progressBar)

        // Set default date to today
        updateDateDisplay()
    }

    private fun setupSpinner() {
        val screeningTypes = ScreeningType.getDisplayNames()
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, screeningTypes)
        screeningTypeSpinner.setAdapter(adapter)
        screeningTypeSpinner.setText(ScreeningType.GENERAL.displayName, false)
        
        screeningTypeSpinner.setOnItemClickListener { _, _, position, _ ->
            currentScreeningType = ScreeningType.values()[position]
        }
    }

    private fun setupRecyclerView() {
        screeningAdapter = ScreenedPatientAdapter(screenedPatients)
        screenedPatientsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@CommunityScreeningActivity)
            adapter = screeningAdapter
        }
    }

    private fun setupClickListeners() {
        // Date picker
        eventDateInput.setOnClickListener {
            showDatePicker()
        }

        // Scan QR button
        btnScanPatientQR.setOnClickListener {
            scanPatientQR()
        }

        // Manual entry button
        btnManualPatientEntry.setOnClickListener {
            showManualEntryDialog()
        }

        // Save event button
        btnSaveEvent.setOnClickListener {
            if (validateForm()) {
                saveScreeningEvent()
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
        eventDateInput.setText(dateFormat.format(selectedDate.time))
    }

    private fun scanPatientQR() {
        try {
            val intent = Intent(this, QRCodeScannerActivity::class.java)
            intent.putExtra("scan_mode", "screening")
            startActivityForResult(intent, QR_SCAN_REQUEST_CODE)
        } catch (e: Exception) {
            android.util.Log.e("CommunityScreening", "Error launching QR scanner", e)
            Toast.makeText(this, "Error opening QR scanner: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showManualEntryDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_screening_record, null)
        
        val patientNameInput = dialogView.findViewById<TextInputEditText>(R.id.patientNameInput)
        val systolicInput = dialogView.findViewById<TextInputEditText>(R.id.systolicInput)
        val diastolicInput = dialogView.findViewById<TextInputEditText>(R.id.diastolicInput)
        val temperatureInput = dialogView.findViewById<TextInputEditText>(R.id.temperatureInput)
        val weightInput = dialogView.findViewById<TextInputEditText>(R.id.weightInput)
        val heightInput = dialogView.findViewById<TextInputEditText>(R.id.heightInput)
        val bloodSugarInput = dialogView.findViewById<TextInputEditText>(R.id.bloodSugarInput)
        val notesInput = dialogView.findViewById<TextInputEditText>(R.id.notesInput)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<MaterialButton>(R.id.btnCancelScreening).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnSaveScreening).setOnClickListener {
            val patientName = patientNameInput.text.toString().trim()
            
            if (patientName.isBlank()) {
                Toast.makeText(this, "Patient name is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Parse vitals
            val bloodPressure = if (!systolicInput.text.isNullOrBlank() && !diastolicInput.text.isNullOrBlank()) {
                try {
                    BloodPressure(
                        systolicInput.text.toString().toInt(),
                        diastolicInput.text.toString().toInt()
                    )
                } catch (e: Exception) {
                    null
                }
            } else null

            val temperature = temperatureInput.text.toString().toDoubleOrNull()
            val weight = weightInput.text.toString().toDoubleOrNull()
            val height = heightInput.text.toString().toDoubleOrNull()
            val bloodSugar = bloodSugarInput.text.toString().toDoubleOrNull()
            val notes = notesInput.text.toString().trim()

            // Create screening record
            val record = ScreeningRecord(
                patientId = UUID.randomUUID().toString(),
                patientName = patientName,
                bloodPressure = bloodPressure,
                temperature = temperature,
                weight = weight,
                height = height,
                bloodSugar = bloodSugar,
                isHighRisk = false, // Will be calculated
                notes = notes,
                screenedAt = Timestamp.now()
            )

            // Calculate high risk
            val recordWithRisk = record.copy(isHighRisk = record.calculateHighRisk())
            
            addScreeningRecord(recordWithRisk)
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == QR_SCAN_REQUEST_CODE && resultCode == RESULT_OK) {
            data?.let {
                val patientId = it.getStringExtra("patient_id")
                val patientName = it.getStringExtra("patient_name")
                
                if (patientId != null && patientName != null) {
                    // Show screening dialog for this patient
                    showManualEntryDialog()
                }
            }
        }
    }

    private fun addScreeningRecord(record: ScreeningRecord) {
        screenedPatients.add(record)
        updatePatientList()
        updateSummary()
        
        Toast.makeText(
            this,
            "Added screening for ${record.patientName}",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updatePatientList() {
        patientCountText.text = screenedPatients.size.toString()
        
        if (screenedPatients.isEmpty()) {
            screenedPatientsRecyclerView.visibility = View.GONE
            emptyPatientsState.visibility = View.VISIBLE
        } else {
            screenedPatientsRecyclerView.visibility = View.VISIBLE
            emptyPatientsState.visibility = View.GONE
            screeningAdapter.notifyDataSetChanged()
        }
    }

    private fun updateSummary() {
        val totalScreened = screenedPatients.size
        val highRiskCount = screenedPatients.count { it.isHighRisk }
        
        totalScreenedText.text = totalScreened.toString()
        highRiskCountText.text = highRiskCount.toString()
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate location
        if (locationInput.text.isNullOrBlank()) {
            locationInput.error = "Location is required"
            isValid = false
        } else {
            locationInput.error = null
        }

        // Validate screening list
        if (screenedPatients.isEmpty()) {
            Toast.makeText(this, "Please add at least one patient screening", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun saveScreeningEvent() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val healthWorkerId = auth.currentUser?.uid ?: ""
                
                val screeningEvent = ScreeningEvent(
                    id = UUID.randomUUID().toString(),
                    date = selectedDate.timeInMillis,
                    location = locationInput.text.toString().trim(),
                    screeningType = currentScreeningType,
                    conductedBy = healthWorkerId,
                    patients = screenedPatients,
                    createdAt = Timestamp.now(),
                    syncStatus = SyncStatus.PENDING
                )

                // Save to Firestore
                firestore.collection("screening_events")
                    .document(screeningEvent.id)
                    .set(screeningEvent)
                    .addOnSuccessListener {
                        val summary = screeningEvent.getSummary()
                        Toast.makeText(
                            this@CommunityScreeningActivity,
                            "Screening event saved! ${summary.totalScreened} patients screened, ${summary.highRiskCount} high risk",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(
                            this@CommunityScreeningActivity,
                            "Failed to save event: ${error.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        showLoading(false)
                    }
            } catch (e: Exception) {
                android.util.Log.e("CommunityScreening", "Error saving screening event", e)
                Toast.makeText(
                    this@CommunityScreeningActivity,
                    "Error saving event: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                showLoading(false)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnSaveEvent.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
    
    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.menu_help, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_help -> {
                HelpDialogFragment.getCommunityScreeningHelp()
                    .show(supportFragmentManager, "help_dialog")
                true
            }
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        private const val QR_SCAN_REQUEST_CODE = 1003
    }
}

/**
 * Adapter for screened patients list
 */
class ScreenedPatientAdapter(
    private val patients: List<ScreeningRecord>
) : RecyclerView.Adapter<ScreenedPatientAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val patientNameText: TextView = view.findViewById(R.id.patientNameText)
        val highRiskBadge: TextView = view.findViewById(R.id.highRiskBadge)
        val bpText: TextView = view.findViewById(R.id.bpText)
        val tempText: TextView = view.findViewById(R.id.tempText)
        val sugarText: TextView = view.findViewById(R.id.sugarText)
        val notesText: TextView = view.findViewById(R.id.notesText)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_screened_patient, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val patient = patients[position]
        
        holder.patientNameText.text = patient.patientName
        
        // Show high risk badge
        holder.highRiskBadge.visibility = if (patient.isHighRisk) View.VISIBLE else View.GONE
        
        // Blood pressure
        holder.bpText.text = patient.bloodPressure?.let {
            "${it.systolic}/${it.diastolic}"
        } ?: "--/--"
        
        // Temperature
        holder.tempText.text = patient.temperature?.let {
            String.format("%.1f°C", it)
        } ?: "--°C"
        
        // Blood sugar
        holder.sugarText.text = patient.bloodSugar?.let {
            String.format("%.0f", it)
        } ?: "--"
        
        // Notes
        if (patient.notes.isNotBlank()) {
            holder.notesText.text = patient.notes
            holder.notesText.visibility = View.VISIBLE
        } else {
            holder.notesText.visibility = View.GONE
        }
    }

    override fun getItemCount() = patients.size
}
