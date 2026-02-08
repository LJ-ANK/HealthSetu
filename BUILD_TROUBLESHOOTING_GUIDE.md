# Build Troubleshooting Guide

## Quick Fixes for Common Build Issues

### 1. Gradle Daemon Issues

If Gradle daemon is slow to start or builds timeout:

```bash
# Stop all Gradle daemons
./gradlew --stop

# Clear Gradle cache (if needed)
# Windows:
rmdir /s /q %USERPROFILE%\.gradle\caches

# Then rebuild
./gradlew clean assembleDebug
```

### 2. Configuration Cache Issues

If you see configuration cache errors:

```bash
# Disable configuration cache temporarily
./gradlew assembleDebug --no-configuration-cache

# Or clear the cache
./gradlew --stop
# Delete .gradle folder in project root
rmdir /s /q .gradle
```

### 3. Memory Issues

If builds fail with OutOfMemoryError:

**gradle.properties** already updated with:
```properties
org.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8 -XX:+HeapDumpOnOutOfMemoryError -XX:MaxMetaspaceSize=1024m
```

If still having issues, increase to 6GB:
```properties
org.gradle.jvmargs=-Xmx6144m -Dfile.encoding=UTF-8 -XX:+HeapDumpOnOutOfMemoryError -XX:MaxMetaspaceSize=1024m
```

### 4. Kotlin Compilation Issues

If Kotlin compiler fails:

```bash
# Clean Kotlin cache
./gradlew clean cleanBuildCache

# Delete Kotlin build directories
rmdir /s /q .kotlin
rmdir /s /q app\build\tmp\kotlin-classes
```

### 5. Dependency Resolution Issues

If dependencies fail to download:

```bash
# Refresh dependencies
./gradlew build --refresh-dependencies

# Or clear dependency cache
rmdir /s /q %USERPROFILE%\.gradle\caches\modules-2
```

### 6. Firebase Configuration Issues

Ensure `google-services.json` is present:
- Location: `app/google-services.json`
- Must match package name: `com.example.healthsetu`
- Download from Firebase Console if missing

### 7. Build Variant Issues

To build specific variants:

```bash
# Debug build (fastest)
./gradlew assembleDebug

# Release build (with ProGuard)
./gradlew assembleRelease

# Staging build
./gradlew assembleStaging

# Install debug on device
./gradlew installDebug
```

### 8. Incremental Build Issues

If incremental builds are broken:

```bash
# Full clean build
./gradlew clean build

# Or disable incremental compilation temporarily
./gradlew build -Pkotlin.incremental=false
```

## Build Performance Tips

### Optimal Build Command
```bash
# Fast debug build with parallel execution
./gradlew assembleDebug --parallel --build-cache

# With daemon info
./gradlew assembleDebug --parallel --build-cache --info
```

### Check Build Performance
```bash
# Build with performance profiling
./gradlew assembleDebug --profile --scan

# Check daemon status
./gradlew --status
```

## Common Error Messages

### "Daemon will be stopped at the end of the build"
**Cause**: Gradle daemon configuration changed
**Fix**: Normal behavior, daemon will restart with new settings

### "Configuration cache is an incubating feature"
**Cause**: Using experimental Gradle feature
**Fix**: This is just a warning, can be ignored or disable with:
```properties
org.gradle.configuration-cache=false
```

### "Restricted methods will be blocked"
**Cause**: Java native access warnings
**Fix**: Add to gradle.properties:
```properties
org.gradle.jvmargs=-Xmx4096m --enable-native-access=ALL-UNNAMED
```

### "Task was cached but failed verification"
**Cause**: Build cache corruption
**Fix**: 
```bash
./gradlew cleanBuildCache
./gradlew clean build
```

## Diagnostic Commands

### Check Project Structure
```bash
# List all tasks
./gradlew tasks --all

# Check dependencies
./gradlew app:dependencies

# Verify configuration
./gradlew projects
```

### Check Compilation
```bash
# Compile without running
./gradlew compileDebugKotlin

# Check for warnings
./gradlew compileDebugKotlin --warning-mode all
```

### Lint and Code Quality
```bash
# Run lint checks
./gradlew lint

# Run lint with baseline
./gradlew lintDebug

# Generate lint report
./gradlew lintDebug --continue
```

## IDE-Specific Issues

### Android Studio

1. **Sync Issues**:
   - File → Invalidate Caches / Restart
   - File → Sync Project with Gradle Files

2. **Indexing Issues**:
   - File → Invalidate Caches / Restart
   - Delete `.idea` folder and reopen project

3. **Kotlin Plugin Issues**:
   - Update Kotlin plugin to match project version (2.0.21)
   - Tools → Kotlin → Configure Kotlin Plugin Updates

## Testing Build Fixes

After applying fixes, test in this order:

1. **Clean build**:
   ```bash
   ./gradlew clean
   ```

2. **Compile only**:
   ```bash
   ./gradlew compileDebugKotlin
   ```

3. **Full debug build**:
   ```bash
   ./gradlew assembleDebug
   ```

4. **Run tests**:
   ```bash
   ./gradlew testDebugUnitTest
   ```

5. **Install on device**:
   ```bash
   ./gradlew installDebug
   ```

## Build Time Optimization Checklist

- [x] Increased heap size to 4GB
- [x] Enabled parallel builds
- [x] Enabled build caching
- [x] Enabled configuration cache
- [x] Enabled incremental Kotlin compilation
- [x] Disabled Jetifier (not needed)
- [x] Enabled R8 full mode
- [x] Added comprehensive ProGuard rules

## Expected Build Times

With optimizations:
- **Clean build**: 2-4 minutes
- **Incremental build**: 30-60 seconds
- **No-op build**: 5-10 seconds

If builds are slower, check:
1. Antivirus exclusions for project folder
2. SSD vs HDD (SSD recommended)
3. Available RAM (16GB+ recommended)
4. Background processes

## Getting Help

If issues persist:

1. Check build logs in `app/build/outputs/logs/`
2. Check Kotlin error logs in `.kotlin/errors/`
3. Run with stacktrace: `./gradlew build --stacktrace`
4. Run with debug info: `./gradlew build --debug > build.log 2>&1`

## Quick Reference

| Issue | Command |
|-------|---------|
| Stop daemons | `./gradlew --stop` |
| Clean build | `./gradlew clean` |
| Debug build | `./gradlew assembleDebug` |
| Release build | `./gradlew assembleRelease` |
| Run tests | `./gradlew test` |
| Check status | `./gradlew --status` |
| Refresh deps | `./gradlew build --refresh-dependencies` |
| Clear cache | `./gradlew cleanBuildCache` |

## Notes

- All improvements are backward compatible
- No functionality changes, only optimizations
- ProGuard rules protect all critical code paths
- Null safety improvements prevent runtime crashes
