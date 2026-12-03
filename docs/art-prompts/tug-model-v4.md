# Hero tug rounded hull and profile matching

User direction: reproduce the painted reference's hull sides rising above the
deck, tapered cabin including the window band, and rounded hull sides. Compare
side profiles and match feature sizes. Detail reference is tracked as
`docs/art-studies/tug-model-v4/taper-reference.png`; accepted full design remains
`docs/art-studies/tug-isometric-v5-design.png` and the accepted v5 32-frame atlas.

This is deterministic 3-D model authoring and material baking, with no new image
generation. Create hollow raised bulwarks with orange cap and dark inner wall,
a rounded bilge-to-rim section, tapered geometry and glazing, and lanterns that
read at the reference's scale. Compare both side headings at a shared hull scale
and registered waterline; do not distort sprites to force agreement. Retain
forward cabin assembly, stepped chimney, oversized bow fenders, fine painted
finish, stable fixture IDs and model-owned projected attachments.
