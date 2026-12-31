# Knox Core Real Feature & Permission Plan

Target: Android 17 / API 37, Samsung Galaxy A07. This document distinguishes real Android capabilities from game-specific features that cannot be guaranteed by a normal app.

## Permission principles
- Ask for each permission only when the related feature is enabled, with a clear explanation.
- Never silently grant or bypass Android/Samsung user-consent screens.
- Re-check permissions on Activity resume; provide a settings shortcut and graceful fallback.
- Do not request unrelated sensitive permissions (SMS, contacts, call logs, location, package-wide visibility, or storage access).

## Existing manifest permissions to validate and connect
- SYSTEM_ALERT_WINDOW: user-granted overlay access for floating HUD/crosshair.
- FOREGROUND_SERVICE + FOREGROUND_SERVICE_SPECIAL_USE: user-started HUD service; notification required.
- POST_NOTIFICATIONS: overlay service notification on Android 13+.
- ACCESS_NOTIFICATION_POLICY: only for optional DND control; user grants Notification Policy access in Settings.
- WRITE_SETTINGS: only for optional brightness control; user grants Modify System Settings in Settings.
- RECORD_AUDIO: runtime permission for Voice Studio recording/effects.
- MODIFY_AUDIO_SETTINGS: audio controls; does not guarantee global EQ or microphone/game audio routing.
- VIBRATE: haptics if implemented.

## Feature truth / implementation targets
- Game library: enumerate launchable apps using package visibility rules; launch and pin supported.
- Device telemetry: battery/charging/temperature, memory availability, display refresh, volume/brightness; CPU sysfs data is device/kernel-dependent and must show unavailable when blocked.
- FPS: current Choreographer measurement is the app/HUD frame cadence, NOT reliable actual game FPS. Label accurately; real game FPS requires supported system/game telemetry.
- RAM cleaner: GC only affects Knox Core's own process; do not claim it cleans all phone RAM or boosts game FPS.
- Floating HUD/crosshair: overlay is a real feature when user grants overlay permission; crosshair is visual only and does not change aim/game controls.
- Audio EQ: Android audio effects depend on audio session/device support; session 0/global audio is often restricted. Display active/applied/unsupported status honestly.
- Voice effects: mic recording/playback in app can be implemented with RECORD_AUDIO; live voice changing in third-party game/VoIP is not guaranteed because Android audio routing and app capture restrictions.
- Sensitivity/texture panels: settings/profile UI only unless a supported game-specific integration exists. Do not claim they alter game settings or graphics automatically.
- Macro/touch automation: use Android AccessibilityService only with user-enabled accessibility consent and clear disclosure. Android restrictions and game anti-cheat mean no guaranteed in-game automation; avoid hidden taps, anti-cheat bypass, or unattended gameplay.

## Engineering checklist
1. Build a permission center with per-feature status, rationale, Android Settings intents, and resume refresh.
2. Add a properly declared user-enabled AccessibilityService only for transparent user-requested assistive actions.
3. Connect each feature to a real engine and explicit state/error reporting.
4. Add lifecycle-safe service start/stop, notification actions, and permission-denied handling.
5. Correct misleading labels (actual game FPS, RAM boost, applied sensitivity/texture, global mic routing).
6. Run Gradle build, lint, unit tests, and device tests before calling the APK complete.
