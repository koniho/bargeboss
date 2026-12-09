# Distant ambient-water detail

Fine ambient crests now fade and thin before wave sampling in `WaveView.surface`.
The old fixed38×30 world grid retained one-quarter of its cells at every zoom;
a wide view could generate tens of thousands of tiny stroke polygons per frame.
Dimming those strokes after wave evaluation did not remove that CPU work.

`SceneDetail.ambientWater` fades the sparse crest tier from camera scale0.35 to1.25.
A stable1/16 world-cell subset survives longest; the remaining cells of the old
1/4 subset fade in from0.65 to1.25. The original denser near-view tier remains.
At1.25 and above, drawing commands are unchanged. These are actual camera scales,
not the relative zoom argument accepted by Layout.focused.

When the maximum ambient weight is below the existing0.025 cell visibility cutoff,
the entire pass returns before wrapper allocation, mask setup, grid traversal or
wave evaluation. Thus a full overview does no fine-crest work. Smaller-scale
changes retain world anchors and fade opacity rather than reshuffling cells.
No new cache, texture, native primitive, per-frame preparation or physics change.

The cellular ripple shader, broad analytic swell, wakes, shoreline foam and searchlight
remain separate. The searchlight pass still runs before the early return. This
implementation simplifies density instead of adding another set of crest shapes,
avoiding shape-transition discontinuities and preserving accepted close rendering.

## Shared and visual checks

- Full `check.sh` and Android shader/transport/developer-isolation build passed.
  Android APK built only; phone testing was explicitly excluded.
- Release iOS Metal candidate built and installed in the dedicated simulator.
- 3,842 fine-crest world-anchor/opacity comparisons pass, including exact pre-change
  close command hashes in calm/storm, repeatability, no gameplay mutation, bounded
  mid-view work, no overview mask setup, and retained ripple/broad-wave submissions.
- Existing broad-crest zoom checks pass14,857 comparisons; batching tests pass129,781
  assertions. All96 whole-scene shoreline-cache checks pass.
- Native close-view game pixels match the baseline. Full screenshot files differ
  only in x41–152,y414–791, outside the game viewport starting at x186. The native
  calm/overview and wide-swell frames were inspected. Shared renderer dusk
  zoom previews are reproducible with `tools/WaterDistanceReview.java`.

A separate960×600 open-water command probe at relative zoom0.12 emitted36,195 calm
or49,786 storm polygons before the change, versus zero after it. At relative zoom0.5,
counts fell2,502→117 calm and3,478→865 storm. These are isolated ambient-pass counts,
not total scene submissions. Baseline/candidate counts are retained with the evidence.

## Simulator comparison

Frozen Montrose overview, iPhone17 Pro / iOS26.5 Metal simulator,2622×1206 pixels.
Current main7eabee57 baseline versus the same build with only ambient-distance
changes. Both use explicit refined water, full water detail and dusk lighting2.
Each timed run has120 warmup and360 samples. Run order is baseline A, candidate A,
candidate B, baseline B; no builds, tests, CPU sampling or video recording overlap
the four timed runs. Close/storm visual captures that overlapped builds are excluded
from performance conclusions. This is host-backed simulator evidence, not physical
iPhone/Android performance or a guarantee for moving gameplay and cold entry.

| Run | Mean FPS | Median draw ms | p95 draw ms | p95 interval ms |
| --- | ---: | ---: | ---: | ---: |
| baseline-a | 35.86 | 21.873 | 22.992 | 38.339 |
| candidate-a | 60.00 | 8.566 | 8.941 | 17.237 |
| candidate-b | 60.00 | 8.498 | 8.969 | 16.733 |
| baseline-b | 35.47 | 21.811 | 22.719 | 38.460 |

Both candidate runs average60FPS, with roughly13ms less CPU drawing per frame.
Reported vertex-buffer capacity falls64→32MiB; retained texture bytes stay
167,599,488 in all four runs.
The reverse baseline restores the slower result. The two candidate interval p95
values are17.237ms and16.733ms; this does not establish hitch-free moving gameplay.
Raw frames, metadata and probe counts are in [water-distance-2026-12-09](water-distance-2026-12-09/).
Full native review PNGs and saved baseline/candidate apps remain under ignored out/.
