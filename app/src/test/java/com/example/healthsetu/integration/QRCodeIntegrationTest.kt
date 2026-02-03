package com.example.healthsetu.integration

import com.example.healthsetu.models.*
import com.example.healthsetu.utils.QRCodeUtils
import org.junit.Test
import org.junit.Assert.*

/**
 * Integration tests for QR code functionality
 * Tests the complete flow from health card data to QR code generation and parsing
 */
class QRCodeIntegrationTest {
    
    @Test
    fun `complete QR code workflow - generation to parsing`() {
        // Given - Create health card data
        val cardId = "HC_INTEGRATION_TEST"
        val bloodGroup = "A_POSITIVE"
        val allergies = listOf("PENICILLIN", "SHELLFISH")
        val chronicConditions = listOf("DIABETES", "HYPERTENSION")
        val emergencyMedications = listOf("INSULIN", "EPINEPHRINE")
        
        // When - Generate QR code data
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = chronicConditions,
            emergencyMedications = emergencyMedications
        )
        
        // Then - Verify QR code data is valid
        assertNotNull("QR data should not be null", qrData)
        assertTrue("QR data should be valid HealthSetu format", 
            QRCodeUtils.isValidHealthCardQR(qrData))
        
        // And - Parse the QR code data
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        assertNotNull("Parsed data should not be null", parsedData)
        
        // And - Verify all data is preserved
        assertEquals("Card ID should match", cardId, parsedData?.get("cardId"))
        assertEquals("Blood group should match", bloodGroup, parsedData?.get("bloodGroup"))
        assertEquals("Type should be HEALTHSETU_CARD", "HEALTHSETU_CARD", parsedData?.get("type"))
        assertEquals("Version should be 1.0", "1.0", parsedData?.get("version"))
        
        // And - Verify allergies are preserved
        val parsedAllergies = parsedData?.get("allergies") as? List<*>
        assertNotNull("Allergies should be present", parsedAllergies)
        assertEquals("Allergies count should match", allergies.size, parsedAllergies?.size)
        assertTrue("Should contain PENICILLIN", parsedAllergies?.contains("PENICILLIN") == true)
        assertTrue("Should contain SHELLFISH", parsedAllergies?.contains("SHELLFISH") == true)
        
        // And - Verify chronic conditions are preserved
        val parsedConditions = parsedData?.get("chronicConditions") as? List<*>
        assertNotNull("Chronic conditions should be present", parsedConditions)
        assertEquals("Conditions count should match", chronicConditions.size, parsedConditions?.size)
        assertTrue("Should contain DIABETES", parsedConditions?.contains("DIABETES") == true)
        assertTrue("Should contain HYPERTENSION", parsedConditions?.contains("HYPERTENSION") == true)
        
        // And - Verify emergency medications are preserved
        val parsedMedications = parsedData?.get("emergencyMedications") as? List<*>
        assertNotNull("Emergency medications should be present", parsedMedications)
        assertEquals("Medications count should match", emergencyMedications.size, parsedMedications?.size)
        assertTrue("Should contain INSULIN", parsedMedications?.contains("INSULIN") == true)
        assertTrue("Should contain EPINEPHRINE", parsedMedications?.contains("EPINEPHRINE") == true)
        
        // And - Verify timestamp is present and reasonable
        val timestamp = (parsedData?.get("timestamp") as? Double)?.toLong()
        assertNotNull("Timestamp should be present", timestamp)
        assertTrue("Timestamp should be recent", 
            timestamp!! > System.currentTimeMillis() - 10000) // Within last 10 seconds
    }
    
    @Test
    fun `QR code extraction works correctly`() {
        // Given
        val cardId = "HC_EXTRACT_TEST"
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = "O_NEGATIVE"
        )
        
        // When
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(qrData)
        
        // Then
        assertEquals("Extracted card ID should match", cardId, extractedCardId)
    }
    
    @Test
    fun `QR code validation works for different scenarios`() {
        // Valid QR code
        val validQR = QRCodeUtils.generateHealthCardQRData("HC_VALID", "B_POSITIVE")
        assertTrue("Valid QR should pass validation", QRCodeUtils.isValidHealthCardQR(validQR))
        
        // Invalid QR code - not JSON
        assertFalse("Non-JSON should fail validation", 
            QRCodeUtils.isValidHealthCardQR("not json"))
        
        // Invalid QR code - wrong type
        val wrongTypeQR = """{"type": "OTHER_APP", "cardId": "123"}"""
        assertFalse("Wrong type should fail validation", 
            QRCodeUtils.isValidHealthCardQR(wrongTypeQR))
        
        // Invalid QR code - missing cardId
        val missingCardIdQR = """{"type": "HEALTHSETU_CARD", "version": "1.0"}"""
        assertFalse("Missing cardId should fail validation", 
            QRCodeUtils.isValidHealthCardQR(missingCardIdQR))
        
        // Invalid QR code - missing bloodGroup
        val missingBloodGroupQR = """{"type": "HEALTHSETU_CARD", "cardId": "123"}"""
        assertFalse("Missing bloodGroup should fail validation", 
            QRCodeUtils.isValidHealthCardQR(missingBloodGroupQR))
    }
    
    @Test
    fun `QR code handles empty and null data gracefully`() {
        // Empty lists should work
        val qrWithEmptyLists = QRCodeUtils.generateHealthCardQRData(
            cardId = "HC_EMPTY",
            bloodGroup = "AB_POSITIVE",
            allergies = emptyList(),
            chronicConditions = emptyList(),
            emergencyMedications = emptyList()
        )
        
        assertTrue("QR with empty lists should be valid", 
            QRCodeUtils.isValidHealthCardQR(qrWithEmptyLists))
        
        val parsedEmpty = QRCodeUtils.parseHealthCardQRData(qrWithEmptyLists)
        val allergies = parsedEmpty?.get("allergies") as? List<*>
        assertTrue("Empty allergies list should be preserved", allergies?.isEmpty() == true)
    }
    
    @Test
    fun `QR code data structure is consistent`() {
        // Generate multiple QR codes and verify structure consistency
        val testCases = listOf(
            Triple("HC_1", "A_POSITIVE", listOf("PENICILLIN")),
            Triple("HC_2", "B_NEGATIVE", listOf("LATEX", "PEANUTS")),
            Triple("HC_3", "O_POSITIVE", emptyList())
        )
        
        testCases.forEach { (cardId, bloodGroup, allergies) ->
            val qrData = QRCodeUtils.generateHealthCardQRData(
                cardId = cardId,
                bloodGroup = bloodGroup,
                allergies = allergies
            )
            
            val parsed = QRCodeUtils.parseHealthCardQRData(qrData)
            assertNotNull("Parsed data should not be null for $cardId", parsed)
            
            // Verify required fields are always present
            assertTrue("Should contain type", parsed?.containsKey("type") == true)
            assertTrue("Should contain version", parsed?.containsKey("version") == true)
            assertTrue("Should contain cardId", parsed?.containsKey("cardId") == true)
            assertTrue("Should contain bloodGroup", parsed?.containsKey("bloodGroup") == true)
            assertTrue("Should contain timestamp", parsed?.containsKey("timestamp") == true)
            assertTrue("Should contain allergies", parsed?.containsKey("allergies") == true)
            assertTrue("Should contain chronicConditions", parsed?.containsKey("chronicConditions") == true)
            assertTrue("Should contain emergencyMedications", parsed?.containsKey("emergencyMedications") == true)
        }
    }
}