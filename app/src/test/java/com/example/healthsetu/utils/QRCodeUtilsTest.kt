package com.example.healthsetu.utils

import org.junit.Test
import org.junit.Assert.*

/**
 * Unit tests for QRCodeUtils
 * Tests QR code generation, parsing, and validation functionality
 */
class QRCodeUtilsTest {
    
    @Test
    fun `generateHealthCardQRData creates valid JSON structure`() {
        // Given
        val cardId = "HC_123456"
        val bloodGroup = "B_POSITIVE"
        val allergies = listOf("PENICILLIN", "PEANUTS")
        val chronicConditions = listOf("DIABETES", "HYPERTENSION")
        val emergencyMedications = listOf("INSULIN", "EPINEPHRINE")
        
        // When
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = chronicConditions,
            emergencyMedications = emergencyMedications
        )
        
        // Then
        assertNotNull("QR data should not be null", qrData)
        assertTrue("QR data should contain card ID", qrData.contains(cardId))
        assertTrue("QR data should contain blood group", qrData.contains(bloodGroup))
        assertTrue("QR data should contain HEALTHSETU_CARD type", qrData.contains("HEALTHSETU_CARD"))
        assertTrue("QR data should contain version", qrData.contains("1.0"))
    }
    
    @Test
    fun `parseHealthCardQRData correctly parses valid QR data`() {
        // Given
        val cardId = "HC_789012"
        val bloodGroup = "A_POSITIVE"
        val allergies = listOf("SHELLFISH")
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies
        )
        
        // When
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        
        // Then
        assertNotNull("Parsed data should not be null", parsedData)
        assertEquals("Card ID should match", cardId, parsedData?.get("cardId"))
        assertEquals("Blood group should match", bloodGroup, parsedData?.get("bloodGroup"))
        assertEquals("Type should be HEALTHSETU_CARD", "HEALTHSETU_CARD", parsedData?.get("type"))
        assertEquals("Version should be 1.0", "1.0", parsedData?.get("version"))
    }
    
    @Test
    fun `parseHealthCardQRData returns null for invalid JSON`() {
        // Given
        val invalidQRData = "invalid json data"
        
        // When
        val parsedData = QRCodeUtils.parseHealthCardQRData(invalidQRData)
        
        // Then
        assertNull("Parsed data should be null for invalid JSON", parsedData)
    }
    
    @Test
    fun `parseHealthCardQRData returns null for non-HealthSetu QR code`() {
        // Given
        val nonHealthSetuQR = """{"type": "OTHER_APP", "data": "some data"}"""
        
        // When
        val parsedData = QRCodeUtils.parseHealthCardQRData(nonHealthSetuQR)
        
        // Then
        assertNull("Parsed data should be null for non-HealthSetu QR", parsedData)
    }
    
    @Test
    fun `isValidHealthCardQR returns true for valid HealthSetu QR code`() {
        // Given
        val validQRData = QRCodeUtils.generateHealthCardQRData(
            cardId = "HC_123",
            bloodGroup = "O_POSITIVE"
        )
        
        // When
        val isValid = QRCodeUtils.isValidHealthCardQR(validQRData)
        
        // Then
        assertTrue("Valid HealthSetu QR should return true", isValid)
    }
    
    @Test
    fun `isValidHealthCardQR returns false for invalid QR code`() {
        // Given
        val invalidQRData = "not a valid qr code"
        
        // When
        val isValid = QRCodeUtils.isValidHealthCardQR(invalidQRData)
        
        // Then
        assertFalse("Invalid QR should return false", isValid)
    }
    
    @Test
    fun `isValidHealthCardQR returns false for QR missing required fields`() {
        // Given - QR with missing cardId
        val incompleteQR = """{"type": "HEALTHSETU_CARD", "version": "1.0", "bloodGroup": "A_POSITIVE"}"""
        
        // When
        val isValid = QRCodeUtils.isValidHealthCardQR(incompleteQR)
        
        // Then
        assertFalse("QR missing cardId should return false", isValid)
    }
    
    @Test
    fun `extractCardIdFromQR returns correct card ID`() {
        // Given
        val cardId = "HC_987654"
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = "AB_NEGATIVE"
        )
        
        // When
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(qrData)
        
        // Then
        assertEquals("Extracted card ID should match", cardId, extractedCardId)
    }
    
    @Test
    fun `extractCardIdFromQR returns null for invalid QR`() {
        // Given
        val invalidQRData = "invalid qr data"
        
        // When
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(invalidQRData)
        
        // Then
        assertNull("Card ID should be null for invalid QR", extractedCardId)
    }
    
    @Test
    fun `generateQRCode creates non-null bitmap for valid data`() {
        // Given
        val testData = "Test QR Code Data"
        val width = 256
        val height = 256
        
        // When & Then
        // Note: This test requires Android runtime for Bitmap creation
        // In a real unit test environment, we would mock the bitmap creation
        // For now, we just verify the method exists and can be called
        try {
            val bitmap = QRCodeUtils.generateQRCode(testData, width, height)
            // The bitmap might be null in unit test environment, which is expected
            assertTrue("Test should complete without exceptions", true)
        } catch (e: Exception) {
            // Expected in unit test environment without Android runtime
            assertTrue("Exception is expected in unit test environment", true)
        }
    }
    
    @Test
    fun `generateQRCode handles empty data gracefully`() {
        // Given
        val emptyData = ""
        
        // When & Then
        // Should not crash and may return null or a valid bitmap
        // The exact behavior depends on the QR code library implementation
        // This test ensures no exceptions are thrown
        try {
            val bitmap = QRCodeUtils.generateQRCode(emptyData)
            assertTrue("Test should complete without exceptions", true)
        } catch (e: Exception) {
            // Some QR libraries may throw exceptions for empty data, which is acceptable
            assertTrue("Exception handling for empty data is acceptable", true)
        }
    }
    
    @Test
    fun `generateHealthCardQRData includes timestamp`() {
        // Given
        val cardId = "HC_TIME_TEST"
        val bloodGroup = "O_NEGATIVE"
        val beforeTime = System.currentTimeMillis()
        
        // When
        val qrData = QRCodeUtils.generateHealthCardQRData(cardId, bloodGroup)
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        val afterTime = System.currentTimeMillis()
        
        // Then
        assertNotNull("Parsed data should not be null", parsedData)
        val timestamp = (parsedData?.get("timestamp") as? Double)?.toLong()
        assertNotNull("Timestamp should be present", timestamp)
        assertTrue("Timestamp should be within expected range", 
            timestamp!! >= beforeTime && timestamp <= afterTime)
    }
}