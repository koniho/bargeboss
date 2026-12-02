# Zoomed-out Montrose investigation

Latest shared main for the controlled captures: 4a72e383. Scene montrose-docks,
replay, requested zoom .45, 120 warmup / 360 measured frames. The Android camera
reported .542387 scale for its viewport. Native iOS uses its own device viewport.
No CPU sampling ran during timed captures. Simulator and phone are not equivalent
hardware, and their timings cannot establish physical iPhone performance.

## iOS Metal texture recency lookup

A five-second native CPU sample showed repeated NSMutableArray.removeObject:
scans/string comparisons in BBMetalPainter.cached:. Replace the unique-key array
with NSMutableOrderedSet: membership/removal uses its indexed set while insertion
and indexed eviction retain the same least-recently-used order. The 160 MiB budget,
resident exclusions, textures, drawing commands and lighting remain unchanged.

| Run | Mean FPS | Median draw ms | p95 draw ms | p95 frame interval ms |
| --- | ---: | ---: | ---: | ---: |
| Original array | 40.73 | 19.066 | 21.992 | 36.319 |
| Ordered set | 51.88 | 14.545 | 17.023 | 33.331 |
| Ordered set repeat | 55.75 | 13.991 | 16.365 | 20.805 |

Release simulator build passed. Exact native screenshot comparison: zero differing
pixels out of 3,162,132. Both versions performed 4,461 texture uploads and 1,246
evictions and ended at 167,733,716 bytes against the same 167,772,160-byte limit.
This exercises eviction/reload as well as cache hits. Timings still do not meet
60 FPS throughout the wide harbor. This fix is iOS-only, not an Android fix.

## Android investigation and rejected candidate

Initial e4e490ef phone capture: median draw 43.421 ms, mean presentation 56.690 ms
(17.64 FPS). Subsequent latest-main runs were around 30 FPS. An ART method trace
suggested repeated rope visibility calculations, but the first apparent gain was
not reproduced in a same-APK A/B check: scalar reference median draw 24.654 ms /
mean presentation 32.336 ms versus prepared-frame candidate 24.920 / 32.801 ms.
The rope candidate and its diagnostic switch were discarded from source. Do not
attribute the initial cross-install speed difference to that change. ART sampling
can distort intrinsic/inlined methods; its hotspot ranking is only exploratory.
Forcing package speed compilation did not improve the reference: 26.327 ms median
draw / 34.056 ms mean presentation. No graphics were removed or simplified.

The low-overhead phone sample taken while the notification shade was active is
invalid for renderer attribution and is not retained here. Further active-device
CPU investigation is ongoing. Raw captures and screenshots remain in ignored out/.

## Android resolution: separate development tools from debugging

A valid foreground simpleperf run recorded 39,373 samples with no loss. Runtime/
JNI overhead dominated, including basic floating-point math paths. The same-code
non-debuggable experiment reached 59.22 FPS. Merely requesting package speed
compilation in a debuggable build had not fixed it.

`BARGEBOSS_PROFILE=1` now retains the optional scenario adapter, dev panel and FPS
controls but generates `android:debuggable="false"` plus shell profiling support.
Full debugging remains available with `BARGEBOSS_DEBUGGABLE=1`. Normal releases
still omit the adapter and developer tools. The host capability/isolation test
verifies both packaged availability and absent-adapter behavior.

Final controlled pair: same dex, native library, assets and resources; the only
unsigned APK entry that differs is AndroidManifest.xml (debuggable false/true).
Both include the dev panel. All 480 replay rows match on tick, lesson, camera,
tug/barge headings and speeds, position, tow count and tension. Native screenshots
match exactly: 0 differing pixels out of 2,602,800. No scenery/effect reduction.

| Final phone build | Mean presentation FPS | Median draw ms | p95 draw ms | p95 presentation ms |
| --- | ---: | ---: | ---: | ---: |
| Default profiling, debugger off | 57.95 | 10.470 | 13.642 | 25.011 |
| Same code, debugger on (reverse control) | 31.04 | 24.287 | 26.921 | 41.643 |

Full shared checks, Android build and Vulkan transport checks pass. Generated
manifest inspection confirms debugging false and shell profiling true. The dev
panel is visible on the native phone frame. This removes the major reported
slowdown, but frame tails still miss some 60 Hz deadlines; it is not locked 60 FPS.

Restoring the final debugger-off build after the reverse control reproduced
59.38 FPS, 10.466 ms median / 12.014 ms p95 draw, and 24.999 ms p95
presentation. Final build installed and launched normally; original 300000 ms
phone timeout restored. Simulator also returned to normal launch mode.
