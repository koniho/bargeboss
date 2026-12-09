# Displaced water surface POC

This records the first prototype. See [shoreline refinement](water-shore-refinement.md)
for the current opt-in appearance and comparison against this version.

Opt-in experiment based on the UV-displacement technique described in
[Roman Erfilov's water article](https://hackernoon.com/the-four-elements-and-their-graphic-effects-exploring-shaders-in-a-2d-game).
The article samples caustic and scrolling displacement textures. This prototype
uses periodic analytic functions in their place. It tests that visual direction
and the cost of this implementation, not the cost of the article's exact shader.

`GameSettings.waterCaustics` defaults to false. A developer APK accepts
`--ez bb_water_caustics true` with a profiling scene. Existing detail-off settings
also disable the experiment. No saved settings or gameplay rules change.

`WaterTexture` adds the effect before its existing broad patches. Wakes,
reflections, opaque terrain and vessels retain their later drawing order.
`WaterCaustics` supplies a 24-second phase, world-anchored 192-unit affine tiles,
7.5% maximum opacity and conservative view culling. Extremely wide views double
the tile size to keep at most 256 candidates; this is a POC limitation, and its
scale transition would need refinement before adoption.

Mode 10 of the existing `Painter.waterFoam` transport runs the same kernel on
Vulkan, Metal and hardware Canvas. No new offscreen target, scene sampling,
texture cache, uploads or native clock. The software reference samples 8x8 cells
per tile; it is deliberately coarser than the native effect and is not a visual
parity claim. Its cost must not be mistaken for the GPU path.

Build with the existing signing key and `BARGEBOSS_PROFILE=1`. Compare:

```
python3 tools/profile-gpu-host.py water-off-a --scene canal-middle --mode replay --zoom 0
python3 tools/profile-gpu-host.py water-on-a --scene canal-middle --mode replay --zoom 0 --water-caustics
python3 tools/profile-gpu-host.py water-on-b --scene canal-middle --mode replay --zoom 0 --water-caustics
python3 tools/profile-gpu-host.py water-off-b --scene canal-middle --mode replay --zoom 0
```

The capture retains UI timings, SurfaceFlinger presentation timestamps, native
Vulkan timing logs, memory, device details and an after-measurement screenshot.
UI draw intervals alone do not measure asynchronous Vulkan presentation.

## Device results — 2026-12-08

Pixel 11 Pro, Android 17, Vulkan, 2238×1080 render surface. Each Vulkan run:
240 warmup draws + 600 sample draws. Canal replay uses its normal moving camera;
overview holds zoom at 0.35. Canal order was off/on/on/off. All four complete
840-row canal state/camera sequences match exactly (tick, lesson, zoom, tug/barge
heading and speed, tow count/tension and tug position).

| Run | Mean GPU ms | Median Java draw ms | Mean presented interval ms | Presented p95 ms |
| --- | ---: | ---: | ---: | ---: |
| Canal off A | 4.515 | 6.001 | 16.835 | 25.000 |
| Canal on A | 5.618 | 6.098 | 16.749 | 24.991 |
| Canal on B | 5.606 | 5.930 | 16.737 | 25.000 |
| Canal off B | 4.537 | 5.925 | 16.750 | 24.986 |
| Overview off | 2.354 | 7.516 | 16.681 | 24.998 |
| Overview on | 3.792 | 7.707 | 16.654 | 25.005 |

Canal GPU overhead is **1.09 ms / 24%** averaged across the repeated pair.
Overview adds **1.44 ms / 61%** in this single pair. Mean presented throughput
remains approximately 59.4–60.1 FPS, with similar 25 ms p95 intervals. This is
useful headroom evidence on this phone, not proof of locked 60 FPS or a speedup.
The analytic field shades the base-water viewport before later opaque ground;
a water mask or sampled textures could change this cost and needs its own test.

GPU numbers average the five native 120-frame blocks after the first two warmup
blocks. They are GPU means, not GPU p95. Native logs report zero replaced packets.
Compositor histories contain 595–599 in-window intervals per capture; they are
not a one-to-one submission counter. Cold-start texture preparation is outside
these warm measurements. One initial post-install activity restart interrupted
capture before collection; it was discarded and the complete off-A run repeated.

Frame bitmap storage was unchanged within each pair: 68.76 MiB canal and
137.80 MiB overview. All runs had zero frame evictions and zero layer fallbacks.
Canal had two frame builds during each measured replay; overview had none.
Those counters are CPU bitmap storage, not measured GPU residency. Raw memory
snapshots are retained without claiming they isolate the effect's allocation cost.

## Appearance and validation

Native screenshots reviewed in canal and overview: continuous contour-like
ripples, no visible tile-edge gaps, terrain/walls and vessel silhouettes remain
in front. The pattern's repetition and large closed loops still need art tuning.
The existing overview fixture uses its authored brighter palette; the separate
phone video uses `montrose-moorings-dusk`. No lighting defaults changed.

Full `build-android.sh` checks passed, including new periodicity/clock, bounded
views, disabled-default and render-purity tests, existing assets and Vulkan
encoding checks. The additional all-heading shoreline regression passed
3,941,610 assertions. Java2D reference previews were generated through the actual
shared renderer; the coarse cell fallback is not production-quality water art.

Hardware Canvas also compiled/displayed the effect on the phone in a separate
300-frame compatibility capture. It is not paired performance evidence. Metal
source compilation was attempted but the Metal toolchain is unavailable here;
iOS device rendering/performance and JVM/J2ObjC parity remain unvalidated.

Keep the effect **opt-in**. This POC supports trying an authored texture-based
version, with less regular patterns, antialiasing at overview scale and a better
software fallback before considering a production default.

Raw gzipped frame CSVs, native logs, compositor timestamps, device information,
launch parameters, memory snapshots and [summary JSON](water-caustics-2026-12-08/summary.json)
are retained in [water-caustics-2026-12-08](water-caustics-2026-12-08/).
Screenshots, reference renders and the video are disposable files in
`out/profiles/` and `out/water-caustics/`.
