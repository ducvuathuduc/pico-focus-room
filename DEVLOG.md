# Devlog: Porting Pico Focus Room to the PICO Spatial SDK

December 16, 2026 — PICO Space Program build log

## Why I rebuilt this natively

Pico Focus Room started as a small WebXR prototype. When I checked the PICO Space Program rules, web apps were not an eligible track, so keeping the prototype in the browser would not have counted. Instead of dressing up the old version, I removed the WebXR code and rebuilt the idea as a native spatial window in Kotlin with the PICO Spatial SDK for PICO OS 6. The goal stayed the same: a calm place to start one focused work session without a busy interface competing for attention.

## What the app does today

The window shows a 25-minute focus timer with Start/Pause and Reset controls, plus a session-complete state when the countdown reaches zero. Around the timer is a soft glowing ring that breathes slowly — four seconds in, four seconds out — so the window feels alive even when I am not touching it. I deliberately kept the feature list short. A focus tool that asks me to configure ten things before starting has already failed at its job.

## How it is built

The app is a single-module Android/Kotlin project. SpatialApplication sets up the spatial environment, and MainActivity extends SpatialActivity and hosts the window in a DefaultWindowContainer. The interface is built from PICO Spatial UI components — PicoTheme, Text and Button — rather than a custom 3D scene, which keeps the window consistent with the rest of PICO OS. The timer runs on a simple one-second countdown loop: each tick updates the remaining time, Pause freezes it, Reset returns to 25:00, and reaching zero switches the window to its session-complete message. BreathingRing is a small custom view that animates the ring's scale and opacity on the same four-second rhythm.

## How to run it

Open the project in Android Studio with the PICO Spatial SDK for PICO OS 6 installed, then build and run the app module on a PICO headset or the PICO emulator. The window opens with the timer at 25:00; press Start to begin a session.

## What I learned, and what is next

The biggest lesson so far is that porting is not translating line by line. The WebXR version thought in scenes and meshes; the native version thinks in windows and components, and the design got simpler and calmer because of that. Honest status: the code builds as a native Spatial SDK app, but I have not yet tested this build on a physical PICO headset, so comfort, text size at real distance, and ring brightness in-headset are still open questions. Next I want to run it on hardware, tune the ring so it is present but not distracting, and add a short break timer after each session.

Building for the PICO Space Program. #PICOSpaceProgram #PICO #XRDev
