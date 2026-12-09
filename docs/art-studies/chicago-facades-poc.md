# Chicago facades and Marina City POC

Branch `codex/chicago-facades-poc`, based on `ccca18bc`. This is a material and
geometry study; the concurrent lighting redesign is deliberately independent.

## Material contract

`FacadePreset` is a shared immutable bay/floor layout. ChicagoCity explicitly
assigns examples: glass to 333 Wacker and Trump, stone to Merchandise Mart and
Tribune, brick to the Navy Pier Family Pavilion and Grand Ballroom. Names are
exact matches; other surveyed buildings retain their existing treatment.

Materials 12–14 occupy surface shader kinds 50–52. Existing `Painter.surfacePolygon`
transports them on Metal, Vulkan and Android Canvas. Unlike ordinary materials,
facade UVs count bays/floors and the final float is shared distance detail [0,1].
This exception is documented at the Painter boundary and in FacadePreset. No new
native primitive, texture, per-window geometry, or raster cache is introduced.

`surface.inc` modulates supplied RGB only. It does not implement lighting, fake
reflections, light sources, animated occupancy or emissive windows. Existing
LightingProfile/SceneryLighting and sparse window-light strokes remain in charge.
A stable whole-bay offset seeds each building. Window/mortar detail fades based on
the narrower projected bay/floor dimension. Translucent building fades preserve
the material. Software reference painters partition a face without accumulating
alpha; work is bounded to 256 bays (nine clipped regions each), falling back to
its mean material color for larger faces. This is a reference approximation,
not a claim of pixel equality with the GPU's smooth edges and fine mortar.

## Marina City

Two instances of one shared fixed model replace the surveyed 45-metre fallback
extrusions. The study uses 179-metre height, an approximately 39-metre diameter,
18 scalloped bays, 60 principal deck levels (19 parking levels), recessed glazing,
slim structural ribs and a roof core. These are authored POC proportions, not an
architectural reconstruction. Floor thickness, crown, garage detailing and the
surrounding podium remain candidates for visual refinement.

The [Chicago Architecture Center reference](https://www.architecture.org/online-resources/buildings-of-chicago/marina-city)
documents the radial bays, cantilevered petal balconies/garage decks and 19-floor
parking garage. [SAH Archipedia](https://sah-archipedia.org/buildings/IL-01-031-0056)
is a second architectural reference. Navy Pier context is available from
[its history](https://navypier.org/support-the-pier/mission-and-values/our-history/)
and [the ULI case study](https://casestudies.uli.org/wp-content/uploads/2015/12/C028005.pdf).

Floor parts are ordered by their exact nonoverlapping Z intervals through the
existing ArticulatedModel machinery. Topology and both world placements are
prepared at level entry; draw reuses fixed poses. Source model: 10,818 faces,
plus one small distant variant grouping three decks per band below 2.2 logical
pixels per deck. Both variants and their two placements are prepared once;
no unbounded cache or zoom-time construction. The POC uses a discrete detail
transition, which needs a moving-camera review before broader adoption. Thin ribs use
single outward faces instead of six-sided boxes. Conservative round footprints
and corrected height feed culling, depth keys and existing vessel-occlusion fades.
Generated survey data and water/shore collision geometry are untouched.

## Review

Shared review: compile `tools/ChicagoFacadeReview.java` with core, desktop,
developer/shared and `tests/com/bargeboss/game/ReplayInput.java`, then run
`com.bargeboss.game.ChicagoFacadeReview`. Images go under ignored `out/facades/`.

Native fixtures: `chicago-glass-study`, `chicago-stone-study`,
`chicago-brick-study`, `chicago-marina-study`, `chicago-marina-overview`,
`chicago-overview`. Use explicit dusk `--lighting=2`. The review camera includes
the actual building height. These are real renderer scenes, not composited art.

The initial Marina design hid most glazing behind overly deep balconies. The
second pass shortened the balcony depth and removed unnecessary rib side faces.
A further inspection caught redundant per-frame translation; both poses now stay
prepared. The first long profile attempt was interrupted by another task
installing a different app on the same simulator and is rejected as evidence.
Final captures use a separate BargeBoss Chicago Facades simulator.

## Validation

- FacadeTest checks determinism, both windings, exact single-coverage area at
  partial alpha, finite clipped geometry, huge-face work bounds, distant detail,
  twin-tower height and upper-storey fade coverage.
- Vulkan encoding checks include all 15 surface materials with all four lighting
  profiles, retaining supplied prelit color, alpha and the scalar parameter.
- Full shared checks, Android shader/build/transport checks and Release iOS build
  run for this round. Final native timing evidence is recorded below when complete.
- Physical phones are excluded by the user's instruction. Android runtime pixels,
  real-device timing, moving-camera aliasing and a complete lighting integration
  remain unvalidated. POC buildings retain generic surveyed roofs; this work does
  not reconstruct Navy Pier's headhouse or ballroom silhouettes.

## Final simulator evidence

iPhone 17 Pro / iOS 26.5, Release Metal, 2622×1206, explicit dusk and refined
water, 120 warmup / 360 frozen samples per view. Own builds/tests had stopped;
another task's simulator still existed on the same host. These are candidate-only
frame-start throughput samples, not a baseline A/B or physical-display guarantee.

| View | FPS | Draw median / p95 ms | Interval p95 ms |
| --- | ---: | ---: | ---: |
| Marina City | 60.00 | 7.370 / 7.765 | 17.238 |
| Chicago overview | 60.00 | 12.482 / 12.955 | 17.276 |
| Glass — 333 Wacker | 60.00 | 4.273 / 5.306 | 16.758 |
| Stone — Merchandise Mart | 60.00 | 3.761 / 4.734 | 16.886 |
| Brick — Navy Pier | 60.00 | 4.421 / 5.009 | 16.693 |

Raw frame CSVs and native metadata: `docs/performance/chicago-facades-2026-12-09/`.
No texture eviction occurred in these captures. The final near/overview retained
vertex capacities were 16/32 MiB respectively; no new facade textures were added.
Full checks passed before the isolated final distant-mesh change. Its expanded
40-case coverage/alpha/bounds/work-budget regression passed afterward, and both
platform builds plus Android native/transport checks were repeated.

Review PNGs are disposable and live in `out/chicago-facades-poc/` in the main
checkout. They are also retained alongside each local simulator capture.

All-heading Montrose shoreline check: 6,167,130 production hull/cargo pixel
assertions passed, plus 42,460 cached wall pixels.


## Main integration and approach fading

Chicago building fade probes now extend twice the original hull-relative distance
in both screen axes, retaining the original inner probes, foreground-depth gate,
minimum opacity and timing. `chicago-fade-approach` puts the player at a navigable
Marina City approach outside the old window and settles the fade for review.
Shore remains solid.

The subsequent main merge includes the separate optional time-of-day LUT work.
Its transport kind was moved to `60` to avoid the facade kinds `50`–`52` on both
native renderers. `chicago-lut-fade-approach` and `chicago-lut-glass-study` explicitly
enable the LUT; ordinary Chicago fixtures retain the default grading setting.
The 360-frame timing table above predates this integration. Later 30-frame visual
smoke captures run alongside shared tests and are not replacement benchmarks.

Integrated validation passed: full shared checks, Vulkan shader/transport checks,
signed Android APK and Release iOS build. Native Marina fade and glass facade
frames were reviewed with LUT both off and on. No physical device was used.
