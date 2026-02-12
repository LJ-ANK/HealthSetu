package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.VaccinationRecord

/**
 * Adapter for displaying vaccinations in a vaccination drive
 * Requirements: 9.5
 */
class VaccinationDriveAdapter(
    private val onRemoveClick: (VaccinationRecord) -> Unit
) : RecyclerView.Adapter<VaccinationDriveAdapter.VaccinationDriveViewHolder>() {

    private var vaccinations = listOf<VaccinationRecord>()

    fun updateVaccinations(newVaccinations: List<VaccinationRecord>) {
        vaccinations = newVaccinations
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VaccinationDriveViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vaccination_drive, parent, false)
        return VaccinationDriveViewHolder(view)
    }

    override fun onBindViewHolder(holder: VaccinationDriveViewHolder, position: Int) {
        holder.bind(vaccinations[position], position + 1)
    }

    override fun getItemCount(): Int = vaccinations.size

    inner class VaccinationDriveViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val numberText: TextView = itemView.findViewById(R.id.numberText)
        private val patientIdText: TextView = itemView.findViewById(R.id.patientIdText)
        private val vaccineNameText: TextView = itemView.findViewById(R.id.vaccineNameText)
        private val btnRemove: ImageButton = itemView.findViewById(R.id.btnRemove)

        fun bind(record: VaccinationRecord, position: Int) {
            numberText.text = "$position."
            patientIdText.text = "Patient ID: ${record.patientId}"
            vaccineNameText.text = record.vaccineName

            btnRemove.setOnClickListener {
                onRemoveClick(record)
            }
        }
    }
}
