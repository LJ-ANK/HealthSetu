import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const analyticsFunctions = {
  // Generate daily analytics
  generateDailyAnalytics: functions.pubsub
    .schedule('0 23 * * *') // Run daily at 11 PM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        const today = new Date();
        const startOfDay = new Date(today.getFullYear(), today.getMonth(), today.getDate());
        const endOfDay = new Date(startOfDay.getTime() + 24 * 60 * 60 * 1000);

        const analytics = await generateAnalyticsData(startOfDay, endOfDay, 'daily');

        await db.collection('analytics').add({
          type: 'DAILY',
          date: startOfDay,
          data: analytics,
          generatedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        console.log('Daily analytics generated successfully');
      } catch (error) {
        console.error('Error generating daily analytics:', error);
      }
    }),

  // Generate weekly reports
  generateWeeklyReports: functions.pubsub
    .schedule('0 1 * * 1') // Run weekly on Monday at 1 AM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        const today = new Date();
        const startOfWeek = new Date(today.getTime() - 7 * 24 * 60 * 60 * 1000);
        
        const analytics = await generateAnalyticsData(startOfWeek, today, 'weekly');

        await db.collection('analytics').add({
          type: 'WEEKLY',
          startDate: startOfWeek,
          endDate: today,
          data: analytics,
          generatedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        console.log('Weekly analytics generated successfully');
      } catch (error) {
        console.error('Error generating weekly analytics:', error);
      }
    }),

  // Generate monthly reports
  generateMonthlyReports: functions.pubsub
    .schedule('0 2 1 * *') // Run monthly on 1st at 2 AM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        const today = new Date();
        const startOfMonth = new Date(today.getFullYear(), today.getMonth() - 1, 1);
        const endOfMonth = new Date(today.getFullYear(), today.getMonth(), 0);

        const analytics = await generateAnalyticsData(startOfMonth, endOfMonth, 'monthly');

        await db.collection('analytics').add({
          type: 'MONTHLY',
          startDate: startOfMonth,
          endDate: endOfMonth,
          data: analytics,
          generatedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        console.log('Monthly analytics generated successfully');
      } catch (error) {
        console.error('Error generating monthly analytics:', error);
      }
    }),

  // Export analytics data
  exportAnalyticsData: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    // Check user permissions
    const userDoc = await db.collection('users').doc(context.auth.uid).get();
    const user = userDoc.data();

    if (!user || !['GOVERNMENT_OFFICIAL', 'DOCTOR', 'HEALTH_WORKER'].includes(user.role)) {
      throw new functions.https.HttpsError('permission-denied', 'Insufficient permissions');
    }

    const { startDate, endDate, format, includePersonalData } = data;

    try {
      const analytics = await generateAnalyticsData(
        new Date(startDate), 
        new Date(endDate), 
        'custom'
      );

      // Create export record
      const exportDoc = await db.collection('analyticsExports').add({
        requestedBy: context.auth.uid,
        startDate: new Date(startDate),
        endDate: new Date(endDate),
        format: format || 'JSON',
        includePersonalData: includePersonalData || false,
        data: analytics,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        status: 'COMPLETED'
      });

      return {
        exportId: exportDoc.id,
        data: analytics,
        downloadUrl: `https://your-domain.com/exports/${exportDoc.id}`
      };
    } catch (error) {
      console.error('Error exporting analytics data:', error);
      throw new functions.https.HttpsError('internal', 'Failed to export analytics data');
    }
  })
};

// Helper function to generate analytics data
async function generateAnalyticsData(startDate: Date, endDate: Date, period: string) {
  const analytics = {
    period,
    startDate,
    endDate,
    summary: {
      totalPatients: 0,
      totalVisits: 0,
      newRegistrations: 0,
      emergencies: 0,
      vaccinations: 0,
      outbreakAlerts: 0
    },
    demographics: {
      ageGroups: {} as { [key: string]: number },
      genderDistribution: {} as { [key: string]: number },
      areaDistribution: {} as { [key: string]: number }
    },
    healthMetrics: {
      commonSymptoms: {} as { [key: string]: number },
      chronicConditions: {} as { [key: string]: number },
      vitalSignsAverages: {
        bloodPressure: { systolic: 0, diastolic: 0 },
        heartRate: 0,
        temperature: 0,
        weight: 0
      }
    },
    serviceUtilization: {
      visitsByHealthWorker: {} as { [key: string]: number },
      visitsByArea: {} as { [key: string]: number },
      serviceTypes: {} as { [key: string]: number }
    },
    outcomes: {
      followUpCompliance: 0,
      treatmentSuccess: 0,
      referralRate: 0
    }
  };

  // Get health records within date range
  const healthRecordsSnapshot = await db.collection('healthRecords')
    .where('visitDate', '>=', startDate)
    .where('visitDate', '<=', endDate)
    .get();

  const healthRecords = healthRecordsSnapshot.docs.map(doc => doc.data());
  analytics.summary.totalVisits = healthRecords.length;

  // Get patient registrations within date range
  const patientsSnapshot = await db.collection('villagers')
    .where('createdAt', '>=', startDate)
    .where('createdAt', '<=', endDate)
    .get();

  analytics.summary.newRegistrations = patientsSnapshot.size;

  // Get all patients for demographics
  const allPatientsSnapshot = await db.collection('villagers').get();
  const allPatients = allPatientsSnapshot.docs.map(doc => doc.data());
  analytics.summary.totalPatients = allPatients.length;

  // Analyze demographics
  allPatients.forEach(patient => {
    // Age groups
    const age = patient.personalInfo?.age;
    if (age) {
      const ageGroup = getAgeGroup(age);
      analytics.demographics.ageGroups[ageGroup] = 
        (analytics.demographics.ageGroups[ageGroup] || 0) + 1;
    }

    // Gender distribution
    const gender = patient.personalInfo?.gender;
    if (gender) {
      analytics.demographics.genderDistribution[gender] = 
        (analytics.demographics.genderDistribution[gender] || 0) + 1;
    }

    // Area distribution
    const area = patient.address?.area || 'Unknown';
    analytics.demographics.areaDistribution[area] = 
      (analytics.demographics.areaDistribution[area] || 0) + 1;
  });

  // Analyze health records
  let totalSystolic = 0, totalDiastolic = 0, totalHeartRate = 0;
  let totalTemperature = 0, totalWeight = 0;
  let bpCount = 0, hrCount = 0, tempCount = 0, weightCount = 0;

  healthRecords.forEach(record => {
    // Symptoms analysis
    if (record.symptoms) {
      record.symptoms.forEach((symptom: string) => {
        analytics.healthMetrics.commonSymptoms[symptom] = 
          (analytics.healthMetrics.commonSymptoms[symptom] || 0) + 1;
      });
    }

    // Vital signs averages
    if (record.vitalSigns) {
      const vs = record.vitalSigns;
      if (vs.bloodPressure) {
        totalSystolic += vs.bloodPressure.systolic;
        totalDiastolic += vs.bloodPressure.diastolic;
        bpCount++;
      }
      if (vs.heartRate) {
        totalHeartRate += vs.heartRate;
        hrCount++;
      }
      if (vs.temperature) {
        totalTemperature += vs.temperature;
        tempCount++;
      }
      if (vs.weight) {
        totalWeight += vs.weight;
        weightCount++;
      }
    }

    // Service utilization
    const healthWorkerId = record.healthWorkerId;
    if (healthWorkerId) {
      analytics.serviceUtilization.visitsByHealthWorker[healthWorkerId] = 
        (analytics.serviceUtilization.visitsByHealthWorker[healthWorkerId] || 0) + 1;
    }

    const area = record.area || 'Unknown';
    analytics.serviceUtilization.visitsByArea[area] = 
      (analytics.serviceUtilization.visitsByArea[area] || 0) + 1;
  });

  // Calculate averages
  if (bpCount > 0) {
    analytics.healthMetrics.vitalSignsAverages.bloodPressure.systolic = 
      Math.round(totalSystolic / bpCount);
    analytics.healthMetrics.vitalSignsAverages.bloodPressure.diastolic = 
      Math.round(totalDiastolic / bpCount);
  }
  if (hrCount > 0) {
    analytics.healthMetrics.vitalSignsAverages.heartRate = 
      Math.round(totalHeartRate / hrCount);
  }
  if (tempCount > 0) {
    analytics.healthMetrics.vitalSignsAverages.temperature = 
      Math.round((totalTemperature / tempCount) * 10) / 10;
  }
  if (weightCount > 0) {
    analytics.healthMetrics.vitalSignsAverages.weight = 
      Math.round((totalWeight / weightCount) * 10) / 10;
  }

  // Get emergency data
  const emergenciesSnapshot = await db.collection('emergencies')
    .where('createdAt', '>=', startDate)
    .where('createdAt', '<=', endDate)
    .get();

  analytics.summary.emergencies = emergenciesSnapshot.size;

  // Get vaccination data
  const vaccinationsSnapshot = await db.collection('vaccinations')
    .where('administeredDate', '>=', startDate)
    .where('administeredDate', '<=', endDate)
    .get();

  analytics.summary.vaccinations = vaccinationsSnapshot.size;

  // Get outbreak alerts
  const outbreakAlertsSnapshot = await db.collection('outbreakAlerts')
    .where('detectedAt', '>=', startDate)
    .where('detectedAt', '<=', endDate)
    .get();

  analytics.summary.outbreakAlerts = outbreakAlertsSnapshot.size;

  return analytics;
}

function getAgeGroup(age: number): string {
  if (age < 5) return '0-4';
  if (age < 18) return '5-17';
  if (age < 35) return '18-34';
  if (age < 50) return '35-49';
  if (age < 65) return '50-64';
  return '65+';
}