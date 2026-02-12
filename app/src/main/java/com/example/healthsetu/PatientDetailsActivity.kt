package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.data.local.dao.VillagerDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Patient Details Activity
 * Shows detailed patient information and medical history
 */
@AndroidEntryPoint
class PatientDetailsActivity : AppCompatActivity() {

    @Inject
    lateinit var villagerDao: VillagerDao
    
    private var patientId: String? = null
    private var householdAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        patientId = intent.getStringExtra("patient_id")
        
        // Create a simple layout programmatically
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        
        val titleText = TextView(this).apply {
            text = "Patient Details"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        mainLayout.addView(titleText)
        
        val patientIdText = TextView(this).apply {
            text = "\nPatient ID: $patientId"
            textSize = 16f
        }
        mainLayout.addView(patientIdText)
        
        val infoText = TextView(this).apply {
            text = "\nThis screen shows patient details and medical history.\n\nFeatures:\n• View complete medical history\n• Track vital signs over time\n• View household members\n• Schedule follow-up visits"
            textSize = 14f
        }
        mainLayout.addView(infoText)
        
        // Add household vitals button
        val householdButton = Button(this).apply {
            text = "View Household Vitals"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setOnClickListener {
                openHouseholdVitals()
            }
        }
        val buttonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        buttonParams.topMargin = 32
        householdButton.layoutParams = buttonParams
        mainLayout.addView(householdButton)
        
        // Add Edit Profile button
        val editProfileButton = Button(this).apply {
            text = "Edit Patient Profile"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setOnClickListener {
                openEditProfile()
            }
        }
        val editButtonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        editButtonParams.topMargin = 16
        editProfileButton.layoutParams = editButtonParams
        mainLayout.addView(editProfileButton)
        
        setContentView(mainLayout)
        
        // Load patient data to get household address
        loadPatientData()
        
        // Setup toolbar
        supportActionBar?.title = "Patient Details"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }
    
    private fun loadPatientData() {
        lifecycleScope.launch {
            try {
                patientId?.let { id ->
                    val patient = villagerDao.getVillagerById(id)
                    householdAddress = patient?.address
                }
            } catch (e: Exception) {
                android.util.Log.e("PatientDetails", "Error loading patient", e)
            }
        }
    }
    
    private fun openHouseholdVitals() {
        val intent = Intent(this, HouseholdVitalsActivity::class.java)
        intent.putExtra("patient_id", patientId)
        intent.putExtra("household_address", householdAddress)
        startActivity(intent)
    }
    
    private fun openEditProfile() {
        val intent = Intent(this, EditVillagerProfileActivity::class.java)
        intent.putExtra("villager_id", patientId)
        startActivity(intent)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
