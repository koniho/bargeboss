# Thousand Islands event series

The existing island area now hosts eight sequential events. Geographic bounds,
accepted vessel artwork, shared input, fixed steps and native Painter transport
remain common to all hosts. The three island footbridges have been removed from
both the rendering and collision geometry. Tag Circuit has been removed from playable locations. Its two historical reward
slots remain readable so existing saves retain earned progress; a saved Tag
Circuit selection now opens Thousand Islands. The loop geometry, tag/corral rules,
bridge and gate rendering, greeting and dedicated canal ambience are deleted.
The retained island runtime is `IslandArena` / `IslandArenaView`.

| Saved ID | Event | Objective |
| --- | --- | --- |
| 19 | Island Grand Prix | Cross the start stripe and eight ordered gates for two laps, ahead of three rivals. |
| 20 | Sore Losers | Bump and lasso each actual race opponent, then hold it steady at its island mooring for two seconds. Three distinct rival impacts snap the towline. |
| 21 | Buoy Blitz | Chain sixteen gates. Each grants seven seconds and nitro; gates within eight seconds build a scoring streak. |
| 22 | Special Delivery | Slow to collect three parcels and run each to its destination. Rival impacts drop a recoverable parcel. |
| 23 | King of the Cove | Bank ten uncontested seconds in each of three coves. Bump or tow rivals out. |
| 24 | Last Call Rescue | Tow three disabled boats to island moorings. Each safe tie adds thirty seconds. |
| 25 | Wrong Way Rematch | Two reverse laps against faster rivals that cut across to bump the player. |
| 26 | Flotsam Sweep | Tow the recovery boom through thirty pieces of debris and bank at least twenty. |

Nell owns one authored radio acknowledgement per event. The field and event
clock wait for that prompt's own result, followed by a three-second countdown.
The race-to-showdown transition preserves opponent identities and locations.
Later events prepare a fresh field. Each win records its career slot; retries
restart the current event. Selecting the location starts the series from the race.
Existing IDs are preserved and six new slots are appended to BB1 saves.

## Boom roundup

`FlotsamSweep` owns thirty fixed debris slots, an eight-piece pocket and a
catalog-created `SweepBoomVehicleModel`. The boom is a real cargo-slot body
attached through the shared tow graph. Its rigid U-shaped geometry and bridle
rotate continuously; all local footprint vertices participate in shore collision.
A released boom can be lassoed back onto the tug.

Four shared wave-height samples drive continuous boom heave, pitch and roll at
60 Hz. The rigid bridle and rope endpoint use that same transform, including
wave troughs. Free debris samples its own footprint; captured debris inherits
the boom pose. Drawing reads these poses without advancing simulation.

Debris uses three retained rigid meshes: timber, crates and gold barrels. Shared
water flow moves free pieces. An inward crossing through the moving mouth catches
one piece, up to capacity. Collected pieces settle into the trailing pocket. Fast
tight turns and hard rival impacts spill up to two pieces, with a two-second
cooldown. Spilled pieces remain recoverable rather than being deleted.

Hold the boom inside the gold island recovery ring, with both boom and tug below
18 world units per second, for 90 ticks to unload. Each piece can be banked once.
Barrels score 250; other pieces score 100. A batch earns another `25 * count²`,
and every delivery adds twenty seconds. The initial time allowance is five minutes.
World and overview markers show the debris and recovery point. No atlas assets,
native gameplay rules, wall-clock updates or unbounded object queues are added.

## Verification and review

- `IslandMissionsTest`: ordered and reverse gate crossings, race outcome,
  opponent continuity, prompt ownership/countdown, mission progression/retries,
  three-impact line breaks, tie duration, all objective completions and timeouts.
- `FlotsamSweepTest`: mouth bounds, capacity, spill cooldown and recapture,
  banking once, completion, rigid geometry, per-instance state and a real throttle
  sweep filling the pocket through the first patch.
- `VehicleCatalogTest`: stable boom entry and factory boundary.
- `tools/IslandMissionsReview.java`: actual shared-renderer frames under ignored
  `out/island-missions/`. All eight events plus radio and tie-up have `islands-*`
  profiling fixtures.
- iOS `testIslandOrganizerStartsRace`: native acknowledgement, countdown,
  screenshot attachments and edge-swipe pause. Tested on the booted BargeBoss
  Water POC simulator, iOS 26.5.
- iOS `testFlotsamBoomSweepsPatch`: native throttle gesture and pause passed;
  its screenshot confirms a full 8/8 boom pocket. A stale simulator test runner
  initially discovered zero tests; reinstalling it ran the actual test.
- Full `./check.sh` passed, including shoreline pixel and catalog checks.
- `./ios/scripts/parity.sh` passed JVM/J2ObjC state and drawing parity.

The old global preview suite still fails at `canal-milestone`; the original
ProfileScenario source reproduces that failure. Its island fixture checks pass.
The later wave-following update passed full shared checks, focused wave/rope
regressions and the native boom input test (8/8 collected). With the intended
simulator explicitly selected, a 120-frame moving capture completed at 16.67 ms
median / 17.13 ms p95 intervals (Debug build); draw median/p95 4.71/5.75 ms.
Evidence is under ignored `out/ios-profile/boom-waves/`. The earlier failed capture
had used the script default with two simulators booted. Simulator observations
do not establish physical-device frame pacing, haptics,
touch latency, Android pixels or iOS device lifecycle behavior. The user requested
simulator testing for this round.

The replay state baseline changes because serialized careers now contain 27
slots rather than 21. An isolated old-length Career.save override reproduces
`state=44c71046:2:1350`; the current serialization gives
`state=a8849246:2:1350`. Island catalog/menu copy changes the draw hash to
`160ad3fd`. The replay still delivers two loads for 1350 points.
