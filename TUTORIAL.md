# Tutorial: A testable focus timer and breathing ring in Kotlin

December 16, 2026 — Pico Focus Room, built for the PICO Space Program

This tutorial walks through the two pieces of logic behind Pico Focus Room, my native PICO Spatial SDK app: the 25-minute focus timer and the breathing ring around it. The full code is in app/src/main/java/com/ducvuathuduc/picofocusroom/FocusTimer.kt.

## 1. Keep timer state pure

Instead of putting countdown logic inside the UI, the timer is a small immutable data class:

- FocusTimerState holds totalSeconds (25 * 60 by default), remainingSeconds, and isRunning.
- toggle() returns a copy with isRunning flipped — that is Start and Pause in one function.
- tick() does nothing when paused or already at zero; otherwise it subtracts one second and stops automatically when the countdown reaches zero.
- reset() returns a fresh state with the same total.
- label formats the remaining time as mm:ss, and isFinished is true when the timer reaches zero after starting.

Because every function returns a new state instead of mutating anything, the whole timer can be unit-tested on a desktop JVM: start it, tick it 60 times, and check the label reads 24:00. No headset, emulator, or UI needed to prove the logic is right. The spatial window only has to call tick() once per second and render whatever state comes back.

## 2. Breathe with a sine wave

The ring uses one function, breathingScale(elapsedSeconds). It takes the elapsed time, divides by an 8-second period, and maps a sine wave into a scale between 0.92 and 1.08. Shifting the sine by one means the ring starts at its smallest, grows smoothly for four seconds, then shrinks for four seconds — a slow breath with no sudden direction changes, which matters in a headset where abrupt motion is uncomfortable.

Keeping this as a pure function of time has the same benefit as the timer: I can check the values at 0, 2, 4, and 8 seconds in a test and know the animation is correct before ever putting a headset on.

## 3. Why structure it this way

Spatial UI code is the hardest part to test — it needs the PICO Spatial SDK, an emulator, or hardware. By pushing every decision (when to stop, what to display, how big the ring is) into plain Kotlin functions, the untestable layer shrinks to drawing. If the timer ever misbehaves in-headset, I know the bug is in rendering or in the one-second loop, not in the logic.

Next steps for the app: test on a physical PICO headset, tune the ring brightness, and add a short break timer after each session.

#PICOSpaceProgram #PICO #Kotlin #XRDev
