package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

/**
 * Data model for simplified Medical Record view for Villagers
 * Wraps or extends HealthRecord for easier display
 */
data class MedicalRecordSummary(
    val id: String,
    val date: Timestamp?,
    val doctorName: String,
    val diagnosis: String,
    val type: String = "Consultation",
    val status: String = "Completed"
)

/**
 * Health Alert model for critical notifications
 */
data class HealthAlert(
    @DocumentId
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val severity: AlertSeverity = AlertSeverity.INFO,
    val category: AlertCategory = AlertCategory.GENERAL,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    var isRead: Boolean = false,
    val actionUrl: String? = null // Optional link to specific activity
)

enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

enum class AlertCategory {
    GENERAL,
    VACCINATION,
    APPOINTMENT,
    MEDICATION,
    SCREENING
}
