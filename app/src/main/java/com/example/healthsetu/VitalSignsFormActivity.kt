package com.example.healthsetu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.*
import com.example.healthsetu.services.HealthRecordsService
import com.example.healthsetu.services.Result
import com.example.healthsetu.services.AbnormalitySeverity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Vital Signs Form Activity
 * Allows health workers to record and validate patient vital signs with real-time feedback
 * Requirements: 2.4
 */
@AndroidEntryPoint
class VitalSignsFormActivity : AppCompatActivity() {

    @Inject
    lateinit var healthRecordsService: HealthRecordsService

    // Patient Information
    private lateinit var patientNameText: TextView
    private lateinit var patientIdText: TextView

    // Vital Signs Input Fields
    private lateinit var systolicEditText: TextInputEditText
    private lateinit var systolicLayout: TextInputLayout
    private lateinit var diastolicEditText: TextInputEditText
    private lateinit var diastolicLayout: TextInputLayout
    private lateinit var heartRateEditText: TextInputEditText
    private lateinit var heartRateLayout: TextInputLayout
    private lateinit var temperatureEditText: TextInputEditText
    private lateinit var temperatureLayout: TextInputLayout
    private lateinit var weightEditText: TextInputEditText
    private lateinit var weightLayout: TextInputLayout
    private lateinit var heightEditText: TextInputEditText
    private lateinit var heightLayout: TextInputLayout
    private lateinit var bloodSugarEditText: TextInputEditText
    private lateinit var bloodSugarLayout: TextInputLayout
    private lateinit var oxygenSatEditText: TextInputEditText
    private lateinit var oxygenSatLayout: TextInputLayout
    private lateinit var respiratoryRateEditText: TextInputEditText
    private lateinit var respiratoryRateLayout: TextInputLayout

    // Validation Indicators
    private lateinit var bpValidationCard: MaterialCardView
    private lateinit var bpValidationText: TextView
    private lateinit var bpValidationIcon: ImageView
    private lateinit var heartRateValidationCard: MaterialCardView
    private lateinit var heartRateValidationText: TextView
    private lateinit var heartRateValidationIcon: ImageView
    private lateinit var temperatureValidationCard: MaterialCardView
    private lateinit var temperatureValidationText: TextView
    private lateinit var temperatureValidationIcon: ImageView
    private lateinit var bloodSugarValidationCard: MaterialCardView
    private lateinit var bloodSugarValidationText: TextView
    private lateinit var bloodSugarValidationIcon: ImageView

    // Overall Assessment
    private lateinit var overallAssessmentCard: MaterialCardView
    private lateinit var riskLevelText: TextView
    private lateinit var riskLevelIcon: ImageView
    private lateinit var recommendationsText: TextView

    // Action Buttons
    private lateinit var btnSaveVitals: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var progressBar: ProgressBar

    // Data
    private var patientId: String = ""
    private var patientName: String = ""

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
            supportActionBar?.title = "Record Vital Signs"
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
            
            android.util.Log.d("VitalSignsForm", "Activity initialized successfully for patient: $patientName")
        } catch (e: Exception) {
            android.util.Log.e("VitalSignsForm", "Error initializing activity", e)
            Toast.makeText(this, "Error loading vital signs form: ${e.message}", Toast.LENGTH_LONG).show()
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
            text = "Record Vital Signs"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        mainLayout.addView(TextView(this).apply {
            text = "\nPatient: $patientName\nID: $patientId\n"
            textSize = 16f
        })
        
        // Blood Pressure
        mainLayout.addView(createSectionTitle("Blood Pressure (mmHg)"))
        val bpLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val systolicInput = createNumberInput("Systolic", "120")
        val diastolicInput = createNumberInput("Diastolic", "80")
        bpLayout.addView(systolicInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bpLayout.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(16, 1) })
        bpLayout.addView(diastolicInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        mainLayout.addView(bpLayout)
        
        // Heart Rate
        mainLayout.addView(createSectionTitle("Heart Rate (BPM)"))
        val heartRateInput = createNumberInput("Heart Rate", "72")
        mainLayout.addView(heartRateInput)
        
        // Temperature
        mainLayout.addView(createSectionTitle("Temperature (°F)"))
        val temperatureInput = createNumberInput("Temperature", "98.6")
        mainLayout.addView(temperatureInput)
        
        // Weight & Height
        mainLayout.addView(createSectionTitle("Weight & Height"))
        val whLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val weightInput = createNumberInput("Weight (kg)", "70")
        val heightInput = createNumberInput("Height (cm)", "170")
        whLayout.addView(weightInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        whLayout.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(16, 1) })
        whLayout.addView(heightInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        mainLayout.addView(whLayout)
        
        // Blood Sugar
        mainLayout.addView(createSectionTitle("Blood Sugar (mg/dL)"))
        val bloodSugarInput = createNumberInput("Blood Sugar", "100")
        mainLayout.addView(bloodSugarInput)
        
        // Oxygen Saturation
        mainLayout.addView(createSectionTitle("Oxygen Saturation (%)"))
        val oxygenInput = createNumberInput("Oxygen", "98")
        mainLayout.addView(oxygenInput)
        
        // Respiratory Rate
        mainLayout.addView(createSectionTitle("Respiratory Rate (breaths/min)"))
        val respiratoryInput = createNumberInput("Respiratory Rate", "16")
        mainLayout.addView(respiratoryInput)
        
        // Risk Assessment
        val riskText = TextView(this).apply {
            text = "\n📊 Risk will be assessed after entering vitals"
            textSize = 14f
            setTextColor(android.graphics.Color.GRAY)
        }
        mainLayout.addView(riskText)
        
        // Save Button
        mainLayout.addView(Button(this).apply {
            text = "Save Vitals"
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setOnClickListener {
                saveVitals(systolicInput, diastolicInput, heartRateInput, temperatureInput,
                    weightInput, heightInput, bloodSugarInput, oxygenInput, respiratoryInput, riskText)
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
    
    private fun createNumberInput(hint: String, defaultValue: String) = EditText(this).apply {
        this.hint = hint
        setText(defaultValue)
        inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        textSize = 16f
        setPadding(24, 24, 24, 24)
        setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 8 }
    }
    
    private fun saveVitals(systolic: EditText, diastolic: EditText, heartRate: EditText, 
                          temperature: EditText, weight: EditText, height: EditText,
                          bloodSugar: EditText, oxygen: EditText, respiratory: EditText, riskText: TextView) {
        try {
            val sys = systolic.text.toString().toIntOrNull() ?: 0
            val dia = diastolic.text.toString().toIntOrNull() ?: 0
            val hr = heartRate.text.toString().toIntOrNull() ?: 0
            val temp = temperature.text.toString().toDoubleOrNull() ?: 0.0
            val wt = weight.text.toString().toDoubleOrNull() ?: 0.0
            val ht = height.text.toString().toDoubleOrNull() ?: 0.0
            val bs = bloodSugar.text.toString().toIntOrNull() ?: 0
            val ox = oxygen.text.toString().toIntOrNull() ?: 0
            val rr = respiratory.text.toString().toIntOrNull() ?: 0
            
            if (sys < 50 || sys > 250 || dia < 30 || dia > 150) {
                Toast.makeText(this, "Invalid blood pressure values", Toast.LENGTH_SHORT).show()
                return
            }
            if (hr < 30 || hr > 200) {
                Toast.makeText(this, "Invalid heart rate (30-200 BPM)", Toast.LENGTH_SHORT).show()
                return
            }
            
            val risk = assessVitalsRisk(sys, dia, hr, temp, bs, ox, rr)
            riskText.text = "\n📊 Risk Assessment: $risk"
            riskText.setTextColor(when(risk) {
                "CRITICAL" -> android.graphics.Color.RED
                "HIGH" -> android.graphics.Color.parseColor("#FF6B00")
                "MEDIUM" -> android.graphics.Color.parseColor("#FFA500")
                else -> android.graphics.Color.GREEN
            })
            
            lifecycleScope.launch {
                try {
                    val vitalSigns = VitalSigns(
                        bloodPressure = BloodPressure(systolic = sys, diastolic = dia),
                        heartRate = hr, temperature = temp, weight = wt, height = ht,
                        bloodSugar = bs.toDouble(), oxygenSaturation = ox, respiratoryRate = rr,
                        recordedAt = com.google.firebase.Timestamp.now()
                    )
                    val result = healthRecordsService.updateVitalSigns(patientId, vitalSigns)
                    if (result is Result.Success) {
                        Toast.makeText(this@VitalSignsFormActivity, 
                            "✅ Vitals saved successfully! Risk: $risk", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this@VitalSignsFormActivity, 
                            "Failed: ${(result as Result.Error).message}", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@VitalSignsFormActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun assessVitalsRisk(sys: Int, dia: Int, hr: Int, temp: Double, bs: Int, ox: Int, rr: Int): String {
        if (sys > 180 || dia > 120 || hr > 120 || hr < 40 || temp > 103 || ox < 90 || bs > 300) return "CRITICAL"
        if (sys > 140 || dia > 90 || hr > 100 || temp > 100.4 || ox < 94 || bs > 200 || rr > 24) return "HIGH"
        if (sys > 130 || dia > 85 || hr > 90 || temp > 99.5 || ox < 96 || bs > 140 || rr > 20) return "MEDIUM"
        return "LOW"
    }

    private fun initializeViews() {
        try {
            // Patient Information
            patientNameText = findViewById(R.id.patientNameText)
            patientIdText = findViewById(R.id.patientIdText)

            // Vital Signs Fields
            systolicEditText = findViewById(R.id.systolicEditText)
            systolicLayout = findViewById(R.id.systolicLayout)
            diastolicEditText = findViewById(R.id.diastolicEditText)
            diastolicLayout = findViewById(R.id.diastolicLayout)
            heartRateEditText = findViewById(R.id.heartRateEditText)
            heartRateLayout = findViewById(R.id.heartRateLayout)
            temperatureEditText = findViewById(R.id.temperatureEditText)
            temperatureLayout = findViewById(R.id.temperatureLayout)
            weightEditText = findViewById(R.id.weightEditText)
            weightLayout = findViewById(R.id.weightLayout)
            heightEditText = findViewById(R.id.heightEditText)
            heightLayout = findViewById(R.id.heightLayout)
            bloodSugarEditText = findViewById(R.id.bloodSugarEditText)
            bloodSugarLayout = findViewById(R.id.bloodSugarLayout)
            oxygenSatEditText = findViewById(R.id.oxygenSatEditText)
            oxygenSatLayout = findViewById(R.id.oxygenSatLayout)
            respiratoryRateEditText = findViewById(R.id.respiratoryRateEditText)
            respiratoryRateLayout = findViewById(R.id.respiratoryRateLayout)

            // Validation Cards
            bpValidationCard = findViewById(R.id.bpValidationCard)
            bpValidationText = findViewById(R.id.bpValidationText)
            bpValidationIcon = findViewById(R.id.bpValidationIcon)
            heartRateValidationCard = findViewById(R.id.heartRateValidationCard)
            heartRateValidationText = findViewById(R.id.heartRateValidationText)
            heartRateValidationIcon = findViewById(R.id.heartRateValidationIcon)
            temperatureValidationCard = findViewById(R.id.temperatureValidationCard)
            temperatureValidationText = findViewById(R.id.temperatureValidationText)
            temperatureValidationIcon = findViewById(R.id.temperatureValidationIcon)
            bloodSugarValidationCard = findViewById(R.id.bloodSugarValidationCard)
            bloodSugarValidationText = findViewById(R.id.bloodSugarValidationText)
            bloodSugarValidationIcon = findViewById(R.id.bloodSugarValidationIcon)

            // Overall Assessment
            overallAssessmentCard = findViewById(R.id.overallAssessmentCard)
            riskLevelText = findViewById(R.id.riskLevelText)
            riskLevelIcon = findViewById(R.id.riskLevelIcon)
            recommendationsText = findViewById(R.id.recommendationsText)

            // Action Buttons
            btnSaveVitals = findViewById(R.id.btnSaveVitals)
            btnCancel = findViewById(R.id.btnCancel)
            progressBar = findViewById(R.id.progressBar)

            // Set patient information
            patientNameText.text = patientName.ifEmpty { "Unknown Patient" }
            patientIdText.text = "ID: $patientId"

            // Initially hide validation cards
            hideAllValidationCards()
            
            android.util.Log.d("VitalSignsForm", "Views initialized successfully for patient: $patientName")
        } catch (e: Exception) {
            android.util.Log.e("VitalSignsForm", "Error initializing views", e)
            throw e // Re-throw to be caught by onCreate
        }
    }

    private fun setupValidation() {
        // Blood Pressure Validation
        val bpWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateBloodPressure()
            }
        }
        systolicEditText.addTextChangedListener(bpWatcher)
        diastolicEditText.addTextChangedListener(bpWatcher)

        // Heart Rate Validation
        heartRateEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateHeartRate()
            }
        })

        // Temperature Validation
        temperatureEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateTemperature()
            }
        })

        // Blood Sugar Validation
        bloodSugarEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateBloodSugar()
            }
        })

        // Weight Validation
        weightEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateWeight()
            }
        })

        // Height Validation
        heightEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateHeight()
            }
        })

        // Oxygen Saturation Validation
        oxygenSatEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateOxygenSaturation()
            }
        })

        // Respiratory Rate Validation
        respiratoryRateEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateRespiratoryRate()
            }
        })
    }

    private fun setupClickListeners() {
        btnSaveVitals.setOnClickListener {
            if (validateAllFields()) {
                saveVitalSigns()
            }
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun validateBloodPressure() {
        val systolic = systolicEditText.text.toString().toIntOrNull()
        val diastolic = diastolicEditText.text.toString().toIntOrNull()

        if (systolic != null && diastolic != null) {
            val bp = BloodPressure(systolic, diastolic)
            val validation = bp.validate()
            
            if (validation.isValid) {
                val category = bp.getCategory()
                val (color, message, icon) = when (category) {
                    BPCategory.NORMAL -> Triple(
                        R.color.success_green,
                        "Normal blood pressure (${bp})",
                        R.drawable.ic_check_circle
                    )
                    BPCategory.ELEVATED -> Triple(
                        R.color.accent_yellow,
                        "Elevated blood pressure (${bp})\nMonitor regularly",
                        R.drawable.ic_warning
                    )
                    BPCategory.STAGE_1_HYPERTENSION -> Triple(
                        R.color.accent_orange,
                        "Stage 1 Hypertension (${bp})\nConsider medical consultation",
                        R.drawable.ic_warning
                    )
                    BPCategory.STAGE_2_HYPERTENSION -> Triple(
                        R.color.accent_red,
                        "Stage 2 Hypertension (${bp})\nMedical attention required",
                        R.drawable.ic_error
                    )
                    BPCategory.HYPERTENSIVE_CRISIS -> Triple(
                        R.color.accent_red,
                        "HYPERTENSIVE CRISIS (${bp})\nIMMEDIATE MEDICAL ATTENTION REQUIRED!",
                        R.drawable.ic_error
                    )
                }
                
                showValidationCard(bpValidationCard, bpValidationText, bpValidationIcon, color, message, icon)
                systolicLayout.error = null
                diastolicLayout.error = null
            } else {
                hideValidationCard(bpValidationCard)
                systolicLayout.error = validation.errors.firstOrNull()
                diastolicLayout.error = validation.errors.firstOrNull()
            }
        } else {
            hideValidationCard(bpValidationCard)
            if (systolic == null && systolicEditText.text.toString().isNotEmpty()) {
                systolicLayout.error = "Invalid systolic pressure"
            } else {
                systolicLayout.error = null
            }
            if (diastolic == null && diastolicEditText.text.toString().isNotEmpty()) {
                diastolicLayout.error = "Invalid diastolic pressure"
            } else {
                diastolicLayout.error = null
            }
        }
        
        updateOverallAssessment()
    }

    private fun validateHeartRate() {
        val heartRate = heartRateEditText.text.toString().toIntOrNull()
        
        if (heartRate != null) {
            val (color, message, icon) = when {
                heartRate < 50 -> Triple(
                    R.color.accent_red,
                    "Bradycardia ($heartRate bpm)\nBelow normal range - medical evaluation needed",
                    R.drawable.ic_error
                )
                heartRate < 60 -> Triple(
                    R.color.accent_yellow,
                    "Low heart rate ($heartRate bpm)\nMonitor for symptoms",
                    R.drawable.ic_warning
                )
                heartRate <= 100 -> Triple(
                    R.color.success_green,
                    "Normal heart rate ($heartRate bpm)",
                    R.drawable.ic_check_circle
                )
                heartRate <= 120 -> Triple(
                    R.color.accent_yellow,
                    "Elevated heart rate ($heartRate bpm)\nMonitor closely",
                    R.drawable.ic_warning
                )
                heartRate <= 150 -> Triple(
                    R.color.accent_orange,
                    "Tachycardia ($heartRate bpm)\nMedical consultation recommended",
                    R.drawable.ic_warning
                )
                else -> Triple(
                    R.color.accent_red,
                    "Severe tachycardia ($heartRate bpm)\nIMMEDIATE MEDICAL ATTENTION REQUIRED!",
                    R.drawable.ic_error
                )
            }
            
            showValidationCard(heartRateValidationCard, heartRateValidationText, heartRateValidationIcon, color, message, icon)
            heartRateLayout.error = null
        } else {
            hideValidationCard(heartRateValidationCard)
            if (heartRateEditText.text.toString().isNotEmpty()) {
                heartRateLayout.error = "Invalid heart rate"
            } else {
                heartRateLayout.error = null
            }
        }
        
        updateOverallAssessment()
    }

    private fun validateTemperature() {
        val temperature = temperatureEditText.text.toString().toDoubleOrNull()
        
        if (temperature != null) {
            val (color, message, icon) = when {
                temperature <= 35.0 -> Triple(
                    R.color.accent_red,
                    "Hypothermia (${temperature}°C)\nIMMEDIATE MEDICAL ATTENTION REQUIRED!",
                    R.drawable.ic_error
                )
                temperature < 36.1 -> Triple(
                    R.color.accent_yellow,
                    "Low body temperature (${temperature}°C)\nMonitor closely",
                    R.drawable.ic_warning
                )
                temperature <= 37.2 -> Triple(
                    R.color.success_green,
                    "Normal body temperature (${temperature}°C)",
                    R.drawable.ic_check_circle
                )
                temperature < 38.0 -> Triple(
                    R.color.accent_yellow,
                    "Slightly elevated temperature (${temperature}°C)\nMonitor for fever",
                    R.drawable.ic_warning
                )
                temperature < 39.0 -> Triple(
                    R.color.accent_orange,
                    "Fever (${temperature}°C)\nMedical consultation recommended",
                    R.drawable.ic_warning
                )
                else -> Triple(
                    R.color.accent_red,
                    "High fever (${temperature}°C)\nIMMEDIATE MEDICAL ATTENTION REQUIRED!",
                    R.drawable.ic_error
                )
            }
            
            showValidationCard(temperatureValidationCard, temperatureValidationText, temperatureValidationIcon, color, message, icon)
            temperatureLayout.error = null
        } else {
            hideValidationCard(temperatureValidationCard)
            if (temperatureEditText.text.toString().isNotEmpty()) {
                temperatureLayout.error = "Invalid temperature"
            } else {
                temperatureLayout.error = null
            }
        }
        
        updateOverallAssessment()
    }

    private fun validateBloodSugar() {
        val bloodSugar = bloodSugarEditText.text.toString().toDoubleOrNull()
        
        if (bloodSugar != null) {
            val (color, message, icon) = when {
                bloodSugar < 60 -> Triple(
                    R.color.accent_red,
                    "Hypoglycemia (${bloodSugar} mg/dL)\nIMMEDIATE TREATMENT REQUIRED!",
                    R.drawable.ic_error
                )
                bloodSugar < 70 -> Triple(
                    R.color.accent_orange,
                    "Low blood sugar (${bloodSugar} mg/dL)\nMonitor closely, consider treatment",
                    R.drawable.ic_warning
                )
                bloodSugar <= 140 -> Triple(
                    R.color.success_green,
                    "Normal blood sugar (${bloodSugar} mg/dL)",
                    R.drawable.ic_check_circle
                )
                bloodSugar <= 180 -> Triple(
                    R.color.accent_yellow,
                    "Elevated blood sugar (${bloodSugar} mg/dL)\nMonitor diet and medication",
                    R.drawable.ic_warning
                )
                bloodSugar <= 250 -> Triple(
                    R.color.accent_orange,
                    "High blood sugar (${bloodSugar} mg/dL)\nMedical consultation required",
                    R.drawable.ic_warning
                )
                else -> Triple(
                    R.color.accent_red,
                    "Severe hyperglycemia (${bloodSugar} mg/dL)\nIMMEDIATE MEDICAL ATTENTION REQUIRED!",
                    R.drawable.ic_error
                )
            }
            
            showValidationCard(bloodSugarValidationCard, bloodSugarValidationText, bloodSugarValidationIcon, color, message, icon)
            bloodSugarLayout.error = null
        } else {
            hideValidationCard(bloodSugarValidationCard)
            if (bloodSugarEditText.text.toString().isNotEmpty()) {
                bloodSugarLayout.error = "Invalid blood sugar level"
            } else {
                bloodSugarLayout.error = null
            }
        }
        
        updateOverallAssessment()
    }

    private fun validateWeight() {
        val weight = weightEditText.text.toString().toDoubleOrNull()
        
        if (weight != null) {
            if (weight <= 0 || weight > 300) {
                weightLayout.error = "Weight must be between 1-300 kg"
            } else {
                weightLayout.error = null
            }
        } else {
            if (weightEditText.text.toString().isNotEmpty()) {
                weightLayout.error = "Invalid weight"
            } else {
                weightLayout.error = null
            }
        }
    }

    private fun validateHeight() {
        val height = heightEditText.text.toString().toDoubleOrNull()
        
        if (height != null) {
            if (height <= 0 || height > 250) {
                heightLayout.error = "Height must be between 30-250 cm"
            } else {
                heightLayout.error = null
            }
        } else {
            if (heightEditText.text.toString().isNotEmpty()) {
                heightLayout.error = "Invalid height"
            } else {
                heightLayout.error = null
            }
        }
    }

    private fun validateOxygenSaturation() {
        val oxygenSat = oxygenSatEditText.text.toString().toIntOrNull()
        
        if (oxygenSat != null) {
            if (oxygenSat < 70 || oxygenSat > 100) {
                oxygenSatLayout.error = "Oxygen saturation must be between 70-100%"
            } else {
                oxygenSatLayout.error = null
            }
        } else {
            if (oxygenSatEditText.text.toString().isNotEmpty()) {
                oxygenSatLayout.error = "Invalid oxygen saturation"
            } else {
                oxygenSatLayout.error = null
            }
        }
    }

    private fun validateRespiratoryRate() {
        val respiratoryRate = respiratoryRateEditText.text.toString().toIntOrNull()
        
        if (respiratoryRate != null) {
            if (respiratoryRate < 5 || respiratoryRate > 60) {
                respiratoryRateLayout.error = "Respiratory rate must be between 5-60 breaths/min"
            } else {
                respiratoryRateLayout.error = null
            }
        } else {
            if (respiratoryRateEditText.text.toString().isNotEmpty()) {
                respiratoryRateLayout.error = "Invalid respiratory rate"
            } else {
                respiratoryRateLayout.error = null
            }
        }
    }

    private fun updateOverallAssessment() {
        lifecycleScope.launch {
            try {
                val vitalSigns = createVitalSigns()
                if (vitalSigns != null) {
                    val validation = healthRecordsService.validateVitalSigns(vitalSigns)
                    
                    val (color, riskText, icon) = when (validation.riskLevel) {
                        RiskLevel.CRITICAL -> Triple(
                            R.color.accent_red,
                            "CRITICAL RISK",
                            R.drawable.ic_error
                        )
                        RiskLevel.HIGH -> Triple(
                            R.color.accent_orange,
                            "HIGH RISK",
                            R.drawable.ic_warning
                        )
                        RiskLevel.MEDIUM -> Triple(
                            R.color.accent_yellow,
                            "MEDIUM RISK",
                            R.drawable.ic_warning
                        )
                        RiskLevel.LOW -> Triple(
                            R.color.success_green,
                            "LOW RISK",
                            R.drawable.ic_check_circle
                        )
                    }
                    
                    riskLevelText.text = riskText
                    riskLevelText.setTextColor(androidx.core.content.ContextCompat.getColor(this@VitalSignsFormActivity, color))
                    riskLevelIcon.setImageResource(icon)
                    riskLevelIcon.setColorFilter(androidx.core.content.ContextCompat.getColor(this@VitalSignsFormActivity, color))
                    
                    // Show recommendations
                    val recommendations = mutableListOf<String>()
                    validation.criticalValues.forEach { critical ->
                        recommendations.add("⚠ ${critical.recommendation}")
                    }
                    validation.abnormalValues.forEach { abnormal ->
                        if (abnormal.severity == AbnormalitySeverity.SEVERE) {
                            recommendations.add("• ${abnormal.recommendation}")
                        }
                    }
                    
                    if (recommendations.isNotEmpty()) {
                        recommendationsText.text = recommendations.joinToString("\n")
                        recommendationsText.visibility = View.VISIBLE
                    } else {
                        recommendationsText.text = "All vital signs appear normal. Continue regular monitoring."
                        recommendationsText.visibility = View.VISIBLE
                    }
                    
                    overallAssessmentCard.visibility = View.VISIBLE
                } else {
                    overallAssessmentCard.visibility = View.GONE
                }
            } catch (e: Exception) {
                // Handle validation error
                overallAssessmentCard.visibility = View.GONE
            }
        }
    }

    private fun showValidationCard(
        card: MaterialCardView,
        textView: TextView,
        iconView: ImageView,
        colorRes: Int,
        message: String,
        iconRes: Int
    ) {
        val color = androidx.core.content.ContextCompat.getColor(this, colorRes)
        card.setCardBackgroundColor(color)
        textView.text = message
        iconView.setImageResource(iconRes)
        iconView.setColorFilter(androidx.core.content.ContextCompat.getColor(this, android.R.color.white))
        card.visibility = View.VISIBLE
    }

    private fun hideValidationCard(card: MaterialCardView) {
        card.visibility = View.GONE
    }

    private fun hideAllValidationCards() {
        bpValidationCard.visibility = View.GONE
        heartRateValidationCard.visibility = View.GONE
        temperatureValidationCard.visibility = View.GONE
        bloodSugarValidationCard.visibility = View.GONE
        overallAssessmentCard.visibility = View.GONE
    }

    private fun validateAllFields(): Boolean {
        var isValid = true
        
        // Check for any validation errors in the layouts
        val layouts = listOf(
            systolicLayout, diastolicLayout, heartRateLayout, temperatureLayout,
            weightLayout, heightLayout, bloodSugarLayout, oxygenSatLayout, respiratoryRateLayout
        )
        
        layouts.forEach { layout ->
            if (layout.error != null) {
                isValid = false
            }
        }
        
        // Check if at least some vital signs are entered
        val hasAnyVitals = listOf(
            systolicEditText.text.toString(),
            diastolicEditText.text.toString(),
            heartRateEditText.text.toString(),
            temperatureEditText.text.toString()
        ).any { it.isNotEmpty() }
        
        if (!hasAnyVitals) {
            Toast.makeText(this, "Please enter at least basic vital signs (BP, heart rate, or temperature)", Toast.LENGTH_LONG).show()
            isValid = false
        }
        
        return isValid
    }

    private fun createVitalSigns(): VitalSigns? {
        return try {
            val systolic = systolicEditText.text.toString().toIntOrNull()
            val diastolic = diastolicEditText.text.toString().toIntOrNull()
            val bloodPressure = if (systolic != null && diastolic != null) {
                BloodPressure(systolic, diastolic)
            } else null
            
            VitalSigns(
                bloodPressure = bloodPressure,
                heartRate = heartRateEditText.text.toString().toIntOrNull(),
                temperature = temperatureEditText.text.toString().toDoubleOrNull(),
                weight = weightEditText.text.toString().toDoubleOrNull(),
                height = heightEditText.text.toString().toDoubleOrNull(),
                bloodSugar = bloodSugarEditText.text.toString().toDoubleOrNull(),
                oxygenSaturation = oxygenSatEditText.text.toString().toIntOrNull(),
                respiratoryRate = respiratoryRateEditText.text.toString().toIntOrNull(),
                recordedAt = Timestamp.now()
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun saveVitalSigns() {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val vitalSigns = createVitalSigns()
                if (vitalSigns != null) {
                    val result = healthRecordsService.updateVitalSigns(patientId, vitalSigns)
                    
                    if (result is Result.Success) {
                        Toast.makeText(this@VitalSignsFormActivity, 
                            "Vital signs recorded successfully!", Toast.LENGTH_LONG).show()
                        setResult(RESULT_OK)
                        finish()
                    } else {
                        val error = (result as Result.Error).message
                        Toast.makeText(this@VitalSignsFormActivity, 
                            "Failed to save vital signs: $error", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(this@VitalSignsFormActivity, 
                        "Invalid vital signs data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@VitalSignsFormActivity, 
                    "Error saving vital signs: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnSaveVitals.isEnabled = !show
        btnCancel.isEnabled = !show
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}