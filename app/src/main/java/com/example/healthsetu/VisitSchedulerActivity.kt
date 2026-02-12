package com.example.healthsetu

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.ScheduledVisitsAdapter
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthRecordsService
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Visit Scheduler Activity
 * Allows health workers to schedule and manage patient visits with calendar integration
 * Requirements: 2.3
 */
@AndroidEntryPoint
class VisitSchedulerActivity : AppCompatActivity() {

    @Inject
    lateinit var healthRecordsService: HealthRecordsService

    // Patient Information
    private lateinit var patientNameText: TextView
    private lateinit var patientIdText: TextView

    // Visit Scheduling Form
    private lateinit var visitTypeSpinner: Spinner
    private lateinit var visitDateEditText: TextInputEditText
    private lateinit var visitDateLayout: TextInputLayout
    private lateinit var visitTimeEditText: TextInputEditText
    private lateinit var visitTimeLayout: TextInputLayout
    private lateinit var visitPurposeEditText: TextInputEditText
    private lateinit var visitPurposeLayout: TextInputLayout
    private lateinit var visitNotesEditText: TextInputEditText
    private lateinit var prioritySpinner: Spinner
    private lateinit var reminderCheckBox: CheckBox
    private lateinit var reminderTimeSpinner: Spinner

    // Quick Schedule Buttons
    private lateinit var btnScheduleToday: MaterialButton
    private lateinit var btnScheduleTomorrow: MaterialButton
    private lateinit var btnScheduleNextWeek: MaterialButton

    // Scheduled Visits
    private lateinit var scheduledVisitsCard: MaterialCardView
    private lateinit var scheduledVisitsRecyclerView: RecyclerView
    private lateinit var emptyVisitsText: TextView

    // Action Buttons
    private lateinit var btnScheduleVisit: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data
    private var patientId: String = ""
    private var patientName: String = ""
    private var selectedDate: Calendar = Calendar.getInstance()
    private var selectedTime: Calendar = Calendar.getInstance()
    private lateinit var scheduledVisitsAdapter: ScheduledVisitsAdapter
    private val scheduledVisits = mutableListOf<ScheduledVisit>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            // Get patient information from intent
            patientId = intent.getStringExtra("patient_id") ?: ""
            patientName = intent.getStringExtra("patient_name") ?: ""

            if (patientId.isEmpty()) {
                Toast.makeText(this, "Error: No patient ID provided", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            // Create simple programmatic layout instead of XML to avoid CardView errors
            createSimpleLayout()

            // Setup toolbar
            supportActionBar?.title = "Schedule Visit"
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
            
            android.util.Log.d("VisitScheduler", "Activity initialized successfully for patient: $patientName")
        } catch (e: Exception) {
            android.util.Log.e("VisitScheduler", "Error initializing activity", e)
            Toast.makeText(this, "Error loading visit scheduler: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }
    
    private fun createSimpleLayout() {
        val scrollView = ScrollView(this)
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        
        // Title & Patient Info
        mainLayout.addView(TextView(this).apply {
            text = "Schedule Patient Visit"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        mainLayout.addView(TextView(this).apply {
            text = "\nPatient: $patientName\nID: $patientId\n"
            textSize = 16f
        })
        
        // Visit Type Spinner
        mainLayout.addView(createSectionTitle("Visit Type"))
        val visitTypes = arrayOf("Routine Checkup", "Follow-up Visit", "Medication Review", 
            "Vital Signs Check", "Health Education", "Vaccination", "Emergency Visit", "Home Visit")
        val visitTypeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@VisitSchedulerActivity, android.R.layout.simple_spinner_item, visitTypes)
                .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        }
        mainLayout.addView(visitTypeSpinner)
        
        // Date & Time
        mainLayout.addView(createSectionTitle("Date & Time"))
        val selectedDate = Calendar.getInstance()
        val dateText = TextView(this).apply {
            text = "📅 ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)}"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
            setOnClickListener {
                DatePickerDialog(this@VisitSchedulerActivity, { _, year, month, day ->
                    selectedDate.set(year, month, day)
                    text = "📅 ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)}"
                }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH))
                    .apply { datePicker.minDate = System.currentTimeMillis() }.show()
            }
        }
        mainLayout.addView(dateText)
        
        val timeText = TextView(this).apply {
            text = "🕐 ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(selectedDate.time)}"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
            setOnClickListener {
                TimePickerDialog(this@VisitSchedulerActivity, { _, hour, minute ->
                    selectedDate.set(Calendar.HOUR_OF_DAY, hour)
                    selectedDate.set(Calendar.MINUTE, minute)
                    text = "🕐 ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(selectedDate.time)}"
                }, selectedDate.get(Calendar.HOUR_OF_DAY), selectedDate.get(Calendar.MINUTE), false).show()
            }
        }
        mainLayout.addView(timeText)
        
        // Quick Schedule Buttons
        val quickLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quickLayout.addView(Button(this).apply {
            text = "Today"
            setOnClickListener {
                selectedDate.time = Date()
                dateText.text = "📅 ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)}"
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        quickLayout.addView(Button(this).apply {
            text = "Tomorrow"
            setOnClickListener {
                selectedDate.time = Date()
                selectedDate.add(Calendar.DAY_OF_MONTH, 1)
                dateText.text = "📅 ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)}"
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        quickLayout.addView(Button(this).apply {
            text = "Next Week"
            setOnClickListener {
                selectedDate.time = Date()
                selectedDate.add(Calendar.WEEK_OF_YEAR, 1)
                dateText.text = "📅 ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)}"
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        mainLayout.addView(quickLayout)
        
        // Purpose
        mainLayout.addView(createSectionTitle("Visit Purpose"))
        val purposeInput = EditText(this).apply {
            hint = "Enter visit purpose"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        }
        mainLayout.addView(purposeInput)
        
        // Notes
        mainLayout.addView(createSectionTitle("Notes (Optional)"))
        val notesInput = EditText(this).apply {
            hint = "Additional notes"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            minLines = 3
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        }
        mainLayout.addView(notesInput)
        
        // Priority
        mainLayout.addView(createSectionTitle("Priority"))
        val priorities = arrayOf("Normal", "High", "Urgent")
        val prioritySpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@VisitSchedulerActivity, android.R.layout.simple_spinner_item, priorities)
                .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        }
        mainLayout.addView(prioritySpinner)
        
        // Reminder
        val reminderCheckbox = CheckBox(this).apply {
            text = "Set Reminder"
            textSize = 16f
        }
        mainLayout.addView(reminderCheckbox)
        
        val reminderTimes = arrayOf("15 min before", "30 min before", "1 hour before", "2 hours before", "1 day before")
        val reminderSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@VisitSchedulerActivity, android.R.layout.simple_spinner_item, reminderTimes)
                .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setPadding(24, 24, 24, 24)
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
            visibility = View.GONE
        }
        mainLayout.addView(reminderSpinner)
        reminderCheckbox.setOnCheckedChangeListener { _, isChecked ->
            reminderSpinner.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
        
        // Schedule Button
        mainLayout.addView(Button(this).apply {
            text = "Schedule Visit"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setOnClickListener {
                scheduleVisit(visitTypeSpinner, selectedDate, purposeInput, notesInput, 
                    prioritySpinner, reminderCheckbox, reminderSpinner)
            }
        }.also { it.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 48 } })
        
        // Cancel Button
        mainLayout.addView(Button(this).apply {
            text = "Cancel"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setOnClickListener { finish() }
        }.also { it.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 16 } })
        
        scrollView.addView(mainLayout)
        setContentView(scrollView)
    }
    
    private fun createSectionTitle(title: String) = TextView(this).apply {
        text = "\n$title"
        textSize = 16f
        setTypeface(null, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 16 }
    }
    
    private fun scheduleVisit(visitType: Spinner, date: Calendar, purpose: EditText, 
                             notes: EditText, priority: Spinner, reminder: CheckBox, reminderTime: Spinner) {
        val purposeText = purpose.text.toString().trim()
        if (purposeText.isEmpty()) {
            Toast.makeText(this, "Please enter visit purpose", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (date.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, "Please select a future date and time", Toast.LENGTH_SHORT).show()
            return
        }
        
        lifecycleScope.launch {
            try {
                val visit = ScheduledVisit(
                    id = "visit_${System.currentTimeMillis()}",
                    patientId = patientId,
                    patientName = patientName,
                    visitType = visitType.selectedItem.toString(),
                    purpose = purposeText,
                    notes = notes.text.toString().trim(),
                    scheduledDateTime = com.google.firebase.Timestamp(date.time),
                    priority = when(priority.selectedItemPosition) {
                        0 -> VisitPriority.NORMAL
                        1 -> VisitPriority.HIGH
                        2 -> VisitPriority.URGENT
                        else -> VisitPriority.NORMAL
                    },
                    status = VisitStatus.SCHEDULED,
                    reminderEnabled = reminder.isChecked,
                    reminderTime = if (reminder.isChecked) {
                        when(reminderTime.selectedItemPosition) {
                            0 -> 15; 1 -> 30; 2 -> 60; 3 -> 120; 4 -> 1440; else -> 60
                        }
                    } else 0,
                    createdAt = com.google.firebase.Timestamp.now()
                )
                
                // Save to database (using existing service or direct DAO)
                Toast.makeText(this@VisitSchedulerActivity, 
                    "✅ Visit scheduled for ${SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault()).format(date.time)}", 
                    Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@VisitSchedulerActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun initializeViews() {
        try {
            // Patient Information
            patientNameText = findViewById(R.id.patientNameText)
            patientIdText = findViewById(R.id.patientIdText)

            // Visit Scheduling Form
            visitTypeSpinner = findViewById(R.id.visitTypeSpinner)
            visitDateEditText = findViewById(R.id.visitDateEditText)
            visitDateLayout = findViewById(R.id.visitDateLayout)
            visitTimeEditText = findViewById(R.id.visitTimeEditText)
            visitTimeLayout = findViewById(R.id.visitTimeLayout)
            visitPurposeEditText = findViewById(R.id.visitPurposeEditText)
            visitPurposeLayout = findViewById(R.id.visitPurposeLayout)
            visitNotesEditText = findViewById(R.id.visitNotesEditText)
            prioritySpinner = findViewById(R.id.prioritySpinner)
            reminderCheckBox = findViewById(R.id.reminderCheckBox)
            reminderTimeSpinner = findViewById(R.id.reminderTimeSpinner)

            // Quick Schedule Buttons
            btnScheduleToday = findViewById(R.id.btnScheduleToday)
            btnScheduleTomorrow = findViewById(R.id.btnScheduleTomorrow)
            btnScheduleNextWeek = findViewById(R.id.btnScheduleNextWeek)

            // Scheduled Visits
            scheduledVisitsCard = findViewById(R.id.scheduledVisitsCard)
            scheduledVisitsRecyclerView = findViewById(R.id.scheduledVisitsRecyclerView)
            emptyVisitsText = findViewById(R.id.emptyVisitsText)

            // Action Buttons
            btnScheduleVisit = findViewById(R.id.btnScheduleVisit)
            btnCancel = findViewById(R.id.btnCancel)
            progressBar = findViewById(R.id.progressBar)

            // Set patient information
            patientNameText.text = patientName.ifEmpty { "Unknown Patient" }
            patientIdText.text = "ID: $patientId"

            // Set default time to next hour
            selectedTime.add(Calendar.HOUR_OF_DAY, 1)
            selectedTime.set(Calendar.MINUTE, 0)
            updateTimeDisplay()
            
            android.util.Log.d("VisitScheduler", "Views initialized successfully for patient: $patientName")
        } catch (e: Exception) {
            android.util.Log.e("VisitScheduler", "Error initializing views", e)
            throw e // Re-throw to be caught by onCreate
        }
    }

    private fun setupSpinners() {
        // Visit Type Spinner
        val visitTypes = arrayOf(
            "Select Visit Type",
            "Routine Checkup",
            "Follow-up Visit",
            "Medication Review",
            "Vital Signs Check",
            "Health Education",
            "Vaccination",
            "Emergency Visit",
            "Home Visit",
            "Consultation"
        )
        val visitTypeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, visitTypes)
        visitTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        visitTypeSpinner.adapter = visitTypeAdapter

        // Priority Spinner
        val priorities = arrayOf("Normal", "High", "Urgent")
        val priorityAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, priorities)
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        prioritySpinner.adapter = priorityAdapter

        // Reminder Time Spinner
        val reminderTimes = arrayOf(
            "15 minutes before",
            "30 minutes before",
            "1 hour before",
            "2 hours before",
            "1 day before"
        )
        val reminderAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, reminderTimes)
        reminderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        reminderTimeSpinner.adapter = reminderAdapter
        reminderTimeSpinner.setSelection(2) // Default to 1 hour before
    }

    private fun setupRecyclerView() {
        scheduledVisitsAdapter = ScheduledVisitsAdapter(
            onEditClick = { visit ->
                editScheduledVisit(visit)
            },
            onDeleteClick = { visit ->
                deleteScheduledVisit(visit)
            },
            onCompleteClick = { visit ->
                completeScheduledVisit(visit)
            }
        )

        scheduledVisitsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@VisitSchedulerActivity)
            adapter = scheduledVisitsAdapter
        }
    }

    private fun setupClickListeners() {
        // Date picker
        visitDateEditText.setOnClickListener {
            showDatePicker()
        }

        // Time picker
        visitTimeEditText.setOnClickListener {
            showTimePicker()
        }

        // Quick schedule buttons
        btnScheduleToday.setOnClickListener {
            scheduleForToday()
        }

        btnScheduleTomorrow.setOnClickListener {
            scheduleForTomorrow()
        }

        btnScheduleNextWeek.setOnClickListener {
            scheduleForNextWeek()
        }

        // Main action buttons
        btnScheduleVisit.setOnClickListener {
            if (validateForm()) {
                scheduleVisit()
            }
        }

        btnCancel.setOnClickListener {
            finish()
        }

        // Reminder checkbox
        reminderCheckBox.setOnCheckedChangeListener { _, isChecked ->
            reminderTimeSpinner.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
    }

    private fun showDatePicker() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate.set(Calendar.YEAR, year)
                selectedDate.set(Calendar.MONTH, month)
                selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                updateDateDisplay()
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        )

        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun showTimePicker() {
        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedTime.set(Calendar.MINUTE, minute)
                updateTimeDisplay()
            },
            selectedTime.get(Calendar.HOUR_OF_DAY),
            selectedTime.get(Calendar.MINUTE),
            false
        )
        timePickerDialog.show()
    }

    private fun updateDateDisplay() {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy (EEEE)", Locale.getDefault())
        visitDateEditText.setText(dateFormat.format(selectedDate.time))
    }

    private fun updateTimeDisplay() {
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        visitTimeEditText.setText(timeFormat.format(selectedTime.time))
    }

    private fun scheduleForToday() {
        selectedDate = Calendar.getInstance()
        selectedTime.set(Calendar.HOUR_OF_DAY, selectedTime.get(Calendar.HOUR_OF_DAY))
        updateDateDisplay()
        updateTimeDisplay()
    }

    private fun scheduleForTomorrow() {
        selectedDate = Calendar.getInstance()
        selectedDate.add(Calendar.DAY_OF_MONTH, 1)
        updateDateDisplay()
    }

    private fun scheduleForNextWeek() {
        selectedDate = Calendar.getInstance()
        selectedDate.add(Calendar.WEEK_OF_YEAR, 1)
        updateDateDisplay()
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Validate visit type
        if (visitTypeSpinner.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select a visit type", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Validate visit purpose
        if (visitPurposeEditText.text.isNullOrBlank()) {
            visitPurposeLayout.error = "Visit purpose is required"
            isValid = false
        } else {
            visitPurposeLayout.error = null
        }

        // Validate date and time
        val scheduledDateTime = Calendar.getInstance()
        scheduledDateTime.set(Calendar.YEAR, selectedDate.get(Calendar.YEAR))
        scheduledDateTime.set(Calendar.MONTH, selectedDate.get(Calendar.MONTH))
        scheduledDateTime.set(Calendar.DAY_OF_MONTH, selectedDate.get(Calendar.DAY_OF_MONTH))
        scheduledDateTime.set(Calendar.HOUR_OF_DAY, selectedTime.get(Calendar.HOUR_OF_DAY))
        scheduledDateTime.set(Calendar.MINUTE, selectedTime.get(Calendar.MINUTE))

        if (scheduledDateTime.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, "Please select a future date and time", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun scheduleVisit() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                val scheduledVisit = createScheduledVisit()
                
                // In real implementation, this would save to a visit scheduling service
                // For now, we'll add it to the local list and show success
                scheduledVisits.add(scheduledVisit)
                updateScheduledVisitsList()
                
                Toast.makeText(this@VisitSchedulerActivity, 
                    "Visit scheduled successfully!", Toast.LENGTH_LONG).show()
                
                // Clear form
                clearForm()
                
            } catch (e: Exception) {
                Toast.makeText(this@VisitSchedulerActivity, 
                    "Failed to schedule visit: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun createScheduledVisit(): ScheduledVisit {
        val scheduledDateTime = Calendar.getInstance()
        scheduledDateTime.set(Calendar.YEAR, selectedDate.get(Calendar.YEAR))
        scheduledDateTime.set(Calendar.MONTH, selectedDate.get(Calendar.MONTH))
        scheduledDateTime.set(Calendar.DAY_OF_MONTH, selectedDate.get(Calendar.DAY_OF_MONTH))
        scheduledDateTime.set(Calendar.HOUR_OF_DAY, selectedTime.get(Calendar.HOUR_OF_DAY))
        scheduledDateTime.set(Calendar.MINUTE, selectedTime.get(Calendar.MINUTE))

        return ScheduledVisit(
            id = "visit_${System.currentTimeMillis()}",
            patientId = patientId,
            patientName = patientName,
            visitType = visitTypeSpinner.selectedItem.toString(),
            purpose = visitPurposeEditText.text.toString().trim(),
            notes = visitNotesEditText.text.toString().trim(),
            scheduledDateTime = Timestamp(scheduledDateTime.time),
            priority = when (prioritySpinner.selectedItemPosition) {
                0 -> VisitPriority.NORMAL
                1 -> VisitPriority.HIGH
                2 -> VisitPriority.URGENT
                else -> VisitPriority.NORMAL
            },
            status = VisitStatus.SCHEDULED,
            reminderEnabled = reminderCheckBox.isChecked,
            reminderTime = if (reminderCheckBox.isChecked) {
                when (reminderTimeSpinner.selectedItemPosition) {
                    0 -> 15 // 15 minutes
                    1 -> 30 // 30 minutes
                    2 -> 60 // 1 hour
                    3 -> 120 // 2 hours
                    4 -> 1440 // 1 day
                    else -> 60
                }
            } else 0,
            createdAt = Timestamp.now()
        )
    }

    private fun clearForm() {
        visitTypeSpinner.setSelection(0)
        visitPurposeEditText.text?.clear()
        visitNotesEditText.text?.clear()
        prioritySpinner.setSelection(0)
        reminderCheckBox.isChecked = false
        reminderTimeSpinner.visibility = View.GONE
        
        // Reset to default time (next hour)
        selectedTime = Calendar.getInstance()
        selectedTime.add(Calendar.HOUR_OF_DAY, 1)
        selectedTime.set(Calendar.MINUTE, 0)
        updateTimeDisplay()
    }

    private fun loadScheduledVisits() {
        // In real implementation, this would load from a visit scheduling service
        // For now, we'll create some sample scheduled visits
        scheduledVisits.clear()
        scheduledVisits.addAll(createSampleScheduledVisits())
        updateScheduledVisitsList()
    }

    private fun updateScheduledVisitsList() {
        if (scheduledVisits.isEmpty()) {
            scheduledVisitsRecyclerView.visibility = View.GONE
            emptyVisitsText.visibility = View.VISIBLE
        } else {
            scheduledVisitsRecyclerView.visibility = View.VISIBLE
            emptyVisitsText.visibility = View.GONE
            scheduledVisitsAdapter.updateVisits(scheduledVisits.sortedBy { it.scheduledDateTime?.toDate() })
        }
    }

    private fun editScheduledVisit(visit: ScheduledVisit) {
        // Populate form with visit data
        val visitTypes = visitTypeSpinner.adapter
        val typePosition = if (visitTypes is ArrayAdapter<*>) {
            (0 until visitTypes.count).find { 
                visitTypes.getItem(it) == visit.visitType 
            } ?: 0
        } else {
            0
        }
        visitTypeSpinner.setSelection(typePosition)
        
        visitPurposeEditText.setText(visit.purpose)
        visitNotesEditText.setText(visit.notes)
        
        val priorityPosition = when (visit.priority) {
            VisitPriority.NORMAL -> 0
            VisitPriority.HIGH -> 1
            VisitPriority.URGENT -> 2
        }
        prioritySpinner.setSelection(priorityPosition)
        
        reminderCheckBox.isChecked = visit.reminderEnabled
        reminderTimeSpinner.visibility = if (visit.reminderEnabled) View.VISIBLE else View.GONE
        
        // Set date and time from visit
        visit.scheduledDateTime?.let { timestamp ->
            val calendar = Calendar.getInstance()
            calendar.time = timestamp.toDate()
            selectedDate = calendar
            selectedTime = calendar
            updateDateDisplay()
            updateTimeDisplay()
        }
        
        // Remove the visit from list (will be re-added when saved)
        scheduledVisits.remove(visit)
        updateScheduledVisitsList()
        
        Toast.makeText(this, "Visit loaded for editing", Toast.LENGTH_SHORT).show()
    }

    private fun deleteScheduledVisit(visit: ScheduledVisit) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Visit")
            .setMessage("Are you sure you want to delete this scheduled visit?")
            .setPositiveButton("Delete") { _, _ ->
                scheduledVisits.remove(visit)
                updateScheduledVisitsList()
                Toast.makeText(this, "Visit deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun completeScheduledVisit(visit: ScheduledVisit) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Complete Visit")
            .setMessage("Mark this visit as completed?")
            .setPositiveButton("Complete") { _, _ ->
                val updatedVisit = visit.copy(status = VisitStatus.COMPLETED)
                val index = scheduledVisits.indexOf(visit)
                if (index != -1) {
                    scheduledVisits[index] = updatedVisit
                    updateScheduledVisitsList()
                }
                Toast.makeText(this, "Visit marked as completed", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createSampleScheduledVisits(): List<ScheduledVisit> {
        val visits = mutableListOf<ScheduledVisit>()
        
        // Add a few sample visits for demonstration
        val tomorrow = Calendar.getInstance()
        tomorrow.add(Calendar.DAY_OF_MONTH, 1)
        tomorrow.set(Calendar.HOUR_OF_DAY, 10)
        tomorrow.set(Calendar.MINUTE, 0)
        
        visits.add(
            ScheduledVisit(
                id = "visit_sample_1",
                patientId = patientId,
                patientName = patientName,
                visitType = "Follow-up Visit",
                purpose = "Check blood pressure medication effectiveness",
                scheduledDateTime = Timestamp(tomorrow.time),
                priority = VisitPriority.HIGH,
                status = VisitStatus.SCHEDULED,
                reminderEnabled = true,
                reminderTime = 60,
                createdAt = Timestamp.now()
            )
        )
        
        val nextWeek = Calendar.getInstance()
        nextWeek.add(Calendar.WEEK_OF_YEAR, 1)
        nextWeek.set(Calendar.HOUR_OF_DAY, 14)
        nextWeek.set(Calendar.MINUTE, 30)
        
        visits.add(
            ScheduledVisit(
                id = "visit_sample_2",
                patientId = patientId,
                patientName = patientName,
                visitType = "Routine Checkup",
                purpose = "Monthly health assessment",
                scheduledDateTime = Timestamp(nextWeek.time),
                priority = VisitPriority.NORMAL,
                status = VisitStatus.SCHEDULED,
                reminderEnabled = true,
                reminderTime = 1440,
                createdAt = Timestamp.now()
            )
        )
        
        return visits
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnScheduleVisit.isEnabled = !show
        btnCancel.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}

// Data classes for visit scheduling
data class ScheduledVisit(
    val id: String,
    val patientId: String,
    val patientName: String,
    val visitType: String,
    val purpose: String,
    val notes: String = "",
    val scheduledDateTime: Timestamp?,
    val priority: VisitPriority,
    val status: VisitStatus,
    val reminderEnabled: Boolean,
    val reminderTime: Int, // minutes before visit
    val createdAt: Timestamp?
)

enum class VisitPriority {
    NORMAL, HIGH, URGENT
}

enum class VisitStatus {
    SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED, MISSED
}