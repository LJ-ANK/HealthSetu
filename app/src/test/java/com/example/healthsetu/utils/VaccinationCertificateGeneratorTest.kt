package com.example.healthsetu.utils

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.*

/**
 * Unit tests for VaccinationCertificateGenerator
 */
class VaccinationCertificateGeneratorTest {
    
    @Test
    fun `generateCertificate creates valid certificate`() {
        val vaccinations = listOf(
            createCompletedVaccination("BCG"),
            createCompletedVaccination("DPT1"),
            createCompletedVaccination("DPT2")
        )
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            fatherName = "Father Name",
            motherName = "Mother Name",
            address = "Test Address",
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        assertNotNull("Certificate should be created", certificate)
        assertEquals("Should have patient ID", "patient123", certificate.patientId)
        assertEquals("Should have patient name", "Test Patient", certificate.patientName)
        assertEquals("Should have 3 vaccinations", 3, certificate.vaccinationRecords.size)
        assertTrue("Should have certificate number", certificate.certificateNumber.isNotBlank())
        assertTrue("Should have digital signature", certificate.digitalSignature.isNotBlank())
        assertTrue("Should be verified", certificate.isVerified)
    }
    
    @Test
    fun `generateCertificate filters only completed vaccinations`() {
        val vaccinations = listOf(
            createCompletedVaccination("BCG"),
            createScheduledVaccination("DPT1"),
            createCompletedVaccination("DPT2"),
            createMissedVaccination("DPT3")
        )
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        assertEquals("Should only include completed vaccinations", 
            2, certificate.vaccinationRecords.size)
        assertTrue("All should be given status", 
            certificate.vaccinationRecords.all { it.status == VaccinationStatus.GIVEN })
    }
    
    @Test
    fun `generateCertificate creates unique certificate numbers`() {
        val vaccinations = listOf(createCompletedVaccination("BCG"))
        
        val cert1 = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Patient 1",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        val cert2 = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient456",
            patientName = "Patient 2",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        assertNotEquals("Certificate numbers should be unique", 
            cert1.certificateNumber, cert2.certificateNumber)
    }
    
    @Test
    fun `verifyCertificate returns true for valid certificate`() {
        val vaccinations = listOf(createCompletedVaccination("BCG"))
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        val isValid = VaccinationCertificateGenerator.verifyCertificate(certificate)
        assertTrue("Certificate should be valid", isValid)
    }
    
    @Test
    fun `verifyCertificate returns false for tampered certificate`() {
        val vaccinations = listOf(createCompletedVaccination("BCG"))
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        // Tamper with the certificate
        val tamperedCertificate = certificate.copy(
            patientName = "Tampered Name"
        )
        
        val isValid = VaccinationCertificateGenerator.verifyCertificate(tamperedCertificate)
        assertFalse("Tampered certificate should be invalid", isValid)
    }
    
    @Test
    fun `generateCertificateText creates formatted text`() {
        val vaccinations = listOf(
            createCompletedVaccination("BCG"),
            createCompletedVaccination("DPT1")
        )
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        val text = VaccinationCertificateGenerator.generateCertificateText(certificate)
        
        assertTrue("Should contain certificate title", 
            text.contains("VACCINATION CERTIFICATE"))
        assertTrue("Should contain patient name", 
            text.contains("Test Patient"))
        assertTrue("Should contain BCG", 
            text.contains("BCG"))
        assertTrue("Should contain DPT1", 
            text.contains("DPT1"))
        assertTrue("Should contain health facility", 
            text.contains("Test PHC"))
    }
    
    @Test
    fun `VaccinationCertificate generateQRCodeData creates valid JSON`() {
        val vaccinations = listOf(createCompletedVaccination("BCG"))
        
        val certificate = VaccinationCertificateGenerator.generateCertificate(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now(),
            vaccinationRecords = vaccinations,
            issuedBy = "hw123",
            issuedByName = "Health Worker",
            healthFacility = "Test PHC"
        )
        
        val qrData = certificate.generateQRCodeData()
        
        assertTrue("QR data should not be empty", qrData.isNotBlank())
        assertTrue("QR data should contain certificate type", 
            qrData.contains("VACCINATION_CERTIFICATE"))
        assertTrue("QR data should contain patient ID", 
            qrData.contains("patient123"))
    }
    
    private fun createCompletedVaccination(name: String): VaccinationRecord {
        return VaccinationRecord(
            patientId = "patient123",
            vaccineName = name,
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now(),
            administeredDate = Timestamp.now(),
            administeredBy = "hw123",
            administeredByName = "Health Worker",
            batchNumber = "BATCH123",
            status = VaccinationStatus.GIVEN
        )
    }
    
    private fun createScheduledVaccination(name: String): VaccinationRecord {
        return VaccinationRecord(
            patientId = "patient123",
            vaccineName = name,
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now(),
            status = VaccinationStatus.SCHEDULED
        )
    }
    
    private fun createMissedVaccination(name: String): VaccinationRecord {
        return VaccinationRecord(
            patientId = "patient123",
            vaccineName = name,
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now(),
            status = VaccinationStatus.MISSED
        )
    }
}
