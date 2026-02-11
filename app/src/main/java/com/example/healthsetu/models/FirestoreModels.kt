package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/**
 * User model for Firestore
 */
data class User(
    @DocumentId
    val id: String = "",
    val role: String = "", // "villager", "health_worker", "doctor", "admin"
    val name: String = "",
    val phone: String = "",
    val email: String? = null,
    val language: String = "en", // "en", "hi", "gu"
    val village: String? = null,
    val hospital: String? = null,
    val specialization: String? = null,
    val medicalLicense: String? = null,
    val organization: String? = null,
    val designation: String? = null,
    val district: String? = null,
    val state: String? = null,
    val profilePictureUrl: String? = null,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val lastLogin: Timestamp? = null,
    val isActive: Boolean = true
)

/**
 * Health Record model for Firestore - Updated comprehensive version
 */
data class FirestoreHealthRecord(
    @DocumentId
    val id: String = "",
    val recordId: String = "",
    val patientId: String = "",
    val healthWorkerId: String = "",
    val healthWorkerName: String = "",
    @ServerTimestamp
    val visitDate: Timestamp? = null,
    
    // Vital Signs
    val vitalSigns: FirestoreVitalSigns? = null,
    
    // Clinical Data
    val symptoms: List<FirestoreSymptom> = emptyList(),
    val diagnosis: String = "",
    val treatment: String = "",
    val visitNotes: String = "",
    val riskLevel: String = "LOW", // RiskLevel enum as string
    val followUpRequired: Boolean = false,
    @ServerTimestamp
    val followUpDate: Timestamp? = null,
    
    // Related Medical Data
    val prescriptions: List<FirestorePrescription> = emptyList(),
    val labResults: List<FirestoreLabResult> = emptyList(),
    
    // Metadata
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
    val syncVersion: Int = 1,
    val isDeleted: Boolean = false
)

/**
 * Comprehensive vital signs model for Firestore
 */
data class FirestoreVitalSigns(
    val bloodPressure: FirestoreBloodPressure? = null,
    val heartRate: Int? = null,
    val temperature: Double? = null,
    val weight: Double? = null,
    val height: Double? = null,
    val bloodSugar: Double? = null,
    val oxygenSaturation: Int? = null,
    val respiratoryRate: Int? = null,
    @ServerTimestamp
    val recordedAt: Timestamp? = null,
    val notes: String = ""
)

/**
 * Blood pressure measurement for Firestore
 */
data class FirestoreBloodPressure(
    val systolic: Int = 0,
    val diastolic: Int = 0,
    val measurementMethod: String = "MANUAL" // BPMeasurementMethod enum as string
)

/**
 * Symptom information for Firestore
 */
data class FirestoreSymptom(
    val name: String = "",
    val severity: String = "MILD", // SymptomSeverity enum as string
    val duration: String = "",
    val description: String = "",
    val bodyPart: String = "",
    @ServerTimestamp
    val onsetDate: Timestamp? = null,
    val triggers: List<String> = emptyList(),
    val relievingFactors: List<String> = emptyList()
)

/**
 * Prescription information for Firestore
 */
data class FirestorePrescription(
    val prescriptionId: String = "",
    val medicationName: String = "",
    val dosage: String = "",
    val frequency: String = "AS_NEEDED", // MedicationFrequency enum as string
    val duration: String = "",
    val instructions: String = "",
    val prescribedBy: String = "",
    @ServerTimestamp
    val prescribedDate: Timestamp? = null,
    val isActive: Boolean = true,
    val sideEffects: List<String> = emptyList(),
    val contraindications: List<String> = emptyList()
)

/**
 * Laboratory test result for Firestore
 */
data class FirestoreLabResult(
    val testId: String = "",
    val testName: String = "",
    val testType: String = "BLOOD_TEST", // LabTestType enum as string
    val result: String = "",
    val normalRange: String = "",
    val unit: String = "",
    val isAbnormal: Boolean = false,
    @ServerTimestamp
    val testDate: Timestamp? = null,
    val laboratoryName: String = "",
    val technicianName: String = "",
    val notes: String = ""
)

/**
 * Medical history entry for Firestore
 */
data class FirestoreMedicalHistoryEntry(
    val entryId: String = "",
    val patientId: String = "",
    @ServerTimestamp
    val date: Timestamp? = null,
    val condition: String = "",
    val treatment: String = "",
    val doctor: String = "",
    val hospital: String = "",
    val outcome: String = "ONGOING", // TreatmentOutcome enum as string
    val notes: String = "",
    val documents: List<String> = emptyList(),
    val isChronicCondition: Boolean = false,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
    val syncVersion: Int = 1,
    val isDeleted: Boolean = false
)

/**
 * Vaccination record
 */
data class Vaccination(
    val name: String = "",
    val date: Timestamp? = null,
    val nextDue: Timestamp? = null,
    val batchNumber: String? = null,
    val administeredBy: String? = null
)

// EmergencyContact and MedicalHistoryEntry are defined in HealthCardModels.kt

/**
 * Health Worker model
 */
data class HealthWorker(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val assignedVillages: List<String> = emptyList(),
    val assignedDistrict: String? = null,
    val certification: String? = null,
    val visits: List<String> = emptyList(), // Visit IDs
    val performance: WorkerPerformance? = null,
    @ServerTimestamp
    val joinedAt: Timestamp? = null
)

/**
 * Worker performance metrics
 */
data class WorkerPerformance(
    val totalVisits: Int = 0,
    val patientsServed: Int = 0,
    val averageRating: Double = 0.0,
    val lastMonthVisits: Int = 0
)

/**
 * Visit record
 */
data class Visit(
    @DocumentId
    val id: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val village: String = "",
    @ServerTimestamp
    val visitDate: Timestamp? = null,
    val vitals: Vitals? = null,
    val symptoms: List<String> = emptyList(),
    val diagnosis: String? = null,
    val prescriptions: List<String> = emptyList(),
    val notes: String? = null,
    val followUpRequired: Boolean = false,
    val followUpDate: Timestamp? = null,
    val status: String = "completed" // "scheduled", "in_progress", "completed", "cancelled"
)

/**
 * Legacy vital signs model - kept for backward compatibility
 * Use VitalSigns from health records for new implementations
 */
data class Vitals(
    val bloodPressureSystolic: Int? = null,
    val bloodPressureDiastolic: Int? = null,
    val bloodSugar: Int? = null,
    val temperature: Double? = null,
    val weight: Double? = null,
    val height: Double? = null,
    val heartRate: Int? = null,
    val oxygenSaturation: Int? = null
)

/**
 * Alert model
 */
data class Alert(
    @DocumentId
    val id: String = "",
    val type: String = "", // "outbreak", "high_risk", "vaccination", "general"
    val title: String = "",
    val message: String = "",
    val village: String? = null,
    val district: String? = null,
    val severity: String = "low", // "low", "medium", "high", "critical"
    val affectedCount: Int = 0,
    val isActive: Boolean = true,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null,
    val createdBy: String? = null
)

/**
 * Emergency model
 */
data class Emergency(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val location: GeoLocation? = null,
    val address: String? = null,
    val bloodGroup: String? = null,
    val medicalConditions: List<String> = emptyList(),
    val status: String = "active", // "active", "responded", "resolved", "cancelled"
    @ServerTimestamp
    val timestamp: Timestamp? = null,
    val responders: List<String> = emptyList(), // User IDs of responders
    val nearestHospital: String? = null,
    val estimatedArrivalTime: Int? = null, // in minutes
    val notes: String? = null
)

/**
 * Geographic location
 */
data class GeoLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float? = null
)

/**
 * Village model
 */
data class Village(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val district: String = "",
    val state: String = "",
    val population: Int = 0,
    val assignedHealthWorkers: List<String> = emptyList(),
    val nearestHospital: String? = null,
    val nearestPHC: String? = null, // Primary Health Center
    val waterQualityStatus: String = "unknown", // "safe", "unsafe", "unknown"
    val sanitationRating: Int = 0, // 1-5
    @ServerTimestamp
    val lastUpdated: Timestamp? = null
)

/**
 * Home Visit Request model
 */
data class HomeVisitRequest(
    @DocumentId
    val id: String = "",
    val villagerId: String = "",
    val villagerName: String = "",
    val villagerPhone: String = "",
    val villagerVillage: String = "",
    val healthWorkerId: String = "",
    val healthWorkerName: String = "",
    val reason: String = "",
    val notes: String = "",
    val status: String = "pending", // "pending", "accepted", "completed", "cancelled"
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    val scheduledDate: Timestamp? = null,
    val completedDate: Timestamp? = null
)
