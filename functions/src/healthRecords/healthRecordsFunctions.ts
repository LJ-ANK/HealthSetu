import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const healthRecordsFunctions = {
  // Triggered when a new health record is created
  onHealthRecordCreate: functions.firestore
    .document('healthRecords/{recordId}')
    .onCreate(async (snap, context) => {
      const record = snap.data();
      const recordId = context.params.recordId;

      try {
        // Validate vital signs and flag abnormal values
        const vitalSigns = record.vitalSigns;
        const abnormalFlags: string[] = [];

        if (vitalSigns) {
          // Blood pressure validation
          if (vitalSigns.bloodPressure) {
            const { systolic, diastolic } = vitalSigns.bloodPressure;
            if (systolic > 140 || diastolic > 90) {
              abnormalFlags.push('HIGH_BLOOD_PRESSURE');
            }
            if (systolic < 90 || diastolic < 60) {
              abnormalFlags.push('LOW_BLOOD_PRESSURE');
            }
          }

          // Heart rate validation
          if (vitalSigns.heartRate) {
            if (vitalSigns.heartRate > 100) {
              abnormalFlags.push('HIGH_HEART_RATE');
            }
            if (vitalSigns.heartRate < 60) {
              abnormalFlags.push('LOW_HEART_RATE');
            }
          }

          // Temperature validation
          if (vitalSigns.temperature) {
            if (vitalSigns.temperature > 100.4) {
              abnormalFlags.push('FEVER');
            }
            if (vitalSigns.temperature < 95) {
              abnormalFlags.push('HYPOTHERMIA');
            }
          }

          // Blood sugar validation
          if (vitalSigns.bloodSugar) {
            if (vitalSigns.bloodSugar > 200) {
              abnormalFlags.push('HIGH_BLOOD_SUGAR');
            }
            if (vitalSigns.bloodSugar < 70) {
              abnormalFlags.push('LOW_BLOOD_SUGAR');
            }
          }
        }

        // Update record with abnormal flags if any
        if (abnormalFlags.length > 0) {
          await snap.ref.update({
            abnormalFlags: abnormalFlags,
            riskLevel: 'HIGH',
            flaggedAt: admin.firestore.FieldValue.serverTimestamp()
          });

          // Create alert for high-risk patient
          await db.collection('alerts').add({
            type: 'ABNORMAL_VITALS',
            patientId: record.patientId,
            healthRecordId: recordId,
            flags: abnormalFlags,
            severity: 'HIGH',
            createdAt: admin.firestore.FieldValue.serverTimestamp(),
            acknowledged: false
          });
        }

        // Update patient's last visit date
        await db.collection('villagers').doc(record.patientId).update({
          lastVisitDate: record.visitDate,
          lastHealthWorkerId: record.healthWorkerId,
          updatedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        console.log(`Health record processed: ${recordId}`);
      } catch (error) {
        console.error('Error processing health record:', error);
      }
    }),

  // Triggered when a health record is updated
  onHealthRecordUpdate: functions.firestore
    .document('healthRecords/{recordId}')
    .onUpdate(async (change, context) => {
      const before = change.before.data();
      const after = change.after.data();
      const recordId = context.params.recordId;

      try {
        // Log the update for audit purposes
        await db.collection('auditLogs').add({
          action: 'HEALTH_RECORD_UPDATED',
          recordId: recordId,
          patientId: after.patientId,
          updatedBy: after.updatedBy || 'system',
          timestamp: admin.firestore.FieldValue.serverTimestamp(),
          changes: {
            before: before,
            after: after
          }
        });

        console.log(`Health record updated: ${recordId}`);
      } catch (error) {
        console.error('Error logging health record update:', error);
      }
    }),

  // Validate vital signs
  validateVitalSigns: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { vitalSigns } = data;

    try {
      const validation = {
        isValid: true,
        warnings: [] as string[],
        errors: [] as string[]
      };

      // Validate blood pressure
      if (vitalSigns.bloodPressure) {
        const { systolic, diastolic } = vitalSigns.bloodPressure;
        if (systolic > 180 || diastolic > 120) {
          validation.errors.push('Critical hypertension - immediate medical attention required');
          validation.isValid = false;
        } else if (systolic > 140 || diastolic > 90) {
          validation.warnings.push('High blood pressure detected');
        }
      }

      // Validate heart rate
      if (vitalSigns.heartRate) {
        if (vitalSigns.heartRate > 120) {
          validation.warnings.push('Elevated heart rate');
        } else if (vitalSigns.heartRate < 50) {
          validation.warnings.push('Low heart rate');
        }
      }

      // Validate temperature
      if (vitalSigns.temperature) {
        if (vitalSigns.temperature > 103) {
          validation.errors.push('High fever - immediate medical attention required');
          validation.isValid = false;
        } else if (vitalSigns.temperature > 100.4) {
          validation.warnings.push('Fever detected');
        }
      }

      return validation;
    } catch (error) {
      console.error('Error validating vital signs:', error);
      throw new functions.https.HttpsError('internal', 'Failed to validate vital signs');
    }
  }),

  // Generate health summary
  generateHealthSummary: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { patientId, timeRange } = data;

    try {
      // Get patient's health records within time range
      let query = db.collection('healthRecords')
        .where('patientId', '==', patientId)
        .orderBy('visitDate', 'desc');

      if (timeRange) {
        query = query.where('visitDate', '>=', new Date(timeRange.start))
          .where('visitDate', '<=', new Date(timeRange.end));
      }

      const recordsSnapshot = await query.limit(50).get();
      const records = recordsSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));

      // Generate summary
      const summary = {
        totalVisits: records.length,
        lastVisitDate: records.length > 0 ? records[0].visitDate : null,
        commonSymptoms: [] as string[],
        vitalTrends: {
          bloodPressure: [] as any[],
          heartRate: [] as number[],
          temperature: [] as number[],
          weight: [] as number[]
        },
        riskFactors: [] as string[],
        recommendations: [] as string[]
      };

      // Analyze records
      const symptomCounts: { [key: string]: number } = {};
      
      records.forEach(record => {
        // Count symptoms
        if (record.symptoms) {
          record.symptoms.forEach((symptom: string) => {
            symptomCounts[symptom] = (symptomCounts[symptom] || 0) + 1;
          });
        }

        // Collect vital signs trends
        if (record.vitalSigns) {
          const vs = record.vitalSigns;
          if (vs.bloodPressure) {
            summary.vitalTrends.bloodPressure.push({
              date: record.visitDate,
              systolic: vs.bloodPressure.systolic,
              diastolic: vs.bloodPressure.diastolic
            });
          }
          if (vs.heartRate) {
            summary.vitalTrends.heartRate.push(vs.heartRate);
          }
          if (vs.temperature) {
            summary.vitalTrends.temperature.push(vs.temperature);
          }
          if (vs.weight) {
            summary.vitalTrends.weight.push(vs.weight);
          }
        }
      });

      // Get most common symptoms
      summary.commonSymptoms = Object.entries(symptomCounts)
        .sort(([,a], [,b]) => b - a)
        .slice(0, 5)
        .map(([symptom]) => symptom);

      return summary;
    } catch (error) {
      console.error('Error generating health summary:', error);
      throw new functions.https.HttpsError('internal', 'Failed to generate health summary');
    }
  })
};