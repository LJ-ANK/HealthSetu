# Design Document: HealthSetu Comprehensive System

## Overview

HealthSetu is a comprehensive Smart Village Health & Safety System built as an Android application using Kotlin with traditional Android XML layouts and Material Design components. The system implements an offline-first architecture with Firebase backend integration to ensure reliable healthcare delivery in rural areas with poor connectivity. The design emphasizes data security, user accessibility, and scalable health analytics while maintaining compliance with Indian data protection regulations.

The system serves four primary user roles: Villagers (patients), Health Workers (ASHAs/ANMs), Doctors, and Government Officials, each with role-specific interfaces and capabilities. The architecture supports real-time data synchronization, AI-powered early warning systems, and comprehensive health analytics for population health management.

## Architecture

### High-Level Architecture

```mermaid
graph TB
    subgraph "Android Client"
        UI[Jetpack Compose UI]
        VM[ViewModels]
        REPO[Repository Layer]
        LOCAL[Room Database]
        SYNC[Sync Manager]
    end
    
    subgraph "Firebase Backend"
        AUTH[Firebase Auth]
        FIRESTORE[Cloud Firestore]
        FUNCTIONS[Cloud Functions]
        STORAGE[Firebase Storage]
        FCM[Cloud Messaging]
    end
    
    subgraph "AI/ML Services"
        OUTBREAK[Outbreak Detection]
        RISK[Risk Assessment]
        ANALYTICS[Health Analytics]
    end
    
    UI --> VM
    VM --> REPO
    REPO --> LOCAL
    REPO --> SYNC
    SYNC --> FIRESTORE
    SYNC --> STORAGE
    AUTH --> FIRESTORE
    FUNCTIONS --> OUTBREAK
    FUNCTIONS --> RISK
    FUNCTIONS --> ANALYTICS
    FCM --> UI
```

### Offline-First Architecture Pattern

The system implements a robust offline-first pattern where:
- All critical data is stored locally in Room database
- UI reads from local database for immediate response
- Background sync service handles bidirectional synchronization
- Conflict resolution ensures data consistency across devices
- Emergency functions work without network connectivity

### Technology Stack

**Frontend (Android)**
- **Language**: Kotlin with Coroutines for asynchronous operations
- **UI Framework**: Traditional Android XML layouts with Material Design Components
- **Architecture**: MVVM with Repository pattern
- **Local Database**: Room with SQLite for offline storage
- **Navigation**: Jetpack Navigation Component
- **Dependency Injection**: Hilt for dependency management
- **Image Loading**: Coil for efficient image handling
- **QR Code**: ML Kit Barcode Scanning API

**Backend (Firebase)**
- **Authentication**: Firebase Authentication with multi-factor support
- **Database**: Cloud Firestore for real-time data synchronization
- **Storage**: Firebase Storage for medical images and documents
- **Functions**: Cloud Functions for server-side logic and ML processing
- **Messaging**: Firebase Cloud Messaging for push notifications
- **Analytics**: Firebase Analytics for usage tracking

**Security & Compliance**
- **Encryption**: AES-256 for data at rest and in transit
- **Authentication**: Role-based access control (RBAC)
- **Privacy**: Compliance with Indian Personal Data Protection Act
- **Audit**: Comprehensive logging for all data access

## Components and Interfaces

### Core Components

#### 1. Authentication Module
```kotlin
interface AuthenticationService {
    suspend fun signInWithEmailPassword(email: String, password: String): AuthResult
    suspend fun signUpHealthWorker(credentials: HealthWorkerCredentials): AuthResult
    suspend fun enableMultiFactorAuth(userId: String): MFAResult
    suspend fun getCurrentUser(): User?
    suspend fun signOut()
}
```

#### 2. Digital Health Card Module
```kotlin
interface HealthCardService {
    suspend fun generateHealthCard(villagerProfile: VillagerProfile): HealthCard
    suspend fun generateQRCode(healthCardId: String): QRCodeData
    suspend fun scanQRCode(qrData: String): HealthCard?
    suspend fun updateHealthCard(healthCardId: String, updates: HealthCardUpdate): Result
    suspend fun getOfflineHealthCard(healthCardId: String): HealthCard?
}
```

#### 3. Health Records Management
```kotlin
interface HealthRecordsService {
    suspend fun createHealthRecord(record: HealthRecord): Result
    suspend fun updateVitalSigns(patientId: String, vitals: VitalSigns): Result
    suspend fun addMedicalHistory(patientId: String, history: MedicalHistory): Result
    suspend fun getPatientHistory(patientId: String): List<HealthRecord>
    suspend fun flagHighRiskPatient(patientId: String, riskFactors: List<RiskFactor>): Result
}
```

#### 4. Early Warning System
```kotlin
interface EarlyWarningService {
    suspend fun analyzeOutbreakPatterns(symptoms: List<SymptomReport>): OutbreakAlert?
    suspend fun assessIndividualRisk(patientData: PatientData): RiskAssessment
    suspend fun generateGeographicHeatmap(area: GeographicArea): DiseaseHeatmap
    suspend fun sendOutbreakAlert(alert: OutbreakAlert): NotificationResult
    suspend fun trackSeasonalPatterns(timeRange: DateRange): SeasonalAnalysis
}
```

#### 5. Emergency Response System
```kotlin
interface EmergencyService {
    suspend fun triggerSOS(location: Location, patientId: String): EmergencyResponse
    suspend fun notifyEmergencyContacts(emergencyData: EmergencyData): NotificationResult
    suspend fun findNearestHealthcare(location: Location): List<HealthcareFacility>
    suspend fun shareEmergencyMedicalInfo(patientId: String): MedicalSummary
    suspend fun trackEmergencyResponse(emergencyId: String): ResponseStatus
}
```

#### 6. Analytics and Reporting
```kotlin
interface AnalyticsService {
    suspend fun generateDiseasePrevalenceReport(area: GeographicArea): PrevalenceReport
    suspend fun trackVaccinationCoverage(area: GeographicArea): VaccinationReport
    suspend fun analyzeHealthTrends(timeRange: DateRange): TrendAnalysis
    suspend fun generateResourcePlanningInsights(area: GeographicArea): ResourceInsights
    suspend fun exportReport(reportId: String, format: ExportFormat): ExportResult
}
```

#### 7. Offline Sync Manager
```kotlin
interface SyncManager {
    suspend fun syncHealthRecords(): SyncResult
    suspend fun syncEmergencyData(): SyncResult
    suspend fun resolveConflicts(conflicts: List<DataConflict>): ConflictResolution
    suspend fun queueOfflineChanges(changes: List<DataChange>)
    suspend fun getSyncStatus(): SyncStatus
    fun observeConnectivityChanges(): Flow<ConnectivityStatus>
}
```

### Data Models

#### Core Health Data Models
```kotlin
data class VillagerProfile(
    val id: String,
    val personalInfo: PersonalInfo,
    val healthCard: HealthCard,
    val emergencyContacts: List<EmergencyContact>,
    val createdAt: Timestamp,
    val updatedAt: Timestamp
)

data class HealthCard(
    val cardId: String,
    val qrCodeData: String,
    val bloodGroup: BloodGroup,
    val allergies: List<Allergy>,
    val chronicConditions: List<ChronicCondition>,
    val currentMedications: List<Medication>,
    val vaccinationRecords: List<VaccinationRecord>,
    val medicalHistory: List<MedicalHistoryEntry>
)

data class HealthRecord(
    val recordId: String,
    val patientId: String,
    val visitDate: Timestamp,
    val healthWorkerId: String,
    val vitalSigns: VitalSigns,
    val symptoms: List<Symptom>,
    val diagnosis: String?,
    val treatment: String?,
    val followUpRequired: Boolean,
    val riskLevel: RiskLevel
)

data class VitalSigns(
    val bloodPressure: BloodPressure?,
    val heartRate: Int?,
    val temperature: Double?,
    val weight: Double?,
    val bloodSugar: Double?,
    val oxygenSaturation: Int?,
    val recordedAt: Timestamp
)
```

#### Emergency and Alert Models
```kotlin
data class EmergencyAlert(
    val alertId: String,
    val patientId: String,
    val location: Location,
    val emergencyType: EmergencyType,
    val medicalSummary: MedicalSummary,
    val triggeredAt: Timestamp,
    val status: EmergencyStatus,
    val responderId: String?
)

data class OutbreakAlert(
    val alertId: String,
    val diseaseType: DiseaseType,
    val affectedArea: GeographicArea,
    val caseCount: Int,
    val severity: OutbreakSeverity,
    val detectedAt: Timestamp,
    val recommendations: List<String>
)
```

## Data Models

### Database Schema Design

The system uses Room database for local storage with the following key entities:

#### Local Database Tables
```kotlin
@Entity(tableName = "villagers")
data class VillagerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val gender: Gender,
    val phoneNumber: String,
    val address: String,
    val bloodGroup: String,
    val isHighRisk: Boolean,
    val lastSyncTimestamp: Long,
    val isDeleted: Boolean = false
)

@Entity(tableName = "health_records")
data class HealthRecordEntity(
    @PrimaryKey val recordId: String,
    val patientId: String,
    val visitDate: Long,
    val healthWorkerId: String,
    val systolicBP: Int?,
    val diastolicBP: Int?,
    val heartRate: Int?,
    val temperature: Double?,
    val weight: Double?,
    val symptoms: String, // JSON string
    val diagnosis: String?,
    val treatment: String?,
    val needsSync: Boolean = false,
    val lastModified: Long
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: SyncOperation,
    val data: String, // JSON payload
    val timestamp: Long,
    val retryCount: Int = 0
)
```

#### Firestore Document Structure
```javascript
// Collection: villagers
{
  "id": "villager_123",
  "personalInfo": {
    "name": "राम कुमार",
    "age": 45,
    "gender": "MALE",
    "phoneNumber": "+91-9876543210",
    "address": "Village Rampur, District Bharuch"
  },
  "healthCard": {
    "cardId": "HC_123456",
    "qrCodeData": "encrypted_health_data",
    "bloodGroup": "B_POSITIVE",
    "allergies": ["PENICILLIN", "PEANUTS"],
    "chronicConditions": ["DIABETES", "HYPERTENSION"],
    "currentMedications": [
      {
        "name": "Metformin",
        "dosage": "500mg",
        "frequency": "TWICE_DAILY"
      }
    ]
  },
  "emergencyContacts": [
    {
      "name": "सीता कुमार",
      "relationship": "SPOUSE",
      "phoneNumber": "+91-9876543211"
    }
  ],
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-20T14:45:00Z",
  "createdBy": "health_worker_456",
  "lastSyncVersion": 5
}

// Collection: health_records
{
  "recordId": "HR_789012",
  "patientId": "villager_123",
  "visitDate": "2024-01-20T09:15:00Z",
  "healthWorkerId": "hw_456",
  "vitalSigns": {
    "bloodPressure": {
      "systolic": 140,
      "diastolic": 90
    },
    "heartRate": 78,
    "temperature": 98.6,
    "weight": 70.5,
    "bloodSugar": 180
  },
  "symptoms": ["HEADACHE", "FATIGUE"],
  "diagnosis": "Uncontrolled Diabetes",
  "treatment": "Medication adjustment recommended",
  "riskLevel": "HIGH",
  "followUpRequired": true,
  "followUpDate": "2024-01-27T09:00:00Z"
}
```

### Data Synchronization Strategy

#### Conflict Resolution Rules
1. **Last-Write-Wins**: For non-critical updates like contact information
2. **Medical-Data-Priority**: Healthcare provider changes override patient self-updates
3. **Additive-Merge**: For lists like symptoms, medications (merge rather than replace)
4. **Timestamp-Based**: Use server timestamp for authoritative ordering
5. **Manual-Resolution**: Flag complex conflicts for health worker review

#### Sync Optimization
- **Delta Sync**: Only sync changed fields to minimize bandwidth
- **Batch Operations**: Group multiple changes into single network requests
- **Priority Queuing**: Emergency data syncs before routine updates
- **Retry Logic**: Exponential backoff for failed sync attempts
- **Compression**: GZIP compression for large medical image uploads