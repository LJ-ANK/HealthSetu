package com.example.healthsetu.services

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for scanning QR codes using ML Kit Barcode Scanning API
 * Provides methods for scanning QR codes from images and camera input
 */
@Singleton
class QRCodeScannerService @Inject constructor() {
    
    private val scanner = BarcodeScanning.getClient()
    
    /**
     * Scans a bitmap image for QR codes
     * 
     * @param bitmap The bitmap image to scan
     * @return List of detected QR code values, empty if none found
     */
    suspend fun scanQRCodeFromBitmap(bitmap: Bitmap): List<String> {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val barcodes = scanner.process(image).await()
            
            barcodes.mapNotNull { barcode ->
                if (barcode.format == Barcode.FORMAT_QR_CODE) {
                    barcode.rawValue
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    /**
     * Scans an InputImage for QR codes
     * 
     * @param image The InputImage to scan
     * @return List of detected QR code values, empty if none found
     */
    suspend fun scanQRCodeFromImage(image: InputImage): List<String> {
        return try {
            val barcodes = scanner.process(image).await()
            
            barcodes.mapNotNull { barcode ->
                if (barcode.format == Barcode.FORMAT_QR_CODE) {
                    barcode.rawValue
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    /**
     * Scans for all types of barcodes in an image
     * 
     * @param image The InputImage to scan
     * @return List of detected barcodes with their format and value
     */
    suspend fun scanAllBarcodesFromImage(image: InputImage): List<ScannedBarcode> {
        return try {
            val barcodes = scanner.process(image).await()
            
            barcodes.map { barcode ->
                ScannedBarcode(
                    format = barcode.format,
                    value = barcode.rawValue ?: "",
                    displayValue = barcode.displayValue ?: "",
                    boundingBox = barcode.boundingBox
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    /**
     * Checks if the scanner is available and ready
     * 
     * @return true if the scanner is ready to use
     */
    fun isScannerReady(): Boolean {
        return scanner != null
    }
    
    /**
     * Closes the scanner and releases resources
     */
    fun close() {
        try {
            scanner?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

/**
 * Data class representing a scanned barcode
 */
data class ScannedBarcode(
    val format: Int,
    val value: String,
    val displayValue: String,
    val boundingBox: android.graphics.Rect?
) {
    /**
     * Checks if this is a QR code
     */
    fun isQRCode(): Boolean = format == Barcode.FORMAT_QR_CODE
    
    /**
     * Gets a human-readable format name
     */
    fun getFormatName(): String {
        return when (format) {
            Barcode.FORMAT_QR_CODE -> "QR Code"
            Barcode.FORMAT_CODE_128 -> "Code 128"
            Barcode.FORMAT_CODE_39 -> "Code 39"
            Barcode.FORMAT_CODE_93 -> "Code 93"
            Barcode.FORMAT_CODABAR -> "Codabar"
            Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
            Barcode.FORMAT_EAN_13 -> "EAN-13"
            Barcode.FORMAT_EAN_8 -> "EAN-8"
            Barcode.FORMAT_ITF -> "ITF"
            Barcode.FORMAT_UPC_A -> "UPC-A"
            Barcode.FORMAT_UPC_E -> "UPC-E"
            Barcode.FORMAT_PDF417 -> "PDF417"
            Barcode.FORMAT_AZTEC -> "Aztec"
            else -> "Unknown"
        }
    }
}