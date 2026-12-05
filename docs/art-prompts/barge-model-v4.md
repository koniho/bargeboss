# Reference-based weathered steel, v4

Built-in imagegen, reference-guided texture generation, opaque background.
Input: user-supplied photo, saved as `../art-studies/barge-model-v4/user-reference.png`.
Output: `../art-studies/barge-model-v4/weathered-steel.png`.
The image supplies material color only; geometry, heading and normals remain authored.

Exact prompt:

Use the attached photograph ONLY as material reference for the battered steel barge sides. Generate a square FLAT ALBEDO TEXTURE, not a boat illustration: aged charcoal gray painted steel with patches of warm reddish brown corrosion, sparse thin orange rust drips running from TOP DOWN, rubbed gray exposed metal, subtle irregular brushed paint patches and broad scuffs. Stylized hand-painted miniature game material, broad readable marks rather than photographic tiny noise. Moderate contrast. Entire image must be one continuous flat texture, no objects, no water, no machinery, no lettering, no borders, no vignette, no directional light, no shadows. No perspective. No drawn panels or rivets; those will come from model geometry. Rust should cover about 25 percent; leave readable dark painted metal between streaks. Suitable for mapping onto an isometric game barge; do not draw a vessel.

The exporter maps texture height downward from the top of each steel band,
mirrors horizontal addressing and clamps vertical addressing. It does not assume
seamless texture edges. Coaming/trim mix retains the prior rusty orange/gold palette.
