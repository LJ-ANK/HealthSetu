package com.example.healthsetu.components

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.healthsetu.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Reusable Help Dialog Fragment
 * Displays guidance and instructions for complex screens
 */
class HelpDialogFragment : DialogFragment() {

    private var helpTitle: String = "Help"
    private var helpContent: String = ""

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        helpTitle = arguments?.getString(ARG_TITLE) ?: "Help"
        helpContent = arguments?.getString(ARG_CONTENT) ?: ""

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(helpTitle)
            .setMessage(helpContent)
            .setPositiveButton("Got it") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_CONTENT = "content"

        fun newInstance(title: String, content: String): HelpDialogFragment {
            val fragment = HelpDialogFragment()
            val args = Bundle()
            args.putString(ARG_TITLE, title)
            args.putString(ARG_CONTENT, content)
            fragment.arguments = args
            return fragment
        }

        // Predefined help content for various screens
        
        fun getCommunityScreeningHelp(): HelpDialogFragment {
            return newInstance(
                "Community Screening Help",
                """
                **How to conduct a community screening:**
                
                1. **Event Details**: Fill in the event name, location, and date
                
                2. **Add Patients**: 
                   - Scan QR code to quickly add patient
                   - Or manually enter patient details
                
                3. **Record Vitals**: For each patient, record:
                   - Blood pressure
                   - Temperature
                   - Blood sugar (if applicable)
                   - Other vital signs
                
                4. **High Risk Assessment**: System automatically identifies high-risk patients based on vital signs
                
                5. **Save Event**: Click save to record the screening event and all patient data
                
                **Tips:**
                - Ensure all vital signs are measured accurately
                - Double-check patient identification
                - Review high-risk patients before saving
                """.trimIndent()
            )
        }

        fun getMedicineDeliveryHelp(): HelpDialogFragment {
            return newInstance(
                "Medicine Delivery Help",
                """
                **How to record medicine delivery:**
                
                1. **Search Patient**: Enter patient name or ID to find the recipient
                
                2. **Select Patient**: Choose the correct patient from search results
                
                3. **Medicine Details**: Enter:
                   - Medicine name
                   - Quantity delivered
                   - Dosage instructions
                   - Notes (if any)
                
                4. **Record Delivery**: Click save to record the delivery
                
                5. **View History**: Check delivery history at the bottom of the screen
                
                **Tips:**
                - Verify patient identity before delivery
                - Ensure medicine name and quantity are correct
                - Provide clear dosage instructions
                - Record any special instructions or warnings
                """.trimIndent()
            )
        }

        fun getVitalSignsHelp(): HelpDialogFragment {
            return newInstance(
                "Vital Signs Recording Help",
                """
                **How to record vital signs:**
                
                1. **Blood Pressure**: Enter systolic/diastolic (e.g., 120/80)
                
                2. **Heart Rate**: Beats per minute (normal: 60-100)
                
                3. **Temperature**: In Celsius (normal: 36.5-37.5°C)
                
                4. **Weight & Height**: For BMI calculation
                
                5. **Blood Sugar**: If applicable (fasting: 70-100 mg/dL)
                
                6. **Oxygen Saturation**: Percentage (normal: 95-100%)
                
                **Risk Assessment:**
                - System automatically calculates risk level
                - High-risk indicators are highlighted
                - Add notes for any concerns
                
                **Tips:**
                - Ensure patient is calm before measurement
                - Use calibrated equipment
                - Record measurements immediately
                - Note any abnormal readings
                """.trimIndent()
            )
        }

        fun getVisitSchedulerHelp(): HelpDialogFragment {
            return newInstance(
                "Visit Scheduler Help",
                """
                **How to schedule a visit:**
                
                1. **Select Date**: Choose the visit date from calendar
                
                2. **Select Time**: Pick the preferred time slot
                
                3. **Visit Type**: Choose:
                   - Follow-up
                   - Routine checkup
                   - Emergency
                   - Vaccination
                
                4. **Add Notes**: Include reason for visit or special instructions
                
                5. **Save Schedule**: Confirm to create the appointment
                
                **Tips:**
                - Schedule follow-ups for high-risk patients
                - Allow sufficient time between visits
                - Confirm patient availability
                - Add reminders for important visits
                """.trimIndent()
            )
        }

        fun getPatientRegistrationHelp(): HelpDialogFragment {
            return newInstance(
                "Patient Registration Help",
                """
                **How to register a new patient:**
                
                1. **Personal Information**:
                   - Full name
                   - Age and gender
                   - Contact number
                   - Address details
                
                2. **Health Information**:
                   - Blood group
                   - Known allergies
                   - Chronic conditions
                   - Current medications
                
                3. **Emergency Contact**:
                   - Contact name
                   - Relationship
                   - Phone number
                
                4. **ABHA Number**: If available (format: XX-XXXX-XXXX-XXXX)
                
                5. **Review & Save**: Verify all information before saving
                
                **Tips:**
                - Verify patient identity
                - Ensure contact information is accurate
                - Record all known medical conditions
                - Update ABHA number when available
                """.trimIndent()
            )
        }

        fun getSyncStatusHelp(): HelpDialogFragment {
            return newInstance(
                "Sync Status Help",
                """
                **Understanding Sync Status:**
                
                **What is Sync?**
                Sync ensures your local data is backed up to the cloud and synchronized across devices.
                
                **Sync States:**
                - ✓ **Synced**: All data is up to date
                - ↻ **Syncing**: Data transfer in progress
                - ⚠ **Pending**: Changes waiting to sync
                - ✗ **Failed**: Sync error occurred
                
                **Manual Sync:**
                - Tap the sync button to force synchronization
                - Useful when you have pending changes
                - Requires internet connection
                
                **Auto Sync:**
                - Happens automatically when online
                - Runs in the background
                - Preserves battery life
                
                **Troubleshooting:**
                - Check internet connection
                - Ensure sufficient storage
                - Retry if sync fails
                - Contact support if issues persist
                """.trimIndent()
            )
        }
    }
}
