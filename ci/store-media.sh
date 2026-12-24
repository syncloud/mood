#!/bin/sh -e
ROOT=$(pwd)
OUT="$ROOT/artifact/store-media"
CACHE=${MEDIA_CACHE:-$ROOT/.emulator}
TOOLS_URL=https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
EMULATOR_BUILD=12038310
EMULATOR_URL=https://dl.google.com/android/repository/emulator-linux_x64-$EMULATOR_BUILD.zip
EMULATOR="$CACHE/emulator-$EMULATOR_BUILD/emulator/emulator"
IMAGE="system-images;android-35;default;x86_64"
APP=org.syncloud.mood
DEVICE_OUT=/data/local/tmp/store-media
TESTS=${STORE_TESTS:-StoreWalkTest}
ANDROID_HOME="$CACHE/sdk"
ANDROID_SDK_ROOT="$ANDROID_HOME"
ANDROID_AVD_HOME="$CACHE/avd"
ANDROID_EMULATOR_HOME="$CACHE"
ANDROID_BUILD_TOOLS=36.0.0
export ANDROID_HOME ANDROID_SDK_ROOT ANDROID_AVD_HOME ANDROID_EMULATOR_HOME ANDROID_BUILD_TOOLS
SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
DEBIAN_FRONTEND=noninteractive
export DEBIAN_FRONTEND
ADB="$ANDROID_HOME/platform-tools/adb"

apt-get update -qq > /dev/null
apt-get install -y -qq --no-install-recommends curl unzip libpulse0 > /dev/null
mkdir -p "$OUT" "$ANDROID_AVD_HOME"
if [ ! -x "$SDKMANAGER" ]; then
    rm -rf "$ANDROID_HOME/cmdline-tools"
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    curl -fsSL --retry 5 -o "$CACHE/tools.zip" "$TOOLS_URL"
    unzip -q "$CACHE/tools.zip" -d "$ANDROID_HOME/cmdline-tools"
    mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
    rm "$CACHE/tools.zip"
fi
if [ ! -x "$EMULATOR" ]; then
    rm -rf "$CACHE/emulator-$EMULATOR_BUILD"
    curl -fsSL --retry 5 -o "$CACHE/emulator.zip" "$EMULATOR_URL"
    unzip -q "$CACHE/emulator.zip" -d "$CACHE/emulator-$EMULATOR_BUILD"
    rm "$CACHE/emulator.zip"
fi
yes | "$SDKMANAGER" --licenses > /dev/null
"$SDKMANAGER" --install platform-tools "platforms;android-36" "build-tools;$ANDROID_BUILD_TOOLS" "$IMAGE" > /dev/null

cd "$ROOT/android"
DOWNLOADS="$CACHE/downloads" sh fetch.sh
./gradlew --no-daemon --console=plain :catalogue:test assembleDebug assembleDebugAndroidTest
cd "$ROOT"

echo no | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd --force --name store --package "$IMAGE" --device pixel > /dev/null
"$EMULATOR" -avd store -no-window -no-audio -no-boot-anim -no-snapshot -wipe-data -no-metrics \
    -gpu swiftshader_indirect -memory 2048 -cores 4 -partition-size 6144 < /dev/null > "$OUT/emulator.log" 2>&1 &
trap '"$ADB" emu kill > /dev/null 2>&1 || true' EXIT

"$ADB" wait-for-device
until [ "$("$ADB" shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
"$ADB" shell wm size
"$ADB" shell grep MemTotal /proc/meminfo
"$ADB" logcat -v time > "$OUT/logcat.txt" 2>&1 &
"$ADB" install -r android/app/build/outputs/apk/debug/app-debug.apk
"$ADB" install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
FAILED=""
for TEST in $TESTS; do
    "$ADB" shell pm clear $APP > /dev/null
    "$ADB" shell am instrument -w -r -e class $APP.store.$TEST $APP.test/$APP.store.StoreRunner | tee "$OUT/$TEST.txt"
    "$ADB" pull "$DEVICE_OUT/." "$OUT/"
    grep -q "^OK (1 test)" "$OUT/$TEST.txt" || FAILED="$FAILED $TEST"
done
ls -la "$OUT"
[ -z "$FAILED" ] || { echo "failed:$FAILED" >&2; exit 1; }
