package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.VillagerProfile
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Patient Details Activity
 * Shows detailed patient information and medical history
 * Requirement #6: Display actual patient data instead of static text
 */
@AndroidEntryPoint
class PatientDetailsActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService
    
    private lateinit var progressBar: ProgressBar
    private lateinit var patientNameText: TextView
    private lateinit var patientAgeText: TextView
    private lateinit var patientGenderText: TextView
    private lateinit var patientBloodGroupText: TextView
    private lateinit var patientAbhaText: TextView
    private lateinit var patientPhoneText: TextView
    private lateinit var vitalsText: TextView
    private lateinit var allergiesText: TextView
    private lateinit var chronicConditionsText: TextView
    private lateinit var medicationsText: TextView
    private lateinit var btnEditProfile: MaterialButton
    private lateinit var btnViewHousehold: MaterialButton
    
    private var patientId: String? = null
    private var patientProfile: VillagerProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_details)
        
        patientId = intent.getStringExtra("patient_id")
        
        if (patientId == null) {
            Toast.makeText(this, "Error: Patient ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        setupToolbar()
        setupClickListeners()
        loadPatientData()
    }
    
    private fun initializeViews() {
        progressBar = findViewById(R.id.progressBar)
        patientNameText = findViewById(R.id.patientNameText)
        patientAgeText = findViewById(R.id.patientAgeText)
        patientGenderText = findViewById(R.id.patientGenderText)
        patientBloodGroupText = findViewById(R.id.patientBloodGroupText)
        patientAbhaText = findViewById(R.id.patientAbhaText)
        patientPhoneText = findViewById(R.id.patientPhoneText)
        vitalsText = findViewById(R.id.vitalsText)
        allergiesText = findViewById(R.id.allergiesText)
        chronicConditionsText = findViewById(R.id.chronicConditionsText)
        medicationsText = findViewById(R.id.medicationsText)
        btnEditProfile = findViewById(R.id.btnEditProfile)
        btnViewHousehold = findViewById(R.id.btnViewHousehold)
    }
    
    private fun setupToolbar() {
        supportActionBar?.title = "Patient Details"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }
    
    private fun setupClickListeners() {
        btnEditProfile.setOnClickListener {
            openEditProfile()
        }
        
        btnViewHousehold.setOnClickListener {
            openHouseholdVitals()
        }
    }
    
    private fun loadPatientData() {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val result = healthCardService.getVillagerProfile(patientId!!)
                
                when (result) {
                    is Result.Success -> {
                        patientProfile = result.data
                        displayPatientData(result.data)
                    }
                    is Result.Error -> {
                        Toast.makeText(
                            this@PatientDetailsActivity,
                            "Error loading patient data: ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        android.util.Log.e("PatientDetails", "Error: ${result.message}")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PatientDetails", "Error loading patient", e)
                Toast.makeText(
                    this@PatientDetailsActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                showLoading(false)
            }
        }
    }
    
    private fun displayPatientData(profile: VillagerProfile?) {
        if (profile == null) {
            Toast.makeText(this, "Patient data not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Personal Information
        patientNameText.text = "Name: ${profile.personalInfo.name}"
        patientAgeText.text = "Age: ${profile.personalInfo.age} years"
        patientGenderText.text = "Gender: ${profile.personalInfo.gender.name}"
        patientBloodGroupText.text = "Blood Group: ${profile.healthCard.bloodGroup.name.replace("_", " ")}"
        patientAbhaText.text = if (profile.personalInfo.abhaNumber.isNullOrEmpty()) {
            "ABHA Number: Not registered"
        } else {
            "ABHA Number: ${profile.personalInfo.abhaNumber}"
        }
        patientPhoneText.text = "Phone: ${profile.personalInfo.phoneNumber}"
        
        // Recent Vitals (if available)
        // TODO: Load recent vitals from Firestore
        vitalsText.text = "No recent vitals recorded\n\nTap 'View Household Vitals' to see all vital signs"
        
        // Allergies
        if (profile.healthCard.allergies.isEmpty()) {
            allergiesText.text = "Allergies: None recorded"
        } else {
            val allergiesList = profile.healthCard.allergies.joinToString("\n") {
                "• ${it.name} (${it.severity.name})"
            }
            allergiesText.text = "Allergies:\n$allergiesList"
        }
        
        // Chronic Conditions
        if (profile.healthCard.chronicConditions.isEmpty()) {
            chronicConditionsText.text = "Chronic Conditions: None recorded"
        } else {
            val conditionsList = profile.healthCard.chronicConditions.joinToString("\n") {
                "• ${it.name} (${it.severity.name})"
            }
            chronicConditionsText.text = "Chronic Conditions:\n$conditionsList"
        }
        
        // Current Medications
        if (profile.healthCard.currentMedications.isEmpty()) {
            medicationsText.text = "Current Medications: None"
        } else {
            val medicationsList = profile.healthCard.currentMedications.joinToString("\n") {
                "• ${it.name} - ${it.dosage}"
            }
            medicationsText.text = "Current Medications:\n$medicationsList"
        }
    }
    
    private fun openEditProfile() {
        if (patientId == null) {
            Toast.makeText(this, "Error: Patient ID not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        val intent = Intent(this, EditVillagerProfileActivity::class.java)
        intent.putExtra("patient_id", patientId)  // Fixed: was "villager_id"
        startActivity(intent)
    }
    
    private fun openHouseholdVitals() {
        val intent = Intent(this, HouseholdVitalsActivity::class.java)
        intent.putExtra("patient_id", patientId)
        intent.putExtra("household_address", patientProfile?.personalInfo?.address)
        startActivity(intent)
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnEditProfile.isEnabled = !show
        btnViewHousehold.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
    
    override fun onResume() {
        super.onResume()
        // Reload data when returning from edit screen
        if (patientId != null) {
            loadPatientData()
        }
    }
}
