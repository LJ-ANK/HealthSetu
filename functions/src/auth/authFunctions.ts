import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

const db = admin.firestore();

export const authFunctions = {
  // Triggered when a new user is created
  onUserCreate: functions.auth.user().onCreate(async (user) => {
    try {
      // Create user profile document
      await db.collection('users').doc(user.uid).set({
        uid: user.uid,
        email: user.email,
        phoneNumber: user.phoneNumber,
        displayName: user.displayName,
        role: 'VILLAGER', // Default role
        isActive: true,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        lastLoginAt: null,
        profileCompleted: false,
        emailVerified: user.emailVerified,
        phoneVerified: !!user.phoneNumber
      });

      // Log user creation for audit
      await db.collection('auditLogs').add({
        action: 'USER_CREATED',
        userId: user.uid,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        details: {
          email: user.email,
          phoneNumber: user.phoneNumber
        }
      });

      console.log(`User profile created for ${user.uid}`);
    } catch (error) {
      console.error('Error creating user profile:', error);
    }
  }),

  // Triggered when a user is deleted
  onUserDelete: functions.auth.user().onDelete(async (user) => {
    try {
      // Soft delete user profile (don't actually delete for audit purposes)
      await db.collection('users').doc(user.uid).update({
        isActive: false,
        deletedAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      });

      // Log user deletion for audit
      await db.collection('auditLogs').add({
        action: 'USER_DELETED',
        userId: user.uid,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        details: {
          email: user.email,
          phoneNumber: user.phoneNumber
        }
      });

      console.log(`User profile deactivated for ${user.uid}`);
    } catch (error) {
      console.error('Error deactivating user profile:', error);
    }
  }),

  // Validate and update user role
  validateUserRole: functions.https.onCall(async (data, context) => {
    // Check if user is authenticated
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { userId, newRole, requestedBy } = data;

    try {
      // Check if the requesting user has permission to change roles
      const requestingUserDoc = await db.collection('users').doc(context.auth.uid).get();
      const requestingUser = requestingUserDoc.data();

      if (!requestingUser || !['GOVERNMENT_OFFICIAL', 'ADMIN'].includes(requestingUser.role)) {
        throw new functions.https.HttpsError('permission-denied', 'Insufficient permissions to change user role');
      }

      // Validate the new role
      const validRoles = ['VILLAGER', 'HEALTH_WORKER', 'ASHA', 'ANM', 'DOCTOR', 'GOVERNMENT_OFFICIAL'];
      if (!validRoles.includes(newRole)) {
        throw new functions.https.HttpsError('invalid-argument', 'Invalid role specified');
      }

      // Update user role
      await db.collection('users').doc(userId).update({
        role: newRole,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        roleUpdatedBy: context.auth.uid,
        roleUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
      });

      // Log role change for audit
      await db.collection('auditLogs').add({
        action: 'ROLE_CHANGED',
        userId: userId,
        performedBy: context.auth.uid,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        details: {
          newRole: newRole,
          requestedBy: requestedBy
        }
      });

      return { success: true, message: 'Role updated successfully' };
    } catch (error) {
      console.error('Error updating user role:', error);
      throw new functions.https.HttpsError('internal', 'Failed to update user role');
    }
  }),

  // Update user profile
  updateUserProfile: functions.https.onCall(async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError('unauthenticated', 'User must be authenticated');
    }

    const { profileData } = data;
    const userId = context.auth.uid;

    try {
      // Validate profile data
      const allowedFields = [
        'displayName', 'phoneNumber', 'address', 'dateOfBirth', 
        'gender', 'bloodGroup', 'emergencyContacts', 'medicalHistory',
        'allergies', 'chronicConditions', 'currentMedications'
      ];

      const updateData: any = {
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      };

      // Only include allowed fields
      Object.keys(profileData).forEach(key => {
        if (allowedFields.includes(key)) {
          updateData[key] = profileData[key];
        }
      });

      // Update user profile
      await db.collection('users').doc(userId).update(updateData);

      // Mark profile as completed if key fields are present
      if (profileData.displayName && profileData.phoneNumber && profileData.dateOfBirth) {
        await db.collection('users').doc(userId).update({
          profileCompleted: true
        });
      }

      // Log profile update for audit
      await db.collection('auditLogs').add({
        action: 'PROFILE_UPDATED',
        userId: userId,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
        details: {
          updatedFields: Object.keys(updateData)
        }
      });

      return { success: true, message: 'Profile updated successfully' };
    } catch (error) {
      console.error('Error updating user profile:', error);
      throw new functions.https.HttpsError('internal', 'Failed to update profile');
    }
  })
};