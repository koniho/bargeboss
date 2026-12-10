# Optimization learnings

Durable performance and rendering learnings for Barge Boss, by topic. Add only what
the next person needs to avoid a mistake or repeat a win: the finding, the evidence
in one line, and the decision. Put raw captures under ignored `out/`, durable reports
in `docs/performance/`, and per-change validation in commit messages. Edit or remove
entries that stop being true.

The full chronological log (2026-11-15 to 2026-12-09, 292 entries) is preserved in
git: `git show 0b063835:optimization.md`.

## Measuring

- Compare like with like: same replay, ticks, camera and viewport; 120 warmup and
  360 measured draws (frozen fixtures: 60 + 300). Alternate A/B/B/A. The comparison
  guard rejects runs whose viewport changed; do not pool them.
- Captures are invalid when the screen locked, the notification shade or another
  app's overlay was showing, the app was not foreground, or another build or test was
  running on the machine.
- CPU, GPU, queue and presentation stages overlap. Never add their times, and never
  sum inclusive profiler percentages.
- Traced runs (atrace, ART sampling, simpleperf) choose what to look at; untraced
  A/B decides. Wait for the new PID's SAMPLING marker plus 4 s before tracing, or
  you capture startup.
- Developer replay redraws every callback; production `FrameGate` skips unchanged
  frames. Frozen fixtures do not prove moving-scene performance.
- Android: profile with `BARGEBOSS_PROFILE=1`, never a `debuggable` build. The
  debuggable flag alone cost half the frame rate (31 -> 58 FPS, draw 24 -> 10 ms).
- Use incremental installs with care: one falsely reported success; streamed
  installs are reliable. Simulator timings are not physical-device evidence.
- Check cache counters first (fallbacks, async misses, background builds,
  evictions). Several regressions were cache churn, not drawing cost.
- Fewer polygons, clips or draw calls is not the same as faster frames. Many
  submission reductions cut Java draw time with no change in frame tails.

## Open problems

- Montrose full overview: about 20 FPS (iOS simulator) and about 32 FPS (Pixel 11 Pro),
  CPU draw about 30 ms, with thousands of direct-layer fallbacks and cache pressure.
- Android wide scenes are render-thread or submission bound: Perfetto showed 18 ms
  RenderThread CPU, 14 ms of it flushing commands (Skia Vulkan, pre-native-Vulkan
  painter). Texture bytes and retained commands were ruled out (see Rejected).
- Frame-interval tails (p95 above 30 ms) persist on Android even when medians reach
  60 FPS. Cold-entry decode and preparation spikes remain.
- The world-grade LUT on all of Montrose has been measured on frozen fixtures only
  (Vulkan draw p95 6.47 ms, Metal 6.25 ms), not on a moving device scene.

## Shared renderer

- Shared Java owns geometry, timing, clipping and order; hosts execute primitives.
- Every wrapper painter (RiverPainter, OpacityPainter, WaterBatchPainter,
  WaterEffectsPainter, ViewportPainter, SceneryOcclusion, ScreenView, StaticTerrain,
  TitleWaterView) must forward a new primitive. If one doesn't, the call silently
  falls back to the CPU path: the first shader A/B measured only the fallback.
  Renderer-root tests and native counters prove routing.
- Clips: reject empty geometry before pushing a mask (one shore mask push was 28%
  of CPU while drawing nothing). Use one shared shore mask per foam pass.
- Shore masks: prepare camera-facing edge geometry once. Keep an exact per-thread
  mask cache keyed by camera, region and depth (32 entries, 256 KiB). Where the
  painter supports nonzero winding, use overlapping triangles as union clips; that
  took Android Montrose from 43 to 51 FPS. Core Graphics and Metal need disjoint
  pieces: even-odd clipping reopens overlaps that union clipping hides.
- Polygon signed area: accumulate in doubles relative to an origin. Float shoelace
  flips thin fragments.
- Static layers: pass the actual display scale to `prepareLayer`, because hosts
  quantize it themselves. Double quantization caused the Montrose regression (wrong-
  density jobs and endless fallbacks). Tight per-tile content bounds and skipping
  empty tiles cut the inlet working set from 47 to 9 MiB and draw from 20 to 11 ms.
- Detail LOD by screen size uses continuous weights (no threshold chatter) and is
  applied before mask preparation.
- Fixed rigs (bridges, cranes, lifts): prepare topology and BSP once, and reject
  whole-pose empty bounds before submitting faces. No caches that grow per phase.
- Bump a cache key whenever the meaning of cached art changes.
- Fixed-size pools for everything transient (foam 160/192, puffs 384, splashes
  24 x 6, fireworks 320 particles, 16 burst lights).

## Water and watercraft

- One system on every stage (see AGENTS.md and `WaterUnificationTest`, which now
  allows zero gates). Stages pass data only through `SeaWaves` and `StageWater`.
  Stage gates had caused Islands foam to sit flat under swell, arena rivals to lay
  no wakes, two heave models, and wave push and wave/wake mixing only in Montrose.
- Ambient crests: 3 segments per crest and a 55% stable cell hash, independent of
  time so nothing pops. Polygons -32%, Java draw -12 to 15%.
- Wake sampling: reject packets by conservative crest bounds before evaluating
  distance (exact result). Do full wake sampling only near active craft; distant
  moored boats use ambient forcing or hold their pose.
- Shared `water-foam.inc` kernel for Metal and AGSL; Android sends shader uniforms
  through JNI only when they change (draw -14%).
- Crest foam is 16 separate patches per wake arc, and each patch's edge term fades
  to zero at both ends. Crests therefore read as radial combing with notches about
  every 11 world units (Java port of the shader, out/wake-closeup/). The proposed
  fix is one continuous ribbon primitive.
- User water style: irregular cellular water with soft, incomplete highlights.
  Hair-like marks and regular directional rows were rejected.
- 273 moored NPC boats: offscreen blend groups per boat dropped to 23.6 FPS, so
  they use ordinary sprites with an opaque-overlap heading dissolve.

## Lighting and grading

- Grade only at terminal material painters; coordinate wrappers pass raw colors,
  otherwise colors are graded twice.
- Lighting presets are immutable snapshots, and changing one retires caches (the
  visible hitch). Never interpolate presets per frame. Time of day moves through the
  world LUT over the neutral baseline instead (Montrose eases over 15 s).
- CPU LUT grading ran at about 10 FPS (Core Graphics, 84 ms draw). Stages grade
  continuously only on hosts where `Painter.fastWorldGrade()` is true (Vulkan,
  Metal, desktop review); the others keep presets.

## Android

- Native Vulkan painter with automatic Canvas fallback. Recent Vulkan frozen fixtures
  hold 16.7 ms median intervals; moving wide scenes do not (see Open problems).
- Rotation frames: shared `LevelAssets.Plan` per upcoming level prepares every
  heading of the craft involved (tutorial 704 frames, 53 MiB). This removed heading-
  time crops (201 -> 6) and evictions, but did not improve pacing. Full-catalog
  prefetch added 125 MiB PSS, so it stays scoped. A generation counter stops stale
  plans from publishing. CPU prefetch does not control GPU upload.
- Never block frames on asset readiness. A frame-clock reset on readiness froze
  Montrose startup; fall back to demand loading.

## iOS

- Metal is production; Core Graphics is the reference path (10-20 FPS).
- The Metal working set was about 105 MiB per frame, so an 80 MiB LRU thrashed
  (8.8 FPS). Current budgets: 160 MiB GPU texture LRU, 32 MiB decoded frames per
  painter, 64 MiB shared source sheets, 48 MiB static raster per painter. Decode
  outside locks and publish immutable textures on the main thread. Process memory
  is far above the GPU budget (about 290 MiB footprint, 370 MiB peak).
- Texture-hit recency used an NSMutableArray with linear scans. Switching to
  NSMutableOrderedSet took a wide-Montrose replay from 40.7 to 52-56 FPS with
  identical pixels.
- J2ObjC: Java interface default methods do not implement Objective-C protocol
  methods. Every new `Painter` method needs explicit implementations in
  `BBMetalPainter.m` and `BBPainter.m` (`BBNativePainter`); `-Werror=protocol`
  turns an omission into a build failure.

## Rejected (do not retry without new evidence)

- Android shader local-matrix retention, tried twice: no repeatable win.
- Shared-slip building-group cache: worse draw times.
- Half-resolution factory textures (162 -> 94 MiB) and removing factory commands:
  no interval gain.
- Retaining static shore material commands: -13 ms draw CPU but no FPS gain. It was
  kept because it is cheap (0.45 MiB).
- Spatial-bin water clip index: scanned fewer candidates but ran slower (18.8 vs
  27.8 ms). Merging dock quads before the union changed pixels.
- Rope-occlusion snapshot: no gain.
- Annular figure-eight ring geometry: no gain.
- Live 3-D close-view marina boats (draw 23.6 ms, and the user rejected the look),
  model-rendered hull and cargo art, and generated 64-heading painted sheets (angle
  fidelity). Runtime stays on sprites with 32 or discrete 64 poses.
