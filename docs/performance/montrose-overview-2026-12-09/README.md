# Montrose overview CPU investigation

Release iOS Metal, dedicated iPhone17 Pro simulator (iOS26.5), source3248ad62.
Frozen `montrose-overview`,120 warmup/360 measured frames, full water detail.
These controlled captures use the historical profiling default (`waterCaustics=false`);
they isolate cache capacity and do not measure the subsequently enabled ripple default.
The candidate changes only general shoreline-cache capacity128→256; its canonical
float budget remains1MiB. No parent builds or CPU sampling ran during timed captures.

| Run order | Mean FPS | Median draw ms | p95 interval ms |
| --- | ---: | ---: | ---: |
| Baseline A |20.00|31.747|50.021|
|256 slots A |41.27|21.372|37.585|
|256 slots B |41.68|21.291|37.329|
| Baseline B |20.00|32.983|50.063|

All four native screenshots are byte-identical PNGs. Thus the cache-only candidate
saves roughly10–12ms of CPU draw time without changing pixels. This is still below
60FPS and establishes simulator behavior, not physical iPhone or Android performance.
Raw frame CSVs are retained here as `overview-*-frames.csv.gz`; summaries/metadata
are in `captures.json`. Full screenshots remain in ignored `out/ios-profile/overview-*`.

## Cause and recurring failure mode

A separate10s native stack sample found approximately41% of shared-render samples
in WaveView.surface and33% constructing shoreline masks. Sampling overlapped host
compilation and is hotspot evidence only, not a timing benchmark. GPU median times
in the clean captures were0.29–0.47ms; CPU scene composition is the bottleneck.

Instrumenting the actual shared frozen overview at1333×600 with union clips found
135 distinct mask requests on every warm frame. A128-entry FIFO cannot retain the
cycle:135/135 miss every frame. There were no oversized requests or float-budget
evictions. With256 slots,0/135 miss after warmup. This is separate from the native
texture cache; its thousands of direct-layer fallback counters are cumulative from
launch and must not be treated as per-frame warm-cache misses.

Nov20 fixed the large WaterSurface mask by retaining it separately in WaterClip.
Nov26 made general per-vessel masks camera-independent and raised capacity32→128.
Those improvements remain useful, but the current complete scene exceeds128.
Changing FIFO to LRU alone would not fix a sequential working set larger than capacity.

The new CI guard renders overview, marina, haulout and dawn-traffic fixtures at
960/1333/1920×600 in union/disjoint modes. It checks zero rebuilds after warming,
replay settling, zoom and pan, plus the unchanged canonical-float budget. All96
checks pass. A red control with128 slots fails immediately:960-wide disjoint overview
rebuilds399 masks over three warmed frames. Existing single-mask correctness and
capacity tests did not detect this whole-scene request cycle.

The package-private build counter increments only on cache misses and is observational.
It does not change geometry, simulation, rendering detail or cache admission. Future
scene growth must keep this regression passing; capacity increases remain bounded by
both entry count and bytes. Continuously moving requests legitimately rebuild, so the
regression asserts settling after motion rather than promising zero misses in replay.

## Remaining water cost

With256 slots, an existing diagnostic `--water-detail=0` capture (120 warmup/180
frames) reached60.01FPS with6.489ms median draw, versus21.3ms at default detail.
This toggle affects multiple water passes, so the14.8ms difference is not an exclusive
WaveView timer. Together with sampling it identifies ambient water composition as
the next target. WaveView visits world-space crest cells and repeatedly evaluates
wave height/exposure/trigonometry; overview shows many more cells. The new ripple
setting attenuates old crest alpha after much of that work has already happened.
No water detail reduction is included in this fix.

Next work should measure per-pass counts and timings, then reuse identical wave
inputs and avoid invisible/zero-alpha submissions before changing visual density.
Native texture lookup, live marina boats, and Earth shading were much smaller sampled
buckets than these two causes. Do not attribute the slow overview to Earth alone.

Focused whole-scene guard and existing Montrose geometry/cache tests pass. Release
native candidate build passed. The historical branch's broader ProfileScenarioTest
stops on an unrelated null cargo in ReplayInput.marinaTow; the new guard passes
independently and runs first. Combined current-main checks/builds are owned by the
parent integration. No phone was used for this investigation.

## Integrated terrain and enabled-water validation

At integration source4714e7b7 (with terrain adoption and default-on water), a
separate clean360-frame frozen capture with120 warmup frames, full water detail,
explicit refined ripples and dusk lighting2 measured35.30FPS. Draw median/p95:
21.945/22.911ms; interval median/p95:23.582/38.370ms. This is a single measurement
with different lighting/water settings from the controlled cache-only A/B above,
not a directly comparable second optimization result. It remains below60FPS.
Raw frames and metadata are retained as `integrated-water-on-*`.

The full shared check suite and signed Android build passed; Release iOS Metal
build passed and was installed in the dedicated simulator. Reviewed native sand,
grass and water frames; no phone use after the user's simulator-only direction.
The96 shoreline working-set checks passed on the integrated code. Fixed the
replay helper's null tow-target handling for police/scenery fixtures; the broader
profiling suite now reaches a separate existing `canal-milestone` setup timeout.
The same timeout reproduces using the pre-cache-fix compiled classes. It does not
invalidate the explicit overview captures or the independent shoreline guard.
