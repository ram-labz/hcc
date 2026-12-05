# HCC

Home Command Center, a tablet-first Android dashboard. HCC is the internal project name; assistant identity is configurable.

## V0.1 foundation

- Native Android landscape-friendly dashboard with a 2x2 home screen, sidebar, clock and light/dark themes.
- Local family calendar entries, saved routine schedules and settings persist on the tablet.
- Tap-to-dictate using the available Android speech recognizer (on-device when available). This is not an AI conversation or always-listening wake word yet.
- Optional Home Assistant HTTPS or loopback connection test; no external server is needed to use the local dashboard.
- Camera and location sections intentionally show disconnected states until integrations exist. Saved routines are plans only: no actions are executed or scheduled in the background yet.

## Build locally

Install Android Studio, Android SDK 35, JDK 17 and Gradle 8.9. Open the repository in Android Studio or run `gradle :app:assembleDebug` from its root. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. A manual GitHub Actions APK workflow is available; local development does not require paid services.

Run `gradle :app:lintDebug :app:testDebugUnitTest` before an APK build. This initial source has not been compiled against the Android SDK in the authoring environment. The Gradle wrapper is not included yet.

## Architecture and next steps

Android is initially the host for the interface and local data. Smart home access will be implemented via a provider boundary, with Home Assistant as a candidate, not a mandatory backend. Investigate tablet-hosted Home Assistant separately on target hardware; HA-Pocket and private Apple Find My APIs are not assumed to work. A dedicated mini PC can later expose the same provider interface and host DOOM or local AI. Never persist API keys in the repository, expose control services publicly, or execute lock/garage/security actions without explicit configuration and authorization. Camera, family location, Apple calendar sync, wake-word detection, voice AI, and reliable scheduled execution need implementation and device validation.

## iPhone companion

See the [companion and shared host roadmap](docs/companion-roadmap.md) for Alexa-style mobile access, secure local and remote connectivity, and future mini PC migration.
