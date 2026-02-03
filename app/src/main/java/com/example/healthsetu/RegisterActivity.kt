package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RegisterActivity : AppCompatActivity() {
    
    private lateinit var backButton: ImageView
    private lateinit var langEnglish: TextView
    private lateinit var langHindi: TextView
    private lateinit var langGujarati: TextView
    
    private lateinit var registerTitle: TextView
    private lateinit var registerSubtitle: TextView
    private lateinit var roleLabel: TextView
    private lateinit var loginPrompt: TextView
    
    private lateinit var roleGroup: RadioGroup
    private lateinit var nameInput: TextInputEditText
    private lateinit var phoneInput: TextInputEditText
    private lateinit var villageInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var confirmPasswordInput: TextInputEditText
    private lateinit var termsCheckbox: CheckBox
    private lateinit var registerButton: Button
    private lateinit var loginLink: TextView

    // Role-specific layouts
    private lateinit var hospitalInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var specializationInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var licenseInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var organizationInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var designationInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var confirmPasswordInputLayout: com.google.android.material.textfield.TextInputLayout
    
    // New layouts
    private lateinit var stateInputLayout: com.google.android.material.textfield.TextInputLayout
    private lateinit var districtInputLayout: com.google.android.material.textfield.TextInputLayout

    // Role-specific inputs
    private lateinit var hospitalInput: TextInputEditText
    private lateinit var specializationInput: TextInputEditText
    private lateinit var licenseInput: TextInputEditText
    private lateinit var organizationInput: TextInputEditText
    private lateinit var designationInput: TextInputEditText
    
    // New inputs
    private lateinit var stateInput: TextInputEditText
    private lateinit var districtInput: TextInputEditText

    private var selectedLanguage = "en" // Default: English

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize views
        initializeViews()
        
        // Disable auto-fill for better control
        disableAutofill()

        // Set up click listeners
        setupClickListeners()

        // Set up language selection
        setupLanguageSelection()

        // Sync language selection UI with current locale
        syncLanguageUI()

        // Set up role selection listener
        setupRoleSelection()
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    
    private fun disableAutofill() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            window.decorView.importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
    }

    private fun syncLanguageUI() {
        val currentLang = LocaleHelper.getLanguage(this)
        when (currentLang) {
            "en" -> updateLanguageUI(langEnglish)
            "hi" -> updateLanguageUI(langHindi)
            "gu" -> updateLanguageUI(langGujarati)
        }
    }

    private fun updateLanguageUI(selectedView: TextView) {
        // Reset all language chips
        resetLanguageChip(langEnglish)
        resetLanguageChip(langHindi)
        resetLanguageChip(langGujarati)

        // Highlight selected language
        selectedView.setBackgroundResource(R.drawable.bg_language_chip)
        selectedView.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary))
    }

    private fun setupRoleSelection() {
        roleGroup.setOnCheckedChangeListener { _, checkedId ->
            updateFieldsForRole(checkedId)
        }
        // Initialize with default selection
        updateFieldsForRole(roleGroup.checkedRadioButtonId)
    }

    private fun updateFieldsForRole(checkedId: Int) {
        // Hide all optional layouts first
        hospitalInputLayout.visibility = android.view.View.GONE
        specializationInputLayout.visibility = android.view.View.GONE
        licenseInputLayout.visibility = android.view.View.GONE
        organizationInputLayout.visibility = android.view.View.GONE
        designationInputLayout.visibility = android.view.View.GONE
        confirmPasswordInputLayout.visibility = android.view.View.VISIBLE // Visible by default

        when (checkedId) {
            R.id.roleVillager -> {
                confirmPasswordInputLayout.visibility = android.view.View.GONE
            }
            R.id.roleDoctor -> {
                hospitalInputLayout.visibility = android.view.View.VISIBLE
                specializationInputLayout.visibility = android.view.View.VISIBLE
                licenseInputLayout.visibility = android.view.View.VISIBLE
            }
            R.id.roleHealthWorker -> {
                organizationInputLayout.visibility = android.view.View.VISIBLE
                designationInputLayout.visibility = android.view.View.VISIBLE
            }
        }
    }

    private fun initializeViews() {
        // Navigation
        backButton = findViewById(R.id.backButton)

        // Language selectors
        langEnglish = findViewById(R.id.langEnglish)
        langHindi = findViewById(R.id.langHindi)
        langGujarati = findViewById(R.id.langGujarati)

        // Text views for language updates
        registerTitle = findViewById(R.id.registerTitle)
        registerSubtitle = findViewById(R.id.registerSubtitle)
        roleLabel = findViewById(R.id.roleLabel)
        loginPrompt = findViewById(R.id.loginPrompt)

        // Form elements
        roleGroup = findViewById(R.id.roleGroup)
        nameInput = findViewById(R.id.nameInput)
        phoneInput = findViewById(R.id.phoneInput)
        villageInput = findViewById(R.id.villageInput)
        passwordInput = findViewById(R.id.passwordInput)
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput)
        confirmPasswordInputLayout = findViewById(R.id.confirmPasswordInputLayout)
        termsCheckbox = findViewById(R.id.termsCheckbox)
        registerButton = findViewById(R.id.registerButton)
        loginLink = findViewById(R.id.loginLink)
        
        // New inputs
        stateInput = findViewById(R.id.stateInput)
        districtInput = findViewById(R.id.districtInput)
        stateInputLayout = findViewById(R.id.stateInputLayout)
        districtInputLayout = findViewById(R.id.districtInputLayout)

        // Role specific layouts
        hospitalInputLayout = findViewById(R.id.hospitalInputLayout)
        specializationInputLayout = findViewById(R.id.specializationInputLayout)
        licenseInputLayout = findViewById(R.id.licenseInputLayout)
        organizationInputLayout = findViewById(R.id.organizationInputLayout)
        designationInputLayout = findViewById(R.id.designationInputLayout)

        // Role specific inputs
        hospitalInput = findViewById(R.id.hospitalInput)
        specializationInput = findViewById(R.id.specializationInput)
        licenseInput = findViewById(R.id.licenseInput)
        organizationInput = findViewById(R.id.organizationInput)
        designationInput = findViewById(R.id.designationInput)
    }

    private fun setupLanguageSelection() {
        langEnglish.setOnClickListener {
            selectLanguage("en", langEnglish)
        }

        langHindi.setOnClickListener {
            selectLanguage("hi", langHindi)
        }

        langGujarati.setOnClickListener {
            selectLanguage("gu", langGujarati)
        }
    }

    private fun selectLanguage(language: String, selectedView: TextView) {
        if (LocaleHelper.getLanguage(this) == language) return

        LocaleHelper.setLocale(this, language)
        
        // Safely restart activity instead of recreate()
        val intent = intent
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        finish()
        startActivity(intent)
    }
    
    private fun resetLanguageChip(chip: TextView) {
        chip.setBackgroundResource(R.drawable.bg_language_chip_unselected)
        chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
    }
    
    private fun setupClickListeners() {
        // Back button
        backButton.setOnClickListener {
            finish()
        }
        
        // Register button
        registerButton.setOnClickListener {
            handleRegistration()
        }
        
        // Login link
        loginLink.setOnClickListener {
            finish() // Go back to login screen
        }
    }
    
    private fun handleRegistration() {
        val name = nameInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        val village = villageInput.text.toString().trim()
        val state = stateInput.text.toString().trim()
        val district = districtInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        val confirmPassword = confirmPasswordInput.text.toString().trim()
        
        // Role-specific fields
        val hospital = hospitalInput.text.toString().trim()
        val specialization = specializationInput.text.toString().trim()
        val license = licenseInput.text.toString().trim()
        val organization = organizationInput.text.toString().trim()
        val designation = designationInput.text.toString().trim()
        
        // Get selected role
        val role = when (roleGroup.checkedRadioButtonId) {
            R.id.roleVillager -> "villager"
            R.id.roleHealthWorker -> "health_worker"
            R.id.roleDoctor -> "doctor"
            else -> "villager"
        }
        
        // Validate inputs
        if (!validateInputs(name, phone, village, state, district, password, confirmPassword, role)) {
            return
        }
        
        // Show loading state
        registerButton.isEnabled = false
        registerButton.text = getLoadingText()
        
        // Create user with Firebase Auth
        val fullPhone = "+91$phone"
        val email = "$phone@healthsetu.app"
        
        FirebaseManager.getInstance().auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid ?: return@addOnSuccessListener
                
                // Create user document in Firestore
                val user = User(
                    id = userId,
                    role = role,
                    name = name,
                    phone = fullPhone,
                    email = email,
                    language = LocaleHelper.getLanguage(this),
                    village = village,
                    district = district,
                    state = state,
                    hospital = if (role == "doctor") hospital else null,
                    specialization = if (role == "doctor") specialization else null,
                    medicalLicense = if (role == "doctor") license else null,
                    organization = if (role == "health_worker") organization else null,
                    designation = if (role == "health_worker") designation else null,
                    createdAt = com.google.firebase.Timestamp.now(),
                    lastLogin = com.google.firebase.Timestamp.now(),
                    isActive = true
                )
                
                saveUserToFirestore(user)
            }
            .addOnFailureListener { exception ->
                registerButton.isEnabled = true
                registerButton.text = getRegisterButtonText()
                
                if (exception is com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                    phoneInput.error = getString(R.string.error_phone_exists) // "This phone number is already registered"
                    phoneInput.requestFocus()
                    Toast.makeText(this, getErrorMessage("phone_exists"), Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.toast_registration_failed, exception.message),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }
    
    private fun saveUserToFirestore(user: User) {
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(user.id)
            .set(user)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    getSuccessMessage(),
                    Toast.LENGTH_SHORT
                ).show()
                
                // Navigate to home screen
                val intent = Intent(this, HomeActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { exception ->
                registerButton.isEnabled = true
                registerButton.text = getRegisterButtonText()
                
                Toast.makeText(
                    this,
                    "Error: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
    
    private fun validateInputs(
        name: String,
        phone: String,
        village: String,
        state: String,
        district: String,
        password: String,
        confirmPassword: String,
        role: String
    ): Boolean {
        if (name.isEmpty()) {
            nameInput.error = getString(R.string.error_name_required)
            nameInput.requestFocus()
            return false
        }
        
        if (phone.isEmpty()) {
            phoneInput.error = getString(R.string.error_phone_required)
            phoneInput.requestFocus()
            return false
        }
        
        if (phone.length != 10) {
            phoneInput.error = getString(R.string.error_invalid_phone)
            phoneInput.requestFocus()
            return false
        }
        
        if (state.isEmpty()) {
            stateInput.error = "State is required"
            stateInput.requestFocus()
            return false
        }

        if (district.isEmpty()) {
            districtInput.error = "District is required"
            districtInput.requestFocus()
            return false
        }
        
        if (village.isEmpty()) {
            villageInput.error = getString(R.string.error_village_required)
            villageInput.requestFocus()
            return false
        }

        // Role specific validations
        if (role == "doctor") {
            if (hospitalInput.text.toString().isEmpty()) {
                hospitalInput.error = getString(R.string.error_village_required) // Reusing for now or add specific
                hospitalInput.requestFocus()
                return false
            }
        }
        
        if (password.isEmpty()) {
            passwordInput.error = "PIN is required"
            passwordInput.requestFocus()
            return false
        }
        
        if (password.length != 6) {
            passwordInput.error = "PIN must be 6 digits"
            passwordInput.requestFocus()
            return false
        }
        
        // Confirm PIN is only required for non-villagers
        if (role != "villager") {
            if (confirmPassword.isEmpty()) {
                confirmPasswordInput.error = "Confirm PIN is required"
                confirmPasswordInput.requestFocus()
                return false
            }
            
            if (password != confirmPassword) {
                confirmPasswordInput.error = "PINs do not match"
                confirmPasswordInput.requestFocus()
                return false
            }
        }
        
        if (!termsCheckbox.isChecked) {
            Toast.makeText(this, getString(R.string.error_terms_required), Toast.LENGTH_SHORT).show()
            return false
        }
        
        return true
    }
    
    private fun getErrorMessage(type: String): String {
        return when (selectedLanguage) {
            "hi" -> when (type) {
                "name_required" -> "नाम आवश्यक है"
                "phone_required" -> "फोन नंबर आवश्यक है"
                "invalid_phone" -> "कृपया मान्य 10 अंकों का फोन नंबर दर्ज करें"
                "village_required" -> "गांव/शहर आवश्यक है"
                "password_required" -> "पासवर्ड आवश्यक है"
                "invalid_password" -> "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए"
                "password_mismatch" -> "पासवर्ड मेल नहीं खाते"
                "terms_required" -> "कृपया नियम और शर्तें स्वीकार करें"
                "registration_failed" -> "पंजीकरण विफल"
                "phone_exists" -> "यह फोन नंबर पहले से पंजीकृत है"
                "weak_password" -> "कमजोर पासवर्ड"
                "save_failed" -> "डेटा सहेजना विफल"
                else -> "त्रुटि"
            }
            "gu" -> when (type) {
                "name_required" -> "નામ જરૂરી છે"
                "phone_required" -> "ફોન નંબર જરૂરી છે"
                "invalid_phone" -> "કૃપા કરીને માન્ય 10 અંકનો ફોન નંબર દાખલ કરો"
                "village_required" -> "ગામ/શહેર જરૂરી છે"
                "password_required" -> "પાસવર્ડ જરૂરી છે"
                "invalid_password" -> "પાસવર્ડ ઓછામાં ઓછો 6 અક્ષરોનો હોવો જોઈએ"
                "password_mismatch" -> "પાસવર્ડ મેળ ખાતા નથી"
                "terms_required" -> "કૃપા કરીને નિયમો અને શરતો સ્વીકારો"
                "registration_failed" -> "નોંધણી નિષ્ફળ"
                "phone_exists" -> "આ ફોન નંબર પહેલેથી નોંધાયેલ છે"
                "weak_password" -> "નબળો પાસવર્ડ"
                "save_failed" -> "ડેટા સાચવવામાં નિષ્ફળ"
                else -> "ભૂલ"
            }
            else -> when (type) {
                "name_required" -> "Name is required"
                "phone_required" -> "Phone number is required"
                "invalid_phone" -> "Please enter a valid 10-digit phone number"
                "village_required" -> "Village/City is required"
                "password_required" -> "Password is required"
                "invalid_password" -> "Password must be at least 6 characters"
                "password_mismatch" -> "Passwords do not match"
                "terms_required" -> "Please accept terms and conditions"
                "registration_failed" -> "Registration failed"
                "phone_exists" -> "This phone number is already registered"
                "weak_password" -> "Weak password"
                "save_failed" -> "Failed to save data"
                else -> "Error"
            }
        }
    }
    
    private fun getSuccessMessage(): String {
        return when (selectedLanguage) {
            "hi" -> "पंजीकरण सफल!"
            "gu" -> "નોંધણી સફળ!"
            else -> "Registration successful!"
        }
    }
    
    private fun getLoadingText(): String {
        return when (selectedLanguage) {
            "hi" -> "कृपया प्रतीक्षा करें..."
            "gu" -> "કૃપા કરીને રાહ જુઓ..."
            else -> "Please wait..."
        }
    }
    
    private fun getRegisterButtonText(): String {
        return when (selectedLanguage) {
            "hi" -> "खाता बनाएं"
            "gu" -> "એકાઉન્ટ બનાવો"
            else -> "Create Account"
        }
    }
}
