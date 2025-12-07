# Notification Testing Guide

## How to Test the Daily Notification Feature

### 1. **Verify Permissions**

The app already has the required permissions configured:
- ✅ Manifest permission: `POST_NOTIFICATIONS` (in AndroidManifest.xml)
- ✅ Runtime permission request: Added in `MainActivity.onCreate()` for Android 13+

### 2. **Quick Test Methods**

#### Method A: Trigger One-Time Work (Immediate Test)

Add this temporary test code in `MainActivity` (or a debug button):

```kotlin
// Import at the top
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

// Add somewhere in your code (e.g., in a debug button or onCreate for testing)
val testRequest = OneTimeWorkRequestBuilder<NotificationWorker>().build()
WorkManager.getInstance(this).enqueue(testRequest)
```

**Result**: Notification should appear immediately (within a few seconds).

#### Method B: Grant Permission via ADB

If testing on an emulator or you want to skip the permission dialog:

```bash
adb shell pm grant com.example.nasaexplorer android.permission.POST_NOTIFICATIONS
```

#### Method C: Check WorkManager Status

Add this code to verify the worker is scheduled:

```kotlin
import androidx.work.WorkManager

// Check if the periodic work is scheduled
val workInfos = WorkManager.getInstance(this)
    .getWorkInfosForUniqueWork("nasa_daily_notification")
    .get() // Blocking call - use for debug only

workInfos.forEach { workInfo ->
    Log.d("WorkManager", "Work ID: ${workInfo.id}, State: ${workInfo.state}")
}
```

### 3. **Expected Behavior**

✅ **First Launch**: Permission dialog appears (Android 13+)
✅ **After Grant**: Worker is scheduled to run every 15 minutes (for testing)
✅ **Notification**: Shows "NASA Explorer" with message "Discover the cosmos! Check today's picture."
✅ **Tap Notification**: Opens MainActivity
✅ **Auto-Cancel**: Notification disappears when tapped

### 4. **Monitoring with Logcat**

```bash
# Filter WorkManager logs
adb logcat -s WM-WorkerWrapper WM-WorkSpec WM-SystemFgService

# Or create custom log tag in NotificationWorker and filter it
adb logcat -s NotificationWorker
```

Add logging to `NotificationWorker.doWork()`:

```kotlin
override fun doWork(): Result {
    android.util.Log.d("NotificationWorker", "Worker started at ${System.currentTimeMillis()}")
    return try {
        // ... existing code ...
        android.util.Log.d("NotificationWorker", "Notification sent successfully")
        Result.success()
    } catch (e: Exception) {
        android.util.Log.e("NotificationWorker", "Error sending notification", e)
        Result.failure()
    }
}
```

### 5. **Change Notification Frequency**

In `NasaApplication.kt`, the worker is configured with:

```kotlin
// TESTING (every 15 minutes - minimum allowed)
PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)

// PRODUCTION (daily notifications)
PeriodicWorkRequestBuilder<NotificationWorker>(24, TimeUnit.HOURS)
```

**Note**: Android enforces a minimum 15-minute interval for periodic work.

### 6. **Verify Notification Channel**

On Android 8.0+ (API 26+), check if the notification channel was created:
1. Long-press the notification when it appears
2. Tap the settings icon
3. You should see "Daily APOD Reminder" channel
4. Check if notifications are enabled

### 7. **Troubleshooting**

| Issue | Solution |
|-------|----------|
| No notification appears | Check if permission is granted, check Logcat for errors |
| Permission dialog doesn't show | Check device Settings → Apps → NASA Explorer → Notifications |
| Worker not running | Verify WorkManager is enqueued using Method C above |
| Notification tapped but app doesn't open | Check PendingIntent flags in NotificationWorker |
| Battery optimization kills worker | Disable battery optimization for the app in device settings |

### 8. **Production Checklist**

Before releasing:
- [ ] Change worker interval from 15 minutes to 24 hours
- [ ] Remove any test/debug code (one-time work triggers)
- [ ] Test on multiple Android versions (especially 13+)
- [ ] Verify notification icon displays correctly
- [ ] Test notification tap opens MainActivity correctly
- [ ] Check battery impact (WorkManager handles this, but verify)

### 9. **Current Configuration**

✅ **NotificationWorker.kt**: Creates and shows notification
✅ **NasaApplication.kt**: Schedules periodic work (every 15 min for testing)
✅ **AndroidManifest.xml**: Has POST_NOTIFICATIONS permission
✅ **MainActivity.kt**: Requests runtime permission on Android 13+
✅ **Notification Channel**: "Daily APOD Reminder" with default importance
✅ **PendingIntent**: Opens MainActivity when notification is tapped

---

## Quick Start Test Commands

```bash
# 1. Build and install the app
./gradlew installDebug

# 2. Grant notification permission via ADB (optional)
adb shell pm grant com.example.nasaexplorer android.permission.POST_NOTIFICATIONS

# 3. Monitor logs
adb logcat -s WM-WorkerWrapper NotificationWorker

# 4. Force WorkManager to run (if you added the test code)
# The worker should run automatically every 15 minutes
```

**Expected Result**: Within 15 minutes of app launch, you should see a notification. For immediate testing, use Method A above.

