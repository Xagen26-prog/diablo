# M0 — build and status

## What exists

- C++20 engine entry point and main loop.
- SDL3 platform startup, window creation, event polling, and clean shutdown.
- OpenGL 3.3 Core setup for desktop and OpenGL ES 3.0 setup for Android.
- Basic frame timing and a dark clear-screen render pass.
- SDL-backed info/warning/error logging.
- Windows build and Android debug APK jobs in GitHub Actions.

This is a foundation test, not yet a playable game. There are no characters, maps, combat, or asset renderer in M0.

## Windows build

Requirements: CMake 3.24+, a C++20 compiler (Visual Studio 2022 recommended), Git, and an internet connection for the first SDL3 FetchContent download.

From the repository root:

```powershell
cmake -S . -B build -DCMAKE_BUILD_TYPE=Debug
cmake --build build --config Debug
```

Run `build/Debug/ashen_engine.exe` with a multi-configuration generator, or `build/ashen_engine.exe` with a single-configuration generator.

## Android packaging

The CI workflow downloads the official SDL3 3.2.28 `android-project` template. This supplies SDL's Java Activity and JNI bridge. The workflow configures its app module to build this repository's top-level CMake project and packages an `arm64-v8a` debug APK.

The app label is **Пепельные земли** and the manifest declares OpenGL ES 3.0. CMake 3.24.0 is installed to match the root CMake requirement.

Official SDL3 Android guide:
https://wiki.libsdl.org/SDL3/README-android

## Verification status

A configured workflow is not proof of a successful build. The Windows build, Android APK artifact, and physical-device launch must each be checked from actual CI/device results before M0 can be marked complete.

Remaining checks:
1. Confirm GitHub Actions starts both jobs.
2. Fix any compiler, Gradle, or packaging errors from their logs.
3. Install and launch the APK on a physical Android device.
4. Verify pause/resume, rotation/resize, touch input, and graphics-context restoration.

## Known M0 limitations

- Rendering is only a clear-screen test.
- Android pause/resume and graphics-context recreation still need dedicated handling and device testing.
- Input is currently limited to quit/window-close and Escape on desktop.
- No successful CI build or device launch is claimed yet.
