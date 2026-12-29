# Shared vehicle catalog

`VehicleCatalog.entries()` is the canonical inventory, with stable IDs, labels,
provider names, variants, rendering families and sprite atlases. `get(id)` rejects
unknown IDs. Returned inventory arrays are defensive copies. Entries are
immutable and cannot be constructed outside the catalog.

Current inventory includes dump trucks, excavators, front loaders, tanker
trucks, the mobile boat lift, cargo cranes, stationary boat hoists, working and
instructor tugs, cargo barges, yachts, three motorboat and three sailboat models,
the offshore racer, Police M3 and parked shore-truck scenery. Existing painted
vessels retain their accepted artwork and gameplay systems; catalog registration
does not make static scenery driveable or replace vessel physics with yard NPCs.

## Place equipment in any level

Use `VehicleCatalog.equipment(entry, groundRise)` for construction equipment.
Create an actor with the entry's variant and a level-authored `NpcScript`; call
`rig.update(actor)` after simulation updates and `rig.drawRange(...)` in the
world depth stream. For several mutually overlapping rigs, use the shared
`EquipmentRig` separation graph across their parts, as ConstructionYard does.
The catalog shares prepared model meshes; each rig has its own transforms.

Use `VehicleCatalog.boatLift(x, y, groundRise, scale, heading)` for a new lift.
The returned rig owns its hoist and translation state. `update(0..1)` changes the
hoist continuously; `move(dx,dy)` translates the entire frame, webbing and anchors
in world space. Heading is the placement orientation; it is not a steering
animation. Call `rig.model.shore(game, rig)` once per frame and pass the result to
`rig.model.drawRange(game, painter, rig, lowDepth, highDepth, clips)` while merging
scene depths. `anchor(...)`, `frameAnchor(...)` and `exhaust()` use the exact
same transforms as the mesh. Local anchor inputs use unscaled design units.

The definition cache retains at most eight lift placements. Creation/preparation
belongs at level entry, never in a draw loop. Identical placements share immutable
model definitions, but never hoist/travel state. The model has no Montrose
coordinates, level predicate, mission state or smoke scheduling. Montrose's
adapter owns the apron and its existing haulout/effects integration.

## Add a vehicle

1. Add a stable catalog entry and a provider named `*VehicleModel` or `*BoatModel`.
   Extend an existing typed factory or add a typed factory for a new family.
2. Route all consumers through that factory. Add the new provider's direct
   construction methods to VehicleCatalogTest's forbidden-bypass list.
3. Keep local geometry, materials, named anchors, bounds and preparation in the
   provider. Keep missions, routes, collision/ground rules and NPC jobs in levels.
4. Reuse the shared PAINTED_METAL grain and restrained VehicleWear patches for
   painted industrial machinery. Do not add dense scratch noise, bright rust
   outlines or new large texture sheets. UVs must follow rigid local geometry.
5. Add lifecycle/independence, continuous transform, depth, texture and footprint
   checks plus a shared-renderer preview and a moving native profiling fixture.

VehicleCatalogTest enforces unique IDs, registered model naming, provider factory
boundaries, family validation, independent lift instances and rigid UV mapping.
The source guard is a development regression check, not a replacement for review:
new provider families must extend it as part of their registration.

## Powered salvage barge and lifting tray

`VehicleCatalog.salvageBarge` uses the registered cargo hull and the two
existing fire-deck monitors. It has the player control slot and a barge's
mass and three-disc hull. `VehicleCatalog.salvageSled` puts one whole load
on a floating steel tray with orange pontoons. `SalvageSledVehicleModel`
shares one immutable frame and keeps a separate physical body per load.
Both boats and trays go through the standard water pass. Towlines connect
to their physical fittings. The cargo switches to the moving crane on its
pick tick. Test both headings and locations with the
`calumet-bend-salvage` and `calumet-cut-salvage` profile fixtures.
See the [Calumet guide](../gameplay/river-defense.md) for the controls and
the division between model and mission state.

## Floating recovery boom

`sweep-boom` is bounded floating equipment, created by `VehicleCatalog.sweepBoom`.
`SweepBoomVehicleModel` owns its retained rigid geometry, painted material faces,
local mouth/shore footprint and per-instance Body. `FlotsamSweep` owns placement,
debris, capture, spill and scoring rules. The shared tow graph connects its bridle
to the tug. `FlotsamSweepTest` covers continuous width, independent instances and
actual towing; `islands-sweep` is its native profiling/preview fixture.
