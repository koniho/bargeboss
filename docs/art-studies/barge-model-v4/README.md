# Reference-based industrial detail v4

The user's working-barge photograph guides materials and small hardware. The
empty game barge retains its existing role, shape and orange/gold palette.
`preview.html` places the model beside the current painted tug and accepted barge; `comparison.png` compares v3, v4 and accepted art.
The tug uses the current 55-unit hull length against the barge’s 77.5 units,
with production TugArt/BargeArt scale and per-heading waterline pivots. All three
turn together; only the model responds to the lighting controls.
The reference photo and generated weathered-steel swatch are saved here; exact
built-in imagegen prompt is `../../art-prompts/barge-model-v4.md`.

New detail:
- Rounded steel pipe rubbing edge around the hull, radius0.48 model units.
- Ten raised weld beads along the hull plating, radius0.09.
- Four yellow capped deck posts on metal footplates, at X=±18, Y=±16.3.
- Gray exposed metal, reddish corrosion patches and downward rust trails;
  lower-hull wet staining, subtle plate variation and chips through yellow paint.
- More subdued gray-brown hold floor. Surface marks remain in model coordinates.

The renderer uses the new image as local-space albedo, plus the prior painted
swatch. Extra broad rust trails keep the wear readable in 256-square frames.
Material variation is not animated and adds no runtime work. Machinery from the
photo has not been added to this empty cargo barge.

Source model now has 7828 polygon faces (v3:7202). All64 poses, geometric normals,
height, material channels and independent contact/soft shadows are regenerated.
Export format, pivot and lighting remain as documented in v2/v3. Alpha-derived
shadows remain water-plane silhouettes, not ray-traced self-shadowing.

Anchors retain the existing28 IDs and add4 `hardware.deck.*` IDs, kind decorative,
role non-interactive-deck-post. All32 IDs share the rigid hull parent. No new
mooring gameplay is implied. Lights=[]; smokestacks=[]. Visibility remains
unverified. Revised hold floor3.965/rim14.3 still require cargo/coaming migration
before runtime replacement; production artwork is unchanged.

Checks: distinct64 poses, registered map coverage, transparent color/shadow
borders, deterministic regeneration and all2048 anchor projections. Existing
material checks and full Android checks/build are run for this increment.
Native material appearance/performance remains unvalidated.

Reproduce after `./check.sh`: run `tools/materials/check.sh`, then invoke
`com.bargeboss.game.BargeModelStudy` with `build/materials:build/check` and
`-Djava.awt.headless=true`. The default study is now v4; v3 is preserved at
commit656b5850. Frame packs are generated in `build/materials/barge-model-v4-frames`.
