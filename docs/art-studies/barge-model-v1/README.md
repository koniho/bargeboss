# Controlled barge material study v1

Offline proof of the controlled-model approach. **Not production replacement art.**
Open `preview.html` for the fixed-datum 64-heading turntable beside accepted
32-heading artwork, at enlarged and small sizes, on three backgrounds and with
reversed illumination. `review.png` shows eight representative views.

One rigid source in `WatercraftModels.barge()` generates every pose. It retains
the guide's fittings, tires, bow pads, stern tow fitting and hold dimensions,
replacing the blockout shell with rounded corners, beveled hull shoulders,
rounded coaming corners and interior/exterior stiffeners. No image generation
is used for headings, normals, silhouettes or interpolation. No mirrored poses.

`painted-steel.png` is a built-in imagegen albedo swatch (prompt in
`../../art-prompts/barge-model-v1.md`). `BargeModelStudy` maps its broad paint
variation into local vessel coordinates with mirrored tile boundaries. Explicit
source palette entries assign surface finishes; emission is always zero. This
is an authoring study's palette import, not a complete production material-ID
schema. The swatch's requested seamlessness has not been certified.

Export layout:
- 64 headings, 5.625 degrees apart, eight columns, 256-square cells.
- Pivot (0.5, 0.72); model span 77.5 / 0.78; hull 77.5 × 35.
- Hold 62 × 24; floor 3.05; rim 11. +X bow, -X stern.
- Albedo, normal-height and material maps have exactly matching alpha.
- World-space octahedral normal RG includes the existing +45-degree registration;
  height B maps -8 through +88. Roughness R, emission G=0, reserved B=0.
- `lit` and `lit-reverse` are offline directional-light review images, not albedo.
  Analytic hold-wall ambient occlusion is deliberately confined to those images.
  They do not implement ray-traced self-shadowing or the native shader.
- Frame packs are regenerated under `build/materials/barge-model-v1-frames`:
  256×768, three bands. Whole 64-frame set would be 48 MiB decoded; two poses
  1.5 MiB, excluding shadows and driver copies. No runtime textures are added.
- `shadows-64.png`: 128-square cells, 8 columns; first 8 rows near contact,
  last 8 soft cast. Alpha-derived silhouettes, not reconstructed light occlusion.
  Source256 →96 pixels, offset(16,16); mask pivot(64,85.12); receiving plane
  hull waterline Z=0. Gaussian sigma1/3.2. Cargo contributes no shadow here.

The existing `../barge-isometric-v1-64-guide-anchors.csv` supplies the retained
28 fittings/contact/cargo anchors per pose, in unchanged local XYZ and normalized
UV. Lights=[] and smokestacks=[]; tire IDs remain unchanged. Its visibility
labels are guide estimates, not newly certified occlusion for the rounded shell.
New stiffeners and rounded caps are non-emissive and have no effect anchors.

This version is preserved as the baseline. Reproduce at commit `81ca837a` after
`./check.sh`; the current exporter defaults to the v2 study:

```sh
PATH=/opt/homebrew/opt/openjdk@17/bin:$PATH sh tools/materials/check.sh
java -Djava.awt.headless=true -cp build/materials:build/check \
  com.bargeboss.game.BargeModelStudy
```

Validation: 64 distinct renders, identical three-map coverage, transparent
color/mask gutters, existing material geometry/normal/height/lighting checks.
The geometry fixes the previous bow/stern swapping. Visual review finds the
result cleaner and more geometric, with less soft painted depth than accepted
production art. This is evidence for iteration, not certification of final art.
Cargo composites, final anchor visibility, native material rendering and device
performance still require validation before any runtime migration.
