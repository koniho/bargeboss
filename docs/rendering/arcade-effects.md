# Arcade effects

Every gameplay highlight shares one flat, holographic look, so a player reads the cause at a glance. Each effect is a crisp shape on the water plane or over the hull:
- a translucent fill in the effect source's colour,
- a bright, lightened edge,
- a soft glow that fades to zero inside its quad.

Segmented rings, double chevrons and dashed sectors are the vocabulary.

## Sources (`EffectStyle`)

| Source | Colours | Used by |
| --- | --- | --- |
| `POWER` | cyan `SoftCue.CYAN`, magenta accent | boost pickups, boost aura |
| `IMPACT` | hot amber, red accent | collisions |
| `GOAL` | green, gold accent | deliveries, rescues, tie-ups |
| `DIRECTION` | `SoftCue.YELLOW` | guidance cues |
| `WATER` | aqua-white | wake foam and crests |

Cyan, yellow and red match the HUD cues in `SoftCue`. Add a new effect by choosing its source, not a new colour.

## Materials (`ArcadeFx`)

`Painter.material` kinds 42 to 49:

| Kind | Effect | Parameters |
| --- | --- | --- |
| 42 | `BURST` | flat starburst with a round core; phase = progress, detail = ray count |
| 43 | `SHOCKWAVE` | expanding segmented ring on the water; phase = progress, detail = segment count |
| 44 | `SPARK` | flat shard from tail to head |
| 45 | `SECTOR` | dashed sector fanning from its apex (u=0, v=.5); phase = progress, detail = half angle |
| 46 | `CHEVRON` | gold-graded double chevron pointing along +u |
| 47 | `RIBBON` | wake crest, a continuous line across segments; detail = segment index |
| 48 | `AURA` | slowly turning segmented ring (mission bollards); detail = strength |
| 49 | `WAKE` | curling foam lace for shoulder wash, streaked whirls for prop wash (`VesselFoam`); detail = foam texture plus age |

Rules:
- **Amounts must be positive.** Hosts skip amounts of 0 or less. Use `ArcadeFx.progress(age, life)` and `ArcadeFx.seconds(ticks)`.
- **One shader, every renderer.**
  - `assets/shaders/arcade.inc` is shared by Vulkan (`scene.frag`, effects pipeline) and Metal (`BBShaders.metal`), both as patch kinds 61 to 68, and by Android Canvas AGSL (`WaterFoamShader`, kinds 200 to 207).
  - `ArcadeFx.shade` is its exact Java reference. Keep the two in step.
  - The desktop rasterizes the reference per pixel. Wake ribbons and wake foam are drawn per pixel only with `-Dbargeboss.fxPixels=true`, because they come in thousands.
  - Reference painters (the iOS Core Graphics painter, software Canvas) use `ArcadeFx.fallback`. For `WAKE` that is the old textured foam stamp.
  - **Never route an effect to patch kind 60.** On Vulkan and Metal, 60 is the world-grade composite, which samples the whole graded frame. `ArcadeRoutingTest` guards the range.
- **Lift by open sea only.** `WavePatch.material` lifts by `water.sea`, like foam. The full height sums every wake and its shore test, and calling it per crest segment dropped the phone below 1 FPS.
- **Rope.** `rope.inc` has its own arcade restyle, and `RopeMaterial.shade` is its reference.

## Where effects fire

- **Collisions** (`CollisionSplashes`):
  - an `IMPACT` starburst at hull height, drawn over the spray and outside the shore clip;
  - a segmented shock ring and a dashed sector fanning out along the impact direction, on the water;
  - shards along the ballistic spray. Metal-on-metal contacts throw twice as many.
- **Pickups and goals** (`EffectBursts`, `Game.bursts`, aged every game tick): `pickup(x,y,combo)` for every boosted craft, rivals included, and `goal(x,y)` at each success site.
  - Each gets segmented rings on the water and a starburst over the hull.
  - Goals also throw tumbling green and gold shards.
- **Boost** (`TransitEffects.bow`), for any boosted hull:
  - the bow spray;
  - gold `DIRECTION` double chevrons that appear at the stern, slide back along the track and fade. They brighten as speed nears `Body.cruise`, the hull's boosted full-ahead speed, which is visual only.
- **Mission bollards** (`MooringView`): tie points that are part of the current job stand in a turning `GOAL` ring under a solid 3D bollard (`BollardModel`).
- **Wakes**: `VesselFoam` draws its shoulder wash as `WAKE` foam lace and its prop wash as streaked whirls, and `WaterSurface.drawCrests` draws each outer crest as `RIBBON` segments.

## Review

On the phone, `--es bb_scene effects-showcase --es bb_mode replay` races the island course through its boost arrows, with a hard hit and a goal every five seconds. Desktop probes are in the job notes: `FxSheet`, `CollisionFrames`, `BurstFrames`, `BoostRace` and `WakeRibbon`.
