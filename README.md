# Pico Focus Room

A calm focus timer room for PICO headsets, built with the **PICO Spatial SDK (Kotlin, PICO OS 6)** for the PICO Space Program. Ported from an earlier WebXR prototype after the team confirmed web apps are not an eligible competition track.

## What it does
- Spatial window built with `DefaultWindowContainer`, `PicoTheme`, and PICO Spatial UI `Text`, `Button` and `TextField` components (`com.pico.spatial.ui.design`).
- Breathing ring (4 seconds in, 4 seconds out) drawn around the timer.
- 25-minute focus timer with start/pause, reset, and a session-complete state. The countdown and breathing cue share a monotonic clock, so delayed UI updates do not extend a session.
- Timer state is pure Kotlin in `FocusTimer.kt`, so it is easy to unit test.

## Return Rail

When you stop reading, type a short cue such as **p. 12, line 3** in the side panel. Tap **Mark & pause**. The timer pauses at that moment. When you return, find the place yourself and tap **Resume** once to continue the same session. You can also use **Pause** and **Resume** without a marker.

- Type in **Draft mark: page or line**. **Saved mark** is the cue that survives reopening. On keyboards that send **Done**, it activates **Mark & pause** while running and **Save mark** while idle or paused. An invalid cue leaves the timer and previous mark alone.
- If time runs out while editing, the draft stays visible as unsaved until you discard it, reset, start again or leave the composition. A delayed save cannot pause a resumed session or submit a newer draft.
- Enter one line of up to 40 characters. **Save mark** saves or replaces the cue and keeps the timer running, paused or idle. Spaces at each end are trimmed. **Clear saved mark** removes the saved cue and leaves the timer alone.
- The cue is visible in Focus Room. Only text you enter supplies the location. Focus Room has no access to another app’s page or scroll position.
- The saved cue can return with the timer if the host restores Compose state. An unsaved draft is discarded when the composition is recreated. **Reset** asks for confirmation if a mark or draft would be lost. **Confirm reset** and **Start again** clear both. **Cancel reset** keeps the timer and marks unchanged.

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
For a release candidate, use the [runtime evidence checklist](docs/pico-runtime-check.md) to tie the installed APK and recording to the same commit.

1. Start a fresh [official PICO emulator](https://developer.picoxr.com/document/spatial-toolkit/install-pico-emulator/) from Android Studio. Use the PICO OS 6.3 series and check the device ID with `adb devices`.
2. Run `adb -s SERIAL install app/build/outputs/apk/debug/app-debug.apk`, replacing `SERIAL` with the emulator ID. Open **Pico Focus Room** from its launcher.
3. Expect **25:00**. Tap **Start**, switch away briefly while keeping the window open, then return. The timer should include that time. Pause for several seconds and confirm the display stays fixed. Tap **Resume** and use **Reset**. Expect **25:00** and **Start**, not **Resume**.
4. Tap **Start** again. Resize while running, then pause and resize again. Check the time, all controls, keyboard and entire ring after each change. Tap **Resume** before leaving the window in the background until the session ends. On return, expect **00:00**, a completion message and **Start again**.
5. If the host supports recreating the window with saved state, repeat this check across recreation. Test closing and reopening separately. Record whether the host restored the session or started a fresh one.
6. Start a running session (use **Start again** if the timer has finished) and enter **p. 12**. Confirm time is still running before **Mark & pause**. Switch away, return and check the saved cue and paused label. Replace it with **p. 17** and tap **Resume** once. Enter **p. 18** and tap **Save mark**. Confirm the cue changes while time continues to count down. Tap **Clear saved mark** and check that time still advances.
7. Check that **Draft mark: page or line** stays visible as you type, even when the draft is identical to the **Saved mark**. Try **Done** with spaces, a valid cue and a replacement while paused. Confirm only a valid cue saves. Test the accessible label and validation message with a screen reader. Let the session end with a draft in the field and check that the field is read-only and named **Unsaved draft: page or line** without replacing the saved cue.

## Check the room at different sizes

The window requests at least 900 × 640 dp. At content widths below 736 dp after padding, Return Rail moves under the timer. Scroll vertically when the controls need more height. The timer comes first in either arrangement.

To test, save a long cue, resume and enter a 41-character draft. With the validation message visible, check that you can reach **Pause**, **Reset**, the editor, the disabled **Mark & pause** and **Save mark** buttons, then **Clear saved mark**. Correct the draft. Check focus in that order and confirm that **Mark & pause** now saves. Repeat with enlarged text and the keyboard open. Verify on the PICO emulator which window sizes and text scales it actually supports.

## Timing and lifecycle
The timer samples Android's `elapsedRealtime()`, including sleep, while a session is running. The UI waits 100 ms and then samples the clock on a display frame. A delayed frame catches up on the next sample. Paused time is excluded.

When the host saves and restores Compose state, the timer retains its duration, exact remaining milliseconds and a clock sample for a running session. Time spent away counts while running. Paused and finished sessions stay paused or finished. If the clock reads earlier than the saved sample, the timer keeps the saved remainder paused. A fresh window without restored state starts at **25:00**. The app does not persist a session to disk or schedule background notifications.

The current entry point is `LaunchActivity` and the ring is drawn on a Compose canvas. Its scale ranges from 0.85 to 1.15 in an eight-second triangular cycle. See the [startup path](DEVLOG.md#how-the-window-starts) and [timer example](TUTORIAL.md#1-pass-time-into-the-timer).

## Next
- Session presets (5 / 25 / 50 minutes) selectable in the spatial window.
- Ambient sound toggle.
- Test on a physical PICO headset.
