# Shoreline-focused water refinement

Continuation of [the displaced-water POC](water-caustics-poc.md) in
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
