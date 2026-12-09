# Reusable natural terrain

Use `TerrainPreset.GRASS`, `DIRT` or `SAND` with a level-owned base color. Each
immutable preset defines two patch scales/offsets, mask transition, tint blends,
and fine grain. Existing grass parameters retain the accepted Earth POC look.
Presets do not select a level palette, geometry, lighting or cache policy.

For convex ground pieces, pass world-space UVs through the existing Painter:

```java
p.surfacePolygon(projected, world, TerrainPreset.GRASS.material, lawnColor, 0);
```

`SurveyGround.Style.material(kind)` can return the same stable material identity.
For rigid scenery, use `Builder.materialPolygon` with model-local coordinates.
Use continuous world UVs on adjacent ground tiles; resetting UVs to tile-local
coordinates restarts the pattern. Triangulate concave source shapes once during
preparation, and preserve existing land/water clipping and foreground ordering.

The base color stays with the level and receives its normal lighting. Tints are
multipliers, so the same grass preset can shade different authored greens.
Wetness remains a separate Painter parameter. Cached/reference drawing uses a
bounded shared mesh approximation; GPU painters evaluate the field per pixel.
Reuse existing bounded terrain preparation rather than adding a raster cache.

## Authoring and synchronization

`core/com/bargeboss/game/TerrainPreset.java` is the source of truth. Native shader
parameters are exported into the marked section of `assets/shaders/surface.inc`.
After editing presets:

```sh
mkdir -p build/terrain-presets
javac --release 8 -d build/terrain-presets \
  core/com/bargeboss/game/SurfaceMaterial.java \
  core/com/bargeboss/game/TerrainPreset.java tools/GenerateTerrainPresets.java
java -cp build/terrain-presets com.bargeboss.game.GenerateTerrainPresets
```

`check.sh` rejects stale generated shader parameters. Never edit that block by
hand. Grass keeps material ID 6; dirt and sand append IDs 10 and 11. All painters
carry the same identities, including LIT surfaces and opacity wrappers. A new
preset needs a stable ID and native dispatch coverage as well as the registry
entry; this is deliberately a finite material registry, not a runtime editor.

Montrose's fade at the outer terrain-cache boundary is level-owned. Do not copy
its bounds into the preset: another level must use its own cache geometry.

Validate new assignments in daylight and production dusk, at near and overview
scales. Check shoreline pixels and cold/warm native performance. The technique
does not remove the existing overview rendering bottleneck.

## Existing level assignments

| Level | Natural surfaces | Authored base colors |
| --- | --- | --- |
| Calumet | Grass, woods and wetland use GRASS; aggregate yards use DIRT | `#4b6048`, `#344b36`, `#425d4a`; `#8a765b` |
| Indiana | Grass uses GRASS; aggregate yards use DIRT | `#50604c`; `#a29272` |
| Chicago | Surveyed parks use GRASS | `#3f5a45` |
| Montrose | Lawns use GRASS; beach uses SAND | `#52634a`; `#8b8270` |
| Thousand Islands | Island ground uses GRASS | `#586b54` |

Concrete yards, rail beds, roads and plazas retain their existing material/color
assignments. Training areas consist of industrial hardscape and retain concrete.
Previously flat vegetation has zero material wetness; previously textured
aggregate retains its level's wetness. Lighting continues to apply normally.
The concave Montrose beach is triangulated once, then clipped during existing
bounded tile preparation, using continuous world UVs. Paths, dune plants and
shoreline/foreground cutouts retain their separate geometry.

`tools/EarthReview.java [output-directory]` exports actual shared scenes in day
and dusk, including the surveyed levels and beach, with refined water enabled.
