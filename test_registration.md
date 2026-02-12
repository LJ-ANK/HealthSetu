# Registration and Login Test Guide

## Steps to Fix and Test

### 1. Deploy Firebase Rules (Manual)
Since Firebase CLI is not available, you need to:
1. Go to [Firebase Console](https://console.firebase.google.com)
2. Select your HealthSetu project
3. Go to Firestore Database > Rules
4. Replace the existing rules with the updated rules from `firestore.rules`
5. Click "Publish"

### 2. Test Registration Flow

#### Test Case 1: Villager Registration
1. Open the app
2. Click "Register" 
3. Fill in:
   - Name: "Test Villager"
   - Phone: "9876543210"
   - Village: "Test Village"
   - State: "Gujarat"
   - District: "Ahmedabad"
   - PIN: "123456"
   - Select "Villager" role
   - Check terms and conditions
4. Click "Create Account"
5. Should succeed and navigate to home screen

#### Test Case 2: Health Worker Registration
1. Follow same steps but select "Health Worker" role
2. Fill additional fields:
   - Organization: "Test PHC"
   - Designation: "ASHA Worker"
   - Confirm PIN: "123456"

#### Test Case 3: Doctor Registration
1. Follow same steps but select "Doctor" role
2. Fill additional fields:
   - Hospital: "Test Hospital"
   - Specialization: "General Medicine"
   - License: "MH12345"
   - Confirm PIN: "123456"

### 3. Test Login Flow

#### After successful registration:
1. Logout from profile menu
2. Try logging in with:
   - Phone: Same number used for registration
   - PIN: Same PIN used for registration
   - Role: Same role selected during registration
3. Should succeed and show appropriate home screen

### 4. Verify Home Screen

#### For Villager:
- Should see header with user name and role
- Should see 4 cards: Health Card, Book Checkup, Medical Records, Health Alerts
- Should see Emergency SOS button
- All cards should be clickable

#### For Health Worker:
- Should see different set of cards for health worker functions

#### For Doctor:
- Should see doctor-specific cards

## Expected Results

✅ Registration should work without "Permission Denied" error
✅ Login should work with correct credentials
✅ Home screen should show role-appropriate content
✅ Navigation between screens should work
✅ Emergency SOS should capture location and send to Firebase

## If Issues Persist

1. Check Firebase Console > Authentication to see if users are being created
2. Check Firestore Database to see if user documents are being saved
3. Check browser console in Firebase Console for any rule errors
4. Verify internet connection and Firebase project configuration