# Earth surface POC

This branch adapts the two-scale noise masking technique from the
[Earth section of the Norland shader article](https://hackernoon.com/the-four-elements-and-their-graphic-effects-exploring-shaders-in-a-2d-game).
Two differently scaled and offset coherent fields pass through smooth thresholds,
then blend cool green and muted dry-grass tints over the authored base color.
Fine grass grain remains much quieter than the broad patches. This uses procedural
value noise, not the article's sampled Perlin and grass textures; it adds no assets.

The common GRASS material applies this to Montrose and Thousand Islands. Other
materials retain their existing shading. Survey palettes that currently request
flat polygons (including Calumet's vegetation) are not automatically reclassified.
They can opt into GRASS separately, with their own pixel/performance review.
Sand, concrete, rock geometry and shore boundaries are unchanged.

## Shared and native paths

- `assets/shaders/surface.inc` evaluates the field on Metal, Vulkan and AGSL.
- `EarthSurface` supplies the matching broad color formula to the existing shared
  reference painter. Its clipped mesh has a 32-world-unit starting spacing and
  doubles spacing to cap candidate cells at 256 per face. The reference uses
  interpolated vertex colors; it is an approximation of the per-pixel shader.
- Montrose's existing bounded terrain layers bake the reference shading during
  preparation. No texture cache, raster dimensions or cache budget was added.
- Montrose's repeated lawn slivers and large polygonal blot decals were removed;
  sparse tufts, terrain relief, roads, beach and trees remain. A two-tile outer
  fade joins the finite terrain detail region to distant flat land.
- Rendering reads static world/model UVs, with no simulation mutation, clock or
  random state. Colors retain the existing stage lighting.
- The simulator's explicit `--ios-lighting` override now applies after fixture
  preparation. Previously a fixture could silently replace the requested light.

## Validation

`build-android.sh` passed the full shared checks, Vulkan shader compilation and
native transport checks, producing a signed debug APK using the existing key.
The Release iOS Metal build passed. No phone install was performed: the user
requested simulator testing for this round.

The all-heading Montrose shoreline pixel regression passed 6,167,130 production
hull/cargo assertions. Natural-surface tests cover clipping in both windings,
transparent/distant-face behavior and deterministic bounded draw work. Earth
field tests cover continuity, determinism and restrained color bounds.

Actual shared-renderer captures for Montrose near/wide and Thousand Islands,
in daylight and dusk, can be regenerated with `tools/EarthReview.java` (compile
core, desktop, developer/shared and ReplayInput with it). Disposable exports are
under `out/earth/`. Native screenshots and CSVs are under `out/ios-profile/`.

## Simulator evidence

Device: dedicated iPhone 17 Pro simulator, iOS 26.5, Metal, 2622×1206 screenshot.
Timing is simulator evidence, not a physical-device GPU or Android claim.

The initial near-shore captures use the fixture's DAWN lighting, as verified by
metadata. The historical directory names `earth-before-dusk` and
`earth-after-dusk` predate the override fix and must not be interpreted as dusk.
Final dusk review metadata explicitly reports `industrial-dusk-v1`.

| Fixture / build | Mean interval | p95 interval | Median CPU draw |
| --- | ---: | ---: | ---: |
| Near shore, baseline A | 16.667 ms | 16.722 ms | 3.580 ms |
| Near shore, Earth A | 16.666 ms | 16.740 ms | 3.456 ms |
| Near shore, baseline B | 16.667 ms | 16.758 ms | 4.774 ms |
| Near shore, Earth B | 16.666 ms | 16.848 ms | 4.081 ms |
| Full overview, baseline | 50.000 ms | 50.038 ms | 33.493 ms |
| Full overview, Earth | 50.000 ms | 50.045 ms | 35.216 ms |

Near-shore runs use 180 warmup + 360 samples; overview uses 90 + 120. These are
frozen captures with matching fixture cameras and DAWN lighting, no water POC.
Both near-shore pairs sustain approximately 60 FPS. CPU/GPU sample variation
precludes claiming an optimization; the observed near-shore timing does not
show a frame-rate regression.

The overview is approximately **20 FPS in both builds**; Earth adds 1.72 ms median
CPU draw in this comparison. Existing layer fallback/cache pressure remains
unresolved. Baseline/Earth overview report 3,151/3,154 cumulative direct-layer
fallbacks, identical 89 promoted preparations, 5,655 uploads, 2,073 evictions,
167,599,488 texture bytes and 67,108,864 vertex-capacity bytes. These are retained
storage/cumulative counters, not GPU-residency measurements. The new shader does
not fix the overview bottleneck and is not evidence that all scenes meet 60 FPS.

Near-shore baseline and Earth both report 167,631,140 texture bytes, 12 cumulative
fallbacks and four promoted preparations. Stage preparation timings include asset
loading and are not isolated terrain-cache measurements. Camera travel, cold
terrain entry and physical-device GPU cost remain unmeasured for this POC.

Raw CSVs, metadata and summaries are retained in
[earth-ios-2026-12-08](earth-ios-2026-12-08/). Native visual reviews include dusk
Montrose overview and Thousand Islands. Daylight reference previews expose the
color field more clearly; production lighting defaults were not changed.

Thousand Islands dusk native review (90 warmup + 120 samples) ran at 60.00 FPS,
16.813 ms p95 interval and 4.233 ms median CPU draw. This is a successful second
level smoke test, not an A/B performance comparison.

## Android install and overview check — 2026-12-09

Fetched origin/main; c4158c59 was already an ancestor of the Earth branch, so no
merge commit or source change was needed. Installed the previously checked APK
from 8867a1c8 on the connected Pixel 11 Pro, preserving app data. Inspected the
native overview screenshot, then relaunched normal play and restored the prior
display timeout.

A single Vulkan frozen overview capture (120 warmup + 360 samples) measured
32.44 FPS mean draw-start throughput, 30.117/33.559 ms median/p95 intervals and
28.121/31.220 ms median/p95 drawing. Simulation advancement was 0.001 ms. The
sampled region had no layer builds, fallbacks, evictions or frame builds. Thus
the iOS simulator's observed fallback pressure must not be assigned as the cause
of this Android result. Drawing dominates the recorded frame work, but finer
command-building/native-render profiling is needed to isolate its causes. This
was neither a baseline A/B nor an independent display-presentation measurement.
Raw evidence: [earth-android-2026-12-09](earth-android-2026-12-09/).
