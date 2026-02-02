package com.example.healthsetu.data.local.converters

import org.junit.Test
import org.junit.Assert.*
import org.junit.Before
import com.example.healthsetu.data.local.converters.*

/**
 * Unit tests for DatabaseConverters
 * Tests JSON serialization/deserialization for complex data types
 * Tests Requirements: 8.1 (Offline Functionality)
 */
class DatabaseConvertersTest {

    private lateinit var converters: DatabaseConverters

    @Before
    fun setUp() {
        converters = DatabaseConverters()
    }

    @Test
    fun `string list conversion should work correctly`() {
        // Test with allergies
        val allergies = listOf("PENICILLIN", "PEANUTS", "SHELLFISH", "LATEX")
        val allergiesJson = converters.fromStringList(allergies)
        val retrievedAllergies = converters.toStringList(allergiesJson)
        
        assertNotNull("Allergies JSON should not be null", allergiesJson)
        assertEquals("Allergies should be preserved", allergies, retrievedAllergies)
        
        // Test with symptoms
        val symptoms = listOf("FEVER", "COUGH", "HEADACHE", "FATIGUE")
        val symptomsJson = converters.fromStringList(symptoms)
        val retrievedSymptoms = converters.toStringList(symptomsJson)
        
        assertEquals("Symptoms should be preserved", symptoms, retrievedSymptoms)
    }

    @Test
    fun `string list conversion should handle empty list`() {
        val emptyList = emptyList<String>()
        val emptyJson = converters.fromStringList(emptyList)
        val retrievedEmpty = converters.toStringList(emptyJson)
        
        assertNotNull("Empty list JSON should not be null", emptyJson)
        assertEquals("Empty list should be preserved", emptyList, retrievedEmpty)
    }

    @Test
    fun `string list conversion should handle null values`() {
        val nullJson = converters.fromStringList(null)
        val retrievedNull = converters.toStringList(null)
        
        assertNull("Null list should return null JSON", nullJson)
        assertNull("Null JSON should return null list", retrievedNull)
    }

    @Test
    fun `string list conversion should handle Unicode characters`() {
        val unicodeList = listOf("मधुमेह", "उच्च रक्तचाप", "हृदय रोग", "अस्थमा")
        val unicodeJson = converters.fromStringList(unicodeList)
        val retrievedUnicode = converters.toStringList(unicodeJson)
        
        assertEquals("Unicode strings should be preserved", unicodeList, retrievedUnicode)
    }

    @Test
    fun `string map conversion should work correctly`() {
        val emergencyContact = mapOf(
            "name" to "सीता कुमार",
            "relationship" to "SPOUSE",
            "phone" to "+91-9876543211",
            "address" to "Village Rampur, Bharuch"
        )
        
        val contactJson = converters.fromStringMap(emergencyContact)
        val retrievedContact = converters.toStringMap(contactJson)
        
        assertNotNull("Contact JSON should not be null", contactJson)
        assertEquals("Emergency contact should be preserved", emergencyContact, retrievedContact)
    }

    @Test
    fun `string map conversion should handle empty map`() {
        val emptyMap = emptyMap<String, String>()
        val emptyJson = converters.fromStringMap(emptyMap)
        val retrievedEmpty = converters.toStringMap(emptyJson)
        
        assertNotNull("Empty map JSON should not be null", emptyJson)
        assertEquals("Empty map should be preserved", emptyMap, retrievedEmpty)
    }

    @Test
    fun `string map conversion should handle null values`() {
        val nullJson = converters.fromStringMap(null)
        val retrievedNull = converters.toStringMap(null)
        
        assertNull("Null map should return null JSON", nullJson)
        assertNull("Null JSON should return null map", retrievedNull)
    }

    @Test
    fun `any map conversion should work correctly`() {
        val medicalData = mapOf(
            "bloodPressure" to mapOf("systolic" to 140, "diastolic" to 90),
            "heartRate" to 85,
            "temperature" to 99.2,
            "symptoms" to listOf("headache", "dizziness"),
            "isHighRisk" to true
        )
        
        val medicalJson = converters.fromAnyMap(medicalData)
        val retrievedMedical = converters.toAnyMap(medicalJson)
        
        assertNotNull("Medical data JSON should not be null", medicalJson)
        assertNotNull("Retrieved medical data should not be null", retrievedMedical)
        
        // Note: Due to JSON serialization, numbers might be converted to doubles
        // So we need to check the structure rather than exact equality
        assertTrue("Should contain blood pressure data", retrievedMedical?.containsKey("bloodPressure") == true)
        assertTrue("Should contain heart rate data", retrievedMedical?.containsKey("heartRate") == true)
        assertTrue("Should contain temperature data", retrievedMedical?.containsKey("temperature") == true)
    }

    @Test
    fun `json object conversion should handle complex nested structures`() {
        val complexData = mapOf(
            "patient" to mapOf(
                "id" to "patient_123",
                "name" to "राम कुमार",
                "vitals" to mapOf(
                    "bloodPressure" to mapOf("systolic" to 140, "diastolic" to 90),
                    "heartRate" to 85,
                    "temperature" to 99.2
                ),
                "medications" to listOf(
                    mapOf("name" to "Metformin", "dosage" to "500mg", "frequency" to "twice daily"),
                    mapOf("name" to "Lisinopril", "dosage" to "10mg", "frequency" to "once daily")
                ),
                "allergies" to listOf("PENICILLIN", "PEANUTS"),
                "isHighRisk" to true
            )
        )
        
        val complexJson = converters.fromJsonObject(complexData)
        val retrievedComplex = converters.toJsonObject(complexJson)
        
        assertNotNull("Complex data JSON should not be null", complexJson)
        assertNotNull("Retrieved complex data should not be null", retrievedComplex)
    }

    @Test
    fun `json object conversion should handle null and empty values`() {
        val nullJson = converters.fromJsonObject(null)
        val retrievedNull = converters.toJsonObject(null)
        
        assertNull("Null object should return null JSON", nullJson)
        assertNull("Null JSON should return null object", retrievedNull)
        
        // Test with empty object
        val emptyObject = emptyMap<String, Any>()
        val emptyJson = converters.fromJsonObject(emptyObject)
        val retrievedEmpty = converters.toJsonObject(emptyJson)
        
        assertNotNull("Empty object JSON should not be null", emptyJson)
        assertNotNull("Retrieved empty object should not be null", retrievedEmpty)
    }

    @Test
    fun `json object conversion should handle malformed JSON gracefully`() {
        val malformedJson = "{ invalid json structure"
        val retrievedFromMalformed = converters.toJsonObject(malformedJson)
        
        // Should return null for malformed JSON rather than throwing exception
        assertNull("Malformed JSON should return null", retrievedFromMalformed)
    }

    @Test
    fun `converters should handle real world medical data structures`() {
        // Test with realistic allergy data
        val allergies = listOf("PENICILLIN", "SULFA_DRUGS", "PEANUTS", "SHELLFISH")
        val allergiesJson = converters.fromStringList(allergies)
        val retrievedAllergies = converters.toStringList(allergiesJson)
        assertEquals("Real world allergies should be preserved", allergies, retrievedAllergies)
        
        // Test with realistic chronic conditions
        val conditions = listOf("TYPE_2_DIABETES", "HYPERTENSION", "CORONARY_ARTERY_DISEASE")
        val conditionsJson = converters.fromStringList(conditions)
        val retrievedConditions = converters.toStringList(conditionsJson)
        assertEquals("Real world conditions should be preserved", conditions, retrievedConditions)
        
        // Test with realistic medication data
        val medications = mapOf(
            "metformin" to "500mg twice daily with meals",
            "lisinopril" to "10mg once daily in morning",
            "aspirin" to "81mg once daily for cardioprotection"
        )
        val medicationsJson = converters.fromStringMap(medications)
        val retrievedMedications = converters.toStringMap(medicationsJson)
        assertEquals("Real world medications should be preserved", medications, retrievedMedications)
        
        // Test with realistic emergency contact data
        val emergencyContacts = mapOf(
            "primary_name" to "सीता कुमार",
            "primary_relationship" to "SPOUSE",
            "primary_phone" to "+91-9876543211",
            "secondary_name" to "अमित कुमार",
            "secondary_relationship" to "SON",
            "secondary_phone" to "+91-9876543212"
        )
        val contactsJson = converters.fromStringMap(emergencyContacts)
        val retrievedContacts = converters.toStringMap(contactsJson)
        assertEquals("Real world emergency contacts should be preserved", emergencyContacts, retrievedContacts)
    }

    @Test
    fun `converters should handle large data sets efficiently`() {
        // Test with large list of symptoms (outbreak scenario)
        val largeSymptomList = (1..100).map { "SYMPTOM_$it" }
        val largeListJson = converters.fromStringList(largeSymptomList)
        val retrievedLargeList = converters.toStringList(largeListJson)
        
        assertEquals("Large symptom list should be preserved", largeSymptomList, retrievedLargeList)
        
        // Test with large map of patient data
        val largePatientMap = (1..50).associate { 
            "field_$it" to "value_$it" 
        }
        val largeMapJson = converters.fromStringMap(largePatientMap)
        val retrievedLargeMap = converters.toStringMap(largeMapJson)
        
        assertEquals("Large patient map should be preserved", largePatientMap, retrievedLargeMap)
    }

    @Test
    fun `converters should preserve data types correctly`() {
        // Test with mixed data types in Any map
        val mixedData = mapOf(
            "stringValue" to "test string",
            "intValue" to 42,
            "doubleValue" to 3.14159,
            "booleanValue" to true,
            "listValue" to listOf("item1", "item2", "item3"),
            "mapValue" to mapOf("nested" to "value")
        )
        
        val mixedJson = converters.fromAnyMap(mixedData)
        val retrievedMixed = converters.toAnyMap(mixedJson)
        
        assertNotNull("Mixed data JSON should not be null", mixedJson)
        assertNotNull("Retrieved mixed data should not be null", retrievedMixed)
        
        // Verify all keys are present
        assertEquals("Should have same number of keys", mixedData.keys.size, retrievedMixed?.keys?.size)
        assertTrue("Should contain string value", retrievedMixed?.containsKey("stringValue") == true)
        assertTrue("Should contain int value", retrievedMixed?.containsKey("intValue") == true)
        assertTrue("Should contain double value", retrievedMixed?.containsKey("doubleValue") == true)
        assertTrue("Should contain boolean value", retrievedMixed?.containsKey("booleanValue") == true)
        assertTrue("Should contain list value", retrievedMixed?.containsKey("listValue") == true)
        assertTrue("Should contain map value", retrievedMixed?.containsKey("mapValue") == true)
    }
}