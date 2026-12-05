# Existing barge 64-heading upgrade — intermediate study, rejected for runtime

The user requested64 headings for the existing barge before continuing the
extra-long Calumet industrial delivery. Production still has32 headings.

This experiment preserves the accepted32-heading source and authors the32 missing
half-step views in eight small four-view batches. Each batch uses a deterministic
pose guide and the accepted hull as the material/identity reference. Segment1
received a targeted bow-tire correction. Segment2 received a bow/stern and
transparent-background correction. The selected corrected files retain the v1
study naming; they are NOT accepted runtime sprites.

## Findings

- The small-batch approach produces readable painted materials and recognizable
  angular progression. Segment0 follows the requested broadside-to-quarter views.
- Segment1 initially added round stern tires to the bow. Its correction removes
  those tires, but end-on frames still need exact half-angle verification.
- Segment2 initially substituted a stern tow eye/tires for the bow and introduced
  broad background haze. Correction restores a bow chevron/pads and clears the
  visible backdrop; it does not certify exact yaw, source alpha or registration.
- Segments5,6,7 still place bow chevrons/pads at the near end where their geometry
  guides require the stern tow fitting and two stern tires. This is a physical
  identity failure, not a pivot error. Cleats, tire geometry, floor-panel spacing
  and apparent proportions also change between batches. Do not combine them with
  the accepted frames or hide these discontinuities with interpolation.
- `PackIntermediateStudy` losslessly pads each543x724 source cell to724-square
  (90px left padding), then packs32 cells into an8x4 offline review atlas. Source
  pixels are unchanged; no per-frame scaling/rotation repairs geometry.
- Read-only registration against the intermediate guide estimates a uniform
  scale1.3333, mean silhouette IoU0.895 and minimum0.785. These outline metrics
  do NOT verify hardware identity, exact angles or waterline pivots. Metadata
  remains unverified and must not be exported to runtime.

The 32-pose production hull and cargo remain active. No candidate textures are
packaged. The next art step needs a controlled finished source model/materials
or verified authored corrections, not another whole-sheet angle-table prompt.
Full-turn material maps, verified anchors and shadow/lighting derivatives must
follow accepted geometry. Derivatives of rejected shapes are not an acceptance
substitute. The extra-long barge mission also remains unfinished.

## Reproduce guides and review packing

Compile `tools/BargePoseGuide.java`, `tools/PackIntermediateStudy.java` and
`tools/VesselRegistration.java` with Java17 targeting Java8. Run the guide with
`--segment=0` through`--segment=7`; each exports four half-step headings,28 anchors
per pose, clear gutters and an unobstructed hold. `--intermediate` produces the
full32 missing-heading geometry guide. Then run:

```
PackIntermediateStudy docs/art-studies/barge-intermediate-64 docs/art-studies/barge-intermediate-64/intermediate-32-candidate-v1.png
VesselRegistration docs/art-studies/barge-isometric-v1-intermediate-pose-guide.png docs/art-studies/barge-intermediate-64/intermediate-32-candidate-v1.png docs/art-studies/barge-intermediate-64/registration-v1.csv
```

All class names above belong to`com.bargeboss.game`. This tooling validates
packing/registration estimates, not asset acceptance.
