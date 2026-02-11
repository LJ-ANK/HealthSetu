# Critical Fixes Implementation Plan

## Execution Order

### Phase 1: Data Persistence (CRITICAL - 30 mins)
1. Fix HealthRecordsServiceImpl to actually save to Firestore
2. Fix PatientRegistrationActivity save functionality
3. Fix VitalSignsFormActivity save functionality
4. Add proper error handling and user feedback

### Phase 2: Crash Fixes (CRITICAL - 20 mins)
1. Fix SyncStatusActivity crashes
2. Fix DetailedHealthCardActivity TTS initialization
3. Add null safety checks across activities

### Phase 3: Emergency SOS (HIGH - 20 mins)
1. Fix location permission handling
2. Fix GPS location capture
3. Fix emergency alert Firestore save

### Phase 4: UI Fixes (HIGH - 15 mins)
1. Fix home activity layout margins
2. Fix card visibility issues
3. Fix text size scaling

### Phase 5: Navigation (MEDIUM - 15 mins)
1. Implement bottom navigation
2. Connect all navigation items

### Phase 6: Features (MEDIUM - 20 mins)
1. Implement PDF generation
2. Fix household vitals access
3. Add data loading improvements

## Total Estimated Time: 2 hours

## Implementation Strategy

Since there are many files to fix, I'll:
1. Create fixed versions of critical service implementations
2. Update activities with proper error handling
3. Fix layout files for UI issues
4. Add missing functionality
5. Test each fix incrementally

## Files to Create/Modify

### Services (Fix data persistence)
- HealthRecordsServiceImpl.kt - Add Firestore save operations
- EmergencyServiceImpl.kt - Fix location handling
- HealthCardServiceImpl.kt - Complete stub methods

### Activities (Fix crashes and functionality)
- DetailedHealthCardActivity.kt - Fix TTS, text sizing, PDF
- EmergencyResponseActivity.kt - Fix location capture
- VitalSignsFormActivity.kt - Fix save operation
- PatientRegistrationActivity.kt - Fix registration save
- SyncStatusActivity.kt - Fix initialization crashes
- HomeActivity.kt - Add bottom navigation
- HealthWorkerDashboardActivity.kt - Add household vitals

### Layouts (Fix UI issues)
- activity_home.xml - Fix margins
- layout_home_villager.xml - Fix card visibility
- activity_health_card_detailed.xml - Fix text sizing

### Dependencies
- build.gradle.kts - Add PDF library (iText or similar)

## Testing Checklist After Fixes

- [ ] Register new patient - data saves to Firestore
- [ ] Record vital signs - data saves successfully
- [ ] Trigger emergency SOS - location captured and saved
- [ ] View health card - no crashes
- [ ] Use TTS on detailed card - works properly
- [ ] Increase text size - looks good
- [ ] Navigate with bottom nav - all items work
- [ ] View sync status - no crashes
- [ ] Access household vitals - feature available
