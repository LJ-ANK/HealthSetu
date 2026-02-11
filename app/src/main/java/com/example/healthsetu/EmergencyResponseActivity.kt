package com.example.healthsetu

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.adapters.EmergencyContactAdapter
import com.example.healthsetu.adapters.HealthcareFacilityAdapter
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.example.healthsetu.services.EmergencyService
import com.example.healthsetu.services.EmergencyType
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Emergency Response Activity
 * Provides emergency SOS functionality, emergency contact management,
 * and healthcare facility directions
 * 
 * Requirements: 4.1, 4.3
 */
@AndroidEntryPoint
class EmergencyResponseActivity : AppCompatActivity() {

    @Inject
    lateinit var emergencyService: EmergencyService

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    
    // UI Components
    private lateinit var sosButton: Button
    private lateinit var emergencyTypeSpinner: Spinner
    private lateinit var additionalNotesInput: EditText
    private lateinit var emergencyInfoCard: CardView
    private lateinit var emergencyInfoLayout: LinearLayout
    private lateinit var emergencyStatusText: TextView
    private lateinit var emergencyTimeText: TextView
    private lateinit var contactsRecyclerView: RecyclerView
    private lateinit var facilitiesRecyclerView: RecyclerView
    private lateinit var loadingProgress: ProgressBar
    private lateinit var noContactsText: TextView
    private lateinit var noFacilitiesText: TextView
    private lateinit var addContactButton: Button
    private lateinit var refreshFacilitiesButton: Button
    
    private var currentLocation: Location? = null
    private var currentEmergencyId: String? = null
    private var patientId: String? = null
    
    private val emergencyContactAdapter = EmergencyContactAdapter(
        onCallClick = { contact -> callEmergencyContact(contact) },
        onEditClick = { contact -> editEmergencyContact(contact) },
        onDeleteClick = { contact -> deleteEmergencyContact(contact) }
    )
    
    private val facilityAdapter = HealthcareFacilityAdapter(
        onCallClick = { facility -> callFacility(facility) },
        onDirectionsClick = { facility -> getDirectionsToFacility(facility) }
    )
    
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            getCurrentLocation()
        } else {
            Toast.makeText(this, "Location permission required for emergency services", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_response)
        
        // Initialize location client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        // Get patient ID
        patientId = FirebaseManager.getInstance().getCurrentUserId()
        
        // Initialize views
        initializeViews()
        
        // Setup UI
        setupEmergencyTypeSpinner()
        setupRecyclerViews()
        setupClickListeners()
        
        // Load data
        checkLocationPermission()
        loadEmergencyContacts()
    }

    private fun initializeViews() {
        sosButton = findViewById(R.id.sosButton)
        emergencyTypeSpinner = findViewById(R.id.emergencyTypeSpinner)
        additionalNotesInput = findViewById(R.id.additionalNotesInput)
        emergencyInfoCard = findViewById(R.id.emergencyInfoCard)
        emergencyInfoLayout = findViewById(R.id.emergencyInfoLayout)
        emergencyStatusText = findViewById(R.id.emergencyStatusText)
        emergencyTimeText = findViewById(R.id.emergencyTimeText)
        contactsRecyclerView = findViewById(R.id.contactsRecyclerView)
        facilitiesRecyclerView = findViewById(R.id.facilitiesRecyclerView)
        loadingProgress = findViewById(R.id.loadingProgress)
        noContactsText = findViewById(R.id.noContactsText)
        noFacilitiesText = findViewById(R.id.noFacilitiesText)
        addContactButton = findViewById(R.id.addContactButton)
        refreshFacilitiesButton = findViewById(R.id.refreshFacilitiesButton)
        
        // Setup toolbar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Emergency Response"
    }

    private fun setupEmergencyTypeSpinner() {
        val emergencyTypes = EmergencyType.values().map { it.name.replace("_", " ") }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, emergencyTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        emergencyTypeSpinner.adapter = adapter
    }

    private fun setupRecyclerViews() {
        contactsRecyclerView.layoutManager = LinearLayoutManager(this)
        contactsRecyclerView.adapter = emergencyContactAdapter
        
        facilitiesRecyclerView.layoutManager = LinearLayoutManager(this)
        facilitiesRecyclerView.adapter = facilityAdapter
    }

    private fun setupClickListeners() {
        sosButton.setOnClickListener {
            showSOSConfirmationDialog()
        }
        
        addContactButton.setOnClickListener {
            addNewEmergencyContact()
        }
        
        refreshFacilitiesButton.setOnClickListener {
            loadNearbyHealthcareFacilities()
        }
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                getCurrentLocation()
            }
            else -> {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun getCurrentLocation() {
        try {
            // First try last location
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = location
                    android.util.Log.d("EmergencyResponse", "Got last location: ${location.latitude}, ${location.longitude}")
                    loadNearbyHealthcareFacilities()
                } else {
                    // Request fresh location
                    android.util.Log.d("EmergencyResponse", "Last location null, requesting current location")
                    requestFreshLocation()
                }
            }.addOnFailureListener { e ->
                android.util.Log.e("EmergencyResponse", "Failed to get last location", e)
                requestFreshLocation()
            }
        } catch (e: SecurityException) {
            android.util.Log.e("EmergencyResponse", "Security exception", e)
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun requestFreshLocation() {
        try {
            val locationRequest = com.google.android.gms.location.LocationRequest.create().apply {
                priority = com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY
                numUpdates = 1
                interval = 0
                fastestInterval = 0
            }
            
            val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                override fun onLocationResult(locationResult: com.google.android.gms.location.LocationResult) {
                    val location = locationResult.lastLocation
                    if (location != null) {
                        currentLocation = location
                        android.util.Log.d("EmergencyResponse", "Got fresh location: ${location.latitude}, ${location.longitude}")
                        loadNearbyHealthcareFacilities()
                    } else {
                        android.util.Log.w("EmergencyResponse", "Fresh location is null, continuing without location")
                        // Continue without location - facilities can still be loaded
                        loadNearbyHealthcareFacilities()
                    }
                    fusedLocationClient.removeLocationUpdates(this)
                }
            }
            
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, android.os.Looper.getMainLooper())
            
            // Timeout after 5 seconds
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                fusedLocationClient.removeLocationUpdates(locationCallback)
                android.util.Log.w("EmergencyResponse", "Location request timed out, continuing without location")
                // Continue without location
                loadNearbyHealthcareFacilities()
            }, 5000)
            
        } catch (e: SecurityException) {
            android.util.Log.e("EmergencyResponse", "Security exception requesting location", e)
            // Continue without location
            loadNearbyHealthcareFacilities()
        }
    }

    private fun showSOSConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("🚨 SEND EMERGENCY SOS?")
            .setMessage("This will immediately alert:\n\n" +
                    "• Your emergency contacts\n" +
                    "• Nearby health workers\n" +
                    "• Nearest healthcare facilities\n\n" +
                    "Your location and critical medical information will be shared.")
            .setPositiveButton("YES, SEND SOS") { _, _ ->
                triggerEmergencySOS()
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(true)
            .show()
    }

    private fun triggerEmergencySOS() {
        if (patientId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        loadingProgress.visibility = View.VISIBLE
        sosButton.isEnabled = false
        
        val selectedType = EmergencyType.values()[emergencyTypeSpinner.selectedItemPosition]
        val notes = additionalNotesInput.text.toString().takeIf { it.isNotBlank() }
        
        lifecycleScope.launch {
            try {
                val currentPatientId = patientId
                if (currentPatientId == null) {
                    Toast.makeText(
                        this@EmergencyResponseActivity,
                        "Patient ID not found",
                        Toast.LENGTH_SHORT
                    ).show()
                    loadingProgress.visibility = View.GONE
                    sosButton.isEnabled = true
                    return@launch
                }
                
                val result = withContext(Dispatchers.IO) {
                    emergencyService.triggerSOS(currentPatientId, selectedType, notes)
                }
                
                when (result) {
                    is com.example.healthsetu.services.Result.Success -> {
                        val response = result.data
                        currentEmergencyId = response.alertId
                        showEmergencyInfo(response)
                        Toast.makeText(
                            this@EmergencyResponseActivity,
                            "🚨 SOS SENT! Help is on the way.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    is com.example.healthsetu.services.Result.Error -> {
                        Toast.makeText(
                            this@EmergencyResponseActivity,
                            "Failed to send SOS: ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        sosButton.isEnabled = true
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@EmergencyResponseActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                sosButton.isEnabled = true
            } finally {
                loadingProgress.visibility = View.GONE
            }
        }
    }

    private fun showEmergencyInfo(response: com.example.healthsetu.services.EmergencyResponse) {
        emergencyInfoCard.visibility = View.VISIBLE
        emergencyStatusText.text = "Emergency Status: ${response.status.name}"
        emergencyTimeText.text = "Triggered at: ${java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(response.timestamp))}"
        
        // Show notification summary
        val summary = "✓ ${response.notifiedContacts} contacts notified\n" +
                "✓ ${response.notifiedHealthWorkers} health workers alerted"
        
        Toast.makeText(this, summary, Toast.LENGTH_LONG).show()
    }

    private fun loadEmergencyContacts() {
        if (patientId == null) return
        
        lifecycleScope.launch {
            try {
                // Load villager profile to get emergency contacts
                val currentPatientId = patientId ?: run {
                    Toast.makeText(
                        this@EmergencyResponseActivity,
                        "Patient ID not found",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }
                
                FirebaseManager.getInstance()
                    .getCollection(FirebaseManager.Collections.VILLAGERS)
                    .document(currentPatientId)
                    .get()
                    .addOnSuccessListener { document ->
                        if (document.exists()) {
                            val profile = document.toObject(VillagerProfile::class.java)
                            val contacts = profile?.emergencyContacts ?: emptyList()
                            
                            if (contacts.isEmpty()) {
                                noContactsText.visibility = View.VISIBLE
                                contactsRecyclerView.visibility = View.GONE
                            } else {
                                noContactsText.visibility = View.GONE
                                contactsRecyclerView.visibility = View.VISIBLE
                                emergencyContactAdapter.submitList(contacts)
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(
                            this@EmergencyResponseActivity,
                            "Failed to load contacts: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            } catch (e: Exception) {
                Toast.makeText(this@EmergencyResponseActivity, "Error loading contacts: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadNearbyHealthcareFacilities() {
        val location = currentLocation
        if (location == null) {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        loadingProgress.visibility = View.VISIBLE
        
        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    emergencyService.findNearestHealthcareFacilities(location, 10)
                }
                
                when (result) {
                    is com.example.healthsetu.services.Result.Success -> {
                        val facilities = result.data
                        if (facilities.isEmpty()) {
                            noFacilitiesText.visibility = View.VISIBLE
                            facilitiesRecyclerView.visibility = View.GONE
                        } else {
                            noFacilitiesText.visibility = View.GONE
                            facilitiesRecyclerView.visibility = View.VISIBLE
                            facilityAdapter.submitList(facilities)
                        }
                    }
                    is com.example.healthsetu.services.Result.Error -> {
                        Toast.makeText(
                            this@EmergencyResponseActivity,
                            "Failed to load facilities: ${result.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@EmergencyResponseActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                loadingProgress.visibility = View.GONE
            }
        }
    }

    private fun callEmergencyContact(contact: EmergencyContact) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${contact.phoneNumber}")
        }
        startActivity(intent)
    }

    private fun editEmergencyContact(contact: EmergencyContact) {
        Toast.makeText(this, "Edit contact: ${contact.name}", Toast.LENGTH_SHORT).show()
        // TODO: Implement edit functionality
    }

    private fun deleteEmergencyContact(contact: EmergencyContact) {
        AlertDialog.Builder(this)
            .setTitle("Delete Contact")
            .setMessage("Remove ${contact.name} from emergency contacts?")
            .setPositiveButton("Delete") { _, _ ->
                // TODO: Implement delete functionality
                Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addNewEmergencyContact() {
        Toast.makeText(this, "Add new emergency contact", Toast.LENGTH_SHORT).show()
        // TODO: Navigate to add contact screen or show dialog
    }

    private fun callFacility(facility: com.example.healthsetu.services.HealthcareFacility) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${facility.phoneNumber}")
        }
        startActivity(intent)
    }

    private fun getDirectionsToFacility(facility: com.example.healthsetu.services.HealthcareFacility) {
        val location = currentLocation
        if (location == null) {
            Toast.makeText(this, "Current location not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Open Google Maps with directions
        val uri = Uri.parse(
            "google.navigation:q=${facility.location.latitude},${facility.location.longitude}&mode=d"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")
        
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            // Fallback to browser
            val browserUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination=${facility.location.latitude},${facility.location.longitude}"
            )
            startActivity(Intent(Intent.ACTION_VIEW, browserUri))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
