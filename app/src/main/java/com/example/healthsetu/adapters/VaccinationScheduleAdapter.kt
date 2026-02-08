package com.example.healthsetu.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.VaccinationRecord
import com.example.healthsetu.models.VaccinationStatus
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying vaccination schedule with due date highlighting
 * Requirements: 9.2, 9.3
 */
class VaccinationScheduleAdapter(
    private val onRecordClick: (VaccinationRecord) -> Unit,
    private val onRecordVaccinationClick: (VaccinationRecord) -> Unit
) : RecyclerView.Adapter<VaccinationScheduleAdapter.VaccinationViewHolder>() {

    private var vaccinations = listOf<VaccinationRecord>()

    fun updateVaccinations(newVaccinations: List<VaccinationRecord>) {
        vaccinations = newVaccinations.sortedBy { it.dueDate?.toDate() }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VaccinationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vaccination_schedule, parent, false)
        return VaccinationViewHolder(view)
    }

    override fun onBindViewHolder(holder: VaccinationViewHolder, position: Int) {
        holder.bind(vaccinations[position])
    }

    override fun getItemCount(): Int = vaccinations.size

    inner class VaccinationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardView: CardView = itemView.findViewById(R.id.vaccinationCard)
        private val vaccineNameText: TextView = itemView.findViewById(R.id.vaccineNameText)
        private val doseInfoText: TextView = itemView.findViewById(R.id.doseInfoText)
        private val dueDateText: TextView = itemView.findViewById(R.id.dueDateText)
        private val statusText: TextView = itemView.findViewById(R.id.statusText)
        private val daysUntilDueText: TextView = itemView.findViewById(R.id.daysUntilDueText)
        private val btnRecordVaccination: MaterialButton = itemView.findViewById(R.id.btnRecordVaccination)

        fun bind(record: VaccinationRecord) {
            // Set vaccine name
            vaccineNameText.text = record.vaccineName

            // Set dose information
            doseInfoText.text = "Dose ${record.doseNumber} of ${record.totalDoses}"

            // Set due date
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dueDateText.text = record.dueDate?.toDate()?.let { dateFormat.format(it) } ?: "No date"

            // Set status
            statusText.text = when (record.status) {
                VaccinationStatus.SCHEDULED -> "Scheduled"
                VaccinationStatus.GIVEN -> "✓ Given"
                VaccinationStatus.MISSED -> "Missed"
                VaccinationStatus.CONTRAINDICATED -> "Contraindicated"
                VaccinationStatus.DEFERRED -> "Deferred"
                VaccinationStatus.CANCELLED -> "Cancelled"
            }

            // Highlight based on status and due date
            when {
                record.status == VaccinationStatus.GIVEN -> {
                    // Completed - green
                    cardView.setCardBackgroundColor(Color.parseColor("#E8F5E9"))
                    statusText.setTextColor(Color.parseColor("#2E7D32"))
                    daysUntilDueText.visibility = View.GONE
                    btnRecordVaccination.visibility = View.GONE
                }
                record.isOverdue() -> {
                    // Overdue - red
                    cardView.setCardBackgroundColor(Color.parseColor("#FFEBEE"))
                    statusText.setTextColor(Color.parseColor("#C62828"))
                    val daysOverdue = Math.abs(record.getDaysUntilDue() ?: 0)
                    daysUntilDueText.text = "⚠ $daysOverdue days overdue"
                    daysUntilDueText.setTextColor(Color.parseColor("#C62828"))
                    daysUntilDueText.visibility = View.VISIBLE
                    btnRecordVaccination.visibility = View.VISIBLE
                }
                record.isDueWithinDays(7) -> {
                    // Due soon - yellow
                    cardView.setCardBackgroundColor(Color.parseColor("#FFF9C4"))
                    statusText.setTextColor(Color.parseColor("#F57F17"))
                    val daysUntil = record.getDaysUntilDue() ?: 0
                    daysUntilDueText.text = "Due in $daysUntil days"
                    daysUntilDueText.setTextColor(Color.parseColor("#F57F17"))
                    daysUntilDueText.visibility = View.VISIBLE
                    btnRecordVaccination.visibility = View.VISIBLE
                }
                else -> {
                    // Future - default
                    cardView.setCardBackgroundColor(Color.WHITE)
                    statusText.setTextColor(Color.parseColor("#757575"))
                    val daysUntil = record.getDaysUntilDue() ?: 0
                    daysUntilDueText.text = "Due in $daysUntil days"
                    daysUntilDueText.setTextColor(Color.parseColor("#757575"))
                    daysUntilDueText.visibility = View.VISIBLE
                    btnRecordVaccination.visibility = View.VISIBLE
                }
            }

            // Click listeners
            cardView.setOnClickListener {
                onRecordClick(record)
            }

            btnRecordVaccination.setOnClickListener {
                onRecordVaccinationClick(record)
            }
        }
    }
}
