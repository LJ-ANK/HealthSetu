package com.example.healthsetu.utils

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility class for generating vaccination certificates
 * Handles certificate creation, validation, and digital signature generation
 */
object VaccinationCertificateGenerator {
    
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val certificateNumberFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    
    /**
     * Generates a vaccination certificate for a patient
     */
    fun generateCertificate(
        patientId: String,
        patientName: String,
        dateOfBirth: Timestamp,
        fatherName: String = "",
        motherName: String = "",
        address: String = "",
        vaccinationRecords: List<VaccinationRecord>,
        issuedBy: String,
        issuedByName: String,
        healthFacility: String
    ): VaccinationCertificate {
        // Generate unique certificate number
        val certificateNumber = generateCertificateNumber(patientId)
        
        // Filter only completed vaccinations
        val completedVaccinations = vaccinationRecords.filter { 
            it.status == VaccinationStatus.GIVEN 
        }
        
        // Create certificate
        val certificate = VaccinationCertificate(
            patientId = patientId,
            patientName = patientName,
            dateOfBirth = dateOfBirth,
            fatherName = fatherName,
            motherName = motherName,
            address = address,
            vaccinationRecords = completedVaccinations,
            issuedBy = issuedBy,
            issuedByName = issuedByName,
            healthFacility = healthFacility,
            issuedDate = Timestamp.now(),
            certificateNumber = certificateNumber,
            digitalSignature = generateDigitalSignature(certificateNumber, patientId, completedVaccinations),
            isVerified = true
        )
        
        return certificate
    }
    
    /**
     * Generates a unique certificate number
     * Format: CERT-YYYYMMDD-XXXXX
     */
    private fun generateCertificateNumber(patientId: String): String {
        val datePrefix = certificateNumberFormat.format(Date())
        val patientHash = patientId.hashCode().toString().takeLast(5).padStart(5, '0')
        return "CERT-$datePrefix-$patientHash"
    }
    
    /**
     * Generates a digital signature for certificate verification
     * Uses SHA-256 hash of certificate data
     */
    private fun generateDigitalSignature(
        certificateNumber: String,
        patientId: String,
        vaccinations: List<VaccinationRecord>
    ): String {
        val dataToSign = buildString {
            append(certificateNumber)
            append(patientId)
            vaccinations.forEach { vaccination ->
                append(vaccination.vaccineName)
                append(vaccination.administeredDate?.toDate()?.time ?: 0)
                append(vaccination.batchNumber)
            }
        }
        
        return hashString(dataToSign)
    }
    
    /**
     * Hashes a string using SHA-256
     */
    private fun hashString(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * Verifies a vaccination certificate's digital signature
     */
    fun verifyCertificate(certificate: VaccinationCertificate): Boolean {
        val expectedSignature = generateDigitalSignature(
            certificate.certificateNumber,
            certificate.patientId,
            certificate.vaccinationRecords
        )
        return certificate.digitalSignature == expectedSignature
    }
    
    /**
     * Generates a formatted certificate text for display or printing
     */
    fun generateCertificateText(certificate: VaccinationCertificate): String {
        return buildString {
            appendLine("═══════════════════════════════════════════")
            appendLine("        VACCINATION CERTIFICATE")
            appendLine("═══════════════════════════════════════════")
            appendLine()
            appendLine("Certificate No: ${certificate.certificateNumber}")
            appendLine("Issued Date: ${formatDate(certificate.issuedDate)}")
            appendLine()
            appendLine("PATIENT INFORMATION")
            appendLine("───────────────────────────────────────────")
            appendLine("Name: ${certificate.patientName}")
            appendLine("Date of Birth: ${formatDate(certificate.dateOfBirth)}")
            if (certificate.fatherName.isNotBlank()) {
                appendLine("Father's Name: ${certificate.fatherName}")
            }
            if (certificate.motherName.isNotBlank()) {
                appendLine("Mother's Name: ${certificate.motherName}")
            }
            if (certificate.address.isNotBlank()) {
                appendLine("Address: ${certificate.address}")
            }
            appendLine()
            appendLine("VACCINATION RECORDS")
            appendLine("───────────────────────────────────────────")
            
            certificate.vaccinationRecords.forEachIndexed { index, vaccination ->
                appendLine("${index + 1}. ${vaccination.vaccineName}")
                appendLine("   Date: ${formatDate(vaccination.administeredDate)}")
                appendLine("   Batch: ${vaccination.batchNumber}")
                appendLine("   Administered by: ${vaccination.administeredByName}")
                appendLine()
            }
            
            appendLine("───────────────────────────────────────────")
            appendLine("Issued by: ${certificate.issuedByName}")
            appendLine("Health Facility: ${certificate.healthFacility}")
            appendLine()
            appendLine("Digital Signature: ${certificate.digitalSignature.take(16)}...")
            appendLine("═══════════════════════════════════════════")
        }
    }
    
    /**
     * Formats a Timestamp to readable date string
     */
    private fun formatDate(timestamp: Timestamp?): String {
        return timestamp?.toDate()?.let { dateFormat.format(it) } ?: "N/A"
    }
    
    /**
     * Generates HTML representation of the certificate
     */
    fun generateCertificateHtml(certificate: VaccinationCertificate): String {
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html>")
            appendLine("<head>")
            appendLine("<meta charset='UTF-8'>")
            appendLine("<title>Vaccination Certificate</title>")
            appendLine("<style>")
            appendLine("body { font-family: Arial, sans-serif; margin: 20px; }")
            appendLine(".certificate { border: 2px solid #333; padding: 20px; max-width: 800px; margin: 0 auto; }")
            appendLine(".header { text-align: center; border-bottom: 2px solid #333; padding-bottom: 10px; }")
            appendLine(".section { margin: 20px 0; }")
            appendLine(".label { font-weight: bold; }")
            appendLine("table { width: 100%; border-collapse: collapse; }")
            appendLine("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }")
            appendLine("th { background-color: #f2f2f2; }")
            appendLine("</style>")
            appendLine("</head>")
            appendLine("<body>")
            appendLine("<div class='certificate'>")
            appendLine("<div class='header'>")
            appendLine("<h1>VACCINATION CERTIFICATE</h1>")
            appendLine("<p>Certificate No: ${certificate.certificateNumber}</p>")
            appendLine("<p>Issued Date: ${formatDate(certificate.issuedDate)}</p>")
            appendLine("</div>")
            appendLine("<div class='section'>")
            appendLine("<h2>Patient Information</h2>")
            appendLine("<p><span class='label'>Name:</span> ${certificate.patientName}</p>")
            appendLine("<p><span class='label'>Date of Birth:</span> ${formatDate(certificate.dateOfBirth)}</p>")
            if (certificate.fatherName.isNotBlank()) {
                appendLine("<p><span class='label'>Father's Name:</span> ${certificate.fatherName}</p>")
            }
            if (certificate.motherName.isNotBlank()) {
                appendLine("<p><span class='label'>Mother's Name:</span> ${certificate.motherName}</p>")
            }
            if (certificate.address.isNotBlank()) {
                appendLine("<p><span class='label'>Address:</span> ${certificate.address}</p>")
            }
            appendLine("</div>")
            appendLine("<div class='section'>")
            appendLine("<h2>Vaccination Records</h2>")
            appendLine("<table>")
            appendLine("<tr><th>Vaccine</th><th>Date</th><th>Batch Number</th><th>Administered By</th></tr>")
            certificate.vaccinationRecords.forEach { vaccination ->
                appendLine("<tr>")
                appendLine("<td>${vaccination.vaccineName}</td>")
                appendLine("<td>${formatDate(vaccination.administeredDate)}</td>")
                appendLine("<td>${vaccination.batchNumber}</td>")
                appendLine("<td>${vaccination.administeredByName}</td>")
                appendLine("</tr>")
            }
            appendLine("</table>")
            appendLine("</div>")
            appendLine("<div class='section'>")
            appendLine("<p><span class='label'>Issued by:</span> ${certificate.issuedByName}</p>")
            appendLine("<p><span class='label'>Health Facility:</span> ${certificate.healthFacility}</p>")
            appendLine("<p><span class='label'>Digital Signature:</span> ${certificate.digitalSignature.take(16)}...</p>")
            appendLine("</div>")
            appendLine("</div>")
            appendLine("</body>")
            appendLine("</html>")
        }
    }
    
    /**
     * Generates PDF file path for the certificate
     * Note: Actual PDF generation would require a PDF library like iText or PDFBox
     * This method returns the expected file path where PDF should be saved
     */
    fun generateCertificatePdf(certificate: VaccinationCertificate, outputDir: java.io.File): java.io.File {
        // Create output directory if it doesn't exist
        if (!outputDir.exists()) {
            outputDir.mkdirs()
        }
        
        // Generate PDF file name
        val fileName = "vaccination_certificate_${certificate.certificateNumber}.pdf"
        val pdfFile = java.io.File(outputDir, fileName)
        
        // For now, we'll write the text version to a file
        // In a real implementation, you would use a PDF library here
        pdfFile.writeText(generateCertificateText(certificate))
        
        return pdfFile
    }
    
    /**
     * Generates a summary of vaccination status for certificate
     */
    fun generateVaccinationSummary(
        schedule: ImmunizationSchedule
    ): VaccinationSummary {
        val totalScheduled = schedule.scheduledVaccinations.size
        val completed = schedule.completedVaccinations.size
        val missed = schedule.missedVaccinations.size
        val upcoming = schedule.upcomingVaccinations.size
        val overdue = schedule.getOverdueCount()
        
        return VaccinationSummary(
            totalScheduled = totalScheduled,
            completed = completed,
            missed = missed,
            upcoming = upcoming,
            overdue = overdue,
            coveragePercentage = schedule.getCoveragePercentage(),
            isUpToDate = schedule.isUpToDate()
        )
    }
}

/**
 * Summary of vaccination status
 */
data class VaccinationSummary(
    val totalScheduled: Int,
    val completed: Int,
    val missed: Int,
    val upcoming: Int,
    val overdue: Int,
    val coveragePercentage: Double,
    val isUpToDate: Boolean
)
