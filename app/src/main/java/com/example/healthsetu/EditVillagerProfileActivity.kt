package com.example.healthsetu

import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Edit Villager Profile Activity
 * Allows health workers to edit villager health information
 * Requirements: 5 - Villager Profile Editing
 */
@AndroidEntryPoint
class EditVillagerProfileActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService

    private lateinit var toolbar: Toolbar
    private lateinit var progressBar: ProgressBar
    
    // ABHA Number
    private lateinit var abhaNumberInput: TextInputEditText
    
    // Blood Group
    private lateinit var bloodGroupSpinner: AutoCompleteTextView
    
    // Allergies
    private lateinit var allergiesInput: TextInputEditText
    
    // Chronic Conditions
    private lateinit var chronicConditionsInput: TextInputEditText
    
    // Current Medications
    private lateinit var medicationsInput: TextInputEditText
    
    // Alternative Contact
    private lateinit var altContactNameInput: TextInputEditText
    private lateinit var altContactPhoneInput: TextInputEditText
    private lateinit var altContactRelationSpinner: AutoCompleteTextView
    
    // Buttons
    private lateinit var btnSave: MaterialButton
    private lateinit var btnCancel: MaterialButton
    
    private var patientId: String? = null
    private var currentProfile: VillagerProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_villager_profile)

        patientId = intent.getStringExtra("patient_id")
        if (patientId == null) {
            Toast.makeText(this, "Error: Patient ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initializeViews()
        setupToolbar()
        setupSpinners()
        setupClickListeners()
        loadPatientProfile()
    }

    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        progressBar = findViewById(R.id.progressBar)
        
        abhaNumberInput = findViewById(R.id.abhaNumberInput)
        bloodGroupSpinner = findViewById(R.id.bloodGroupSpinner)
        allergiesInput = findViewById(R.id.allergiesInput)
        chronicConditionsInput = findViewById(R.id.chronicConditionsInput)
        medicationsInput = findViewById(R.id.medicationsInput)
        
        altContactNameInput = findViewById(R.id.altContactNameInput)
        altContactPhoneInput = findViewById(R.id.altContactPhoneInput)
        altContactRelationSpinner = findViewById(R.id.altContactRelationSpinner)
        
        btnSave = findViewById(R.id.btnSave)
        btnCancel = findViewById(R.id.btnCancel)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Edit Patient Profile"
    }

    private fun setupSpinners() {
        // Blood Group Spinner
        val bloodGroups = BloodGroup.values().map { it.name.replace("_", " ") }
        val bloodGroupAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, bloodGroups)
        bloodGroupSpinner.setAdapter(bloodGroupAdapter)
        
        // Relationship Spinner
        val relationships = Relationship.values().map { it.name.replace("_", " ") }
        val relationshipAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, relationships)
        altContactRelationSpinner.setAdapter(relationshipAdapter)
    }

    private fun setupClickListeners() {
        btnSave.setOnClickListener {
            saveProfile()
        }
        
        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun loadPatientProfile() {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val result = healthCardService.getVillagerProfile(patientId!!)
                
                when (result) {
                    is Result.Success -> {
                        currentProfile = result.data
                        displayProfile(result.data)
                    }
                    is Result.Error -> {
                        Toast.makeText(
                            this@EditVillagerProfileActivity,
                            "Error loading profile: ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("EditVillagerProfile", "Error loading profile", e)
                Toast.makeText(
                    this@EditVillagerProfileActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun displayProfile(profile: VillagerProfile?) {
        if (profile == null) return

        // ABHA Number
        abhaNumberInput.setText(profile.personalInfo.abhaNumber)
        
        // Blood Group
        bloodGroupSpinner.setText(profile.healthCard.bloodGroup.name.replace("_", " "), false)
        
        // Allergies
        val allergiesText = profile.healthCard.allergies.joinToString("\n") { 
            "${it.name} (${it.severity.name}): ${it.reaction}"
        }
        allergiesInput.setText(allergiesText)
        
        // Chronic Conditions
        val conditionsText = profile.healthCard.chronicConditions.joinToString("\n") { 
            "${it.name} (${it.severity.name})"
        }
        chronicConditionsInput.setText(conditionsText)
        
        // Medications
        val medicationsText = profile.healthCard.currentMedications.joinToString("\n") { 
            "${it.name} - ${it.dosage} (${it.frequency.name})"
        }
        medicationsInput.setText(medicationsText)
        
        // Alternative Contact
        if (profile.emergencyContacts.isNotEmpty()) {
            val contact = profile.emergencyContacts.first()
            altContactNameInput.setText(contact.name)
            altContactPhoneInput.setText(contact.phoneNumber)
            altContactRelationSpinner.setText(contact.relationship.name.replace("_", " "), false)
        }
    }

    private fun saveProfile() {
        if (currentProfile == null) {
            Toast.makeText(this, "Error: Profile not loaded", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Validate ABHA number
        val abhaNumber = abhaNumberInput.text.toString().trim()
        if (abhaNumber.isNotEmpty() && !abhaNumber.matches(Regex("^[0-9]{2}-[0-9]{4}-[0-9]{4}-[0-9]{4}$"))) {
            abhaNumberInput.error = "ABHA number must be in format XX-XXXX-XXXX-XXXX"
            return
        }
        
        // Validate alternative contact phone
        val altPhone = altContactPhoneInput.text.toString().trim()
        if (altPhone.isNotEmpty() && !altPhone.matches(Regex("^[+]?[0-9]{10,15}$"))) {
            altContactPhoneInput.error = "Phone number must be 10-15 digits"
            return
        }
        
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                // Parse blood group
                val bloodGroupText = bloodGroupSpinner.text.toString().replace(" ", "_")
                val bloodGroup = try {
                    BloodGroup.valueOf(bloodGroupText)
                } catch (e: Exception) {
                    currentProfile!!.healthCard.bloodGroup
                }
                
                // Parse allergies (simple parsing - one per line)
                val allergiesText = allergiesInput.text.toString().trim()
                val allergies = if (allergiesText.isNotEmpty()) {
                    allergiesText.split("\n").mapNotNull { line ->
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            Allergy(
                                name = trimmed.substringBefore("(").trim(),
                                severity = AllergySeverity.MILD,
                                reaction = trimmed.substringAfter(":", trimmed).trim()
                            )
                        } else null
                    }
                } else emptyList()
                
                // Parse chronic conditions
                val conditionsText = chronicConditionsInput.text.toString().trim()
                val conditions = if (conditionsText.isNotEmpty()) {
                    conditionsText.split("\n").mapNotNull { line ->
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            ChronicCondition(
                                name = trimmed.substringBefore("(").trim(),
                                severity = ConditionSeverity.MILD,
                                diagnosedDate = Timestamp.now()
                            )
                        } else null
                    }
                } else emptyList()
                
                // Parse medications
                val medicationsText = medicationsInput.text.toString().trim()
                val medications = if (medicationsText.isNotEmpty()) {
                    medicationsText.split("\n").mapNotNull { line ->
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            Medication(
                                name = trimmed.substringBefore("-").trim(),
                                dosage = trimmed.substringAfter("-", "").substringBefore("(").trim(),
                                frequency = MedicationFrequency.AS_NEEDED,
                                prescribedBy = "Health Worker",
                                startDate = Timestamp.now()
                            )
                        } else null
                    }
                } else emptyList()
                
                // Parse alternative contact
                val altName = altContactNameInput.text.toString().trim()
                val altRelationText = altContactRelationSpinner.text.toString().replace(" ", "_")
                val altRelation = try {
                    Relationship.valueOf(altRelationText)
                } catch (e: Exception) {
                    Relationship.OTHER
                }
                
                val emergencyContacts = if (altName.isNotEmpty() && altPhone.isNotEmpty()) {
                    listOf(
                        EmergencyContact(
                            name = altName,
                            phoneNumber = altPhone,
                            relationship = altRelation
                        )
                    )
                } else {
                    currentProfile!!.emergencyContacts
                }
                
                // Update profile
                val updatedProfile = currentProfile!!.copy(
                    personalInfo = currentProfile!!.personalInfo.copy(
                        abhaNumber = abhaNumber
                    ),
                    healthCard = currentProfile!!.healthCard.copy(
                        bloodGroup = bloodGroup,
                        allergies = allergies,
                        chronicConditions = conditions,
                        currentMedications = medications,
                        lastUpdated = Timestamp.now()
                    ),
                    emergencyContacts = emergencyContacts,
                    updatedAt = Timestamp.now()
                )
                
                // Save to Firestore
                val result = healthCardService.updateVillagerProfile(updatedProfile)
                
                when (result) {
                    is Result.Success -> {
                        Toast.makeText(
                            this@EditVillagerProfileActivity,
                            "Profile updated successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                        setResult(RESULT_OK)
                        finish()
                    }
                    is Result.Error -> {
                        Toast.makeText(
                            this@EditVillagerProfileActivity,
                            "Error saving profile: ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("EditVillagerProfile", "Error saving profile", e)
                Toast.makeText(
                    this@EditVillagerProfileActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
        btnSave.isEnabled = !show
        btnCancel.isEnabled = !show
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
