# Barge proportions and painted finish study v2

Continues v1 using the same controlled model workflow and painted steel swatch.
Open `preview.html` for the turntable beside accepted artwork, including reverse
lighting, unlit albedo and light/dark/water backgrounds. `comparison.png` shows
v1, v2 and the accepted painted reference at a common cell display size.

Changes to the model:
- Vertical dimensions increased 30%; hull footprint remains 77.5 × 35.
- Coaming outer footprint increased from 66 × 28 to 70 × 30, with a tapered
  interior and a narrow yellow cap. End decks are less visually dominant.
- Tires now use 40 × 16 torus faces, outer radius 5.25, tube radius 1.61,
  center height 5.5. The old tires had outer radius 3.3 and tube radius 0.7.
- Corner cleats moved onto the wider rim at local (±33.8, ±12.5, 15.99).
  Stern tow fitting moves to X=-37, Z=9.49. Bow marking moves 1.5 toward +X.
- Deck/well intersection corrected for the tapered interior. Interior stiffeners
  follow that slope. Cargo origin becomes Z=3.965 and rim Z=14.3 in this study.
  These intentionally differ from the legacy cargo contract: a runtime migration
  would need updated cargo placement/coaming masks, not just a hull atlas swap.

Material/lighting experiment:
- Reuses built-in-imagegen `../barge-model-v1/painted-steel.png`; no new image
  generation. The original prompt is `../../art-prompts/barge-model-v1.md`.
- Local-coordinate paint variation, restrained irregular rubbed patches,
  brown-gray steel, fuller gray rubber and muted yellow caps.
- Lighting is evaluated in linear RGB with warm directional light, cool ambient
  fill and restrained roughness-dependent highlights. Hold-wall occlusion is an
  analytic review approximation, not ray-traced self-shadowing. Unlit exported
  albedo has no directional key light or hold shadow baked into it.
- Explicitly offline CPU review shading. This does not introduce a native shader
  or any runtime allocations, textures or rendering cost.

All 64 poses and registered albedo/normal-height/material maps are regenerated
from 7202 rigid faces. Export format, pivot, normal space and shadow transforms
are as described in v1: 256-square color/data cells; pivot (.5,.72); eight columns;
height -8..88; octahedral world normals including +45-degree registration.
Frame packs are generated under `build/materials/barge-model-v2-frames`.
`shadows-64.png` has 128-square cells, contact rows0–7 and soft rows8–15;
source256→96 at offset16, pivot(64,85.12), sigma1/3.2, alpha-derived water shadows.

`anchors-64.csv` regenerates all 28 IDs per heading with revised XYZ/radii and
UV projected from those coordinates. Parent is the rigid hull for every anchor.
Lights=[]; smokestacks=[]. Tire identities are unchanged. Visibility is explicitly
unverified until native composite and occlusion review. The former v1 anchor
file must not be used for this shape.

Review findings: broadside and diagonal silhouette proportions approach the
painted reference, while the end-on painted view remains shorter. Source painted
headings are not exact geometric observations; do not distort each model pose to
force a match. The new finish is still more geometric than the accepted art.
Production sprites remain unchanged.

Measured alpha>96 silhouette ratios: broadside painted 2.514 / v1 2.873 / v2 2.482;
diagonal painted 1.345 / v2 1.371; end-on painted .759 / v2 .699.

Validation: all 64 poses distinct, equal material-map coverage, transparent color
and shadow gutters, deterministic regeneration; existing material checks and full
Android build pass. No claim of native material performance or final cargo fit.

Reproduce after `./check.sh`:

```sh
PATH=/opt/homebrew/opt/openjdk@17/bin:$PATH sh tools/materials/check.sh
java -Djava.awt.headless=true -cp build/materials:build/check \
  com.bargeboss.game.BargeModelStudy
```
