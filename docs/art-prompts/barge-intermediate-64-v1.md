# Existing barge intermediate-heading experiment

Built-in imagegen, transparent-background mode. Eight four-view strips, with
selected corrections, saved under `docs/art-studies/barge-intermediate-64/`.
All candidates are rejected for runtime; see that directory's README.

Each segment i uses `barge-isometric-v1-intermediate-segment-i-pose-guide.png`
as strict geometry and `assets/sprites/barge-isometric-v3-32.png` as material/
identity reference. Angles are i*45+5.625+j*11.25 for j=0..3. Prompts request
four separate views on one transparent row, no labels/water/wakes/smoke/glow/
detached shadows; exact fixed orthographic elevation35.264, length77.5 beam35,
continuous empty hold, four long-side tires each side, two stern tires, four
corner cleats, stern tow fitting, bow chevron and rectangular bow push pads.
Paint must match the accepted worn dark-rust steel/orange-yellow coaming style.
No duplicate or flat-rotated views; geometry reference controls yaw and hardware.

Segment0 explicitly requests half steps between the first five accepted poses.
Segments1–3 reiterate that stern tires must not appear on the bow. Segments4–7
specify the accepted atlas's bottom two rows as the relevant identity reference.

Corrections:
- Segment1: preserve pose/paint/size/cell placement, remove both circular tires
  from every near short BOW face, restore dark steel and small rectangular push
  pads according to the guide; retain long-side tires.
- Segment2: remove the white/gray background/haze/shadows into genuine alpha,
  remove mistaken near-end stern tires/tow rings, replace with bow chevron and
  rectangular pads; preserve the four poses and long-side tires.

These instructions did not produce reliable full-turn geometry. Do not repeat
this as though four cells or silhouette registration guarantees correct yaw.
