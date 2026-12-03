# Higher-contrast painted finish v3

Color and offline review-lighting iteration on the unchanged v2 model.
`preview.html` compares the turntable with the painted reference, with reverse
light and unlit-albedo controls. `comparison.png` shows v2, v3 and the reference.

Changes:
- Hull brown-gray #6c5c50 → charcoal #494039.
- Coaming brown #a46643 → rusty orange #b44e28.
- Trim ochre #dca130 → brighter gold #f3b52b.
- Darker rubber and inner sidewalls; stronger local paint variation.
- Lower ambient fill (.24→.18 for steel, .38→.31 for rubber) and stronger
  directional diffuse (.74→.88). Lighting remains linear RGB with a warm key
  and cool fill, separate from albedo. No new image generation.

Uses the existing imagegen steel swatch and prompt in the v1 study. Geometry,
anchors, format, source model, shadow transforms and integration limits remain
as documented in `../barge-model-v2/README.md`. Floor3.965/rim14.3 remain a study
variation requiring cargo registration before production migration.

Validated all 64 poses for distinct content, equal map coverage and transparent
borders. Normal-height, roughness/emission, shadow and anchor exports match v2
byte-for-byte. These changes add no runtime textures, shaders or drawing work;
production art is unchanged. Native material appearance/performance remains
unvalidated. Exporter now defaults to this directory; use commit405f3779 to
reproduce v2. Compile through `tools/materials/check.sh`, then run
`com.bargeboss.game.BargeModelStudy` using `build/materials:build/check`.
