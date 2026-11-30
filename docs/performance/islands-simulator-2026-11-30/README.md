# Thousand Islands simulator comparison — 2026-11-30

No meaningful steady-state regression appeared in these three fixtures. Both
versions averaged approximately 60 FPS in all twelve captures. This is a simulator
comparison, not a real-phone performance guarantee.

## Setup

- iPhone 17 Pro simulator, iOS 26.5; Apple M5 MacBook Pro, 32 GB RAM.
- Release arm64, native Metal, profiling hooks enabled; Xcode 26.6.0.
- Painted baseline `12209379`; geometric models `746e1d5a`.
- Same 2622×1206 landscape framebuffer, zoom 0.9, dusk, replay mode.
- Each capture: 120 warmup draws then 360 measured intervals (six seconds).
- Order: geometry A (all scenes), painted A, painted B, geometry B.
- Baseline built from an isolated git archive, with identical source assets.
  No builds or sampling profilers ran during the timed captures.

## Drawing cost

Ranges below span the two separate runs; milliseconds. Native draw cost includes
simulation replay, shared rendering, Metal encoding/presentation submission and
any drawable wait. GPU timing is asynchronous and must not be added to it.

| Scene | Painted median | Painted p95 | Geometry median | Geometry p95 |
| --- | ---: | ---: | ---: | ---: |
| channel | 5.29–5.34 | 5.97–6.01 | 5.23–5.29 | 5.94–5.98 |
| cottage | 4.17–4.22 | 4.74–5.09 | 4.05–4.17 | 4.67–4.75 |
| lift | 5.12–5.14 | 5.65–5.70 | 4.97–5.11 | 5.68–5.77 |

Geometric frame-interval p95 was 16.69–17.26 ms, with no interval over 17.36 ms.
Painted p95 was 16.69–17.27 ms, with one maximum of 22.26 ms. Small differences
within these short runs do not establish a speedup. The new models retain ample
CPU headroom on this Mac at the tested zoom.

## Memory and pixels

Metal texture counters fell by 2.62–3.00 MiB, with no evictions in the geometric
runs. Painted channel/lift runs recorded two evictions each. These counters are
retained texture allocation estimates, not process RSS or physical GPU residency.
The cottage vertex buffer increased from 4 to 8 MiB; other scenes stayed at
8 MiB. Thus reduced textures do not establish an overall memory reduction.
All captures ended with zero pending preparations.

Native channel screenshots were inspected for both builds: the baseline shows
painted woodland and ground; the current build shows faceted trees/terrain, with
boats, water, UI and bridge geometry present. Screenshots remain untracked under
`out/ios-profile/<run>/native.png`; raw frame CSVs and diagnostics are retained here.

## Reproduction and limits

Build with `CONFIGURATION=Release BARGEBOSS_IOS_PROFILE=1`, install the app on the
selected simulator, then run:

```sh
SIMULATOR_ID=<device> python3 ios/scripts/profile.py <unique-name> \
  --metal --replay --scene=islands-channel-study \
  --warmup=120 --frames=360 --zoom=0.9
```

Repeat for `islands-cottage-study` and `islands-lift-study`, and reverse version
order. `summary.json` preserves arguments, simulator ID, timing and native counters.
The current geometric build was restored after baseline testing.

This measures warm, fixed-camera replay at zoom 0.9 only. It does not validate
cold-start latency, all zoom levels, prolonged memory growth, camera travel,
Core Graphics, Android, real-device thermals or actual on-glass presentation.
The fixture deterministically advances once per draw; the existing iOS CSV does
not export per-frame game-state hashes. Screenshots and identical fixture code
support the comparison but are not a full replay-state parity test.
