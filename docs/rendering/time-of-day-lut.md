# Time-of-day LUT grade

Every stage and the practice harbor render through this path (`Game.lutActive()`):
a neutral lighting baseline followed by one world-composition color-grade pass.
Only the painted title and its menus keep the discrete dusk `LightingProfile`.
Vulkan, Metal and desktop Java2D grade every frame; the Canvas and Core Graphics
fallbacks keep the preset look unless the developer panel's session-only **LUT GRADE**
switch forces the CPU grade.
The panel's weather/time slider scrubs continuously through dawn, daylight, dusk
and night, and night blends back into dawn at the right end. Mission time-of-day
changes ease the grade over 15 seconds. Saved careers and mission clocks do not change.

`WorldGrade.java` is the canonical reproducible LUT recipe and CPU sampler.
Four 17×17×17 sRGB cubes are packed in a 289×68 RGBA8 texture (76.8 KiB).
R varies inside each B slice, G along rows, and time bands stack vertically.
GPU samplers interpolate R/G bilinearly, B explicitly, then interpolate the
outputs of adjacent time tables. CPU reference paths use the same bytes and
trilinear interpolation, preserving alpha. No native host chooses colors/time.

The opt-in baseline uses neutral sun/ambient colors while retaining geometric
face shading, authored materials, source textures, local lights, shadows and
a fixed reference sun direction. This removes the previous compounded dawn sun/ambient
warm tint. Dawn whites stay near-neutral; dusk warms midtones toward golden-hour amber
while keeping shadows cool, and night darkens the world toward navy.
Bright lamp cores retain energy. The grade ends after world weather, before
screen controls, radio panels and HUD. Navigation lights remain world lighting;
their colors are reviewed with the scene rather than redrawn through foreground
occluders.

Vulkan and Metal copy the completed world into one reusable screen-sized
texture, restart the render pass, grade it, then draw UI. Scratch storage is
bounded by the display extent and resized on surface changes. The LUT is cached;
there is no per-frame LUT generation or texture upload. Canvas, Core Graphics
and Java2D use a logical-resolution offscreen reference implementation. Those
CPU paths are for visual comparison, not a claim of mobile 60 FPS performance.

Fractional grading is implemented; an automatic day/night simulation is not.
Sun direction, shadow length and local lamp strength use one stable neutral
reference profile while LUT mode is active. This avoids jumps and texture-cache
rebuilds as the slider crosses a grade boundary. A production continuous day cycle must interpolate those inputs
as well, without rebuilding all scene textures at every time increment.

Validation: `WorldGradeTest`, `WorldGradePixelTest`, and the six
`montrose-lut-*` fixtures. `tools/WorldGradeReview.java` exports the actual shared
scene and an inspectable LUT to ignored `out/`. Use dawn/day/dusk/night/blend
for the new path and baseline / baseline-night for original dawn / night. Night uses a deeper navy
shadow curve calibrated against the original night scene, with a separate highlight
shoulder to retain lamp cores. Existing source art is retained.

Reference: the [Air section of Roman Erfilov's Norland rendering article](https://hackernoon.com/the-four-elements-and-their-graphic-effects-exploring-shaders-in-a-2d-game).

Shader transport reserves kind/family `60` for world grading. Surface kinds
`50`–`52` belong to Chicago facade materials; keep these dispatch paths separate
in Metal, Vulkan batching, Vulkan pipeline selection and fragment specialization.
