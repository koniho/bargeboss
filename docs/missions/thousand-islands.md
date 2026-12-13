# Thousand Islands event series

Choosing Thousand Islands now opens [Barge Brawl](../gameplay/barge-brawl.md) (saved ID 27), the
first mode of the arcade pivot. The eight events below remain in the catalog and in the developer
job list; the location no longer starts the race series.

The existing island area hosts eight sequential events. Geographic bounds,
accepted vessel artwork, shared input, fixed steps and native Painter transport
remain common to all hosts. The three island footbridges have been removed from
both the rendering and collision geometry. Tag Circuit has been removed from playable locations. Its two historical reward
slots remain readable so existing saves retain earned progress; a saved Tag
Circuit selection now opens Thousand Islands. The loop geometry, tag/corral rules,
bridge and gate rendering, greeting and dedicated canal ambience are deleted.
The retained island runtime is `IslandArena` / `IslandArenaView`.

| Saved ID | Event | Objective |
| --- | --- | --- |
| 19 | Island Grand Prix | Two laps of the 20-gate island weave, riding boost arrows, ahead of three rivals. |
| 20 | Sore Losers | Bump and lasso each actual race opponent, then hold it steady at its island mooring for two seconds. Three distinct rival impacts snap the towline. |
| 21 | Buoy Blitz | Sixteen gates round a figure-eight, an east hairpin and the bottom-row gaps. Fifteen seconds to start; each gate adds four seconds and a boost; gates within five seconds build a scoring streak. |
| 22 | Special Delivery | Slow to collect three parcels and run each to its destination. Rival impacts drop a recoverable parcel. |
| 23 | King of the Cove | Bank ten uncontested seconds in each of three coves. Bump or tow rivals out. |
| 24 | Last Call Rescue | Tow three disabled boats to island moorings. Each safe tie adds thirty seconds. |
| 25 | Wrong Way Rematch | The island weave reversed (arrows flip) against faster rivals that cut across to bump the player. |
| 26 | Flotsam Sweep | Tow the recovery boom through thirty pieces of debris and bank at least twenty. |

Nell owns one authored radio acknowledgement per event. The field and event
clock wait for that prompt's own result, followed by a three-second countdown.
The race-to-showdown transition preserves opponent identities and locations.
Later events prepare a fresh field. Each win records its career slot; retries
restart the current event. Selecting the location starts the series from the race.
Existing IDs are preserved and six new slots are appended to BB1 saves.

## Island routes and boost arrows

Route events no longer share the eight event points. `IslandMissions.RACE_X/Y` is a
20-gate weave: it threads every middle-row gap, alternately south of island 6, north
of 7 and south of 8, swings past the east corner, then threads the bottom-row gaps
back west (south of 13, north of 12, south of 11, north of 10) and up the west channel.
`BLITZ_X/Y` is a figure-eight round the two largest islands, a hairpin round the east
island and a snake back through the bottom-row gaps. Courier, cove, rescue and sweep
keep the shared points. Every leg keeps full hull clearance; the tightest legs hug rims
at hairpins by design.

Race gates are directed crossings between two buoys. Each buoy sits up to 130 units
either side of the gate point, clipped to open water at setup, and the crossing test
uses the same span, so the drawn buoys are the gate. The start/finish stripe spans gate 0.
The grid lines up behind the start along its approach leg, which also gives the
reverse rematch its own grid.

`IslandBoosts` lays one-way arrows on every route leg, about one per 230 units
(46 per race lap pair). The tug or a rival crossing an arrow within 55 degrees of
its direction at 20+ units/s gets an 80-tick burst (x1.4). Arrows within the
200-tick combo window chain up to x4 (x1.7), scoring 25 per combo step for the tug.
Each boat's arrow rearms after 240 ticks. Buoy Blitz gates also grant a burst.
`IslandBoostView` draws three open cyan chevrons with a forward chase under the
island ground, a white-to-cyan forward surge when taken, and a dim rest while the
tug's pickup rearms. The nitro orbs, spawn timer and NITRO HUD are removed.

Rivals take the arrows too, rubber-band (x0.9 two gates ahead, x1.06/x1.14 one/two
behind) and swerve into a level tug for brief windows. Ramming stuns rivals; during
route events they take no hull damage. In any island event a sunk rival never fails
the mission: the wreck resurfaces dizzy at the nearest clear route point away from
the tug. Island rim impacts are divided by the tug's boost factor, so a boosted
crash costs no more hull than one at normal top speed.

With the tug idle off the route, integrated rivals finish both race laps in about
85 seconds, take 25-30 of 46 arrows and never stall more than 9 seconds between
gates. A plain full-throttle bot aimed past each gate wins the Grand Prix, wins the
rematch by a gate, and clears the Blitz in about 20 seconds.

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
