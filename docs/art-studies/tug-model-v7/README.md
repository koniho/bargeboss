# Wheelhouse and fitting refinement

The v6 camera is retained (distance 600, elevation 35.264 degrees). The wheelhouse
now has three broad side panes instead of four narrow ones, matching the painted
reference's window rhythm. Window openings are real: a lower sill, lintel and
mullions replace the solid box behind the glass. Modeled interior fittings include
helm wheel, console with two instrument panels, pedestal seat and cabinet.

Glass is a 42% dark teal tint, composited after opaque surfaces in the offline
baker. It is excluded from opaque AO occluders. Interior normals/height and AO
remain attached to the interior, while tint is baked into its albedo; this is a
stylized single-layer material approximation, not physical refraction or a
runtime transmissive shader. Empty sightlines retain partial alpha in every map. The OBJ companion MTL stores
the glazing opacity; its flat palette is a preview, with full finish authored in Java.

Upper and lower rails have middle rails and mounting sockets. Upper rails still
fit the beveled platform; lower segments follow the curved deck. Stepped chimney
diameters increase 20%, including the top opening and smoke outlet radius. The
roof tapers from 33 by 26 to 31 by 24 over its two-unit thickness. All 43 fixture
IDs are retained; only the smoke outlet direction/radius change with that mesh.

64 poses, registered four-map packs, separate alpha-derived shadow masks, OBJ and
anchor tables are offline studies. Production sprites and native rendering remain
unchanged. Native material/performance acceptance is still required for promotion.

Validation: material, perspective interpolation, glass compositing and rail
containment checks pass; 64 unique poses have matching map coverage and clear
crop gutters. All 128 shadow cells retain clear borders. Preview controls and
all headings execute. Reviewed full atlas and cardinal/end comparisons. All
anchor positions are preserved. Shared Android checks/build pass; APK installed
and cold-launched, original display timeout restored. Photos comparison is
MediaStore 18700; local preview opened.
