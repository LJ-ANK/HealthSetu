package com.example.healthsetu

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.QRCodeScannerService
import com.example.healthsetu.services.Result
import com.example.healthsetu.utils.QRCodeUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

/**
 * Enhanced QR Code Scanner Activity with accessibility features
 * Integrates with ML Kit and ZXing for comprehensive QR code scanning
 * Includes voice instructions and manual entry for accessibility
 */
@AndroidEntryPoint
class QRCodeScannerActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    
    @Inject
    lateinit var healthCardService: HealthCardService
    
    @Inject
    lateinit var qrCodeScannerService: QRCodeScannerService
    
    private lateinit var barcodeView: DecoratedBarcodeView
    private lateinit var scanTitle: TextView
    private lateinit var scanInstruction: TextView
    private lateinit var statusMessage: TextView
    private lateinit var scanningLine: View
    private lateinit var btnVoiceInstruction: MaterialButton
    private lateinit var btnBack: MaterialButton
    private lateinit var btnManualEntry: MaterialButton
    
    private var isScanning = false
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false
    private var scanningAnimation: ObjectAnimator? = null
    
    companion object {
        const val EXTRA_SCANNED_DATA = "scanned_data"
        const val EXTRA_HEALTH_CARD_ID = "health_card_id"
        const val EXTRA_ERROR_MESSAGE = "error_message"
        private const val CAMERA_PERMISSION_REQUEST_CODE = 100
    }
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startScanning()
        } else {
            showError("Camera permission is required to scan QR codes")
            finish()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr_scanner)
        
        initializeViews()
        setupUI()
        initializeTextToSpeech()
        checkCameraPermission()
    }
    
    private fun initializeViews() {
        barcodeView = findViewById(R.id.barcode_scanner)
        scanTitle = findViewById(R.id.scan_title)
        scanInstruction = findViewById(R.id.scan_instruction)
        statusMessage = findViewById(R.id.status_message)
        scanningLine = findViewById(R.id.scanning_line)
        btnVoiceInstruction = findViewById(R.id.btn_voice_instruction)
        btnBack = findViewById(R.id.btn_back)
        btnManualEntry = findViewById(R.id.btn_manual_entry)
    }
    
    private fun setupUI() {
        // Set up back button click listener
        btnBack.setOnClickListener { finish() }
        
        // Set up voice instruction button
        btnVoiceInstruction.setOnClickListener {
            speakInstructions()
        }
        
        // Set up manual entry button
        btnManualEntry.setOnClickListener {
            showManualEntryDialog()
        }
        
        // Configure the scanner
        barcodeView.barcodeView.decoderFactory = com.journeyapps.barcodescanner.DefaultDecoderFactory(
            listOf(com.google.zxing.BarcodeFormat.QR_CODE)
        )
        
        // Set up the callback for scan results
        barcodeView.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult?) {
                if (!isScanning) return
                
                result?.text?.let { qrData ->
                    handleScannedQRCode(qrData)
                }
            }
            
            override fun possibleResultPoints(resultPoints: MutableList<com.google.zxing.ResultPoint>?) {
                // Optional: Handle result points for UI feedback
            }
        })
        
        // Add flashlight toggle if available
        val flashlightFab = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fab_flashlight)
        flashlightFab?.setOnClickListener {
            try {
                barcodeView.setTorchOn()
                speakText("Flashlight toggled")
            } catch (e: Exception) {
                // Handle flashlight toggle error
                showError("Flashlight not available")
            }
        }
        
        // Set up scanning line animation
        setupScanningAnimation()
    }
    
    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this, this)
    }
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.getDefault())
            isTtsInitialized = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            
            if (isTtsInitialized) {
                // Speak initial instructions
                speakText("QR code scanner ready. Position the health card QR code within the frame to scan.")
            }
        }
    }
    
    private fun setupScanningAnimation() {
        scanningAnimation = ObjectAnimator.ofFloat(scanningLine, "translationY", 0f, 250f).apply {
            duration = 2000
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
        }
    }
    
    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                startScanning()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun startScanning() {
        isScanning = true
        barcodeView.resume()
        scanningAnimation?.start()
        showStatusMessage("Ready to scan", false)
        speakText("Scanner active. Position QR code in the frame.")
    }
    
    private fun stopScanning() {
        isScanning = false
        barcodeView.pause()
        scanningAnimation?.cancel()
    }
    
    private fun handleScannedQRCode(qrData: String) {
        stopScanning()
        showStatusMessage("Processing QR code...", false)
        speakText("QR code detected. Processing...")
        
        // Validate QR code format
        if (!QRCodeUtils.isValidHealthCardQR(qrData)) {
            showError("Invalid QR code. Please scan a valid HealthSetu health card.")
            speakText("Invalid QR code detected. Please try again with a valid health card.")
            resumeScanning()
            return
        }
        
        // Process the scanned QR code
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = healthCardService.scanQRCode(qrData)
                
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            val healthCard = result.data
                            if (healthCard != null) {
                                showStatusMessage("Health card found!", true)
                                speakText("Health card successfully scanned for ${healthCard.cardId}")
                                
                                // Return success result
                                val resultIntent = Intent().apply {
                                    putExtra(EXTRA_SCANNED_DATA, qrData)
                                    putExtra(EXTRA_HEALTH_CARD_ID, healthCard.cardId)
                                }
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            } else {
                                showError("Health card not found in database")
                                speakText("Health card not found. Please try again or contact support.")
                                resumeScanning()
                            }
                        }
                        is Result.Error -> {
                            showError("Error scanning QR code: ${result.message}")
                            speakText("Error processing QR code. Please try again.")
                            resumeScanning()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error processing QR code: ${e.message}")
                    speakText("Error processing QR code. Please try again.")
                    resumeScanning()
                }
            }
        }
    }
    
    private fun showManualEntryDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_manual_entry, null)
        val textInputLayout = dialogView.findViewById<TextInputLayout>(R.id.text_input_layout)
        val editText = dialogView.findViewById<TextInputEditText>(R.id.edit_text_health_card_id)
        
        val dialog = AlertDialog.Builder(this)
            .setTitle("Enter Health Card ID")
            .setMessage("Enter the health card ID manually if QR scanning is not working")
            .setView(dialogView)
            .setPositiveButton("Search") { _, _ ->
                val healthCardId = editText.text.toString().trim()
                if (healthCardId.isNotEmpty()) {
                    searchHealthCardById(healthCardId)
                } else {
                    Toast.makeText(this, "Please enter a valid health card ID", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
        
        dialog.show()
        speakText("Manual entry dialog opened. Enter health card ID using the keyboard.")
    }
    
    private fun searchHealthCardById(healthCardId: String) {
        showStatusMessage("Searching for health card...", false)
        speakText("Searching for health card ID $healthCardId")
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = healthCardService.getHealthCard(healthCardId)
                
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> {
                            val healthCard = result.data
                            if (healthCard != null) {
                                showStatusMessage("Health card found!", true)
                                speakText("Health card found successfully")
                                
                                val resultIntent = Intent().apply {
                                    putExtra(EXTRA_HEALTH_CARD_ID, healthCard.cardId)
                                }
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            } else {
                                showError("Health card not found")
                                speakText("Health card not found. Please check the ID and try again.")
                            }
                        }
                        is Result.Error -> {
                            showError("Error searching for health card: ${result.message}")
                            speakText("Error searching for health card. Please try again.")
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error searching for health card: ${e.message}")
                    speakText("Error searching for health card. Please try again.")
                }
            }
        }
    }
    
    private fun showStatusMessage(message: String, isSuccess: Boolean) {
        statusMessage.text = message
        statusMessage.setBackgroundColor(
            ContextCompat.getColor(
                this,
                if (isSuccess) R.color.success_green else R.color.health_blue
            )
        )
        statusMessage.visibility = View.VISIBLE
        
        // Hide after 3 seconds if not success
        if (!isSuccess) {
            statusMessage.postDelayed({
                statusMessage.visibility = View.GONE
            }, 3000)
        }
    }
    
    private fun speakInstructions() {
        val instructions = "To scan a health card QR code: " +
                "Position the QR code within the scanning frame. " +
                "Make sure the code is well lit and clearly visible. " +
                "The scanner will automatically detect and process the code. " +
                "If scanning doesn't work, you can use manual entry by tapping the manual entry button."
        speakText(instructions)
    }
    
    private fun speakText(text: String) {
        if (isTtsInitialized) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        showStatusMessage(message, false)
    }
    
    private fun resumeScanning() {
        // Resume scanning after a short delay
        barcodeView.postDelayed({
            if (!isFinishing) {
                startScanning()
            }
        }, 2000)
    }
    
    override fun onResume() {
        super.onResume()
        if (isScanning) {
            barcodeView.resume()
            scanningAnimation?.start()
        }
    }
    
    override fun onPause() {
        super.onPause()
        barcodeView.pause()
        scanningAnimation?.cancel()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        qrCodeScannerService.close()
        textToSpeech?.shutdown()
        scanningAnimation?.cancel()
    }
}