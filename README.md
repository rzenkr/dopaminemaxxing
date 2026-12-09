# Dopaminemaxxing 0.36 Hotfix

Independent offline job-card UI practice simulator. Not affiliated with Grab. All orders, fares and locations are fictional. Only use while stationary, never while driving.

## v0.36
- Removed the compact banner. An explicitly started one-shot countdown test can open the full, clearly marked simulator Activity directly from the unlocked Android launcher, if the launcher can be identified, the optional permissions are granted, and Android allows the launch. Closing the test card returns to the previous task. This is not a full-screen overlay over other apps. Other apps and recurring background sessions retain notification-only delivery. In-app cards appear automatically as before.
- The service uses an elapsed-realtime deadline, Handler callback and a process-bound non-wakeup AlarmManager listener where supported. Cancels duplicate callbacks and skips events more than 10 seconds late. No battery exemption, wake lock, exact-alarm permission or restart of stopped sessions. OEM process suspension may still delay both callbacks.
- Notification countdown is updated as nonnegative text, not a system chronometer. If the process is suspended, the last text can stay unchanged. Logcat tag Dopaminemaxxing records callback lateness. The fallback card notification expires after 60 seconds.
- Ringtone plays with the displayed card, not with background-only notification. Existing picker, fare caps, card visuals, service selection, interval settings and test duration (1–120 seconds) retained. Stop notification and bounded sessions retained.
- Version code 5, version name 0.36-hotfix. No changes to root Gradle or GitHub Actions files.

## Test
1. Upload app/ and README.md to the existing repository, retain the working workflow. Build APK through Actions; install the new debug APK. A different debug signing key may require uninstalling the old APK (which clears settings).
2. While stationary, enable notifications, optional overlay practice and usage access through the existing settings. Select a test time, confirm and return to the unlocked Android Home screen. Test 5, 25, 31 and 65 seconds. The preview is attempted only for explicitly started countdown tests on the identified launcher; otherwise the fallback notification is used. Stop after testing.
3. If delayed, note the last event text, whether the countdown freezes, and the logcat tag. Do not disable system protections or use while driving.

No Android SDK or device build was performed here. Java syntax, XML and archive structure are checked; actual compilation and HiOS scheduling / launch behavior require CI and device testing.
