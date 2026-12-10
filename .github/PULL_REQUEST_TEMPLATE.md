## What and why

<!-- One site or one fix per pull request. Link the issue if there is one. -->

## Checklist

- [ ] `./gradlew :source-api:testDebugUnitTest :sources:testDebugUnitTest` passes and ktlint is clean
- [ ] `tools/build-pack.sh --unsigned` builds
- [ ] Parser tests use trimmed markup with made-up titles, no copied text
- [ ] Requests go only to the site itself; no other hosts, no new dependencies
- [ ] Adult content stays hidden unless `showAdult` is on
- [ ] `PACK_VERSION` unchanged (maintainers raise it at release)
