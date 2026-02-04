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
import com.example.healthsetu.models.User
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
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
    
    // Text views that need to be updated based on language
    private lateinit var welcomeText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var roleLabel: TextView
    private lateinit var registerPrompt: TextView
    
    private var selectedLanguage = "en" // Default: English
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            // Check if user is already logged in
            if (com.example.healthsetu.firebase.FirebaseManager.getInstance().isUserLoggedIn()) {
                // Add a small delay to prevent infinite loops
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    if (!isFinishing && !isDestroyed) {
                        val intent = Intent(this, HomeActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                }, 100)
                return
            }
            
            setContentView(R.layout.activity_main)
            
            // Initialize views
            initializeViews()
            
            // Set up click listeners
            setupClickListeners()
            
            // Set up language selection
            setupLanguageSelection()

            // Sync language selection UI with current locale
            syncLanguageUI()
            
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error in onCreate", e)
            // Try to set content view anyway
            try {
                setContentView(R.layout.activity_main)
                initializeViews()
                setupClickListeners()
                setupLanguageSelection()
                syncLanguageUI()
            } catch (fallbackError: Exception) {
                android.util.Log.e("MainActivity", "Fallback initialization failed", fallbackError)
                Toast.makeText(this, "Error starting app", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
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
    
    private fun getLanguageName(code: String): String {
        return when (code) {
            "en" -> "English"
            "hi" -> "हिंदी"
            "gu" -> "ગુજરાતી"
            else -> "English"
        }
    }
    
    private fun setupClickListeners() {
        // Sign In Button
        signInButton.setOnClickListener {
            handleSignIn()
        }
        
        // Forgot Password
        forgotPassword.setOnClickListener {
            Toast.makeText(this, getString(R.string.toast_forgot_password), Toast.LENGTH_SHORT).show()
        }
        
        // Register Link
        registerLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
        
        // Emergency Button
        val emergencyButton = findViewById<Button>(R.id.emergencyButton)
        emergencyButton.setOnClickListener {
            Toast.makeText(this, getString(R.string.emergency_access), Toast.LENGTH_SHORT).show()
            // TODO: Implement emergency access functionality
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
            phoneInput.error = getString(R.string.error_phone_required)
            phoneInput.requestFocus()
            return
        }
        
        if (phone.length != 10) {
            phoneInput.error = getString(R.string.error_invalid_phone)
            phoneInput.requestFocus()
            return
        }
        
        // Validate PIN
        if (password.isEmpty()) {
            passwordInput.error = "PIN is required"
            passwordInput.requestFocus()
            return
        }
        
        // Show loading state
        signInButton.isEnabled = false
        signInButton.text = getString(R.string.welcome_back)
        
        // Authenticate with Firebase
        val email = "$phone@healthsetu.app"
        
        com.example.healthsetu.firebase.FirebaseManager.getInstance().auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid ?: return@addOnSuccessListener
                
                com.example.healthsetu.firebase.FirebaseManager.getInstance().getCollection(
                    com.example.healthsetu.firebase.FirebaseManager.Collections.REGISTERED_USERS
                )
                    .document(userId)
                    .get()
                    .addOnSuccessListener { document ->
                        if (document.exists()) {
                            val user = document.toObject(User::class.java)
                            
                            if (user?.role == selectedRole) {
                                // Update last login timestamp
                                document.reference.update("lastLogin", com.google.firebase.Timestamp.now())
                                
                                Toast.makeText(this, "Welcome, ${user.name}!", Toast.LENGTH_SHORT).show()
                                
                                val intent = Intent(this, HomeActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            } else {
                                signInButton.isEnabled = true
                                signInButton.text = getString(R.string.sign_in)
                                Toast.makeText(this, "Wrong role selected. Please select: ${user?.role}", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            // Try alternative collection name for backward compatibility
                            com.example.healthsetu.firebase.FirebaseManager.getInstance().getCollection(
                                com.example.healthsetu.firebase.FirebaseManager.Collections.USERS
                            )
                                .document(userId)
                                .get()
                                .addOnSuccessListener { altDocument ->
                                    if (altDocument.exists()) {
                                        val user = altDocument.toObject(User::class.java)
                                        
                                        if (user?.role == selectedRole) {
                                            // Update last login timestamp
                                            altDocument.reference.update("lastLogin", com.google.firebase.Timestamp.now())
                                            
                                            Toast.makeText(this, "Welcome, ${user.name}!", Toast.LENGTH_SHORT).show()
                                            
                                            val intent = Intent(this, HomeActivity::class.java)
                                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                            startActivity(intent)
                                            finish()
                                        } else {
                                            signInButton.isEnabled = true
                                            signInButton.text = getString(R.string.sign_in)
                                            Toast.makeText(this, "Wrong role selected. Please select: ${user?.role}", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        signInButton.isEnabled = true
                                        signInButton.text = getString(R.string.sign_in)
                                        Toast.makeText(this, "User data not found. Please register first.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .addOnFailureListener { exception ->
                                    signInButton.isEnabled = true
                                    signInButton.text = getString(R.string.sign_in)
                                    Toast.makeText(this, "Error: ${exception.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                    .addOnFailureListener { exception ->
                        signInButton.isEnabled = true
                        signInButton.text = getString(R.string.sign_in)
                        Toast.makeText(this, "Error: ${exception.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { exception ->
                signInButton.isEnabled = true
                signInButton.text = getString(R.string.sign_in)
                Toast.makeText(this, "Login failed: ${exception.message}", Toast.LENGTH_LONG).show()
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
