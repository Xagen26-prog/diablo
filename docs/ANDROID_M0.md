# Android build integration — M0

Status: **Android packaging is wired into CI, but the APK build and device launch are not yet verified.**

## SDL3 Android project

The CI workflow downloads the official SDL3 `android-project` template for SDL 3.2.28. This supplies the Java Activity and JNI glue needed by SDL on Android. The workflow configures the app module to build this repository's top-level CMake project and creates an `arm64-v8a` debug APK.

Official guide: https://wiki.libsdl.org/SDL3/README-android

## Native configuration

The top-level CMake file creates an Android shared-library target named `main`, uses OpenGL ES 3, and compiles the engine sources for Android. The Android workflow installs CMake 3.24.0 to satisfy the repository's `cmake_minimum_required(VERSION 3.24)`.

## Verification still required

1. Confirm that GitHub Actions starts the Windows and Android jobs.
2. Resolve any compiler, Gradle, or packaging errors reported by those jobs.
3. Download and install the debug APK on a physical Android device.
4. Verify startup, pause/resume, rotation/resize, touch input, and graphics-context restoration.

Do not treat the presence of the workflow or native CMake target as proof that an APK can already be built. An APK artifact and a successful device launch must be observed before marking Android M0 complete.
