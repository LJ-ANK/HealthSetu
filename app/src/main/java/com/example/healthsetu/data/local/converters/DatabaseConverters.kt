package com.example.healthsetu.data.local.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Type converters for Room database
 * Handles conversion between complex types and database-storable types
 */
class DatabaseConverters {
    
    private val gson = Gson()
    
    // String List Converters
    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return if (value == null) null else gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return if (value == null) null else {
            val listType = object : TypeToken<List<String>>() {}.type
            gson.fromJson(value, listType)
        }
    }
    
    // Map<String, String> Converters
    @TypeConverter
    fun fromStringMap(value: Map<String, String>?): String? {
        return if (value == null) null else gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringMap(value: String?): Map<String, String>? {
        return if (value == null) null else {
            val mapType = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(value, mapType)
        }
    }
    
    // Map<String, Any> Converters (for flexible JSON storage)
    @TypeConverter
    fun fromAnyMap(value: Map<String, Any>?): String? {
        return if (value == null) null else gson.toJson(value)
    }
    
    @TypeConverter
    fun toAnyMap(value: String?): Map<String, Any>? {
        return if (value == null) null else {
            val mapType = object : TypeToken<Map<String, Any>>() {}.type
            gson.fromJson(value, mapType)
        }
    }
    
    // Generic JSON object converter (for complex nested objects)
    @TypeConverter
    fun fromJsonObject(value: Any?): String? {
        return if (value == null) null else gson.toJson(value)
    }
    
    @TypeConverter
    fun toJsonObject(value: String?): Any? {
        return if (value == null) null else {
            try {
                gson.fromJson(value, Any::class.java)
            } catch (e: Exception) {
                null
            }
        }
    }
}

/**
 * Data classes for structured JSON storage in database
 */

/**
 * Emergency contact information
 */
data class EmergencyContact(
    val name: String,
    val relationship: String, // SPOUSE, PARENT, CHILD, SIBLING, FRIEND, etc.
    val phoneNumber: String,
    val isPrimary: Boolean = false
)

/**
 * Medication information
 */
data class Medication(
    val name: String,
    val dosage: String,
    val frequency: String, // ONCE_DAILY, TWICE_DAILY, THREE_TIMES_DAILY, etc.
    val startDate: Long?,
    val endDate: Long?,
    val instructions: String?,
    val isActive: Boolean = true
)

/**
 * Allergy information
 */
data class Allergy(
    val allergen: String,
    val severity: String, // MILD, MODERATE, SEVERE, LIFE_THREATENING
    val reaction: String?,
    val notes: String?
)

/**
 * Chronic condition information
 */
data class ChronicCondition(
    val condition: String,
    val diagnosedDate: Long?,
    val severity: String?, // MILD, MODERATE, SEVERE
    val status: String, // ACTIVE, CONTROLLED, REMISSION
    val notes: String?
)

/**
 * Symptom information
 */
data class Symptom(
    val name: String,
    val severity: String, // MILD, MODERATE, SEVERE
    val duration: String?, // Duration description
    val notes: String?
)

/**
 * Medical summary for emergencies
 */
data class MedicalSummary(
    val bloodGroup: String,
    val allergies: List<String>,
    val chronicConditions: List<String>,
    val currentMedications: List<String>,
    val emergencyNotes: String?
)

/**
 * Vaccination information
 */
data class VaccinationInfo(
    val vaccineName: String,
    val doseNumber: Int,
    val dateGiven: Long,
    val batchNumber: String?,
    val administeredBy: String,
    val siteOfInjection: String?,
    val adverseEvents: List<String>?
)

/**
 * Location information
 */
data class LocationInfo(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val address: String?,
    val timestamp: Long
)

/**
 * Vital signs ranges for validation
 */
object VitalSignsRanges {
    // Blood Pressure ranges (mmHg)
    val NORMAL_SYSTOLIC_RANGE = 90..120
    val NORMAL_DIASTOLIC_RANGE = 60..80
    val HIGH_SYSTOLIC_THRESHOLD = 140
    val HIGH_DIASTOLIC_THRESHOLD = 90
    
    // Heart Rate ranges (bpm)
    val NORMAL_HEART_RATE_RANGE = 60..100
    val HIGH_HEART_RATE_THRESHOLD = 100
    val LOW_HEART_RATE_THRESHOLD = 60
    
    // Temperature ranges (Fahrenheit)
    val NORMAL_TEMPERATURE_RANGE = 97.0..99.5
    val FEVER_THRESHOLD = 100.4
    val HIGH_FEVER_THRESHOLD = 103.0
    
    // Blood Sugar ranges (mg/dL)
    val NORMAL_FASTING_GLUCOSE_RANGE = 70..100
    val PREDIABETIC_GLUCOSE_RANGE = 100..125
    val DIABETIC_GLUCOSE_THRESHOLD = 126
    
    // Oxygen Saturation ranges (%)
    val NORMAL_OXYGEN_SATURATION_RANGE = 95..100
    val LOW_OXYGEN_SATURATION_THRESHOLD = 95
}

/**
 * Risk level definitions
 */
enum class RiskLevel(val displayName: String, val priority: Int) {
    LOW("Low Risk", 1),
    MEDIUM("Medium Risk", 2),
    HIGH("High Risk", 3),
    CRITICAL("Critical", 4)
}

/**
 * Gender definitions
 */
enum class Gender(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other")
}

/**
 * Blood group definitions
 */
enum class BloodGroup(val displayName: String) {
    A_POSITIVE("A+"),
    A_NEGATIVE("A-"),
    B_POSITIVE("B+"),
    B_NEGATIVE("B-"),
    AB_POSITIVE("AB+"),
    AB_NEGATIVE("AB-"),
    O_POSITIVE("O+"),
    O_NEGATIVE("O-"),
    UNKNOWN("Unknown")
}