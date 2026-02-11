package com.example.healthsetu

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.AllergyAdapter
import com.example.healthsetu.adapters.ChronicConditionAdapter
import com.example.healthsetu.adapters.MedicationAdapter
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.Result
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.journeyapps.barcodescanner.BarcodeEncoder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

/**
 * Enhanced Health Card Activity with comprehensive health information display
 * Includes accessibility features like text-to-speech and large text support
 */
@AndroidEntryPoint
class DetailedHealthCardActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    @Inject
    lateinit var healthCardService: HealthCardService

    // UI Components
    private lateinit var toolbar: com.google.android.material.appbar.MaterialToolbar
    private lateinit var emergencyAlertCard: MaterialCardView
    private lateinit var emergencyAlertText: TextView
    private lateinit var profileImage: ImageView
    private lateinit var userName: TextView
    private lateinit var userAge: TextView
    private lateinit var userGender: TextView
    private lateinit var qrCodeImage: ImageView
    private lateinit var bloodGroup: TextView
    private lateinit var userPhone: TextView
    private lateinit var userAddress: TextView
    private lateinit var userIdText: TextView

    // Sections
    private lateinit var allergiesSection: LinearLayout
    private lateinit var conditionsSection: LinearLayout
    private lateinit var medicationsSection: LinearLayout

    // RecyclerViews
    private lateinit var allergiesRecycler: RecyclerView
    private lateinit var conditionsRecycler: RecyclerView
    private lateinit var medicationsRecycler: RecyclerView

    // Buttons
    private lateinit var btnPlayEmergencyAlert: MaterialButton
    private lateinit var btnPlayCardInfo: MaterialButton
    private lateinit var btnShareCard: MaterialButton
    private lateinit var btnDownloadPdf: MaterialButton
    private lateinit var btnReadAloud: MaterialButton
    private lateinit var btnLargeText: MaterialButton

    // Adapters
    private lateinit var allergyAdapter: AllergyAdapter
    private lateinit var conditionAdapter: ChronicConditionAdapter
    private lateinit var medicationAdapter: MedicationAdapter

    // Text-to-Speech
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false

    // State
    private var currentVillagerProfile: VillagerProfile? = null
    private var isLargeTextMode = false

    companion object {
        const val EXTRA_VILLAGER_ID = "villager_id"
        const val EXTRA_HEALTH_CARD_ID = "health_card_id"
        const val TTS_engine = "com.google.android.tts"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_card_detailed)

        initializeViews()
        setupToolbar()
        setupRecyclerViews()
        setupClickListeners()
        initializeTextToSpeech()
        loadHealthCardData()
    }

    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        emergencyAlertCard = findViewById(R.id.emergency_alert_card)
        emergencyAlertText = findViewById(R.id.emergency_alert_text)
        profileImage = findViewById(R.id.profileImage)
        userName = findViewById(R.id.userName)
        userAge = findViewById(R.id.userAge)
        userGender = findViewById(R.id.userGender)
        qrCodeImage = findViewById(R.id.qrCodeImage)
        bloodGroup = findViewById(R.id.bloodGroup)
        userPhone = findViewById(R.id.userPhone)
        userAddress = findViewById(R.id.userAddress)
        userIdText = findViewById(R.id.userIdText)

        allergiesSection = findViewById(R.id.allergies_section)
        conditionsSection = findViewById(R.id.conditions_section)
        medicationsSection = findViewById(R.id.medications_section)

        allergiesRecycler = findViewById(R.id.allergies_recycler)
        conditionsRecycler = findViewById(R.id.conditions_recycler)
        medicationsRecycler = findViewById(R.id.medications_recycler)

        btnPlayEmergencyAlert = findViewById(R.id.btn_play_emergency_alert)
        btnPlayCardInfo = findViewById(R.id.btn_play_card_info)
        btnShareCard = findViewById(R.id.btn_share_card)
        btnDownloadPdf = findViewById(R.id.btn_download_pdf)
        btnReadAloud = findViewById(R.id.btn_read_aloud)
        btnLargeText = findViewById(R.id.btn_large_text)

        // Disable actions until profile is loaded
        setHealthActionsEnabled(false)
    }

    private fun setupToolbar() {
        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupRecyclerViews() {
        // Allergies RecyclerView
        allergyAdapter = AllergyAdapter { allergy ->
            speakText("Allergy: ${allergy.name}. Severity: ${allergy.severity}. Reaction: ${allergy.reaction}")
        }
        allergiesRecycler.layoutManager = LinearLayoutManager(this)
        allergiesRecycler.adapter = allergyAdapter

        // Chronic Conditions RecyclerView
        conditionAdapter = ChronicConditionAdapter { condition ->
            speakText("Chronic condition: ${condition.name}. Severity: ${condition.severity}. Status: ${condition.currentStatus}")
        }
        conditionsRecycler.layoutManager = LinearLayoutManager(this)
        conditionsRecycler.adapter = conditionAdapter

        // Medications RecyclerView
        medicationAdapter = MedicationAdapter { medication ->
            val emergencyText = if (medication.isEmergencyMedication) "Emergency medication" else "Medication"
            speakText("$emergencyText: ${medication.name}. Dosage: ${medication.dosage}. Frequency: ${medication.frequency}")
        }
        medicationsRecycler.layoutManager = LinearLayoutManager(this)
        medicationsRecycler.adapter = medicationAdapter
    }

    private fun setupClickListeners() {
        btnPlayEmergencyAlert.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                val emergencyInfo = buildEmergencyAlertText(profile)
                speakText(emergencyInfo)
            }
        }

        btnPlayCardInfo.setOnClickListener {
            currentVillagerProfile?.let { profile ->
                val cardInfo = buildHealthCardText(profile)
                speakText(cardInfo)
            }
        }

        btnShareCard.setOnClickListener {
            shareHealthCard()
        }

        btnDownloadPdf.setOnClickListener {
            downloadHealthCardPdf()
        }

        btnReadAloud.setOnClickListener {
            android.util.Log.d("DetailedHealthCard", "Read Aloud clicked")
            currentVillagerProfile?.let { profile ->
                val fullInfo = buildCompleteHealthInfo(profile)
                android.util.Log.d("DetailedHealthCard", "Speaking: $fullInfo")
                speakText(fullInfo)
            } ?: run {
                android.util.Log.e("DetailedHealthCard", "Profile is null, cannot read aloud")
                Toast.makeText(this, "Health profile not loaded", Toast.LENGTH_SHORT).show()
            }
        }

        btnLargeText.setOnClickListener {
            toggleLargeTextMode()
        }
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            try {
                val result = textToSpeech?.setLanguage(Locale.getDefault())
                isTtsInitialized = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
                
                if (!isTtsInitialized) {
                    // Try English as fallback
                    val englishResult = textToSpeech?.setLanguage(Locale.ENGLISH)
                    isTtsInitialized = englishResult != TextToSpeech.LANG_MISSING_DATA && englishResult != TextToSpeech.LANG_NOT_SUPPORTED
                }
                
                if (!isTtsInitialized) {
                    Toast.makeText(this, "Text-to-speech not supported for current language", Toast.LENGTH_SHORT).show()
                    // Disable TTS buttons
                    btnPlayEmergencyAlert.isEnabled = false
                    btnPlayCardInfo.isEnabled = false
                    btnReadAloud.isEnabled = false
                } else {
                    android.util.Log.d("DetailedHealthCard", "TTS initialized successfully")
                }
                // Re-apply enabled state now that TTS is resolved
                setHealthActionsEnabled(currentVillagerProfile != null)
            } catch (e: Exception) {
                android.util.Log.e("DetailedHealthCard", "Error initializing TTS", e)
                isTtsInitialized = false
                Toast.makeText(this, "Text-to-speech initialization failed", Toast.LENGTH_SHORT).show()
            }
        } else {
            android.util.Log.e("DetailedHealthCard", "TTS initialization failed with status: $status")
            Toast.makeText(this, "Text-to-speech initialization failed", Toast.LENGTH_SHORT).show()
            isTtsInitialized = false
        }
    }

    private fun loadHealthCardData() {
        val villagerId = intent.getStringExtra(EXTRA_VILLAGER_ID)
        val healthCardId = intent.getStringExtra(EXTRA_HEALTH_CARD_ID)

        if (villagerId != null) {
            loadVillagerProfile(villagerId)
        } else if (healthCardId != null) {
            loadHealthCardById(healthCardId)
        } else {
            // Load current user's health card
            loadCurrentUserHealthCard()
        }
    }

    private fun loadVillagerProfile(villagerId: String) {
        lifecycleScope.launch {
            try {
                val result = healthCardService.getVillagerProfile(villagerId)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            result.data?.let { profile ->
                                currentVillagerProfile = profile
                                updateUI(profile)
                            } ?: showError("Villager profile not found")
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
        lifecycleScope.launch {
            try {
                val result = healthCardService.getHealthCard(healthCardId)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            result.data?.let { healthCard ->
                                // Create a minimal villager profile for display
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

    private fun loadCurrentUserHealthCard() {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId != null) {
            loadVillagerProfile(userId)
        } else {
            showError("No user logged in")
        }
    }

    private fun updateUI(profile: VillagerProfile) {
        // Update basic information
        userName.text = profile.personalInfo.name.ifEmpty { "Unknown" }
        userAge.text = "Age: ${profile.personalInfo.age} years"
        userGender.text = "Gender: ${profile.personalInfo.gender.name.lowercase().replaceFirstChar { it.uppercase() }}"
        userPhone.text = profile.personalInfo.phoneNumber
        userAddress.text = "${profile.personalInfo.village}, ${profile.personalInfo.district}, ${profile.personalInfo.state}"
        userIdText.text = "ID: ${profile.id}"

        // Update health card information
        val healthCard = profile.healthCard
        bloodGroup.text = healthCard.bloodGroup.name.replace("_", "")

        // Generate QR code
        generateQRCode(healthCard.generateQRCodeData())

        // Update critical information sections
        updateAllergiesSection(healthCard.allergies)
        updateConditionsSection(healthCard.chronicConditions)
        updateMedicationsSection(healthCard.currentMedications)

        // Show emergency alert if high risk
        showEmergencyAlertIfNeeded(profile)

        // Enable actions once data is available
        setHealthActionsEnabled(true)
    }

    private fun setHealthActionsEnabled(enabled: Boolean) {
        btnPlayEmergencyAlert.isEnabled = enabled && isTtsInitialized
        btnPlayCardInfo.isEnabled = enabled && isTtsInitialized
        btnShareCard.isEnabled = enabled
        btnDownloadPdf.isEnabled = enabled
        btnReadAloud.isEnabled = enabled && isTtsInitialized
        btnLargeText.isEnabled = enabled
    }

    private fun updateAllergiesSection(allergies: List<Allergy>) {
        if (allergies.isNotEmpty()) {
            allergiesSection.visibility = LinearLayout.VISIBLE
            allergyAdapter.updateAllergies(allergies)
        } else {
            allergiesSection.visibility = LinearLayout.GONE
        }
    }

    private fun updateConditionsSection(conditions: List<ChronicCondition>) {
        if (conditions.isNotEmpty()) {
            conditionsSection.visibility = LinearLayout.VISIBLE
            conditionAdapter.updateConditions(conditions)
        } else {
            conditionsSection.visibility = LinearLayout.GONE
        }
    }

    private fun updateMedicationsSection(medications: List<Medication>) {
        val emergencyMedications = medications.filter { it.isEmergencyMedication }
        if (emergencyMedications.isNotEmpty()) {
            medicationsSection.visibility = LinearLayout.VISIBLE
            medicationAdapter.updateMedications(emergencyMedications)
        } else {
            medicationsSection.visibility = LinearLayout.GONE
        }
    }

    private fun showEmergencyAlertIfNeeded(profile: VillagerProfile) {
        val hasHighRiskConditions = profile.healthCard.chronicConditions.any { 
            it.severity == ConditionSeverity.SEVERE || it.currentStatus == ConditionStatus.CRITICAL 
        }
        val hasSevereAllergies = profile.healthCard.allergies.any { 
            it.severity == AllergySeverity.LIFE_THREATENING || it.severity == AllergySeverity.SEVERE 
        }

        if (hasHighRiskConditions || hasSevereAllergies) {
            emergencyAlertCard.visibility = MaterialCardView.VISIBLE
            emergencyAlertText.text = when {
                hasHighRiskConditions && hasSevereAllergies -> "Critical conditions and severe allergies present"
                hasHighRiskConditions -> "Critical medical conditions present"
                else -> "Severe allergies present"
            }
        } else {
            emergencyAlertCard.visibility = MaterialCardView.GONE
        }
    }

    private fun generateQRCode(content: String) {
        try {
            val multiFormatWriter = MultiFormatWriter()
            val bitMatrix = multiFormatWriter.encode(content, BarcodeFormat.QR_CODE, 500, 500)
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.createBitmap(bitMatrix)
            qrCodeImage.setImageBitmap(bitmap)
        } catch (e: WriterException) {
            e.printStackTrace()
            showError("Error generating QR Code")
        }
    }

    private fun speakText(text: String) {
        if (isTtsInitialized) {
            android.util.Log.d("DetailedHealthCard", "TTS Speaking: $text")
            val params = Bundle()
            params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "HealthSetu")
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "HealthSetu")
        } else {
            android.util.Log.e("DetailedHealthCard", "TTS not initialized")
            Toast.makeText(this, "Text-to-speech not ready", Toast.LENGTH_SHORT).show()
            // Try to re-init?
            initializeTextToSpeech()
        }
    }

    private fun buildEmergencyAlertText(profile: VillagerProfile): String {
        val builder = StringBuilder()
        builder.append("Medical Alert for ${profile.personalInfo.name}. ")
        builder.append("Blood group: ${profile.healthCard.bloodGroup.name.replace("_", " ")}. ")
        
        if (profile.healthCard.allergies.isNotEmpty()) {
            builder.append("Allergies: ")
            profile.healthCard.allergies.forEach { allergy ->
                builder.append("${allergy.name} with ${allergy.severity.name.lowercase()} severity. ")
            }
        }
        
        if (profile.healthCard.chronicConditions.isNotEmpty()) {
            builder.append("Chronic conditions: ")
            profile.healthCard.chronicConditions.forEach { condition ->
                builder.append("${condition.name} with ${condition.severity.name.lowercase()} severity. ")
            }
        }
        
        return builder.toString()
    }

    private fun buildHealthCardText(profile: VillagerProfile): String {
        val builder = StringBuilder()
        builder.append("Health card for ${profile.personalInfo.name}. ")
        builder.append("Age: ${profile.personalInfo.age} years. ")
        builder.append("Gender: ${profile.personalInfo.gender.name.lowercase()}. ")
        builder.append("Blood group: ${profile.healthCard.bloodGroup.name.replace("_", " ")}. ")
        builder.append("Phone: ${profile.personalInfo.phoneNumber}. ")
        builder.append("Address: ${profile.personalInfo.village}, ${profile.personalInfo.district}. ")
        return builder.toString()
    }

    private fun buildCompleteHealthInfo(profile: VillagerProfile): String {
        val builder = StringBuilder()
        builder.append(buildHealthCardText(profile))
        
        if (profile.healthCard.allergies.isNotEmpty()) {
            builder.append("Allergies include: ")
            profile.healthCard.allergies.forEach { allergy ->
                builder.append("${allergy.name}. ")
            }
        }
        
        if (profile.healthCard.chronicConditions.isNotEmpty()) {
            builder.append("Chronic conditions include: ")
            profile.healthCard.chronicConditions.forEach { condition ->
                builder.append("${condition.name}. ")
            }
        }
        
        if (profile.healthCard.currentMedications.isNotEmpty()) {
            builder.append("Current medications include: ")
            profile.healthCard.currentMedications.forEach { medication ->
                builder.append("${medication.name}, ${medication.dosage}. ")
            }
        }
        
        return builder.toString()
    }

    private fun toggleLargeTextMode() {
        isLargeTextMode = !isLargeTextMode
        
        if (isLargeTextMode) {
            // Increase text sizes proportionally
            userName.textSize = 24f
            userAge.textSize = 18f
            userGender.textSize = 18f
            bloodGroup.textSize = 22f
            userPhone.textSize = 18f
            userAddress.textSize = 16f
            userIdText.textSize = 14f
            emergencyAlertText.textSize = 16f
            
            // Adjust padding for better readability
            val padding = resources.getDimensionPixelSize(R.dimen.spacing_md)
            userName.setPadding(padding, padding, padding, padding / 2)
            userAge.setPadding(padding, padding / 2, padding, padding / 2)
            userGender.setPadding(padding, padding / 2, padding, padding / 2)
            bloodGroup.setPadding(padding, padding, padding, padding)
            
            btnLargeText.text = "🔍 Normal Text"
            Toast.makeText(this, "Large text mode enabled", Toast.LENGTH_SHORT).show()
        } else {
            // Reset to normal text sizes
            userName.textSize = 20f
            userAge.textSize = 14f
            userGender.textSize = 14f
            bloodGroup.textSize = 18f
            userPhone.textSize = 14f
            userAddress.textSize = 14f
            userIdText.textSize = 12f
            emergencyAlertText.textSize = 14f
            
            // Reset padding
            val padding = resources.getDimensionPixelSize(R.dimen.spacing_sm)
            userName.setPadding(padding, padding, padding, padding / 2)
            userAge.setPadding(padding, padding / 2, padding, padding / 2)
            userGender.setPadding(padding, padding / 2, padding, padding / 2)
            bloodGroup.setPadding(padding, padding, padding, padding)
            
            btnLargeText.text = "🔍 Large Text"
            Toast.makeText(this, "Normal text mode enabled", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareHealthCard() {
        val profile = currentVillagerProfile
        if (profile == null) {
            Toast.makeText(this, "Health profile not loaded yet", Toast.LENGTH_SHORT).show()
            return
        }

        val shareText = buildHealthCardText(profile)
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(Intent.EXTRA_SUBJECT, "Health Card - ${profile.personalInfo.name}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Health Card"))
    }

    private fun downloadHealthCardPdf() {
        currentVillagerProfile?.let { profile ->
            lifecycleScope.launch {
                try {
                    // Show progress
                    Toast.makeText(this@DetailedHealthCardActivity, "Generating PDF...", Toast.LENGTH_SHORT).show()
                    
                    withContext(Dispatchers.IO) {
                        generateHealthCardPdf(profile)
                    }
                    
                    Toast.makeText(this@DetailedHealthCardActivity, 
                        "Health card PDF saved to Downloads", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    android.util.Log.e("DetailedHealthCard", "Error generating PDF", e)
                    Toast.makeText(this@DetailedHealthCardActivity, 
                        "Failed to generate PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        } ?: run {
            Toast.makeText(this, "No health card data available", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun generateHealthCardPdf(profile: VillagerProfile) {
        try {
            // Create PDF document
            val pdfDocument = android.graphics.pdf.PdfDocument()
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
            val page = pdfDocument.startPage(pageInfo)
            
            val canvas = page.canvas
            val paint = android.graphics.Paint()
            
            // Title
            paint.textSize = 24f
            paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            canvas.drawText("HealthSetu Digital Health Card", 50f, 50f, paint)
            
            // Patient Information
            paint.textSize = 16f
            paint.typeface = android.graphics.Typeface.DEFAULT
            var yPos = 100f
            
            canvas.drawText("Name: ${profile.personalInfo.name}", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Age: ${profile.personalInfo.age} years", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Gender: ${profile.personalInfo.gender.name}", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Blood Group: ${profile.healthCard.bloodGroup.name.replace("_", "")}", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Phone: ${profile.personalInfo.phoneNumber}", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Address: ${profile.personalInfo.address}", 50f, yPos, paint)
            yPos += 30f
            canvas.drawText("Village: ${profile.personalInfo.village}, ${profile.personalInfo.district}", 50f, yPos, paint)
            yPos += 50f
            
            // Allergies
            if (profile.healthCard.allergies.isNotEmpty()) {
                paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                canvas.drawText("Allergies:", 50f, yPos, paint)
                yPos += 30f
                paint.typeface = android.graphics.Typeface.DEFAULT
                profile.healthCard.allergies.forEach { allergy ->
                    canvas.drawText("• ${allergy.name} (${allergy.severity.name})", 70f, yPos, paint)
                    yPos += 25f
                }
                yPos += 20f
            }
            
            // Chronic Conditions
            if (profile.healthCard.chronicConditions.isNotEmpty()) {
                paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                canvas.drawText("Chronic Conditions:", 50f, yPos, paint)
                yPos += 30f
                paint.typeface = android.graphics.Typeface.DEFAULT
                profile.healthCard.chronicConditions.forEach { condition ->
                    canvas.drawText("• ${condition.name} (${condition.severity.name})", 70f, yPos, paint)
                    yPos += 25f
                }
                yPos += 20f
            }
            
            // Current Medications
            if (profile.healthCard.currentMedications.isNotEmpty()) {
                paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                canvas.drawText("Current Medications:", 50f, yPos, paint)
                yPos += 30f
                paint.typeface = android.graphics.Typeface.DEFAULT
                profile.healthCard.currentMedications.forEach { medication ->
                    canvas.drawText("• ${medication.name} - ${medication.dosage}", 70f, yPos, paint)
                    yPos += 25f
                }
            }
            
            pdfDocument.finishPage(page)
            
            // Save PDF to Downloads folder
            val fileName = "HealthCard_${profile.personalInfo.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(downloadsDir, fileName)
            
            pdfDocument.writeTo(java.io.FileOutputStream(file))
            pdfDocument.close()
            
            android.util.Log.d("DetailedHealthCard", "PDF saved to: ${file.absolutePath}")
        } catch (e: Exception) {
            android.util.Log.e("DetailedHealthCard", "Error generating PDF", e)
            throw e
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech?.shutdown()
    }
}