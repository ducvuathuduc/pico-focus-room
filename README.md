# Pico Focus Room

A calm focus timer room for PICO headsets, built with the **PICO Spatial SDK (Kotlin, PICO OS 6)** for the PICO Space Program. Ported from an earlier WebXR prototype after the team confirmed web apps are not an eligible competition track.

## What it does
- Spatial window built with `DefaultWindowContainer`, `PicoTheme`, and PICO Spatial UI `Text`/`Button` components (`com.pico.spatial.ui.design`).
- Breathing ring (4 seconds in, 4 seconds out) drawn around the timer.
- 25-minute focus timer with start/pause, reset, and a session-complete state. The countdown and breathing cue share a monotonic clock, so delayed UI updates do not extend a session.
- Timer state is pure Kotlin in `FocusTimer.kt`, so it is easy to unit test.

## Track
- Track A: Android / Kotlin with the PICO Spatial SDK (`com.pico.spatial` BOM 6.3.4).
- Entry points: `SpatialApplication` launches `mainApp` via `com.pico.spatial.ui.foundation.dsl.launch`; `LaunchActivity` extends `SpatialLaunchActivity`.
- The manifest declares the `pico.spatial.windowcontainer` metadata for the main spatial window.

## Build and test
Use JDK 17, [Gradle 8.10.2](https://gradle.org/release-checksums/), and the Android SDK with Platform 35, Build Tools 35.0.0 and Platform Tools. Set `JAVA_HOME` and `ANDROID_HOME` to your installations. Run from the repository root with `gradle` on your path. The project has no Gradle wrapper.

```sh
gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

The first build downloads the PICO 6.3.4 libraries from [PICO's documented Maven repository](https://developer.picoxr.com/document/spatial-sdk/project-structure-and-dependency-configuration/). The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Check the test results in `app/build/reports/tests/testDebugUnitTest/index.html`.

For a separate JVM-only check, install Kotlin 2.0.0 and run `bash scripts/check-focus-timer.sh`. This command exercises the timer without the Android SDK.

## Try it on the PICO emulator
1. Start a fresh [official PICO emulator](https://developer.picoxr.com/document/spatial-toolkit/install-pico-emulator/) from Android Studio. Use the PICO OS 6.3 series and check the device ID with `adb devices`.
2. Run `adb -s SERIAL install app/build/outputs/apk/debug/app-debug.apk`, replacing `SERIAL` with the emulator ID. Open **Pico Focus Room** from its launcher.
3. Expect **25:00**. Tap **Start**, switch away briefly while keeping the window open, then return. The timer should include that time. Pause for several seconds and confirm the display stays fixed. Resume and use **Reset** to return to **25:00** paused.
4. Resize the window and check both buttons and the entire ring. Let a full session finish. Expect **00:00**, a completion message and **Start again**. Try closing and reopening separately.

## Timing and lifecycle
The timer samples Android's `elapsedRealtime()`, including sleep, while a session is running. The UI refreshes roughly every 100 ms. A delayed frame catches up on the next sample. Paused time is excluded. State lives in the current composition. There is no restoration after that composition is discarded or the process dies.

The current entry point is `LaunchActivity` and the ring is drawn on a Compose canvas. Its scale ranges from 0.85 to 1.15 in an eight-second triangular cycle. See the [startup path](DEVLOG.md#how-the-window-starts) and [timer example](TUTORIAL.md#1-pass-time-into-the-timer).

## Next
- Session presets (5 / 25 / 50 minutes) selectable in the spatial window.
- Ambient sound toggle.
- Test on a physical PICO headset.
