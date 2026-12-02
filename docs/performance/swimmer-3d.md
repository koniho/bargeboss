# Montrose continuous 3-D swimmers — 2026-11-22

`SwimmerModel` replaces the mission's sprite frame selection with a shared Java
3-D upper-body skeleton: tapered/octagonal torso, head and cap, shoulder/elbow
segments, four skin palettes and two readable swim colors. All twenty swimmers
have independent deterministic animation phases. Waiting swimmers tread and wave;
secured swimmers lower their arms toward the orange rescue ring over 30 ticks,
then continue bobbing, turning slightly and treading. There is no frozen idle pose.

The model intentionally stays on the existing rescue anchor. Small visual bobbing
and limb motion do not move hit targets or alter buoy range, collision radius,
scoring, mission completion or the surveyed safe-water placements. No gameplay
state is updated by rendering. Animation uses `visualTicks` and `StrictMath`.

Each rescue owns one scratch model, reused serially for visible swimmers. Eighty
bounded face slots hold projection, clip and sorting buffers (about 8 KiB raw array
payload); there is no atlas decode, runtime texture build or pose cache. Rigid
segments are transformed continuously, clipped against z=0, backface culled and
sorted by transformed 3-D depth. Existing actor depth ordering and solid-shore
clips remain in MontroseRescueView. The orange secured ring stays on the water
plane. Water effects add three small primitives per swimmer; existing target cues
remain readable. Submerged limbs are clipped instead of painted over with water.

Validation:

- Existing `MontroseRescueTest`: 77 mission/input/geometry/camera/safety assertions,
  plus 681 existing cruiser-light assertions, pass without changed gameplay.
- `SwimmerModelTest`: 9,600 poses (240 consecutive ticks × 20 swimmers × 2 states)
  all change each tick, remain finite, produce deterministic redraws and leave
  gameplay unchanged. Maximum 32 mesh draw calls per swimmer (640 for all twenty),
  plus three motion-water calls each. View culling occurs before mesh evaluation.
- Warm JVM diagnostic on the development phone: all twenty models to a counting
  painter cost about 0.08–0.20 ms/frame across 1,000 frames. This excludes native draw,
  blending and GPU work; it is not an end-to-end FPS claim.
- `tools/SwimmerReview.java` exports actual DesktopPainter pose details and the
  complete Renderer scene to `out/swimmer-3d-poses.png` and
  `out/swimmer-3d-scene.png`. Reviewed visible distress/secured silhouettes,
  submerged-body cutoff and world-scale placement. Outputs are untracked.

Run after compiling core/desktop/tests and the review tool:

```
java -cp build/swimmer-test com.bargeboss.game.SwimmerModelTest
java -cp build/swimmer-test com.bargeboss.game.MontroseRescueTest
java -Djava.awt.headless=true -cp build/swimmer-test com.bargeboss.game.SwimmerReview
```

Native Android/iOS timing, antialiasing and final device pixels still need combined
integration validation. Root agent owns the Android build/install round. Remove
SWIMMERS from level preparation only once all remaining sprite callers are audited;
the legacy source asset need not be deleted. Future swimmer actions should extend
this skeleton/state input, keeping clipping and effects on the same world anchor.

## Surface lighting follow-up

Swimmer faces now use geometry-derived world normals and face centroids with the
shared day/dawn/dusk/night profile. A bounded set of four nearby marina/vessel
sources is collected once per visible swimmer. `MarinaSurfaceLight` adds colored,
distance-attenuated Lambert lighting to the scene's ambient/sunlit albedo, and is
also used by Montrose's white 3-D mooring floats. Back faces reject incoming light.
No emission or full-body tint is used as a substitute for surface response.

The skeleton's original vertical coordinates are projected-height units; receiver
centroids and normals convert these to physical Z to match the source heights.
Corrected the projection winding test so visible outward faces, including head
and cap tops, are retained. The 9,600 continuous-pose checks still pass; the new
maximum is 49 mesh calls per swimmer. Geometry, animation and hit anchors remain
independent of source positions and time-of-day changes.

`MarinaReceiverTest` covers source color, finite light reach, backface rejection,
ambient grading, deterministic redraws and actual buoy/swimmer mesh lighting from
a nearby tug without geometry changes. Native lit fixtures are
`montrose-moorings-lit` and `montrose-swimmers-lit`; performance/device evidence is
recorded in `optimization.md` after the combined validation round.

## Six-swimmer rescue and stroke splashes, 2026-12-02

The mission now places six swimmers outside the southeast harbor seawall. It starts
at full rainy-night weather. Ring-seeking speed is 24 world units/second and return
speed is 20, twice their previous values. A deterministic steering fan routes
swimmers around the tug; nearby waiting swimmers also move away. Stationary contact
and gentle nudges are safe. Harm requires a moving hull at 14 units/second or more,
a deeper hull overlap, and contact on the leading portion in its direction of travel.

Rescue aim uses a quadratic 18–210 unit range for more control near the barge.
Unreached rings fade over their last second and disappear five seconds after
splashdown, releasing any swimmer still approaching. Occupied rings persist through
return and boarding.

Moving swimmers add two heading-oriented foam stamps and two small lifted droplets,
phased independently with the existing stroke clock. The effect uses the shared
water painter, no particle pool, textures or new caches. Drawing remains deterministic
and does not advance gameplay. The updated pose test covers 2,880 poses and both
idle and swimming water effects: three calls while idle, seven while swimming.
The current maximum observed mesh cost is 45 calls per person.

The `montrose-swimmers` / `montrose-swimmers-lit` fixtures now use the southeast
search area, two boarded survivors and four in the water. Production-rendered pose
and scene exports remain available through `SwimmerReview`.

## Ring landings and visible boarding, 2026-12-02

Ring touchdown draws a 0.6-second water crown and expanding textured ripple at the
original landing coordinate. It reuses each ring's phase/age and existing water
assets; there are no new particles, caches or textures. Rotation is continuous at
touchdown: 0.018 radians/tick in flight, then 0.006 afloat. Pitch/roll are gentler.

Boarding lasts 150 ticks (2.5 seconds). Alternating hands and bent legs climb the
ladder for the first 80%, then the survivor walks to a spaced three-by-two deck
arrangement. Full legs and feet remain visible aboard. Once feet reach deck height,
the passenger joins the rescue-deck composition instead of sorting behind the hull.
The shared model scratch capacity is 112 faces; the pose regression observes a
maximum of 63 visible mesh calls across all five living states (7,200 poses).

The mission sets a wave floor equivalent to the maximum 3x wave control. The
existing full-storm multiplier makes the effective intensity 6x. This does not
change saved settings, honors manual weather override, and clears on weather reset.

`RescueBoardingReview`, included in `preview.sh`, exports actual shared-renderer
climb/deck frames and a ring-touchdown frame. Reviewed outputs are
`out/rescue-boarding.png` and `out/rescue-ring-landing.png` (untracked).

Each arrival also triggers a short mint sparkle burst and a 90-tick raised-arms
cheer with a small body bounce. No points pop-up is drawn. The final survivor's
celebration finishes before the next job removes the rescue barge. Existing score
accounting and rescue credit remain once per survivor; the visual clock is bounded.

## Loading-bay pickup and return, 2026-12-02

The rescue barge starts in Dock N's enlarged yacht-loading bay. During the mission
handoff, the completed yacht stays in that same bay, secured farther inside; the
barge occupies the outer end with a tested clear pickup/return corridor.

Boarding every surviving swimmer starts the return phase. HUD/arrow/chart guidance
switches to Dock N. Completion requires bringing the loaded barge into the marked
loading area and throwing its mooring line to the dock bollard. The real rope must
catch, then secure for 72 ticks; merely entering the area does not finish the job.
The berth checks full-hull clearance, speed, and neighboring craft. Securing retains
the actual alongside pose instead of winching through the yacht or quay. Rescue
mooring never invokes cargo unloading or increments the swimmer count again.

`RescueDockReview` exports actual pickup/return frames with the retained yacht.
The native `montrose-rescue-dock` fixture covers the loaded return phase. Regression
checks use the public lasso gesture, keep offshore/all-aboard from completing, and
sweep the approach corridor against real dock and moored-boat collisions.
