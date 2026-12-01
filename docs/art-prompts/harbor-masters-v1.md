# Location harbor masters, v1

Five new radio characters extend the existing cast. Gavin stays at Montrose and
training retains its instructor. Location jobs share their host, rather than
creating a different face for every mission.

| Location | Character | Design |
| --- | --- | --- |
| Calumet River | Mara | Silver curls, burgundy cap, orange harbor vest |
| Indiana Harbor | Otto | Moustache, yellow hardhat, teal steelworker shirt |
| Chicago River | June | Black bob, navy peaked cap, seafoam coat |
| Tag Circuit | Rico | Curly hair, backward orange cap, turquoise race vest |
| Thousand Islands | Nell | Freckles, green knitted cap, binoculars, harbor coat |

Generated with the built-in image tool, using
`assets/sprites/portrait-gavin-dockmaster-v1.png` as the style reference.
Canonical source sheets are in `docs/art-studies/harbor-masters/*-key-v1.png`.
Production sheets are `assets/sprites/portrait-*-harbormaster-v1.png`.

## Shared generation prompt

Create a NEW character [name and design above]. Match the reference's painted
arcade comic portrait style: bold warm black contours, warm cel shading and navy
shadows. Fixed three-quarter view facing RIGHT. Full shoulder bust. Exactly six
equal cells in a regular 3-column, 2-row sheet. Keep identical head angle, scale,
eye level, shoulder baseline and hat/hair silhouette. Only brows, eyes and mouth
change. Reading order: neutral; small speaking mouth; wide speaking mouth; blink;
angry; wince. All pixels outside the contour must be flat pure magenta #FF00FF,
with no magenta in the costume, no text, grid, scenery, gradient or exterior halo.
Separate every bust with background gutters.

Mara's first transparency attempt produced a brown background; its followup
requested replacing only that background with flat magenta. The accepted keyed
sheets, not that discarded attempt, are the reproducible packing inputs.

## Export and animation contract

`tools/PackHarborPortraits.java` removes the key with edge decontamination and
exports 576x384 RGBA sheets (six 192x192 cells), using the same uniform scale and
position for every cell. Upper hat and lower shoulder bands are composited from
neutral with short feathered transitions. Expressions and jaw shapes remain
authored; shoulders cannot jump between frames. No runtime keying or raster work.

All pivots are 0.5,0.5. Source faces right; SpeakerPortrait flips it inward on the
right side of the instruction plate. Neutral/small/wide speech shapes animate on
radio transmission; idle blinks use frame 3. Angry/wince frames 4/5 are authored
for future emotional dialogue and are not randomly included in normal speech.

`HarborMasters` maps locations to characters, and gives each new host a short
nonblocking welcome. `LevelAssets` adds only that location's new host to its
preload manifest. Existing Montrose and tutorial conversation flows remain.

## Review and checks

Run the packer after source changes, then `./check.sh`. `HarborMasterReview`
checks all 30 frames, alpha/key cleanup, pixel-identical shoulder bands, pivots,
location-job routing, scoped preloads, nonblocking welcome visibility, retained
conversation identity and speech/idle frame selection. It exports actual shared
renderer screenshots to `out/harbor-masters/`.

The contact sheet is `docs/art-studies/harbor-masters/harbor-masters-review-v1.png`.
At UI size, strong outlines, distinct headwear and clean alpha edges are more
useful than adding costume detail. Keep all future expression sheets at a single
scale; equal grid cells alone do not guarantee stable portrait registration.
