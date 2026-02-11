# HealthSetu Login Screen - XML Resources

## Overview
This document lists all the XML resources created for the HealthSetu login screen using traditional Android Views (not Jetpack Compose).

---

## 📁 File Structure

```
app/src/main/res/
├── drawable/
│   ├── bg_gradient.xml          - Subtle green gradient background
│   ├── bg_logo.xml              - Green rounded square for logo
│   ├── bg_card.xml              - White rounded card background
│   ├── bg_input.xml             - Input field outline
│   ├── bg_button_primary.xml    - Green button background
│   ├── bg_button_emergency.xml  - Red outlined button
│   └── bg_role_chip.xml         - Role selection chip selector
├── color/
│   └── role_chip_text.xml       - Text color selector for role chips
├── layout/
│   └── activity_main.xml        - Main login screen layout
└── java/com/example/healthsetu/
    └── MainActivity.kt           - Activity logic (no UI code)
```

---

## 🎨 Drawable Resources

### 1. bg_gradient.xml
- **Purpose**: Background gradient for the entire screen
- **Colors**: Subtle green tint fading to white
- **Usage**: Root ScrollView background

### 2. bg_logo.xml
- **Purpose**: Logo container background
- **Shape**: Rounded rectangle (24dp radius)
- **Color**: Medical green (#00C853)
- **Size**: 100dp x 100dp

### 3. bg_card.xml
- **Purpose**: Login form card background
- **Shape**: Rounded rectangle (20dp radius)
- **Color**: White (#FFFFFF)
- **Padding**: 24dp all sides
- **Elevation**: 4dp shadow

### 4. bg_input.xml
- **Purpose**: Input field outline (currently unused, using Material TextInputLayout instead)
- **Shape**: Rounded rectangle (12dp radius)
- **Border**: 1dp gray stroke

### 5. bg_button_primary.xml
- **Purpose**: Primary action button (Sign In)
- **Shape**: Rounded rectangle (16dp radius)
- **Color**: Medical green (#00C853)
- **Height**: 56dp

### 6. bg_button_emergency.xml
- **Purpose**: Emergency access button
- **Shape**: Rounded rectangle (16dp radius)
- **Border**: 2dp red stroke (#D32F2F)
- **Background**: Transparent

### 7. bg_role_chip.xml
- **Purpose**: Role selection chips (Villager, Health Worker, Doctor)
- **Type**: Selector (state-based)
- **Selected**: Green background (#00C853)
- **Unselected**: Light green background (#F1F8F6)
- **Shape**: Rounded rectangle (12dp radius)

---

## 🎨 Color Resources

### role_chip_text.xml
- **Purpose**: Text color for role selection chips
- **Type**: Selector (state-based)
- **Selected**: White (#FFFFFF)
- **Unselected**: Gray (#6C6C70)

---

## 📱 Layout Resource

### activity_main.xml

**Root**: ScrollView with gradient background

**Structure**:
1. **Logo Section**
   - FrameLayout (100dp) with green background
   - ImageView (medical icon placeholder)
   - App name: "HealthSetu"
   - Tagline: "Smart Village Health System"

2. **Login Card** (LinearLayout with white card background)
   - Welcome heading
   - Role selection (RadioGroup with 3 RadioButtons)
   - Phone number input (TextInputLayout + TextInputEditText)
   - Password input (TextInputLayout with password toggle)
   - Forgot password link
   - Sign In button

3. **Registration Section**
   - "Don't have an account?" text
   - "Register" clickable link

4. **Emergency Access**
   - Red outlined button with warning icon

**Material Components Used**:
- `TextInputLayout` - For input fields with floating labels
- `TextInputEditText` - For actual input
- `RadioGroup` & `RadioButton` - For role selection
- Standard `Button` and `TextView` components

---

## 💻 MainActivity.kt

**Purpose**: Handle all UI logic and user interactions

**Key Methods**:
- `initializeViews()` - Find and initialize all views by ID
- `setupClickListeners()` - Set up click handlers for buttons and links
- `handleSignIn()` - Validate inputs and process login

**Features**:
- Input validation (phone and password required)
- Role selection detection
- Toast messages for user feedback
- TODO comments for future implementation

**No UI Code**: All UI is defined in XML layouts, keeping the Activity clean and focused on logic.

---

## 🎨 Color Scheme

| Color Name | Hex Code | Usage |
|------------|----------|-------|
| Health Green | #00C853 | Primary color (buttons, logo, accents) |
| Health Blue | #2196F3 | Links (forgot password) |
| Accent Red | #D32F2F | Emergency button |
| Text Primary | #1C1C1E | Headings |
| Text Secondary | #6C6C70 | Subtitles, labels |
| Light Surface | #F1F8F6 | Unselected chips |
| White | #FFFFFF | Card background, selected text |

---

## 📦 Dependencies

Updated `build.gradle.kts` to use traditional Android Views:

```kotlin
// AppCompat and Material Design
implementation("androidx.appcompat:appcompat:1.7.0")
implementation("com.google.android.material:material:1.12.0")
implementation("androidx.constraintlayout:constraintlayout:2.2.0")
```

**Removed**:
- All Jetpack Compose dependencies
- Compose plugin
- Compose BOM

**Added**:
- ViewBinding feature flag
- AppCompat for backward compatibility
- Material Design Components for modern UI elements

---

## 🚀 How to Run

1. **Sync Gradle**: File → Sync Project with Gradle Files
2. **Build**: Build → Make Project
3. **Run**: Run → Run 'app'

---

## 📝 Next Steps

### TODO in MainActivity.kt:
1. Implement actual authentication logic
2. Add loading indicator during sign-in
3. Navigate to dashboard on successful login
4. Implement forgot password functionality
5. Implement registration flow
6. Handle emergency access

### Future Screens to Create:
1. Registration screen
2. Forgot password screen
3. Dashboard/Home screen
4. Digital health card screen
5. Emergency access screen

---

## 🎯 Benefits of XML Approach

✅ **Separation of Concerns**: UI in XML, logic in Kotlin
✅ **Visual Editor**: Android Studio's Layout Editor for drag-and-drop
✅ **Resource Management**: Easy theming and localization
✅ **Familiar**: Traditional Android development approach
✅ **Lightweight**: No Compose runtime overhead
✅ **Material Design**: Full Material Components library support

---

**Created**: December 30, 2024
**Version**: 1.0.0
