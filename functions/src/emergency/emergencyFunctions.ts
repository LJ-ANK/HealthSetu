import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const emergencyFunctions = {
  // Triggered when a new emergency is created
  onEmergencyCreate: functions.firestore
    .document('emergencies/{emergencyId}')
    .onCreate(async (snap, context) => {
      const emergency = snap.data();
      const emergencyId = context.params.emergencyId;

      try {
        // Get patient's critical medical information
        const patientDoc = await db.collection('villagers').doc(emergency.patientId).get();
        const patientData = patientDoc.data();

        if (!patientData) {
          console.error('Patient not found for emergency:', emergency.patientId);
          return;
        }

        // Create medical summary for emergency responders
        const medicalSummary = {
          patientId: emergency.patientId,
          name: patientData.personalInfo?.name || 'Unknown',
          age: patientData.personalInfo?.age,
          bloodGroup: patientData.healthCard?.bloodGroup,
          allergies: patientData.healthCard?.allergies || [],
          chronicConditions: patientData.healthCard?.chronicConditions || [],
          currentMedications: patientData.healthCard?.currentMedications || [],
          emergencyContacts: patientData.emergencyContacts || []
        };

        // Update emergency with medical summary
        await snap.ref.update({
          medicalSummary: medicalSummary,
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });

        // Find nearby health workers and healthcare facilities
        const nearbyHealthWorkers = await findNearbyHealthWorkers(emergency.location);
        const nearestHealthcare = await findNearestHealthcareFacility(emergency.location);

        // Send notifications to emergency contacts
        if (patientData.emergencyContacts) {
          for (const contact of patientData.emergencyContacts) {
            await sendEmergencyNotification(contact, emergency, medicalSummary);
          }
        }

        // Send notifications to nearby health workers
        for (const healthWorker of nearbyHealthWorkers) {
          await notifyHealthWorker(healthWorker, emergency, medicalSummary);
        }

        // Log emergency for audit
        await db.collection('auditLogs').add({
          action: 'EMERGENCY_CREATED',
          emergencyId: emergencyId,
          patientId: emergency.patientId,
          timestamp: admin.firestore.FieldValue.serverTimestamp(),
          location: emergency.location
        });

        console.log(`Emergency processed: ${emergencyId}`);
      } catch (error) {
        console.error('Error processing emergency:', error);
      }
    }),

  // Notify emergency contacts
  notifyEmergencyContacts: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { emergencyId, customMessage } = data;

    try {
      const emergencyDoc = await db.collection('emergencies').doc(emergencyId).get();
      const emergency = emergencyDoc.data();

      if (!emergency) {
        throw new functions.https.HttpsError('not-found', 'Emergency not found');
      }

      const notifications = [];

      if (emergency.medicalSummary?.emergencyContacts) {
        for (const contact of emergency.medicalSummary.emergencyContacts) {
          const notification = await sendEmergencyNotification(contact, emergency, emergency.medicalSummary, customMessage);
          notifications.push(notification);
        }
      }

      return { success: true, notifications: notifications };
    } catch (error) {
      console.error('Error notifying emergency contacts:', error);
      throw new functions.https.HttpsError('internal', 'Failed to notify emergency contacts');
    }
  }),

  // Find nearest healthcare facility
  findNearestHealthcare: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { location, facilityType } = data;

    try {
      // Query healthcare facilities (this would be enhanced with actual geospatial queries)
      let query = db.collection('healthcareFacilities')
        .where('isActive', '==', true);

      if (facilityType) {
        query = query.where('type', '==', facilityType);
      }

      const facilitiesSnapshot = await query.get();
      const facilities = facilitiesSnapshot.docs.map(doc => ({
        id: doc.id,
        ...doc.data()
      }));

      // Calculate distances and sort by proximity
      const facilitiesWithDistance = facilities.map(facility => {
        const distance = calculateDistance(location, facility.location);
        return { ...facility, distance };
      }).sort((a, b) => a.distance - b.distance);

      return facilitiesWithDistance.slice(0, 5); // Return top 5 nearest
    } catch (error) {
      console.error('Error finding nearest healthcare:', error);
      throw new functions.https.HttpsError('internal', 'Failed to find nearest healthcare');
    }
  }),

  // Track emergency response
  trackEmergencyResponse: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { emergencyId, responseUpdate } = data;

    try {
      const updateData = {
        ...responseUpdate,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedBy: context.auth.uid
      };

      await db.collection('emergencies').doc(emergencyId).update(updateData);

      // Log response update
      await db.collection('auditLogs').add({
        action: 'EMERGENCY_RESPONSE_UPDATED',
        emergencyId: emergencyId,
        updatedBy: context.auth.uid,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        update: responseUpdate
      });

      return { success: true, message: 'Emergency response updated' };
    } catch (error) {
      console.error('Error tracking emergency response:', error);
      throw new functions.https.HttpsError('internal', 'Failed to track emergency response');
    }
  })
};

// Helper functions
async function findNearbyHealthWorkers(location: any) {
  // This would use geospatial queries in a real implementation
  const healthWorkersSnapshot = await db.collection('healthWorkers')
    .where('isActive', '==', true)
    .limit(10)
    .get();

  return healthWorkersSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));
}

async function findNearestHealthcareFacility(location: any) {
  // This would use geospatial queries in a real implementation
  const facilitiesSnapshot = await db.collection('healthcareFacilities')
    .where('isActive', '==', true)
    .limit(1)
    .get();

  return facilitiesSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))[0];
}

async function sendEmergencyNotification(contact: any, emergency: any, medicalSummary: any, customMessage?: string) {
  // This would integrate with SMS/email services
  const message = customMessage || `Emergency alert for ${medicalSummary.name}. Location: ${emergency.location?.address || 'Unknown'}. Please respond immediately.`;
  
  // Log notification (in real implementation, would send actual SMS/email)
  await db.collection('notifications').add({
    type: 'EMERGENCY_CONTACT',
    recipient: contact.phoneNumber,
    message: message,
    emergencyId: emergency.id,
    sentAt: admin.firestore.FieldValue.serverTimestamp(),
    status: 'sent'
  });

  return { recipient: contact.phoneNumber, status: 'sent' };
}

async function notifyHealthWorker(healthWorker: any, emergency: any, medicalSummary: any) {
  // Send push notification to health worker
  if (healthWorker.fcmToken) {
    const message = {
      notification: {
        title: 'Emergency Alert',
        body: `Emergency for ${medicalSummary.name}. Immediate response required.`
      },
      data: {
        type: 'EMERGENCY',
        emergencyId: emergency.id,
        patientId: emergency.patientId
      },
      token: healthWorker.fcmToken
    };

    try {
      await admin.messaging().send(message);
    } catch (error) {
      console.error('Error sending push notification:', error);
    }
  }
}

function calculateDistance(loc1: any, loc2: any): number {
  // Simple distance calculation (would use proper geospatial calculation in real implementation)
  const lat1 = loc1.latitude;
  const lon1 = loc1.longitude;
  const lat2 = loc2.latitude;
  const lon2 = loc2.longitude;

  const R = 6371; // Earth's radius in km
  const dLat = (lat2 - lat1) * Math.PI / 180;
  const dLon = (lon2 - lon1) * Math.PI / 180;
  const a = Math.sin(dLat/2) * Math.sin(dLat/2) +
    Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
    Math.sin(dLon/2) * Math.sin(dLon/2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
  return R * c;
}