# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

`./gradlew` needs a JDK. If `java` is not on the PATH, point `JAVA_HOME` at the one bundled with Android Studio (`<android-studio>/jbr`).

```bash
./gradlew assembleDebug                # build debug APK
./gradlew installDebug                 # install on a connected device/emulator
./gradlew lintDebug                    # Android lint
./gradlew testDebugUnitTest            # JVM unit tests (app/src/test)
./gradlew connectedDebugAndroidTest    # instrumented/Compose UI tests (app/src/androidTest), needs a device

# Single test class or method
./gradlew testDebugUnitTest --tests "com.example.app_anoto.ExampleUnitTest"
./gradlew testDebugUnitTest --tests "com.example.app_anoto.ExampleUnitTest.addition_isCorrect"
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.app_anoto.ExampleInstrumentedTest
```

## Architecture

Single-module (`:app`) Android app using Kotlin, Jetpack Compose and Material 3. It is still the Android Studio starter template: `MainActivity` hosts all UI through `setContent`, wrapped in `AppanotoTheme`. There is no navigation, ViewModel, persistence or DI layer yet.

- **Naming differs by context:** the directory is `appanoto`, the Gradle root project is `app-anoto`, the package/applicationId is `com.example.app_anoto`, and the theme is `AppanotoTheme` / `Theme.Appanoto`.
- **Theme colors:** `AppanotoTheme` defaults to `dynamicColor = true`, so on Android 12+ the wallpaper-derived palette overrides the colors in `ui/theme/Color.kt`.
- **Edge-to-edge** is enabled in `MainActivity`; screens must apply the `Scaffold` inner padding.

## Build configuration

- Dependencies and versions are declared in `gradle/libs.versions.toml`. Compose artifacts have no version there because the Compose BOM sets it.
- AGP 9 has built-in Kotlin support, so only the Compose compiler plugin is applied. Do not add `org.jetbrains.kotlin.android`.
- Repositories can only be declared in `settings.gradle.kts` (`FAIL_ON_PROJECT_REPOS`).
- Release builds run R8 through the `optimization` block, limited by `packageScope` to `androidx`, `kotlin` and `kotlinx`. Keep rules go in `app/src/main/keepRules/`, not `proguard-rules.pro`.
- `minSdk` is 24 and core library desugaring is not enabled, so APIs such as `java.time` (API 26) are not safe to use without adding it.
- The configuration cache is on, so custom build logic must be compatible with it.
