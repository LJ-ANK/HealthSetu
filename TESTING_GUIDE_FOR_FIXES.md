# Testing Guide for Applied Fixes

## Quick Test Scenarios

### Test 1: Patient Registration (Data Persistence Fix)
**As Health Worker:**
1. Login as health worker
2. Navigate to Health Worker Dashboard
3. Click "Add Patient" (FAB button)
4. Fill in patient details:
   - Name: Test Patient
   - Age: 35
   - Gender: Male
   - Phone: 9876543210
   - Village: Test Village
   - Blood Group: B+
5. Click "Save Patient"
6. **Expected:** Success message, patient appears in list
7. **Verify:** Check Firebase Console > Firestore > villagers collection
8. **Result:** ✅ Patient data should be in Firestore

### Test 2: Vital Signs Recording (Data Persistence Fix)
**As Health Worker:**
1. From patient list, select a patient
2. Click "Record Vitals"
3. Enter vital signs:
   - Blood Pressure: 140/90
   - Heart Rate: 85
   - Temperature: 37.5
   - Weight: 70
4. Click "Save Vitals"
5. **Expected:** Success message, vitals saved
6. **Verify:** Check Firebase Console > Firestore > health_records collection
7. **Result:** ✅ Vital signs should be in Firestore

### Test 3: Sync Status (Crash Fix)
**As Any User:**
1. From home screen, click profile icon
2. Select "Sync Status"
3. **Expected:** Sync status screen opens without crash
4. **Verify:** Can see sync status, no error messages
5. Click back button
6. **Result:** ✅ No crash, smooth navigation

### Test 4: Health Card TTS (Feature Fix)
**As Villager:**
1. Navigate to Health Card
2. Click "View Details"
3. Click "🔊 Play Emergency Alert" button
4. **Expected:** Voice reads emergency medical information
5. Click "🔊 Read Full Card" button
6. **Expected:** Voice reads complete health card
7. **Result:** ✅ TTS works, clear audio output

### Test 5: Large Text Mode (UI Fix)
**As Villager:**
1. On detailed health card screen
2. Click "🔍 Large Text" button
3. **Expected:** Text increases to readable size, layout looks good
4. Scroll through card
5. **Verify:** All text is readable, no overlapping
6. Click "🔍 Normal Text" button
7. **Expected:** Text returns to normal size
8. **Result:** ✅ Text sizing looks professional

### Test 6: PDF Download (Feature Implementation)
**As Villager:**
1. On detailed health card screen
2. Click "📄 Download PDF" button
3. **Expected:** "Generating PDF..." message
4. **Expected:** "PDF saved to Downloads" message
5. Open file manager, go to Downloads folder
6. **Verify:** PDF file exists with name "HealthCard_[Name]_[timestamp].pdf"
7. Open PDF
8. **Verify:** Contains all health information
9. **Result:** ✅ PDF generated successfully

### Test 7: Emergency SOS (Verification)
**As Villager:**
1. Navigate to Emergency Response
2. Grant location permission if prompted
3. Select emergency type: "Medical Emergency"
4. Click "🚨 SEND SOS" button
5. Confirm in dialog
6. **Expected:** "Getting location..." message
7. **Expected:** "SOS SENT SUCCESSFULLY!" message
8. **Verify:** Check Firebase Console > Firestore > emergencies collection
9. **Verify:** Emergency alert has location coordinates
10. **Result:** ✅ SOS sent with location

## Detailed Verification Steps

### Verify Firestore Data Structure

#### Check Villagers Collection:
```
Firestore > villagers > [document_id]
Should contain:
- id: string
- personalInfo: object
  - name: string
  - age: number
  - gender: string
  - phoneNumber: string
  - village: string
  - district: string
  - state: string
- healthCard: object
  - bloodGroup: string
  - allergies: array
  - chronicConditions: array
  - currentMedications: array
- emergencyContacts: array
- createdAt: timestamp
- updatedAt: timestamp
```

#### Check Health Records Collection:
```
Firestore > health_records > [document_id]
Should contain:
- recordId: string
- patientId: string
- healthWorkerId: string
- vitalSigns: object
  - bloodPressure: object
    - systolic: number
    - diastolic: number
  - heartRate: number
  - temperature: number
  - weight: number
- visitDate: timestamp
- createdAt: timestamp
- updatedAt: timestamp
```

#### Check Emergencies Collection:
```
Firestore > emergencies > [document_id]
Should contain:
- alertId: string
- patientId: string
- location: geopoint
  - latitude: number
  - longitude: number
- emergencyType: string
- triggeredAt: number
- status: string
- medicalSummary: string (JSON)
```

## Common Issues and Solutions

### Issue: "Failed to save" error
**Solution:** 
- Check internet connection
- Verify Firebase configuration
- Check Firestore rules allow writes
- Look at logcat for detailed error

### Issue: TTS not working
**Solution:**
- Check device has TTS engine installed
- Go to Settings > Language & Input > Text-to-Speech
- Install Google TTS if needed
- Restart app

### Issue: PDF not generating
**Solution:**
- Grant storage permission
- Check Downloads folder exists
- Verify sufficient storage space
- Check logcat for errors

### Issue: Location not captured
**Solution:**
- Grant location permission
- Enable GPS/Location services
- Try outdoors for better GPS signal
- Check logcat for permission errors

## Logcat Filters for Debugging

Use these filters in Android Studio Logcat:

```
# For data persistence
HealthRecordsService|HealthCardService

# For crashes
SyncStatusActivity|DetailedHealthCard

# For emergency SOS
EmergencyService

# For all HealthSetu logs
healthsetu
```

## Expected Log Messages

### Successful Patient Registration:
```
D/HealthCardService: Villager profile saved to Firestore: [id]
```

### Successful Vital Signs Save:
```
D/HealthRecordsService: Health record saved to Firestore: [recordId]
```

### Successful TTS Initialization:
```
D/DetailedHealthCard: TTS initialized successfully
```

### Successful PDF Generation:
```
D/DetailedHealthCard: PDF saved to: /storage/emulated/0/Download/HealthCard_[name]_[timestamp].pdf
```

### Successful Emergency SOS:
```
D/EmergencyService: Notification queued for [recipientId]: Emergency Alert
```

## Performance Benchmarks

- Patient registration: < 3 seconds
- Vital signs save: < 2 seconds
- PDF generation: < 5 seconds
- Emergency SOS: < 5 seconds (with location)
- TTS initialization: < 2 seconds

## Rollback Instructions

If any fix causes issues:

1. **Revert specific file:**
   ```bash
   git checkout HEAD -- app/src/main/java/com/example/healthsetu/services/HealthRecordsServiceImpl.kt
   ```

2. **Revert all changes:**
   ```bash
   git reset --hard HEAD
   ```

3. **Check git log:**
   ```bash
   git log --oneline
   ```

## Next Testing Phase

After verifying these fixes work:
1. Test UI layout fixes (when implemented)
2. Test bottom navigation (when implemented)
3. Test household vitals (when implemented)
4. Perform end-to-end user journey tests
5. Conduct performance testing
6. Test offline scenarios

## Success Criteria

✅ All 7 test scenarios pass
✅ No crashes during normal usage
✅ Data persists to Firestore
✅ Features work as expected
✅ User feedback is positive
✅ Performance meets benchmarks

## Report Issues

If you find issues:
1. Note the exact steps to reproduce
2. Capture logcat output
3. Take screenshots if UI-related
4. Note device model and Android version
5. Check Firestore console for data
