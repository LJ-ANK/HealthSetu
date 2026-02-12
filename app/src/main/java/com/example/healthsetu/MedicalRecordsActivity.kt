package com.example.healthsetu

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.HealthRecord
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class MedicalRecordsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateView: View
    private lateinit var progressBar: View
    private lateinit var btnExportPdf: ExtendedFloatingActionButton
    private lateinit var adapter: MedicalRecordsAdapter
    private val records = mutableListOf<HealthRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_medical_records)

        initializeViews()
        setupRecyclerView()
        loadMedicalRecords()

        btnExportPdf.setOnClickListener {
            exportRecordsToPdf()
        }
    }

    private fun initializeViews() {
        recyclerView = findViewById(R.id.medicalRecordsRecyclerView)
        emptyStateView = findViewById(R.id.emptyStateView)
        progressBar = findViewById(R.id.progressBar)
        btnExportPdf = findViewById(R.id.btnExportPdf)

        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressed() }
    }

    private fun setupRecyclerView() {
        adapter = MedicalRecordsAdapter(records) { record ->
            // On Item Click - For now, show a toast or open details if implemented
            // Intent to Detailed Record View could go here
            Toast.makeText(this, "Details for visit on ${formatDate(record.visitDate)}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun loadMedicalRecords() {
        val userId = FirebaseManager.getInstance().getCurrentUserId()
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        showLoading(true)
        lifecycleScope.launch {
            try {
                android.util.Log.d("MedicalRecords", "Loading medical records for user: $userId")
                
                val snapshot = FirebaseManager.getInstance()
                    .getCollection("health_records")
                    .whereEqualTo("patientId", userId)
                    .orderBy("visitDate", Query.Direction.DESCENDING)
                    .get()
                    .await()

                android.util.Log.d("MedicalRecords", "Query successful. Documents found: ${snapshot.size()}")
                
                val loadedRecords = snapshot.toObjects(HealthRecord::class.java)
                records.clear()
                records.addAll(loadedRecords)

                android.util.Log.d("MedicalRecords", "Loaded ${records.size} medical records")
                
                withContext(Dispatchers.Main) {
                    updateUI()
                }
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                android.util.Log.e("MedicalRecords", "Firestore error loading records", e)
                withContext(Dispatchers.Main) {
                    showErrorDialog(
                        "Failed to load medical records",
                        "Firestore error: ${e.message}\n\nPlease check your internet connection and try again.",
                        canRetry = true
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("MedicalRecords", "Error loading records", e)
                withContext(Dispatchers.Main) {
                    showErrorDialog(
                        "Failed to load medical records",
                        "Error: ${e.message ?: "Unknown error occurred"}\n\nPlease try again.",
                        canRetry = true
                    )
                }
            } finally {
                showLoading(false)
            }
        }
    }
    
    private fun showErrorDialog(title: String, message: String, canRetry: Boolean) {
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
        
        if (canRetry) {
            builder.setPositiveButton("Retry") { _, _ ->
                loadMedicalRecords()
            }
        }
        
        builder.show()
    }

    private fun updateUI() {
        if (records.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyStateView.visibility = View.VISIBLE
            btnExportPdf.visibility = View.GONE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyStateView.visibility = View.GONE
            btnExportPdf.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isLoading) View.GONE else (if (records.isNotEmpty()) View.VISIBLE else View.GONE)
    }

    private fun exportRecordsToPdf() {
        if (records.isEmpty()) return

        showLoading(true)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val pdfFile = generatePdf()
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    showPdfGeneratedDialog(pdfFile)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    Toast.makeText(this@MedicalRecordsActivity, "Failed to generate PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun generatePdf(): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        // Title
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = ContextCompat.getColor(this, R.color.primary)
        canvas.drawText("Medical History Report", 50f, 60f, paint)

        // Subtitle / Date
        paint.textSize = 14f
        paint.typeface = Typeface.DEFAULT
        paint.color = ContextCompat.getColor(this, R.color.text_secondary)
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val today = dateFormat.format(java.util.Date())
        canvas.drawText("Generated on: $today", 50f, 85f, paint)

        // Divider
        paint.strokeWidth = 2f
        paint.color = ContextCompat.getColor(this, R.color.divider_color)
        canvas.drawLine(50f, 100f, 545f, 100f, paint)

        // Content
        var yPosition = 140f
        paint.color = ContextCompat.getColor(this, R.color.text_primary)
        
        records.forEach { record ->
            // Check if page is full (simple check)
            if (yPosition > 750f) {
                pdfDocument.finishPage(page)
                // Start new page logic would go here for multi-page support
                // For simplicity, we limit to one page or just cutoff in this basic version
                return@forEach 
            }

            paint.textSize = 16f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val dateStr = formatDate(record.visitDate)
            canvas.drawText("Date: $dateStr", 50f, yPosition, paint)

            paint.textSize = 14f
            paint.typeface = Typeface.DEFAULT
            val doctor = if (record.healthWorkerName.isNotBlank()) "Dr. ${record.healthWorkerName}" else "Unknown Doctor"
            canvas.drawText(doctor, 300f, yPosition, paint)
            
            yPosition += 25f
            
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val diagnosis = if (record.diagnosis.isNotBlank()) "Diagnosis: ${record.diagnosis}" else "Diagnosis: Not specified"
            canvas.drawText(diagnosis, 50f, yPosition, paint)
            
            yPosition += 40f
            
            // Small separator between records
            paint.strokeWidth = 1f
            paint.color = ContextCompat.getColor(this, R.color.divider_color)
            canvas.drawLine(50f, yPosition - 15f, 545f, yPosition - 15f, paint)
            paint.color = ContextCompat.getColor(this, R.color.text_primary) // Reset color
        }

        pdfDocument.finishPage(page)

        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val fileName = "MedicalHistory_${System.currentTimeMillis()}.pdf"
        val file = File(downloadsDir, fileName)

        pdfDocument.writeTo(FileOutputStream(file))
        pdfDocument.close()

        return file
    }

    private fun showPdfGeneratedDialog(file: File) {
        MaterialAlertDialogBuilder(this)
            .setTitle("PDF Generated")
            .setMessage("Medical history saved to Downloads:\n${file.name}")
            .setPositiveButton("Open") { _, _ ->
                openPdf(file)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openPdf(file: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No PDF viewer found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatDate(timestamp: Timestamp?): String {
        return if (timestamp != null) {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(timestamp.toDate())
        } else {
            "Unknown Date"
        }
    }

    // Adapter Class
    class MedicalRecordsAdapter(
        private val records: List<HealthRecord>,
        private val onClick: (HealthRecord) -> Unit
    ) : RecyclerView.Adapter<MedicalRecordsAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val dateText: TextView = view.findViewById(R.id.recordDate)
            val diagnosisText: TextView = view.findViewById(R.id.recordDiagnosis)
            val doctorText: TextView = view.findViewById(R.id.doctorName)
            val typeChip: Chip = view.findViewById(R.id.recordTypeChip)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_medical_record, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val record = records[position]
            
            holder.dateText.text = if (record.visitDate != null) {
                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(record.visitDate.toDate())
            } else "N/A"
            
            holder.diagnosisText.text = record.diagnosis.ifBlank { "Consultation" }
            holder.doctorText.text = record.healthWorkerName.ifBlank { "Health Worker" }
            
            // Set type based on data
            holder.typeChip.text = if (record.prescriptions.isNotEmpty()) "Prescription" else "Consultation"
            
            holder.itemView.setOnClickListener { onClick(record) }
        }

        override fun getItemCount() = records.size
    }
}
