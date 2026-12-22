#!/bin/sh
set -eu

HOST=${BUILD_HOST:?set BUILD_HOST to user@host of a machine with docker}
WORK=${WORK:-/tmp/mood-android}
KEYSTORE=${KEYSTORE:-/opt/mood/keystore}
APK_NAME=${APK_NAME:-mood.apk}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
OUT=${OUT:-$ROOT/artifact}

mkdir -p "$OUT"
ssh "$HOST" "rm -rf $WORK/src && mkdir -p $WORK/src"
tar -C "$ROOT" --exclude=.gradle --exclude=build --exclude=app/libs --exclude=app/src/main/assets/models -cf - android | ssh "$HOST" "tar -C $WORK/src -xf -"

ssh "$HOST" sh -s "$WORK" "$KEYSTORE" <<'REMOTE'
set -eu
WORK=$1
KEYSTORE=$2
cd "$WORK/src/android"
docker build -q -t mood-android-builder . > /dev/null
docker run --rm \
  -v mood-android-gradle:/root/.gradle \
  -v mood-android-downloads:/downloads \
  -v "$KEYSTORE:/keystore:ro" \
  -v "$WORK/src:/src" \
  -w /src/android \
  -e ANDROID_STORE_FILE=/keystore/mood.jks \
  mood-android-builder sh -c 'ANDROID_STORE_PASSWORD=$(cat /keystore/password) ANDROID_KEY_PASSWORD=$(cat /keystore/password) ANDROID_KEY_ALIAS=$(cat /keystore/alias) sh build.sh'
REMOTE

scp -q "$HOST:$WORK/src/android/app/build/outputs/apk/release/*.apk" "$OUT/$APK_NAME"
ls -l "$OUT/$APK_NAME"
