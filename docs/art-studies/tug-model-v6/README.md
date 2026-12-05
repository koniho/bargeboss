# Subtle perspective camera

Same v5 model and material finish, now projected with a camera 600 model units
from the waterline origin. Near/far waterline ends at an end-on heading scale by
about 1.073 and 0.936 respectively. This is one fixed camera for the entire turn,
not a per-heading shape adjustment. Elevation remains 35.264 degrees and pivot
remains (0.5, 0.72). Orthographic is still the default for all other exporters.

Perspective-correct interpolation preserves object-space textures, height and
occlusion samples. All 43 local fixture anchors are unchanged; their 64 projected
positions use the new camera, as does the preview overlay. Shadows are the same
separate alpha-derived contact/cast approximations, regenerated from this art.
They are not physically projected water-plane shadows.

This is an offline art experiment. Native scene projection, lighting and
performance acceptance remain pending; production painted sprites are unchanged.
