package com.example.healthsetu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.AllergyAdapter
import com.example.healthsetu.adapters.ChronicConditionAdapter
import com.example.healthsetu.adapters.EmergencyContactAdapter
import com.example.healthsetu.adapters.MedicationAdapter
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

/**
 * Comprehensive Health Profile Activity with detailed health information
 * Includes accessibility features and emergency functionality
 */
@AndroidEntryPoint
class HealthProfileActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    @Inject
    lateinit var healthCardService: HealthCardService

    // UI Components
    private lateinit var toolbar: MaterialToolbar
    private lateinit var profileName: TextView
    private lateinit var healthStatus: TextView
    private lateinit var bloodGroupValue: TextView
    private lateinit var ageValue: TextView
    private lateinit var genderValue: TextView
    private lateinit var phoneValue: TextView
    private lateinit var addressValue: TextView

    // Containers
    private lateinit var allergiesContainer: LinearLayout
    private lateinit var conditionsContainer: LinearLayout
    private lateinit var medicationsContainer: LinearLayout

    // RecyclerViews
    private lateinit var allergiesList: RecyclerView
    private lateinit var conditionsList: RecyclerView
    private lateinit var medicationsList: RecyclerView
    private lateinit var emergencyContactsList: RecyclerView
    private lateinit var medicalHistoryList: RecyclerView

    // Buttons
    private lateinit var btnVoiceProfile: MaterialButton
    private lateinit var btnPlayCriticalInfo: MaterialButton
    private lateinit var btnEmergencyCall: MaterialButton
    private lateinit var btnViewQr: MaterialButton
    private lateinit var btnViewAllHistory: MaterialButton
    private lateinit var fabEmergency: ExtendedFloatingActionButton

    // Adapters
    private lateinit var allergyAdapter: AllergyAdapter
    private lateinit var conditionAdapter: ChronicConditionAdapter
    private lateinit var medicationAdapter: MedicationAdapter
    private lateinit var emergencyContactAdapter: EmergencyContactAdapter

    // Text-to-Speech
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false

    // State
    private var currentVillagerProfile: VillagerProfile? = null

    companion object {
        const val EXTRA_VILLAGER_ID = "villager_id"
        const val EXTRA_HEALTH_CARD_ID = "health_card_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_profile)

        initializeViews()
        setupToolbar()
        setupRecyclerViews()
        setupClickListeners()
        initializeTextToSpeech()
        loadHealthProfileData()
    }

    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        profileName = findViewById(R.id.profile_name)
        healthStatus = findViewById(R.id.health_status)
        bloodGroupValue = findViewById(R.id.blood_group_value)
        ageValue = findViewById(R.id.age_value)
        genderValue = findViewById(R.id.gender_value)
        phoneValue = findViewById(R.id.phone_value)
        addressValue = findViewById(R.id.address_value)

        allergiesContainer = findViewById(R.id.allergies_container)
        conditionsContainer = findViewById(R.id.conditions_container)
        medicationsContainer = findViewById(R.id.medications_container)

        allergiesList = findViewById(R.id.allergies_list)
        conditionsList = findViewById(R.id.conditions_list)
        medicationsList = findViewById(R.id.medications_list)
        emergencyContactsList = findViewById(R.id.emergency_contacts_list)
        medicalHistoryList = findViewById(R.id.medical_history_list)

        btnVoiceProfile = findViewById(R.id.btn_voice_profile)
        btnPlayCriticalInfo = findViewById(R.id.btn_play_critical_info)
        btnEmergencyCall = findViewById(R.id.btn_emergency_call)
        btnViewQr = findViewById(R.id.btn_view_qr)
        btnViewAllHistory = findViewById(R.id.btn_view_all_history)
        fabEmergency = findViewById(R.id.fab_emergency)
    }

    private fun setupToolbar() {
        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupRecyclerViews() {
        // Allergies
        allergyAdapter = AllergyAdapter { allergy ->
            speakText("Allergy: ${allergy.name}. Severity: ${allergy.severity}. Reaction: ${allergy.reaction}")
        }
        allergiesList.layoutManager = LinearLayoutManager(this)
        allergiesList.adapter = allergyAdapter

        // Chronic Conditions
        conditionAdapter = ChronicConditionAdapter { condition ->
            speakText("Chronic condition: ${condition.name}. Severity: ${condition.severity}. Status: ${condition.currentStatus}")
        }
        conditionsList.layoutManager = LinearLayoutManager(this)
        conditionsList.adapter = conditionAdapter

        // Medications
        medicationAdapter = MedicationAdapter { medication ->
            val emergencyText = if (medication.isEmergencyMedication) "Emergency medication" else "Medication"
            speakText("$emergencyText: ${medication.name}. Dosage: ${medication.dosage}")
        }
        medicationsList.layoutManager = LinearLayoutManager(this)
        medicationsList.adapter = medicationAdapter

        // Emergency Contacts
        emergencyContactAdapter = EmergencyContactAdapter(
            onCallClick = { contact -> makePhoneCall(contact.phoneNumber) },
            onEditClick = { contact -> /* TODO: Edit contact */ },
            onDeleteClick = { contact -> /* TODO: Delete contact */ }
        )
        emergencyContactsList.layoutManager = LinearLayoutManager(this)
        emergencyContactsList.adapter = emergencyContactAdapter
    }

    private fun setupClickListeners() {
        btnVoiceProfile.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                val profileInfo = buildCompleteProfileText(profile)
                speakText(profileInfo)
            }
        }

        btnPlayCriticalInfo.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                val criticalInfo = buildCriticalInfoText(profile)
                speakText(criticalInfo)
            }
        }

        btnEmergencyCall.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                if (profile.emergencyContacts.isNotEmpty()) {
                    makePhoneCall(profile.emergencyContacts.first().phoneNumber)
                } else {
                    Toast.makeText(this, "No emergency contacts available", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnViewQr.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                val intent = Intent(this, DetailedHealthCardActivity::class.java).apply {
                    putExtra(DetailedHealthCardActivity.EXTRA_VILLAGER_ID, profile.id)
                }
                startActivity(intent)
            }
        }

        btnViewAllHistory.setOnClickListener {
            // TODO: Navigate to complete medical history activity
            Toast.makeText(this, "Complete medical history feature coming soon", Toast.LENGTH_SHORT).show()
        }

        fabEmergency.setOnClickListener {
            triggerEmergencyAlert()
        }
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.getDefault())
            isTtsInitialized = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun loadHealthProfileData() {
        val villagerId = intent.getStringExtra(EXTRA_VILLAGER_ID)
        val healthCardId = intent.getStringExtra(EXTRA_HEALTH_CARD_ID)

        if (villagerId != null) {
            loadVillagerProfile(villagerId)
        } else if (healthCardId != null) {
            loadHealthCardById(healthCardId)
        } else {
            showError("No profile information provided")
        }
    }

    private fun loadVillagerProfile(villagerId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = healthCardService.getVillagerProfile(villagerId)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            result.data?.let { profile ->
                                currentVillagerProfile = profile
                                updateUI(profile)
                            } ?: showError("Profile not found")
                        }
                        is Result.Error -> {
                            showError("Error loading profile: ${result.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error loading profile: ${e.message}")
                }
            }
        }
    }

    private fun loadHealthCardById(healthCardId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = healthCardService.getHealthCard(healthCardId)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            result.data?.let { healthCard ->
                                // Create minimal profile for display
                                val profile = VillagerProfile(
                                    id = healthCard.cardId,
                                    healthCard = healthCard
                                )
                                currentVillagerProfile = profile
                                updateUI(profile)
                            } ?: showError("Health card not found")
                        }
                        is Result.Error -> {
                            showError("Error loading health card: ${result.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error loading health card: ${e.message}")
                }
            }
        }
    }

    private fun updateUI(profile: VillagerProfile) {
        // Update basic information
        profileName.text = profile.personalInfo.name.ifEmpty { "Unknown Patient" }
        ageValue.text = "${profile.personalInfo.age} years"
        genderValue.text = profile.personalInfo.gender.name.lowercase().replaceFirstChar { it.uppercase() }
        phoneValue.text = profile.personalInfo.phoneNumber
        addressValue.text = "${profile.personalInfo.village}, ${profile.personalInfo.district}"

        // Update health card information
        val healthCard = profile.healthCard
        bloodGroupValue.text = healthCard.bloodGroup.name.replace("_", "")

        // Update health status based on conditions
        updateHealthStatus(healthCard)

        // Update sections
        updateAllergiesSection(healthCard.allergies)
        updateConditionsSection(healthCard.chronicConditions)
        updateMedicationsSection(healthCard.currentMedications)
        updateEmergencyContactsSection(profile.emergencyContacts)
    }

    private fun updateHealthStatus(healthCard: HealthCard) {
        val hasHighRiskConditions = healthCard.chronicConditions.any { 
            it.severity == ConditionSeverity.SEVERE || it.currentStatus == ConditionStatus.CRITICAL 
        }
        val hasSevereAllergies = healthCard.allergies.any { 
            it.severity == AllergySeverity.LIFE_THREATENING || it.severity == AllergySeverity.SEVERE 
        }

        when {
            hasHighRiskConditions || hasSevereAllergies -> {
                healthStatus.text = "⚠ High Risk"
                healthStatus.setBackgroundColor(getColor(R.color.accent_red))
            }
            healthCard.chronicConditions.isNotEmpty() || healthCard.allergies.isNotEmpty() -> {
                healthStatus.text = "⚡ Requires Attention"
                healthStatus.setBackgroundColor(getColor(R.color.accent_orange))
            }
            else -> {
                healthStatus.text = "✅ Good Health"
                healthStatus.setBackgroundColor(getColor(R.color.success_green))
            }
        }
    }

    private fun updateAllergiesSection(allergies: List<Allergy>) {
        if (allergies.isNotEmpty()) {
            allergiesContainer.visibility = LinearLayout.VISIBLE
            allergyAdapter.updateAllergies(allergies)
        } else {
            allergiesContainer.visibility = LinearLayout.GONE
        }
    }

    private fun updateConditionsSection(conditions: List<ChronicCondition>) {
        if (conditions.isNotEmpty()) {
            conditionsContainer.visibility = LinearLayout.VISIBLE
            conditionAdapter.updateConditions(conditions)
        } else {
            conditionsContainer.visibility = LinearLayout.GONE
        }
    }

    private fun updateMedicationsSection(medications: List<Medication>) {
        if (medications.isNotEmpty()) {
            medicationsContainer.visibility = LinearLayout.VISIBLE
            medicationAdapter.updateMedications(medications)
        } else {
            medicationsContainer.visibility = LinearLayout.GONE
        }
    }

    private fun updateEmergencyContactsSection(contacts: List<EmergencyContact>) {
        emergencyContactAdapter.submitList(contacts)
    }

    private fun buildCompleteProfileText(profile: VillagerProfile): String {
        val builder = StringBuilder()
        builder.append("Health profile for ${profile.personalInfo.name}. ")
        builder.append("Age: ${profile.personalInfo.age} years. ")
        builder.append("Gender: ${profile.personalInfo.gender.name.lowercase()}. ")
        builder.append("Blood group: ${profile.healthCard.bloodGroup.name.replace("_", " ")}. ")
        
        if (profile.healthCard.allergies.isNotEmpty()) {
            builder.append("Has ${profile.healthCard.allergies.size} known allergies. ")
        }
        
        if (profile.healthCard.chronicConditions.isNotEmpty()) {
            builder.append("Has ${profile.healthCard.chronicConditions.size} chronic conditions. ")
        }
        
        if (profile.healthCard.currentMedications.isNotEmpty()) {
            builder.append("Currently taking ${profile.healthCard.currentMedications.size} medications. ")
        }
        
        return builder.toString()
    }

    private fun buildCriticalInfoText(profile: VillagerProfile): String {
        val builder = StringBuilder()
        builder.append("Critical medical information for ${profile.personalInfo.name}. ")
        builder.append("Blood group: ${profile.healthCard.bloodGroup.name.replace("_", " ")}. ")
        
        val severeAllergies = profile.healthCard.allergies.filter { 
            it.severity == AllergySeverity.SEVERE || it.severity == AllergySeverity.LIFE_THREATENING 
        }
        if (severeAllergies.isNotEmpty()) {
            builder.append("Severe allergies: ")
            severeAllergies.forEach { allergy ->
                builder.append("${allergy.name}. ")
            }
        }
        
        val criticalConditions = profile.healthCard.chronicConditions.filter { 
            it.severity == ConditionSeverity.SEVERE || it.currentStatus == ConditionStatus.CRITICAL 
        }
        if (criticalConditions.isNotEmpty()) {
            builder.append("Critical conditions: ")
            criticalConditions.forEach { condition ->
                builder.append("${condition.name}. ")
            }
        }
        
        return builder.toString()
    }

    private fun speakText(text: String) {
        if (isTtsInitialized) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        } else {
            Toast.makeText(this, "Text-to-speech not available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun makePhoneCall(phoneNumber: String) {
        try {
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
            }
            startActivity(intent)
        } catch (e: SecurityException) {
            // Fallback to dialer if CALL_PHONE permission not granted
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$phoneNumber")
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to make phone call", Toast.LENGTH_SHORT).show()
        }
    }

    private fun triggerEmergencyAlert() {
        // TODO: Implement emergency alert functionality
        Toast.makeText(this, "Emergency alert triggered!", Toast.LENGTH_SHORT).show()
        speakText("Emergency alert has been triggered. Help is on the way.")
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech?.shutdown()
    }
}