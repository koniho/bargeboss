# Construction work orders

Training now reserves four dry 192-unit plots with six workers: two excavator /
dump-truck crews, a loader and a tanker. Factory placement leaves their working
and turning space open. Painted parked trucks remain static scenery.

Each excavator waits for a truck, digs, lifts and slews a loaded bucket over its
bed, empties and parks its boom clear before releasing the truck. The truck
hauls around the yard, checks its reversing bay, backs in, tips, lowers its bed
and returns. The loader scoops aggregate, carries to a receiving hopper, empties
and reverses clear. The tanker travels to a service tank, parks, extends a hose,
transfers for twelve seconds, stows the hose and returns to dispatch.

## Reuse in another level

`NpcPath`, `NpcScript` and `NpcWorld` have no Training dependencies. Author cubic
routes in site-local world units. Consecutive segments must meet; match tangents
at joins and script boundaries. Reverse gear reverses body heading relative to
travel. `reversed()` returns a route traversed from its other end. Drive steps
accelerate and brake, and reject a route that starts away from the actual actor.

A script is a repeating sequence of `drive`, `work`, `waitFor`, `signal`, `await`,
`claim` and `release`. Work interpolates four model-specific channels with smooth
endpoints. Training uses lift/tip, slew, bucket curl and carried load. Keep actor
IDs unique. Mailboxes and reservations each have 64 level-local slots. A claim
waits while another actor owns the bay; only its owner can release it. Use a
signal/await pair for crew hand-offs, after moving machinery is safely clear.
Signals are bounded tokens consumed in stable actor order, not broadcasts.

Own one `NpcWorld` per game/level and call `step()` exactly once per active 60 Hz
simulation tick. Never advance it from drawing, a native host, or elapsed wall
clock. Fresh actors and a new world reset the job and coordination state; immutable scripts and
prepared model kits can be shared. Training's placement/scripts live separately
in `ConstructionSites` and `ConstructionYard`.

## Model and renderer contract

Obtain kits through `VehicleCatalog.equipment(entry, groundRise)`; see
[the vehicle catalog contract](vehicle-catalog.md). `ConstructionModels` provides dump, excavator, loader and tanker kits with near
and far geometry. +X is forward. `EquipmentRig` transforms cached local BSP parts
continuously and transforms attachment points through the same parent matrices.
No animation-pose table, raster asset or per-tick BSP construction is used.
Separate parts must have disjoint oriented bounds; projected-overlap pairs use
separating planes and a topological draw order, never a center-depth guess.
An intersection or ordering cycle throws, so validate the complete authored
route and machinery travel before placing a new kit.

Parts enter the normal world depth stream via `drawSolidRange`, preserving
foreground ground, vessels, ropes and factory ordering. The existing unclipped
solid and water-clipped vessel rendering paths retain their behavior. Cab lamps
use the same rigid attachment transforms. Contact shadows and hose geometry
stay within the work plots.

Run `ConstructionNpcTest` for full cycles, pause/reset, reservations, dry footprint
and route continuity. `ConstructionDepthReview` compares every kit at eight
headings and three phases against an independently rebuilt world BSP, with and
without depth slicing. `ConstructionReview` exports actual shared dusk scenes.
Native profiling fixtures: `training-construction-dump`,
`training-construction-loader`, `training-construction-tanker`; use replay mode
to animate the jobs with a fixed review camera.
