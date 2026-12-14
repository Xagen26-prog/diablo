# M0 — build and status

## What exists

- C++20 engine entry point and main loop.
- SDL3 platform startup, window creation, event polling, and clean shutdown.
- OpenGL 3.3 Core setup for desktop and OpenGL ES 3.0 setup for Android.
- Basic frame timing and a dark clear-screen render pass.
- SDL-backed info/warning/error logging.

This is a foundation test, not yet a playable game. There are no characters, maps, combat, or asset renderer in M0.

## Windows build

Requirements: CMake 3.24+, a C++20 compiler (Visual Studio 2022 recommended), Git, and an internet connection for the first SDL3 FetchContent download.

From the repository root:

```powershell
cmake -S . -B build -DCMAKE_BUILD_TYPE=Debug
cmake --build build --config Debug
```

Run `build/Debug/ashen_engine.exe` with a multi-configuration generator, or `build/ashen_engine.exe` with a single-configuration generator.

## Android integration status

The native target is configured to become a shared library named `main` when CMake is invoked by the Android NDK. SDL3's Android Java/activity project is also required to package and launch that library. The Gradle wrapper and Android activity project have not yet been added, so a complete APK build is **not claimed** in this commit.

The official SDL3 Android guide describes the supported project layout and CMake integration:
https://wiki.libsdl.org/SDL3/README-android

Next Android task: add the SDL3 Android project template, configure its Gradle/CMake paths, then build an arm64-v8a debug APK with the installed Android SDK/NDK.

## Known M0 limitations

- Rendering is only a clear-screen test.
- Android pause/resume and graphics-context recreation still need dedicated handling and device testing.
- Input is currently limited to quit/window-close and Escape on desktop.
- No CI build has run yet; local toolchains are required to verify compiler and SDK compatibility.
