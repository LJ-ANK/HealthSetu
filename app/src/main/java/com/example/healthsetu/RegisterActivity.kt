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
    
    private var selectedLanguage = "en" // Default: English
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        
        // Initialize views
        initializeViews()
        
        // Set up click listeners
        setupClickListeners()
        
        // Set up language selection
        setupLanguageSelection()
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
        termsCheckbox = findViewById(R.id.termsCheckbox)
        registerButton = findViewById(R.id.registerButton)
        loginLink = findViewById(R.id.loginLink)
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
        selectedLanguage = language
        
        // Reset all language chips
        resetLanguageChip(langEnglish)
        resetLanguageChip(langHindi)
        resetLanguageChip(langGujarati)
        
        // Highlight selected language
        selectedView.setBackgroundResource(R.drawable.bg_language_chip)
        selectedView.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary))
        
        // Update UI text based on selected language
        updateUILanguage(language)
    }
    
    private fun resetLanguageChip(chip: TextView) {
        chip.setBackgroundResource(R.drawable.bg_language_chip_unselected)
        chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
    }
    
    private fun updateUILanguage(language: String) {
        when (language) {
            "en" -> setEnglishText()
            "hi" -> setHindiText()
            "gu" -> setGujaratiText()
        }
    }
    
    private fun setEnglishText() {
        registerTitle.text = "Create Account"
        registerSubtitle.text = "Join HealthSetu Community"
        roleLabel.text = "I am a"
        registerButton.text = "Create Account"
        loginPrompt.text = "Already have an account? "
        loginLink.text = "Sign In"
    }
    
    private fun setHindiText() {
        registerTitle.text = "खाता बनाएं"
        registerSubtitle.text = "HealthSetu समुदाय में शामिल हों"
        roleLabel.text = "मैं हूँ"
        registerButton.text = "खाता बनाएं"
        loginPrompt.text = "पहले से खाता है? "
        loginLink.text = "साइन इन करें"
    }
    
    private fun setGujaratiText() {
        registerTitle.text = "એકાઉન્ટ બનાવો"
        registerSubtitle.text = "HealthSetu સમુદાયમાં જોડાઓ"
        roleLabel.text = "હું છું"
        registerButton.text = "એકાઉન્ટ બનાવો"
        loginPrompt.text = "પહેલેથી એકાઉન્ટ છે? "
        loginLink.text = "સાઇન ઇન કરો"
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
        val password = passwordInput.text.toString().trim()
        val confirmPassword = confirmPasswordInput.text.toString().trim()
        
        // Get selected role
        val role = when (roleGroup.checkedRadioButtonId) {
            R.id.roleVillager -> "villager"
            R.id.roleHealthWorker -> "health_worker"
            R.id.roleDoctor -> "doctor"
            else -> "villager"
        }
        
        // Validate inputs
        if (!validateInputs(name, phone, village, password, confirmPassword)) {
            return
        }
        
        // Show loading state
        registerButton.isEnabled = false
        registerButton.text = getLoadingText()
        
        // Create user with Firebase Auth
        val fullPhone = "+91$phone"
        val email = "$phone@healthsetu.app" // Using phone as email for simplicity
        
        FirebaseManager.auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid ?: return@addOnSuccessListener
                
                // Create user document in Firestore
                val user = User(
                    id = userId,
                    role = role,
                    name = name,
                    phone = fullPhone,
                    email = email,
                    language = selectedLanguage,
                    village = village
                )
                
                saveUserToFirestore(user)
            }
            .addOnFailureListener { exception ->
                registerButton.isEnabled = true
                registerButton.text = getRegisterButtonText()
                
                val errorMessage = when {
                    exception.message?.contains("already in use") == true -> 
                        getErrorMessage("phone_exists")
                    exception.message?.contains("weak password") == true -> 
                        getErrorMessage("weak_password")
                    else -> exception.message ?: "Unknown error"
                }
                
                Toast.makeText(
                    this,
                    getErrorMessage("registration_failed") + ": $errorMessage",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
    
    private fun saveUserToFirestore(user: User) {
        FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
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
                    getErrorMessage("save_failed") + ": ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
    
    private fun validateInputs(
        name: String,
        phone: String,
        village: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        // Validate name
        if (name.isEmpty()) {
            nameInput.error = getErrorMessage("name_required")
            nameInput.requestFocus()
            return false
        }
        
        // Validate phone
        if (phone.isEmpty()) {
            phoneInput.error = getErrorMessage("phone_required")
            phoneInput.requestFocus()
            return false
        }
        
        if (phone.length != 10 || !phone.all { it.isDigit() }) {
            phoneInput.error = getErrorMessage("invalid_phone")
            phoneInput.requestFocus()
            return false
        }
        
        // Validate village
        if (village.isEmpty()) {
            villageInput.error = getErrorMessage("village_required")
            villageInput.requestFocus()
            return false
        }
        
        // Validate password
        if (password.isEmpty()) {
            passwordInput.error = getErrorMessage("password_required")
            passwordInput.requestFocus()
            return false
        }
        
        if (password.length < 6) {
            passwordInput.error = getErrorMessage("invalid_password")
            passwordInput.requestFocus()
            return false
        }
        
        // Validate confirm password
        if (confirmPassword.isEmpty()) {
            confirmPasswordInput.error = getErrorMessage("password_required")
            confirmPasswordInput.requestFocus()
            return false
        }
        
        if (password != confirmPassword) {
            confirmPasswordInput.error = getErrorMessage("password_mismatch")
            confirmPasswordInput.requestFocus()
            return false
        }
        
        // Validate terms checkbox
        if (!termsCheckbox.isChecked) {
            Toast.makeText(this, getErrorMessage("terms_required"), Toast.LENGTH_SHORT).show()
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
