# Fix Missing Keystore Build Error

The build is failing because `app/build.gradle.kts` explicitly requires a `debug.keystore` file in the project root, which is missing and ignored by Git. This plan switches the project to use the standard Android debug signing configuration, which automatically generates and uses a keystore in the user's home directory.

## Proposed Changes

### Build Configuration

#### [MODIFY] [app/build.gradle.kts](file:///Users/zou/prj/lingua/app/build.gradle.kts)
- Remove the custom `debugConfig` from `signingConfigs`.
- Remove the explicit `signingConfig` assignment in the `debug` build type.
- This allows the Android Gradle Plugin to fall back to its default debug signing mechanism.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:assembleDebug` to verify that the project now builds successfully.
