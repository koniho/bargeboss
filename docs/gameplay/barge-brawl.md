# Barge Brawl (Thousand Islands)

The first mode of the arcade pivot. Choosing **Thousand Islands** opens Barge Brawl (saved ID 27).
The eight older island events stay in the catalog and in the developer job list, but the location no
longer starts them. The outcome is success or fail: there is no score tier and no time rating, and a
win records completion only.

## Rules

- You and three rival tugs (**RICO**, **JUNE**, **OTTO**) compete for five drifting barges. The first
  to bank **five** wins; if a rival gets there first, you lose.
- **Bank** by bringing your train into your gold ring (north-west). The whole train banks at once as
  soon as the tug, or any barge on its line, enters the ring. Banked barges leave the water, and new
  ones float in at open-water spawn points away from every home ring.
- **Lasso** barges with the normal drag-to-tug gesture (arena throws reach 30% farther). Link several
  for a train. Longer trains are slower and offer a bigger tail to attack.
- **Ram a rival's bow** to stun it. A stunned rival drops every barge it was towing, keeps no banking
  rights while dizzy, and drifts for 100 ticks.
- **Guard your tail.** A rival that rams a barge on your line at 18+ units/s knocks it loose, along
  with every barge behind it, then tries to rope it. Each rival gets one knock per two seconds.
- **Tail whip / fling.** If your barge is the one driving into the rival (34+ closing), the rival is
  stunned instead. A free barge travelling 28+ units/s into a rival also stuns it. Tap a plain barge
  to cut it loose and keep its momentum.
- **Power barges.** Every third spawn carries equipment and wears a pulsing cyan halo while free. It
  works only while it is on your line:
  - **Fire monitor:** six seconds of spray. Water landing on a rival shoves it; 28 hits stun it.
  - **Fireworks:** two launches. Each one stuns every rival within 340 units.
  - A spent barge reverts to a plain barge. Bank it, or tap it to fling it.
- Hulls are bumper boats in this mode: rival and barge contacts cost neither the tug nor anyone else
  hull. Island rims still damage the tug.
- No radio briefing: a three-second countdown opens the field. Rivals talk only in speech bubbles
  (grabs, banks, raids, steals).

## Rival skippers

Rivals rope the nearest free barge that no other rival has claimed. They slow down within 95 units
and hold for 100 ticks while the throw flies, so a ram in that window breaks it up. Each rival tows
one barge at a time, runs it home and pauses five seconds in its ring after banking. Every nine
seconds each rival opens a four-second raid window: if it is empty-handed and within 480 units of a
tug that is towing, it charges your tail at 78. Otherwise rivals cruise at 46–50, scaled by their tow
load exactly like the tug. Paths use the arena's node graph when islands block a straight line.

## Pace

With the tug idle, the rivals finish in roughly 75–105 s. A plain greedy bot (full throttle to the
nearest free barge, instant lasso, one barge per trip) wins in about 40–80 s. `BargeBrawlTest`
asserts both bounds. Hauling one barge per trip currently beats hauling two, because trips are short
and every extra barge slows the tug. Giving longer trains a reason to exist is the main open tuning
question.

## Implementation

- `BargeBrawl` owns the rules, the rival AI and the spawns. `BargeBrawlView` draws the home rings,
  power-barge halos, rival tags and the scoreboard that replaces the island clock.
- Rival tugs come from `VehicleCatalog.rivalTug`: a short tug hull (`Body.rivalTug`) with a positive
  id, so it can lead towlines, painted with the registered instructor-tug atlas. They ride cargo
  slots 0–2; barges use the rest.
- `Towline.attach(g,b,parent,false)` lets a rival rope a barge without the player's notice or the
  tow-connected radio event. Lines lead from a rival's stern, like the player tug's.
- `IslandMissions` delegates steps, towability, piloting and status to the brawl and skips the
  organizer briefing. `StageWater` shields brawl hulls and marks brawl barges as non-required cargo.
  `Game` suppresses tug damage from brawl hull contacts.
- The fire-monitor water loop calls `BargeBrawl.douse` for falling droplets. `BargeAbilities.reveal`
  refuses barges that are not on your line or have no charge, so tapping a spent barge falls through
  to the release tap.
- Profiling fixtures: `islands-brawl` and `islands-brawl-fight`, also exported by
  `tools/IslandMissionsReview.java`.
- The replay state baseline changes to `bec08c57` only because careers now serialize 28 slots. The
  same tree with the old 27-slot catalog reproduces `529ae157` and draw `f66e0aa0`.
