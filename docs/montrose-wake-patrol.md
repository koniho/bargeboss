# Montrose beach wake patrol

Wake Patrol is a daylight mission. Six speeders run close to the beach, throwing
large wakes past waving beachgoers. Bump a speeder to stop its engine, lasso it,
then tow it slowly into the blue handover ring beside the breakwater lighthouse.
The police crew moves each boat into one of six permanent slots inside the open
buoy pen. All six captures finish the mission. The next squall mission uses dusk.

The lighthouse at the hooked breakwater sits fully on the concrete surface.
Both harbor inlet lights are inset from their pier ends so their foundations
remain supported. Light anchors follow the same structure roots.

The briefing is authored in `assets/dialogue/dialogue.json` under
`montrose.wake_patrol`. Its one acknowledgement retains mission progression.
Regenerate the Java export with `python3 tools/dialogue_catalog.py` after editing.

Developer fixtures: `montrose-wake-beach` and `montrose-wake-pen`. Desktop review:

```sh
mkdir -p build/wake-review
rg --files core desktop tests -g '*.java' > build/wake-review/sources.txt
javac --release 8 -d build/wake-review @build/wake-review/sources.txt \
  developer/shared/com/bargeboss/game/ProfileScenario.java \
  tools/MontroseReview.java tools/WakePatrolReview.java
java -Djava.awt.headless=true -cp build/wake-review com.bargeboss.game.WakePatrolReview
```

The review exports the real shared renderer: chase, empty/full pen, and each
lighthouse foundation. Run `./check.sh` and the Montrose
`ShoreOcclusionPixelTest` before shipping changes to these placements.
