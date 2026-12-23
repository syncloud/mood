#!/bin/sh
set -eu

VERSION=${VERSION:-0.01}

sh fetch.sh

./gradlew --no-daemon --console=plain -Pversion="$VERSION" :catalogue:test testReleaseUnitTest assembleRelease bundleRelease

APK=$(ls app/build/outputs/apk/release/*.apk)
TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)
if [ -n "${ANDROID_STORE_FILE:-}" ]; then
  "$TOOLS/apksigner" verify --print-certs "$APK"
fi
"$TOOLS/aapt2" dump badging "$APK" | head -n 1
