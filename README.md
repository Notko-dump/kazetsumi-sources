<div align="center">
  <img src="docs/assets/app_icon.png" width="100" alt="Kazetsumi logo" />
  <h1>Kazetsumi sources</h1>

  <p>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-blue.svg?style=for-the-badge" alt="License: Apache 2.0"></a>
    <a href="https://github.com/Notko-dump/kazetsumi-sources/releases"><img src="https://img.shields.io/github/v/release/Notko-dump/kazetsumi-sources?style=for-the-badge&color=7CC4FF" alt="Latest pack"></a>
    <a href="https://github.com/Notko-dump/kazetsumi-sources/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Notko-dump/kazetsumi-sources/ci.yml?style=for-the-badge&label=CI" alt="CI"></a>
    <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84.svg?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+"></a>
  </p>
</div>

The source pack for Kazetsumi, an Android manga
downloader built on gallery-dl. The app itself ships no sites; this pack adds native browsing
(popular, latest, search, genre and status filters, details, chapter lists) and the browser's
site lists. Downloads always go through gallery-dl.

Sources in this pack: MangaDex, Weeb Central, Rawkuma.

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

A maintainer can also build a signed pack locally with `tools/build-pack.sh`; it reads the
private key from `KAZETSUMI_PACK_KEY`, a file kept outside the repository and never committed.

## Compatibility

- A pack works with every app whose supported API range (`MIN_SOURCE_API_VERSION..SOURCE_API_VERSION`)
  includes the pack's `SOURCE_API_VERSION`.
- Additive changes to `source-api` (such as new optional fields with binary-compatible constructors)
  raise `SOURCE_API_VERSION` while keeping `MIN_SOURCE_API_VERSION` unchanged, so older packs keep
  working after an app update and older apps keep their installed pack instead of crashing on a
  newer one.
- Breaking changes raise both `MIN_SOURCE_API_VERSION` and `SOURCE_API_VERSION`.
- The pack uses Kotlin, OkHttp, Okio and Gson from the app. When the app raises one of those
  versions, build and release a pack against the same versions.

See [CONTRIBUTING.md](CONTRIBUTING.md) to add a site.

## Licence

Apache License 2.0, see [LICENSE](LICENSE).
