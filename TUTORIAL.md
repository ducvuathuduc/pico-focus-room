# Tutorial: A testable focus timer and breathing ring in Kotlin

December 16, 2026 — Pico Focus Room, built for the PICO Space Program

How much time is left if the first screen update arrives 2.4 seconds after Start? In a 25-minute session, the display should already read `24:58`. We can test that without waiting for a real clock.

## 1. Pass time into the timer

[FocusTimer.kt](app/src/main/java/com/ducvuathuduc/picofocusroom/FocusTimer.kt) keeps the session in an immutable `FocusTimerState`. Starting a session records a timestamp. Calling `frameAt(nowMillis)` returns a `FocusTimerFrame` with elapsed time, remaining time and a label that rounds partial seconds up. Pausing saves the exact remaining milliseconds. Calling `reset()` restores the configured duration and leaves the timer paused.

Save this example as `TimerExample.kt` alongside a copy of `FocusTimer.kt`.

```kotlin
package com.ducvuathuduc.picofocusroom

fun main() {
    val timer = FocusTimerState().start(0L)
    check(timer.frameAt(2_400L).label == "24:58")

    val paused = timer.pause(2_400L)
    check(paused.frameAt(7_400L).remainingMillis == 1_497_600L)

    val resumed = paused.start(7_400L)
    check(resumed.frameAt(1_504_999L).label == "00:01")
    check(resumed.frameAt(1_505_000L).isFinished)
}
```

Using Kotlin 2.0.0 and JDK 17, run these commands in that folder. A successful run exits silently.

```sh
kotlinc FocusTimer.kt TimerExample.kt -include-runtime -d timer-example.jar
java -jar timer-example.jar
```

The five-second pause moves the finish from 1,500,000 ms to 1,505,000 ms. The gap before the first update has no effect on the deadline.

## 2. Draw the timer and ring from the same frame

[FocusRoom.kt](app/src/main/java/com/ducvuathuduc/picofocusroom/FocusRoom.kt) samples `SystemClock.elapsedRealtime()` on Start and Pause. While running, it samples the next display frame after a 100 ms delay. A late refresh catches up at the next sample.

The Compose canvas uses `breathingScale` to scale one circle's radius. The triangular wave grows from 0.85 to 1.15 over four active seconds and shrinks back over the next four. Pausing holds the ring at its current phase.

Run `bash scripts/check-focus-timer.sh` from the repository root for more [timer checks](tests/FocusTimerRegression.kt). Use the [emulator checklist](README.md#try-it-on-the-pico-emulator) to check readability and whether the full ring fits when you resize the window.

#PICOSpaceProgram #PICO #Kotlin #XRDev
