package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Simple Emergency Model for SOS system
 */
data class SimpleEmergency(
    @DocumentId
    val id: String = "",
    val villagerId: String = "",
    val villagerName: String = "",
    val villagerPhone: String = "",
    val villagerAddress: String = "",
    val district: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val status: String = "pending", // "pending" or "visited"
    val healthWorkerId: String? = null,
    val healthWorkerName: String? = null,
    val visitedAt: Timestamp? = null
)