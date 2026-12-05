# Controlled barge painted material v1

Mode: built-in imagegen, generate texture only, opaque background.
Saved source: `../art-studies/barge-model-v1/painted-steel.png`.
The vessel geometry and all 64 poses are deterministic Java model renders.

Prompt:

Create a square seamless tileable albedo texture for a hand-painted miniature industrial steel barge in a stylized isometric game. Flat straight-on surface only, absolutely no object, no perspective, no lighting direction, no shadows, no raised geometry, no border, no text. Warm muted rusty ochre brown painted steel, broad soft painterly mottling, restrained darker corrosion stains and rubbed faded paint patches. Low contrast, simple broad brushwork, subtle small scratches very sparse. Not photorealistic, not noisy, not grungy to the point of clutter. Uniform diffuse lighting. This texture will be mapped onto fixed 3D geometry; do not draw a boat or rivets or seams.

Output: 1254-square RGB texture. Mirror-addressed in the authoring shader; exact
tiling is not assumed. Material palette, projection and lighting are code-owned.
