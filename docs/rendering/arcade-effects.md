# Arcade effects

Every gameplay flash shares one look so a player reads the cause at a glance. The parts of that look are:
- a white-hot core,
- a saturated body in the effect source's colour,
- a dark contrast rim, and
- an additive halo.

All of it is premultiplied, so glow and outline blend in one pass.

## Sources (`EffectStyle`)

| Source | Colours | Used by |
| --- | --- | --- |
| `POWER` | cyan `SoftCue.CYAN`, magenta accent | boost pickups, boost aura |
| `IMPACT` | hot amber, red accent | collisions |
| `GOAL` | green, gold accent | deliveries, rescues, tie-ups |
| `DIRECTION` | `SoftCue.YELLOW` | guidance cues |
| `WATER` | aqua-white | wake crests, rooster tails |

Cyan, yellow and red match the HUD cues in `SoftCue`. Add a new effect by choosing its source, not a new colour.

## Materials (`ArcadeFx`)

`Painter.material` kinds 42 to 48:

| Kind | Effect | Parameters |
| --- | --- | --- |
| 42 | `BURST` | ray burst with a flash; phase = progress, detail = ray count |
| 43 | `SHOCKWAVE` | expanding ring on the water plane; phase = progress |
| 44 | `SPARK` | streak from tail to head |
| 45 | `STAR` | four-point twinkle; phase = spin |
| 46 | `ROOSTER` | one spray puff of a rooster-tail chain; detail = position along the plume |
| 47 | `RIBBON` | wake crest, a continuous line across segments; detail = segment index |
| 48 | `AURA` | electric rim around a boosted hull |

Rules:
- **Amounts must be positive.** Hosts skip amounts of 0 or less. Use `ArcadeFx.progress(age, life)` and `ArcadeFx.seconds(ticks)`.
- **One shader, every renderer.**
  - `assets/shaders/arcade.inc` is shared by Vulkan (`scene.frag`, effects pipeline, patch kinds 53 to 59), Metal (`BBShaders.metal`) and Android Canvas AGSL (`WaterFoamShader`, kinds 200 to 206).
  - `ArcadeFx.shade` is its exact Java reference. Keep the two in step.
  - The desktop rasterizes the reference per pixel, with a real additive composite for halos. Wake ribbons are drawn per pixel only with `-Dbargeboss.fxPixels=true`, because they come in thousands.
  - Reference painters (the iOS Core Graphics painter, software Canvas) use `ArcadeFx.fallback`.
- **Rope.** `rope.inc` uses the same style, and `RopeMaterial.shade` is its reference.

## Where effects fire

- **Collisions** (`CollisionSplashes`):
  - an `IMPACT` burst at hull height, drawn over the spray and outside the shore clip;
  - a water-plane shockwave;
  - sparks along the ballistic spray. Metal-on-metal contacts throw twice as many.
- **Pickups and goals** (`EffectBursts`, `Game.bursts`): `pickup(x,y,combo)` for every boosted craft, rivals included, and `goal(x,y)` at each success site. Shockwaves draw in `ArcadeView.surface`; bursts, sparks and stars draw in `ArcadeView.effects`.
- **Boost** (`TransitEffects.bow`), for any boosted hull:
  - a `POWER` aura on the water;
  - the bow spray;
  - a rooster tail. The tail ramps in as speed nears `Body.cruise`, the hull's boosted full-ahead speed, which is visual only.
  - The tail is a 3D chain of puffs that span the hull's lateral axis, so it keeps its volume from any heading. Puffs behind the hull draw in the water pass, and puffs nearer the camera draw over the vessels.
- **Wakes**: `WaterSurface.drawCrests` draws each crest as `RIBBON` segments.

## Review

On the phone, `--es bb_scene effects-showcase --es bb_mode replay` races the island course through its boost arrows, with a hard hit and a goal every five seconds. Desktop probes are in the job notes: `FxSheet`, `CollisionFrames`, `BurstFrames`, `BoostRace` and `WakeRibbon`.
