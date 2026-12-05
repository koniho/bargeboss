# Controlled tug model study

64 independently projected headings from one detailed model, compared with the
accepted 32-frame painted v5 tug. This is an authoring study, not production art.
The model remains cleaner and more geometric than the painted reference.

Geometry includes rounded hull and roof, framed windows, rails, ladder, stack,
winch and cable, ten torus fenders and mounts, four mooring cleats, utility box,
hatch, radar, horn, vents and lantern housings. Surface paint and wear reuse the
tracked barge-v1 painted-steel and barge-v4 weathered-steel textures; no new image
generation was used. Smooth tire normals and geometry AO follow the barge-v5
pipeline. Source geometry and recipe are documented in models/watercraft.

43 stable attachments include the original tug guide IDs, four mooring cleats,
10 tires and their contact points, tow/stack/bow contacts, and 15 light anchors:
five original primary fixtures, four cabin lamps and six warm lower windows.
Each of 64 headings exports the same IDs with freshly projected registration.
The roof work light keeps its original `light.roof.work` ID. New coordinates
belong to this geometry; they must not be substituted into the painted sprite.

The 256-square cells use pivot (0.5, 0.72), source span 100/0.78 and runtime
world conversion 0.55. Four registered maps: unlit albedo; octahedral normal RG
and height B; roughness R/emission G/reserved B; grayscale geometry AO. Shadows
are separate alpha-derived masks, not physically occluded light shadows.
Frame-sized four-band packs are generated under build only. All 64 decoded
packs would consume 64 MiB; two poses consume 2 MiB before masks/driver copies.
No runtime asset or native renderer changed, and native appearance/performance
of this material format has not been validated. Anchor occlusion, production
integration and final painted-art acceptance remain pending.

Validation: all 64 distinct poses, registered map coverage, transparent gutters,
2,752 attachment records, source ID retention and light/cleat mesh proximity
pass. Reviewed the full rotation atlas and four-angle painted comparison.
Material and shared Android checks pass; checked APK installed and cold-launched.
Comparison copied to the phone's BargeBoss photo folder. Browser automation was
unavailable due to a tool initialization error; the local preview was opened
and its JavaScript checked separately.
