# AuraCycle

Private, offline-first menstrual cycle, symptom, energy, cervical fluid, and pill reminder tracker for Android built with Jetpack Compose and Room.

## Privacy & Local-Only Design

- **Zero Network Permissions**: The app does not declare `INTERNET` or `ACCESS_NETWORK_STATE`, has no analytics/crash telemetry SDKs, and makes zero network requests.
- **Local Storage**: All cycle logs, preferences, and PIN hashes are stored locally on your device using Room (`auracycle.db`) and DataStore (`auracycle_prefs.preferences_pb`), with offline JSON export/import in Settings.
- **System Backup**: Android Auto Backup (`allowBackup="true"`) is enabled in `AndroidManifest.xml` so Android's system backup/device transfer can restore your database when updating or switching phones if enabled in your Android system settings.

## Automatic GitHub Builds & Obtainium Updates

Every push to `main` / `master`, manual workflow dispatch, or `v*` tag push runs `.github/workflows/android-build-release.yml`:

1. Uses your private release keystore secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) when configured to publish `AuraCycle-release.apk`, or falls back to the repository debug keystore (`AuraCycle-debug.apk`) when secrets are absent.
2. Stamps each build with an incrementing `versionCode` (GitHub run number) and matching `versionName` (`1.0.<run_number>` or your pushed `v*` tag) so in-place updates work cleanly.
3. Runs `./gradlew :app:testDebugUnitTest`, uploads `auracycle-apks`, and publishes a GitHub Release with the APK attached for Obtainium.

### Updating with Obtainium

1. Open **Obtainium** → **Add App** and paste your GitHub repository URL (`https://github.com/<owner>/<repo>`).
2. Install `AuraCycle-debug.apk` from the latest GitHub Release.
3. Future pushes or `v*` tags increment `versionCode` and `versionName` while keeping the exact same signing key (`debug.keystore.base64`), so Obtainium updates the app in-place without losing your local data.

> Note: If you ever switch later from `AuraCycle-debug.apk` to a `AuraCycle-release.apk` signed with a separate private keystore, export a JSON backup in AuraCycle Settings first, because Android requires reinstalling when changing signing certificates.

### Optional: Signed Release APKs

To also build and attach `AuraCycle-release.apk` signed with your own upload key (`upload` alias), add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` keystore containing the `upload` key alias |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for the `upload` alias |

## Building Locally

```bash
# Decode the debug keystore once if it does not exist locally
base64 --decode debug.keystore.base64 > debug.keystore

# Run unit tests and build the debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug
```
