package com.example.healthsetu

import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {
    
    private lateinit var roleGroup: RadioGroup
    private lateinit var phoneInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var signInButton: Button
    private lateinit var forgotPassword: TextView
    private lateinit var registerLink: TextView
    private lateinit var emergencyButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Initialize views
        initializeViews()
        
        // Set up click listeners
        setupClickListeners()
    }
    
    private fun initializeViews() {
        roleGroup = findViewById(R.id.roleGroup)
        phoneInput = findViewById(R.id.phoneInput)
        passwordInput = findViewById(R.id.passwordInput)
        signInButton = findViewById(R.id.signInButton)
        forgotPassword = findViewById(R.id.forgotPassword)
        registerLink = findViewById(R.id.registerLink)
        emergencyButton = findViewById(R.id.emergencyButton)
    }
    
    private fun setupClickListeners() {
        // Sign In Button
        signInButton.setOnClickListener {
            handleSignIn()
        }
        
        // Forgot Password
        forgotPassword.setOnClickListener {
            Toast.makeText(this, "Forgot Password clicked", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to forgot password screen
        }
        
        // Register Link
        registerLink.setOnClickListener {
            Toast.makeText(this, "Register clicked", Toast.LENGTH_SHORT).show()
            // TODO: Navigate to registration screen
        }
        
        // Emergency Button
        emergencyButton.setOnClickListener {
            Toast.makeText(this, "Emergency Access activated", Toast.LENGTH_SHORT).show()
            // TODO: Handle emergency access
        }
    }
    
    private fun handleSignIn() {
        val phone = phoneInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        
        // Get selected role
        val selectedRole = when (roleGroup.checkedRadioButtonId) {
            R.id.roleVillager -> "Villager"
            R.id.roleHealthWorker -> "Health Worker"
            R.id.roleDoctor -> "Doctor"
            else -> "Unknown"
        }
        
        // Validate inputs
        if (phone.isEmpty()) {
            phoneInput.error = "Phone number is required"
            phoneInput.requestFocus()
            return
        }
        
        if (password.isEmpty()) {
            passwordInput.error = "Password is required"
            passwordInput.requestFocus()
            return
        }
        
        // TODO: Implement actual login logic
        Toast.makeText(
            this,
            "Signing in as $selectedRole\nPhone: $phone",
            Toast.LENGTH_LONG
        ).show()
        
        // Here you would typically:
        // 1. Show loading indicator
        // 2. Call authentication API
        // 3. Handle success/error
        // 4. Navigate to dashboard
    }
}
