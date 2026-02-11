package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.Medication
import com.google.android.material.button.MaterialButton

/**
 * Adapter for displaying medications in a RecyclerView
 * Includes accessibility features like voice playback
 */
class MedicationAdapter(
    private val onPlayClick: (Medication) -> Unit
) : RecyclerView.Adapter<MedicationAdapter.MedicationViewHolder>() {

    private var medications = listOf<Medication>()

    fun updateMedications(newMedications: List<Medication>) {
        medications = newMedications
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medication, parent, false)
        return MedicationViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicationViewHolder, position: Int) {
        holder.bind(medications[position])
    }

    override fun getItemCount(): Int = medications.size

    inner class MedicationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val emergencyIndicator: View = itemView.findViewById(R.id.emergency_indicator)
        private val medicationName: TextView = itemView.findViewById(R.id.medication_name)
        private val medicationDosage: TextView = itemView.findViewById(R.id.medication_dosage)
        private val medicationPrescribedBy: TextView = itemView.findViewById(R.id.medication_prescribed_by)
        private val emergencyBadge: TextView = itemView.findViewById(R.id.emergency_badge)
        private val btnPlayMedication: MaterialButton = itemView.findViewById(R.id.btn_play_medication)

        fun bind(medication: Medication) {
            medicationName.text = medication.name
            
            // Format dosage and frequency
            val dosageText = "${medication.dosage}, ${formatFrequency(medication.frequency.name)}"
            medicationDosage.text = dosageText

            // Show prescribing doctor if available
            if (medication.prescribedBy.isNotEmpty()) {
                medicationPrescribedBy.text = "Prescribed by: ${medication.prescribedBy}"
                medicationPrescribedBy.visibility = View.VISIBLE
            } else {
                medicationPrescribedBy.visibility = View.GONE
            }

            // Show emergency badge and update indicator color
            if (medication.isEmergencyMedication) {
                emergencyBadge.visibility = View.VISIBLE
                emergencyIndicator.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, R.color.accent_red)
                )
            } else {
                emergencyBadge.visibility = View.GONE
                emergencyIndicator.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, R.color.success_green)
                )
            }

            // Set up voice playback
            btnPlayMedication.setOnClickListener {
                onPlayClick(medication)
            }

            // Set content description for accessibility
            val emergencyText = if (medication.isEmergencyMedication) "Emergency medication" else "Medication"
            val prescribedText = if (medication.prescribedBy.isNotEmpty()) 
                "prescribed by ${medication.prescribedBy}" else "prescriber unknown"
            
            itemView.contentDescription = "$emergencyText: ${medication.name}, " +
                    "Dosage: ${medication.dosage}, " +
                    "Frequency: ${formatFrequency(medication.frequency.name)}, " +
                    prescribedText
        }

        private fun formatFrequency(frequency: String): String {
            return when (frequency) {
                "ONCE_DAILY" -> "Once daily"
                "TWICE_DAILY" -> "Twice daily"
                "THREE_TIMES_DAILY" -> "Three times daily"
                "FOUR_TIMES_DAILY" -> "Four times daily"
                "AS_NEEDED" -> "As needed"
                "WEEKLY" -> "Weekly"
                "MONTHLY" -> "Monthly"
                else -> frequency.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }
            }
        }
    }
}