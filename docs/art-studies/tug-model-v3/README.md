# Whole cabin assembly forward

Corrects v2: the user requested that the entire cabin/base move forward as one
assembly, preserving the chimney-to-pilothouse spacing. V2 incorrectly left the
chimney aft while translating the cabin. The chimney now receives the same
six-source-unit forward translation as the base, platform, pilothouse, rails,
ladder and attached roof equipment. Their dimensions and relative spacing are
unchanged. Stepped chimney, narrowed pilothouse pedestal, enlarged bow fenders
and fine worn-paint finish remain from v2.

The same source transform moves chimney geometry and its `stack.main` outlet.
Cylindrical normals and soot material masks use the new center. All 43 stable
anchor IDs remain; light and cleat registration is unchanged from v2, and only
the stack's X coordinate changes by +6. Relative to v1, all cabin attachments
including the stack have the same +6 translation. Hull fixtures stay fixed.
The catalog check now covers the chimney translation as well as cabin lamps.

Source: `WatercraftModels.java`, `TugPaintFinish.java`, `TugModelStudy.java` and
`models/watercraft/hero-tug.properties`. Export command and material format are
unchanged from v2; the exporter now writes this version. All 64 maps, shadows,
projected anchors and portable OBJ/MTL snapshot are regenerated together.

This is still an offline model study. Accepted game sprites are unchanged;
native material rendering/performance and final art acceptance remain pending.

Validation: all64 unique poses, matching map coverage, transparent gutters and
2,752 anchor records pass. Only stack.main differs from v2 registration, by +6
on X; all other anchor records are identical. Material/shared checks and Android
build pass. Reviewed the cardinal comparison and full shaded atlas. Preview
controls execute across all headings in the headless canvas mock; native material
rendering remains unvalidated because this study is not integrated into gameplay.
