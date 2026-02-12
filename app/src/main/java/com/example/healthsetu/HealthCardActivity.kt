package com.example.healthsetu

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.WriterException
import com.journeyapps.barcodescanner.BarcodeEncoder
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import com.example.healthsetu.models.VillagerProfile
import com.example.healthsetu.services.HealthCardService

@AndroidEntryPoint
class HealthCardActivity : AppCompatActivity() {

    @Inject
    lateinit var healthCardService: HealthCardService

    private lateinit var userName: TextView
    private lateinit var userRole: TextView
    private lateinit var userIdText: TextView
    private lateinit var userPhone: TextView
    private lateinit var userDistrict: TextView
    private lateinit var qrCodeImage: ImageView
    private lateinit var profileImage: ImageView
    private lateinit var toolbar: com.google.android.material.appbar.MaterialToolbar
    
    // Additional health information views
    private lateinit var bloodGroupText: TextView
    private lateinit var ageText: TextView
    private lateinit var genderText: TextView
    private lateinit var emergencyContactText: TextView
    private lateinit var allergiesContainer: LinearLayout
    private lateinit var conditionsContainer: LinearLayout
    private lateinit var medicationsContainer: LinearLayout
    private lateinit var btnViewDetails: Button
    private lateinit var btnDownloadPdf: Button
    private lateinit var btnShareCard: Button

    private var currentUser: User? = null
    private var currentProfile: VillagerProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("HealthCardActivity", "onCreate started")
        
        try {
            setContentView(R.layout.activity_health_card)
            android.util.Log.d("HealthCardActivity", "Layout set successfully")

            initializeViews()
            android.util.Log.d("HealthCardActivity", "Views initialized")
            
            setupToolbar()
            android.util.Log.d("HealthCardActivity", "Toolbar setup complete")
            
            setupClickListeners()
            android.util.Log.d("HealthCardActivity", "Click listeners setup complete")
            
            loadUserData()
            android.util.Log.d("HealthCardActivity", "Loading user data")
            
        } catch (e: Exception) {
            android.util.Log.e("HealthCardActivity", "Error in onCreate", e)
            Toast.makeText(this, "Error initializing health card: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initializeViews() {
        userName = findViewById(R.id.userName)
        userRole = findViewById(R.id.userRole)
        userIdText = findViewById(R.id.userIdText)
        userPhone = findViewById(R.id.userPhone)
        userDistrict = findViewById(R.id.userDistrict)
        qrCodeImage = findViewById(R.id.qrCodeImage)
        profileImage = findViewById(R.id.profileImage)
        toolbar = findViewById(R.id.toolbar)
        
        // Additional health information views
        bloodGroupText = findViewById(R.id.bloodGroupText)
        ageText = findViewById(R.id.ageText)
        genderText = findViewById(R.id.genderText)
        emergencyContactText = findViewById(R.id.emergencyContactText)
        allergiesContainer = findViewById(R.id.allergiesContainer)
        conditionsContainer = findViewById(R.id.conditionsContainer)
        medicationsContainer = findViewById(R.id.medicationsContainer)
        
        // Action buttons
        btnViewDetails = findViewById(R.id.btnViewDetails)
        btnDownloadPdf = findViewById(R.id.btnDownloadPdf)
        btnShareCard = findViewById(R.id.btnShareCard)

        // Disable actions until health profile is loaded
        setHealthActionsEnabled(false)
    }

    private fun setupToolbar() {
        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }
    
    private fun setupClickListeners() {
        btnViewDetails.setOnClickListener {
            // Open detailed health card view
            val intent = Intent(this, DetailedHealthCardActivity::class.java)
            // Prefer the villager profile ID (stable) if loaded
            val villagerId = currentProfile?.id ?: currentUser?.id
            if (!villagerId.isNullOrBlank()) {
                intent.putExtra(DetailedHealthCardActivity.EXTRA_VILLAGER_ID, villagerId)
            }
            startActivity(intent)
        }
        
        btnDownloadPdf.setOnClickListener {
            downloadHealthCardPdf()
        }
        
        btnShareCard.setOnClickListener {
            shareHealthCard()
        }
    }

    private fun loadUserData() {
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return

        android.util.Log.d("HealthCardActivity", "Loading user data for: $userId")
        
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                android.util.Log.d("HealthCardActivity", "Document exists: ${document.exists()}")
                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    user?.let {
                        currentUser = it
                        updateUI(it)
                        loadOrCreateVillagerProfileForUser(it)
                    } ?: run {
                        android.util.Log.e("HealthCardActivity", "Failed to parse user object")
                        tryFallbackCollection(userId)
                    }
                } else {
                    android.util.Log.d("HealthCardActivity", "Document not found, trying fallback")
                    tryFallbackCollection(userId)
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HealthCardActivity", "Firestore query failed", exception)
                tryFallbackCollection(userId)
            }
    }
    
    private fun tryFallbackCollection(userId: String) {
        // Try fallback collection
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { altDocument ->
                if (altDocument.exists()) {
                    val user = altDocument.toObject(User::class.java)
                    user?.let {
                        currentUser = it
                        updateUI(it)
                        loadOrCreateVillagerProfileForUser(it)
                    } ?: run {
                        showError("Failed to load user data")
                    }
                } else {
                    showError("User data not found")
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HealthCardActivity", "Fallback query failed", exception)
                showError("Error loading user data: ${exception.message}")
            }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun updateUI(user: User) {
        userName.text = user.name
        userRole.text = when (user.role) {
            "villager" -> "Villager"
            "health_worker" -> "Health Worker"
            "doctor" -> "Doctor"
            else -> user.role.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        userIdText.text = "ID: ${user.id.take(12)}..."
        userPhone.text = user.phone
        userDistrict.text = user.district ?: "Not Specified"
    }
    
    private fun loadOrCreateVillagerProfileForUser(user: User) {
        // Fetch VillagerProfile using HealthCardService (offline-first)
        lifecycleScope.launch {
            try {
                // Show loading state
                runOnUiThread {
                    Toast.makeText(this@HealthCardActivity, "Loading health profile...", Toast.LENGTH_SHORT).show()
                }
                
                val result = healthCardService.getVillagerProfile(user.id)
                if (result is com.example.healthsetu.services.Result.Success && result.data != null) {
                    val profile = result.data
                    currentProfile = profile
                    runOnUiThread {
                        updateHealthUI(profile)
                        generateQRCode(profile.healthCard.generateQRCodeData())
                        setHealthActionsEnabled(true)
                        Toast.makeText(this@HealthCardActivity, "Health card loaded successfully", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                // If profile doesn't exist yet, create a minimal one for this logged-in user
                android.util.Log.w("HealthCardActivity", "Villager profile not found for user ${user.id}, creating one")
                runOnUiThread {
                    Toast.makeText(this@HealthCardActivity, "Creating health profile...", Toast.LENGTH_SHORT).show()
                }
                
                val minimalPersonalInfo = com.example.healthsetu.models.PersonalInfo(
                    name = user.name,
                    age = 0,
                    gender = com.example.healthsetu.models.Gender.OTHER,
                    phoneNumber = user.phone,
                    address = "",
                    village = user.village ?: "",
                    district = user.district ?: "",
                    state = user.state ?: "",
                    pinCode = ""
                )

                val emergencyContacts = listOf(
                    com.example.healthsetu.models.EmergencyContact(
                        name = user.name,
                        relationship = com.example.healthsetu.models.Relationship.OTHER,
                        phoneNumber = user.phone
                    )
                )

                val createResult = healthCardService.createVillagerProfile(
                    personalInfo = minimalPersonalInfo,
                    emergencyContacts = emergencyContacts,
                    createdBy = user.id,
                    initialHealthCard = null,
                    villagerId = user.id
                )

                runOnUiThread {
                    if (createResult is com.example.healthsetu.services.Result.Success && createResult.data != null) {
                        val createdProfile = createResult.data
                        currentProfile = createdProfile
                        updateHealthUI(createdProfile)
                        generateQRCode(createdProfile.healthCard.generateQRCodeData())
                        setHealthActionsEnabled(true)
                        Toast.makeText(this@HealthCardActivity, "Health profile created successfully", Toast.LENGTH_SHORT).show()
                    } else {
                        val errorMsg = if (createResult is com.example.healthsetu.services.Result.Error) {
                            createResult.message
                        } else {
                            "Unknown error"
                        }
                        android.util.Log.e("HealthCardActivity", "Failed to create villager profile: $errorMsg")
                        setHealthActionsEnabled(false)
                        
                        // Show error dialog with retry option
                        androidx.appcompat.app.AlertDialog.Builder(this@HealthCardActivity)
                            .setTitle("Failed to Load Health Profile")
                            .setMessage("Unable to create your health profile. Error: $errorMsg\n\nWould you like to retry?")
                            .setPositiveButton("Retry") { _, _ ->
                                loadOrCreateVillagerProfileForUser(user)
                            }
                            .setNegativeButton("Cancel") { _, _ ->
                                finish()
                            }
                            .setCancelable(false)
                            .show()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthCardActivity", "Error loading detailed profile", e)
                runOnUiThread {
                    setHealthActionsEnabled(false)
                    
                    // Show error dialog with retry option
                    androidx.appcompat.app.AlertDialog.Builder(this@HealthCardActivity)
                        .setTitle("Error Loading Health Card")
                        .setMessage("An error occurred while loading your health card: ${e.message}\n\nWould you like to retry?")
                        .setPositiveButton("Retry") { _, _ ->
                            loadOrCreateVillagerProfileForUser(user)
                        }
                        .setNegativeButton("Cancel") { _, _ ->
                            finish()
                        }
                        .setCancelable(false)
                        .show()
                }
            }
        }
    }
    
    private fun updateHealthUI(profile: VillagerProfile) {
        try {
            val healthCard = profile.healthCard
            val personalInfo = profile.personalInfo
            
            // Update blood group with null safety
            bloodGroupText.text = healthCard.bloodGroup.name.replace("_", "")
            
            // Update age with validation
            val ageValue = if (personalInfo.age > 0) personalInfo.age else 0
            ageText.text = if (ageValue > 0) "$ageValue years" else "Age not specified"
            
            // Update gender
            genderText.text = personalInfo.gender.name.lowercase().replaceFirstChar { it.uppercase() }
            
            // Update emergency contact with null safety
            if (profile.emergencyContacts.isNotEmpty()) {
                emergencyContactText.text = profile.emergencyContacts[0].phoneNumber
            } else {
                emergencyContactText.text = "None"
            }
            
            // Clear containers before adding chips
            allergiesContainer.removeAllViews()
            conditionsContainer.removeAllViews()
            medicationsContainer.removeAllViews()
            
            // Add allergies with null safety
            if (healthCard.allergies.isNotEmpty()) {
                healthCard.allergies.forEach { allergy ->
                    addHealthInfoChip(allergiesContainer, allergy.name, "#FFE5E5", "#D32F2F")
                }
            } else {
                addHealthInfoChip(allergiesContainer, "None", "#F5F5F5", "#9E9E9E")
            }
            
            // Add chronic conditions with null safety
            if (healthCard.chronicConditions.isNotEmpty()) {
                healthCard.chronicConditions.forEach { condition ->
                    addHealthInfoChip(conditionsContainer, condition.name, "#FFF3E0", "#F57C00")
                }
            } else {
                addHealthInfoChip(conditionsContainer, "None", "#F5F5F5", "#9E9E9E")
            }
            
            // Add current medications with null safety
            if (healthCard.currentMedications.isNotEmpty()) {
                healthCard.currentMedications.forEach { medication ->
                    val dosageText = if (medication.dosage.isNotBlank()) " ${medication.dosage}" else ""
                    addHealthInfoChip(medicationsContainer, "${medication.name}$dosageText", "#E8F5E8", "#388E3C")
                }
            } else {
                addHealthInfoChip(medicationsContainer, "None", "#F5F5F5", "#9E9E9E")
            }
        } catch (e: Exception) {
            android.util.Log.e("HealthCardActivity", "Error updating health UI", e)
            Toast.makeText(this, "Error displaying health information: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun addHealthInfoChip(container: LinearLayout, text: String, bgColor: String, textColor: String) {
        val chip = TextView(this)
        chip.text = text
        chip.setBackgroundColor(android.graphics.Color.parseColor(bgColor))
        chip.setTextColor(android.graphics.Color.parseColor(textColor))
        chip.setPadding(24, 16, 24, 16)
        chip.textSize = 12f
        chip.setTypeface(null, android.graphics.Typeface.BOLD)
        
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 16, 8)
        chip.layoutParams = params
        
        // Add rounded corners
        val drawable = androidx.core.content.ContextCompat.getDrawable(this, R.drawable.bg_role_tag_small)
        drawable?.setTint(android.graphics.Color.parseColor(bgColor))
        chip.background = drawable
        
        container.addView(chip)
    }

    private fun generateQRCode(content: String) {
        val multiFormatWriter = MultiFormatWriter()
        try {
            // Use the standardized HealthSetu health card QR payload (JSON)
            val bitMatrix = multiFormatWriter.encode(content, BarcodeFormat.QR_CODE, 500, 500)
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.createBitmap(bitMatrix)
            qrCodeImage.setImageBitmap(bitmap)
        } catch (e: WriterException) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating QR Code", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setHealthActionsEnabled(enabled: Boolean) {
        btnViewDetails.isEnabled = enabled
        btnDownloadPdf.isEnabled = enabled
        btnShareCard.isEnabled = enabled
    }
    
    private fun shareHealthCard() {
        val user = currentUser
        val profile = currentProfile
        
        if (user == null) {
            Toast.makeText(this, "Health data not loaded yet. Please wait...", Toast.LENGTH_SHORT).show()
            return
        }
        
        val sb = StringBuilder()
        sb.append("HealthSetu Digital Health Card\\n\\n")
        sb.append("Name: ${user.name}\\n")
        sb.append("Role: ${user.role}\\n")
        sb.append("Phone: ${user.phone}\\n")
        sb.append("Health ID: ${user.id}\\n")
        
        if (profile != null) {
            sb.append("Age: ${profile.personalInfo.age}\\n")
            sb.append("Blood Group: ${profile.healthCard.bloodGroup.name}\\n")
            if (profile.healthCard.allergies.isNotEmpty()) {
                sb.append("Allergies: ${profile.healthCard.allergies.joinToString { it.name }}\\n")
            }
            if (profile.healthCard.chronicConditions.isNotEmpty()) {
                sb.append("Conditions: ${profile.healthCard.chronicConditions.joinToString { it.name }}\\n")
            }
        }
        
        sb.append("\\nDownload HealthSetu app for complete health records.")
        
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            putExtra(Intent.EXTRA_SUBJECT, "HealthSetu Digital Health Card")
        }
        
        try {
            startActivity(Intent.createChooser(shareIntent, "Share Health Card"))
        } catch (e: Exception) {
            android.util.Log.e("HealthCardActivity", "Error sharing health card", e)
            Toast.makeText(this, "Error sharing health card: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun downloadHealthCardPdf() {
        val profile = currentProfile
        val user = currentUser
        
        if (profile == null && user == null) {
            Toast.makeText(this, "Health data not loaded yet. Please wait...", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (profile == null) {
            Toast.makeText(this, "Complete health profile not available. Only basic information will be included.", Toast.LENGTH_LONG).show()
        }
        
        lifecycleScope.launch {
            try {
                Toast.makeText(this@HealthCardActivity, "Generating PDF...", Toast.LENGTH_SHORT).show()
                val pdfFile = withContext(Dispatchers.IO) {
                     if (profile != null) {
                         generatePdf(profile)
                     } else {
                         // Generate basic PDF from user info if profile is missing
                         generateBasicPdf(user!!)
                     }
                }
                
                // Show success dialog with option to view PDF
                runOnUiThread {
                    androidx.appcompat.app.AlertDialog.Builder(this@HealthCardActivity)
                        .setTitle("PDF Generated Successfully")
                        .setMessage("Health card PDF has been saved to:\n\n${pdfFile.absolutePath}")
                        .setPositiveButton("Open PDF") { _, _ ->
                            openPdfFile(pdfFile)
                        }
                        .setNegativeButton("Close", null)
                        .show()
                }
            } catch (e: Exception) {
                android.util.Log.e("HealthCardActivity", "Error generating PDF", e)
                Toast.makeText(this@HealthCardActivity, "Failed to generate PDF: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun openPdfFile(file: java.io.File) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )
            
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            try {
                startActivity(intent)
            } catch (e: android.content.ActivityNotFoundException) {
                Toast.makeText(this, "No PDF viewer app found. Please install a PDF reader.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("HealthCardActivity", "Error opening PDF", e)
            Toast.makeText(this, "Error opening PDF: ${e.message}\n\nFile location: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun sharePdfFile(file: java.io.File) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )
            
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                putExtra(android.content.Intent.EXTRA_SUBJECT, "HealthSetu Digital Health Card")
                putExtra(android.content.Intent.EXTRA_TEXT, "Sharing my digital health card")
                flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            
            startActivity(android.content.Intent.createChooser(intent, "Share Health Card PDF"))
        } catch (e: Exception) {
            android.util.Log.e("HealthCardActivity", "Error sharing PDF", e)
            Toast.makeText(this, "Error sharing PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun generateBasicPdf(user: User): java.io.File {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas = page.canvas
        val paint = android.graphics.Paint()
        
        paint.textSize = 24f
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText("HealthSetu Digital Health Card", 50f, 50f, paint)
        
        paint.textSize = 16f
        paint.typeface = android.graphics.Typeface.DEFAULT
        var y = 100f
        
        canvas.drawText("Name: ${user.name}", 50f, y, paint); y += 30f
        canvas.drawText("ID: ${user.id}", 50f, y, paint); y += 30f
        canvas.drawText("Phone: ${user.phone}", 50f, y, paint); y += 30f
        canvas.drawText("District: ${user.district ?: "N/A"}", 50f, y, paint); y += 30f
        
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText("Complete health profile not available", 50f, y + 20f, paint)
        
        pdfDocument.finishPage(page)
        
        val file = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "HealthCard_${user.name}.pdf")
        pdfDocument.writeTo(java.io.FileOutputStream(file))
        pdfDocument.close()
        
        return file
    }
    
    private fun generatePdf(profile: VillagerProfile): java.io.File {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas = page.canvas
        val paint = android.graphics.Paint()
        
        // Header
        paint.textSize = 24f
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText("HealthSetu Digital Health Card", 50f, 50f, paint)
        
        // Personal Information
        paint.textSize = 18f
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        var y = 100f
        canvas.drawText("Personal Information", 50f, y, paint); y += 35f
        
        paint.textSize = 14f
        paint.typeface = android.graphics.Typeface.DEFAULT
        canvas.drawText("Name: ${profile.personalInfo.name}", 50f, y, paint); y += 25f
        canvas.drawText("Age: ${profile.personalInfo.age} years", 50f, y, paint); y += 25f
        canvas.drawText("Gender: ${profile.personalInfo.gender.name}", 50f, y, paint); y += 25f
        canvas.drawText("Phone: ${profile.personalInfo.phoneNumber}", 50f, y, paint); y += 25f
        canvas.drawText("Address: ${profile.personalInfo.address}", 50f, y, paint); y += 25f
        canvas.drawText("Village: ${profile.personalInfo.village}", 50f, y, paint); y += 25f
        canvas.drawText("District: ${profile.personalInfo.district}", 50f, y, paint); y += 25f
        canvas.drawText("Blood Group: ${profile.healthCard.bloodGroup.name}", 50f, y, paint); y += 35f
        
        // Allergies
        if (profile.healthCard.allergies.isNotEmpty()) {
             paint.textSize = 18f
             paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
             canvas.drawText("Allergies", 50f, y, paint); y += 30f
             paint.textSize = 14f
             paint.typeface = android.graphics.Typeface.DEFAULT
             profile.healthCard.allergies.forEach { 
                 canvas.drawText("• ${it.name} (${it.severity.name})", 70f, y, paint); y += 22f
             }
             y += 15f
        }
        
        // Chronic Conditions
        if (profile.healthCard.chronicConditions.isNotEmpty()) {
             paint.textSize = 18f
             paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
             canvas.drawText("Chronic Conditions", 50f, y, paint); y += 30f
             paint.textSize = 14f
             paint.typeface = android.graphics.Typeface.DEFAULT
             profile.healthCard.chronicConditions.forEach { 
                 canvas.drawText("• ${it.name} (${it.severity.name})", 70f, y, paint); y += 22f
             }
             y += 15f
        }
        
        // Current Medications
        if (profile.healthCard.currentMedications.isNotEmpty()) {
             paint.textSize = 18f
             paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
             canvas.drawText("Current Medications", 50f, y, paint); y += 30f
             paint.textSize = 14f
             paint.typeface = android.graphics.Typeface.DEFAULT
             profile.healthCard.currentMedications.take(5).forEach { 
                 canvas.drawText("• ${it.name} - ${it.dosage}", 70f, y, paint); y += 22f
             }
             y += 15f
        }
        
        // Emergency Contact
        if (profile.emergencyContacts.isNotEmpty()) {
             val contact = profile.emergencyContacts.first()
             paint.textSize = 18f
             paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
             canvas.drawText("Emergency Contact", 50f, y, paint); y += 30f
             paint.textSize = 14f
             paint.typeface = android.graphics.Typeface.DEFAULT
             canvas.drawText("Name: ${contact.name}", 50f, y, paint); y += 22f
             canvas.drawText("Relationship: ${contact.relationship.name}", 50f, y, paint); y += 22f
             canvas.drawText("Phone: ${contact.phoneNumber}", 50f, y, paint); y += 22f
        }
        
        pdfDocument.finishPage(page)
        
        val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
        val fileName = "HealthCard_${profile.personalInfo.name}_${System.currentTimeMillis()}.pdf"
        val file = java.io.File(downloadsDir, fileName)
        
        pdfDocument.writeTo(java.io.FileOutputStream(file))
        pdfDocument.close()
        
        return file
    }
}
