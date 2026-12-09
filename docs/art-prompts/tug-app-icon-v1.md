# Painted tug app icon v1

Created 2026-12-09 with the built-in image generation tool for the Android/iOS app
and store listings. Canonical source: `assets/branding/tug-icon-v1.png`.
Reference: accepted painted tug in the bottom row of
`docs/art-studies/tug-model-v7/proof.png`. No gameplay artwork changed.

Prompt: Create one square Barge Boss mobile game icon using the actual short tug:
stout black rubber-fendered hull, red lower cabin, cream windowed wheelhouse,
burnt-orange roof, black smokestack with orange band, gold handrails, warm lamps.
Polished painted game illustration, heroic bow three-quarter view toward lower
left, restrained cream/teal bow wake on midnight navy water. Late dusk, amber
windows, cool rim light. Large centered silhouette with safe margins for app
masks, clear at 48px, simplified small details, no shoreline, buildings, text,
badges, borders, rounded corners or watermark. Opaque full-bleed square.

Regenerate native/store sizes with `swift ios/scripts/generate-icon.swift`.
The existing iOS asset catalog uses default/dark/tinted 1024px images; default
and dark share the dusk artwork, tinted is grayscale. Android density resources
use the same source. Google Play upload image is
`assets/branding/google-play-icon.png` (512px). Review exports belong in
`out/icon-review/`; phone review copy goes in Pictures/BargeBoss.
