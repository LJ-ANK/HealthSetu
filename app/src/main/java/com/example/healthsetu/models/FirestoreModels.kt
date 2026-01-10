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
 * Health Record model
 */
data class HealthRecord(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val qrCode: String = "",
    val bloodGroup: String? = null,
    val allergies: List<String> = emptyList(),
    val chronicConditions: List<String> = emptyList(),
    val currentMedications: List<String> = emptyList(),
    val vaccinations: List<Vaccination> = emptyList(),
    val emergencyContact: EmergencyContact? = null,
    val medicalHistory: List<MedicalHistoryEntry> = emptyList(),
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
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

/**
 * Emergency contact information
 */
data class EmergencyContact(
    val name: String = "",
    val relationship: String = "",
    val phone: String = "",
    val alternatePhone: String? = null
)

/**
 * Medical history entry
 */
data class MedicalHistoryEntry(
    val date: Timestamp? = null,
    val condition: String = "",
    val treatment: String? = null,
    val doctor: String? = null,
    val notes: String? = null
)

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
 * Vital signs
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
