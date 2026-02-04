package com.example.healthsetu.services

import com.example.healthsetu.utils.QRCodeUtils
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.collections.shouldBeEmpty

/**
 * Unit tests for offline QR code validation functionality
 * Tests QR code generation, parsing, and validation without database dependencies
 */
class OfflineQRCodeValidationTest : StringSpec({
    
    "QR code generation creates valid health card data" {
        // Given
        val cardId = "HC_TEST_001"
        val bloodGroup = "A_POSITIVE"
        val allergies = listOf("PENICILLIN", "SHELLFISH")
        val conditions = listOf("DIABETES", "HYPERTENSION")
        val medications = listOf("INSULIN", "EPINEPHRINE")
        
        // When
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = conditions,
            emergencyMedications = medications
        )
        
        // Then
        qrData.shouldNotBeNull()
        qrData shouldContain cardId
        qrData shouldContain bloodGroup
        qrData shouldContain "HEALTHSETU_CARD"
        qrData shouldContain "1.0"
        
        // Verify it can be parsed back
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        parsedData.shouldNotBeNull()
        parsedData["cardId"] shouldBe cardId
        parsedData["bloodGroup"] shouldBe bloodGroup
    }
    
    "QR code validation correctly identifies valid HealthSetu QR codes" {
        // Given - Valid HealthSetu QR code
        val cardId = "HC_VALID_001"
        val bloodGroup = "B_POSITIVE"
        val qrData = QRCodeUtils.generateHealthCardQRData(cardId, bloodGroup)
        
        // When
        val isValid = QRCodeUtils.isValidHealthCardQR(qrData)
        
        // Then
        isValid.shouldBeTrue()
    }
    
    "QR code validation rejects invalid QR code formats" {
        // Given - Various invalid QR code formats
        val invalidQRCodes = listOf(
            "invalid json",
            "{\"type\": \"OTHER_APP\"}",
            "{\"type\": \"HEALTHSETU_CARD\"}",  // Missing required fields
            "https://example.com",
            "plain text",
            "",
            "null",
            "{\"cardId\": \"HC_001\"}",  // Missing type and bloodGroup
            "{\"type\": \"HEALTHSETU_CARD\", \"cardId\": \"HC_001\"}"  // Missing bloodGroup
        )
        
        invalidQRCodes.forEach { invalidQR ->
            // When
            val isValid = QRCodeUtils.isValidHealthCardQR(invalidQR)
            
            // Then
            isValid.shouldBeFalse()
        }
    }
    
    "QR code parsing extracts correct card ID" {
        // Given
        val cardId = "HC_EXTRACT_TEST"
        val bloodGroup = "O_NEGATIVE"
        val qrData = QRCodeUtils.generateHealthCardQRData(cardId, bloodGroup)
        
        // When
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(qrData)
        
        // Then
        extractedCardId shouldBe cardId
    }
    
    "QR code parsing returns null for invalid data" {
        // Given - Invalid QR data
        val invalidQRData = "invalid qr data"
        
        // When
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(invalidQRData)
        val parsedData = QRCodeUtils.parseHealthCardQRData(invalidQRData)
        
        // Then
        extractedCardId.shouldBeNull()
        parsedData.shouldBeNull()
    }
    
    "QR code handles minimal health card data correctly" {
        // Given - Health card with only required fields
        val cardId = "HC_MINIMAL"
        val bloodGroup = "AB_POSITIVE"
        val qrData = QRCodeUtils.generateHealthCardQRData(cardId, bloodGroup)
        
        // When
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        
        // Then
        parsedData.shouldNotBeNull()
        parsedData["cardId"] shouldBe cardId
        parsedData["bloodGroup"] shouldBe bloodGroup
        parsedData["type"] shouldBe "HEALTHSETU_CARD"
        parsedData["version"] shouldBe "1.0"
        
        @Suppress("UNCHECKED_CAST")
        val allergies = parsedData["allergies"] as? List<String>
        allergies?.shouldBeEmpty()
        
        @Suppress("UNCHECKED_CAST")
        val conditions = parsedData["chronicConditions"] as? List<String>
        conditions?.shouldBeEmpty()
        
        @Suppress("UNCHECKED_CAST")
        val medications = parsedData["emergencyMedications"] as? List<String>
        medications?.shouldBeEmpty()
    }
    
    "QR code handles complex medical data correctly" {
        // Given
        val cardId = "HC_COMPLEX_001"
        val bloodGroup = "AB_NEGATIVE"
        val allergies = listOf("PENICILLIN", "SHELLFISH", "LATEX", "PEANUTS")
        val conditions = listOf("DIABETES_TYPE_2", "HYPERTENSION", "ASTHMA", "HEART_DISEASE")
        val medications = listOf("INSULIN", "EPINEPHRINE", "ALBUTEROL", "NITROGLYCERIN")
        
        // When
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = conditions,
            emergencyMedications = medications
        )
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        
        // Then
        parsedData.shouldNotBeNull()
        parsedData["cardId"] shouldBe cardId
        parsedData["bloodGroup"] shouldBe bloodGroup
        
        @Suppress("UNCHECKED_CAST")
        val parsedAllergies = parsedData["allergies"] as? List<String>
        parsedAllergies shouldBe allergies
        
        @Suppress("UNCHECKED_CAST")
        val parsedConditions = parsedData["chronicConditions"] as? List<String>
        parsedConditions shouldBe conditions
        
        @Suppress("UNCHECKED_CAST")
        val parsedMedications = parsedData["emergencyMedications"] as? List<String>
        parsedMedications shouldBe medications
    }
    
    "QR code validation works with all blood group types" {
        val bloodGroups = listOf("A_POSITIVE", "A_NEGATIVE", "B_POSITIVE", "B_NEGATIVE", 
                                "AB_POSITIVE", "AB_NEGATIVE", "O_POSITIVE", "O_NEGATIVE")
        
        bloodGroups.forEach { bloodGroup ->
            // Given
            val cardId = "HC_BLOOD_${bloodGroup}"
            
            // When
            val qrData = QRCodeUtils.generateHealthCardQRData(cardId, bloodGroup)
            val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
            
            // Then
            parsedData.shouldNotBeNull()
            parsedData["bloodGroup"] shouldBe bloodGroup
            QRCodeUtils.isValidHealthCardQR(qrData).shouldBeTrue()
            QRCodeUtils.extractCardIdFromQR(qrData) shouldBe cardId
        }
    }
    
    "QR code generation and parsing maintains data integrity through multiple roundtrips" {
        // Test multiple roundtrips to ensure data integrity
        val testCases = listOf(
            Triple("HC_001", "A_POSITIVE", listOf("PENICILLIN")),
            Triple("HC_002", "B_NEGATIVE", listOf("SHELLFISH", "LATEX")),
            Triple("HC_003", "AB_POSITIVE", emptyList()),
            Triple("HC_004", "O_NEGATIVE", listOf("PEANUTS", "SULFA", "IODINE", "ASPIRIN"))
        )
        
        testCases.forEach { (cardId, bloodGroup, allergies) ->
            // Generate QR code
            val qrData = QRCodeUtils.generateHealthCardQRData(
                cardId = cardId,
                bloodGroup = bloodGroup,
                allergies = allergies
            )
            
            // Parse QR code
            val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
            
            // Verify data integrity
            parsedData.shouldNotBeNull()
            parsedData["cardId"] shouldBe cardId
            parsedData["bloodGroup"] shouldBe bloodGroup
            
            @Suppress("UNCHECKED_CAST")
            val parsedAllergies = parsedData["allergies"] as? List<String>
            parsedAllergies shouldBe allergies
            
            // Verify QR is valid
            QRCodeUtils.isValidHealthCardQR(qrData).shouldBeTrue()
            
            // Verify card ID extraction
            QRCodeUtils.extractCardIdFromQR(qrData) shouldBe cardId
        }
    }
    
    "QR code validation works completely offline without network dependencies" {
        // This test simulates complete offline operation
        // by only using local QRCodeUtils methods without any external dependencies
        
        // Generate QR code data offline
        val cardId = "HC_OFFLINE_001"
        val bloodGroup = "B_NEGATIVE"
        val allergies = listOf("SULFA", "IODINE")
        val conditions = listOf("HYPERTENSION")
        val medications = listOf("LISINOPRIL")
        
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = conditions,
            emergencyMedications = medications
        )
        
        // Validate QR code format (offline)
        QRCodeUtils.isValidHealthCardQR(qrData).shouldBeTrue()
        
        // Parse QR code data (offline)
        val parsedData = QRCodeUtils.parseHealthCardQRData(qrData)
        parsedData.shouldNotBeNull()
        
        // Extract card ID (offline)
        val extractedCardId = QRCodeUtils.extractCardIdFromQR(qrData)
        extractedCardId shouldBe cardId
        
        // Verify all data integrity (offline)
        parsedData["cardId"] shouldBe cardId
        parsedData["bloodGroup"] shouldBe bloodGroup
        parsedData["type"] shouldBe "HEALTHSETU_CARD"
        parsedData["version"] shouldBe "1.0"
        
        @Suppress("UNCHECKED_CAST")
        val parsedAllergies = parsedData["allergies"] as? List<String>
        parsedAllergies shouldBe allergies
        
        @Suppress("UNCHECKED_CAST")
        val parsedConditions = parsedData["chronicConditions"] as? List<String>
        parsedConditions shouldBe conditions
        
        @Suppress("UNCHECKED_CAST")
        val parsedMedications = parsedData["emergencyMedications"] as? List<String>
        parsedMedications shouldBe medications
    }
})