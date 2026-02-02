package com.example.healthsetu

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_card)

        initializeViews()
        setupToolkit()
        loadUserData()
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
    }

    private fun setupToolkit() {
        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun loadUserData() {
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return

        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    user?.let {
                        updateUI(it)
                        generateQRCode(it.id)
                    }
                } else {
                    Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading content", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateUI(user: User) {
        userName.text = user.name
        userRole.text = user.role.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        userIdText.text = "ID: ${user.id}"
        userPhone.text = user.phone
        userDistrict.text = user.district ?: "Not Specified"
        
        // Use placeholder if profile picture is null (can add Glide later if needed)
        // For now, it defaults to the placeholder drawable in XML
    }

    private fun generateQRCode(content: String) {
        val multiFormatWriter = MultiFormatWriter()
        try {
            val bitMatrix = multiFormatWriter.encode(content, BarcodeFormat.QR_CODE, 500, 500)
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.createBitmap(bitMatrix)
            qrCodeImage.setImageBitmap(bitmap)
        } catch (e: WriterException) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating QR Code", Toast.LENGTH_SHORT).show()
        }
    }
}
