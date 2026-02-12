package com.example.healthsetu

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.User
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Locale

class ProfileActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var profileInitial: TextView
    private lateinit var profileName: TextView
    private lateinit var profileRole: TextView
    
    private lateinit var nameEditText: TextInputEditText
    private lateinit var phoneEditText: TextInputEditText
    private lateinit var emailEditText: TextInputEditText
    private lateinit var languageDropdown: AutoCompleteTextView
    private lateinit var villageEditText: TextInputEditText
    private lateinit var hospitalEditText: TextInputEditText
    private lateinit var districtEditText: TextInputEditText
    private lateinit var stateEditText: TextInputEditText
    private lateinit var abhaNumberEditText: TextInputEditText
    
    private lateinit var nameInputLayout: TextInputLayout
    private lateinit var phoneInputLayout: TextInputLayout
    private lateinit var emailInputLayout: TextInputLayout
    private lateinit var languageInputLayout: TextInputLayout
    private lateinit var villageInputLayout: TextInputLayout
    private lateinit var hospitalInputLayout: TextInputLayout
    private lateinit var districtInputLayout: TextInputLayout
    private lateinit var stateInputLayout: TextInputLayout
    private lateinit var abhaNumberInputLayout: TextInputLayout
    
    private lateinit var locationCard: CardView
    private lateinit var createdAtText: TextView
    private lateinit var lastLoginText: TextView
    private lateinit var accountStatusText: TextView
    private lateinit var progressBar: ProgressBar
    
    private var currentUser: User? = null
    private var isEditMode = false
    private var editMenuItem: MenuItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        
        initializeViews()
        setupToolbar()
        setupLanguageDropdown()
        loadUserProfile()
    }

    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        profileInitial = findViewById(R.id.profileInitial)
        profileName = findViewById(R.id.profileName)
        profileRole = findViewById(R.id.profileRole)
        
        nameEditText = findViewById(R.id.nameEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        emailEditText = findViewById(R.id.emailEditText)
        languageDropdown = findViewById(R.id.languageDropdown)
        villageEditText = findViewById(R.id.villageEditText)
        hospitalEditText = findViewById(R.id.hospitalEditText)
        districtEditText = findViewById(R.id.districtEditText)
        stateEditText = findViewById(R.id.stateEditText)
        abhaNumberEditText = findViewById(R.id.abhaNumberEditText)
        
        nameInputLayout = findViewById(R.id.nameInputLayout)
        phoneInputLayout = findViewById(R.id.phoneInputLayout)
        emailInputLayout = findViewById(R.id.emailInputLayout)
        languageInputLayout = findViewById(R.id.languageInputLayout)
        villageInputLayout = findViewById(R.id.villageInputLayout)
        hospitalInputLayout = findViewById(R.id.hospitalInputLayout)
        districtInputLayout = findViewById(R.id.districtInputLayout)
        stateInputLayout = findViewById(R.id.stateInputLayout)
        abhaNumberInputLayout = findViewById(R.id.abhaNumberInputLayout)
        
        locationCard = findViewById(R.id.locationCard)
        createdAtText = findViewById(R.id.createdAtText)
        lastLoginText = findViewById(R.id.lastLoginText)
        accountStatusText = findViewById(R.id.accountStatusText)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        toolbar.setNavigationOnClickListener {
            if (isEditMode) {
                showDiscardChangesDialog()
            } else {
                finish()
            }
        }
    }

    private fun setupLanguageDropdown() {
        val languages = arrayOf("English", "हिंदी (Hindi)", "ગુજરાતી (Gujarati)")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, languages)
        languageDropdown.setAdapter(adapter)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_profile, menu)
        editMenuItem = menu?.findItem(R.id.action_edit)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_edit -> {
                toggleEditMode()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadUserProfile() {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        
        if (userId == null) {
            Toast.makeText(this, "User session expired", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        progressBar.visibility = android.view.View.VISIBLE
        
        // Try registeredUsers collection first
        val registeredUsersRef = FirebaseManager.getInstance()
            .getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
        
        registeredUsersRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    if (currentUser != null) {
                        runOnUiThread {
                            progressBar.visibility = android.view.View.GONE
                            displayUserProfile(currentUser!!)
                        }
                    } else {
                        tryLoadFromUsersCollection(userId)
                    }
                } else {
                    tryLoadFromUsersCollection(userId)
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("ProfileActivity", "Failed to load profile", exception)
                tryLoadFromUsersCollection(userId)
            }
    }

    private fun tryLoadFromUsersCollection(userId: String) {
        val usersRef = FirebaseManager.getInstance().firestore.collection("users")
            .document(userId)
        
        usersRef.get()
            .addOnSuccessListener { document ->
                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    
                    if (document.exists()) {
                        currentUser = document.toObject(User::class.java)
                        if (currentUser != null) {
                            displayUserProfile(currentUser!!)
                        } else {
                            showLoadError()
                        }
                    } else {
                        showLoadError()
                    }
                }
            }
            .addOnFailureListener { exception ->
                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    android.util.Log.e("ProfileActivity", "Failed to load from users collection", exception)
                    showLoadError()
                }
            }
    }

    private fun showLoadError() {
        AlertDialog.Builder(this)
            .setTitle("Failed to Load Profile")
            .setMessage("Unable to load your profile data. Would you like to retry?")
            .setPositiveButton("Retry") { _, _ ->
                loadUserProfile()
            }
            .setNegativeButton("Cancel") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun displayUserProfile(user: User) {
        // Set profile initial (first letter of name)
        val initial = user.name.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        profileInitial.text = initial
        
        // Set header info
        profileName.text = user.name
        profileRole.text = when (user.role) {
            "villager" -> getString(R.string.role_villager)
            "health_worker" -> getString(R.string.role_health_worker).replace("\n", " ")
            "doctor" -> getString(R.string.role_doctor)
            else -> user.role.replaceFirstChar { it.uppercase() }
        }
        
        // Set editable fields
        nameEditText.setText(user.name)
        phoneEditText.setText(user.phone)
        emailEditText.setText(user.email ?: "")
        
        // Set language
        val languageText = when (user.language) {
            "en" -> "English"
            "hi" -> "हिंदी (Hindi)"
            "gu" -> "ગુજરાતી (Gujarati)"
            else -> "English"
        }
        languageDropdown.setText(languageText, false)
        
        // Set location fields
        villageEditText.setText(user.village ?: "")
        hospitalEditText.setText(user.hospital ?: "")
        districtEditText.setText(user.district ?: "")
        stateEditText.setText(user.state ?: "")
        
        // Set ABHA number (Note: User model doesn't have ABHA, this would need to be fetched from villager profile)
        // For now, leave empty - full implementation requires loading villager profile
        abhaNumberEditText.setText("")
        
        // Show/hide hospital field based on role
        if (user.role == "health_worker" || user.role == "doctor") {
            hospitalInputLayout.visibility = android.view.View.VISIBLE
            villageInputLayout.visibility = android.view.View.GONE
        } else {
            hospitalInputLayout.visibility = android.view.View.GONE
            villageInputLayout.visibility = android.view.View.VISIBLE
        }
        
        // Set system info
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        createdAtText.text = user.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "N/A"
        lastLoginText.text = user.lastLogin?.toDate()?.let { dateFormat.format(it) } ?: "N/A"
        accountStatusText.text = if (user.isActive) "Active" else "Inactive"
        accountStatusText.setTextColor(
            if (user.isActive) 
                resources.getColor(android.R.color.holo_green_dark, null)
            else 
                resources.getColor(android.R.color.holo_red_dark, null)
        )
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode
        
        if (isEditMode) {
            // Switch to edit mode
            editMenuItem?.setIcon(R.drawable.ic_check_circle)
            editMenuItem?.title = "Save"
            enableEditMode(true)
        } else {
            // Save changes
            saveProfileChanges()
        }
    }

    private fun enableEditMode(enabled: Boolean) {
        nameEditText.isEnabled = enabled
        phoneEditText.isEnabled = enabled
        emailEditText.isEnabled = enabled
        languageDropdown.isEnabled = enabled
        villageEditText.isEnabled = enabled
        hospitalEditText.isEnabled = enabled
        districtEditText.isEnabled = enabled
        stateEditText.isEnabled = enabled
        abhaNumberEditText.isEnabled = enabled
    }

    private fun saveProfileChanges() {
        // Validate inputs
        val name = nameEditText.text.toString().trim()
        val phone = phoneEditText.text.toString().trim()
        val email = emailEditText.text.toString().trim()
        
        if (name.isEmpty()) {
            nameInputLayout.error = "Name cannot be empty"
            return
        }
        
        if (phone.isEmpty()) {
            phoneInputLayout.error = "Phone number cannot be empty"
            return
        }
        
        if (phone.length != 10 || !phone.all { it.isDigit() }) {
            phoneInputLayout.error = "Please enter a valid 10-digit phone number"
            return
        }
        
        if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.error = "Please enter a valid email address"
            return
        }
        
        // Validate ABHA number if provided
        val abhaNumber = abhaNumberEditText.text.toString().trim()
        if (abhaNumber.isNotEmpty() && !abhaNumber.matches(Regex("^[0-9]{2}-[0-9]{4}-[0-9]{4}-[0-9]{4}$"))) {
            abhaNumberInputLayout.error = "ABHA number must be in format XX-XXXX-XXXX-XXXX"
            return
        }
        
        // Clear errors
        nameInputLayout.error = null
        phoneInputLayout.error = null
        emailInputLayout.error = null
        abhaNumberInputLayout.error = null
        
        // Prepare updates
        val languageCode = when (languageDropdown.text.toString()) {
            "हिंदी (Hindi)" -> "hi"
            "ગુજરાતી (Gujarati)" -> "gu"
            else -> "en"
        }
        
        val updates = hashMapOf<String, Any>(
            "name" to name,
            "phone" to phone,
            "language" to languageCode
        )
        
        if (email.isNotEmpty()) {
            updates["email"] = email
        }
        
        // Add location fields
        val village = villageEditText.text.toString().trim()
        val hospital = hospitalEditText.text.toString().trim()
        val district = districtEditText.text.toString().trim()
        val state = stateEditText.text.toString().trim()
        
        if (village.isNotEmpty()) updates["village"] = village
        if (hospital.isNotEmpty()) updates["hospital"] = hospital
        if (district.isNotEmpty()) updates["district"] = district
        if (state.isNotEmpty()) updates["state"] = state
        
        // Save to Firestore
        progressBar.visibility = android.view.View.VISIBLE
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return
        
        val registeredUsersRef = FirebaseManager.getInstance()
            .getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
        
        registeredUsersRef.update(updates)
            .addOnSuccessListener {
                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    
                    // Update current user object
                    currentUser = currentUser?.copy(
                        name = name,
                        phone = phone,
                        email = if (email.isNotEmpty()) email else null,
                        language = languageCode,
                        village = if (village.isNotEmpty()) village else null,
                        hospital = if (hospital.isNotEmpty()) hospital else null,
                        district = if (district.isNotEmpty()) district else null,
                        state = if (state.isNotEmpty()) state else null
                    )
                    
                    // Update display
                    currentUser?.let { displayUserProfile(it) }
                    
                    // Switch back to view mode
                    isEditMode = false
                    editMenuItem?.setIcon(R.drawable.ic_arrow_back)
                    editMenuItem?.title = "Edit"
                    enableEditMode(false)
                    
                    // Show success dialog
                    AlertDialog.Builder(this)
                        .setTitle("Success")
                        .setMessage("Your profile has been updated successfully!")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
            .addOnFailureListener { exception ->
                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    android.util.Log.e("ProfileActivity", "Failed to update profile", exception)
                    
                    AlertDialog.Builder(this)
                        .setTitle("Update Failed")
                        .setMessage("Failed to update profile: ${exception.message}\n\nWould you like to retry?")
                        .setPositiveButton("Retry") { _, _ ->
                            saveProfileChanges()
                        }
                        .setNegativeButton("Cancel") { _, _ ->
                            // Revert to view mode
                            isEditMode = false
                            editMenuItem?.setIcon(R.drawable.ic_arrow_back)
                            editMenuItem?.title = "Edit"
                            enableEditMode(false)
                            currentUser?.let { displayUserProfile(it) }
                        }
                        .show()
                }
            }
    }

    private fun showDiscardChangesDialog() {
        AlertDialog.Builder(this)
            .setTitle("Discard Changes?")
            .setMessage("You have unsaved changes. Do you want to discard them?")
            .setPositiveButton("Discard") { _, _ ->
                isEditMode = false
                editMenuItem?.setIcon(R.drawable.ic_arrow_back)
                editMenuItem?.title = "Edit"
                enableEditMode(false)
                currentUser?.let { displayUserProfile(it) }
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onBackPressed() {
        if (isEditMode) {
            showDiscardChangesDialog()
        } else {
            super.onBackPressed()
        }
    }
}
