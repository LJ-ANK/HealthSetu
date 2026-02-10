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

@AndroidEntryPoint
class HealthCardActivity : AppCompatActivity() {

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
            currentUser?.let { user ->
                intent.putExtra("user_id", user.id)
                intent.putExtra("user_name", user.name)
            }
            startActivity(intent)
        }
        
        btnDownloadPdf.setOnClickListener {
            Toast.makeText(this, "PDF download feature coming soon", Toast.LENGTH_SHORT).show()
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
                        generateQRCode(it.id)
                        loadHealthInformation(it)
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
                        generateQRCode(it.id)
                        loadHealthInformation(it)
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
    
    private fun loadHealthInformation(user: User) {
        // Set basic health information with sample data
        // In a real app, this would come from a health profile collection
        
        // Sample health data - in real implementation, fetch from Firestore
        bloodGroupText.text = "B+"
        ageText.text = "45 years"
        genderText.text = "Male"
        emergencyContactText.text = "+91-9876543210"
        
        // Add sample allergies
        addHealthInfoChip(allergiesContainer, "Penicillin", "#FFE5E5", "#D32F2F")
        addHealthInfoChip(allergiesContainer, "Peanuts", "#FFE5E5", "#D32F2F")
        
        // Add sample chronic conditions
        addHealthInfoChip(conditionsContainer, "Diabetes", "#FFF3E0", "#F57C00")
        addHealthInfoChip(conditionsContainer, "Hypertension", "#FFF3E0", "#F57C00")
        
        // Add sample current medications
        addHealthInfoChip(medicationsContainer, "Metformin 500mg", "#E8F5E8", "#388E3C")
        addHealthInfoChip(medicationsContainer, "Lisinopril 10mg", "#E8F5E8", "#388E3C")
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
            // Create QR code with health card data
            val qrData = "HEALTHSETU:${content}:${currentUser?.name}:${currentUser?.phone}"
            val bitMatrix = multiFormatWriter.encode(qrData, BarcodeFormat.QR_CODE, 500, 500)
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.createBitmap(bitMatrix)
            qrCodeImage.setImageBitmap(bitmap)
        } catch (e: WriterException) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating QR Code", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun shareHealthCard() {
        currentUser?.let { user ->
            val shareText = """
                HealthSetu Digital Health Card
                
                Name: ${user.name}
                Role: ${user.role}
                Phone: ${user.phone}
                District: ${user.district ?: "Not Specified"}
                
                Health ID: ${user.id}
                
                Emergency Contact: +91-9876543210
                Blood Group: B+
                
                Download HealthSetu app for complete health records.
            """.trimIndent()
            
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(Intent.EXTRA_SUBJECT, "HealthSetu Digital Health Card")
            }
            
            startActivity(Intent.createChooser(shareIntent, "Share Health Card"))
        }
    }
}
