package com.example.healthsetu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.VaccinationCertificate
import com.example.healthsetu.services.VaccinationTrackingService
import com.example.healthsetu.utils.VaccinationCertificateGenerator
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Vaccination Certificate Activity
 * Displays vaccination certificate using WebView with sharing capabilities
 * Requirements: 9.3
 */
@AndroidEntryPoint
class VaccinationCertificateActivity : AppCompatActivity() {

    @Inject
    lateinit var vaccinationService: VaccinationTrackingService

    @Inject
    lateinit var certificateGenerator: VaccinationCertificateGenerator

    // UI Components
    private lateinit var certificateWebView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateText: TextView
    private lateinit var btnShareCertificate: MaterialButton
    private lateinit var btnDownloadPDF: MaterialButton
    private lateinit var btnRefresh: MaterialButton

    // Data
    private var patientId: String = ""
    private var patientName: String = ""
    private var certificate: VaccinationCertificate? = null
    private var certificateHtml: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vaccination_certificate)

        // Get patient information from intent
        patientId = intent.getStringExtra("patient_id") ?: ""
        patientName = intent.getStringExtra("patient_name") ?: ""

        initializeViews()
        setupWebView()
        setupClickListeners()
        loadCertificate()

        // Setup toolbar
        supportActionBar?.title = "Vaccination Certificate"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun initializeViews() {
        certificateWebView = findViewById(R.id.certificateWebView)
        progressBar = findViewById(R.id.progressBar)
        emptyStateText = findViewById(R.id.emptyStateText)
        btnShareCertificate = findViewById(R.id.btnShareCertificate)
        btnDownloadPDF = findViewById(R.id.btnDownloadPDF)
        btnRefresh = findViewById(R.id.btnRefresh)
    }

    private fun setupWebView() {
        certificateWebView.apply {
            settings.javaScriptEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    showLoading(false)
                }
            }
        }
    }

    private fun setupClickListeners() {
        btnShareCertificate.setOnClickListener {
            shareCertificate()
        }

        btnDownloadPDF.setOnClickListener {
            downloadCertificatePDF()
        }

        btnRefresh.setOnClickListener {
            loadCertificate()
        }
    }

    private fun loadCertificate() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                // Generate or retrieve vaccination certificate
                val result = vaccinationService.generateVaccinationCertificate(
                    patientId = patientId,
                    issuedBy = "hw_current", // TODO: Get from auth
                    issuedByName = "Current Health Worker", // TODO: Get from auth
                    healthFacility = "Primary Health Center" // TODO: Get from user profile
                )

                result.onSuccess { cert ->
                    certificate = cert
                    displayCertificate(cert)
                }.onFailure { error ->
                    showEmptyState("Failed to load certificate: ${error.message}")
                }
            } catch (e: Exception) {
                showEmptyState("Error loading certificate: ${e.message}")
            }
        }
    }

    private fun displayCertificate(certificate: VaccinationCertificate) {
        lifecycleScope.launch {
            try {
                // Generate HTML for certificate
                certificateHtml = certificateGenerator.generateCertificateHtml(certificate)
                
                // Load HTML into WebView
                certificateHtml?.let { html ->
                    certificateWebView.loadDataWithBaseURL(
                        null,
                        html,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    
                    // Show WebView and action buttons
                    certificateWebView.visibility = View.VISIBLE
                    emptyStateText.visibility = View.GONE
                    btnShareCertificate.visibility = View.VISIBLE
                } ?: run {
                    showEmptyState("Failed to generate certificate HTML")
                }
                btnDownloadPDF.visibility = View.VISIBLE

            } catch (e: Exception) {
                showEmptyState("Error displaying certificate: ${e.message}")
            }
        }
    }

    private fun shareCertificate() {
        certificate?.let { cert ->
            val shareText = buildString {
                append("Vaccination Certificate\n")
                append("Patient: ${cert.patientName}\n")
                append("Certificate No: ${cert.certificateNumber}\n")
                append("Issued by: ${cert.issuedByName}\n")
                append("Facility: ${cert.healthFacility}\n")
                append("\nVaccinations:\n")
                cert.vaccinationRecords.forEach { record ->
                    append("- ${record.vaccineName}\n")
                }
            }

            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Vaccination Certificate - ${cert.patientName}")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }

            startActivity(Intent.createChooser(shareIntent, "Share Certificate"))
        } ?: run {
            Toast.makeText(this, "No certificate to share", Toast.LENGTH_SHORT).show()
        }
    }

    private fun downloadCertificatePDF() {
        showLoading(true)

        lifecycleScope.launch {
            try {
                certificate?.let { cert ->
                    // Generate PDF
                    val pdfResult = certificateGenerator.generateCertificatePdf(cert)
                    
                    pdfResult.onSuccess { pdfFile ->
                        Toast.makeText(
                            this@VaccinationCertificateActivity,
                            "Certificate saved to: ${pdfFile.absolutePath}",
                            Toast.LENGTH_LONG
                        ).show()

                        // Share PDF file
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, android.net.Uri.fromFile(pdfFile))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(shareIntent, "Share Certificate PDF"))
                    }.onFailure { error ->
                        Toast.makeText(
                            this@VaccinationCertificateActivity,
                            "Failed to generate PDF: ${error.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } ?: run {
                    Toast.makeText(
                        this@VaccinationCertificateActivity,
                        "No certificate to download",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@VaccinationCertificateActivity,
                    "Error generating PDF: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showEmptyState(message: String) {
        showLoading(false)
        certificateWebView.visibility = View.GONE
        emptyStateText.visibility = View.VISIBLE
        emptyStateText.text = message
        btnShareCertificate.visibility = View.GONE
        btnDownloadPDF.visibility = View.GONE
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
