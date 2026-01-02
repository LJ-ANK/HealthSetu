# Firebase Setup - Quick Start Guide

## ✅ What We've Done

### 1. **Updated Gradle Files** ✅
- Added Google Services plugin to project-level `build.gradle.kts`
- Added Firebase dependencies to app-level `build.gradle.kts`
- Included: Auth, Firestore, Storage, Messaging, Analytics

### 2. **Created Firebase Helper Classes** ✅
- `FirebaseManager.kt` - Centralized Firebase access
- `FirestoreModels.kt` - Data models for all entities

---

## 🚀 What YOU Need to Do

### **Step 1: Create Firebase Project** (5 minutes)

1. Go to: https://console.firebase.google.com/
2. Click "Add project"
3. Name: **HealthSetu**
4. Enable Google Analytics (recommended)
5. Click "Create project"

### **Step 2: Add Android App** (3 minutes)

1. In Firebase Console, click Android icon
2. Enter package name: `com.example.healthsetu`
3. App nickname: HealthSetu
4. Click "Register app"

### **Step 3: Download google-services.json** (1 minute)

1. Download the `google-services.json` file
2. Place it in: `HealthSetu/app/` folder
   - **Full path**: `C:\Users\KIRTAN\AndroidStudioProjects\HealthSetu\app\google-services.json`
3. **IMPORTANT**: File must be in the `app` folder, not in `app/src`

### **Step 4: Enable Firebase Services** (5 minutes)

#### A. Enable Authentication
1. Firebase Console → Build → Authentication
2. Click "Get started"
3. Sign-in method tab
4. Enable:
   - ✅ **Email/Password**
   - ✅ **Phone** (for OTP login)

#### B. Enable Firestore Database
1. Firebase Console → Build → Firestore Database
2. Click "Create database"
3. Choose: **Start in test mode**
4. Location: **asia-south1 (Mumbai)**
5. Click "Enable"

#### C. Enable Storage
1. Firebase Console → Build → Storage
2. Click "Get started"
3. Choose: **Start in test mode**
4. Location: **asia-south1 (Mumbai)**
5. Click "Done"

### **Step 5: Sync Gradle** (2 minutes)

1. In Android Studio, click "Sync Now"
2. Or: File → Sync Project with Gradle Files
3. Wait for sync to complete

### **Step 6: Build & Run** (2 minutes)

1. Build → Make Project
2. Run → Run 'app'
3. Firebase is now integrated! 🎉

---

## 📊 Firebase Database Structure

We've designed a comprehensive schema:

```
healthsetu/
├── users/              # All users (villagers, workers, doctors)
├── healthRecords/      # Digital health cards
├── healthWorkers/      # Health worker details
├── visits/             # Visit records
├── alerts/             # Disease alerts, outbreaks
├── emergencies/        # Emergency SOS records
└── villages/           # Village information
```

---

## 💻 How to Use Firebase in Your Code

### **Example 1: Check if User is Logged In**

```kotlin
import com.example.healthsetu.firebase.FirebaseManager

if (FirebaseManager.isUserLoggedIn()) {
    // User is logged in
    val userId = FirebaseManager.getCurrentUserId()
} else {
    // Show login screen
}
```

### **Example 2: Sign In with Email/Password**

```kotlin
FirebaseManager.auth.signInWithEmailAndPassword(email, password)
    .addOnSuccessListener { authResult ->
        // Login successful
        val user = authResult.user
        Toast.makeText(this, "Welcome ${user?.email}", Toast.LENGTH_SHORT).show()
    }
    .addOnFailureListener { exception ->
        // Login failed
        Toast.makeText(this, "Error: ${exception.message}", Toast.LENGTH_SHORT).show()
    }
```

### **Example 3: Save User Data to Firestore**

```kotlin
import com.example.healthsetu.models.User
import com.example.healthsetu.firebase.FirebaseManager

val user = User(
    id = FirebaseManager.getCurrentUserId() ?: "",
    role = "villager",
    name = "Ramesh Kumar",
    phone = "+919876543210",
    language = "hi",
    village = "Dharampur"
)

FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .document(user.id)
    .set(user)
    .addOnSuccessListener {
        Toast.makeText(this, "User saved!", Toast.LENGTH_SHORT).show()
    }
    .addOnFailureListener { e ->
        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
```

### **Example 4: Read User Data from Firestore**

```kotlin
val userId = FirebaseManager.getCurrentUserId() ?: return

FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .document(userId)
    .get()
    .addOnSuccessListener { document ->
        if (document.exists()) {
            val user = document.toObject(User::class.java)
            // Use user data
            println("User name: ${user?.name}")
        }
    }
```

---

## 🔐 Security Rules (Set Later)

After testing, update Firestore rules in Firebase Console:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read/write their own data
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth.uid == userId;
    }
    
    // Health records - restricted access
    match /healthRecords/{recordId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && 
                      (get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['health_worker', 'doctor']);
    }
  }
}
```

---

## ✅ Verification Checklist

Before proceeding, ensure:

- [ ] Firebase project created
- [ ] Android app registered in Firebase
- [ ] `google-services.json` downloaded and placed in `app/` folder
- [ ] Gradle synced successfully
- [ ] Authentication enabled (Email/Password, Phone)
- [ ] Firestore database created
- [ ] Firebase Storage enabled
- [ ] App builds without errors

---

## 📚 Files Created

1. ✅ `FIREBASE_SETUP_GUIDE.md` - Detailed setup instructions
2. ✅ `FirebaseManager.kt` - Firebase helper class
3. ✅ `FirestoreModels.kt` - Data models
4. ✅ Updated `build.gradle.kts` files - Firebase dependencies

---

## 🎯 Next Steps

After Firebase is set up:

1. **Implement Registration** - Create new user accounts
2. **Implement Login** - Authenticate users
3. **Save User Data** - Store user profiles in Firestore
4. **Create Health Records** - Digital health cards
5. **Implement Real-time Updates** - Live data sync

---

## 🆘 Troubleshooting

### **Issue: "google-services.json not found"**
- **Solution**: Ensure file is in `app/` folder, not `app/src/`

### **Issue: "Sync failed"**
- **Solution**: Check internet connection, try "Invalidate Caches / Restart"

### **Issue: "Firebase not initialized"**
- **Solution**: Make sure `google-services.json` is in the correct location and Gradle is synced

### **Issue: "Authentication failed"**
- **Solution**: Verify Email/Password is enabled in Firebase Console

---

## 📞 Need Help?

- Firebase Documentation: https://firebase.google.com/docs/android/setup
- Firebase Console: https://console.firebase.google.com/
- Stack Overflow: https://stackoverflow.com/questions/tagged/firebase

---

**Ready to proceed?** Follow the steps above and Firebase will be fully integrated! 🚀

**Estimated Time**: 15-20 minutes total
