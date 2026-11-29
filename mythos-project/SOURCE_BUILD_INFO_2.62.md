# MYTHOS 2.62 — source project used for APK build

This source project corresponds to package `com.build.mythos`, versionName `2.62`, versionCode `77`.

## Included build fixes
- `CommandLog.migratePlaintextIfNeeded` is `internal` to match its internal `SecretCryptoProvider` parameter.
- In `TouchTargets.kt`, imports appear before declarations as required by Kotlin.
- The version was advanced from 2.61 / 76 to 2.62 / 77.

## Build APK
Requires JDK 17+ and Android SDK Platform 34 / Build Tools 34.0.0. Set `sdk.dir` in `local.properties` for your machine, then run:

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Signing-key warning
This source bundle includes the MYTHOS debug signing key and `keystore.properties` so APKs can be signed with the same certificate as the previous APK and installed as in-place upgrades. Keep this ZIP private; do not publish or commit the signing key. It is a debug key, not a production release key.

## Unit tests

Verified with `./gradlew testDebugUnitTest`: **PASS** (808 tests, 0 failures, 0 errors, 0 skipped).
