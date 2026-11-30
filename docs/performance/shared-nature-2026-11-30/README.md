# Shared natural materials and Montrose woodland

2026-11-30. Baseline: `df945ebc`; candidate: shared grass/foliage/stone
materials, retained mixed Montrose trees and eight stronger interior rises.

## Method

Release, Metal, iPhone 17 Pro / iOS 26.5 simulator on Apple M5, Xcode 26.6.
Matched frozen fixtures, 120 warmup draws and 360 measured frames. Baseline app
was saved before editing. No concurrent builds during timing. These are simulator
measurements, not Android or physical-iPhone thermal/touch validation.

## Implementation and checks

Material modulation uses stable UV coordinates in the existing shared shader.
No texture atlases or cache-budget increases. Reference painters use bounded,
clipped deterministic grain; they approximate rather than duplicate GPU noise.
Tree topology/BSPs are retained; far crowns omit texture work. Ground relief is
cached in existing terrain layers. Height and shore/path constraints, local-light
receivers, material encoding and deterministic reference rendering pass checks.
Full Android build/check passed, including all-heading shoreline pixel probes.
Android APK installed and launch requested; display timeout restored to 300000 ms.
Native Android pixels and performance were not captured in this round.

The first Metal pipeline failed inside MTLCompilerService (LLVM DominatorTree,
EXC_ARM_MTE_TAGCHECK_FAIL). Routing old/new material modes through one
surfaceShade call site avoids the failure; the same scene then launches and
captures successfully. Preserve the original color-pipeline error separately
from mask-pipeline creation so future failures report the actual compiler error.

Actual shared previews and native pavilion/cottage captures were reviewed.
Subdued grain preserves the dusk palette and the lighting of modeled surfaces.

## Warm static results

Order: candidate, baseline, candidate repeat. `fixed-pavilion` is the first candidate pavilion capture.

| Capture | FPS | Interval p95 ms | CPU draw median / p95 ms |
| --- | ---: | ---: | ---: |
| after-islands-channel-study-v2 | 60.00 | 18.02 | 4.83 / 5.54 |
| after-islands-cottage-study-v2 | 60.00 | 16.76 | 4.30 / 6.03 |
| after-montrose-overview-v2 | 20.00 | 50.03 | 39.33 / 40.63 |
| before-islands-channel-study-v2 | 60.00 | 16.72 | 4.84 / 5.48 |
| before-islands-cottage-study-v2 | 60.00 | 18.20 | 3.97 / 5.07 |
| before-montrose-overview-v2 | 20.00 | 50.07 | 46.53 / 47.69 |
| before-montrose-pavilion-study-v2 | 59.99 | 18.25 | 4.11 / 4.68 |
| fixed-pavilion | 60.00 | 16.78 | 4.15 / 5.47 |
| repeat-islands-channel-study | 60.00 | 16.72 | 4.89 / 5.31 |
| repeat-islands-cottage-study | 60.00 | 16.78 | 4.45 / 6.24 |
| repeat-montrose-overview | 20.00 | 50.04 | 39.17 / 40.27 |
| repeat-montrose-pavilion-study | 60.00 | 16.77 | 4.23 / 4.74 |

No frame-rate regression in these fixtures. Montrose overview retains its existing
20 FPS bottleneck, with CPU draw median reduced from 46.53 ms to 39.17–39.33 ms.
The closer views remain 60 FPS; cottage CPU draw increases about 0.3–0.5 ms,
with p95 increasing about 1 ms, within this scene’s remaining budget.

Texture storage remains bounded at 160 MiB. Island captures retain 163,179,392
bytes with zero evictions. Montrose overview retains about 167.65 MB versus
167.71 MB before; cumulative evictions 1017 versus 1018. Pavilion totals are
unchanged (167,756,520 bytes; 1246 cumulative evictions). These are cache counters,
not total process/GPU memory or proof of thermal performance. Resident-layer
fallbacks are zero at capture end. No budgets were increased.

## Cold moving captures

360 frames, zero warmup, replay enabled. These include startup and camera changes.

| Capture | FPS | Interval p95 ms | Maximum interval ms |
| --- | ---: | ---: | ---: |
| before-replay-islands-channel-study | 59.25 | 16.72 | 93.37 |
| before-replay-montrose-pavilion-study | 58.13 | 16.77 | 184.24 |
| replay-islands-channel-study | 59.27 | 16.72 | 90.90 |
| replay-montrose-pavilion-study | 57.98 | 16.74 | 210.41 |

Montrose cold throughput is 58.13→57.98 FPS; Islands 59.25→59.27 FPS.
Both versions have startup stalls. Montrose candidate worst interval increases
184→210 ms and worst draw 47.56→62.86 ms; this can include the richer initial
ground preparation, but the capture does not isolate a cause. This is an
unresolved cold-start cost, not evidence of stall-free 60 FPS. Warm gameplay
remains within the measured baseline frame-rate envelope. Further physical-device
profiling is needed before making a broad performance guarantee.

JVM/J2ObjC gameplay and drawing parity passed: `state=e7575caf:2:1350 draw=43e79a7f`.
