# Devlog: Porting Pico Focus Room to the PICO Spatial SDK

December 16, 2026 — PICO Space Program build log

## Why I rebuilt this natively

Pico Focus Room started as a small WebXR prototype. When I checked the PICO Space Program rules, web apps were not an eligible track, so keeping the prototype in the browser would not have counted. Instead of dressing up the old version, I removed the WebXR code and rebuilt the idea as a native spatial window in Kotlin with the PICO Spatial SDK for PICO OS 6. The goal stayed the same: a calm place to start one focused work session without a busy interface competing for attention.

## One session in a spatial window

The timer initializes at `25:00` and stays paused until you press Start. The primary button changes from **Start** to **Pause** to **Resume**. The [Return Rail](README.md#return-rail) lets you save a typed cue and pause with one tap. Reset clears the cue and returns the timer to `25:00` paused. At zero, the interface shows “Session complete. Take a breath.” and offers **Start again**.

## How the window starts

The [manifest](app/src/main/AndroidManifest.xml) declares `LaunchActivity` as the launcher for the `Default` window. [LaunchActivity](app/src/main/java/com/ducvuathuduc/picofocusroom/app/LaunchActivity.kt) extends the SDK's `SpatialLaunchActivity`. In [SpatialApplication](app/src/main/java/com/ducvuathuduc/picofocusroom/app/SpatialApplication.kt), `onCreate()` calls `launch(::mainApp)`. [Main.kt](app/src/main/java/com/ducvuathuduc/picofocusroom/Main.kt) places `FocusRoom` inside `DefaultWindowContainer` and `PicoTheme`.

[FocusRoom.kt](app/src/main/java/com/ducvuathuduc/picofocusroom/FocusRoom.kt) draws two circles on a Compose `Canvas`. The blue ring follows the timer's elapsed time. While running, the UI samples `SystemClock.elapsedRealtime()` roughly every 100 ms. Delayed updates catch up, and [paused time is excluded](TUTORIAL.md). The timer now uses Compose saved state. [Restoration depends on the host](README.md#timing-and-lifecycle).

## Build evidence and open checks

The checkout at `133c8c5` failed to build. After fixes to the Android and PICO SDK configuration, launcher import and window registration, a clean local build produced a debug APK with the updated timer. That build preceded the saved-state change. Its four Gradle JVM tests passed and lint reported six warnings and no errors.

Installation and launch on the official PICO emulator or a headset remain unverified. The next step is to follow the [build and emulator instructions](README.md#build-and-test), then check the ring, text and controls at the default and minimum window sizes.

Building for the PICO Space Program. #PICOSpaceProgram #PICO #XRDev
