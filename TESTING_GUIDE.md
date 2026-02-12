# HealthSetu Testing Guide

## Pre-Testing Checklist

### 1. Build the App
```bash
# Clean previous builds
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Or build and install directly
./gradlew installDebug
```

### 2. Verify Firebase Configuration
- Ensure `google-services.json` is in `app/` directory
- Check Firebase Console for project setup
- Verify Firestore collections exist:
  - `registeredUsers`
  - `users` (for legacy support)
  - `notification_queue` (for emergency notifications)

## Test Scenarios

### Test 1: New User Registration
**Objective:** Verify new users can register successfully

**Steps:**
1. Launch the app
2. Tap "Create Account" / "Register"
3. Select role (Villager/Health Worker/Doctor)
4. Fill in all required fields:
   - Name
   - Phone (10 digits)
   - Village/City
   - State
   - District
   - PIN (6 digits)
5. Accept terms and conditions
6. Tap "Create Account"

**Expected Results:**
- ✓ Registration succeeds
- ✓ User is redirected to Home screen
- ✓ User data is saved in Firestore `registeredUsers` collection
- ✓ Firebase Auth account is created

**Verification:**
```bash
# Check Firestore
# Firebase Console > Firestore Database > registeredUsers
# Should see new document with user's UID
```

---

### Test 2: Login with Existing Account
**Objective:** Verify existing users can log in

**Steps:**
1. Launch the app
2. Select correct role
3. Enter phone number (without +91)
4. Enter PIN
5. Tap "Sign In"

**Expected Results:**
- ✓ Login succeeds
- ✓ Welcome message shows user's name
- ✓ Redirected to Home screen
- ✓ Last login timestamp updated in Firestore

---

### Test 3: Login After Clearing App Data (CRITICAL FIX)
**Objective:** Verify the login fix works after clearing app data

**Steps:**
1. Register a new user (or use existing)
2. Log out
3. Go to Settings > Apps > HealthSetu > Storage
4. Tap "Clear Data" and confirm
5. Launch the app again
6. Log in with the same credentials

**Expected Results:**
- ✓ Login succeeds (NOT "User not found" error)
- ✓ User data is retrieved from Firestore
- ✓ App functions normally

**What Was Fixed:**
- App now checks both `registeredUsers` and `users` collections
- Better error messages distinguish between auth and profile issues
- Fallback mechanism ensures users can always log in

---

### Test 4: Role-Based Access
**Objective:** Verify role validation works

**Steps:**
1. Register as "Villager"
2. Log out
3. Try to log in selecting "Doctor" role
4. Enter same credentials

**Expected Results:**
- ✓ Login fails with message: "Wrong role selected. Your role is: villager"
- ✓ User is signed out
- ✓ Can log in successfully with correct role

---

### Test 5: Language Selection
**Objective:** Verify multi-language support

**Steps:**
1. Launch the app
2. Tap on language chips (English/Hindi/Gujarati)
3. Observe UI text changes
4. Register/Login in different languages

**Expected Results:**
- ✓ UI text changes to selected language
- ✓ All screens respect language selection
- ✓ Language preference is saved

---

### Test 6: Emergency SOS (Warning Fix Verification)
**Objective:** Verify emergency notifications work with new implementation

**Steps:**
1. Log in as any user
2. Navigate to Emergency section
3. Trigger SOS alert
4. Check Firestore

**Expected Results:**
- ✓ Emergency alert is created
- ✓ Notification is queued in `notification_queue` collection
- ✓ No deprecated method warnings
- ✓ Location is captured

**Verification:**
```bash
# Check Firestore
# Firebase Console > Firestore Database > notification_queue
# Should see new document with:
# - notificationId
# - recipientId
# - title
# - message
# - status: "pending"
```

**Note:** For notifications to be sent, deploy the Cloud Function:
```javascript
// functions/src/notifications/notificationProcessor.ts
exports.processNotifications = functions.firestore
    .document('notification_queue/{notificationId}')
    .onCreate(async (snap, context) => {
        const data = snap.data();
        await admin.messaging().send({
            token: data.recipientId,
            notification: {
                title: data.title,
                body: data.message
            }
        });
        await snap.ref.update({ status: 'sent' });
    });
```

---

### Test 7: QR Code Scanning (Warning Fix Verification)
**Objective:** Verify QR code scanner works without warnings

**Steps:**
1. Log in as Health Worker or Doctor
2. Navigate to QR Scanner
3. Scan a health card QR code
4. Verify patient data loads

**Expected Results:**
- ✓ Scanner initializes without errors
- ✓ QR codes are detected
- ✓ No "always true" condition warnings
- ✓ Scanner closes properly

---

### Test 8: Visit Scheduler (Warning Fix Verification)
**Objective:** Verify visit scheduler works without cast warnings

**Steps:**
1. Log in as Health Worker
2. Navigate to Patient Details
3. Tap "Schedule Visit"
4. Fill in visit details
5. Save visit
6. Edit an existing visit

**Expected Results:**
- ✓ Visit type spinner works correctly
- ✓ No unchecked cast warnings
- ✓ Edit functionality works
- ✓ Visit data is saved

---

## Performance Testing

### Test 9: Offline Functionality
**Objective:** Verify app works offline

**Steps:**
1. Log in with internet connection
2. Turn off WiFi and mobile data
3. Navigate through app
4. Try to view health records
5. Turn internet back on

**Expected Results:**
- ✓ Cached data is accessible offline
- ✓ Offline banner is displayed
- ✓ Data syncs when connection is restored

---

### Test 10: 16KB Page Size Compatibility
**Objective:** Verify app works on 16KB page size devices

**Requirements:**
- Android 15+ device or emulator with 16KB page size

**Steps:**
1. Build release APK
2. Install on 16KB device
3. Launch and test all features

**Expected Results:**
- ✓ App installs successfully
- ✓ No crashes related to native libraries
- ✓ All features work normally

**Build Commands:**
```bash
# Build release APK
./gradlew assembleRelease

# Check APK
zipinfo -v app/build/outputs/apk/release/app-release.apk | grep "lib/"

# Install on device
adb install app/build/outputs/apk/release/app-release.apk
```

**Note:** SQLCipher library may show warnings. Monitor for updates:
- Current version: 4.5.4
- Check for 16KB-compatible version at: https://github.com/sqlcipher/android-database-sqlcipher

---

## Regression Testing

### Test 11: Data Persistence
**Objective:** Verify data is saved correctly

**Steps:**
1. Register a new villager
2. Add health records
3. Add emergency contacts
4. Close app completely
5. Reopen app
6. Log in

**Expected Results:**
- ✓ All data is preserved
- ✓ Health records are visible
- ✓ Emergency contacts are saved

---

### Test 12: Multi-User Support
**Objective:** Verify multiple users can use the app

**Steps:**
1. Register User A (Villager)
2. Log out
3. Register User B (Health Worker)
4. Log out
5. Log in as User A
6. Log out
7. Log in as User B

**Expected Results:**
- ✓ Each user has separate data
- ✓ No data mixing between users
- ✓ Correct role-based features for each user

---

## Error Handling Testing

### Test 13: Network Errors
**Objective:** Verify graceful error handling

**Steps:**
1. Turn off internet
2. Try to register
3. Try to log in
4. Try to sync data

**Expected Results:**
- ✓ Appropriate error messages
- ✓ No app crashes
- ✓ Retry options available

---

### Test 14: Invalid Input Validation
**Objective:** Verify input validation works

**Steps:**
1. Try to register with:
   - Empty fields
   - Invalid phone (less than 10 digits)
   - Short PIN (less than 6 digits)
   - Mismatched PINs
2. Try to log in with:
   - Empty fields
   - Wrong credentials

**Expected Results:**
- ✓ Validation errors are shown
- ✓ Specific error messages for each field
- ✓ No crashes

---

## Security Testing

### Test 15: Authentication Security
**Objective:** Verify authentication is secure

**Steps:**
1. Try to access Home screen without logging in
2. Try to access other user's data
3. Verify session timeout

**Expected Results:**
- ✓ Redirected to login if not authenticated
- ✓ Cannot access other users' data
- ✓ Session is maintained securely

---

## Test Results Template

```markdown
## Test Results - [Date]

### Environment
- Device: [Device Name]
- Android Version: [Version]
- App Version: [Version]
- Build Type: [Debug/Release]

### Test Results

| Test # | Test Name | Status | Notes |
|--------|-----------|--------|-------|
| 1 | New User Registration | ✓ PASS | |
| 2 | Login with Existing Account | ✓ PASS | |
| 3 | Login After Clearing Data | ✓ PASS | Fixed! |
| 4 | Role-Based Access | ✓ PASS | |
| 5 | Language Selection | ✓ PASS | |
| 6 | Emergency SOS | ✓ PASS | No warnings |
| 7 | QR Code Scanning | ✓ PASS | No warnings |
| 8 | Visit Scheduler | ✓ PASS | No warnings |
| 9 | Offline Functionality | ✓ PASS | |
| 10 | 16KB Compatibility | ⚠ WARN | SQLCipher warning |
| 11 | Data Persistence | ✓ PASS | |
| 12 | Multi-User Support | ✓ PASS | |
| 13 | Network Errors | ✓ PASS | |
| 14 | Invalid Input | ✓ PASS | |
| 15 | Authentication Security | ✓ PASS | |

### Issues Found
- None (or list any issues)

### Recommendations
- Update SQLCipher when 16KB-compatible version is available
- Deploy Cloud Function for emergency notifications
```

---

## Automated Testing

### Run Unit Tests
```bash
# Run all unit tests
./gradlew test

# Run specific test
./gradlew test --tests "AuthenticationServiceTest"

# Run with coverage
./gradlew testDebugUnitTest jacocoTestReport
```

### Run Instrumented Tests
```bash
# Run all instrumented tests
./gradlew connectedAndroidTest

# Run specific test
./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.healthsetu.ExampleInstrumentedTest
```

---

## Troubleshooting

### Build Fails
```bash
# Clean and rebuild
./gradlew clean build --refresh-dependencies

# Clear Gradle cache
rm -rf ~/.gradle/caches/
./gradlew clean build
```

### App Crashes on Launch
1. Check logcat: `adb logcat | grep HealthSetu`
2. Verify Firebase configuration
3. Check for missing dependencies

### Login Issues
1. Verify Firebase Auth is enabled
2. Check Firestore rules allow read/write
3. Verify user document exists in Firestore
4. Check both `registeredUsers` and `users` collections

### 16KB Warnings
- Expected with current SQLCipher version
- App will still work on 16KB devices
- Update SQLCipher when compatible version is available

---

## Success Criteria

All tests should pass with:
- ✓ No compilation warnings
- ✓ No runtime crashes
- ✓ Login works after clearing app data
- ✓ All features functional
- ✓ Good user experience

## Next Steps

1. Complete all test scenarios
2. Document any issues found
3. Deploy Cloud Functions for notifications
4. Monitor for SQLCipher updates
5. Prepare for production release
