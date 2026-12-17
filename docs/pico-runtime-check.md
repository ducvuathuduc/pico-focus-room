# PICO OS 6 runtime check

This is an acceptance protocol, not a test result. A local Kotlin or Compose test does not count as a PICO pass.

## Build and bind the APK to its source

From a clean checkout of the candidate commit, record `git rev-parse HEAD`, then follow the [build instructions](../README.md#build-and-test). Record the Gradle, JDK and SDK versions and the SHA-256 of the APK you install: `sha256sum app/build/outputs/apk/debug/app-debug.apk` on Linux, `shasum -a 256 app/build/outputs/apk/debug/app-debug.apk` on macOS, or `Get-FileHash app/build/outputs/apk/debug/app-debug.apk -Algorithm SHA256` in PowerShell. Do not use an APK from a different commit.

On Linux/macOS, run `scripts/verify-debug-apk.sh app/build/outputs/apk/debug/app-debug.apk` before installing. If you already recorded a SHA-256, pass it as the second argument to reject an APK that does not match. Set `ANDROID_HOME` (or point `ANDROID_BUILD_TOOLS` at Build Tools 35.0.0). This checks package name, API levels, arm64 presence, signature and 16 KiB alignment; it does not prove source provenance or a successful launch.

## Official emulator walkthrough

Use the [PICO Emulator for PICO OS 6](https://developer.picoxr.com/document/spatial-toolkit/install-pico-emulator/). Record the emulator and OS build shown by the tooling. Before testing Focus Room on a new host, verify the [official sample scene](https://picospaceprogram.com/setup/native-kotlin.md) visibly opens and responds. Select the emulator explicitly with `adb -s SERIAL` for install and diagnostics, replacing `SERIAL` with the identifier from `adb devices`. Use the emulator's spatial input for the steps below rather than assuming a raw screen-coordinate tap represents a spatial interaction.

| Check | Action | Expected result |
| --- | --- | --- |
| Install and launch | Install the exact recorded APK, then open **Pico Focus Room**. Wait 60 seconds in the visible window. | App opens at **25:00** and remains usable; record any visible failure or fatal crash. |
| Mark and pause | Start a session. Enter `p. 12, line 3` and activate **Mark & pause**. Note the displayed time. | The saved cue is visible and the timer stays at the noted time. |
| Return and resume | Switch away and return. Then test closing and reopening separately; record which action actually recreates the window. | The same paused time and cue return if the host restores state. One **Resume** starts the same session. If reopening starts fresh, record that outcome rather than passing it as a restore. |
| Clear saved cue | Enter a new draft without saving it, then activate **Clear saved mark**. | Only the saved cue disappears; the draft remains and the timer does not reset. |
| Expired draft | Save one cue; leave a different draft in the editor until expiry. Select **Discard draft**. | Only the unsaved draft disappears. The saved cue stays visible, and the timer remains at **00:00**. |
| Compressed timer controls | Resize until only one action fits per line. Repeat after time runs out. | The timer action and **Reset** wrap instead of competing for one row; both are reachable by scrolling. |
| Two windows | Place the Focus Room window beside a document that displays the marked line. Switch attention between both. | Record whether both can stay visible and usable without moving the document. If not supported or not run, mark this explicitly; Focus Room does not control the other app. |

Record each check as **PASS**, **FAIL**, or **NOT RUN**, with an observation and timestamp. Retain the raw screen capture and relevant crash log alongside the recorded SHA; capture only a test document. For the demo, show the saved cue, the paused time after returning, and the one-action resume in one take. If two-window placement isn't verified, show only the one-window behavior and label it accordingly.

## Compare reading-resume workflows

Use the [moderator kit](return-rail-study-fixture.md) to reproduce the first paired study.

Compare Return Rail with a plain text marker containing the same page/line cue.
Keep the starting page, viewport, target line, and interruption duration matched.
Alternate which workflow runs first; use equivalent text so the second run
does not merely recall the line from the first. Count navigation or selection
actions until the participant selects a line, or the attempt times out. Write an
empty selected cue on a timeout and include that row in the results.

Record one CSV row per workflow with columns
`pair,method,expected_cue,selected_cue,attempts`.
Use anonymous pair IDs and methods `manual` and `rail`, and record device/host,
source SHA, test text version and run order separately. Run
`python3 scripts/resume_comparison.py observations.csv`. Report correctness
over all pairs and the median actions saved only among pairs where both
workflows were correct. The analyzer validates the pair structure; it cannot
verify device, pairing conditions, or authenticity of the inputs. Synthetic
tests validate the analyzer, not product usability.
