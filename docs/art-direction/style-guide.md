# Barge Boss visual style guide

Read this before making or changing anything visual: sprites, models, terrain, effects, UI, lighting or
colour. Give it to every art generation prompt. Coherence comes from applying the same rules everywhere, not
from a better single asset. The detailed contracts linked from each section are binding; this page states the
rules that tie them together.

## 1. The lane

Barge Boss is a **stylized, painted, industrial harbor at late dusk**, seen from a fixed isometric camera.

- Three looks are allowed together, and nothing else:
  - **Painted sprites**: watercraft, cargo and scenery with a worn industrial finish.
  - **Flat-shaded low-poly rigid models**: bridges, cranes, construction kits, bollards. These use
    `ArticulatedModel` with shared `SurfaceMaterial`s.
  - **Flat holographic highlights**: gameplay effects and cues (section 7).
- No photoreal textures, no photographic skies, no realistic particle smoke. Never put a high-fidelity asset
  next to a stylized one. The fastest fix for a mismatched asset is to remove it.
- **Real places are recreated for their character, not their measurements.** When a level or scene follows
  a real place, keep its general layout and the features a player would recognise or use: the shape of the
  channels, the landmarks, lock gates, lawn rows on a pier, a helipad. Exact sizes, colours and textures give
  way to playability and to this guide. Widen a channel, lighten a deck so it reads against the water, drop
  clutter, simplify a building, or shift a colour into the palette whenever that makes the game clearer or
  easier to play. Reference photos tell you what to include, not how it must look.
- **Geometric blockouts and pose guides are never final art.** Accepted painted art is not downgraded to add
  headings (`AGENTS.md`).

## 2. Camera, scale and density

- **Projection is fixed** (`RiverCamera`): a 45° yaw (`Q=0.7071`), a 30° elevation (`DEPTH=0.5774`) and a
  height scale of `Z_SCALE=0.8165` (`ArticulatedModel`). Author and review everything in this projection,
  never in a default 3D viewport.
- **Land height is set by each level, not by one constant.** Land meets the structures that join it:
  - Chicago's streets stand at its bascule bridge decks (`ChicagoRiver.STREET_RISE`, about 57 units), so
    roads run straight onto the bridges. Navy Pier, the harbor lock walls and the breakwaters sit lower,
    near the lake (`ChicagoRiver.LAKE_ZONES`), with a step wall where they meet the streets.
    Lake-level land is pale concrete with grey seawalls, and the lock walls and South Pier carry
    lawn panels, trees and gate cabins (`ChicagoHarbor`). Each level chooses deck and wall colours
    by height through `SurveyGround.Style`.
  - Calumet, Indiana and the practice harbor use the standard 18-unit quay (`GroundArt.LAND_RISE`).
  - Montrose varies along its shore (`MontroseShoreArt.riseAt`), and its docks sit 4 units up (`DOCK_RISE`).

  Any shore can have any heights. Survey levels give their shore geometry a default height plus convex
  height zones (`HarborPolygonGeometry`). Land is split along zone edges, each seawall takes the height of
  the land behind it, and a step wall stands wherever two heights meet. Shared code asks
  `Game.landRise(x, y)`. Scenery, tie points, lamps and effect anchors stand on that height, so the visual point
  and the touch target are the same point. Gameplay that crosses a quay, such as the fire hose arc, scales
  with the height. Never hard-code 18 for a new level.
- **Headings:**
  - Watercraft use 32 genuine headings, 11.25° apart.
  - New or revised cargo uses 64 headings, 5.625° apart.
  - Mirror a pose only when the load is proven symmetric
    ([cargo contract](../art-studies/cargo-authoring-contract.md)).
- **Texel density:** match the neighbouring production asset's on-screen pixel density at gameplay zoom.
  Do not hand-pick a sprite size.
  - Watercraft material prototypes use 256-pixel cells with pivot (0.5, 0.72)
    ([watercraft contract](../art-studies/watercraft-material-contract.md)).
  - Surface-light response cells are 96 pixels.
  - Terrain uses continuous world UVs across tiles; never reset UVs per tile.
- **Mesh budgets:**
  - Every rigid model ships a near and a far build. The far build is used once
    `camera scale × 52 < 85` (`EquipmentRig`).
  - Round sections have 3 to 16 sides (the builder enforces this): about 12 near and 8 far.
  - The far build drops small detail (bolts, wear) entirely rather than shrinking it.
  - Moving machinery keeps parts separable along one axis
    ([live 3D scenery](../rendering/live-3d-scenery.md)).

## 3. Palette and values

### Late dusk is the default

Both Calumet and Montrose are set at late dusk, close to night, unless a mission sets another time of day.
- Docks read almost dark.
- Shore and scenery stay subdued and cool.
- Localized contrast comes from warm lamps and windows and from navigation lights.
- Vessels, goals and controls must always stay readable.

### Value rules

From darkest to brightest:
1. **Water.** At dusk it is `#081c27`.
2. **Ground cover:**
   - Calumet grass is `#4b6048`, `#344b36` and `#425d4a`.
   - Concrete and paving are `#918d7d` and `#6c6d6b`.
   - Rust and dirt are `#8a765b` and `#5e5851`.
3. **Structures:**
   - Montrose dock wood is `#8b8170`.
   - Its concrete steps are `#a3a394`, with walls at `#777b70`.
   - Waterline corrugated steel is `#59605e` and `#414747`.
4. **Hulls and cargo.** Their own painted colours, never darker than the ground behind them.
5. **Lamps, navigation lights and gameplay cues.** The only saturated, bright values in the world.

Foliage must be lighter than the ground under it, and anything you can tow lighter than the dock beside it.

### Area palettes

Ground colours belong to the level (`SurveyLevel` styles, `CalumetRiverTiles.COLOR`, `MontroseShoreArt`).
Shared terrain materials (`TerrainPreset.GRASS / DIRT / SAND`) only tint the level's base colour
([terrain presets](../rendering/terrain-presets.md)). A new area defines its own base colours under the value
rules above. It never brings its own terrain texture.

### UI palette

The UI palette is separate from the world (`PilotGlass`, `VisualStyle`; [industrial UI](industrial-ui.md)):
- Navy `#101c30` surfaces.
- Cream `#fff0ce` text, with muted `#b9b5a8` for supporting text.
- Gold `#ffc52f` for actions and selection. Gold fills always carry navy labels.
- Brick red `#a92d37` for structural edges only.

### Semantic colours

These never change meaning:
- Yellow `#ffd329`: action, completion and direction.
- Cyan `#28e7ff`: routes, targets and power.
- Red `#ff534b`: damage and retry.
- Navigation lights: red port, green starboard, white stern and masthead, yellow special.

## 4. Materials

There is one shared material set, and every surface uses it, so colour and roughness respond to light the
same way everywhere.
- **`SurfaceMaterial`:** rust, concrete, safety, steel, wood, corrugated, grass, foliage, stone, painted
  metal, dirt and sand, plus glass, stone and brick facades.
- **Shared shader includes:** `assets/shaders/*.inc` (surface, water-foam, rope, effects, arcade).
- **One sprite pipeline:** `SpriteGrade`.

Do not introduce a tool-specific texture, a private shader or a baked colour treatment.

- **Lighting comes from the model, not the paint.**
  - Do not paint a strong key light, a lamp glow or a bloom into base colour.
  - Emitters are explicit material groups, never inferred from colour.
  - Painted art with baked warm windows (`FACTORY`, `STEELWORKS`) is a known gap: it needs separate
    diffuse, window and emissive layers.
- **Wear is low contrast** (`VehicleWear`):
  - Broad rubbed paint and grime insets within a few percent of the base colour.
  - No tiny high-contrast scratches, no wear that changes the silhouette, and no per-frame noise.
  - Wear is prepared with the geometry and stays fixed in object space as the model turns.
- **Edges:**
  - UI uses smooth chamfered corners and thin closed outlines.
  - World models use hard faceted edges with no bevel noise.
  - Effects get their softness from a feathered glow (section 7), never from blurring the shape.

## 5. Lighting and colour grade

- **One grade for the whole world.** Every level and the practice harbor use the time-of-day LUT (only the
  painted title keeps its preset): a neutral baseline lighting followed
  by one world colour grade across dawn, daylight, dusk and night
  ([time-of-day LUT](../rendering/time-of-day-lut.md)). It warms midtones toward amber at dusk, keeps
  shadows cool and darkens toward navy at night. Everything in the world pass is graded; screen UI is not.
- **Time changes ease, never jump.** Mission time changes ease the LUT over 15 seconds while the painter
  stays on the neutral baseline. The renderer decides grading before lighting (`LutLightingTest`).
- **Presets** for stages without the LUT: `LightingProfile` sets the material grade, water, ambient shade,
  sun, cast shadow, lamp and reflection strength, haze and smoke tint
  ([lighting profiles](../rendering/lighting-profiles.md)).
- **Local light:**
  - Lamps reveal painted colour by removing a navy shade layer; they do not add brightness
    ([surface lighting](../rendering/surface-lighting.md)).
  - Light sources may sit above the grade. The tug's searchlight is drawn again, ungraded, in proportion to
    how dark the grade is.
- **Depth:**
  - Fog and haze scatter around lights (`FogLighting`, bounded at 24 lights).
  - Ground and water shadows seat every hull and prop on its surface.
  - Nothing floats: a model sits on its quay rise or waterline.

## 6. Life and atmosphere

A moving world reads as higher quality than a static one with better meshes. Everything moves on the shared
fixed 60 Hz clock (`visualTicks`), freezes on pause and never changes gameplay.
- **Water:**
  - Ambient waves.
  - Wakes with crest ribbons.
  - Shoulder foam drawn as curling lace, and spinning prop-wash whirls.
  - Collision splashes, shore surf, and light reflections on the water.
- **Weather:** rain, fog, lightning, blizzard and storm waves (`StageWeather`).
- **Vessels:**
  - Smoke from stacks.
  - Navigation lights on every vessel. NPC craft show theirs at dusk and night only: sidelights and a
    stern light when underway, an anchor light when stopped.
  - Rope sag and coils.
- **Density:** cluster props (moored boats, pilings, dock fittings, crates) instead of spreading them evenly,
  and layer ground cover, mid clutter and story props. Check that nothing clips through a quay or floats
  above water.

## 7. Gameplay highlights and juice

Effects use one flat holographic look: a crisp signed-distance shape with a translucent fill in its source
colour, a bright lightened edge and a soft glow that fades to zero inside its quad (`ArcadeFx`,
[arcade effects](../rendering/arcade-effects.md)).

### Shapes

- Segmented rings.
- Gold double chevrons, beveled from yellow at the top to orange at the bottom.
- Dashed sectors.
- Flat starbursts and shards.
- Dashed gate lines.

### Sources

Each source has its own colour, so the cause of any flash reads at a glance (`EffectStyle`):

| Source | Colour | Used for |
| --- | --- | --- |
| `POWER` | cyan | boosts, pickups |
| `IMPACT` | amber | collisions |
| `GOAL` | green | deliveries, rescues, mission tie points |
| `DIRECTION` | gold | guidance, boost chevrons, gates |
| `WATER` | aqua-white | foam and crests |

### Restraint

- One cue per meaning. Boost shows only the stern chevrons, not a ring and chevrons together.
- Open centres, with no filled target discs. Watercraft silhouettes stay readable.
- Do not draw a persistent ring around a hull just because it is towed.
- Rules for targets, progress rings and arrows are in [gameplay highlights](gameplay-highlights.md).

### Juice

- Impact screen shake (`ImpactShake`) and haptics on catches, hits and successes.
- Starbursts and rings on pickups and goals.
- A gold sparkle when a line catches.
- Radio voices and sound effects.

Every one of these is triggered by a simulated event.

## 8. Review workflow

1. Read this guide and the contract for the asset family. Put the guide in every generation prompt, and
   record each prompt in `docs/art-prompts/`.
2. Render a review sheet of the new batch beside existing production assets **in the game's projection and
   lighting**, at dusk and with the LUT grade: `tools/UiStyleReview`, `tools/WorldGradeReview`, the
   effects-showcase scene, or a desktop probe through `Renderer.draw`.
3. Judge GPU effects and grading on the phone. Desktop Java2D is a reference path and cannot show GPU
   routing or grade issues.
4. Reject anything that changes fidelity, invents a palette, bakes in light, or reads brighter than the cues
   around it.
