# Dopaminemaxxing 0.38 Hotfix

Independent offline UI practice simulator. Not affiliated with Grab. Orders, fares and locations are fictional. Only test while stationary, never while driving.

## Changes
- The timer uses a dedicated HandlerThread with monotonic elapsed deadlines; UI delivery and service state stay on the main looper. The existing process-bound non-wakeup alarm remains a fallback. Generation checks reject stale worker callbacks and the main looper prevents duplicate delivery.
- Diagnostics retain the main heartbeat and add a separate worker heartbeat, deadline and dispatch delay. A worker thread cannot prevent Android or OEM process suspension; this build does not override power management.
- The existing explicit one-shot launcher preview requests no Activity animation on entry and return. It still uses an Activity, not an unrestricted system overlay; OS-level task animations may remain. Other apps and recurring background events continue to use notifications. Existing launcher, screen and permission checks, expiry limits and Stop remain in place.
- Existing job cards, fare rules, ringtone, preferences and workflow retained. Version code 7, name 0.38-hotfix.

## Testing
Upload app/ and README.md into the repository; keep the working Gradle and CI files. Build and install the APK. Different debug signing keys may require uninstalling the earlier version (which clears settings).
Stop old sessions; run a 40-second test on the unlocked launcher with the screen on while stationary, then copy the report from Lihat / salin diagnostik. Repeat with 65 and 25 seconds. Compare the main and worker heartbeat gaps, callback source, dispatch delay and launcher preview receipt. Stop the session after testing. Check whether animation still appears on entry or exit.

Android build and device behavior require CI and phone testing.
