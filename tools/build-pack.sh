#!/usr/bin/env bash
# Builds dist/kazetsumi-sources-<version>.kzs, the file the Kazetsumi app downloads:
#   manifest.json  version (PACK_VERSION), API version (SOURCE_API_VERSION), entry class
#   classes.dex    the :sources module, compiled by d8
#   signature      ECDSA P-256 (SHA-256) over manifest.json followed by classes.dex
#
# Usage: tools/build-pack.sh            signs with ~/kazetsumi-sources-private.pem
#        KAZETSUMI_PACK_KEY=key.pem ... signs with another key (CI writes the secret to a file)
#        tools/build-pack.sh --unsigned builds without a signature (CI checks on pull requests);
#                                        the app refuses such a pack
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

UNSIGNED=false
[[ "${1:-}" == "--unsigned" ]] && UNSIGNED=true
KEY="${KAZETSUMI_PACK_KEY:-$HOME/kazetsumi-sources-private.pem}"
if ! $UNSIGNED && [[ ! -f "$KEY" ]]; then
    echo "Signing key not found: $KEY (set KAZETSUMI_PACK_KEY, or use --unsigned)" >&2
    exit 1
fi

VERSION="$(tr -d '[:space:]' < PACK_VERSION)"
API="$(sed -n 's/^const val SOURCE_API_VERSION = \([0-9][0-9]*\)$/\1/p' source-api/src/main/java/com/kazetsumi/source/api/SourcePack.kt)"
ENTRY="com.kazetsumi.sources.Pack"
if [[ -z "$VERSION" || -z "$API" ]]; then
    echo "PACK_VERSION or SOURCE_API_VERSION could not be read" >&2
    exit 1
fi

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" && -f local.properties ]]; then
    SDK="$(sed -n 's/^sdk.dir=//p' local.properties)"
fi
BUILD_TOOLS="$(ls "$SDK/build-tools" | sort -V | tail -1)"
PLATFORM="$(ls "$SDK/platforms" | sort -V | tail -1)"
D8="$SDK/build-tools/$BUILD_TOOLS/d8"
[[ -x "$D8" ]] || { echo "d8 not found under $SDK/build-tools" >&2; exit 1; }

./gradlew -q :sources:assembleRelease

WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
unzip -q sources/build/outputs/aar/sources-release.aar classes.jar -d "$WORK"
"$D8" --release --min-api 26 --lib "$SDK/platforms/$PLATFORM/android.jar" --output "$WORK" "$WORK/classes.jar"

printf '{"version":"%s","api":%s,"entry":"%s"}\n' "$VERSION" "$API" "$ENTRY" > "$WORK/manifest.json"
FILES=(manifest.json classes.dex)
if ! $UNSIGNED; then
    cat "$WORK/manifest.json" "$WORK/classes.dex" | openssl dgst -sha256 -sign "$KEY" -out "$WORK/signature"
    FILES+=(signature)
fi

mkdir -p dist
OUT="dist/kazetsumi-sources-$VERSION.kzs"
rm -f -- "$OUT"
(cd "$WORK" && zip -q -X "$ROOT/$OUT" "${FILES[@]}")
echo "$OUT (pack $VERSION, API $API, $(stat -c %s "$OUT") bytes$($UNSIGNED && echo ', unsigned'))"
