import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const auditFunctions = {
  // Log data access
  logDataAccess: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      return; // Don't log unauthenticated access attempts
    }

    const { collection, documentId, action, additionalData } = data;

    try {
      await db.collection('auditLogs').add({
        action: 'DATA_ACCESS',
        userId: context.auth.uid,
        collection: collection,
        documentId: documentId,
        accessType: action,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        userAgent: context.rawRequest?.headers['user-agent'],
        ipAddress: context.rawRequest?.ip,
        additionalData: additionalData || {}
      });
    } catch (error) {
      console.error('Error logging data access:', error);
    }
  }),

  // Log data modification
  logDataModification: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      return;
    }

    const { collection, documentId, action, beforeData, afterData, reason } = data;

    try {
      await db.collection('auditLogs').add({
        action: 'DATA_MODIFICATION',
        userId: context.auth.uid,
        collection: collection,
        documentId: documentId,
        modificationType: action,
        beforeData: beforeData,
        afterData: afterData,
        reason: reason,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        userAgent: context.rawRequest?.headers['user-agent'],
        ipAddress: context.rawRequest?.ip
      });
    } catch (error) {
      console.error('Error logging data modification:', error);
    }
  }),

  // Generate audit report
  generateAuditReport: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    // Check user permissions
    const userDoc = await db.collection('users').doc(context.auth.uid).get();
    const user = userDoc.data();

    if (!user || user.role !== 'GOVERNMENT_OFFICIAL') {
      throw new functions.https.HttpsError('permission-denied', 'Only government officials can generate audit reports');
    }

    const { startDate, endDate, reportType, filters } = data;

    try {
      const report = await generateAuditReportData(
        new Date(startDate),
        new Date(endDate),
        reportType,
        filters
      );

      // Save report
      const reportDoc = await db.collection('auditReports').add({
        type: reportType,
        startDate: new Date(startDate),
        endDate: new Date(endDate),
        filters: filters,
        data: report,
        generatedBy: context.auth.uid,
        generatedAt: admin.firestore.FieldValue.serverTimestamp()
      });

      return {
        reportId: reportDoc.id,
        data: report
      };
    } catch (error) {
      console.error('Error generating audit report:', error);
      throw new functions.https.HttpsError('internal', 'Failed to generate audit report');
    }
  }),

  // Cleanup old audit logs
  cleanupAuditLogs: functions.pubsub
    .schedule('0 3 1 * *') // Run monthly on 1st at 3 AM
    .onRun(async (context) => {
      try {
        // Keep audit logs for 2 years as per compliance requirements
        const twoYearsAgo = new Date();
        twoYearsAgo.setFullYear(twoYearsAgo.getFullYear() - 2);

        // Archive old logs before deletion
        const oldLogsSnapshot = await db.collection('auditLogs')
          .where('timestamp', '<', twoYearsAgo)
          .limit(1000) // Process in batches
          .get();

        if (oldLogsSnapshot.empty) {
          console.log('No old audit logs to cleanup');
          return;
        }

        // Archive to cold storage (in real implementation, would export to Cloud Storage)
        const archiveData = oldLogsSnapshot.docs.map(doc => ({
          id: doc.id,
          ...doc.data()
        }));

        await db.collection('auditArchive').add({
          archivedAt: admin.firestore.FieldValue.serverTimestamp(),
          recordCount: archiveData.length,
          data: archiveData
        });

        // Delete old logs
        const batch = db.batch();
        oldLogsSnapshot.docs.forEach(doc => {
          batch.delete(doc.ref);
        });

        await batch.commit();

        console.log(`Archived and deleted ${oldLogsSnapshot.size} old audit logs`);
      } catch (error) {
        console.error('Error cleaning up audit logs:', error);
      }
    })
};

// Helper function to generate audit report data
async function generateAuditReportData(startDate: Date, endDate: Date, reportType: string, filters: any) {
  let query = db.collection('auditLogs')
    .where('timestamp', '>=', startDate)
    .where('timestamp', '<=', endDate);

  // Apply filters
  if (filters.userId) {
    query = query.where('userId', '==', filters.userId);
  }
  if (filters.action) {
    query = query.where('action', '==', filters.action);
  }
  if (filters.collection) {
    query = query.where('collection', '==', filters.collection);
  }

  const logsSnapshot = await query.orderBy('timestamp', 'desc').get();
  const logs = logsSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));

  const report = {
    summary: {
      totalEvents: logs.length,
      dateRange: { startDate, endDate },
      reportType: reportType
    },
    statistics: {
      actionBreakdown: {} as { [key: string]: number },
      userActivity: {} as { [key: string]: number },
      collectionAccess: {} as { [key: string]: number },
      hourlyActivity: {} as { [key: string]: number }
    },
    events: logs.slice(0, 1000), // Limit detailed events to 1000
    securityAlerts: [] as any[]
  };

  // Generate statistics
  logs.forEach(log => {
    // Action breakdown
    const action = log.action || 'UNKNOWN';
    report.statistics.actionBreakdown[action] = 
      (report.statistics.actionBreakdown[action] || 0) + 1;

    // User activity
    const userId = log.userId || 'ANONYMOUS';
    report.statistics.userActivity[userId] = 
      (report.statistics.userActivity[userId] || 0) + 1;

    // Collection access
    if (log.collection) {
      report.statistics.collectionAccess[log.collection] = 
        (report.statistics.collectionAccess[log.collection] || 0) + 1;
    }

    // Hourly activity
    if (log.timestamp) {
      const hour = log.timestamp.toDate().getHours();
      const hourKey = `${hour}:00`;
      report.statistics.hourlyActivity[hourKey] = 
        (report.statistics.hourlyActivity[hourKey] || 0) + 1;
    }

    // Security alerts
    if (isSecurityAlert(log)) {
      report.securityAlerts.push({
        timestamp: log.timestamp,
        userId: log.userId,
        action: log.action,
        details: log.additionalData,
        severity: getAlertSeverity(log)
      });
    }
  });

  return report;
}

function isSecurityAlert(log: any): boolean {
  // Define conditions that constitute security alerts
  const suspiciousActions = [
    'UNAUTHORIZED_ACCESS_ATTEMPT',
    'MULTIPLE_FAILED_LOGINS',
    'DATA_EXPORT_LARGE_VOLUME',
    'AFTER_HOURS_ACCESS'
  ];

  if (suspiciousActions.includes(log.action)) {
    return true;
  }

  // Check for unusual access patterns
  if (log.action === 'DATA_ACCESS' && log.additionalData?.recordCount > 100) {
    return true;
  }

  // Check for after-hours access (outside 6 AM - 10 PM)
  if (log.timestamp) {
    const hour = log.timestamp.toDate().getHours();
    if (hour < 6 || hour > 22) {
      return true;
    }
  }

  return false;
}

function getAlertSeverity(log: any): string {
  if (log.action === 'UNAUTHORIZED_ACCESS_ATTEMPT') {
    return 'HIGH';
  }
  if (log.action === 'DATA_EXPORT_LARGE_VOLUME') {
    return 'MEDIUM';
  }
  return 'LOW';
}