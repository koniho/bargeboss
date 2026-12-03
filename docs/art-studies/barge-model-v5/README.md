# Rounded forms, smooth normals and geometry occlusion v5

The preview retains the current painted tug beside the barge at shared world
scale. New **Show occlusion** control displays the separate geometry-derived map;
unlit albedo and reversed lighting remain available. No new image generation or
surface-mark density was added; v1/v4 texture sources are reused.

Changes:
- Four curved bevel steps replace the single flat shoulder and rim chamfers.
  Model now has8116 polygon faces (+288 from v4). Fittings and anchor XYZ remain
  unchanged; fresh projected maps and shadow masks accompany the changed rim.
- Tire normals come from the authored torus surface at each raster sample,
  not flat triangle normals or painted RGB. Rubber remains matte; worn pipe and
  yellow trim receive a more focused metal highlight through authored roughness.
- Separate ambient occlusion uses48 cosine-weighted hemisphere rays against a
  BVH of the actual source triangles. Reach8 model units, bias0.12. Deterministic
  sampling, bounded500000-entry object-space cache, 1/6-unit position bins and
  1/12 normal bins, separated by source material. Cache reuses the first sampled
  point in each bin; this is a small spatial approximation, not exact per-texel AO.
- The previous analytic hold-wall darkening is removed. The review shader applies
  geometry AO with a20% floor to retain readability. This stylized shading is not
  a full global-illumination solution or directional cast-shadow implementation.

The first coarse cache produced rib speckling. Finer positions, separate material
keys, increased ray count and offset removed the visible artifact in review.
This is recorded separately from the geometric AO plane/occluder tests.

Exports retain256-square cells, 64 headings, pivot(.5,.72), world span77.5/.78,
normal/height encoding and separate128-square contact/cast masks from v4.
Albedo stays unlit. `occlusion-64.png` is linear grayscale accessibility, black
occluded / white open, with the same coverage and pivot as all material maps.
Do not interpret the unchanged material-blue reserved channel as AO.

**Study-only four-band frame packs:** under
`build/materials/barge-model-v5-frames`, each256×1024 PNG contains albedo,
normal-height, material, AO. This is an explicit format extension, not a drop-in
replacement for the existing three-band prototype. Full64 RGBA packs would be
64 MiB decoded; two poses2 MiB, excluding masks/cache/driver copies. None is loaded
by gameplay, and no native performance improvement or cost has been measured.

Validation: all64 distinct poses, four-map coverage and transparent gutters;
5120 side/stern torus samples agree with analytic normals between mesh vertices.
The AO test gives1.0 for an open plane and.0625 beneath a large overhead blocker.
Existing material checks and full Android checks/build pass. Anchor locations,
visibility caveats, revised floor3.965/rim14.3 and pending cargo/native acceptance
remain as documented in v4. Production artwork remains unchanged.

Reproduce after `./check.sh`:

```sh
PATH=/opt/homebrew/opt/openjdk@17/bin:$PATH sh tools/materials/check.sh
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.BargeSurfaceCheck
java -Djava.awt.headless=true -cp build/materials:build/check com.bargeboss.game.BargeModelStudy
```

The current exporter defaults to v5. Reproduce v4 at commit305686a4.
