# Shared natural scenery materials

Montrose and Thousand Islands share three restrained procedural surface textures:

- Grass: broad olive/blue-green mottling and short directional grain.
- Foliage: small irregular leaf/needle grain over the modeled crown lighting.
- Stone: quiet mineral/aggregate variation without concrete slab seams.

Existing concrete keeps its finer aggregate and faint slab joints. All four are
color modulation in stable model/world UVs. The shader kernel lives in
assets/shaders/surface.inc and is shared by Metal, Vulkan and Android Canvas
RuntimeShader/Mesh. No scene reads, clocks, new texture atlases or texture cache
budgets are introduced. Natural surface commands use modes 44–46, distinct from
existing water/shore/light commands. The host only transports shared materials.

Grass is used for Montrose's cached lawns and the islands' ground. Both levels'
near tree crowns use foliage; far tree crowns remain plain lit geometry. Stone
is used for island shelves and Montrose's modeled entrance revetment. Concrete
remains on built surfaces such as buildings and dock structures.

Software/desktop/Core Graphics use a bounded shared reference grain, including
when preparing cached grass. It is an approximation of the procedural shader,
not a claim of pixel-identical noise. Tiny or translucent faces omit reference
grain to avoid subpixel shimmer or accumulating opacity. No more than 121 marks
are considered per face, with face clipping and deterministic material UVs.

Montrose woodland now mixes irregular broadleaf crowns with two conifer
silhouettes, lit with the existing model normals and world-space light sources.
Near trees are bounded at 80 source faces and distant trees at 18. Models/BSPs
are retained; only visible trees draw. Geometric directional shadows replace the
painted canopy shadow. Shadow receivers retain the tree base's sampled height;
these are simple park shadows, not terrain ray tracing.

The park now has eight interior rises with off-center crests and peaks from
22 to 62 world units (previously five, 9–20). The 384 triangles remain in the
existing bounded terrain cache. Grass detail and tree bases follow the same
piecewise-linear height. Trail, service road, beach, buildings and shoreline
remain level. MontroseParkTest checks these constraints.
