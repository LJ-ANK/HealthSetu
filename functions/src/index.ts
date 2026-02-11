import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { initializeApp } from 'firebase-admin/app';

// Initialize Firebase Admin SDK
initializeApp();

// Import function modules
import { authFunctions } from './auth/authFunctions';
import { healthRecordsFunctions } from './healthRecords/healthRecordsFunctions';
import { emergencyFunctions } from './emergency/emergencyFunctions';
import { outbreakDetectionFunctions } from './outbreakDetection/outbreakDetectionFunctions';
import { analyticsFunctions } from './analytics/analyticsFunctions';
import { notificationFunctions } from './notifications/notificationFunctions';
import { syncFunctions } from './sync/syncFunctions';
import { auditFunctions } from './audit/auditFunctions';

// Export all Cloud Functions

// Authentication Functions
export const onUserCreate = authFunctions.onUserCreate;
export const onUserDelete = authFunctions.onUserDelete;
export const validateUserRole = authFunctions.validateUserRole;
export const updateUserProfile = authFunctions.updateUserProfile;

// Health Records Functions
export const onHealthRecordCreate = healthRecordsFunctions.onHealthRecordCreate;
export const onHealthRecordUpdate = healthRecordsFunctions.onHealthRecordUpdate;
export const validateVitalSigns = healthRecordsFunctions.validateVitalSigns;
export const generateHealthSummary = healthRecordsFunctions.generateHealthSummary;

// Emergency Functions
export const onEmergencyCreate = emergencyFunctions.onEmergencyCreate;
export const notifyEmergencyContacts = emergencyFunctions.notifyEmergencyContacts;
export const findNearestHealthcare = emergencyFunctions.findNearestHealthcare;
export const trackEmergencyResponse = emergencyFunctions.trackEmergencyResponse;

// Outbreak Detection Functions
export const analyzeSymptomPatterns = outbreakDetectionFunctions.analyzeSymptomPatterns;
export const detectOutbreaks = outbreakDetectionFunctions.detectOutbreaks;
export const generateRiskAssessment = outbreakDetectionFunctions.generateRiskAssessment;
export const scheduledOutbreakAnalysis = outbreakDetectionFunctions.scheduledOutbreakAnalysis;

// Analytics Functions
export const generateDailyAnalytics = analyticsFunctions.generateDailyAnalytics;
export const generateWeeklyReports = analyticsFunctions.generateWeeklyReports;
export const generateMonthlyReports = analyticsFunctions.generateMonthlyReports;
export const exportAnalyticsData = analyticsFunctions.exportAnalyticsData;

// Notification Functions
export const sendVaccinationReminders = notificationFunctions.sendVaccinationReminders;
export const sendHealthCampNotifications = notificationFunctions.sendHealthCampNotifications;
export const sendOutbreakAlerts = notificationFunctions.sendOutbreakAlerts;
export const sendAppointmentReminders = notificationFunctions.sendAppointmentReminders;

// Sync Functions
export const processSyncQueue = syncFunctions.processSyncQueue;
export const resolveDataConflicts = syncFunctions.resolveDataConflicts;
export const cleanupOldSyncData = syncFunctions.cleanupOldSyncData;

// Audit Functions
export const logDataAccess = auditFunctions.logDataAccess;
export const logDataModification = auditFunctions.logDataModification;
export const generateAuditReport = auditFunctions.generateAuditReport;
export const cleanupAuditLogs = auditFunctions.cleanupAuditLogs;

// Health check endpoint
export const healthCheck = functions.https.onRequest((req, res) => {
  res.status(200).json({
    status: 'healthy',
    timestamp: new Date().toISOString(),
    version: '1.0.0',
    services: {
      auth: 'active',
      firestore: 'active',
      storage: 'active',
      messaging: 'active'
    }
  });
});

// API endpoint for external integrations
export const api = functions.https.onRequest(async (req, res) => {
  // CORS headers
  res.set('Access-Control-Allow-Origin', '*');
  res.set('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, OPTIONS');
  res.set('Access-Control-Allow-Headers', 'Content-Type, Authorization');

  if (req.method === 'OPTIONS') {
    res.status(204).send('');
    return;
  }

  // Basic API routing
  const path = req.path;
  const method = req.method;

  try {
    switch (true) {
      case path.startsWith('/health') && method === 'GET':
        res.status(200).json({ status: 'API is healthy' });
        break;
      
      case path.startsWith('/analytics') && method === 'GET':
        // Handle analytics API requests
        res.status(200).json({ message: 'Analytics endpoint' });
        break;
      
      case path.startsWith('/emergency') && method === 'POST':
        // Handle emergency API requests
        res.status(200).json({ message: 'Emergency endpoint' });
        break;
      
      default:
        res.status(404).json({ error: 'Endpoint not found' });
    }
  } catch (error) {
    console.error('API Error:', error);
    res.status(500).json({ error: 'Internal server error' });
  }
});