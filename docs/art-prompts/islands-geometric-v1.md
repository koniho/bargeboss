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
