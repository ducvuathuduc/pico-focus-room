# Return-to-reading comparison: moderator kit

This is a test fixture, not a report. Use the same PICO/device and document
viewer for both conditions. Keep the timer paused at 20:00 at the start of
each measured run. Hide this sheet from the participant.

## Set up the documents

Save each of the code blocks below as its own plain-text document. Use the
same monospace type size and viewport. Open the named text at the top and
check that it can scroll to every numbered line. Do not add highlighting or
bookmarks except those specified by the condition.

**Card A**
```text
01  Milo checks the map by the door.
02  The first trail crosses the lawn.
03  A green sign points at the lake.
04  Small stones line the footpath.
05  Three lamps stand by the bridge.
06  A cedar bench faces the water.
07  The narrow path turns at a fence.
08  A red gate shuts at noon.
09  The route passes under a tree.
10  A wooden post marks the exit.
11  Two birds rest on the railing.
12  The gravel track ends at a road.
```

**Card B**
```text
01  Nora keeps a list by the window.
02  The first shelf holds the boxes.
03  A blue tag points at the trays.
04  White cards line the counter.
05  Three cups stand near the kettle.
06  A metal rack faces the doorway.
07  The narrow aisle turns at a table.
08  A grey grille shuts at dusk.
09  The lane passes under a banner.
10  A glass panel marks the passage.
11  Two clocks hang on the divider.
12  The tiled hall ends at a stair.
```

## Run a pair

1. Select one target line, 03, 06, or 10. Use the **same line number** for
   both cards in the pair. Cycle target lines across pairs.
2. Assign odd-numbered pairs to A/manual then B/rail, even-numbered pairs
   to A/rail then B/manual. Use an unrelated short practice text before
   timing; do not tell participants this run's target will repeat.
3. Give the same cue in both conditions, e.g. `line 06`. Save it in Return
   Rail for the rail condition, or as visible plain text in the control.
   This compares returning with the cue, not entering it.
4. Apply the same 15-second unrelated counting interruption. Restore the
   document to the top and put both hands at rest. Reveal the appropriate
   cue and start the 30-second response window.
5. Record all task-relevant activations (including opening/revealing a cue
   if necessary, scroll gestures and submitting a line). Stop when the
   participant selects a line or at timeout. On timeout leave
   `selected_cue` empty. Use only one submission per run. Record whether the
   timer resumed separately; it is not required for a correct line selection.

Pair identifiers are anonymous. Log device, app SHA, fixture revision, target,
order, and whether the viewer supports a second window outside the CSV.
Do not combine different device types into one aggregate. Repeating a line
can transfer learning even with different text; retain run order and report
this limitation. This is an exploratory comparison, not a population claim.

Start with the header below. Fill it only with observed results.
```csv
pair,method,expected_cue,selected_cue,attempts,run
```

Set `run` to 1 or 2 for the actual order within the pair. The report shows
correctness and the paired action difference separately for manual-first
and rail-first pairs. This can flag order effects; it does not remove them.
The earlier CSV format without `run` remains accepted but reports only totals.

Use `python3 scripts/resume_comparison.py observations.csv` from the repo root.
