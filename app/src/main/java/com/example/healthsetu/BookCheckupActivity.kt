package com.example.healthsetu

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.example.healthsetu.models.Visit
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BookCheckupActivity : AppCompatActivity() {

    private lateinit var symptomChipGroup: ChipGroup
    private lateinit var etNotes: TextInputEditText
    private lateinit var btnSelectDate: Button
    private lateinit var btnSelectTime: Button
    private lateinit var tvSelectedDateTime: TextView
    private lateinit var btnSubmitBooking: Button
    private lateinit var backButton: android.widget.ImageView

    private var selectedCalendar = Calendar.getInstance()
    private var dateSelected = false
    private var timeSelected = false
    private var currentUser: User? = null
    
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("BookCheckupActivity", "onCreate started")
        
        try {
            setContentView(R.layout.activity_book_checkup)
            android.util.Log.d("BookCheckupActivity", "Layout set successfully")

            initializeViews()
            android.util.Log.d("BookCheckupActivity", "Views initialized")
            
            loadUserData()
            android.util.Log.d("BookCheckupActivity", "Loading user data")
            
            setupClickListeners()
            android.util.Log.d("BookCheckupActivity", "Click listeners setup complete")
            
        } catch (e: Exception) {
            android.util.Log.e("BookCheckupActivity", "Error in onCreate", e)
            Toast.makeText(this, "Error initializing book checkup: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initializeViews() {
        backButton = findViewById(R.id.backButton)
        symptomChipGroup = findViewById(R.id.symptomChipGroup)
        etNotes = findViewById(R.id.etNotes)
        btnSelectDate = findViewById(R.id.btnSelectDate)
        btnSelectTime = findViewById(R.id.btnSelectTime)
        tvSelectedDateTime = findViewById(R.id.tvSelectedDateTime)
        btnSubmitBooking = findViewById(R.id.btnSubmitBooking)
    }

    private fun loadUserData() {
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                }
            }
    }

    private fun setupClickListeners() {
        backButton.setOnClickListener {
            finish()
        }
        
        btnSelectDate.setOnClickListener {
            showDatePicker()
        }

        btnSelectTime.setOnClickListener {
            showTimePicker()
        }

        btnSubmitBooking.setOnClickListener {
            submitBooking()
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedCalendar.set(Calendar.YEAR, year)
                selectedCalendar.set(Calendar.MONTH, month)
                selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                dateSelected = true
                updateDateTimeDisplay()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
        datePickerDialog.show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedCalendar.set(Calendar.MINUTE, minute)
                timeSelected = true
                updateDateTimeDisplay()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        )
        timePickerDialog.show()
    }

    private fun updateDateTimeDisplay() {
        if (dateSelected && timeSelected) {
            val format = SimpleDateFormat("EEE, dd MMM yyyy, hh:mm a", Locale.getDefault())
            tvSelectedDateTime.text = "Selected: ${format.format(selectedCalendar.time)}"
        } else if (dateSelected) {
            val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            tvSelectedDateTime.text = "Date: ${format.format(selectedCalendar.time)} (Time pending)"
        }
    }

    private fun submitBooking() {
        if (!dateSelected || !timeSelected) {
            Toast.makeText(this, "Please select both date and time", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedSymptoms = mutableListOf<String>()
        for (i in 0 until symptomChipGroup.childCount) {
            val chip = symptomChipGroup.getChildAt(i) as Chip
            if (chip.isChecked) {
                selectedSymptoms.add(chip.text.toString())
            }
        }

        if (selectedSymptoms.isEmpty()) {
            Toast.makeText(this, "Please select at least one symptom", Toast.LENGTH_SHORT).show()
            return
        }

        val user = currentUser
        if (user == null) {
            Toast.makeText(this, "Unable to load user data. Please try again.", Toast.LENGTH_SHORT).show()
            return
        }

        val visit = Visit(
            patientId = user.id,
            patientName = user.name,
            village = user.village ?: "Unknown",
            visitDate = Timestamp(selectedCalendar.time),
            symptoms = selectedSymptoms,
            notes = etNotes.text.toString(),
            status = "scheduled"
        )

        btnSubmitBooking.isEnabled = false
        btnSubmitBooking.text = "Booking..."

        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.VISITS)
            .add(visit)
            .addOnSuccessListener {
                Toast.makeText(this, "Checkup booked successfully!", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                btnSubmitBooking.isEnabled = true
                btnSubmitBooking.text = "Confirm Booking"
                Toast.makeText(this, "Failed to book: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
