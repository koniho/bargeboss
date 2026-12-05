# Barge with shared watercraft perspective

The same rounded v5 geometry and materials now use the tug's subtle perspective:
600-unit camera distance,35.264-degree elevation, fixed(0.5,0.72) waterline pivot.
Near geometry enlarges gently; distant geometry recedes. All64 real poses,
material channels, projected anchors and independent shadow masks are rebuilt.

`WatercraftCamera` is the common default for all model-based watercraft bakes and
anchor export. Tug and future watercraft inherit it; explicit orthographic
comparison remains available. The tug's camera and light occlusion are unchanged.
The older painted fleet is not reprojected or replaced by this authoring change.

Approved after the model-vessel phone trial and merged into main on 2026-12-03. Runtime barge
color frames remain192 square, with96/128 lighting/effect frames. Existing painted
cargo is unchanged. Full fleet material acceptance is still separate.

Validation:64 distinct views have matching four-map coverage and clear crop
borders;128 shadow cells keep clear gutters. All32 barge fixture IDs, XYZ and
radii match v5. Shared-camera bake/interpolation/registration checks pass,
including the existing tug light-visibility freshness check. Reviewed the
multi-angle sheet and actual title convoy with cargo. Full Android checks/build
pass; review image registered in Photos as MediaStore18701.
