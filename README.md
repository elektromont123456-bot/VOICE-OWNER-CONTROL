# VOICE OWNER CONTROL

Android voice-control project. Current MVP baseline: Android foreground microphone service that continuously listens for the Russian wake phrase **«Треш 26»** using the device's installed speech-recognition provider.

## Current status

- Android app module (Kotlin).
- Foreground microphone service with persistent notification.
- Runtime microphone and notification permission requests.
- Russian wake phrase detection (ru-RU).
- GitHub Actions builds a debug APK and uploads it as an artifact.

## Important security limitation

**Wake-word detection is not speaker identification.** The current MVP does not yet contain a trained speaker-verification model, anti-replay/liveness detection, or a secure owner voice profile. Therefore it deliberately does not execute phone-control commands after hearing the wake phrase. Do not treat this build as owner-only or as a security/authentication product.

The next development stage must add an on-device speaker-embedding model, owner enrollment with multiple utterances, threshold calibration, replay/spoof resistance, and tests against other speakers before enabling command execution.

## Android limitations

- Android requires the user to grant microphone permission and start the microphone foreground service from the visible app.
- A persistent notification is shown while listening.
- Speech recognition availability and offline behavior depend on the speech service installed on the device. This MVP may use a network-backed recognizer; it does not guarantee offline recognition.
- Battery optimization and vendor-specific background restrictions can affect continuous listening.
- Some system settings cannot be changed silently by third-party apps; Android may require a settings screen or explicit user action.

## Build

GitHub Actions runs gradle assembleDebug on pushes to main. Download voice-owner-control-debug from the successful workflow run's Artifacts section.

## Default wake phrase

Треш 26
