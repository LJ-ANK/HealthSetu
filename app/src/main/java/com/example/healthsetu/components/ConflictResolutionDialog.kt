package com.example.healthsetu.components

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.healthsetu.R
import com.example.healthsetu.sync.DataConflict
import com.example.healthsetu.sync.ResolutionStrategy
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.*

/**
 * Dialog for resolving data conflicts between local and remote versions
 * Allows health workers to choose resolution strategy for conflicted data
 * Requirements: 8.5
 */
class ConflictResolutionDialog : DialogFragment() {

    private lateinit var conflict: DataConflict
    private var onResolutionSelected: ((ResolutionStrategy) -> Unit)? = null
    
    private lateinit var tvConflictDescription: TextView
    private lateinit var tvLocalVersion: TextView
    private lateinit var tvLocalTimestamp: TextView
    private lateinit var tvRemoteVersion: TextView
    private lateinit var tvRemoteTimestamp: TextView
    private lateinit var btnUseLocal: Button
    private lateinit var btnUseRemote: Button
    private lateinit var btnMerge: Button

    companion object {
        private const val ARG_CONFLICT = "conflict"
        
        fun newInstance(conflict: DataConflict): ConflictResolutionDialog {
            val dialog = ConflictResolutionDialog()
            val args = Bundle()
            args.putString(ARG_CONFLICT, Gson().toJson(conflict))
            dialog.arguments = args
            return dialog
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val conflictJson = arguments?.getString(ARG_CONFLICT)
        conflict = Gson().fromJson(conflictJson, DataConflict::class.java)

        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_conflict_resolution, null)

        initializeViews(view)
        setupConflictData()
        setupClickListeners()

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .setCancelable(false)
            .create()
    }

    private fun initializeViews(view: View) {
        tvConflictDescription = view.findViewById(R.id.tvConflictDescription)
        tvLocalVersion = view.findViewById(R.id.tvLocalVersion)
        tvLocalTimestamp = view.findViewById(R.id.tvLocalTimestamp)
        tvRemoteVersion = view.findViewById(R.id.tvRemoteVersion)
        tvRemoteTimestamp = view.findViewById(R.id.tvRemoteTimestamp)
        btnUseLocal = view.findViewById(R.id.btnUseLocal)
        btnUseRemote = view.findViewById(R.id.btnUseRemote)
        btnMerge = view.findViewById(R.id.btnMerge)
    }

    private fun setupConflictData() {
        // Set description based on entity type
        val description = when (conflict.entityType) {
            "HEALTH_RECORD" -> "A health record was modified both locally and remotely."
            "VILLAGER" -> "Patient information was updated both locally and remotely."
            "EMERGENCY_ALERT" -> "An emergency alert was modified in multiple locations."
            else -> "Data was modified both locally and remotely."
        }
        tvConflictDescription.text = description

        // Format and display local version
        tvLocalVersion.text = formatDataForDisplay(conflict.localVersion)
        tvLocalTimestamp.text = "Modified: ${formatTimestamp(conflict.localTimestamp)}"

        // Format and display remote version
        tvRemoteVersion.text = formatDataForDisplay(conflict.remoteVersion)
        tvRemoteTimestamp.text = "Modified: ${formatTimestamp(conflict.remoteTimestamp)}"

        // Show/hide merge button based on conflict type
        btnMerge.visibility = if (canMergeConflict()) View.VISIBLE else View.GONE
    }

    private fun setupClickListeners() {
        btnUseLocal.setOnClickListener {
            onResolutionSelected?.invoke(ResolutionStrategy.LAST_WRITE_WINS)
            dismiss()
        }

        btnUseRemote.setOnClickListener {
            onResolutionSelected?.invoke(ResolutionStrategy.MEDICAL_DATA_PRIORITY)
            dismiss()
        }

        btnMerge.setOnClickListener {
            onResolutionSelected?.invoke(ResolutionStrategy.ADDITIVE_MERGE)
            dismiss()
        }
    }

    private fun formatDataForDisplay(jsonData: String): String {
        return try {
            val jsonElement = JsonParser.parseString(jsonData)
            val jsonObject = jsonElement.asJsonObject
            
            val displayText = StringBuilder()
            
            // Extract key fields for display based on entity type
            when (conflict.entityType) {
                "HEALTH_RECORD" -> {
                    jsonObject.get("vitalSigns")?.asJsonObject?.let { vitals ->
                        vitals.get("bloodPressure")?.asJsonObject?.let { bp ->
                            val systolic = bp.get("systolic")?.asInt
                            val diastolic = bp.get("diastolic")?.asInt
                            displayText.append("Blood Pressure: $systolic/$diastolic mmHg\n")
                        }
                        vitals.get("heartRate")?.asInt?.let { hr ->
                            displayText.append("Heart Rate: $hr bpm\n")
                        }
                        vitals.get("temperature")?.asDouble?.let { temp ->
                            displayText.append("Temperature: $temp°C\n")
                        }
                    }
                    jsonObject.get("diagnosis")?.asString?.let { diagnosis ->
                        displayText.append("Diagnosis: $diagnosis\n")
                    }
                }
                "VILLAGER" -> {
                    jsonObject.get("personalInfo")?.asJsonObject?.let { info ->
                        info.get("name")?.asString?.let { name ->
                            displayText.append("Name: $name\n")
                        }
                        info.get("phoneNumber")?.asString?.let { phone ->
                            displayText.append("Phone: $phone\n")
                        }
                    }
                    jsonObject.get("healthCard")?.asJsonObject?.let { card ->
                        card.get("bloodGroup")?.asString?.let { bg ->
                            displayText.append("Blood Group: $bg\n")
                        }
                    }
                }
                else -> {
                    // Generic display for other types
                    displayText.append("Entity ID: ${conflict.entityId}\n")
                    displayText.append("Type: ${conflict.entityType}")
                }
            }
            
            displayText.toString().ifEmpty { "No displayable data" }
        } catch (e: Exception) {
            "Unable to parse data"
        }
    }

    private fun formatTimestamp(timestamp: Long): String {
        val formatter = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        return formatter.format(Date(timestamp))
    }

    private fun canMergeConflict(): Boolean {
        // Only allow merge for certain types of conflicts
        return when (conflict.conflictType) {
            com.example.healthsetu.sync.ConflictType.CONCURRENT_MODIFICATION -> true
            else -> false
        }
    }

    /**
     * Set callback for when resolution is selected
     */
    fun setOnResolutionSelectedListener(listener: (ResolutionStrategy) -> Unit) {
        onResolutionSelected = listener
    }
}