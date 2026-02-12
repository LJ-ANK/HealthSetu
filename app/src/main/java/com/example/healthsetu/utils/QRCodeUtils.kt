package com.example.healthsetu.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

/**
 * Utility class for QR code generation and processing
 * Handles creation of QR codes for health card data
 */
object QRCodeUtils {
    
    /**
     * Generates a QR code bitmap from the given data
     * 
     * @param data The data to encode in the QR code
     * @param width The width of the QR code bitmap
     * @param height The height of the QR code bitmap
     * @return Bitmap containing the QR code, or null if generation fails
     */
    fun generateQRCode(data: String, width: Int = 512, height: Int = 512): Bitmap? {
        return try {
            val writer = QRCodeWriter()
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, 1)
            }
            
            val bitMatrix: BitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, width, height, hints)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            
            bitmap
        } catch (e: WriterException) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Generates QR code data string for a health card
     * Creates a JSON string with essential health information
     * 
     * @param cardId The health card ID
     * @param bloodGroup The patient's blood group
     * @param allergies List of allergies
     * @param chronicConditions List of chronic conditions
     * @param emergencyMedications List of emergency medications
     * @return JSON string containing health card data
     */
    fun generateHealthCardQRData(
        cardId: String,
        bloodGroup: String,
        allergies: List<String> = emptyList(),
        chronicConditions: List<String> = emptyList(),
        emergencyMedications: List<String> = emptyList()
    ): String {
        val healthData = mapOf(
            "type" to "HEALTHSETU_CARD",
            "version" to "1.0",
            "cardId" to cardId,
            "bloodGroup" to bloodGroup,
            "allergies" to allergies,
            "chronicConditions" to chronicConditions,
            "emergencyMedications" to emergencyMedications,
            "timestamp" to System.currentTimeMillis()
        )
        
        return com.google.gson.Gson().toJson(healthData)
    }
    
    /**
     * Parses QR code data to extract health card information
     * 
     * @param qrData The raw QR code data string
     * @return Map containing parsed health card data, or null if parsing fails
     */
    @Suppress("UNCHECKED_CAST")
    fun parseHealthCardQRData(qrData: String): Map<String, Any>? {
        return try {
            val gson = com.google.gson.Gson()
            val data = gson.fromJson(qrData, Map::class.java) as? Map<String, Any>
            
            // Validate that this is a HealthSetu QR code
            if (data?.get("type") == "HEALTHSETU_CARD") {
                data
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Validates QR code data format
     * 
     * @param qrData The QR code data to validate
     * @return true if the data is a valid HealthSetu health card QR code
     */
    fun isValidHealthCardQR(qrData: String): Boolean {
        val parsedData = parseHealthCardQRData(qrData)
        return parsedData != null && 
               parsedData.containsKey("cardId") && 
               parsedData.containsKey("bloodGroup")
    }
    
    /**
     * Extracts card ID from QR code data
     * 
     * @param qrData The QR code data string
     * @return The health card ID, or null if not found
     */
    fun extractCardIdFromQR(qrData: String): String? {
        val parsedData = parseHealthCardQRData(qrData)
        return parsedData?.get("cardId") as? String
    }
}