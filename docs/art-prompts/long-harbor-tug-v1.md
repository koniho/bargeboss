# Separate long harbor tug study

User request: create a separate model from the supplied two tug photographs,
longer than the current tug. Canonical reference copies:
`docs/art-studies/long-harbor-tug-v1/reference-ocean-tug.png` and
`docs/art-studies/long-harbor-tug-v1/reference-harbor-tug.png`.

This pass is deterministic source-model/material authoring, not image generation.
The 145×40 hull keeps the first reference's low open aft deck, curved raised bow
and working-tug proportion, combined with the second reference's tapered forward
white bridge, paired raked exhausts and restrained red firefighting pipes. Use
navy/charcoal hull, ivory superstructure, rubber bow/side fenders and worn but
readable work equipment. Keep marks in rigid local coordinates. No copied ship
lettering, water/wake, crew, baked glow or camera-facing paint patches.

Render 64 real rotations with shared Barge Boss material/camera contracts; keep
the hero separate. Compare hulls at the same world scale, not equal screen size.
Retain stable model-owned light/stack/cleat/tow/fender/contact registrations.
Existing generated paint maps are reused from barge-model-v1 and barge-model-v4;
their original prompts remain recorded with those studies.

2026-12-03 runtime experiment: user requested a separate branch using this longer
tug as the player, installed in the simulator. Rebuilt with the common subtle
perspective camera, exported frame-sized runtime color/effects, and registered
twin exhausts, roof spotlight and geometry-occluded bridge lamps. User then
requested no frame blending for any 64-pose watercraft; shared rendering now
selects a single nearest pose across the hull and registered derivatives.
