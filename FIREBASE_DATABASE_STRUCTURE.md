# Firebase Database Structure - HealthSetu

## 📊 Firestore Collections

```
HealthSetu (Firebase Project)
│
├── 📁 Registered_users/          ← USER REGISTRATION DATA
│   ├── {userId_1}/
│   │   ├── id: "firebase_uid_123"
│   │   ├── role: "villager"
│   │   ├── name: "Ramesh Kumar"
│   │   ├── phone: "+919876543210"
│   │   ├── email: "9876543210@healthsetu.app"
│   │   ├── language: "hi"
│   │   ├── village: "Dharampur"
│   │   ├── district: null
│   │   ├── state: null
│   │   ├── profilePictureUrl: null
│   │   ├── createdAt: Timestamp
│   │   ├── lastLogin: Timestamp
│   │   └── isActive: true
│   │
│   ├── {userId_2}/
│   │   └── ... (another user)
│   │
│   └── ... (more users)
│
├── 📁 healthRecords/
│   └── (Digital health cards - to be implemented)
│
├── 📁 healthWorkers/
│   └── (Health worker details - to be implemented)
│
├── 📁 visits/
│   └── (Visit records - to be implemented)
│
├── 📁 alerts/
│   └── (Disease alerts - to be implemented)
│
├── 📁 emergencies/
│   └── (Emergency SOS - to be implemented)
│
└── 📁 villages/
    └── (Village information - to be implemented)
```

---

## 🎯 Current Implementation

### **Collection Name**: `Registered_users`

This is where all user registration data is saved when someone creates an account.

### **Document ID**: Firebase UID
Each user document uses their Firebase Authentication UID as the document ID.

### **Document Structure**:

```javascript
{
  // Identity
  "id": "string",              // Firebase UID
  "role": "string",            // "villager" | "health_worker" | "doctor"
  "name": "string",            // Full name
  "phone": "string",           // +91XXXXXXXXXX
  "email": "string",           // phone@healthsetu.app
  
  // Preferences
  "language": "string",        // "en" | "hi" | "gu"
  
  // Location
  "village": "string",         // Village/City name
  "district": "string|null",   // District (optional)
  "state": "string|null",      // State (optional)
  
  // Profile
  "profilePictureUrl": "string|null",  // URL to profile picture
  
  // Metadata
  "createdAt": "Timestamp",    // Account creation time
  "lastLogin": "Timestamp",    // Last login time
  "isActive": "boolean"        // Account status
}
```

---

## 📝 Example Data

### **Villager Registration**:
```json
{
  "id": "abc123xyz456",
  "role": "villager",
  "name": "Ramesh Kumar",
  "phone": "+919876543210",
  "email": "9876543210@healthsetu.app",
  "language": "hi",
  "village": "Dharampur",
  "district": null,
  "state": null,
  "profilePictureUrl": null,
  "createdAt": "2026-01-01T10:30:00Z",
  "lastLogin": "2026-01-01T10:30:00Z",
  "isActive": true
}
```

### **Health Worker Registration**:
```json
{
  "id": "def789ghi012",
  "role": "health_worker",
  "name": "Priya Patel",
  "phone": "+919123456789",
  "email": "9123456789@healthsetu.app",
  "language": "gu",
  "village": "Vadodara",
  "district": "Vadodara",
  "state": "Gujarat",
  "profilePictureUrl": null,
  "createdAt": "2026-01-01T11:00:00Z",
  "lastLogin": "2026-01-01T11:00:00Z",
  "isActive": true
}
```

### **Doctor Registration**:
```json
{
  "id": "jkl345mno678",
  "role": "doctor",
  "name": "Dr. Suresh Sharma",
  "phone": "+919988776655",
  "email": "9988776655@healthsetu.app",
  "language": "en",
  "village": "Ahmedabad",
  "district": "Ahmedabad",
  "state": "Gujarat",
  "profilePictureUrl": null,
  "createdAt": "2026-01-01T12:00:00Z",
  "lastLogin": "2026-01-01T12:00:00Z",
  "isActive": true
}
```

---

## 🔍 How to View Data in Firebase Console

1. **Go to Firebase Console**: https://console.firebase.google.com/
2. **Select your project**: HealthSetu
3. **Navigate to**: Build → Firestore Database
4. **Click on**: `Registered_users` collection
5. **View**: All registered users and their data

---

## 💻 Code Implementation

### **Saving User Data** (RegisterActivity.kt):

```kotlin
// Create user object
val user = User(
    id = userId,
    role = role,              // "villager", "health_worker", "doctor"
    name = name,              // From input field
    phone = fullPhone,        // +91XXXXXXXXXX
    email = email,            // phone@healthsetu.app
    language = selectedLanguage,  // "en", "hi", "gu"
    village = village         // From input field
)

// Save to Firestore collection "Registered_users"
FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .document(user.id)
    .set(user)
    .addOnSuccessListener {
        // Success! User saved
    }
```

### **Reading User Data**:

```kotlin
val userId = FirebaseManager.getCurrentUserId() ?: return

FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .document(userId)
    .get()
    .addOnSuccessListener { document ->
        if (document.exists()) {
            val user = document.toObject(User::class.java)
            // Use user data
            println("User: ${user?.name}")
            println("Role: ${user?.role}")
            println("Village: ${user?.village}")
        }
    }
```

### **Querying Users by Role**:

```kotlin
// Get all villagers
FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .whereEqualTo("role", "villager")
    .get()
    .addOnSuccessListener { documents ->
        for (document in documents) {
            val user = document.toObject(User::class.java)
            println("Villager: ${user.name}")
        }
    }
```

### **Querying Users by Village**:

```kotlin
// Get all users from a specific village
FirebaseManager.getCollection(FirebaseManager.Collections.USERS)
    .whereEqualTo("village", "Dharampur")
    .get()
    .addOnSuccessListener { documents ->
        println("Found ${documents.size()} users in Dharampur")
    }
```

---

## 🔐 Security Rules

### **Current** (Test Mode - Development):
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```

### **Recommended** (Production):
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Registered users collection
    match /Registered_users/{userId} {
      // Users can read their own data
      allow read: if request.auth.uid == userId;
      
      // Users can only create their own document during registration
      allow create: if request.auth.uid == userId;
      
      // Users can update their own data
      allow update: if request.auth.uid == userId;
      
      // Only admins can delete (implement admin check)
      allow delete: if false;
    }
  }
}
```

---

## 📊 Data Statistics

After users register, you can track:

- **Total Users**: Count of documents in `Registered_users`
- **Users by Role**: 
  - Villagers: `role == "villager"`
  - Health Workers: `role == "health_worker"`
  - Doctors: `role == "doctor"`
- **Users by Language**:
  - English: `language == "en"`
  - Hindi: `language == "hi"`
  - Gujarati: `language == "gu"`
- **Users by Village**: Group by `village` field

---

## ✅ What Happens on Registration

1. **User fills form** in RegisterActivity
2. **Validation** checks all fields
3. **Firebase Auth** creates account with email/password
4. **User object** created with all data
5. **Firestore** saves to `Registered_users/{userId}`
6. **Success message** shown to user
7. **Auto-login** and redirect to app

---

## 🎯 Collection Name

**Collection**: `Registered_users` ✅

This is now the primary collection for storing all user registration data.

**Why this name?**
- Clear and descriptive
- Separates registered users from other user types
- Easy to understand in Firebase Console
- Follows your naming preference

---

## 📝 Next Steps

1. ✅ Users register → Data saved to `Registered_users`
2. 🔲 Implement login → Read from `Registered_users`
3. 🔲 Create dashboard → Show user data
4. 🔲 Build other collections (healthRecords, visits, etc.)

---

**Collection Name**: `Registered_users` ✅
**Status**: ACTIVE AND WORKING
**Last Updated**: January 1, 2026
