# Tug texture and silhouette pass v2

This study follows the accepted painted v5 design: a wide chimney barrel steps
into a narrower upper pipe, the pilothouse pedestal narrows beneath its wider
window band, and two oversized rubber push fenders stand proud of the bow.
The cabin/pilothouse assembly is translated 6 source units toward the bow,
without scaling its dimensions, while the chimney stays aft. Its roof equipment,
windows, lamps, ladder and upper rails receive the same translation. The utility
cabinet moves to the aft deck to keep the forward cabin clear.
The upper chimney retains its angled open lip. These are actual model features,
not painted silhouette patches. The lower barrel radius is 4.3, upper pipe 2.85,
and outlet bore 2.25. Pilothouse footprint grows from 27.5 x 20.5 at its base to
32 x 25 at the windows. Bow pads are 5.2 x 7.2 x 12 before recipe height scaling.

`TugPaintFinish.java` adds local-space paint mottling, subtle panel joints,
cream/red grime, roof-edge chips, rubbed hull seams, soot, deck plate wear,
rubber sidewall rings/tread and restrained glass streaks. It reuses the tracked
barge v1/v4 generated paint/weather textures and layers deterministic authored
material marks. No new generated raster art and no per-frame repainting.
All highlights and lamp glow remain separate from unlit base color. The finish
is still an authored geometric interpretation, not a reproduction of every
painted brushstroke. Geometry normals are not inferred from color.

All 43 attachment IDs remain. The four cleats and hull-mounted lights stay fixed.
Cabin/window lamps, mast and roof work light move forward with their assembly.
The stack outlet keeps its center but has a narrower radius and a revised normal
matching its lip. Both bow contact points move to the enlarged fender faces.
Projected registration, model snapshots, material maps and shadow derivatives
are regenerated at all 64 headings. Anchor visibility remains unverified.

Recipe: `models/watercraft/hero-tug.properties`. Source geometry is in
`tools/materials/WatercraftModels.java`. Run the current `TugModelStudy` exporter
for this version; git preserves the previous exporter and v1 outputs.
The preview uses generated `anchors.js` for the light/cleat overlay.

All export dimensions and four-band encoding remain as v1: 256-pixel cells,
pivot (.5,.72), 100/.78 source span, runtime scale .55. Full64 decoded material
packs would occupy 64 MiB, two poses 2 MiB, before masks and driver storage.
This remains an offline study. Production art and runtime performance are
unchanged; native material rendering and final art acceptance remain pending.

Validation: 64 distinct poses, matching map coverage, clear gutters and 2,752
projected attachment records pass. Reviewed the full rotation and four-angle
painted comparison. Fixture checks verify the exact cabin translation and fixed
hull/cleat registration. Material/shared checks and Android build passed; checked
APK installed and cold-launched. Preview controls and all headings execute in a
headless canvas mock; browser pixel automation remains unavailable.
