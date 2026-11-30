# Montrose lawn and elevation validation

Release Metal on iPhone 17 Pro / iOS 26.5 Simulator, Apple M5 Mac. Before is
`d1b5a921`. Frozen scenes, same fixture dimensions, 120 warmup draws and 360
measured intervals. The current work adds cached grass variation and five
retained interior rises, then matches the solid base color to remove distant
tile seams. No builds ran during the retained simulator captures.

| Fixture | Before FPS | Final FPS | Before draw median/p95 | Final draw median/p95 |
| --- | ---: | ---: | ---: | ---: |
| montrose-overview | 19.96 | 20.00 | 46.45 / 47.56 ms | 46.36 / 47.76 ms |
| montrose-pavilion-study | 60.00 | 60.00 | 4.50 / 6.16 ms | 4.59 / 6.58 ms |

No material frame-rate regression in these samples. The full overview is already
CPU-heavy and misses the 60 FPS target; this scenery round does not resolve it.
Pavilion p95 drawing rose 0.42 ms in the final sample; repeated pre-color-fix runs
were 6.25–6.35 ms. These short runs do not establish a precise speedup or slowdown.
GPU counters are asynchronous and must not be added to draw cost.

Retained order: after, before, after-repeat (each overview then pavilion), followed
by complete captures after the final flat base-color correction. The `after`
versions contain the final geometry/detail but precede that raster-only fix.
The initial exploratory baseline is excluded; a desktop preview compilation
occurred around its pavilion warmup. Phone installation overlapped startup of
the final overview capture, so those numbers are corroborated by the preceding
uninterrupted reverse-order comparison, not treated as isolated microbenchmarks.

Native final overview screenshot was inspected: the dark cache grid is absent,
land remains subdued, and the beach, docks, water and localized lights remain
readable. Native images remain under `out/ios-profile/<name>/native.png`.
Shared close previews are `out/montrose-park-relief.png` and
`out/montrose-park-east.png` (tools/MontroseParkReview.java).

Full shared checks and Android build passed. MontroseParkTest adds 23,433 dry-land,
height, continuity, trail and shoreline probes. Final APK installed successfully;
MainActivity launch requested and display timeout restored to 300000 ms.

Limits: warm stationary cameras only, simulator host CPU/GPU, no device thermal
or touch validation, no cold-cache timing attribution or long-duration memory
study. Existing terrain cache dimensions/budgets are unchanged; no new raster
asset family. Native timing does not prove Android performance. Current simulator
build restored after comparison. Raw intervals and native diagnostics are retained
alongside this document.
