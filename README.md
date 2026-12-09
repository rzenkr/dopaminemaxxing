# Dopaminemaxxing 0.37 Diagnostic Hotfix

Independent offline job-card UI practice simulator. Not affiliated with Grab. All orders, fares and locations are fictional. Only use while stationary, never while driving.

## v0.37
- Reset the last-result text and timing trace when a new countdown or session starts.
- Added a local timing report in Home: Lihat / salin diagnostik. Reports elapsed realtime and uptime, due and actual callback time, callback source, heartbeat gaps, process ID, and Activity/service lifecycle transitions. A bounded history (36 events) is kept, and a checkpoint is saved approximately every five heartbeats and at important events. No personal data or network access is needed. The report from a stopped process may be incomplete.
- The original bounded sessions, stop action, notification fallback, launcher-only one-shot preview, stale-event rejection, non-wakeup process-bound alarm and timer remain unchanged. No new permissions or attempts to override OEM power management. This is a diagnostic build, not a confirmed fix for background suspension.
- Existing UI, fare rules, ringtone and settings retained. Version code 6, version name 0.37-hotfix. Root Gradle and GitHub Actions workflow unchanged.

## Test while stationary
1. Upload app/ and README.md to the existing repository, retain the working workflow. Build in Actions and install the debug APK. A different debug signing key may require uninstalling the previous version, which clears settings.
2. Stop any old session. Start a 40-second countdown test, return to the unlocked Android launcher and keep the screen on. After roughly 50–60 seconds, open the simulator, open Lihat / salin diagnostik and copy the log. Stop the session afterwards.
3. Repeat with a 25-second test as a control. Save each report before starting a new test. If the process was restarted, the report will identify the earlier PID and may contain only the last saved checkpoint.
4. The logs help distinguish scheduling delay, callback source, lifecycle changes and preview eligibility. They do not by themselves prove a specific HiOS mechanism.

Pure Java timing trace checked locally; Android compilation and device behavior require CI and phone testing.
