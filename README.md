# Kazetsumi sources

The source pack for Kazetsumi, an Android manga
downloader built on gallery-dl. The app itself ships no sites; this pack adds native browsing
(popular, latest, search, genre and status filters, details, chapter lists) and the browser's
site lists. Downloads always go through gallery-dl.

Sources in this pack: MangaDex, Weeb Central, Rawkuma (raw Japanese).

## Install

In Kazetsumi: Browse, Install sources (or More, Sources, Check for updates). The app downloads
the newest `.kzs` from this repository's releases, checks its signature and loads it. A site
fix only needs a new pack, not a new app.

## Layout

```
source-api/   the contract the app loads packs through (MangaSource, SourcePack, models)
sources/      the pack: one folder per site, plus Pack.kt (entry point and site lists)
tools/        build-pack.sh: builds dist/kazetsumi-sources-<version>.kzs
PACK_VERSION  version of the next pack
```

A `.kzs` file is a zip with `manifest.json` (version, API version, entry class), `classes.dex`
(the `sources` module) and `signature` (ECDSA P-256 over the manifest and the dex). The app
refuses unsigned packs, packs signed with another key, and packs built for another
`SOURCE_API_VERSION`.

## Build and test

Needs JDK 21 and the Android SDK (platform android-37.0, build-tools 37.0.0).

```sh
./gradlew :source-api:testDebugUnitTest :sources:testDebugUnitTest
tools/build-pack.sh --unsigned          # what CI runs on every pull request
docker build -t kazetsumi-sources . && docker run --rm kazetsumi-sources   # the same in a container
```

## Release

1. Raise `PACK_VERSION` and commit.
2. Push the tag: `git tag -a v1.0.1 -m "What changed" && git push origin v1.0.1`.
3. The Release workflow tests, signs the pack with the `PACK_SIGNING_KEY` secret and publishes
   the `.kzs` and a source zip. Apps pick it up from Check for updates.

A maintainer can also build a signed pack locally with the key in
`~/kazetsumi-sources-private.pem` (`tools/build-pack.sh`), never committed.

## Compatibility

- A pack works with every app that has the same `SOURCE_API_VERSION`.
- Changing anything in `source-api` means raising `SOURCE_API_VERSION` and releasing the app
  and a pack together; older apps then keep their old pack and say a newer app is needed.
- The pack uses Kotlin, OkHttp, Okio and Gson from the app. When the app raises one of those
  versions, build and release a pack against the same versions.

See [CONTRIBUTING.md](CONTRIBUTING.md) to add a site.

## Licence

Apache License 2.0, see [LICENSE](LICENSE).
