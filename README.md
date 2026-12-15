# Pico Focus Room

A minimal WebXR focus timer room for PICO headsets, built with Three.js in a single index.html. Built for the PICO Space Program.

## What it does
- Calm circular room with pillars and a glowing breathing ring.
- 25-minute focus timer with start/pause, driven by the render loop so it stays in sync in-headset and on desktop.
- WebXR entry via Three.js VRButton (PICO Browser).
- Desktop fallback: open index.html in any modern browser.

## Run
Serve the folder over HTTPS (WebXR requires a secure context), then open it in the PICO Browser and tap Enter VR. For desktop testing, any static server works, for example: npx serve .

## Next
- Session presets (5 / 25 / 50 minutes) selectable with the VR trigger.
- Ambient sound toggle.
- Test on a physical PICO headset.
