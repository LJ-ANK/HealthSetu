import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const syncFunctions = {
  // Process sync queue
  processSyncQueue: functions.pubsub
    .schedule('*/5 * * * *') // Run every 5 minutes
    .onRun(async (context) => {
      try {
        // Get pending sync items
        const syncQueueSnapshot = await db.collection('syncQueue')
          .where('status', '==', 'PENDING')
          .where('retryCount', '<', 3)
          .orderBy('timestamp')
          .limit(100)
          .get();

        const processedItems = [];

        for (const syncDoc of syncQueueSnapshot.docs) {
          const syncItem = syncDoc.data();
          
          try {
            await processSyncItem(syncItem);
            
            // Mark as completed
            await syncDoc.ref.update({
              status: 'COMPLETED',
              processedAt: admin.firestore.FieldValue.serverTimestamp()
            });

            processedItems.push(syncItem.id);
          } catch (error) {
            console.error(`Error processing sync item ${syncItem.id}:`, error);
            
            // Increment retry count
            await syncDoc.ref.update({
              retryCount: admin.firestore.FieldValue.increment(1),
              lastError: error.message,
              lastRetryAt: admin.firestore.FieldValue.serverTimestamp()
            });

            // Mark as failed if max retries reached
            if (syncItem.retryCount >= 2) {
              await syncDoc.ref.update({
                status: 'FAILED'
              });
            }
          }
        }

        console.log(`Processed ${processedItems.length} sync items`);
      } catch (error) {
        console.error('Error processing sync queue:', error);
      }
    }),

  // Resolve data conflicts
  resolveDataConflicts: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { conflictId, resolution } = data;

    try {
      const conflictDoc = await db.collection('dataConflicts').doc(conflictId).get();
      const conflict = conflictDoc.data();

      if (!conflict) {
        throw new functions.https.HttpsError('not-found', 'Conflict not found');
      }

      // Apply resolution based on strategy
      const resolvedData = await applyConflictResolution(conflict, resolution);

      // Update the target document with resolved data
      await db.collection(conflict.collection).doc(conflict.documentId).update(resolvedData);

      // Mark conflict as resolved
      await conflictDoc.ref.update({
        status: 'RESOLVED',
        resolution: resolution,
        resolvedBy: context.auth.uid,
        resolvedAt: admin.firestore.FieldValue.serverTimestamp(),
        resolvedData: resolvedData
      });

      // Log resolution for audit
      await db.collection('auditLogs').add({
        action: 'CONFLICT_RESOLVED',
        conflictId: conflictId,
        resolvedBy: context.auth.uid,
        resolution: resolution,
        timestamp: admin.firestore.FieldValue.serverTimestamp()
      });

      return { success: true, resolvedData };
    } catch (error) {
      console.error('Error resolving data conflict:', error);
      throw new functions.https.HttpsError('internal', 'Failed to resolve conflict');
    }
  }),

  // Cleanup old sync data
  cleanupOldSyncData: functions.pubsub
    .schedule('0 2 * * 0') // Run weekly on Sunday at 2 AM
    .onRun(async (context) => {
      try {
        const thirtyDaysAgo = new Date();
        thirtyDaysAgo.setDate(thirtyDaysAgo.getDate() - 30);

        // Delete completed sync queue items older than 30 days
        const oldSyncItemsSnapshot = await db.collection('syncQueue')
          .where('status', '==', 'COMPLETED')
          .where('processedAt', '<', thirtyDaysAgo)
          .get();

        const batch = db.batch();
        oldSyncItemsSnapshot.docs.forEach(doc => {
          batch.delete(doc.ref);
        });

        await batch.commit();

        // Delete resolved conflicts older than 30 days
        const oldConflictsSnapshot = await db.collection('dataConflicts')
          .where('status', '==', 'RESOLVED')
          .where('resolvedAt', '<', thirtyDaysAgo)
          .get();

        const conflictBatch = db.batch();
        oldConflictsSnapshot.docs.forEach(doc => {
          conflictBatch.delete(doc.ref);
        });

        await conflictBatch.commit();

        console.log(`Cleaned up ${oldSyncItemsSnapshot.size} sync items and ${oldConflictsSnapshot.size} conflicts`);
      } catch (error) {
        console.error('Error cleaning up old sync data:', error);
      }
    })
};

// Helper functions
async function processSyncItem(syncItem: any) {
  const { entityType, entityId, operation, data, userId } = syncItem;

  switch (operation) {
    case 'CREATE':
      await db.collection(entityType).doc(entityId).set({
        ...JSON.parse(data),
        syncedAt: admin.firestore.FieldValue.serverTimestamp()
      });
      break;

    case 'UPDATE':
      // Check for conflicts before updating
      const existingDoc = await db.collection(entityType).doc(entityId).get();
      if (existingDoc.exists) {
        const existingData = existingDoc.data();
        const newData = JSON.parse(data);

        // Check if there's a conflict (server version is newer)
        if (existingData.updatedAt && newData.updatedAt && 
            existingData.updatedAt.toMillis() > newData.updatedAt) {
          
          // Create conflict record
          await db.collection('dataConflicts').add({
            collection: entityType,
            documentId: entityId,
            serverData: existingData,
            clientData: newData,
            userId: userId,
            status: 'PENDING',
            createdAt: admin.firestore.FieldValue.serverTimestamp()
          });

          throw new Error('Data conflict detected');
        }
      }

      await db.collection(entityType).doc(entityId).update({
        ...JSON.parse(data),
        syncedAt: admin.firestore.FieldValue.serverTimestamp()
      });
      break;

    case 'DELETE':
      await db.collection(entityType).doc(entityId).update({
        isDeleted: true,
        deletedAt: admin.firestore.FieldValue.serverTimestamp(),
        syncedAt: admin.firestore.FieldValue.serverTimestamp()
      });
      break;

    default:
      throw new Error(`Unknown sync operation: ${operation}`);
  }
}

async function applyConflictResolution(conflict: any, resolution: any) {
  const { strategy, selectedFields } = resolution;

  switch (strategy) {
    case 'USE_SERVER':
      return conflict.serverData;

    case 'USE_CLIENT':
      return conflict.clientData;

    case 'MERGE':
      // Merge data with server data taking precedence for conflicts
      return {
        ...conflict.clientData,
        ...conflict.serverData,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      };

    case 'FIELD_LEVEL':
      // Use selected fields from either server or client
      const resolvedData = {};
      
      Object.keys(selectedFields).forEach(field => {
        const source = selectedFields[field]; // 'server' or 'client'
        if (source === 'server') {
          resolvedData[field] = conflict.serverData[field];
        } else {
          resolvedData[field] = conflict.clientData[field];
        }
      });

      return {
        ...resolvedData,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      };

    case 'MEDICAL_PRIORITY':
      // Medical data takes precedence over non-medical data
      const medicalFields = [
        'vitalSigns', 'symptoms', 'diagnosis', 'treatment', 
        'medications', 'allergies', 'chronicConditions'
      ];

      const priorityResolved = { ...conflict.clientData };

      medicalFields.forEach(field => {
        if (conflict.serverData[field] !== undefined) {
          priorityResolved[field] = conflict.serverData[field];
        }
      });

      return {
        ...priorityResolved,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      };

    default:
      throw new Error(`Unknown resolution strategy: ${strategy}`);
  }
}