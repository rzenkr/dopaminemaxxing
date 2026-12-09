# Dopaminemaxxing 0.35 Hotfix

Independent offline job-card UI practice simulator. Not affiliated with Grab. All offers, earnings and locations are fictional. Use only while stationary; never use during driving or navigation.

## v0.35 hotfix
- Countdown test: enter 1–120 seconds and tap Mulai countdown, then confirm. It runs once in the foreground service even if the app is minimized, without altering the saved normal interval. A running recurring session resumes its normal interval after the test; a standalone test ends automatically 60 seconds after firing. If the existing session is nearly finished, a standalone test replaces it instead.
- Status shows seconds until the next event and the last delivery result. The ongoing notification also displays a countdown on supported Android versions. Service events are logged with tag Dopaminemaxxing.
- Full cards appear automatically when the simulator itself is focused. Outside the simulator, a clearly marked compact practice banner can appear automatically on the launcher or supported calculator, with an ordinary notification as fallback. The full card is not shown automatically above other apps. The optional foreground detection now examines up to 30 minutes of usage events, rather than only the preceding minute.
- Background scheduling stays in the foreground service. This does not guarantee execution if Android or HiOS kills or suspends the process. Keep the screen unlocked during stationary testing; swiping the task away ends the session. No wake lock, automatic battery-exemption request, or background Activity launch.
- Selected sound can play for the background notification when the device is interactive and unlocked, respecting silent mode and DND. Existing sound time limit retained.
- Version code 4, version name 0.35-hotfix. Root build configuration unchanged.

## Retained v0.3 changes
- Bold time values in Turbo and Sortir; descriptive text remains regular.
- Bike Hemat simulated fare is capped at Rp30,000. If the configured minimum exceeds the cap, both ends of the range are capped at Rp30,000 for Bike Hemat only. Other services are unchanged.
- Native Android ringtone picker, saved local choice, optional sound and Test ringtone. The system ringtone is not changed. Sound is disabled by default, respects silent/vibrate and Do Not Disturb, and stops on dismissal or after at most eight seconds. Custom sounds depend on the device picker and available URI access.
- Optional Android system overlay for stationary practice (Android 10+). This is a compact, distinct, non-interactive SIMULASI banner, not the full-screen job card. It can appear automatically on the launcher or supported calculator apps only when the recent foreground activity can be identified. It disappears after eight seconds or when the app changes; app detection is best-effort and may be delayed by the OS. The full job card is opened from the simulation notification. Unknown foreground apps, lock screen, other apps, missing permissions, and older Android versions use notification-only mode.
- Overlay and usage access are optional and must be granted through Android settings; usage events are checked locally, never saved or transmitted. No accessibility service, Internet access, or interaction with GrabDriver. Overlay is off by default.
- Existing 30-minute session limit, Stop notification and 10/30/60-second Sortir countdown retained. 

## Build and test
Upload the `app` folder and this README to the existing repository. Keep its working root Gradle files and GitHub Actions workflow unchanged. Download the APK artifact from the completed Build APK workflow. Debug signing may differ across CI builds; if the update is rejected because of a signing mismatch, uninstall the previous test APK first (this clears its saved settings).

1. Preview Turbo and Sortir inside the app. Test Bike Hemat alone with a range above Rp30,000.
2. Choose a ringtone from the Android picker, enable it and test. Check silent mode and dismissal. Custom sounds may vary by OEM.
3. While stationary, enable the optional overlay, grant both requested permissions, enable app notifications and leave the normal interval at its usual setting. Enter 10 in Countdown test, tap Mulai countdown and confirm, then return to the Android home screen or open a supported calculator. The compact banner appears only if the recent foreground activity is recognized. A notification is available to open the full card. If recognition fails, the notification is the fallback. No overlay appears on arbitrary apps by design. Stop the session when finished.

No Android SDK/device build was performed in the authoring environment. The original fare rule was unchanged; the updated ZIP and XML are checked. Device behavior and Gradle compilation need CI/device verification.
