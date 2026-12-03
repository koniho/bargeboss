# Long harbor tug model v1

A separate controlled model derived from the user's two supplied photographs.
It is not a stretched copy of the hero tug and does not replace existing art.
The 145-unit hull is 45% longer than the 100-unit hero; beam is 40 versus 41.
Both use world conversion .55, giving world hull lengths 79.75 and 55. The
preview and side-profile comparison use these exact ratios and identical camera.
The fixed hero-v3 baseline is explicitly labeled so comparisons remain reproducible.

Reference synthesis: the low long work deck and high curved bow of the first
photo, with the forward tapered bridge, paired raked exhausts and red work pipes
of the second. Hull sides round through multiple sections; bulwarks have separate
outer/inner walls and a real open deck. The deck rises toward the bow. Equipment
includes stern winch with coiled cable, bow capstan, six cleats, deck hatch/cabinet,
16 hanging torus fenders, thick curved bow bumpers, multi-pane tapered bridge,
walk-around railings, mast stays/crossbars, radar, aerials, vents and roof hatch.
No logos, ship numbers or crew are reproduced.

Geometry and surface materials are authored in Java. Restrained local paint/wear
reuses the tracked barge-v1 and barge-v4 generated textures; no new raster image
generation was used. Albedo has no directional light or detached glow. Geometry
owns normals; material color does not infer shape. The shared review shader and
48-ray geometry AO are used; cast masks remain alpha-derived silhouettes, not
physically occluded sunlight shadows.

## Source and recipe

- `models/watercraft/long-harbor-tug.properties`: stable authoring recipe.
- `tools/materials/LongHarborTugModels.java`: local geometry and fixture ownership.
- `tools/materials/LongHarborTugStudy.java`: material finish and registered export.
- `tools/materials/LongHarborTugCheck.java`: repeatable standalone verification.
- `model.obj`, `model.mtl`, `model-anchors.csv`: portable Z-up geometry/flat palette
  and local attachments. Java recipes/textures are authoritative for final finish.

With shared/material classes compiled, compile the three LongHarborTug sources
into a separate output directory, then run `com.bargeboss.game.LongHarborTugCheck`
and `com.bargeboss.game.LongHarborTugStudy` (optional `--proof` for four cardinals).
The normal material-check compilation also discovers the new sources automatically.
For example, after `./check.sh` and `tools/materials/check.sh`:

```sh
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.LongHarborTugCheck
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.LongHarborTugStudy
```

The recipe is registered in `WatercraftModelCatalog` under `long-harbor-tug`;
export/check consumers load it through that factory. The runtime `VehicleCatalog`
provider/factory boundary is a separate requirement for any accepted production
integration; this offline study is not a gameplay vehicle provider.

## Registration and format

50 stable IDs: 8 lights (red port/green starboard navigation, two bridge work,
two aft work, mast and roof spotlight), 2 stack outlets, 6 cleats, 16 tires and
16 tire contacts, one stern tow point and one bow contact. All fixtures are rigid
children of the hull. XYZ, normals/radii and normalized projection are exported
for each of 64 real headings: 3,200 records. Visibility is explicitly unverified.

Cells are 256 square, grid 8x8, pivot (.5,.72), span 145/.78, elevation 35.264°.
Four registered maps: unlit color; octahedral world normals RG/signed height B;
roughness R/emission G/reserved B; grayscale AO. The material blue channel is not
AO. Study frame packs under build stack four bands in 256x1024 images. All64
would consume 64 MiB decoded, two poses 2 MiB, before masks/cache/driver copies.
Shadows use separate 128-square cells, near contact and soft silhouette masks.
No runtime textures, native caches, gameplay physics or performance have changed.

Checks cover finite geometry/bounds, exact fixture inventory/IDs, normalized
normals, mesh proximity for lamps/cleats/exhausts, 3,200 projection records and
opposite-heading symmetry. Export checks cover unique real poses, identical map
coverage and transparent gutters. Native lighting, occlusion/visibility and
performance remain unvalidated until an accepted integration is requested.

Final verification: 12,041 polygon faces, all64 distinct poses with registered
four-map coverage and transparent gutters, 50 stable anchors and 3,200 heading
records pass. Reviewed the full lit rotation, four cardinals and enlarged side
profiles. Existing standard/long/wide barge and hero catalog invariants, 5,120
torus-normal probes, open-plane/occluder AO and deferred-shading checks pass
using freshly compiled sources. Preview JavaScript was checked headlessly; no
native draw or performance claim follows from these offline results.
