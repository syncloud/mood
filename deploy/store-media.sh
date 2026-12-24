#!/bin/sh
set -eu

HOST=${BUILD_HOST:?set BUILD_HOST to user@host of a machine with docker and /dev/kvm}
WORK=${WORK:-/tmp/mood-store-media}
IMAGE=${IMAGE:-eclipse-temurin:21-jdk}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
OUT=${OUT:-$ROOT/artifact/store-media}

mkdir -p "$OUT"
ssh "$HOST" "rm -rf $WORK/src && mkdir -p $WORK/src $WORK/cache"
tar -C "$ROOT" --exclude=.gradle --exclude=build --exclude=app/libs --exclude=app/src/main/assets/models -cf - android ci | ssh "$HOST" "tar -C $WORK/src -xf -"
ssh "$HOST" "docker run --rm --privileged --name mood-store-media -v mood-android-gradle:/root/.gradle -v $WORK/cache:/cache -v $WORK/src:/src -w /src -e MEDIA_CACHE=/cache -e STORE_TESTS='${STORE_TESTS:-}' $IMAGE ci/store-media.sh"
scp -rq "$HOST:$WORK/src/artifact/store-media/." "$OUT/"
ls -l "$OUT"
