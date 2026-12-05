# Extra-long corner-maneuvering barge — authoring study

Status: geometry guide and four-view painted candidate only. Not playable or
approved runtime artwork. Existing production barge/cargo remains 32 headings.
The previous painted 64-heading standard barge study also remains unapproved.

## Design

Length 155, beam 35: exactly twice the standard 77.5-unit hull length, unchanged
width, freeboard and fittings. One continuous 139.5 by 24 hold, floor 3.05, rim11.
Eight tire fenders per side plus two stern fenders. Four mooring cleats, one stern
tow fitting, two bow contacts, one cargo origin. No lamps or smoke outlets.

`tools/BargePoseGuide.java --long-hull --64` exports64 genuine rigid rotations
at5.625 degrees using the existing35.264-degree camera. `--proof` selects four
cardinal views, not four adjacent rotations. Both exports check transparent
cell gutters and unobstructed hold floors. Each heading has44 named anchors.
Legacy32/64 guide exports remain byte-identical after this tooling change.

Generated cardinal study: `painted-cardinal-study-v1.png`, built-in imagegen,
2172x724 RGBA. Inputs are the deterministic cardinal guide and accepted production
barge as a material-only reference. Warm rusty steel, worn yellow-orange coaming
and tire treatment follow the accepted hull. The generator changes canvas size
and fitting details; pivots/anchors have NOT been verified against painted pixels.
This is not a production sheet and does not establish64 consistent painted poses.
See `docs/art-prompts/long-barge-v1.md` for the prompt.

## Remaining integration work

- Controlled finished geometry/material source or verified authored full-turn art,
  registered albedo/normal/height/material maps and independent shadow derivatives.
  Do not promote the flat geometry guide or synthesize extra poses by image rotation.
- Shared hull profile with mass/inertia, tow/mooring anchors and unchanged beam.
  Normal hull footprint is77.5x35; long profile is155x35. Reusing the standard
  sprite's uniform size calculation would incorrectly double the beam too.
- Collision coverage: Body currently has three discs, fixed disc-index loops in
  shore/vessel checks, and Physics.collide has a100-unit axis broad-phase cutoff.
  Simply increasing half-length would leave gaps and skip long-tip collisions.
  All contact/touch/shore queries need consistent full-length coverage before use.
- Corner course: Calumet industrial delivery, as selected by the user.
  Provide a feasible wide approach and an observable stern-swing hazard; test
  towing through both bends and docking with public input, not teleported poses.
- Whole-turn lighting/shore occlusion, cargo fit, replay, native pixels and timing
  remain required before the new hull enters normal gameplay.

## Candidate shadow masks

`GenerateShadowMasks --study input.png output.png` exports four near-contact
masks on row1 and four soft-cast masks on row2, using the production128px cells,
alpha threshold64 and Gaussian sigma1.0/3.2. Source543x724 cardinal cells fit
uniformly into72x96 pixels at(28,16), preserving aspect; mask gutters are clear.
A source normalized pivot(u,v) maps to((28+72*u)/128,(16+96*v)/128).
These are alpha-derived candidate shadows, not reconstructed height or approved
waterline registration. Both shadow variants remain separate from painted color.
