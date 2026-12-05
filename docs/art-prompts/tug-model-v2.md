# Controlled tug finish v2

User direction: reproduce the stepped chimney, narrowed pilothouse base and
oversized bow fenders from the painted tug, then add a similar textured finish.
Move the pilothouse toward the bow for a clearer directional silhouette while
preserving the painted cabin proportions.

Visual reference: `docs/art-studies/tug-isometric-v5-design.png` and accepted
`assets/sprites/tug-isometric-v5-32.png`. These guide appearance only. Model
geometry and shared projection determine all 64 views and attachment points.

This pass uses deterministic Java model/material authoring, not a new imagegen
request. Existing generated texture sources are
`docs/art-studies/barge-model-v1/painted-steel.png` and
`docs/art-studies/barge-model-v4/weathered-steel.png`; their original prompts
remain with those studies. New object-space material details are authored in
`tools/materials/TugPaintFinish.java`.

Targets: worn red/cream paint; orange roof with irregular edge chips; charcoal
steel with restrained rust streaks and plate seams; soot-dark stack; scuffed
rubber fenders; readable glass and clean semantic lamps. Avoid broad rust damage,
heavy pixel noise, embedded lamp glow, camera-dependent texture swimming or
paint-derived geometry normals. Keep light/cleat IDs stable; cabin lights move with their geometry and hull
fixtures retain their positions.

Rebuild: compile `tools/materials/*.java` with the existing material-check script,
then run `com.bargeboss.game.TugModelStudy`. Outputs go to
`docs/art-studies/tug-model-v2`; frame-sized four-band packs go under build only.
