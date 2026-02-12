package com.example.healthsetu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Patient Registration Activity
 * Allows health workers to register new patients with complete health profiles
 * Requirements: 2.1, 2.2
 */
@AndroidEntryPoint
class PatientRegistrationActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService

    // Personal Information Fields
    private lateinit var nameEditText: TextInputEditText
    private lateinit var nameLayout: TextInputLayout
    private lateinit var ageEditText: TextInputEditText
    private lateinit var ageLayout: TextInputLayout
    private lateinit var genderSpinner: Spinner
    private lateinit var phoneEditText: TextInputEditText
    private lateinit var phoneLayout: TextInputLayout
    private lateinit var addressEditText: TextInputEditText
    private lateinit var addressLayout: TextInputLayout
    private lateinit var villageEditText: TextInputEditText
    private lateinit var villageLayout: TextInputLayout
    private lateinit var districtEditText: TextInputEditText
    private lateinit var stateEditText: TextInputEditText
    private lateinit var pinCodeEditText: TextInputEditText
    private lateinit var pinCodeLayout: TextInputLayout

    // Health Information Fields
    private lateinit var bloodGroupSpinner: Spinner
    private lateinit var allergiesEditText: TextInputEditText
    private lateinit var allergiesChipGroup: ChipGroup
    private lateinit var conditionsEditText: TextInputEditText
    private lateinit var conditionsChipGroup: ChipGroup
    private lateinit var medicationsEditText: TextInputEditText
    private lateinit var medicationsChipGroup: ChipGroup

    // Emergency Contact Fields
    private lateinit var emergencyNameEditText: TextInputEditText
    private lateinit var emergencyNameLayout: TextInputLayout
    private lateinit var emergencyPhoneEditText: TextInputEditText
    private lateinit var emergencyPhoneLayout: TextInputLayout
    private lateinit var emergencyRelationshipSpinner: Spinner
    
    // Risk Assignment Field (currently not used as VillagerProfile doesn't support riskLevel)
    // private lateinit var riskLevelSpinner: Spinner

    // Action Buttons
    private lateinit var btnSavePatient: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data Collections
    private val allergiesList = mutableListOf<String>()
    private val conditionsList = mutableListOf<String>()
    private val medicationsList = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_registration)

        initializeViews()
        setupSpinners()
        setupChipGroups()
        setupValidation()
        setupClickListeners()

        // Setup toolbar
        supportActionBar?.title = "Register New Patient"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        // Personal Information
        nameEditText = findViewById(R.id.nameEditText)
        nameLayout = findViewById(R.id.nameLayout)
        ageEditText = findViewById(R.id.ageEditText)
        ageLayout = findViewById(R.id.ageLayout)
        genderSpinner = findViewById(R.id.genderSpinner)
        phoneEditText = findViewById(R.id.phoneEditText)
        phoneLayout = findViewById(R.id.phoneLayout)
        addressEditText = findViewById(R.id.addressEditText)
        addressLayout = findViewById(R.id.addressLayout)
        villageEditText = findViewById(R.id.villageEditText)
        villageLayout = findViewById(R.id.villageLayout)
        districtEditText = findViewById(R.id.districtEditText)
        stateEditText = findViewById(R.id.stateEditText)
        pinCodeEditText = findViewById(R.id.pinCodeEditText)
        pinCodeLayout = findViewById(R.id.pinCodeLayout)

        // Health Information
        bloodGroupSpinner = findViewById(R.id.bloodGroupSpinner)
        allergiesEditText = findViewById(R.id.allergiesEditText)
        allergiesChipGroup = findViewById(R.id.allergiesChipGroup)
        conditionsEditText = findViewById(R.id.conditionsEditText)
        conditionsChipGroup = findViewById(R.id.conditionsChipGroup)
        medicationsEditText = findViewById(R.id.medicationsEditText)
        medicationsChipGroup = findViewById(R.id.medicationsChipGroup)

        // Emergency Contact
        emergencyNameEditText = findViewById(R.id.emergencyNameEditText)
        emergencyNameLayout = findViewById(R.id.emergencyNameLayout)
        emergencyPhoneEditText = findViewById(R.id.emergencyPhoneEditText)
        emergencyPhoneLayout = findViewById(R.id.emergencyPhoneLayout)
        emergencyRelationshipSpinner = findViewById(R.id.emergencyRelationshipSpinner)
        
        // Risk Assignment - Currently disabled as VillagerProfile doesn't support riskLevel
        // try {
        //     riskLevelSpinner = findViewById(R.id.riskLevelSpinner)
        // } catch (e: Exception) {
        //     // If not in XML, create programmatically and add to layout
        //     riskLevelSpinner = Spinner(this)
        //     android.util.Log.d("PatientRegistration", "Risk spinner not in XML, created programmatically")
        // }

        // Action Buttons
        btnSavePatient = findViewById(R.id.btnSavePatient)
        btnCancel = findViewById(R.id.btnCancel)
        progressBar = findViewById(R.id.progressBar)

        // Set default values
        districtEditText.setText("Bharuch")
        stateEditText.setText("Gujarat")
    }

    private fun setupSpinners() {
        // Gender Spinner
        val genderOptions = arrayOf("Select Gender", "Male", "Female", "Other")
        val genderAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, genderOptions)
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        genderSpinner.adapter = genderAdapter

        // Blood Group Spinner
        val bloodGroupOptions = arrayOf(
            "Select Blood Group", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown"
        )
        val bloodGroupAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, bloodGroupOptions)
        bloodGroupAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        bloodGroupSpinner.adapter = bloodGroupAdapter

        // Emergency Relationship Spinner
        val relationshipOptions = arrayOf(
            "Select Relationship", "Spouse", "Parent", "Child", "Sibling", "Relative", "Friend", "Neighbor", "Other"
        )
        val relationshipAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, relationshipOptions)
        relationshipAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        emergencyRelationshipSpinner.adapter = relationshipAdapter
        
        // Risk Level Spinner - Currently disabled
        // val riskLevelOptions = arrayOf(
        //     "Auto-Calculate (Recommended)", "Low Risk", "Medium Risk", "High Risk", "Critical"
        // )
        // val riskLevelAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, riskLevelOptions)
        // riskLevelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        // riskLevelSpinner.adapter = riskLevelAdapter
    }

    private fun setupChipGroups() {
        // Allergies
        allergiesEditText.setOnEditorActionListener { _, _, _ ->
            addAllergy()
            true
        }

        findViewById<MaterialButton>(R.id.btnAddAllergy).setOnClickListener {
            addAllergy()
        }

        // Conditions
        conditionsEditText.setOnEditorActionListener { _, _, _ ->
            addCondition()
            true
        }

        findViewById<MaterialButton>(R.id.btnAddCondition).setOnClickListener {
            addCondition()
        }

        // Medications
        medicationsEditText.setOnEditorActionListener { _, _, _ ->
            addMedication()
            true
        }

        findViewById<MaterialButton>(R.id.btnAddMedication).setOnClickListener {
            addMedication()
        }
    }

    private fun setupValidation() {
        // Real-time validation for required fields
        nameEditText.addTextChangedListener(createValidationWatcher(nameLayout, "Name is required"))
        ageEditText.addTextChangedListener(createAgeValidationWatcher())
        phoneEditText.addTextChangedListener(createPhoneValidationWatcher())
        villageEditText.addTextChangedListener(createValidationWatcher(villageLayout, "Village is required"))
        pinCodeEditText.addTextChangedListener(createPinCodeValidationWatcher())
        emergencyNameEditText.addTextChangedListener(createValidationWatcher(emergencyNameLayout, "Emergency contact name is required"))
        emergencyPhoneEditText.addTextChangedListener(createEmergencyPhoneValidationWatcher())
    }

    private fun setupClickListeners() {
        btnSavePatient.setOnClickListener {
            if (validateForm()) {
                savePatient()
            }
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun addAllergy() {
        val allergy = allergiesEditText.text.toString().trim()
        if (allergy.isNotEmpty() && !allergiesList.contains(allergy)) {
            allergiesList.add(allergy)
            addChip(allergiesChipGroup, allergy) { allergiesList.remove(allergy) }
            allergiesEditText.text?.clear()
        }
    }

    private fun addCondition() {
        val condition = conditionsEditText.text.toString().trim()
        if (condition.isNotEmpty() && !conditionsList.contains(condition)) {
            conditionsList.add(condition)
            addChip(conditionsChipGroup, condition) { conditionsList.remove(condition) }
            conditionsEditText.text?.clear()
        }
    }

    private fun addMedication() {
        val medication = medicationsEditText.text.toString().trim()
        if (medication.isNotEmpty() && !medicationsList.contains(medication)) {
            medicationsList.add(medication)
            addChip(medicationsChipGroup, medication) { medicationsList.remove(medication) }
            medicationsEditText.text?.clear()
        }
    }

    private fun addChip(chipGroup: ChipGroup, text: String, onRemove: () -> Unit) {
        val chip = Chip(this)
        chip.text = text
        chip.isCloseIconVisible = true
        chip.setOnCloseIconClickListener {
            chipGroup.removeView(chip)
            onRemove()
        }
        chipGroup.addView(chip)
    }

    private fun createValidationWatcher(layout: TextInputLayout, errorMessage: String): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.isNullOrBlank()) {
                    layout.error = errorMessage
                } else {
                    layout.error = null
                }
            }
        }
    }

    private fun createAgeValidationWatcher(): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val age = s.toString().toIntOrNull()
                when {
                    s.isNullOrBlank() -> ageLayout.error = "Age is required"
                    age == null -> ageLayout.error = "Please enter a valid age"
                    age <= 0 || age > 150 -> ageLayout.error = "Age must be between 1 and 150"
                    else -> ageLayout.error = null
                }
            }
        }
    }

    private fun createPhoneValidationWatcher(): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val phone = s.toString().trim()
                when {
                    phone.isBlank() -> phoneLayout.error = "Phone number is required"
                    !phone.matches(Regex("^[0-9]{10}$")) -> phoneLayout.error = "Please enter a valid 10-digit phone number"
                    else -> phoneLayout.error = null
                }
            }
        }
    }

    private fun createPinCodeValidationWatcher(): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val pinCode = s.toString().trim()
                if (pinCode.isNotEmpty() && !pinCode.matches(Regex("^[0-9]{6}$"))) {
                    pinCodeLayout.error = "PIN code must be 6 digits"
                } else {
                    pinCodeLayout.error = null
                }
            }
        }
    }

    private fun createEmergencyPhoneValidationWatcher(): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val phone = s.toString().trim()
                when {
                    phone.isBlank() -> emergencyPhoneLayout.error = "Emergency contact phone is required"
                    !phone.matches(Regex("^[0-9]{10}$")) -> emergencyPhoneLayout.error = "Please enter a valid 10-digit phone number"
                    else -> emergencyPhoneLayout.error = null
                }
            }
        }
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate required fields
        if (nameEditText.text.isNullOrBlank()) {
            nameLayout.error = "Name is required"
            isValid = false
        }

        val age = ageEditText.text.toString().toIntOrNull()
        if (age == null || age <= 0 || age > 150) {
            ageLayout.error = "Please enter a valid age between 1 and 150"
            isValid = false
        }

        if (genderSpinner.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        val phone = phoneEditText.text.toString().trim()
        if (!phone.matches(Regex("^[0-9]{10}$"))) {
            phoneLayout.error = "Please enter a valid 10-digit phone number"
            isValid = false
        }

        if (villageEditText.text.isNullOrBlank()) {
            villageLayout.error = "Village is required"
            isValid = false
        }

        val pinCode = pinCodeEditText.text.toString().trim()
        if (pinCode.isNotEmpty() && !pinCode.matches(Regex("^[0-9]{6}$"))) {
            pinCodeLayout.error = "PIN code must be 6 digits"
            isValid = false
        }

        if (emergencyNameEditText.text.isNullOrBlank()) {
            emergencyNameLayout.error = "Emergency contact name is required"
            isValid = false
        }

        val emergencyPhone = emergencyPhoneEditText.text.toString().trim()
        if (!emergencyPhone.matches(Regex("^[0-9]{10}$"))) {
            emergencyPhoneLayout.error = "Please enter a valid 10-digit emergency contact phone"
            isValid = false
        }

        if (emergencyRelationshipSpinner.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select emergency contact relationship", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun savePatient() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                android.util.Log.d("PatientRegistration", "Starting patient registration...")
                val villagerProfile = createVillagerProfile()
                android.util.Log.d("PatientRegistration", "Created villager profile object")
                
                // In real implementation, this would save to villager service
                // For now, we'll use the health card service to create a villager profile
                val healthCardResult = healthCardService.createVillagerProfile(
                    villagerProfile.personalInfo,
                    villagerProfile.emergencyContacts,
                    "health_worker_001", // Current health worker ID
                    initialHealthCard = villagerProfile.healthCard,
                    villagerId = null
                )
                
                runOnUiThread {
                    if (healthCardResult is Result.Success) {
                        android.util.Log.d("PatientRegistration", "Registration successful")
                        
                        // Show success dialog
                        androidx.appcompat.app.AlertDialog.Builder(this@PatientRegistrationActivity)
                            .setTitle("Success")
                            .setMessage("Patient '${villagerProfile.personalInfo.name}' has been registered successfully!")
                            .setPositiveButton("OK") { _, _ ->
                                setResult(RESULT_OK)
                                finish()
                            }
                            .setCancelable(false)
                            .show()
                    } else {
                        val error = (healthCardResult as Result.Error).message
                        android.util.Log.e("PatientRegistration", "Registration failed: $error")
                        
                        // Show error dialog with retry option
                        androidx.appcompat.app.AlertDialog.Builder(this@PatientRegistrationActivity)
                            .setTitle("Registration Failed")
                            .setMessage("Failed to register patient: $error\n\nWould you like to retry?")
                            .setPositiveButton("Retry") { _, _ ->
                                savePatient()
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PatientRegistration", "Exception during registration", e)
                
                runOnUiThread {
                    // Show error dialog with retry option
                    androidx.appcompat.app.AlertDialog.Builder(this@PatientRegistrationActivity)
                        .setTitle("Registration Error")
                        .setMessage("An error occurred during registration: ${e.message}\n\nWould you like to retry?")
                        .setPositiveButton("Retry") { _, _ ->
                            savePatient()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            } finally {
                showLoading(false)
            }
        }
    }

    private fun createVillagerProfile(): VillagerProfile {
        val parsedAge = ageEditText.text?.toString()?.trim()?.toIntOrNull() ?: 0
        val personalInfo = PersonalInfo(
            name = nameEditText.text.toString().trim(),
            age = parsedAge,
            gender = when (genderSpinner.selectedItemPosition) {
                1 -> Gender.MALE
                2 -> Gender.FEMALE
                3 -> Gender.OTHER
                else -> Gender.OTHER
            },
            phoneNumber = phoneEditText.text.toString().trim(),
            address = addressEditText.text.toString().trim(),
            village = villageEditText.text.toString().trim(),
            district = districtEditText.text.toString().trim(),
            state = stateEditText.text.toString().trim(),
            pinCode = pinCodeEditText.text.toString().trim()
        )

        val bloodGroup = when (bloodGroupSpinner.selectedItemPosition) {
            1 -> BloodGroup.A_POSITIVE
            2 -> BloodGroup.A_NEGATIVE
            3 -> BloodGroup.B_POSITIVE
            4 -> BloodGroup.B_NEGATIVE
            5 -> BloodGroup.AB_POSITIVE
            6 -> BloodGroup.AB_NEGATIVE
            7 -> BloodGroup.O_POSITIVE
            8 -> BloodGroup.O_NEGATIVE
            else -> BloodGroup.UNKNOWN
        }

        val allergies = allergiesList.map { allergyName ->
            Allergy(
                name = allergyName,
                severity = AllergySeverity.MILD, // Default severity
                reaction = "To be determined during consultation"
            )
        }

        val chronicConditions = conditionsList.map { conditionName ->
            ChronicCondition(
                name = conditionName,
                diagnosedDate = Timestamp.now(),
                severity = ConditionSeverity.MILD, // Default severity
                currentStatus = ConditionStatus.STABLE
            )
        }

        val medications = medicationsList.map { medicationName ->
            Medication(
                name = medicationName,
                dosage = "To be determined",
                frequency = MedicationFrequency.AS_NEEDED,
                prescribedBy = "To be updated"
            )
        }

        val healthCard = HealthCard(
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = chronicConditions,
            currentMedications = medications,
            issuedAt = Timestamp.now(),
            lastUpdated = Timestamp.now()
        )

        val emergencyContact = EmergencyContact(
            name = emergencyNameEditText.text.toString().trim(),
            relationship = when (emergencyRelationshipSpinner.selectedItemPosition) {
                1 -> Relationship.SPOUSE
                2 -> Relationship.PARENT
                3 -> Relationship.CHILD
                4 -> Relationship.SIBLING
                5 -> Relationship.RELATIVE
                6 -> Relationship.FRIEND
                7 -> Relationship.NEIGHBOR
                else -> Relationship.OTHER
            },
            phoneNumber = emergencyPhoneEditText.text.toString().trim()
        )
        
        // Get health worker assigned risk level (currently disabled)
        // val assignedRiskLevel = when (riskLevelSpinner.selectedItemPosition) {
        //     0 -> null // Auto-Calculate
        //     1 -> RiskLevel.LOW
        //     2 -> RiskLevel.MEDIUM
        //     3 -> RiskLevel.HIGH
        //     4 -> RiskLevel.CRITICAL
        //     else -> null
        // }

        return VillagerProfile(
            personalInfo = personalInfo,
            healthCard = healthCard,
            emergencyContacts = listOf(emergencyContact),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnSavePatient.isEnabled = !show
        btnCancel.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}