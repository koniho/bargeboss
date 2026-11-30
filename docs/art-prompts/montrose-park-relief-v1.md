# Montrose park lawns and gentle relief

Replace the repeating painted lawn diamonds with a cool, subdued grass base,
large irregular olive/blue-green color patches, fine grass marks and sparse
small leaf/grass clusters. Muted worn shoulders follow the walking trail. Keep
the lawn predominantly open and avoid competing with vessels or warm lights.

Five interior rises use 240 retained triangles in total. Their highest points
sit 9–20 world units above the original lawn; two sloped rings taper to the
unchanged flat perimeter. Face normals respond to the selected ambient/sun
profile. Ground detail samples the same piecewise-linear height, and existing
tree/rock bases and shadows use a construction-time height sample. No gameplay,
water, dock, beach, building or shoreline elevation changes.

Relief and texture paint into the existing bounded terrain tiers. There are no
new raster assets, enlarged cache budgets, per-frame terrain meshes, random
state or terrain-height scans during active draws. Broad slope color overlays
retain the underlying grass texture. Existing shared ground-light overlays still
apply; this is cached terrain, not a new dynamic local-light receiver system.

Native caches retain the original tile bounds. Half-unit base overlap prevents
antialias gaps between adjacent lawn tiles. Original water/beach/terrace cuts
remain authoritative. MontroseParkTest verifies continuity, bounded height, dry
interior placement and unchanged trail/shore height. Existing shoreline pixel
checks still apply.

Actual shared renderer previews: compile tools/MontroseParkReview.java with
MontroseReview and the shared desktop renderer; run MontroseParkReview. Outputs:
`out/montrose-park-relief.png` and `out/montrose-park-east.png`.
