# Montrose beach wake patrol

Wake Patrol is a daylight mission. Six speeders roam the star docks, long dock rows, inlet and beach, throwing
large wakes past waving beachgoers. Bump a speeder to stop its engine, lasso it,
then tow it slowly into the blue handover ring at the upper-left harbor shoreline.
The police crew moves each boat into one of six permanent slots inside the open
buoy pen aligned along the shore, clear of the moored sailboats. All six captures finish the mission. The next squall mission uses dusk.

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

## Fairway navigation

`WakePatrolRouteData` contains 99 survey-clear pockets and 579 undirected spans.
A 30-unit swept disc clears the racer at every heading, including turn pockets;
the police compound is excluded. The bounded next-hop table is prepared once,
with no geometry scans during normal steering or drawing. Each boat traverses
successive goals with a coprime stride, so it continues across the network rather
than oscillating between two nearby targets. Pursuit chooses another safe leg
only at a junction. Boats brake before turns. A stalled boat tries a currently
visible waypoint, then backs away if no clear waypoint is visible.

The offline authoring tool searches a 25-unit grid, simplifies clear spans and
emits the checked-in graph. Regenerate after changing survey geometry:

```sh
javac --release 8 -cp build/check -d build/check tools/WakeRouteAuthor.java
java -cp build/check com.bargeboss.game.WakeRouteAuthor > out/WakePatrolRouteData.java
cp out/WakePatrolRouteData.java core/com/bargeboss/game/WakePatrolRouteData.java
```

`WakePatrolRoutesTest` checks every span against current geometry, all-pairs
connectivity, ten minutes of actual steering/collision with coverage of all
three regions, pursuit and recovery after a forced stall. The holding crew uses
the open side aisle so incoming boats do not pass through already held boats.
