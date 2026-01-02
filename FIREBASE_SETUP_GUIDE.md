# Firebase Setup Guide for HealthSetu

## 📋 Overview
This guide will help you set up Firebase for HealthSetu, including:
- Firebase Authentication (for user login)
- Cloud Firestore (for database)
- Firebase Storage (for images/documents)
- Firebase Cloud Messaging (for notifications)

---

## 🚀 Step-by-Step Setup

### **Step 1: Create Firebase Project**

1. **Go to Firebase Console**
   - Visit: https://console.firebase.google.com/
   - Sign in with your Google account

2. **Create New Project**
   - Click "Add project" or "Create a project"
   - Enter project name: **HealthSetu**
   - Click "Continue"

3. **Google Analytics** (Optional but recommended)
   - Enable Google Analytics: **Yes** (recommended)
   - Choose or create Analytics account
   - Click "Create project"
   - Wait for project creation (takes ~30 seconds)

4. **Project Created!**
   - Click "Continue" when ready

---

### **Step 2: Add Android App to Firebase**

1. **Register Your App**
   - In Firebase Console, click the **Android icon** (robot)
   - Or go to Project Settings → Your apps → Add app → Android

2. **Fill in App Details**
   - **Android package name**: `com.example.healthsetu`
     (This MUST match your app's package name in AndroidManifest.xml)
   - **App nickname** (optional): HealthSetu
   - **Debug signing certificate SHA-1** (optional for now, needed later for Auth)
   - Click "Register app"

3. **Download google-services.json**
   - Click "Download google-services.json"
   - **IMPORTANT**: Save this file, you'll need it in Step 3

4. **Click "Next"** through the remaining steps
   - We'll configure the SDK manually in the next steps

---

### **Step 3: Add google-services.json to Your Project**

1. **Locate the Downloaded File**
   - Find `google-services.json` in your Downloads folder

2. **Copy to Project**
   - Copy the file to: `HealthSetu/app/` directory
   - **Path**: `C:\Users\KIRTAN\AndroidStudioProjects\HealthSetu\app\google-services.json`

3. **Verify Location**
   - In Android Studio, you should see it in the `app` folder (same level as `build.gradle.kts`)

---

### **Step 4: Update Gradle Files**

#### **A. Project-level build.gradle.kts**

File: `HealthSetu/build.gradle.kts`

Add Google services plugin to dependencies:

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    id("com.google.gms.google-services") version "4.4.0" apply false
}
```

#### **B. App-level build.gradle.kts**

File: `HealthSetu/app/build.gradle.kts`

1. Add plugin at the top:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services")
}
```

2. Add Firebase dependencies in the `dependencies` block:
```kotlin
dependencies {
    // ... existing dependencies ...
    
    // Firebase BoM (Bill of Materials)
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    
    // Firebase Authentication
    implementation("com.google.firebase:firebase-auth-ktx")
    
    // Cloud Firestore
    implementation("com.google.firebase:firebase-firestore-ktx")
    
    // Firebase Storage
    implementation("com.google.firebase:firebase-storage-ktx")
    
    // Firebase Cloud Messaging
    implementation("com.google.firebase:firebase-messaging-ktx")
    
    // Firebase Analytics
    implementation("com.google.firebase:firebase-analytics-ktx")
    
    // Coroutines for async operations
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
}
```

---

### **Step 5: Enable Firebase Services**

#### **A. Enable Authentication**

1. In Firebase Console, go to **Build → Authentication**
2. Click "Get started"
3. Go to **Sign-in method** tab
4. Enable the following providers:
   - **Email/Password** - Click, toggle "Enable", Save
   - **Phone** (for OTP login) - Click, toggle "Enable", Save
     - Note: Phone auth requires SHA-1 certificate

#### **B. Enable Cloud Firestore**

1. In Firebase Console, go to **Build → Firestore Database**
2. Click "Create database"
3. Choose mode:
   - **Start in test mode** (for development)
   - Later change to production mode with proper security rules
4. Choose location: **asia-south1** (Mumbai) - closest to India
5. Click "Enable"

#### **C. Enable Firebase Storage**

1. In Firebase Console, go to **Build → Storage**
2. Click "Get started"
3. Choose mode:
   - **Start in test mode** (for development)
4. Choose location: **asia-south1** (Mumbai)
5. Click "Done"

#### **D. Enable Cloud Messaging**

1. In Firebase Console, go to **Build → Cloud Messaging**
2. It's automatically enabled
3. Note the **Server key** for later use

---

### **Step 6: Configure Firestore Database Structure**

#### **Recommended Database Schema**

```
healthsetu (root)
│
├── users/
│   ├── {userId}/
│   │   ├── role: "villager" | "health_worker" | "doctor"
│   │   ├── name: string
│   │   ├── phone: string
│   │   ├── language: "en" | "hi" | "gu"
│   │   ├── village: string
│   │   ├── createdAt: timestamp
│   │   └── lastLogin: timestamp
│   │
│   └── ... (more users)
│
├── healthRecords/
│   ├── {recordId}/
│   │   ├── userId: string (reference)
│   │   ├── qrCode: string
│   │   ├── bloodGroup: string
│   │   ├── allergies: array
│   │   ├── chronicConditions: array
│   │   ├── vaccinations: array
│   │   ├── medicalHistory: array
│   │   └── emergencyContact: object
│   │
│   └── ... (more records)
│
├── healthWorkers/
│   ├── {workerId}/
│   │   ├── userId: string (reference)
│   │   ├── assignedVillages: array
│   │   ├── visits: array
│   │   └── performance: object
│   │
│   └── ... (more workers)
│
├── visits/
│   ├── {visitId}/
│   │   ├── workerId: string
│   │   ├── patientId: string
│   │   ├── date: timestamp
│   │   ├── vitals: object (BP, sugar, temp, etc.)
│   │   ├── symptoms: array
│   │   └── notes: string
│   │
│   └── ... (more visits)
│
├── alerts/
│   ├── {alertId}/
│   │   ├── type: "outbreak" | "high_risk" | "vaccination"
│   │   ├── village: string
│   │   ├── severity: "low" | "medium" | "high"
│   │   ├── message: string
│   │   └── createdAt: timestamp
│   │
│   └── ... (more alerts)
│
└── emergencies/
    ├── {emergencyId}/
    │   ├── userId: string
    │   ├── location: geopoint
    │   ├── status: "active" | "resolved"
    │   ├── timestamp: timestamp
    │   └── responders: array
    │
    └── ... (more emergencies)
```

---

### **Step 7: Set Up Firestore Security Rules**

#### **Development Rules** (Temporary - for testing)

In Firebase Console → Firestore → Rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Allow read/write for authenticated users (development only)
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

#### **Production Rules** (Use later)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read/write their own data
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth.uid == userId;
    }
    
    // Health records - users can read their own, health workers can read assigned
    match /healthRecords/{recordId} {
      allow read: if request.auth != null && 
                     (resource.data.userId == request.auth.uid || 
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'health_worker' ||
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'doctor');
      allow write: if request.auth != null && 
                      (get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'health_worker' ||
                       get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'doctor');
    }
    
    // Visits - health workers and doctors can read/write
    match /visits/{visitId} {
      allow read, write: if request.auth != null && 
                            (get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'health_worker' ||
                             get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'doctor');
    }
    
    // Alerts - everyone can read, only admins can write
    match /alerts/{alertId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && 
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }
    
    // Emergencies - anyone can create, responders can update
    match /emergencies/{emergencyId} {
      allow create: if request.auth != null;
      allow read, update: if request.auth != null;
    }
  }
}
```

---

### **Step 8: Initialize Firebase in Your App**

Create a new file: `FirebaseManager.kt`

```kotlin
package com.example.healthsetu.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

object FirebaseManager {
    // Firebase Authentication
    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }
    
    // Cloud Firestore
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }
    
    // Firebase Storage
    val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance()
    }
    
    // Check if user is logged in
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }
    
    // Get current user ID
    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
}
```

---

### **Step 9: Sync and Build**

1. **Sync Gradle**
   - Click "Sync Now" in Android Studio
   - Or: File → Sync Project with Gradle Files

2. **Build Project**
   - Build → Make Project
   - Ensure no errors

3. **Run App**
   - Run → Run 'app'
   - Firebase is now integrated!

---

## 🔐 Getting SHA-1 Certificate (For Phone Auth)

### **For Debug Build**:

1. Open Terminal in Android Studio
2. Run:
```bash
cd android
./gradlew signingReport
```

Or on Windows:
```bash
cd android
gradlew.bat signingReport
```

3. Look for **SHA-1** under "Variant: debug"
4. Copy the SHA-1 fingerprint
5. Add to Firebase:
   - Firebase Console → Project Settings → Your apps
   - Click on your Android app
   - Add fingerprint → Paste SHA-1 → Save

---

## ✅ Verification Checklist

- [ ] Firebase project created
- [ ] Android app registered in Firebase
- [ ] `google-services.json` downloaded and placed in `app/` folder
- [ ] Gradle files updated with Firebase dependencies
- [ ] Project synced successfully
- [ ] Authentication enabled (Email/Password, Phone)
- [ ] Firestore database created
- [ ] Firebase Storage enabled
- [ ] Security rules configured
- [ ] SHA-1 certificate added (for Phone auth)

---

## 🎯 Next Steps

After setup is complete, you can:
1. Implement user registration
2. Implement login with Firebase Auth
3. Store user data in Firestore
4. Upload health records
5. Implement real-time updates

---

## 📚 Useful Resources

- Firebase Console: https://console.firebase.google.com/
- Firebase Documentation: https://firebase.google.com/docs/android/setup
- Firestore Guide: https://firebase.google.com/docs/firestore
- Firebase Auth Guide: https://firebase.google.com/docs/auth

---

**Created**: December 31, 2024
**Version**: 1.0.0
