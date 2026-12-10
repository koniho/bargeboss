# Barge Boss

Use DDDumpling's shared pure-Java architecture. `core/` is the only home for
gameplay, input rules, timing, layout, menus, lettering and scene composition.
Android Vulkan (with automatic Canvas fallback), iOS Metal (with a Core Graphics reference path) via J2ObjC 3.1, and desktop Java2D implement
the same `Painter`. Do not add a second game implementation for any platform.

- Read [the visual style guide](docs/art-direction/style-guide.md) before making or changing any
  visual asset, effect, UI or lighting, and include it in every art generation prompt.
- Default art direction for both Calumet and Montrose is late dusk, close to night,
  unless the user explicitly requests another ambience. Docks should appear almost
  dark; keep shore/scenery subdued and cool, with warm lamps/windows and navigation
  lights supplying localized contrast. Preserve readable vessels, goals and controls.
- Follow [gameplay highlight guidelines](docs/art-direction/gameplay-highlights.md) for
  arcade guidance: open target centers, breathing chevrons, continuous progress rings
  and brief success sparkles. Keep vessel silhouettes readable.
- Follow [industrial UI styling](docs/art-direction/industrial-ui.md): navy plates,
  cream text, gold actions and restrained red edges derived from the approved
  wordmark. Preserve technical control geometry, semantic colors and tutorial space.
- Follow [the dialogue lifecycle contract](docs/dialogue/lifecycle.md) and
  [event authoring guide](docs/dialogue/authoring.md) for radio changes. Author
  supported text/events in `assets/dialogue/dialogue.json`, regenerate the shared
  Java export, and keep mission-owned choice indices stable. Use prompt ownership
  tokens for new controllers and capture outgoing text at the radio event source;
  never reuse a previous dialogue selection for an unrelated transmission.
- Push completed, checked development increments as work progresses; do not hold
  unrelated completed changes until a large batch is finished.
- Geographic levels implement `SurveyLevel` (geometry, bounds, markers, bridges, landmarks
  with screen boxes, lights, ground palette) and draw through `SurveyLevelView`; shared code
  dispatches through `Game.level()`. Never add `calumetStage()`-style checks to shared
  rendering/geography; `LevelContractTest` enforces the allowlist. Add `<key>-...` profiling
  fixtures for every new level.
- All new or revised vehicles must register a stable entry in `VehicleCatalog`.
  Levels, missions and NPC spawners obtain vehicle models through catalog factories;
  never construct model providers directly or copy a level's vehicle implementation.
  Keep geometry/materials/anchors in registered providers and placement, routes and
  mission rules in the level. Name new vehicle providers `*VehicleModel` or
  `*BoatModel` so `VehicleCatalogTest` can require registration. Add the factory
  boundary check and a preview/profiling fixture when adding a new provider family.
  Follow [the catalog contract](docs/npcs/vehicle-catalog.md), including restrained
  model-local wear, bounded preparation and per-instance animation state.
- Water and watercraft are one shared system on every stage. Waves, swell, wakes, foam,
  splashes, heave, buoyancy, wave push, drift and rope/water contact behave identically
  everywhere; never gate them on a stage, level, mission or challenge
  (`montroseStage()`, `arenaStage()`, `challengeId==…`). Stages supply data only:
  water geometry, exposure/shelter, weather and wave parameters, entering only through
  `SeaWaves` (waves) and `StageWater` (shore clearance, tow slack, surface clips and
  mission rules such as which hulls may be towed or damaged). Every active watercraft goes through
  `WaterSurface.floatBoats`; register new spawners there, not in a level's own loop.
  The title screen is a scene, not an exception: its convoy floats on `Game.titleWater`
  through `floatCraft`, in a moving frame (`carry`), drawn through its perspective painter.
  To make one stage look or feel different, change its data, not the shared code. When
  a feature built for one stage proves useful, generalize it and every consumer in the
  same change, accepting and documenting replay-hash changes rather than gating to
  avoid them. `WaterUnificationTest` fails on any stage, mission or title-mode gate in the shared water code.
- Keep platform APIs out of `core/`. Native hosts own event transport, safe-area
  bounds, bitmap decoding/caching and drawing primitives only. All hosts use `Viewport`, the shared pointer router and `Game.advance`.
  Native haptic adapters consume shared semantic events; they never alter gameplay.
- Use a responsive landscape canvas with a 960x600 reference size. Fill the available
  display using per-game Layout and RiverCamera; never stretch sprites or change physics based on screen size/frame rate.
- Keep stage-aware camera behavior in shared Java: close views for local work,
  wider canal/bridge transit views, and eased docking zoom near a loaded berth.
  Freeze projection during lasso aiming/flight and preserve screen-space drag
  anchors during camera movement. Use paired forward/inverse transforms for input.
- Follow [the drawing-order contract](docs/rendering/drawing-order.md) for depth,
  height, orientation, solid-shore cutouts, rope spans and building-only fades.
  A cap stroke is not a land surface: production hull/cargo pixels must not show
  through foreground ground. Maintain clip support on all three native painters
  and coordinate wrappers; run the all-heading shoreline pixel regression.
- Follow [the watercraft material contract](docs/art-studies/watercraft-material-contract.md)
  for every new or revised watercraft, including NPCs and livery variants. Geometry,
  registered material maps and anchors are required; preserve accepted art quality
  and validate native lighting/performance before replacing production artwork.
- Follow [the cargo authoring contract](docs/art-studies/cargo-authoring-contract.md)
  for every cargo addition or revision: shared hold geometry/perspective, 64 real
  poses for new/revised barges and their cargo (legacy accepted art remains 32 until validated), registered whole-load layers, foreground-coaming occlusion, explicit
  effect metadata and fresh shadow/surface-light derivatives. Run its asset
  checks and review actual hull composites; unique pixels do not prove correct angles.
- Mirror cargo only when that specific load is verified port/starboard symmetric,
  including its arrangement and visible details. Hull symmetry never authorizes
  cargo mirroring; unverified loads require independently authored opposite views.
- Do not promote geometric blockouts or pose guides as final watercraft color art.
  The user rejected the primitive 64-pose barge/cargo export on 2026-11-21.
  Preserve accepted painted style in gameplay and the title convoy; extra
  headings are not a reason to downgrade the artwork.
- Keep sprite atlas selection, frame indices, pivots and animation rules in
  shared Java. Native hosts decode the same PNGs and execute `Painter.sprite` / `Painter.spriteBlend`;
  they must not infer gameplay phases or select different artwork.
- Scenery that changes orientation (bridge leaves, booms and similar machinery)
  must be authored as rigid parts in a shared skeleton or 3-D model. Rotate parts
  about mechanical pivots before projection; do not rotate a painted isometric
  bitmap. Parent light/smoke anchors to their rigid parts, with stable IDs and
  local XYZ/normals, so effects follow the same transformation. Match the concept
  and shared camera, and review closed, moving and open/working states.
- Live 3-D scenery must use continuous rigid transforms from the shared animation
  phase on every simulation update. Cache geometry/topology, not a small table of
  poses; the 32-heading sprite rule never limits live machinery animation. Lights,
  smoke anchors, normals and shadows use the same exact transform. Follow
  [continuous machinery rules](docs/rendering/live-3d-scenery.md), validate every
  travel tick/reversal and profile the full moving scene on device.
- Follow [performance development rules](docs/performance/development-rules.md)
  when adding levels, assets, effects, caches or renderer primitives. Keep runtime
  textures frame-sized, caches bounded, and expensive raster preparation out of
  active draws. One cache build per frame is not a time budget. Preserve drawing
  order and anchors; verify end-to-end frame intervals and native pixels rather
  than assuming fewer draw calls are faster. Record evidence and unresolved causes.
- Fixed 60 Hz steps, ordered cargo slots and `StrictMath` keep replays repeatable.
  Rendering must not mutate gameplay or use wall-clock time/randomness.
- `./check.sh` checks rules and bounded play. `./preview.sh` exports the actual
  shared renderer. Review affected frames for visual changes.
- `./ios/scripts/parity.sh` compares translated native and JVM state/drawing traces.
  All shared Java sources are discovered automatically by every build script.
- Keep build artifacts, preview exports, credentials, signing keys and generated
  Objective-C untracked. Production PNG atlases in `assets/sprites/` are source
  assets; track them with their generation prompts in `docs/art-prompts/`.
- Keep production assets in `assets/`, reproducible source models, generators,
  prompts, registration/effect metadata, provenance, and design decisions in Git.
  Retain approved visual references and one small representative preview of an
  accepted design. Rejected-approach notes are useful; full rejected export sets
  and every intermediate design revision are not required permanent source.
- Put regenerated turntables, material-map exports, contact sheets, preview videos,
  and superseded review candidates under ignored `out/` or `build/`. Do not commit
  large review exports to `docs/art-studies/`. Move generator inputs out of review
  directories into documented source locations before deleting them; never remove
  a production asset, unique approved reference, source texture, or tool dependency
  merely because it lives under an art-study path. Preserve relevant licenses.
- Before adding binary assets, check their sizes and reuse existing canonical
  files rather than copying them into studies. Link design notes to source inputs,
  generation commands and a compact accepted preview. Keep disposable phone review
  copies separate from the retained canonical source/reference.
- Repository-history cleanup requires an exact reviewed path list, a verified
  backup, an isolated rewrite rehearsal with measured size savings, protected-file
  checks, and coordination with all active branches/developers. Get explicit
  approval before force-pushing rewritten shared history. Never prune the original
  backup or rewrite the live working checkout as part of a rehearsal.
- When creating concept images or sprite sheets for user review on the development
  phone, also copy them to `/storage/emulated/0/Pictures/BargeBoss` with descriptive versioned
  names (for example `BargeBoss-tug-v5-design.png`) and register them with Android
  MediaStore (media scan) so Google Photos can find the BargeBoss device folder.
  Verify the MediaStore entry; do not enable cloud backup without user instruction.
  Keep accepted canonical references/source inputs in the repository and disposable
  review exports in ignored `out/`; do not leave the only accepted source in Downloads
  or the imagegen cache.
- Preserve unrelated work. Do not modify the sibling DDDumpling repository.
- When the user refers to a screenshot, check the phone's photos directory first:
  `/storage/emulated/0/Pictures/Screenshots` (newest files first), then
  `/storage/emulated/0/DCIM/Screenshots` if needed. Do not assume it must be attached
  to the conversation. Inspect the relevant image before diagnosing the report.
- Report native/device validation limits. Shared logic does not prove identical
  antialiasing, touch latency, safe areas or lifecycle behavior on real devices.

After each completed development round, run the relevant checks, build the Android
APK and install it on the connected development phone, then launch it. The user
has requested this as the ongoing workflow. Reuse the existing debug signing key
and authorized Shizuku/rish installation path when adb is unavailable.

During device development and profiling, keep the phone awake with
`./tools/phone-awake.sh on` and restore its previous display timeout with
`./tools/phone-awake.sh off` when the work is finished. The user requested this
as an ongoing workflow. Profiling scripts manage their own awake scope when a
development round has not already opened one. Never change keyguard security.
