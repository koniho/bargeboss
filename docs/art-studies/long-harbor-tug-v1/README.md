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

## Larger player branch (2026-12-03)

`codex/long-player-tug` integrates this model as the player tug. All 64 views,
projected anchors and masks were rebaked with the shared 600-unit perspective
camera. Runtime uses 192px color, 128px shadows/glow and 96px directional masks,
matching the previous tug's 30 MiB complete decoded texture inventory.
The source geometry and all 50 model anchors remain tracked here.

Player hull length is 79.75 world units (45% longer), with the existing conservative
15-unit collision radius and unchanged thrust/mass. Service tugs use the same
sprite family at their compact footprint so authored feeder/instructor routes
remain navigable. The instructor passing route now accounts for both hull lengths.
Twin exhausts alternate emissions within the existing bounded smoke pool. Mast
and bridge lamps retain a three-light budget with fresh geometry-ray occlusion;
the searchlight uses the registered roof fixture. Legacy semantic light IDs map
to the bridge lamps. Full perspective-aware rope fitting migration remains
separate, as on main. The training push assist can use the basin east of the old river corridor.
The haulout replay waits for a centered load before releasing its line.
The full tutorial replay has a bounded 300-second budget
for the longer hull (the 960px route completes at tick 14664).

Rebuild runtime: run `LongHarborTugStudy`, then
`python3 tools/export-long-tug-runtime.py`, recompile shared Java, run
`GenerateModelLightVisibility`, `InstallModelVessels` and `GenerateOcclusionMasks`.

64-pose watercraft now draw a single nearest authored heading, including deck
equipment, directional lighting masks, glow and shadows. Waterline clips, lamp
visibility and projected emitters use the same pose. Legacy 32-pose artwork keeps
its existing short crossfade. `WatercraftPoseTest` rejects blend submissions and
checks registered layer poses through negative angles, sector transitions and wraps.

## Yellow working livery (2026-12-09)

The long player tug now uses warm yellow hull paint (`#e5ad28`), brighter
inner bulwarks (`#f0bf43`) and an ochre working deck (`#9c792f`) so its
silhouette separates from the cool dusk water. The ivory cabin, rubber,
glass, metal, lamps and model-local wear retain their authored materials.
The palette lives in `tools/materials/LongHarborTugModels.java`; regenerate
with `LongHarborTugStudy` and `InstallModelVessels` using the recipe above.
All 64 poses keep identical alpha coverage, normals, material maps, AO,
shadows and anchors. The existing `comparison.png` is the compact reference.
