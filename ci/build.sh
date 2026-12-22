#!/bin/sh -e
ROOT=$(pwd)
VERSION=${DRONE_TAG:-0.01}
export VERSION

if [ -n "${DRONE_TAG:-}" ] && [ -z "${KEY_STORE:-}" ]; then
    echo "tag $DRONE_TAG must be signed but KEY_STORE is not set" >&2
    exit 1
fi

if [ -n "${KEY_STORE:-}" ]; then
    ANDROID_STORE_FILE="$ROOT/release.jks"
    echo "$KEY_STORE" | base64 -d > "$ANDROID_STORE_FILE"
    export ANDROID_STORE_FILE
fi

cd android
DOWNLOADS="$ROOT/.downloads" sh build.sh

cd "$ROOT"
rm -f release.jks
mkdir -p artifact
cp android/app/build/outputs/apk/release/*.apk "artifact/mood-$VERSION.apk"
cp android/app/build/outputs/bundle/release/*.aab "artifact/mood-$VERSION.aab"
ls -la artifact
