import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const outbreakDetectionFunctions = {
  // Analyze symptom patterns for outbreak detection
  analyzeSymptomPatterns: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { area, timeRange, symptoms } = data;

    try {
      // Get health records within the specified area and time range
      const recordsSnapshot = await db.collection('healthRecords')
        .where('visitDate', '>=', new Date(timeRange.start))
        .where('visitDate', '<=', new Date(timeRange.end))
        .get();

      const records = recordsSnapshot.docs.map(doc => doc.data());

      // Analyze symptom patterns
      const symptomClusters = analyzeSymptomClusters(records, area);
      const riskAssessment = calculateOutbreakRisk(symptomClusters);

      return {
        clusters: symptomClusters,
        riskLevel: riskAssessment.level,
        recommendations: riskAssessment.recommendations
      };
    } catch (error) {
      console.error('Error analyzing symptom patterns:', error);
      throw new functions.https.HttpsError('internal', 'Failed to analyze symptom patterns');
    }
  }),

  // Detect potential outbreaks
  detectOutbreaks: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    try {
      const outbreaks = await performOutbreakDetection();
      return { outbreaks };
    } catch (error) {
      console.error('Error detecting outbreaks:', error);
      throw new functions.https.HttpsError('internal', 'Failed to detect outbreaks');
    }
  }),

  // Generate risk assessment for individual patients
  generateRiskAssessment: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { patientId } = data;

    try {
      const patientDoc = await db.collection('villagers').doc(patientId).get();
      const patient = patientDoc.data();

      if (!patient) {
        throw new functions.https.HttpsError('not-found', 'Patient not found');
      }

      const riskFactors = calculateIndividualRisk(patient);
      
      return {
        patientId,
        riskLevel: riskFactors.level,
        factors: riskFactors.factors,
        recommendations: riskFactors.recommendations
      };
    } catch (error) {
      console.error('Error generating risk assessment:', error);
      throw new functions.https.HttpsError('internal', 'Failed to generate risk assessment');
    }
  }),

  // Scheduled outbreak analysis (runs daily)
  scheduledOutbreakAnalysis: functions.pubsub
    .schedule('0 6 * * *') // Run daily at 6 AM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        console.log('Starting scheduled outbreak analysis...');

        const outbreaks = await performOutbreakDetection();

        // Create alerts for detected outbreaks
        for (const outbreak of outbreaks) {
          await db.collection('outbreakAlerts').add({
            ...outbreak,
            detectedAt: admin.firestore.FieldValue.serverTimestamp(),
            status: 'ACTIVE',
            acknowledged: false
          });

          // Notify relevant authorities
          await notifyHealthAuthorities(outbreak);
        }

        console.log(`Outbreak analysis completed. ${outbreaks.length} outbreaks detected.`);
      } catch (error) {
        console.error('Error in scheduled outbreak analysis:', error);
      }
    })
};

// Helper functions
function analyzeSymptomClusters(records: any[], area: any) {
  const symptomCounts: { [key: string]: { count: number; patients: string[] } } = {};

  records.forEach(record => {
    if (record.symptoms) {
      record.symptoms.forEach((symptom: string) => {
        if (!symptomCounts[symptom]) {
          symptomCounts[symptom] = { count: 0, patients: [] };
        }
        symptomCounts[symptom].count++;
        if (!symptomCounts[symptom].patients.includes(record.patientId)) {
          symptomCounts[symptom].patients.push(record.patientId);
        }
      });
    }
  });

  // Identify clusters with significant case counts
  const clusters = Object.entries(symptomCounts)
    .filter(([symptom, data]) => data.count >= 3) // Threshold for cluster
    .map(([symptom, data]) => ({
      symptom,
      caseCount: data.count,
      patientCount: data.patients.length,
      patients: data.patients
    }));

  return clusters;
}

function calculateOutbreakRisk(clusters: any[]) {
  let riskLevel = 'LOW';
  const recommendations = [];

  if (clusters.length === 0) {
    return { level: 'LOW', recommendations: ['Continue routine monitoring'] };
  }

  // High-risk symptoms
  const highRiskSymptoms = ['FEVER', 'COUGH', 'DIARRHEA', 'VOMITING', 'RASH'];
  const hasHighRiskSymptoms = clusters.some(cluster => 
    highRiskSymptoms.includes(cluster.symptom.toUpperCase())
  );

  // Calculate risk based on cluster size and symptoms
  const maxCaseCount = Math.max(...clusters.map(c => c.caseCount));
  
  if (hasHighRiskSymptoms && maxCaseCount >= 10) {
    riskLevel = 'HIGH';
    recommendations.push('Immediate investigation required');
    recommendations.push('Implement containment measures');
    recommendations.push('Notify district health authorities');
  } else if (hasHighRiskSymptoms && maxCaseCount >= 5) {
    riskLevel = 'MEDIUM';
    recommendations.push('Enhanced surveillance needed');
    recommendations.push('Increase health worker visits');
  } else {
    riskLevel = 'LOW';
    recommendations.push('Continue monitoring');
  }

  return { level: riskLevel, recommendations };
}

function calculateIndividualRisk(patient: any) {
  const riskFactors = [];
  let riskScore = 0;

  // Age-based risk
  if (patient.personalInfo?.age > 60) {
    riskFactors.push('Advanced age (>60)');
    riskScore += 2;
  } else if (patient.personalInfo?.age < 5) {
    riskFactors.push('Young age (<5)');
    riskScore += 2;
  }

  // Chronic conditions
  if (patient.healthCard?.chronicConditions) {
    const conditions = patient.healthCard.chronicConditions;
    if (conditions.includes('DIABETES')) {
      riskFactors.push('Diabetes');
      riskScore += 2;
    }
    if (conditions.includes('HYPERTENSION')) {
      riskFactors.push('Hypertension');
      riskScore += 1;
    }
    if (conditions.includes('HEART_DISEASE')) {
      riskFactors.push('Heart disease');
      riskScore += 3;
    }
    if (conditions.includes('RESPIRATORY_DISEASE')) {
      riskFactors.push('Respiratory disease');
      riskScore += 2;
    }
  }

  // Determine risk level
  let level = 'LOW';
  const recommendations = [];

  if (riskScore >= 5) {
    level = 'HIGH';
    recommendations.push('Priority monitoring required');
    recommendations.push('Regular health worker visits');
    recommendations.push('Immediate medical attention for any symptoms');
  } else if (riskScore >= 3) {
    level = 'MEDIUM';
    recommendations.push('Enhanced monitoring');
    recommendations.push('Monthly health checkups');
  } else {
    level = 'LOW';
    recommendations.push('Routine monitoring');
    recommendations.push('Annual health checkups');
  }

  return { level, factors: riskFactors, recommendations };
}

async function performOutbreakDetection() {
  const outbreaks = [];
  const sevenDaysAgo = new Date();
  sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);

  // Get recent health records
  const recordsSnapshot = await db.collection('healthRecords')
    .where('visitDate', '>=', sevenDaysAgo)
    .get();

  const records = recordsSnapshot.docs.map(doc => doc.data());

  // Group by geographic area (simplified - would use proper geospatial clustering)
  const areaGroups: { [key: string]: any[] } = {};
  
  records.forEach(record => {
    const area = record.area || 'unknown';
    if (!areaGroups[area]) {
      areaGroups[area] = [];
    }
    areaGroups[area].push(record);
  });

  // Analyze each area for outbreaks
  for (const [area, areaRecords] of Object.entries(areaGroups)) {
    const clusters = analyzeSymptomClusters(areaRecords, area);
    const riskAssessment = calculateOutbreakRisk(clusters);

    if (riskAssessment.level === 'HIGH' || riskAssessment.level === 'MEDIUM') {
      outbreaks.push({
        area,
        clusters,
        riskLevel: riskAssessment.level,
        caseCount: areaRecords.length,
        recommendations: riskAssessment.recommendations
      });
    }
  }

  return outbreaks;
}

async function notifyHealthAuthorities(outbreak: any) {
  // This would send notifications to health authorities
  // For now, just log the notification
  console.log(`Notifying health authorities about outbreak in ${outbreak.area}`);
  
  // Create notification record
  await db.collection('notifications').add({
    type: 'OUTBREAK_ALERT',
    area: outbreak.area,
    riskLevel: outbreak.riskLevel,
    caseCount: outbreak.caseCount,
    sentAt: admin.firestore.FieldValue.serverTimestamp(),
    recipients: ['district_health_officer', 'state_health_department']
  });
}