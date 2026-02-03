package com.example.healthsetu

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.healthsetu.services.HealthCardService
import com.example.healthsetu.services.QRCodeScannerService
import com.example.healthsetu.services.Result
import com.example.healthsetu.utils.QRCodeUtils
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Activity for scanning QR codes using camera
 * Integrates with ML Kit and ZXing for comprehensive QR code scanning
 */
@AndroidEntryPoint
class QRCodeScannerActivity : AppCompatActivity() {
    
    @Inject
    lateinit var healthCardService: HealthCardService
    
    @Inject
    lateinit var qrCodeScannerService: QRCodeScannerService
    
    private lateinit var barcodeView: DecoratedBarcodeView
    private var isScanning = false
    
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
        
        setupUI()
        checkCameraPermission()
    }
    
    private fun setupUI() {
        barcodeView = findViewById(R.id.barcode_scanner)
        
        // Set up back button click listener
        val backButton = findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_back)
        backButton.setOnClickListener { finish() }
        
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
            } catch (e: Exception) {
                // Handle flashlight toggle error
                showError("Flashlight not available")
            }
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
    }
    
    private fun stopScanning() {
        isScanning = false
        barcodeView.pause()
    }
    
    private fun handleScannedQRCode(qrData: String) {
        stopScanning()
        
        // Validate QR code format
        if (!QRCodeUtils.isValidHealthCardQR(qrData)) {
            showError("Invalid QR code. Please scan a valid HealthSetu health card.")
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
                                // Return success result
                                val resultIntent = Intent().apply {
                                    putExtra(EXTRA_SCANNED_DATA, qrData)
                                    putExtra(EXTRA_HEALTH_CARD_ID, healthCard.cardId)
                                }
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            } else {
                                showError("Health card not found in database")
                                resumeScanning()
                            }
                        }
                        is Result.Error -> {
                            showError("Error scanning QR code: ${result.message}")
                            resumeScanning()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error processing QR code: ${e.message}")
                    resumeScanning()
                }
            }
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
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
        }
    }
    
    override fun onPause() {
        super.onPause()
        barcodeView.pause()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        qrCodeScannerService.close()
    }
}