package com.example.healthsetu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.example.healthsetu.components.HelpDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Medicine Delivery Activity
 * Tracks medicine distribution to patients
 * Requirements: 2.5 - Medicine Distribution Tracking
 */
@AndroidEntryPoint
class MedicineDeliveryActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService

    @Inject
    lateinit var firestore: FirebaseFirestore

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // UI Components
    private lateinit var patientSearchInput: TextInputEditText
    private lateinit var selectedPatientText: TextView
    private lateinit var medicineNameSpinner: AutoCompleteTextView
    private lateinit var quantityInput: TextInputEditText
    private lateinit var dosageSpinner: AutoCompleteTextView
    private lateinit var durationSpinner: AutoCompleteTextView
    private lateinit var notesInput: TextInputEditText
    private lateinit var btnRecordDelivery: MaterialButton
    private lateinit var deliveryHistoryRecyclerView: RecyclerView
    private lateinit var emptyDeliveryState: LinearLayout
    private lateinit var progressBar: ProgressBar

    // Data
    private var selectedPatientId: String? = null
    private var selectedPatientName: String? = null
    private lateinit var deliveryAdapter: MedicineDeliveryAdapter
    private val deliveryHistory = mutableListOf<MedicineDelivery>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medicine_delivery)

        initializeViews()
        setupSpinners()
        setupRecyclerView()
        setupClickListeners()
        loadDeliveryHistory()

        // Setup toolbar
        supportActionBar?.title = "Medicine Delivery"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        patientSearchInput = findViewById(R.id.patientSearchInput)
        selectedPatientText = findViewById(R.id.selectedPatientText)
        medicineNameSpinner = findViewById(R.id.medicineNameSpinner)
        quantityInput = findViewById(R.id.quantityInput)
        dosageSpinner = findViewById(R.id.dosageSpinner)
        durationSpinner = findViewById(R.id.durationSpinner)
        notesInput = findViewById(R.id.notesInput)
        btnRecordDelivery = findViewById(R.id.btnRecordDelivery)
        deliveryHistoryRecyclerView = findViewById(R.id.deliveryHistoryRecyclerView)
        emptyDeliveryState = findViewById(R.id.emptyDeliveryState)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupSpinners() {
        // Medicine Name Spinner
        val medicines = CommonMedicines.medicines
        val medicineAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, medicines)
        medicineNameSpinner.setAdapter(medicineAdapter)

        // Dosage Spinner
        val dosages = DosageFrequency.frequencies
        val dosageAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, dosages)
        dosageSpinner.setAdapter(dosageAdapter)

        // Duration Spinner
        val durations = TreatmentDuration.durations
        val durationAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, durations)
        durationSpinner.setAdapter(durationAdapter)
    }

    private fun setupRecyclerView() {
        deliveryAdapter = MedicineDeliveryAdapter(deliveryHistory)
        deliveryHistoryRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MedicineDeliveryActivity)
            adapter = deliveryAdapter
        }
    }

    private fun setupClickListeners() {
        // Patient search
        patientSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                if (query.length >= 2) {
                    searchPatients(query)
                }
            }
        })

        // Record delivery button
        btnRecordDelivery.setOnClickListener {
            if (validateForm()) {
                recordDelivery()
            }
        }
    }

    private fun searchPatients(query: String) {
        lifecycleScope.launch {
            try {
                val result = healthCardService.getAllVillagerProfiles()
                when (result) {
                    is Result.Success -> {
                        val matchingPatients = result.data.filter {
                            it.personalInfo.name.contains(query, ignoreCase = true) ||
                            it.id.contains(query, ignoreCase = true)
                        }
                        
                        if (matchingPatients.isNotEmpty()) {
                            // For simplicity, select the first match
                            val patient = matchingPatients.first()
                            selectedPatientId = patient.id
                            selectedPatientName = patient.personalInfo.name
                            selectedPatientText.text = "Selected: ${patient.personalInfo.name} (ID: ${patient.id})"
                            selectedPatientText.setTextColor(getColor(R.color.text_primary))
                        } else {
                            selectedPatientId = null
                            selectedPatientName = null
                            selectedPatientText.text = "No patient found"
                            selectedPatientText.setTextColor(getColor(R.color.accent_red))
                        }
                    }
                    is Result.Error -> {
                        Toast.makeText(this@MedicineDeliveryActivity, "Error searching patients", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MedicineDelivery", "Error searching patients", e)
            }
        }
    }

    private fun loadDeliveryHistory() {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val healthWorkerId = auth.currentUser?.uid ?: ""
                
                val deliveries = firestore.collection("medicine_deliveries")
                    .whereEqualTo("deliveredBy", healthWorkerId)
                    .orderBy("deliveryDate", Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()
                    .toObjects(MedicineDelivery::class.java)
                
                deliveryHistory.clear()
                deliveryHistory.addAll(deliveries)
                updateDeliveryList()
            } catch (e: Exception) {
                android.util.Log.e("MedicineDelivery", "Error loading delivery history", e)
                Toast.makeText(this@MedicineDeliveryActivity, "Error loading history", Toast.LENGTH_SHORT).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateDeliveryList() {
        if (deliveryHistory.isEmpty()) {
            deliveryHistoryRecyclerView.visibility = View.GONE
            emptyDeliveryState.visibility = View.VISIBLE
        } else {
            deliveryHistoryRecyclerView.visibility = View.VISIBLE
            emptyDeliveryState.visibility = View.GONE
            deliveryAdapter.notifyDataSetChanged()
        }
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate patient selection
        if (selectedPatientId == null) {
            Toast.makeText(this, "Please search and select a patient", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Validate medicine name
        if (medicineNameSpinner.text.isNullOrBlank()) {
            medicineNameSpinner.error = "Medicine name is required"
            isValid = false
        }

        // Validate quantity
        if (quantityInput.text.isNullOrBlank() || quantityInput.text.toString().toIntOrNull() == null) {
            quantityInput.error = "Valid quantity is required"
            isValid = false
        }

        // Validate dosage
        if (dosageSpinner.text.isNullOrBlank()) {
            dosageSpinner.error = "Dosage is required"
            isValid = false
        }

        // Validate duration
        if (durationSpinner.text.isNullOrBlank()) {
            durationSpinner.error = "Duration is required"
            isValid = false
        }

        return isValid
    }

    private fun recordDelivery() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val healthWorkerId = auth.currentUser?.uid ?: ""
                
                val delivery = MedicineDelivery(
                    id = UUID.randomUUID().toString(),
                    patientId = selectedPatientId ?: "",
                    patientName = selectedPatientName ?: "",
                    medicineName = medicineNameSpinner.text.toString().trim(),
                    quantity = quantityInput.text.toString().toInt(),
                    dosage = dosageSpinner.text.toString().trim(),
                    duration = durationSpinner.text.toString().trim(),
                    deliveredBy = healthWorkerId,
                    deliveryDate = Timestamp.now(),
                    notes = notesInput.text.toString().trim(),
                    syncStatus = SyncStatus.PENDING
                )

                // Save to Firestore
                firestore.collection("medicine_deliveries")
                    .document(delivery.id)
                    .set(delivery)
                    .addOnSuccessListener {
                        Toast.makeText(
                            this@MedicineDeliveryActivity,
                            "Medicine delivery recorded successfully",
                            Toast.LENGTH_LONG
                        ).show()
                        
                        // Clear form
                        clearForm()
                        
                        // Reload history
                        loadDeliveryHistory()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(
                            this@MedicineDeliveryActivity,
                            "Failed to record delivery: ${error.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        showLoading(false)
                    }
            } catch (e: Exception) {
                android.util.Log.e("MedicineDelivery", "Error recording delivery", e)
                Toast.makeText(
                    this@MedicineDeliveryActivity,
                    "Error recording delivery: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                showLoading(false)
            }
        }
    }

    private fun clearForm() {
        patientSearchInput.text?.clear()
        selectedPatientId = null
        selectedPatientName = null
        selectedPatientText.text = "No patient selected"
        selectedPatientText.setTextColor(getColor(R.color.text_secondary))
        medicineNameSpinner.text?.clear()
        quantityInput.text?.clear()
        dosageSpinner.text?.clear()
        durationSpinner.text?.clear()
        notesInput.text?.clear()
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnRecordDelivery.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}

/**
 * Adapter for medicine delivery history
 */
class MedicineDeliveryAdapter(
    private val deliveries: List<MedicineDelivery>
) : RecyclerView.Adapter<MedicineDeliveryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val medicineNameText: TextView = view.findViewById(R.id.medicineNameText)
        val quantityText: TextView = view.findViewById(R.id.quantityText)
        val patientNameText: TextView = view.findViewById(R.id.patientNameText)
        val dosageText: TextView = view.findViewById(R.id.dosageText)
        val durationText: TextView = view.findViewById(R.id.durationText)
        val deliveryDateText: TextView = view.findViewById(R.id.deliveryDateText)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medicine_delivery, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val delivery = deliveries[position]
        
        holder.medicineNameText.text = delivery.medicineName
        holder.quantityText.text = "x${delivery.quantity}"
        holder.patientNameText.text = delivery.patientName
        holder.dosageText.text = "Dosage: ${delivery.dosage}"
        holder.durationText.text = delivery.duration
        
        // Format date
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        holder.deliveryDateText.text = "Delivered on: ${dateFormat.format(delivery.deliveryDate.toDate())}"
    }

    override fun getItemCount() = deliveries.size
}
