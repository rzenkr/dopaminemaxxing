# Dopaminemaxxing 0.2 Alpha

Independent offline job-card UI practice simulator. Not affiliated with Grab. All offers, earnings and locations are fictional; use only while stationary, never while driving.

## Changes
- Turbo: vector check, square-edged dialog, regular typography, plain tap-to-continue text.
- Sortir: custom vectors, payment and promotion badges, gem, service icons, pickup/drop-off timeline, right-aligned distances and circular countdown (10/30/60 seconds).
- Background practice: explicit start, Android notification permission, silent notification with Stop; tap a practice notification to open the simulator. No overlay, no automatic fullscreen launch, no access to other apps. Sessions expire after 30 minutes; interval settings accept 0.1–30 minutes. Swiping away the app stops the session. No audio, vibration, location, account access, or internet.
- Existing Gradle and successful GitHub Actions workflow retained. Version code 2; version name 0.2-alpha.

## Build and test
Download the artifact from a completed Build APK workflow and extract the debug APK. A previous debug APK may use a different signing key on a new CI runner; if Android rejects the update, uninstall the previous test build first (its saved settings will be lost). Do not bypass Play Protect.

Test both modes and all seven services using the Home screen preview controls. To test background, grant notification permission, set a short interval and start a session while stationary; switch apps, then open the practice notification from the notification shade. Stop ends the session. Background timing may be delayed by Android power management. No emulator/device or Android compiler test was performed in the authoring environment.
