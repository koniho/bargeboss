# Rail fitting correction v5

The v4 lower rails used a constant side offset all the way to X +/-39. Those
endpoints sat outside the curved deck. New rail segments follow the available
deck width with a 0.7-unit inset, including post/tube thickness. End posts now
stand on the deck rather than outside the hull. Upper rails move inward, and
rear returns meet their end posts without the previous one-unit gap.

`WatercraftRailCheck` checks every lower and upper railing vertex against its
supporting rounded/beveled deck, including the tube radius. Geometry and all
64 material/shadow derivatives are regenerated. The 43 fixture IDs and their
registration records are unchanged from v4. No hull, cabin or gameplay
configuration changed. Native material validation remains pending; this is
still an offline model study and does not replace production painted sprites.

The supplied report is retained as `reported-rail-overhang.png`. The side-profile
comparison shows v4 versus the corrected model at the same scale; the turntable
covers the full wraparound. Source model and OBJ remain canonical in the repo.

Validation: 2,240 lower and 1,160 upper rail vertices stay within their supporting
decks. All 64 distinct poses pass four-map coverage and crop checks; 128 shadow
cells retain clear gutters. All 2,752 projected anchor records are byte-identical
to v4. Preview controls and all headings execute. Material checks and the Android
build pass; the APK was installed and cold-launched on the development phone.
The comparison is registered in Photos as MediaStore 18698. The preview was
opened locally. Native gameplay artwork remains unchanged.
