# Adding or fixing a site

## Before you start

- gallery-dl must download the site's chapters: every chapter URL a source returns is handed to
  gallery-dl. Check with `gallery-dl -g <chapter url>`.
- The site must open without a Cloudflare check on its listing and search pages; sources run
  plain HTTP requests, not a browser.
- Prefer a site's JSON API (or WordPress REST API) over its HTML; HTML breaks more often.

## A new source

1. Make a folder `sources/src/main/java/com/kazetsumi/sources/<site>/` with:
   - `<Site>Source.kt` implementing `MangaSource` (browse, filters, details, chapters). Calls
     block; the app runs them off the main thread. Throw `IOException` with a readable
     message on any failure.
   - `<Site>Parser.kt`: every HTML pattern or JSON shape in one object, nothing else.
   - JSON models, if any, as plain data classes read with Gson.
2. Add unit tests in `sources/src/test/java/com/kazetsumi/sources/<site>/` on markup trimmed
   to the shape the site serves (made-up titles, no copied text).
3. Add the source to `Pack.sources` in `Pack.kt`. Its `key` is stored in users' libraries, so
   never change it later.
4. Hide adult content unless `BrowseFilters.showAdult` is on, and never offer tags such as
   Lolicon or Shotacon at all.
5. Run the tests and `tools/build-pack.sh --unsigned`, then open a pull request.

To try a pack on a phone, a maintainer builds a signed one and installs it with More, Sources,
From file.

## Fixing a broken source

Most fixes only touch the site's parser and its tests. Update the trimmed markup in the test to
the site's new shape first, see it fail, then fix the parser.

## Changing source-api

Only when a site needs something the contract cannot express (for example a new filter kind).
Raise `SOURCE_API_VERSION`, and expect the app to need a release too.

## Style

Kotlin official style (ktlint), English in code and comments, no new dependencies: a pack can
only use what the app already has (Kotlin stdlib, OkHttp, Okio, Gson).
