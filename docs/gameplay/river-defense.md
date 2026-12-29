# Calumet River Defense

Choose **River Defense** on the title screen. You pilot a powered fire
barge in a winding industrial river. Loaded freighters enter on the right.
Keep five waves from breaking through. The fifth escape across the dashed
red line ends the blockade.

**Switch** changes between Mill Bend and Foundry Cut before the first
placement. These are compact, fictionalized Calumet reaches. Each has its
own shoreline, navigation lanes, crane positions and industrial sites.
Restart keeps the current reach. The towing career, captain, training and
saved tug choice are separate from this one-session game.

## Try the first convoy

1. Tap the pulsing blue **+** and spend 4 of your 8 steel on a **Jet Barge**.
   Tap the suggested hard hat and **Assign Crew**. The first crew is free.
2. Start the wave. Your own barge has a cyan chevron above the deck. Drag
   **HELM** to steer or tap open water. Hold **JET** to fire at nearby
   targets. Aim with a drag while still steering with the other thumb.
3. Watch for a gold check on a freighter. Stop it now and a crew can lift
   its cargo. Outside crane coverage, or while the crew is busy, it sinks.
4. Tap a gold hook to sail to the wreck and winch its load onto a tray.
   Pull the tray into a staffed crane's smaller gold ring. **Tow In** steers
   toward a nearby crew. Tap a working crew post to choose its crane.
   Taking the helm overrides automatic steering. You can fire while towing.
5. Use the white pads to build factories, refit a gun barge, or hire another
   crew. A red sight on shore and an exclamation point on a freighter warn
   of a raid. Stop that ship before it fires to protect the structure.

## Competing for a wreck

A wreck stays where the ship went down, including between waves. There is
no expiry timer. Neither side earns the load by touching its marker.
**Cast Off** drops it wherever the tray is. A snapped or obstructed line
does the same. It remains available to both sides.

A rival tug follows the channel to an unclaimed load. A dashed red line
shows what it wants. A red ring fills while its crew hooks the wreck.
You can winch it first, or sink the tug on the return trip. A tug towing
cargo must reach the opposite half of the river and take the load past
the marked gate. Sink it and the hook reappears at the tray's position.
Each enemy delivery buys a heavy shell that can destroy a factory in one hit.

A rival can return as long as wrecks remain, including during planning.
**Pause** and **Guide** freeze the action. After the fifth wave you can
keep working until the last wreck is recovered or tap **Finish** to leave
the remaining loads. An active crane lift or incoming shot resolves first.

## Fire control and positioning

- A moored jet slows one ship. Mortars have longer reach and damage nearby
  freighters. Both normally engage the most advanced freighter in range.
  Tap a ship or rival tug to focus fire, then tap again to release it.
- **Hold Fire** stops new shots from moored barges. Your deck guns stay
  available. A full spray lasts three seconds. Release **JET** to restore
  pressure. If the ring empties, pumping takes 1.5 seconds.
- **Horn** slows both lanes and rival tugs for four seconds. It recharges
  in 20 seconds and resets at the start of a wave.
- A crane handles one load at a time. A stopped freighter blocks its lane
  while the crew unloads. Cargo pays on touchdown, 2.2 seconds into the
  three-second crane cycle. The empty hull continues past the exit safely.
- Move an idle crew to an empty post for free. **Recall** refunds the hull
  and its upgrades between waves. When every gun barge is recalled, the
  yard reserves 4 steel so you can always redeploy one.

## Supplies and construction

You start with 8 steel, 2 parts and no hull scrap. An escape or sinking
alone yields no supplies. A recovered wreck pays the original cargo plus
2 steel, 1 part and 1 hull scrap.

| Load | Direct crane capture | Towed salvage |
| --- | --- | --- |
| Steel coils | 2 steel, 1 part | 4 steel, 2 parts, 1 scrap |
| Parts container | 1 steel, 2 parts | 3 steel, 3 parts, 1 scrap |
| Coal | 1 steel, 1 part | 3 steel, 2 parts, 1 scrap |

| Investment | Steel | Parts | Scrap | Effect |
| --- | ---: | ---: | ---: | --- |
| Jet barge | 4 | 0 | 0 | Rapid single-target hits and a short slowdown |
| Mortar | 6 | 1 | 0 | Longer reach and splash damage |
| Additional crew | 4 | 3 | 0 | One more simultaneous lift |
| Level 2 refit | 5 | 2 | 0 | Higher damage and range |
| Level 3 refit | 8 | 4 | 1 | Maximum damage and range |
| Steel mill | 5 | 2 | 0 | 1 steel per 5.5 seconds |
| Workshop | 5 | 3 | 0 | 1 part per 7 seconds |
| Power plant | 9 | 6 | 2 | About 25% shorter gun reloads and stronger water cannon hits |
| Repair | 2 | 1 | 0 | Restore a damaged crane or factory |
| Rebuild | 4 | 2 | 0 | Put a ruined crane or factory back into service |

Build one of each factory. Production time advances while a convoy has
unresolved freight. A damaged structure still works. The next hit can
destroy it. Tap the factory site or hard hat to repair or rebuild. A crane
finishing a lift and the last staffed working crane are protected.

A capture scores 200, a sinking 40 and a completed salvage 300. Each wave
cleared scores 300 plus 100 per working factory.

## Implementation and review

The same [Java core](../../core/com/bargeboss/game/) runs on every host.
`DefenseBasin` supplies two `SurveyLevel` implementations to `SurveyLevelView`.
Each bank is a continuous chain of surveyed sections. The shore mask, hull
solver, marker projection, touch coordinates, moorings, collision geometry
and lane tangents share those coordinates.

`DefenseYard` places the structures. `DefenseIndustry` builds the 3-D
models, with intact, damaged and collapsed geometry. `DefenseDamage`
owns each run's hits, flying debris and counterfire. Lamps and exhausts
have local XYZ anchors. Crane booms use the registered articulated crane
and follow every tick of the same swing as the cargo. The [original
industrial concept](../reference/industrial-isometric-concept.png) and
`factory-*.png` [paintings](../../assets/sprites/) are visual references
for the steelwork, roof profiles, window colors, pipes and furnace shapes.
The defense asset plan has no scenery atlases. Existing painted hulls,
deck equipment and registered whole cargo loads remain in use.

`DefensePilot` owns independent touch gestures, steering orders, pressure
and aiming. Falling water droplets test hull contact. `DefenseSalvage`
tracks each cargo load through the riverbed, one side's physical tow, a
crane lift and final ownership. A free load never ages out. The two active
trays and the rival use reserved cargo slots so the shared water, rope,
lighting and depth passes see each one. `RiverDefense` runs the convoy,
crews, batteries and ledger. All simulation runs at fixed 60 Hz.

- `./check.sh` runs pointer-driven wins and a loss. `DefenseSalvageTest`
  checks dual input, cancelled gestures, rival deliveries and interceptions,
  long-lived wrecks, handoffs, shot cancellation, ruins and repair costs.
- `./preview.sh --defense` exports both reaches, the build menus, combat,
  wrecks, a real tow, a lift, damage and results under ignored
  `out/river-defense/`. It compares repeated board pixels during a lift.
- `./tools/check-profile.sh calumet-defense calumet-bend-salvage calumet-cut-salvage calumet-basin calumet-offload`
  checks the final convoy, active tows on both reaches and the original
  Calumet fixtures.
- `./tools/profile-android.sh calumet-defense replay` profiles a developed
  terminal 480 ticks into wave five on the installed profile build. Replace
  the scene with either salvage fixture to profile the player under tow.
- On an arm64 Android 11+ phone running Termux, build with
  `BARGEBOSS_PROFILE=1` and run `./tools/review-defense-android.sh pictures`
  with the same `ANDROID_JAR`. This tool verifies the DEX and Vulkan
  libraries against the APK, loads the APK assets and draws through both
  Android painters to `out/river-defense/android/`. The `replay` and
  `replay-1x` options measure 360 Vulkan frames after 120 warmup frames at
  2640×1200 and 1320×600. They include the offscreen queue. They exclude
  foreground touch latency, refresh pacing, audio and the display compositor.

## Earlier straight-channel prototype measurements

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
