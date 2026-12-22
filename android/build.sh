#!/bin/sh
set -eu

AAR=app/libs/spotify-app-remote-release-0.8.0.aar
AAR_URL=https://github.com/spotify/android-sdk/releases/download/v0.8.0-appremote_v2.1.0-auth/spotify-app-remote-release-0.8.0.aar
AAR_SHA256=b5a6dd880eaf01f63a871cba9ef7af77c341f8a94ffc8fdf2e9021f9a9d4c198
VERSION=${VERSION:-0.01}
MODELS=app/src/main/assets/models
MODEL_URL=https://essentia.upf.edu/models
DOWNLOADS=${DOWNLOADS:-/downloads}

fetch() {
  cached="$DOWNLOADS/$3"
  mkdir -p "$DOWNLOADS" "$(dirname "$1")"
  if [ ! -f "$cached" ]; then
    curl -fsSL --retry 5 --retry-all-errors --retry-delay 5 -o "$cached.part" "$2"
    mv "$cached.part" "$cached"
  fi
  if ! echo "$3  $cached" | sha256sum -c --status -; then
    rm -f "$cached"
    echo "$1: checksum mismatch" >&2
    exit 1
  fi
  cp "$cached" "$1"
}

fetch_head() {
  fetch "$MODELS/$1-discogs-effnet-1.onnx" "$MODEL_URL/classification-heads/$1/$1-discogs-effnet-1.onnx" "$2"
  fetch "$MODELS/$1-discogs-effnet-1.json" "$MODEL_URL/classification-heads/$1/$1-discogs-effnet-1.json" "$3"
}

fetch "$AAR" "$AAR_URL" "$AAR_SHA256"
fetch "$MODELS/discogs-effnet-bsdynamic-1.onnx" "$MODEL_URL/feature-extractors/discogs-effnet/discogs-effnet-bsdynamic-1.onnx" a280825b334797cf677939db8cd5762c0392aedd0ca6415dbc1cd083f045e43c
fetch_head mood_relaxed 8ba6515a1e5943a72b3b475e3a25fc7a2ff04142c3eaa6aa0716fca371efdfff 86c0fe1c2c6d49bf08537bc2d3a602204feaede011ed119c1fc6c36270f60e6a
fetch_head mood_aggressive de36550b5d1660791ad732ed6de6ebfdc3e65dcf50b928b2578ddf103dbfb400 81773e95d78db1b93283d73b2d06344d1ff79685b57d9428a40d47fdfcf537b8
fetch_head mood_happy 0ca322819ef137b4b87e9866bffe7370a630e6f1165184ec106326cef6f81e06 ed4601bc396b23367d29cf45aa327366cdfdbd3e2baeb7a3f7893237f1ffd9e6
fetch_head mood_sad 1a50d11c23181bdfdeabc7d6032a2dad829dfc19c3776d2ee57ef1724cb08805 7f2c00099ad8255af33e43ab77d1ac2c86a1dd9f46d3e5ea2a9a52246f5033d9
fetch_head danceability 9ce9b8c44f1dd5df5ffc124e5d41d67acf254232c1b90c7e057e079ab7cead73 589e61dc05f0d7935be4b5fa7ab4341e5dc7cfecc6898f83503558564790cd75
fetch_head mood_acoustic 56b02abf772b9c1cf528e4d6521d6e09515cedccce47895ee5de8de33fbdf848 45f61055d1d87d5e7f8a413b06b57eca20c3af1a23cf8912e0d916422e5207e1
fetch_head mood_electronic 4cc09140d5b078cf39e55975a23cba813e6bd4014092b78e8c415fa32a382149 150c21220b7f383868b60e495163498dbabfc4f73d4d1804f525ef352f2897b9
fetch_head voice_instrumental 20155e4c439714b0c45c08644b73c8e12d9dccb173bd4ab9934bf1e5aee837ca 43ac2c3b055dfaed20f6232e0f10636c287f1c5a6e5bd02c5585860031964c8f

./gradlew --no-daemon --console=plain -Pversion="$VERSION" testReleaseUnitTest assembleRelease bundleRelease

APK=$(ls app/build/outputs/apk/release/*.apk)
TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)
if [ -n "${ANDROID_STORE_FILE:-}" ]; then
  "$TOOLS/apksigner" verify --print-certs "$APK"
fi
"$TOOLS/aapt2" dump badging "$APK" | head -n 1
