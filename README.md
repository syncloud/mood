## Syncloud Mood

A music recommender for Spotify that runs entirely on your Android phone.

Mood learns from the songs you like on Spotify, finds new ones through
ListenBrainz, Deezer and MusicBrainz, listens to a 30 second preview of each
song on the phone and places every song on seven axes: energy, mood,
discovery, sound, vocals, popularity and era. Pick a spot on the cube, or draw
a path on the circle, and it plays the songs that fit in the Spotify app.

There is no Syncloud server and no account with us. The app talks directly to
Spotify, Deezer, MusicBrainz and ListenBrainz, and everything it learns stays on
the phone. See [PRIVACY.md](PRIVACY.md).

### What you need

- An arm64 phone with Android 8.0 or newer.
- The Spotify app, logged in to a Premium account.
- Your own Spotify developer app. Spotify only lets third party apps in through
  a developer app, so every user creates one and is both its developer and its
  only user. The first run walks you through it: create the app, paste its
  client ID, register the Android package and the redirect URIs. Mood logs in
  with PKCE and never needs the client secret.

### How it works

- Library, recently played and top tracks come from the Spotify Web API.
- Candidates come from ListenBrainz similar recordings and similar artists
  and from Deezer related artists. Release years come from MusicBrainz and
  Deezer, popularity from Deezer ranks.
- Each song's Deezer preview is decoded on the phone and analysed with the
  Essentia Discogs-EffNet embedding model and its classification heads
  (ONNX Runtime). Energy, mood, sound and vocals come from those, discovery
  from your own likes and listening, popularity and era from the metadata.
- Playback, likes and skips go through the Spotify App Remote SDK. Picks are
  also written to two private playlists, `Syncloud Mood` and
  `Syncloud Mood Now`.

### Build

Builds run in a container with the Android SDK, never on the phone:

    cd android
    docker build -t mood-android-builder .
    docker run --rm -v "$PWD/..:/src" -w /src/android mood-android-builder sh build.sh

`android/build.sh` downloads the Spotify App Remote AAR and the Essentia
models, checks their sha256, runs the unit tests and builds the APK and the
AAB. `deploy/build-apk.sh` does the same on a remote docker host
(`BUILD_HOST=user@host`) and copies the signed APK back.

The version is a build property, not a value in the source. CI passes the git
tag. Tags are `year.month` or `year.month.patch` and the version code is
`year * 10000 + month * 100 + patch`, so `26.12.1` gives `261201`. Without a
tag the build is `0.01`, which is fine for local work and can never be
published.

Release signing comes from the environment: `ANDROID_STORE_FILE`,
`ANDROID_STORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.
Without them the release build is unsigned.

### CI

[ci.syncloud.org](http://ci.syncloud.org:8080/syncloud/mood) builds every
push and tag and copies `mood-<version>.apk` and `mood-<version>.aab` to
`/home/artifact/repo/mood/<build>`.

Tagging is the only way to release. A tag publishes the APK and the AAB to a
GitHub release and uploads the bundle to the Play internal track, from where
it is promoted in the console. Before uploading, `check play` asks the Play
developer reporting API for crash and ANR anomalies and stops the release if
any are open.

Drone secrets: `KEY_STORE` (base64 keystore), `ANDROID_STORE_PASSWORD`,
`ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `PLAY_SERVICE_ACCOUNT` (base64
service account json), `github_token`, `artifact_host`, `artifact_key`.

### Licence

The app is GPL-3.0, see [LICENSE](LICENSE).

The Essentia models bundled in the APK are made by the Music Technology Group,
Universitat Pompeu Fabra, and licensed under
[CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)
([essentia.upf.edu/models](https://essentia.upf.edu/models.html)). Other
dependencies carry their own licences.

Spotify is a trademark of Spotify AB. Syncloud Mood is not affiliated with or
endorsed by Spotify.
