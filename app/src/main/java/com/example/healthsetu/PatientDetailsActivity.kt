package com.example.healthsetu

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Patient Details Activity - Placeholder
 * Shows detailed patient information and medical history
 */
class PatientDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Create a simple layout programmatically for now
        val textView = TextView(this)
        textView.text = "Patient Details\n\nPatient ID: ${intent.getStringExtra("patient_id")}\n\nThis is a placeholder activity that will be implemented in future tasks."
        textView.textSize = 16f
        textView.setPadding(32, 32, 32, 32)
        
        setContentView(textView)
        
        // Setup toolbar
        supportActionBar?.title = "Patient Details"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}