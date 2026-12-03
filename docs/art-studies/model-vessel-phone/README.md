# Model vessel phone trial

Originally reviewed on `codex/model-vessel-phone`; approved by the user and
merged into `main` on 2026-12-03. The modeled tug and standard barge are now
the selected runtime artwork. The remaining painted fleet is unchanged.

- Tug: v7, 64 headings, subtle perspective, glazed wheelhouse/interior, tapered
  roof, fitted two-tier rails and wider stepped stack.
- Barge: v6, shared subtle perspective,64 headings, rounded worn hull and smooth fenders.
- Shared atlas selection uses 192-square color, 128-square shadow/glow and
  96-square lighting PNGs.
  Runtime uses shaded sprite renders, not live mesh geometry or a new PBR shader.
  Directional masks use actual model normals; existing native lighting remains.
- Smoke, mast and two bow work lights use the model's projected registration.
  All source fixtures remain in study CSVs. The three enabled fixtures use64-heading camera-ray visibility against opaque
  model geometry, with hull-matched transition fades. Other model fixtures remain
  outside the existing three-light effect budget.
- Gameplay dimensions and physics are unchanged. Existing painted cargo remains
  at32 authored views; cargo/coaming placement is checked, but a64-view cargo
  migration and full perspective-aware rope attachment migration remain future
  work. This is not the complete fleet/material-contract acceptance build.

Recreate assets after compiling shared Java:

```
javac --release 8 -cp build/check -d build/check tools/InstallModelVessels.java tools/GenerateOcclusionMasks.java
java -Djava.awt.headless=true -cp build/check com.bargeboss.game.InstallModelVessels
java -Djava.awt.headless=true -cp build/check com.bargeboss.game.GenerateOcclusionMasks core/com/bargeboss/game/OcclusionMasks.java
BARGEBOSS_PROFILE=1 ./build-android.sh
```

The normal Android signing key must be reused for installation over existing
player progress. Review outputs go to untracked `out/model-*.png`.

Validation: full shared checks, mixed-heading rotation/attachment/cargo checks,
64-heading shoreline pixel probes, derivative freshness and Android native
encoding checks pass. Reviewed title convoy and shared scene render. Installed
the APK using the existing signing key. Initial native profiling did not run
because the development phone was asleep and locked; timing validation pending.

Bow-light correction: removed always-visible trial lamps. Offline rays use the
600-unit perspective camera and ignore only the lamp housing radius and
translucent glazing. Each bow lamp is occluded in15 of64 views; both are hidden
in the stern-on view. The mast remains visible. All64 runtime heading reviews,
visibility/blend/purity regressions, metadata freshness and Android build pass.

Decoded RGBA memory for all 64 poses: color 9 MiB, shadows 8 MiB,
four directional lighting masks 9 MiB, and each glow variant 4 MiB.
Total: tug 30 MiB; barge 34 MiB (two glow variants). These are complete
asset inventories, not measured resident peaks; GPU copies and cache overhead
are additional. Runtime loads individual frame textures through bounded caches.
