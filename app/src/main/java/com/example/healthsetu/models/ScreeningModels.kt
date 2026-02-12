package com.example.healthsetu.models

import com.google.firebase.Timestamp

/**
 * Community Screening Models
 * Requirements: 2.4 - Community Health Screening
 */

/**
 * Represents a community screening event
 */
data class ScreeningEvent(
    val id: String = "",
    val date: Long = 0L,
    val location: String = "",
    val screeningType: ScreeningType = ScreeningType.GENERAL,
    val conductedBy: String = "", // Health worker ID
    val patients: List<ScreeningRecord> = emptyList(),
    val createdAt: Timestamp = Timestamp.now(),
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    /**
     * Calculate summary statistics
     */
    fun getSummary(): ScreeningSummary {
        val totalScreened = patients.size
        val highRiskCount = patients.count { it.isHighRisk }
        val averageBP = patients.mapNotNull { it.bloodPressure }.let { bpList ->
            if (bpList.isNotEmpty()) {
                val avgSystolic = bpList.map { it.systolic }.average()
                val avgDiastolic = bpList.map { it.diastolic }.average()
                BloodPressure(avgSystolic.toInt(), avgDiastolic.toInt())
            } else null
        }
        
        return ScreeningSummary(
            totalScreened = totalScreened,
            highRiskCount = highRiskCount,
            averageBloodPressure = averageBP,
            screeningType = screeningType,
            location = location,
            date = date
        )
    }
}

/**
 * Individual patient screening record
 */
data class ScreeningRecord(
    val patientId: String = "",
    val patientName: String = "",
    val bloodPressure: BloodPressure? = null,
    val temperature: Double? = null,
    val weight: Double? = null,
    val height: Double? = null,
    val bloodSugar: Double? = null,
    val isHighRisk: Boolean = false,
    val notes: String = "",
    val screenedAt: Timestamp = Timestamp.now()
) {
    /**
     * Auto-calculate high risk based on vitals
     */
    fun calculateHighRisk(): Boolean {
        // High risk if:
        // - BP systolic > 140 or diastolic > 90
        // - Temperature > 100.4°F (38°C)
        // - Blood sugar > 200 mg/dL
        
        val highBP = bloodPressure?.let { 
            it.systolic > 140 || it.diastolic > 90 
        } ?: false
        
        val highTemp = temperature?.let { it > 38.0 } ?: false
        val highSugar = bloodSugar?.let { it > 200.0 } ?: false
        
        return highBP || highTemp || highSugar
    }
    
    /**
     * Calculate BMI if height and weight available
     */
    fun calculateBMI(): Double? {
        return if (weight != null && height != null && height > 0) {
            weight / ((height / 100) * (height / 100))
        } else null
    }
}

/**
 * Screening event summary
 */
data class ScreeningSummary(
    val totalScreened: Int = 0,
    val highRiskCount: Int = 0,
    val averageBloodPressure: BloodPressure? = null,
    val screeningType: ScreeningType = ScreeningType.GENERAL,
    val location: String = "",
    val date: Long = 0L
) {
    fun getHighRiskPercentage(): Double {
        return if (totalScreened > 0) {
            (highRiskCount.toDouble() / totalScreened) * 100
        } else 0.0
    }
}

/**
 * Types of screening events
 */
enum class ScreeningType(val displayName: String) {
    GENERAL("General Health Screening"),
    DIABETES("Diabetes Screening"),
    HYPERTENSION("Hypertension Screening"),
    MATERNAL("Maternal Health Screening"),
    CHILD_HEALTH("Child Health Screening"),
    ELDERLY("Elderly Health Screening"),
    NUTRITION("Nutrition Assessment");
    
    companion object {
        fun getDisplayNames(): List<String> = values().map { it.displayName }
        
        fun fromDisplayName(name: String): ScreeningType? {
            return values().find { it.displayName == name }
        }
    }
}

/**
 * Sync status for offline support
 */
enum class SyncStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED
}
