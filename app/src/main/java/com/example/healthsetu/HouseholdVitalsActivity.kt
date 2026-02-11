package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.PatientListAdapter
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.converters.HealthCardConverters
import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.models.VillagerProfile
import com.example.healthsetu.models.HealthCard
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Household Vitals Activity
 * Allows health workers to view and manage vitals for all household members
 */
@AndroidEntryPoint
class HouseholdVitalsActivity : AppCompatActivity() {

    @Inject
    lateinit var villagerDao: VillagerDao
    
    @Inject
    lateinit var healthRecordDao: HealthRecordDao

    @Inject
    lateinit var healthCardDao: HealthCardDao

    private lateinit var householdMembersRecycler: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateText: TextView
    private lateinit var householdAddressText: TextView
    private lateinit var btnAddMember: MaterialButton
    private lateinit var adapter: PatientListAdapter

    private var householdMembers = mutableListOf<VillagerProfile>()
    private var primaryPatientId: String? = null
    private var householdAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_household_vitals)

        primaryPatientId = intent.getStringExtra("patient_id")
        householdAddress = intent.getStringExtra("household_address")

        initializeViews()
        setupRecyclerView()
        setupClickListeners()
        loadHouseholdMembers()

        supportActionBar?.title = "Household Vitals"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        householdMembersRecycler = findViewById(R.id.householdMembersRecycler)
        progressBar = findViewById(R.id.progressBar)
        emptyStateText = findViewById(R.id.emptyStateText)
        householdAddressText = findViewById(R.id.householdAddressText)
        btnAddMember = findViewById(R.id.btnAddMember)

        householdAddressText.text = "Household: ${householdAddress ?: "Unknown"}"
    }

    private fun setupRecyclerView() {
        adapter = PatientListAdapter(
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

        householdMembersRecycler.layoutManager = LinearLayoutManager(this)
        householdMembersRecycler.adapter = adapter
    }

    private fun setupClickListeners() {
        btnAddMember.setOnClickListener {
            // Navigate to patient registration with household pre-filled
            val intent = Intent(this, PatientRegistrationActivity::class.java)
            intent.putExtra("household_address", householdAddress)
            startActivity(intent)
        }
    }

    private fun loadHouseholdMembers() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                if (primaryPatientId != null) {
                    // Get primary patient first
                    val primaryPatient = villagerDao.getVillagerById(primaryPatientId!!)
                    
                    if (primaryPatient != null) {
                        val address = primaryPatient.address
                        householdAddress = address
                        householdAddressText.text = "Household: $address"
                        
                        // Find all villagers with same address
                        val allVillagers = villagerDao.getAllVillagers()
                        val householdVillagers = allVillagers.filter { 
                            it.address == address && it.address.isNotBlank()
                        }
                        
                        // Convert to VillagerProfile
                        householdMembers.clear()
                        householdVillagers.forEach { villagerEntity ->
                            val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                            
                            val healthCard = HealthCardConverters.entityToHealthCard(
                                healthCardEntity ?: HealthCardEntity(
                                    cardId = "",
                                    villagerId = villagerEntity.id,
                                    qrCodeData = "",
                                    bloodGroup = "UNKNOWN",
                                    allergies = "[]",
                                    chronicConditions = "[]",
                                    currentMedications = "[]",
                                    vaccinationRecords = "[]",
                                    medicalHistory = "[]",
                                    issuedAt = System.currentTimeMillis(),
                                    lastUpdated = System.currentTimeMillis(),
                                    createdAt = System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                            
                            val profile = HealthCardConverters.entityToVillagerProfile(villagerEntity, healthCard)
                            householdMembers.add(profile)
                        }
                        
                        updateUI()
                    } else {
                        showError("Patient not found")
                    }
                } else if (householdAddress != null) {
                    // Search by address directly
                    val allVillagers = villagerDao.getAllVillagers()
                    val householdVillagers = allVillagers.filter { 
                        it.address == householdAddress && it.address.isNotBlank()
                    }
                    
                    // Convert to VillagerProfile
                    householdMembers.clear()
                    householdVillagers.forEach { villagerEntity ->
                        val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                        val healthCard = if (healthCardEntity != null) {
                            HealthCardConverters.entityToHealthCard(healthCardEntity)
                        } else {
                            com.example.healthsetu.models.HealthCard()
                        }
                        val profile = HealthCardConverters.entityToVillagerProfile(villagerEntity, healthCard)
                        householdMembers.add(profile)
                    }
                    
                    updateUI()
                } else {
                    showError("No household information provided")
                }
            } catch (e: Exception) {
                android.util.Log.e("HouseholdVitals", "Error loading household members", e)
                showError("Error loading household members: ${e.message}")
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateUI() {
        if (householdMembers.isEmpty()) {
            householdMembersRecycler.visibility = View.GONE
            emptyStateText.visibility = View.VISIBLE
            emptyStateText.text = "No household members found.\nAdd members to track their health."
        } else {
            householdMembersRecycler.visibility = View.VISIBLE
            emptyStateText.visibility = View.GONE
            adapter.updatePatients(householdMembers)
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        householdMembersRecycler.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        emptyStateText.visibility = View.VISIBLE
        emptyStateText.text = message
    }

    private fun openPatientDetails(patient: VillagerProfile) {
        val intent = Intent(this, PatientDetailsActivity::class.java)
        intent.putExtra("patient_id", patient.id)
        startActivity(intent)
    }

    private fun openVitalSignsForm(patient: VillagerProfile) {
        val intent = Intent(this, VitalSignsFormActivity::class.java)
        intent.putExtra("patient_id", patient.id)
        intent.putExtra("patient_name", patient.personalInfo.name)
        startActivity(intent)
    }

    private fun openVisitScheduler(patient: VillagerProfile) {
        val intent = Intent(this, VisitSchedulerActivity::class.java)
        intent.putExtra("patient_id", patient.id)
        intent.putExtra("patient_name", patient.personalInfo.name)
        startActivity(intent)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onResume() {
        super.onResume()
        // Reload household members when returning to this screen
        loadHouseholdMembers()
    }
}
