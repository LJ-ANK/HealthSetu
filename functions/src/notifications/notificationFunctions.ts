import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const notificationFunctions = {
  // Send vaccination reminders
  sendVaccinationReminders: functions.pubsub
    .schedule('0 9 * * *') // Run daily at 9 AM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        const today = new Date();
        const reminderDate = new Date(today.getTime() + 7 * 24 * 60 * 60 * 1000); // 7 days from now

        // Get vaccinations due in 7 days
        const vaccinationsSnapshot = await db.collection('vaccinations')
          .where('dueDate', '>=', today)
          .where('dueDate', '<=', reminderDate)
          .where('status', '==', 'PENDING')
          .get();

        const notifications = [];

        for (const vaccinationDoc of vaccinationsSnapshot.docs) {
          const vaccination = vaccinationDoc.data();
          
          // Get patient details
          const patientDoc = await db.collection('villagers').doc(vaccination.patientId).get();
          const patient = patientDoc.data();

          if (patient && patient.emergencyContacts) {
            for (const contact of patient.emergencyContacts) {
              const notification = await sendVaccinationReminder(
                contact,
                patient,
                vaccination
              );
              notifications.push(notification);
            }
          }
        }

        console.log(`Sent ${notifications.length} vaccination reminders`);
      } catch (error) {
        console.error('Error sending vaccination reminders:', error);
      }
    }),

  // Send health camp notifications
  sendHealthCampNotifications: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { campDetails, targetAreas, targetAgeGroups } = data;

    try {
      // Get patients in target areas and age groups
      let query = db.collection('villagers').where('isActive', '==', true);

      if (targetAreas && targetAreas.length > 0) {
        query = query.where('address.area', 'in', targetAreas);
      }

      const patientsSnapshot = await query.get();
      const patients = patientsSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));

      // Filter by age groups if specified
      const filteredPatients = targetAgeGroups && targetAgeGroups.length > 0
        ? patients.filter(patient => {
            const age = patient.personalInfo?.age;
            return age && targetAgeGroups.some((group: string) => isInAgeGroup(age, group));
          })
        : patients;

      const notifications = [];

      for (const patient of filteredPatients) {
        if (patient.emergencyContacts) {
          for (const contact of patient.emergencyContacts) {
            const notification = await sendHealthCampNotification(
              contact,
              patient,
              campDetails
            );
            notifications.push(notification);
          }
        }
      }

      return { success: true, notificationsSent: notifications.length };
    } catch (error) {
      console.error('Error sending health camp notifications:', error);
      throw new functions.https.HttpsError('internal', 'Failed to send health camp notifications');
    }
  }),

  // Send outbreak alerts
  sendOutbreakAlerts: functions.firestore
    .document('outbreakAlerts/{alertId}')
    .onCreate(async (snap, context) => {
      const alert = snap.data();
      const alertId = context.params.alertId;

      try {
        // Get health workers in the affected area
        const healthWorkersSnapshot = await db.collection('healthWorkers')
          .where('assignedAreas', 'array-contains', alert.area)
          .where('isActive', '==', true)
          .get();

        const healthWorkers = healthWorkersSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));

        // Get government officials
        const officialsSnapshot = await db.collection('users')
          .where('role', '==', 'GOVERNMENT_OFFICIAL')
          .where('isActive', '==', true)
          .get();

        const officials = officialsSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));

        const notifications = [];

        // Notify health workers
        for (const healthWorker of healthWorkers) {
          if (healthWorker.fcmToken) {
            const notification = await sendOutbreakAlert(healthWorker, alert, 'HEALTH_WORKER');
            notifications.push(notification);
          }
        }

        // Notify government officials
        for (const official of officials) {
          if (official.fcmToken) {
            const notification = await sendOutbreakAlert(official, alert, 'GOVERNMENT_OFFICIAL');
            notifications.push(notification);
          }
        }

        console.log(`Sent ${notifications.length} outbreak alerts for ${alertId}`);
      } catch (error) {
        console.error('Error sending outbreak alerts:', error);
      }
    }),

  // Send appointment reminders
  sendAppointmentReminders: functions.pubsub
    .schedule('0 18 * * *') // Run daily at 6 PM
    .timeZone('Asia/Kolkata')
    .onRun(async (context) => {
      try {
        const tomorrow = new Date();
        tomorrow.setDate(tomorrow.getDate() + 1);
        const startOfTomorrow = new Date(tomorrow.getFullYear(), tomorrow.getMonth(), tomorrow.getDate());
        const endOfTomorrow = new Date(startOfTomorrow.getTime() + 24 * 60 * 60 * 1000);

        // Get appointments scheduled for tomorrow
        const appointmentsSnapshot = await db.collection('appointments')
          .where('scheduledDate', '>=', startOfTomorrow)
          .where('scheduledDate', '<', endOfTomorrow)
          .where('status', '==', 'SCHEDULED')
          .get();

        const notifications = [];

        for (const appointmentDoc of appointmentsSnapshot.docs) {
          const appointment = appointmentDoc.data();
          
          // Get patient details
          const patientDoc = await db.collection('villagers').doc(appointment.patientId).get();
          const patient = patientDoc.data();

          if (patient && patient.emergencyContacts) {
            for (const contact of patient.emergencyContacts) {
              const notification = await sendAppointmentReminder(
                contact,
                patient,
                appointment
              );
              notifications.push(notification);
            }
          }
        }

        console.log(`Sent ${notifications.length} appointment reminders`);
      } catch (error) {
        console.error('Error sending appointment reminders:', error);
      }
    })
};

// Helper functions
async function sendVaccinationReminder(contact: any, patient: any, vaccination: any) {
  const message = `Vaccination reminder for ${patient.personalInfo?.name}. ${vaccination.vaccineName} is due on ${vaccination.dueDate.toDate().toLocaleDateString()}. Please visit the health center.`;

  // Create notification record
  const notificationDoc = await db.collection('notifications').add({
    type: 'VACCINATION_REMINDER',
    recipient: contact.phoneNumber,
    patientId: patient.id,
    vaccinationId: vaccination.id,
    message: message,
    sentAt: admin.firestore.FieldValue.serverTimestamp(),
    status: 'SENT'
  });

  // In a real implementation, this would send actual SMS/push notification
  console.log(`Vaccination reminder sent to ${contact.phoneNumber}: ${message}`);

  return { id: notificationDoc.id, recipient: contact.phoneNumber, type: 'VACCINATION_REMINDER' };
}

async function sendHealthCampNotification(contact: any, patient: any, campDetails: any) {
  const message = `Health camp notification: ${campDetails.name} on ${campDetails.date} at ${campDetails.location}. Free checkups available for ${patient.personalInfo?.name}.`;

  // Create notification record
  const notificationDoc = await db.collection('notifications').add({
    type: 'HEALTH_CAMP',
    recipient: contact.phoneNumber,
    patientId: patient.id,
    campId: campDetails.id,
    message: message,
    sentAt: admin.firestore.FieldValue.serverTimestamp(),
    status: 'SENT'
  });

  console.log(`Health camp notification sent to ${contact.phoneNumber}: ${message}`);

  return { id: notificationDoc.id, recipient: contact.phoneNumber, type: 'HEALTH_CAMP' };
}

async function sendOutbreakAlert(recipient: any, alert: any, recipientType: string) {
  const message = {
    notification: {
      title: 'Outbreak Alert',
      body: `${alert.riskLevel} risk outbreak detected in ${alert.area}. ${alert.caseCount} cases reported.`
    },
    data: {
      type: 'OUTBREAK_ALERT',
      alertId: alert.id,
      area: alert.area,
      riskLevel: alert.riskLevel,
      caseCount: alert.caseCount.toString()
    },
    token: recipient.fcmToken
  };

  try {
    const response = await admin.messaging().send(message);
    
    // Create notification record
    await db.collection('notifications').add({
      type: 'OUTBREAK_ALERT',
      recipientId: recipient.id,
      recipientType: recipientType,
      alertId: alert.id,
      message: message.notification.body,
      sentAt: admin.firestore.FieldValue.serverTimestamp(),
      status: 'SENT',
      fcmResponse: response
    });

    return { recipientId: recipient.id, status: 'SENT', response };
  } catch (error) {
    console.error('Error sending outbreak alert:', error);
    
    // Create failed notification record
    await db.collection('notifications').add({
      type: 'OUTBREAK_ALERT',
      recipientId: recipient.id,
      recipientType: recipientType,
      alertId: alert.id,
      message: message.notification.body,
      sentAt: admin.firestore.FieldValue.serverTimestamp(),
      status: 'FAILED',
      error: error.message
    });

    return { recipientId: recipient.id, status: 'FAILED', error: error.message };
  }
}

async function sendAppointmentReminder(contact: any, patient: any, appointment: any) {
  const appointmentDate = appointment.scheduledDate.toDate();
  const message = `Appointment reminder for ${patient.personalInfo?.name} tomorrow (${appointmentDate.toLocaleDateString()}) at ${appointmentDate.toLocaleTimeString()} with ${appointment.healthWorkerName}.`;

  // Create notification record
  const notificationDoc = await db.collection('notifications').add({
    type: 'APPOINTMENT_REMINDER',
    recipient: contact.phoneNumber,
    patientId: patient.id,
    appointmentId: appointment.id,
    message: message,
    sentAt: admin.firestore.FieldValue.serverTimestamp(),
    status: 'SENT'
  });

  console.log(`Appointment reminder sent to ${contact.phoneNumber}: ${message}`);

  return { id: notificationDoc.id, recipient: contact.phoneNumber, type: 'APPOINTMENT_REMINDER' };
}

function isInAgeGroup(age: number, ageGroup: string): boolean {
  switch (ageGroup) {
    case 'CHILDREN': return age < 18;
    case 'ADULTS': return age >= 18 && age < 60;
    case 'ELDERLY': return age >= 60;
    case 'INFANTS': return age < 2;
    case 'PREGNANT_WOMEN': return false; // Would need additional logic
    default: return false;
  }
}