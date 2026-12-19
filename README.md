# VOICE OWNER CONTROL

Android voice-control project. The app listens for the Russian wake phrase «Треш 26» and is being extended with owner-only hands-free navigation.

## Current implementation

- Kotlin Android application.
- Foreground microphone service with persistent notification.
- Runtime microphone and notification permission requests.
- Russian wake phrase detection (ru-RU).
- Accessibility bridge for Android navigation actions: Back, Home, Recents, Notifications, Quick Settings, scroll up and scroll down.
- Accessibility service does not collect or store screen text or UI events.
- Accessibility service is enabled explicitly by the user in Android Accessibility settings.

## Security status — commands remain locked

**Wake-word detection is not speaker identification.** The project does not yet contain a trained speaker-verification model, owner enrollment, anti-replay/liveness checks, or a calibrated verification threshold.

The accessibility bridge checks a short-lived local owner-verification session named owner_verified_until before executing any command. No current code sets this session, so commands remain locked until real voice verification is implemented. Do not manually set this preference or treat this build as owner-authenticated.

## Planned next stages

1. Add on-device voice enrollment using several speech samples.
2. Integrate and validate an on-device speaker-embedding model.
3. Calibrate verification thresholds and add replay/spoof-resistance measures.
4. Connect recognized commands to the accessibility bridge.
5. Add app launching and supported system controls, respecting Android permissions and confirmation requirements.

## Android limitations

- Android requires microphone permission and a user-started microphone foreground service.
- A persistent notification is shown while listening.
- Speech recognition availability and offline behavior depend on the speech service installed on the device. Offline recognition is not guaranteed.
- Accessibility service must be explicitly enabled by the user in Android settings and is intended for assistive hands-free navigation.
- Some system settings cannot be changed silently by third-party apps; Android may require a settings screen or explicit user action.
- Continuous listening may be affected by battery optimization and device-vendor background restrictions.

## Build

GitHub Actions runs gradle assembleDebug on pushes to main. Download voice-owner-control-debug from the successful workflow run's Artifacts section.

## Default wake phrase

Треш 26
