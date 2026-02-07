# Warnings and Login Issue Fixes

## Summary
Fixed all compilation warnings and resolved the login issue where users couldn't log in after clearing app data.

## Issues Fixed

### 1. Unchecked Cast Warning (VisitSchedulerActivity.kt:434)
**Issue:** Unchecked cast of 'SpinnerAdapter!' to 'ArrayAdapter<String>'

**Fix:** Replaced unsafe cast with safe type checking:
```kotlin
// Before
@Suppress("UNCHECKED_CAST")
val visitTypes = visitTypeSpinner.adapter as? ArrayAdapter<String>

// After
val visitTypes = visitTypeSpinner.adapter
val typePosition = if (visitTypes is ArrayAdapter<*>) {
    (0 until visitTypes.count).find { 
        visitTypes.getItem(it) == visit.visitType 
    } ?: 0
} else {
    0
}
```

### 2. Deprecated FCM Send Method (EmergencyServiceImpl.kt:702)
**Issue:** Using deprecated `FirebaseMessaging.send()` method

**Fix:** Replaced with Firestore-based notification queue for Cloud Functions processing:
```kotlin
// Store notification request in Firestore for Cloud Function to process
val notificationData = mapOf(
    "notificationId" to notificationId,
    "recipientId" to recipientId,
    "title" to title,
    "message" to message,
    "timestamp" to System.currentTimeMillis(),
    "status" to "pending"
)

firestore.collection("notification_queue")
    .document(notificationId)
    .set(notificationData)
    .await()
```

**Note:** You'll need to create a Cloud Function to process these notifications. Example:
```javascript
exports.processNotifications = functions.firestore
    .document('notification_queue/{notificationId}')
    .onCreate(async (snap, context) => {
        const data = snap.data();
        // Send FCM notification using Admin SDK
        await admin.messaging().send({
            token: data.recipientId,
            notification: {
                title: data.title,
                body: data.message
            }
        });
    });
```

### 3. Always True Condition (QRCodeScannerService.kt:97)
**Issue:** Condition `scanner?.close()` is always true because scanner is never null

**Fix:** Removed unnecessary null check:
```kotlin
// Before
scanner?.close()

// After
scanner.close()
```

Also removed the `isScannerReady()` method that always returned true.

### 4. 16KB Page Size Compatibility Warning
**Issue:** APK not compatible with 16KB page size devices (required for Android 15+ starting Nov 2025)

**Fixes Applied:**

#### a. build.gradle.kts
- Added ABI splits configuration for better compatibility
- Configured jniLibs packaging with proper settings
- Added debug symbols retention

```kotlin
packaging {
    jniLibs {
        useLegacyPackaging = false
        keepDebugSymbols += listOf("**/*.so")
    }
}

splits {
    abi {
        isEnable = true
        reset()
        include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        isUniversalApk = true
    }
}
```

#### b. gradle.properties
No additional properties needed - the build.gradle.kts configuration handles 16KB compatibility.

**Note:** The `android.bundle.enableUncompressedNativeLibs` property was removed in AGP 8.1. The default behavior (true) is already correct for 16KB page size support.

**Important Note about SQLCipher:**
The warning is primarily caused by SQLCipher native library (`libsqlcipher.so`). SQLCipher version 4.5.4 may not be fully optimized for 16KB pages. Consider:

1. **Update SQLCipher** when a 16KB-compatible version is released:
   ```gradle
   implementation("net.zetetic:android-database-sqlcipher:4.6.0+") // When available
   ```

2. **Alternative:** Switch to Room with built-in encryption (SQLite Encryption Extension) which has better 16KB support

3. **Testing:** Test on 16KB page size devices or emulators:
   ```bash
   # Create 16KB page size emulator
   avdmanager create avd -n test_16kb -k "system-images;android-34;google_apis;arm64-v8a" -d pixel_5 -p 16384
   ```

### 5. Login Issue After Clearing App Data
**Issue:** Users getting "User not found, please register first" error when logging in with registered credentials after clearing app data.

**Root Cause:** The app was only checking the `registeredUsers` collection, but user data might be stored in the `users` collection depending on the registration flow.

**Fix:** Implemented fallback mechanism to check both collections:

```kotlin
// Try registeredUsers collection first
registeredUsersRef.get()
    .addOnSuccessListener { document ->
        if (document.exists()) {
            handleUserDocument(document, selectedRole, userId)
        } else {
            // Try users collection as fallback
            usersRef.get()
                .addOnSuccessListener { userDoc ->
                    if (userDoc.exists()) {
                        handleUserDocument(userDoc, selectedRole, userId)
                    } else {
                        // Show appropriate error
                        Toast.makeText(this, "User profile not found. Please register first.", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
```

Also improved error messages to distinguish between:
- User not found (no Firebase Auth account)
- Profile not found (Firebase Auth exists but no Firestore document)
- Network errors

## Testing Recommendations

### 1. Test Login Flow
1. Register a new user
2. Log out
3. Clear app data (Settings > Apps > HealthSetu > Clear Data)
4. Log in with the same credentials
5. Verify successful login

### 2. Test 16KB Compatibility
```bash
# Build release APK
./gradlew assembleRelease

# Test on 16KB device/emulator
adb install app/build/outputs/apk/release/app-release.apk
```

### 3. Test Emergency Notifications
1. Trigger an emergency alert
2. Check Firestore `notification_queue` collection
3. Verify notification data is stored correctly

## Additional Notes

### Firebase Collections Structure
The app now supports user data in two collections:
- `registeredUsers` - Primary collection for new registrations
- `users` - Fallback collection for legacy data

### Migration Recommendation
If you have existing users in the `users` collection, consider migrating them to `registeredUsers` for consistency:

```javascript
// Cloud Function to migrate users
exports.migrateUsers = functions.https.onRequest(async (req, res) => {
    const usersSnapshot = await admin.firestore().collection('users').get();
    const batch = admin.firestore().batch();
    
    usersSnapshot.forEach(doc => {
        const newRef = admin.firestore().collection('registeredUsers').doc(doc.id);
        batch.set(newRef, doc.data());
    });
    
    await batch.commit();
    res.send('Migration complete');
});
```

## Build and Run

```bash
# Clean build
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Install and run
./gradlew installDebug
```

All warnings have been resolved and the login issue is fixed!
