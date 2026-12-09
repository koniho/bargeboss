# Water surface response to swell and wind

The refined water surface deforms from shared wave and weather state.
`WaterRippleMesh` samples the same `SeaWaves` orbital displacement used for hulls,
with a restrained visual multiplier. Gusts add bounded oscillatory chop along
`StageWeather.windAngle`. The existing wind source is currently blizzard weather;
ordinary calm conditions do not invent an independent wind force. Montrose's
exposure map suppresses both responses inside the sheltered marina. Other levels
use their shared wave field and wave zones.

The soft cellular highlights retain their slow underlying drift. This is a
visual coupling to the existing analytic wave model, not a new fluid simulation,
reflection-normal model or boat-force implementation. Wind chop is small-scale
UV deformation, not a separate rendered foam layer. Brightness/density is not
yet driven by wave slope. Abrupt manual changes to wave settings follow the
existing model immediately; evolving gusts remain continuous in the shared tick.

Shared Java supplies fixed world positions and displaced UVs on a 48-unit mesh.
The same world vertex always receives the same UV. Geometry stays fixed, so shore
masks and foreground ordering stay intact. Displacement is smoothly bounded below
16 world units. Candidate count is capped at 1024 by coarsening sample spacing at
wide zoom; this deliberately loses fine deformation in distant views. UV scale
stays fixed when mesh density changes. No per-frame texture preparation or new
cache. Mesh arrays are reused within a draw; the fallback samples 4×4 cells per
patch and is intentionally coarse.

The existing polygon-water transport gains documented mode 5; Metal/Vulkan
interpolate a triangle fan. Canvas now splits this mode into the same two affine
triangles instead of incorrectly mapping a deformed quad as one affine surface.
`--water-uncoupled` on the iOS profiling launcher selects the previous soft-cell
surface in the same executable for comparison. Effective mode is recorded in
capture metadata. As of 2026-12-09, production `waterCaustics` is enabled by
default. Profiling fixtures still require the explicit water-caustics flag for
controlled comparisons. The measurements below predate the default change.

Fixtures: `water-response-calm`, `water-response-swell`, `water-response-wind`.
They use the same beach camera, dusk lighting and respectively zero swell,
2.5× swell, and 2.5× swell with 0.7 blizzard wind. Wind fixture includes normal snow
and whiteout effects; it is not an isolated shader-cost fixture.

Validation includes deterministic seam sampling, swell/wind response, untouched
neighboring UV slots, calm/sheltered suppression, bounded storm displacement,
render purity, candidate limits, and default replay checks. Native simulator
calm/swell/wind screenshots were inspected. Initial visual captures overlapped
build work and are not used as performance evidence. Physical iOS, Android,
Canvas antialiasing and touch/lifecycle behavior remain unvalidated this round.

Release iOS Metal build and the signed Android APK build passed. Android's build
reran the complete check suite, compiled the Vulkan shader, and passed vertex/clip
encoding and developer-hook isolation checks. Default replay remains
`state=3830751e:2:1350 draw=fd7b0ae9`. The APK was built but not installed on the
phone, following the simulator-only instruction.

## Simulator timing comparison

Same Release app, iPhone 17 Pro iOS26.5 simulator,2622×1206. Canal replay:
240 warmup +600 samples per run, uncoupled/coupled/coupled/uncoupled order.
No build or video recording overlapped these four runs.

| Run | Mean interval ms | p95 interval ms | Median draw ms | Simulator GPU median ms |
|---|---:|---:|---:|---:|
| flow-off-a | 16.666 | 16.725 | 4.344 | 0.072 |
| flow-on-a | 16.666 | 16.715 | 4.658 | 0.069 |
| flow-on-b | 16.667 | 16.693 | 4.793 | 0.081 |
| flow-off-b | 16.669 | 17.868 | 4.600 | 0.077 |

All runs averaged approximately60 FPS. Coupled median draw cost increased by
0.314ms in pair A and0.193ms in pair B. GPU timings changed direction across
repeats; they are host-backed simulator diagnostics, not physical GPU evidence.
Coupled B had one29.963ms callback interval despite its60 FPS average; this is
not proof of hitch-free rendering. No cause was established for that outlier.

All runs reported identical167,770,848 texture bytes,3363 uploads and2770
cumulative evictions. The existing cache churn remains unresolved. The final
frame's material patches rose223→394 while foam patches fell702→698, reflecting
the new mesh transport. Raw data: `water-weather-ios-2026-12-08/`.

Final additional600-tick storm continuity assertions passed. Simulator left on
`water-response-swell`. Review recording:
`out/ios-profile/response-swell/motion.mp4`.
