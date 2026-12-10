# Shoreline-focused water refinement

Continuation of the first displaced-water (UV displacement) prototype from
`codex/water-caustics-poc`, based on commit 9cc74dcd.

The [tutorial](https://hackernoon.com/the-four-elements-and-their-graphic-effects-exploring-shaders-in-a-2d-game)
uses artist-authored shoreline tiles separately from its displaced water texture.
This iteration adapts that visual separation to Barge Boss's actual coast and
dock geometry. It remains an analytic shader approximation; it does not claim to
implement the article's two sampled textures.

## Appearance

- Sparse, smaller glints replace the first prototype's prominent closed loops.
  Their maximum patch opacity drops from 7.5% to 3.2%, with additional coverage
  reduction in the shader. The existing broad water patches, wakes and lamps stay.
- Shore bands follow world-space coast/dock normals, with stable alongshore UVs.
  Widths are 9 units at floating docks, 22 at walls and 42 at the sandy beach.
- A cool, softly fading wash meets a dark contact edge and two broken pale crests.
  Beach contact is gentler and broader than hard shoreline contact.
- Ordinary connected corners share prepared miter vertices. Acute/short dock
  corners retain bounded strips rather than allowing crossed quads. Ground and
  walls cover landward overlap; these effects draw before vessels and UI.
- Beach strips are prepared at reset. Each segment adds three eight-float arrays
  (96 bytes of float payload plus array/object overhead); no texture or growing
  runtime cache is introduced. Existing level segment budgets remain in force.
- Software reference uses bounded gradient meshes and short ripple strokes,
  replacing the previous open-water square cells. Native antialiasing still differs.

Both treatments remain opt-in. `--water-caustics` selects this refinement;
adding `--water-caustics-legacy` selects the first POC in the same APK. Developer
intent equivalents are `bb_water_caustics` and `bb_water_caustics_legacy`.

## Validation

Full shared/asset/Android checks and Vulkan encoding checks passed. Additional
shoreline coverage tests verify disabled/legacy switches, deterministic drawing,
waterward geometry, full outer fade, and a right-angle joined corner. The existing
all-heading hull/cargo/equipment shoreline pixel test passed 3,941,610 assertions.
Production-off replay signatures remain unchanged.

Actual shared-renderer reference captures cover canal, harbor, close concrete
shore and beach. Native Vulkan beach and dusk-harbor screenshots were inspected.
Original capture files remain under ignored `out/`; tutorial imagery is local
reference only and is not redistributed in Git.

The first visual-review APK was followed by a preparation-only correction moving
beach strip initialization into reset. Timed comparisons use the final APK.
Physical iOS rendering/performance and Metal compilation remain unvalidated in
this environment; the missing Metal toolchain reported in the first round remains.

## Device comparison

One complete matched pair on Pixel 11 Pro / Android 17, Vulkan 2238×1080,
240 warmup draws + 600 sample draws, normal moving-camera canal replay:

| Version | Mean GPU ms | Median Java draw ms | Mean presented interval ms | Presented p95 ms |
| --- | ---: | ---: | ---: | ---: |
| Original POC | 5.619 | 5.876 | 16.738 | 25.001 |
| Shoreline refinement | 5.680 | 5.919 | 16.738 | 24.993 |

This pair shows approximately +0.06 ms GPU cost and essentially unchanged mean
presentation (~59.75 FPS). It is preliminary evidence, not a repeatability or
locked-60 claim. All 840 replay rows match exactly in tick, lesson, camera zoom,
vessel heading/speed, tow state and tug position. Both runs retained 68.76 MiB
of frame bitmaps, built two frames, and had zero frame evictions/layer fallbacks.
GPU means average the five native 120-frame blocks after the two warmup blocks.

Another development session installed/launched a different APK during the second
refined run. That incomplete capture is discarded; reverse-order repetition and
the planned dock-heavy comparison are not available. The host capture script
now rejects process replacement immediately, preventing mixed-build evidence.
The final shoreline APK was installed and launched successfully before the
interruption; the phone subsequently held the other session's build.

Raw gzipped CSVs, native logs, compositor timestamps, memory snapshots and
[summary JSON](water-shore-2026-12-08/summary.json) are retained in
[water-shore-2026-12-08](water-shore-2026-12-08/). New hardware Canvas kernels
have not been visually revalidated in this round.

Reproduce the primary comparison with the profiling APK installed:

```
python3 tools/profile-gpu-host.py shore-legacy-a --scene canal-middle --mode replay --zoom 0 --water-caustics --water-caustics-legacy
python3 tools/profile-gpu-host.py shore-refined-a --scene canal-middle --mode replay --zoom 0 --water-caustics
python3 tools/profile-gpu-host.py shore-refined-b --scene canal-middle --mode replay --zoom 0 --water-caustics
python3 tools/profile-gpu-host.py shore-legacy-b --scene canal-middle --mode replay --zoom 0 --water-caustics --water-caustics-legacy
```

Reference previews after `./check.sh`:

```
javac --release 8 -cp build/check -d build/check developer/shared/com/bargeboss/game/ProfileScenario.java tools/WaterCausticsPreview.java
java -Djava.awt.headless=true -cp build/check com.bargeboss.game.WaterCausticsPreview
```

## iOS simulator follow-up — 2026-12-08

The user requested simulator testing in place of further phone use. Built the
actual Release profiling app with J2ObjC 3.1 and Xcode's Metal Toolchain 27B47.
Added `--water-caustics` and `--water-caustics-legacy` to the iOS profiling
launcher and recorded both effective settings in native capture metadata.
These select the shared Java implementation; no second water implementation
was added. Default production settings remain unchanged.

Used a dedicated **BargeBoss Water POC** iPhone 17 Pro simulator, iOS 26.5,
2622×1206 screenshots. The first existing-simulator captures were excluded:
an Apple Account alert covered the app and parity compilation overlapped them.
The dedicated simulator's initial beach capture had a transient system banner;
a subsequent capture was used for visual review.

Release compilation, Python syntax validation and the JVM/J2ObjC default replay
parity check passed (`state=3830751e:2:1350 draw=fd7b0ae9`). This parity check
covers default behavior, not an enabled-water pixel comparison.

Measurements below are host-backed simulator diagnostics, not physical iPhone
GPU timings or compositor presentation measurements. `interval_ms` records
completed draw callback intervals. Each canal replay has 240 warmup draws and
600 samples, in legacy/refined/refined/legacy order.

| Mode/run | Mean interval ms | p95 interval ms | Median draw ms | Median simulator GPU ms |
|---|---:|---:|---:|---:|
| legacy-a | 16.668 | 17.096 | 5.093 | 0.116 |
| refined-a | 16.667 | 16.764 | 4.738 | 0.107 |
| refined-b | 16.667 | 17.062 | 5.201 | 0.144 |
| legacy-b | 16.667 | 17.223 | 4.941 | 0.133 |

All four runs held approximately 60 FPS. Draw/GPU differences changed direction
between repeats; no consistent regression is demonstrated. Both modes reported
identical texture counters: 167,770,848 resident bytes, 3,363 uploads and 2,770
evictions accumulated over the session. This existing cache churn remains an
unresolved renderer concern; these counters do not isolate active-draw uploads.
Raw timings and metadata are in `water-shore-ios-2026-12-08/`.

Reviewed unobstructed Metal screenshots for the curved beach, canal replay and
`montrose-dock-i`: shoreline bands follow the water-facing boundary, the beach
transition is wider than the dock transition, and the sampled frames show no
obvious land overdraw. Screenshots remain in ignored
`out/ios-profile/shore-clean-{beach-review,dock-review,refined-a}/native.png`.
The dedicated simulator is left running the refined dock scene via
`--ios-live-scene=montrose-dock-i --ios-water-caustics --ios-metal`.
Physical iOS performance, Core Graphics refinement pixels and touch/lifecycle
behavior remain unvalidated in this follow-up. No phone installation was made.

Reproduce after a Release build with `BARGEBOSS_IOS_PROFILE=1`:

```sh
SIMULATOR_ID=<device-uuid> python3 ios/scripts/profile.py <unique-name> \
  --metal --replay --scene=canal-middle --warmup=240 --frames=600 --water-caustics
# Add --water-caustics-legacy for the original POC.
```

## Soft directional ripples — 2026-12-08

User review found the fine glints hair-like and requested subtle ripples closer
in character to the article. Replaced kind11's high-frequency thin ridges with
broad curved crests, soft shoulders and irregular gaps. The primary pattern
advects in world +X at 8 world units/second (192-unit tile /24-second cycle),
with a weaker crossing ripple moving at a different speed. Integer spatial and
time frequencies preserve tile/clock continuity. This is an analytic stylization,
not the tutorial's sampled texture pair or a fluid simulation. Direction is
currently fixed; it does not drive gameplay currents or boat movement.

Raised the restrained overlay alpha from .032 to .055 to retain readable broad
crests. Reduced the older ambient line highlights to 18% in calm POC water;
rough-weather contribution returns gradually to full intensity. Legacy mode and
production default-off behavior remain unchanged. Software fallback uses bounded
curved strokes drifting in the same direction, not pixel-identical shader output.
No new textures, render passes or caches were introduced.

Validation: Release Metal simulator build, full check.sh and a CoreTest rerun
with the final WaveView change passed. Default replay signature remains
state=3830751e:2:1350 draw=fd7b0ae9. Reviewed close dock screenshot and frames
from a 12-second live simulator recording. Local review artifacts:
`out/ios-profile/ripples-dock/native.png` and `motion.mp4`.

One matched before/after canal simulator pair (240 warmup +600 frames): mean
interval16.666/16.667ms, p95 interval16.707/17.128ms, median draw5.144/4.295ms,
median simulator GPU0.133/0.125ms. Both averaged60 FPS. Single pair only, no
reverse-order repeat; not physical iOS/Android performance evidence. Timings and
metadata retained in `water-ripples-ios-2026-12-08/`.

## Cellular surface restored — 2026-12-08

User review preferred the initial cellular ripples and rejected the regular
rows in the directional crest version. Refined kind11 now uses the original
three-wave contour field, distorted over a 768-unit repeat area instead of192.
Low-frequency two-channel displacement changes cell shape across the larger
area. It drifts in world +X at the same8 units/second, with a96-second seamless
cycle and slight internal evolution. Overlay alpha is .045 (original POC .075).
Shoreline transitions and the subdued calm-water hair-like strokes are retained.

The Java reference follows the same field using a bounded48×48 contour grid;
it is visibly more angular than the native shader, especially close up. It uses
two49-value scanline buffers per visible tile, no image cache or texture builds.
The native shader continues using the existing affine water primitive and adds
no textures. Tile candidate cap remains256, with far-overview scale coarsening.

Release Metal build passed. Full check.sh passed for the enlarged-domain change;
after the final cellular shader/reference change, focused water/shore tests and
new spatial seam/long-cycle/drift-speed assertions passed, and actual Java2D
previews were exported and inspected. Reviewed native wide harbor at zoom.65.
Physical Android/iOS and Core Graphics pixels/performance remain unvalidated.

Canal replay simulator smoke profile (240warmup/600samples): mean16.666ms,
p95 interval17.096ms, median draw5.001ms, simulator GPU median0.155ms.
Wide harbor stationary120-frame sample also averaged60 FPS. No fresh paired
baseline or reverse-order comparison; these are simulator observations only.
Evidence: `water-cells-ios-2026-12-08/`; review screenshots/video remain under
ignored `out/ios-profile/cells-wide/`.

## Soft incomplete highlights — 2026-12-08

User remained unsure about outlined cells and authorized a softer trial. The
cell field remains, but its contour now has a wider smooth falloff (0.. .85),
with no flat bright center. An independently evolving visibility field fades
most of each contour away instead of guaranteeing visibility everywhere.
Broad modulation and alpha .04 keep the patches quiet. Java reference contours
use the same visibility field and wider, dimmer strokes; they remain coarser
than Metal. No new primitive, texture or render pass.

Release Metal build and focused water/shore tests passed, including bounded
visibility, spatial seam, cycle, drift, projection and render-purity assertions.
Java2D preview inspected. The complete suite was not repeated for this local
shader/fallback appearance adjustment. This remains an opt-in visual experiment.

Wave/wind integration is not included in this trial. Existing SeaWaves supplies
swell direction, displacement and exposure; StageWeather supplies wave strength,
windAngle and gust. A future integration should advect and distort surface
highlights from that shared state, distinguish fine wind chop from longer swell,
and attenuate exposed-water response inside sheltered harbor areas. Keep phase
continuous as wind changes; do not multiply elapsed time by changing wind speed
or rotate each tile independently. Those shortcuts would cause jumps and seams.

Native Metal wide-harbor image reviewed: disconnected soft cell fragments with
quiet gaps. Stationary120-sample simulator smoke capture (120warmup) averaged
16.666ms /60 FPS, p95 interval17.224ms, median draw4.712ms. No paired regression
claim or physical-device validation. Raw data: `water-soft-ios-2026-12-08/`.
Review video: `out/ios-profile/soft-cells-wide/motion.mp4`.

## Shared wave and wind response

The subsequent [weather-response pass](water-weather-response.md) connects the
soft highlights to shared swell displacement, wind gusts and harbor exposure.
It includes a same-build uncoupled comparison switch and native simulator evidence.
