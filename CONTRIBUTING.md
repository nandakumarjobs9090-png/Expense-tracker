# Contributing to IN N OUT

Thanks for helping improve **IN N OUT**!

## Development Setup

You only need **JDK 17** and Android SDK Platform 35 (or let GitHub Actions CI run tests on your pull request).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

### Key Guidelines
- Keep personal data offline-first (`Room` / `SharedPreferences`) with zero analytics SDKs or telemetry.
- Add or update JUnit tests in `app/src/test/java/com/innout/app/` when changing parsers, analytics, forecasting, recurring schedules, budgets, or backup rules.
- Never commit real bank account numbers, OTPs, keystores, or personal screenshots.

## Optional: Signed Release APKs in GitHub Actions

By default, CI builds a debug APK when no release keystore secrets are configured. To enable persistent signed `assembleRelease` APKs on your fork or repository, add these four GitHub Actions secrets (**Settings → Secrets and variables → Actions**):

- `SIGNING_KEYSTORE_BASE64`: Base64-encoded `.jks` keystore file
- `SIGNING_STORE_PASSWORD`: Keystore password
- `SIGNING_KEY_ALIAS`: Key alias inside the keystore
- `SIGNING_KEY_PASSWORD`: Key password
