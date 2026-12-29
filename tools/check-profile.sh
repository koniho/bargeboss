#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/profile-check
find core developer/shared developer/tests -name '*.java' | sort > build/profile-check/sources.txt
echo tests/com/bargeboss/game/ReplayInput.java >> build/profile-check/sources.txt
javac -Xlint:-options --release 8 -d build/profile-check @build/profile-check/sources.txt
# Optional scenario names exercise only those fixtures. The default runs the full suite.
if [ "$#" -gt 0 ]; then
    exec java -cp build/profile-check com.bargeboss.game.ProfileScenarioTest "$@"
fi
java -cp build/profile-check com.bargeboss.game.ShoreCacheWorkingSetTest
java -cp build/profile-check com.bargeboss.game.ProfileScenarioTest
