# Geometric Thousand Islands scenery

Replaces the painted island ground plates and tree sprites after the user's
November 29 request for a geometric look with models receiving main's lighting.

- IslandTerrain uses fixed XYZ granite cliff/shelf faces, moss surfaces and sparse
  angular ground patches. A convex outline derived from each registered footprint
  removes tiny painted scallops. Rendering and solid-shore masks share mesh vertices.
- IslandTrees uses low-poly pine/cedar crowns and wood trunks, with deterministic
  variation. Near trees have at most 30 source faces, distant trees at most 15;
  terrain meshes remain below 100 source faces. Geometry/BSP preparation is retained
  outside draws, and offscreen props are culled before model rendering.
- All models use ArticulatedModel and SceneryLighting: real face normals, sun/
  ambient grading and existing world-space vessel/local light sources. Cottages
  and continuous lift bridges retain their already-geometric implementations.
- The 3 MiB painted woodland/ground texture family is no longer in island level
  preparation. Existing ripple stamps, water geometry, gameplay and collision
  circles remain unchanged.

Actual renderer views: compile/run tools/IslandGeometryReview.java alongside core,
 desktop, developer/shared and tests/com/bargeboss/game/ReplayInput.java. It exports
 cottage, channel and lift scenes to out/island-geometry. Native profiling uses
 islands-cottage-study, islands-channel-study and islands-lift-study fixtures.

## November 30: restrained natural surface texture

Ground now carries 18 small irregular grass/lichen marks per island rather than
three broad patches. Every third granite shelf face has a muted mineral streak
following the slope. Near evergreen crowns carry one tapered branch tuft per
tier; distant crowns omit those marks. Texture is opaque model geometry with
shared lighting, authored once, with no new images, shaders or runtime noise.
The existing 30/15 tree and sub-100 terrain face budgets still apply. Outer land
vertices, solid-shore masks and gameplay remain unchanged.
