#!/bin/sh
# Termux, Android 11+ and a matching local BARGEBOSS_PROFILE=1 APK with Vulkan.
# Runs as the caller using an offscreen Surface. Never installs or opens an Activity.
set -eu
cd "$(dirname "$0")/.."
mode=${1:-pictures}
case "$mode" in pictures|replay|replay-1x) ;; *) echo 'Usage: ./tools/review-defense-android.sh [pictures|replay|replay-1x]' >&2; exit 2;; esac
sdk=${ANDROID_JAR:-${ANDROID_HOME:-sdk}/platforms/android-36/android.jar}
apk=$PWD/build/bargeboss-debug.apk
classes=$PWD/build/android/classes
libs=$PWD/build/android/vulkan/lib/arm64-v8a
work=$PWD/build/defense-android
output=$PWD/out/river-defense/android
[ -x /system/bin/app_process ] && [ -f "$sdk" ] && [ -f "$classes/com/bargeboss/game/ProfileScenario.class" ] || {
    echo 'Use Termux with ANDROID_JAR and build the profile APK first.' >&2; exit 1;
}
if [ ! -f out/phone-screen-timeout-before.txt ]; then
    if ./tools/phone-awake.sh on; then trap './tools/phone-awake.sh off' 0
    else echo 'Awake control unavailable. Results reflect the current display power state.' >&2; fi
fi
mkdir -p "$work/classes" "$output"
for name in libbargeboss_vulkan.so libc++_shared.so; do
    unzip -p "$apk" "lib/arm64-v8a/$name" | cmp - "$libs/$name"
done
unzip -p "$apk" classes.dex | cmp - build/android/dex/classes.dex
javac --release 8 -Xlint:-options -cp "$sdk:$classes" -d "$work/classes" \
    tools/AndroidDefenseReview.java tests/com/bargeboss/game/DefenseReplay.java
d8 --min-api 30 --lib "$sdk" --classpath "$classes" --output "$work/review.zip" \
    "$work/classes/com/bargeboss/game/AndroidDefenseReview.class" "$work/classes/com/bargeboss/game/DefenseReplay.class"
# Android requires read-only dex. Publish only completed, private copies.
unzip -p "$work/review.zip" classes.dex > "$work/review.tmp"
unzip -p "$apk" classes.dex > "$work/game.tmp"
chmod 444 "$work/review.tmp" "$work/game.tmp"
mv -f "$work/review.tmp" "$work/review.dex"
mv -f "$work/game.tmp" "$work/game.dex"
env -u LD_LIBRARY_PATH -u LD_PRELOAD CLASSPATH="$work/review.dex:$work/game.dex" \
    /system/bin/app_process -Djava.library.path="$libs" /system/bin com.bargeboss.game.AndroidDefenseReview "$apk" "$output" "$mode"
