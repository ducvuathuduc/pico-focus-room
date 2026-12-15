# Pico Focus Room

A calm focus timer room for PICO headsets, built with the **PICO Spatial SDK (Kotlin, PICO OS 6)** for the PICO Space Program. Ported from an earlier WebXR prototype after the team confirmed web apps are not an eligible competition track.

## What it does
- Spatial window built with `DefaultWindowContainer`, `PicoTheme`, and PICO Spatial UI `Text`/`Button` components (`com.pico.spatial.ui.design`).
- Glowing breathing ring (4 seconds in, 4 seconds out) drawn around the timer.
- 25-minute focus timer with start/pause, reset, and a session-complete state.
- Timer state is pure Kotlin in `FocusTimer.kt`, so it is easy to unit test.

## Track
- Track A: Android / Kotlin with the PICO Spatial SDK (`com.pico.spatial` BOM 6.3.4).
- Entry points: `SpatialApplication` launches `mainApp` via `com.pico.spatial.ui.foundation.dsl.launch`; `LaunchActivity` extends `SpatialLaunchActivity`.
- The manifest declares the `pico.spatial.windowcontainer` metadata for the main spatial window.

## Run
1. Open the project in Android Studio with the PICO Spatial SDK / PICO OS 6 tooling.
2. Sync Gradle (the PICO SDK artifacts come from the ByteDance PICO repository in `settings.gradle.kts`).
3. Build and deploy the `app` module to a PICO headset or the PICO emulator.

## Next
- Session presets (5 / 25 / 50 minutes) selectable in the spatial window.
- Ambient sound toggle.
- Test on a physical PICO headset.
