package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying patients in the health worker dashboard
 * Provides quick access to patient details, vital signs recording, and visit scheduling
 * Requirements: 2.1, 2.2, 2.3
 */
class PatientListAdapter(
    private val onPatientClick: (VillagerProfile) -> Unit,
    private val onRecordVitalsClick: (VillagerProfile) -> Unit,
    private val onScheduleVisitClick: (VillagerProfile) -> Unit
) : RecyclerView.Adapter<PatientListAdapter.PatientViewHolder>() {

    private var patients = listOf<VillagerProfile>()

    fun updatePatients(newPatients: List<VillagerProfile>) {
        patients = newPatients
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PatientViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_patient_list, parent, false)
        return PatientViewHolder(view)
    }

    override fun onBindViewHolder(holder: PatientViewHolder, position: Int) {
        holder.bind(patients[position])
    }

    override fun getItemCount(): Int = patients.size

    inner class PatientViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val patientCard: MaterialCardView = itemView.findViewById(R.id.patientCard)
        private val riskIndicator: View = itemView.findViewById(R.id.riskIndicator)
        private val patientName: TextView = itemView.findViewById(R.id.patientName)
        private val patientAge: TextView = itemView.findViewById(R.id.patientAge)
        private val patientGender: TextView = itemView.findViewById(R.id.patientGender)
        private val patientPhone: TextView = itemView.findViewById(R.id.patientPhone)
        private val patientVillage: TextView = itemView.findViewById(R.id.patientVillage)
        private val riskBadge: TextView = itemView.findViewById(R.id.riskBadge)
        private val conditionsText: TextView = itemView.findViewById(R.id.conditionsText)
        private val allergiesIcon: ImageView = itemView.findViewById(R.id.allergiesIcon)
        private val lastVisitText: TextView = itemView.findViewById(R.id.lastVisitText)
        private val btnRecordVitals: MaterialButton = itemView.findViewById(R.id.btnRecordVitals)
        private val btnScheduleVisit: MaterialButton = itemView.findViewById(R.id.btnScheduleVisit)

        fun bind(patient: VillagerProfile) {
            // Basic patient information
            patientName.text = patient.personalInfo.name
            patientAge.text = "${patient.personalInfo.age} years"
            patientGender.text = formatGender(patient.personalInfo.gender)
            patientPhone.text = patient.personalInfo.phoneNumber
            patientVillage.text = patient.personalInfo.village

            // Risk assessment and indicators
            val riskLevel = assessPatientRisk(patient)
            setupRiskIndicators(riskLevel)

            // Medical conditions
            setupMedicalConditions(patient)

            // Allergies indicator
            if (patient.healthCard.allergies.isNotEmpty()) {
                allergiesIcon.visibility = View.VISIBLE
                val severeAllergies = patient.healthCard.allergies.any { 
                    it.severity == AllergySeverity.SEVERE || it.severity == AllergySeverity.LIFE_THREATENING 
                }
                allergiesIcon.setColorFilter(
                    ContextCompat.getColor(
                        itemView.context,
                        if (severeAllergies) R.color.accent_red else R.color.accent_orange
                    )
                )
            } else {
                allergiesIcon.visibility = View.GONE
            }

            // Last visit information
            setupLastVisitInfo(patient)

            // Click listeners
            patientCard.setOnClickListener {
                onPatientClick(patient)
            }

            btnRecordVitals.setOnClickListener {
                onRecordVitalsClick(patient)
            }

            btnScheduleVisit.setOnClickListener {
                onScheduleVisitClick(patient)
            }

            // Accessibility
            setupAccessibility(patient, riskLevel)
        }

        private fun assessPatientRisk(patient: VillagerProfile): RiskLevel {
            var riskLevel = RiskLevel.LOW

            // Check chronic conditions
            val chronicConditions = patient.healthCard.chronicConditions
            if (chronicConditions.isNotEmpty()) {
                val severeConditions = chronicConditions.any { 
                    it.severity == ConditionSeverity.SEVERE || 
                    it.currentStatus == ConditionStatus.WORSENING ||
                    it.currentStatus == ConditionStatus.CRITICAL
                }
                if (severeConditions) {
                    riskLevel = RiskLevel.HIGH
                } else {
                    riskLevel = RiskLevel.MEDIUM
                }
            }

            // Check severe allergies
            val severeAllergies = patient.healthCard.allergies.any { 
                it.severity == AllergySeverity.LIFE_THREATENING 
            }
            if (severeAllergies) {
                riskLevel = RiskLevel.CRITICAL
            }

            // Age-based risk
            if (patient.personalInfo.age >= 65) {
                riskLevel = maxOf(riskLevel, RiskLevel.MEDIUM)
            }

            return riskLevel
        }

        private fun setupRiskIndicators(riskLevel: RiskLevel) {
            val (color, text, visibility) = when (riskLevel) {
                RiskLevel.CRITICAL -> Triple(
                    R.color.accent_red,
                    "CRITICAL",
                    View.VISIBLE
                )
                RiskLevel.HIGH -> Triple(
                    R.color.accent_orange,
                    "HIGH RISK",
                    View.VISIBLE
                )
                RiskLevel.MEDIUM -> Triple(
                    R.color.accent_yellow,
                    "MEDIUM",
                    View.VISIBLE
                )
                RiskLevel.LOW -> Triple(
                    R.color.success_green,
                    "LOW",
                    View.GONE
                )
            }

            riskIndicator.setBackgroundColor(
                ContextCompat.getColor(itemView.context, color)
            )

            if (visibility == View.VISIBLE) {
                riskBadge.text = text
                riskBadge.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, color)
                )
                riskBadge.visibility = visibility
            } else {
                riskBadge.visibility = View.GONE
            }
        }

        private fun setupMedicalConditions(patient: VillagerProfile) {
            val conditions = patient.healthCard.chronicConditions
            if (conditions.isNotEmpty()) {
                val conditionNames = conditions.take(2).map { it.name }
                val displayText = if (conditions.size > 2) {
                    "${conditionNames.joinToString(", ")} +${conditions.size - 2} more"
                } else {
                    conditionNames.joinToString(", ")
                }
                conditionsText.text = displayText
                conditionsText.visibility = View.VISIBLE
            } else {
                conditionsText.visibility = View.GONE
            }
        }

        private fun setupLastVisitInfo(patient: VillagerProfile) {
            // For demo purposes, show a sample last visit
            // In real implementation, this would come from health records
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val sampleDate = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_MONTH, -(1..30).random())
            }.time
            
            lastVisitText.text = "Last visit: ${dateFormat.format(sampleDate)}"
        }

        private fun setupAccessibility(patient: VillagerProfile, riskLevel: RiskLevel) {
            val riskText = when (riskLevel) {
                RiskLevel.CRITICAL -> "Critical risk patient"
                RiskLevel.HIGH -> "High risk patient"
                RiskLevel.MEDIUM -> "Medium risk patient"
                RiskLevel.LOW -> "Low risk patient"
            }

            val conditionsText = if (patient.healthCard.chronicConditions.isNotEmpty()) {
                "Has chronic conditions: ${patient.healthCard.chronicConditions.joinToString { it.name }}"
            } else {
                "No chronic conditions"
            }

            val allergiesText = if (patient.healthCard.allergies.isNotEmpty()) {
                "Has allergies: ${patient.healthCard.allergies.joinToString { it.name }}"
            } else {
                "No known allergies"
            }

            patientCard.contentDescription = "$riskText. ${patient.personalInfo.name}, " +
                    "age ${patient.personalInfo.age}, ${formatGender(patient.personalInfo.gender)}, " +
                    "from ${patient.personalInfo.village}. $conditionsText. $allergiesText"

            btnRecordVitals.contentDescription = "Record vital signs for ${patient.personalInfo.name}"
            btnScheduleVisit.contentDescription = "Schedule visit for ${patient.personalInfo.name}"
        }

        private fun formatGender(gender: Gender): String {
            return when (gender) {
                Gender.MALE -> "Male"
                Gender.FEMALE -> "Female"
                Gender.OTHER -> "Other"
            }
        }
    }
}