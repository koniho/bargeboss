# Calumet River Defense

Choose **River Defense** on the title screen. The tug guards the exit at
Turning Basin Five while cargo traffic approaches from the right along two
marked lanes. Stop five waves. A fifth loaded ship past the dashed red line
breaks the blockade, even if the other ships in that wave are already down.

This is a single-session proof of concept. Play immediately with either tug.
**Pause** offers resume, restart and return to title. **Guide** stops the
clock while open. Career stars, harbor selection, training progress and
captain belong to the original voyage. Leaving the blockade ends the run.

## First shipment

1. Start with 8 steel and 2 parts. Tap the flashing blue **+** near the middle
   of the near bank. Deploy a **Jet Barge** for 4 steel.
2. Tap the suggested gold hard hat and **Assign Crew**. The first team is
   free. Check the gold reach ring before placing other teams.
3. Start wave one. Barges fire automatically at the most advanced ship in
   range. Tap a loaded ship to focus fire and see what it carries. Tap again
   to clear the order.
4. Watch for a **gold check** by a ship's armor bar. At that instant an idle
   crew can reach the load. **Hold Fire** lets the convoy move into reach.
   Shots already in flight still land. **Open Fire** resumes shooting.
5. Spend the proceeds at a white factory symbol, add a second crew or refit
   your barge. Nothing produces resources while you plan the next wave.

The **Tug Horn** slows both lanes to 18% speed for four seconds, with a
20-second recharge. The horn resets between waves. It can buy enough time
to finish a lift before stopping another ship.

## Cargo and placement

The six blue berths and three crane stations are fixed positions on the
survey. The angle and speed of each shipment follow its lane. Armor rises
each wave. Coal boats are the fastest and steel loads are the toughest.

| Load captured | Steel | Parts |
| --- | ---: | ---: |
| Steel coils | 4 | 1 |
| Parts container | 1 | 3 |
| Coal | 2 | 2 |

A stopped ship goes to the nearest idle crane in range. The ship blocks
following traffic in that lane until the crew returns the hook. The whole
load moves from the hold onto the quay. Resources become available when it
lands, 2.2 seconds into a three-second cycle. The empty hull then leaves
safely. A ship stopped without a free crane in reach sinks for 1 scrap steel
and no parts. A ship that escapes pays nothing.

| Investment | Steel | Parts | Effect |
| --- | ---: | ---: | --- |
| Jet barge | 4 | 0 | Rapid single-target hits and a short slowdown |
| Mortar | 6 | 1 | Longer reach and splash damage to nearby loads |
| Second or third crew | 4 | 3 | One additional simultaneous lift |
| Level 2 refit | 5 | 2 | More damage and 14 more units of range |
| Level 3 refit | 8 | 4 | Further damage and another 14 units of range |
| Steel mill | 5 | 2 | Produces 1 steel every 5.5 active seconds |
| Workshop | 5 | 3 | Produces 1 part every 7 active seconds |
| Power plant | 9 | 6 | Shortens all barge reload times by about a quarter |

Build up to one of each factory on the three shore pads. Production carries
partial progress between waves. A factory produces only while a convoy is
under way and unresolved freight remains.

Tap an idle crew to **Move Crew** to an empty station for free. Tap a barge
to upgrade it. Between waves **Recall** returns the hull and all upgrade
costs so you can change sites or weapons. If all barges are recalled, the
yard keeps at least 4 steel available for a replacement.

A capture earns 200 points and a sinking earns 40. Each wave cleared earns
300 points plus 100 for each factory standing. An early factory has more
time to earn both resources and points.

## Implementation and review

The shared Java classes in [core](../../core/com/bargeboss/game/) run this
mode on every host. `RiverDefense` owns the economy, waves and attack orders.
`DefenseBasin` binds the two lanes, crew sites, crane pivots and building
lots to the existing Calumet survey. `DefenseYard` supplies the concrete
terminal, registered factory modules and dockhands. The usual hull solver,
water surface, sinking effects, depth passes and cargo-crane animation run
at their normal fixed ticks. The mode reuses the painted hulls, cargo,
equipment and factory art. There are no additional production textures.

- `./check.sh` runs the pointer-driven victory and loss in `RiverDefenseTest`,
  with the first lift, replay, costs, cancellation, pause, resize and save
  isolation checks.
- `./preview.sh --defense` exports the title, build menus, combat, lift and
  results under ignored `out/river-defense/`. It compares repeated board
  pixels during a lift. The HUD is outside the comparison because Java2D
  warms one text layer per frame.
- `./tools/check-profile.sh calumet-defense calumet-basin calumet-offload`
  exercises the new fixture alongside the normal Calumet scenes.
- `./tools/profile-android.sh calumet-defense replay` profiles the busy final
  convoy after installing a build with `BARGEBOSS_PROFILE=1`. The developer
  fixture funds all six berths, three cranes and three factories and starts
  480 ticks into the wave. The normal gameplay review earns its resources
  through the public controls.
- On an arm64 Android 11+ phone with Termux and the profile build above,
  `./tools/review-defense-android.sh pictures` draws the title, initial board,
  first lift and final convoy with both Android painters. Use the same
  `ANDROID_JAR` as the build. The tool verifies the DEX and Vulkan libraries
  against the signed APK, loads its assets, and writes PNGs under
  `out/river-defense/android/`. It does not need a running activity or a save.
  Use `replay` for 2640×1200 or `replay-1x` for 1320×600. Each advances one
  tick per frame and records 360 Vulkan intervals after 120 warmup draws.
  Timed runs release each buffer without copying pixels. These offscreen
  measurements include the image queue and exclude the display compositor,
  real input, audio and refresh pacing.

## Playtest and performance notes

A run using the title and on-screen buttons captured 22 loads, sank 18 and
let none escape. The run paid for all three factories, six barges and three
crews from gameplay. A single unattended starter barge lost in wave three.
All 36 first-wave combinations of barge type, berth and crew station stopped
the first four ships. Only 15 captured cargo. The suggested crew station
gave the most captures for each of the 12 ways to place the first barge.

A sampled Android trace of the final convoy showed repeated shoreline
queries for adjacent wake and waterline samples. Each surveyed harbor now
stores one recent water polygon index and one winding flag per polygon.
Every point still goes through the exact bounds and signed edge tests.
A miss falls back to the original indexed search. The order of queries
can only affect which polygon is tested first.

Two million recorded Calumet queries matched the previous search. On the
development Pixel 11 Pro, two offscreen Vulkan trials drew both versions
of each of 360 convoy frames in alternating order. Reversing which version
went first in the second trial kept the improvement. Mean time per draw and
buffer handoff went from 102.9 to 96.3 ms and from 97.3 to 92.1 ms. Those
comparisons exclude simulation time and include waiting for the offscreen
image queue. The phone's power state was uncontrolled. Live display pacing
against the 16.7 ms goal still requires a foreground profile.

A separate full replay of the signed build, including simulation, measured
a 41.5 ms median and 77.4 ms p95 at 2640×1200. Another run at the same
resolution measured 111.5 ms and 139.0 ms. These runs cannot predict display
FPS. Both recorded 13 layer waits and no cropped-frame evictions. The warm
frame cache stayed at 69.9 MiB. The layer cache peaked at 5.7 MiB. These
numbers exclude source bitmaps and GPU storage. The four warmed scenes
matched the earlier build on each Android renderer across 5,040,000 pixels.
The comparison is between builds within a renderer. The two renderers use
different antialiasing and water effects.

The title and wake crest changes move the reference drawing hash from
`f66e0aa0` to `d761f496`. The career replay stays at `bec08c57:2:1350`.
