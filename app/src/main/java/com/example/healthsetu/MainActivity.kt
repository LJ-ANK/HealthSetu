package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {
    
    private lateinit var langEnglish: TextView
    private lateinit var langHindi: TextView
    private lateinit var langGujarati: TextView
    private lateinit var roleGroup: RadioGroup
    private lateinit var phoneInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var signInButton: Button
    private lateinit var forgotPassword: TextView
    private lateinit var registerLink: TextView
    private lateinit var emergencyButton: Button
    
    // Text views that need to be updated based on language
    private lateinit var welcomeText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var roleLabel: TextView
    private lateinit var registerPrompt: TextView
    
    private var selectedLanguage = "en" // Default: English
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check if user is already logged in
        if (com.example.healthsetu.firebase.FirebaseManager.isUserLoggedIn()) {
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }
        
        setContentView(R.layout.activity_main)
        
        // Initialize views
        initializeViews()
        
        // Set up click listeners
        setupClickListeners()
        
        // Set up language selection
        setupLanguageSelection()
    }
    
    private fun initializeViews() {
        // Language selectors
        langEnglish = findViewById(R.id.langEnglish)
        langHindi = findViewById(R.id.langHindi)
        langGujarati = findViewById(R.id.langGujarati)
        
        // Form elements
        roleGroup = findViewById(R.id.roleGroup)
        phoneInput = findViewById(R.id.phoneInput)
        passwordInput = findViewById(R.id.passwordInput)
        signInButton = findViewById(R.id.signInButton)
        forgotPassword = findViewById(R.id.forgotPassword)
        registerLink = findViewById(R.id.registerLink)
        emergencyButton = findViewById(R.id.emergencyButton)
        
        // Text views for language updates
        welcomeText = findViewById(R.id.welcomeText)
        subtitleText = findViewById(R.id.subtitleText)
        roleLabel = findViewById(R.id.roleLabel)
        registerPrompt = findViewById(R.id.registerPrompt)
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
        
        Toast.makeText(this, "Language changed to ${getLanguageName(language)}", Toast.LENGTH_SHORT).show()
    }
    
    private fun resetLanguageChip(chip: TextView) {
        chip.setBackgroundResource(R.drawable.bg_language_chip_unselected)
        chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
    }
    
    private fun getLanguageName(code: String): String {
        return when (code) {
            "en" -> "English"
            "hi" -> "हिंदी"
            "gu" -> "ગુજરાતી"
            else -> "English"
        }
    }
    
    private fun updateUILanguage(language: String) {
        when (language) {
            "en" -> setEnglishText()
            "hi" -> setHindiText()
            "gu" -> setGujaratiText()
        }
    }
    
    private fun setEnglishText() {
        welcomeText.text = "Welcome Back!"
        subtitleText.text = "Sign in to continue"
        roleLabel.text = "I am a"
        signInButton.text = "Sign In"
        forgotPassword.text = "Forgot Password?"
        registerPrompt.text = "Don't have an account? "
        registerLink.text = "Register"
        emergencyButton.text = "⚠ Emergency Access"
    }
    
    private fun setHindiText() {
        welcomeText.text = "स्वागत है!"
        subtitleText.text = "जारी रखने के लिए साइन इन करें"
        roleLabel.text = "मैं हूँ"
        signInButton.text = "साइन इन करें"
        forgotPassword.text = "पासवर्ड भूल गए?"
        registerPrompt.text = "खाता नहीं है? "
        registerLink.text = "रजिस्टर करें"
        emergencyButton.text = "⚠ आपातकालीन पहुंच"
    }
    
    private fun setGujaratiText() {
        welcomeText.text = "સ્વાગત છે!"
        subtitleText.text = "ચાલુ રાખવા માટે સાઇન ઇન કરો"
        roleLabel.text = "હું છું"
        signInButton.text = "સાઇન ઇન કરો"
        forgotPassword.text = "પાસવર્ડ ભૂલી ગયા?"
        registerPrompt.text = "એકાઉન્ટ નથી? "
        registerLink.text = "નોંધણી કરો"
        emergencyButton.text = "⚠ કટોકટી પ્રવેશ"
    }
    
    private fun setupClickListeners() {
        // Sign In Button
        signInButton.setOnClickListener {
            handleSignIn()
        }
        
        // Forgot Password
        forgotPassword.setOnClickListener {
            val message = when (selectedLanguage) {
                "hi" -> "पासवर्ड भूल गए पर क्लिक किया"
                "gu" -> "પાસવર્ડ ભૂલી ગયા પર ક્લિક કર્યું"
                else -> "Forgot Password clicked"
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            // TODO: Navigate to forgot password screen
        }
        
        // Register Link
        registerLink.setOnClickListener {
            // Navigate to registration screen
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
        
        // Emergency Button
        emergencyButton.setOnClickListener {
            val message = when (selectedLanguage) {
                "hi" -> "आपातकालीन पहुंच सक्रिय"
                "gu" -> "કટોકટી પ્રવેશ સક્રિય"
                else -> "Emergency Access activated"
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            // TODO: Handle emergency access
        }
    }
    
    private fun handleSignIn() {
        val phone = phoneInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        
        // Get selected role
        val selectedRole = when (roleGroup.checkedRadioButtonId) {
            R.id.roleVillager -> "villager"
            R.id.roleHealthWorker -> "health_worker"
            R.id.roleDoctor -> "doctor"
            else -> "villager"
        }
        
        // Validate phone number
        if (phone.isEmpty()) {
            val errorMsg = when (selectedLanguage) {
                "hi" -> "फोन नंबर आवश्यक है"
                "gu" -> "ફોન નંબર જરૂરી છે"
                else -> "Phone number is required"
            }
            phoneInput.error = errorMsg
            phoneInput.requestFocus()
            return
        }
        
        // Validate phone number format (10 digits)
        if (phone.length != 10 || !phone.all { it.isDigit() }) {
            val errorMsg = when (selectedLanguage) {
                "hi" -> "कृपया मान्य 10 अंकों का फोन नंबर दर्ज करें"
                "gu" -> "કૃપા કરીને માન્ય 10 અંકનો ફોન નંબર દાખલ કરો"
                else -> "Please enter a valid 10-digit phone number"
            }
            phoneInput.error = errorMsg
            phoneInput.requestFocus()
            return
        }
        
        // Validate password
        if (password.isEmpty()) {
            val errorMsg = when (selectedLanguage) {
                "hi" -> "पासवर्ड आवश्यक है"
                "gu" -> "પાસવર્ડ જરૂરી છે"
                else -> "Password is required"
            }
            passwordInput.error = errorMsg
            passwordInput.requestFocus()
            return
        }
        
        if (password.length < 6) {
            val errorMsg = when (selectedLanguage) {
                "hi" -> "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए"
                "gu" -> "પાસવર્ડ ઓછામાં ઓછો 6 અક્ષરોનો હોવો જોઈએ"
                else -> "Password must be at least 6 characters"
            }
            passwordInput.error = errorMsg
            passwordInput.requestFocus()
            return
        }
        
        // Show loading state
        signInButton.isEnabled = false
        signInButton.text = when (selectedLanguage) {
            "hi" -> "कृपया प्रतीक्षा करें..."
            "gu" -> "કૃપા કરીને રાહ જુઓ..."
            else -> "Please wait..."
        }
        
        // Authenticate with Firebase
        val email = "$phone@healthsetu.app"
        
        com.example.healthsetu.firebase.FirebaseManager.auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid ?: return@addOnSuccessListener
                
                // Verify user exists in Firestore and check role
                com.example.healthsetu.firebase.FirebaseManager.getCollection(
                    com.example.healthsetu.firebase.FirebaseManager.Collections.REGISTERED_USERS
                )
                    .document(userId)
                    .get()
                    .addOnSuccessListener { document ->
                        if (document.exists()) {
                            val user = document.toObject(com.example.healthsetu.models.User::class.java)
                            
                            // Check if role matches
                            if (user?.role == selectedRole) {
                                // Success! Navigate to home
                                val successMsg = when (selectedLanguage) {
                                    "hi" -> "स्वागत है, ${user.name}!"
                                    "gu" -> "સ્વાગત છે, ${user.name}!"
                                    else -> "Welcome, ${user.name}!"
                                }
                                Toast.makeText(this, successMsg, Toast.LENGTH_SHORT).show()
                                
                                // Navigate to HomeActivity
                                val intent = Intent(this, HomeActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            } else {
                                // Role mismatch
                                signInButton.isEnabled = true
                                signInButton.text = when (selectedLanguage) {
                                    "hi" -> "साइन इन करें"
                                    "gu" -> "સાઇન ઇન કરો"
                                    else -> "Sign In"
                                }
                                
                                val roleError = when (selectedLanguage) {
                                    "hi" -> "गलत भूमिका चुनी गई। आप ${getRoleText(user?.role ?: "")} हैं।"
                                    "gu" -> "ખોટી ભૂમિકા પસંદ કરી. તમે ${getRoleText(user?.role ?: "")} છો."
                                    else -> "Wrong role selected. You are a ${getRoleText(user?.role ?: "")}."
                                }
                                Toast.makeText(this, roleError, Toast.LENGTH_LONG).show()
                            }
                        } else {
                            // User not found in database
                            signInButton.isEnabled = true
                            signInButton.text = when (selectedLanguage) {
                                "hi" -> "साइन इन करें"
                                "gu" -> "સાઇન ઇન કરો"
                                else -> "Sign In"
                            }
                            
                            val errorMsg = when (selectedLanguage) {
                                "hi" -> "उपयोगकर्ता डेटा नहीं मिला"
                                "gu" -> "વપરાશકર્તા ડેટા મળ્યો નહીં"
                                else -> "User data not found"
                            }
                            Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener { exception ->
                        signInButton.isEnabled = true
                        signInButton.text = when (selectedLanguage) {
                            "hi" -> "साइन इन करें"
                            "gu" -> "સાઇન ઇન કરો"
                            else -> "Sign In"
                        }
                        
                        Toast.makeText(
                            this,
                            "Error: ${exception.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener { exception ->
                signInButton.isEnabled = true
                signInButton.text = when (selectedLanguage) {
                    "hi" -> "साइन इन करें"
                    "gu" -> "સાઇન ઇન કરો"
                    else -> "Sign In"
                }
                
                val errorMsg = when {
                    exception.message?.contains("password") == true || 
                    exception.message?.contains("INVALID_LOGIN_CREDENTIALS") == true -> {
                        when (selectedLanguage) {
                            "hi" -> "गलत फोन नंबर या पासवर्ड"
                            "gu" -> "ખોટો ફોન નંબર અથવા પાસવર્ડ"
                            else -> "Incorrect phone number or password"
                        }
                    }
                    exception.message?.contains("network") == true -> {
                        when (selectedLanguage) {
                            "hi" -> "नेटवर्क त्रुटि। कृपया पुनः प्रयास करें"
                            "gu" -> "નેટવર્ક ભૂલ. કૃપા કરીને ફરી પ્રયાસ કરો"
                            else -> "Network error. Please try again"
                        }
                    }
                    else -> {
                        when (selectedLanguage) {
                            "hi" -> "लॉगिन विफल: ${exception.message}"
                            "gu" -> "લૉગિન નિષ્ફળ: ${exception.message}"
                            else -> "Login failed: ${exception.message}"
                        }
                    }
                }
                
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
    }
    
    private fun getRoleText(role: String): String {
        return when (role) {
            "villager" -> when (selectedLanguage) {
                "hi" -> "ग्रामीण"
                "gu" -> "ગ્રામજન"
                else -> "Villager"
            }
            "health_worker" -> when (selectedLanguage) {
                "hi" -> "स्वास्थ्य कार्यकर्ता"
                "gu" -> "આરોગ્ય કાર્યકર"
                else -> "Health Worker"
            }
            "doctor" -> when (selectedLanguage) {
                "hi" -> "डॉक्टर"
                "gu" -> "ડૉક્ટર"
                else -> "Doctor"
            }
            else -> role
        }
    }
}
