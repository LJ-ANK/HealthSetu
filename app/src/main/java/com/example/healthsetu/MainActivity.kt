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
import com.example.healthsetu.firebase.FirebaseManager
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
        
        // Check if user is already logged in
        if (FirebaseManager.getInstance().isUserLoggedIn()) {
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

        // Sync language selection UI with current locale
        syncLanguageUI()
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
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
        
        FirebaseManager.getInstance().auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val userId = authResult.user?.uid
                
                if (userId == null) {
                    signInButton.isEnabled = true
                    signInButton.text = getString(R.string.sign_in)
                    Toast.makeText(this, "Authentication error: User ID not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                
                // Fetch user data from Firestore - try both collections
                val registeredUsersRef = FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
                    .document(userId)
                
                val usersRef = FirebaseManager.getInstance().firestore.collection("users")
                    .document(userId)
                
                // Try registeredUsers collection first
                registeredUsersRef.get()
                    .addOnSuccessListener { document ->
                        if (document.exists()) {
                            handleUserDocument(document, selectedRole, userId)
                        } else {
                            // Try users collection as fallback
                            usersRef.get()
                                .addOnSuccessListener { userDoc ->
                                    if (userDoc.exists()) {
                                        handleUserDocument(userDoc, selectedRole, userId)
                                    } else {
                                        // User authenticated but no profile found in either collection
                                        FirebaseManager.getInstance().auth.signOut()
                                        signInButton.isEnabled = true
                                        signInButton.text = getString(R.string.sign_in)
                                        Toast.makeText(this, "User profile not found. Please register first.", Toast.LENGTH_LONG).show()
                                        
                                        android.util.Log.e("MainActivity", "User authenticated (UID: $userId) but no Firestore document found in any collection")
                                    }
                                }
                                .addOnFailureListener { exception ->
                                    handleLoginError(exception)
                                }
                        }
                    }
                    .addOnFailureListener { exception ->
                        handleLoginError(exception)
                    }
            }
            .addOnFailureListener { exception ->
                signInButton.isEnabled = true
                signInButton.text = getString(R.string.sign_in)
                
                val errorMessage = when {
                    exception.message?.contains("password") == true -> "Incorrect password"
                    exception.message?.contains("user") == true || 
            exception.message?.contains("no user record") == true -> "User not found. Please register first."
                    exception.message?.contains("network") == true -> "Network error. Please check your connection."
                    else -> "Login failed: ${exception.message}"
                }
                
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                android.util.Log.e("MainActivity", "Authentication failed", exception)
            }
    }
    
    private fun handleUserDocument(document: com.google.firebase.firestore.DocumentSnapshot, selectedRole: String, userId: String) {
        val user = document.toObject(User::class.java)
        
        if (user == null) {
            // Document exists but couldn't parse user data
            FirebaseManager.getInstance().auth.signOut()
            signInButton.isEnabled = true
            signInButton.text = getString(R.string.sign_in)
            Toast.makeText(this, "Error loading user profile. Please contact support.", Toast.LENGTH_LONG).show()
            return
        }
        
        if (user.role == selectedRole) {
            // Update last login timestamp
            document.reference.update("lastLogin", com.google.firebase.Timestamp.now())
            
            Toast.makeText(this, "Welcome, ${user.name}!", Toast.LENGTH_SHORT).show()
            
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } else {
            // Sign out the user since role doesn't match
            FirebaseManager.getInstance().auth.signOut()
            signInButton.isEnabled = true
            signInButton.text = getString(R.string.sign_in)
            Toast.makeText(this, "Wrong role selected. Your role is: ${user.role}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun handleLoginError(exception: Exception) {
        signInButton.isEnabled = true
        signInButton.text = getString(R.string.sign_in)
        Toast.makeText(this, "Error loading profile: ${exception.message}", Toast.LENGTH_LONG).show()
        android.util.Log.e("MainActivity", "Error fetching user document", exception)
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
