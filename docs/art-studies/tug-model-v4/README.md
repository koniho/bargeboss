# Rounded hull, bulwarks and tapered cabin v4

The current hero tug stays distinct from the separate longer reference tug.
This revision follows the painted hero's raised hull sides and tapered bridge.
The full cabin/base/chimney assembly keeps its established forward translation.

- Deck floor remains at source Z9.7. A real hollow bulwark rises to Z13.3, with a
  dark inner wall and orange cap. It is open over the working deck, not a slab.
- Nine hull-section rings shape the round bilge and fuller sides, easing inward
  toward the rim. Surface normals retain the section's vertical component.
- The entire pilothouse, including frames and glass, widens from 82% at Z32 to
  100% at Z45. Roof footprint is reduced from 36x29 to 33x26 source units after profile review;
  the top cabin footprint goes from 32x25 to 30x23 and lower house from 53x28 to
  50x26. Their center positions and forward offset remain fixed. Glazing grows to 8.4 units high, with
  larger panes, matching the prominent window band in the user's detail reference.
- Primary lanterns grow from radius1.3/height2.2 to radius1.8/height2.6. Deck lamps
  rise three source units and get complete stems from the deck, clearing the
  raised rim. Roof work light and cabin wall lights retain their sizes.

`side-profiles.png` compares both side headings of v3, v4 and the accepted painted
v5 sprites at identical hull scale, using registered waterline pivots. No frame
stretching is used to force a match. The companion cardinal sheet checks front
and stern views. The comparison is isometric side-heading artwork, not a claimed
orthographic reconstruction of the painted reference.

All 43 attachment IDs remain. Cleats, tow points, fenders and stack positions are unchanged. Cabin/window
lamps move inward one source unit with their narrower supporting walls. Primary lamp centers/radii follow the enlarged physical
fixtures; their registry checks explicitly cover the revised dimensions. Visibility
is still unverified. All 64 poses, material maps, source OBJ/MTL, projected anchors
and alpha-derived shadow masks are regenerated together.

Sources: `WatercraftModels.java`, `TugModelStudy.java`, `TugPaintFinish.java`,
`TugProfileReview.java` and the hero-tug recipe. No new imagegen was used; tracked
paint/weather textures and authored object-space finish remain from v2/v3.
Production sprites and native caches are unchanged. Native material rendering,
performance and final artwork acceptance remain separate from offline validation.

Validation: all64 distinct poses, matching map coverage, transparent gutters,
2752 projected anchors and all128 shadow-cell gutters pass. Reviewed both side
headings, cardinal views and full shaded atlas. Material checks pass. An app
check failed on concurrent police-mission edits; the untouched committed baseline
passed its shared checks and Android build in isolation. That APK was installed
and launched; the two model review images were copied to the phone and verified
in MediaStore. No native material-rendering equivalence is claimed.
