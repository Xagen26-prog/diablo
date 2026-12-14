# Android build integration — M0

Status: **project integration is not complete**. The native CMake target exists, but this repository does not yet contain a complete Gradle application, SDL Android Java glue, or a verified APK.

## SDL3's supported Android layout

SDL3's official Android guide recommends starting from the `android-project` directory in the SDL source tree. That project supplies the Java Activity and JNI glue SDL needs. The Gradle app must point its external CMake build at this repository's top-level `CMakeLists.txt`, and the Android native target must be a shared library named `main`.

Official guide: https://wiki.libsdl.org/SDL3/README-android

## Current native configuration

The top-level CMake file switches to an Android shared-library target named `main`, uses GLESv3, and compiles the same engine source files as desktop.

## Remaining Android tasks

1. Add the official SDL3 Android project template, including its Gradle wrapper and SDL Java/JNI glue.
2. Configure its app module to use this repository's top-level CMake file.
3. Set the application ID, display name, minimum SDK, and supported ABIs.
4. Build a debug APK for `arm64-v8a` with a known Android SDK/NDK installation.
5. Install and launch on a physical Android device.
6. Verify pause/resume, rotation/resize, touch input, and graphics-context restoration.

Do not treat the presence of the native CMake target as proof that an APK can already be built. An APK build and device launch must be observed before marking Android M0 complete.
