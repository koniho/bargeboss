# Selectable tug liveries — December 4, 2026

Requested: choose a tug at startup, richer saturated blues on the long tug, and an always-short instructor with green confined to painted panels rather than ivory surfaces.

These are model-material revisions, not generated-image replacements. Preserve the accepted 64-heading geometry, weathering, glazing, brass, rubber, ivory cabin and registered anchors. Long hull/inner bulwarks/deck use marine blues (#164a86 / #2367a0 / #386683). Short instructor red base and orange roof material identities map to #28744b and #34915d. White material identities are unchanged; there is no runtime RGB tint heuristic.

Reproduce with the existing materials compilation, then `LongHarborTugStudy`, `TugModelStudy --teacher`, and `InstallModelVessels`. The installer also registers the existing short player tug with its own 64-heading hull, 128 shadow frames, 256 directional surface frames and 64 glow frames. All runtime images remain frame-sized. Teacher shares short geometry and effect masks.

Canonical material maps and registration are in `docs/art-studies/long-harbor-tug-v1`, `tug-model-v7` and `short-teacher-tug-v1`. `TugSelectionReview` exports actual title and practice scenes for both choices at standard/wide sizes.
