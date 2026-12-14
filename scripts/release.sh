#!/usr/bin/env bash
# Build, validate and optionally sign. Never uploads, tags or pushes.
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  "") signed=0 ;;
  --sign) signed=1 ;;
  *) echo 'Usage: scripts/release.sh [--sign]' >&2; exit 2 ;;
esac
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
bt="$sdk/build-tools/36.0.0"
[[ -x "$bt/aapt" ]] || { echo "Set ANDROID_HOME and install Build Tools 36.0.0" >&2; exit 1; }
if ((signed)); then
  : "${AIRSWIPE_KEYSTORE:?Set AIRSWIPE_KEYSTORE to a private keystore path}"
  : "${AIRSWIPE_PASS_FILE:?Set AIRSWIPE_PASS_FILE to a private password file path}"
  [[ -r "$AIRSWIPE_KEYSTORE" && -r "$AIRSWIPE_PASS_FILE" ]] || exit 1
fi
./gradlew --console plain :app:assembleRelease
source_apk=app/build/outputs/apk/release/app-release-unsigned.apk
version=$("$bt/aapt" dump badging "$source_apk" | sed -n "s/^package: name='local.airswipe'.*versionName='\([^']*\)'.*/\1/p")
[[ "$version" =~ ^[0-9]+(\.[0-9]+)+$ ]] || exit 1
out="$PWD/build/distributions"
mkdir -p "$out"
tmp=$(mktemp -d "$out/.release.XXXXXX")
trap 'rm -rf "$tmp"' EXIT
if ((signed)); then
  name="AirSwipe-$version.apk"
  "$bt/apksigner" sign --ks "$AIRSWIPE_KEYSTORE" --ks-pass "file:$AIRSWIPE_PASS_FILE" \
    --v4-signing-enabled false --out "$tmp/$name" "$source_apk"
  "$bt/apksigner" verify --print-certs "$tmp/$name" > "$tmp/cert"
  cert=$(awk '/Signer #1 certificate SHA-256 digest:/ {print $NF}' "$tmp/cert")
  [[ -n "$cert" && "$cert" == "${AIRSWIPE_EXPECTED_CERT:-$cert}" ]] || {
    echo "Signing certificate does not match" >&2; exit 1; }
  echo "Certificate SHA-256: $cert"
else
  name="AirSwipe-$version-unsigned.apk"
  cp "$source_apk" "$tmp/$name"
fi
"$bt/zipalign" -c -P 16 4 "$tmp/$name"
"$bt/aapt" dump badging "$tmp/$name" > "$tmp/manifest"
python3 scripts/verify_apk.py "$tmp/$name" "$tmp/manifest"
mv "$tmp/$name" "$tmp/$name.sha256" "$out/"
echo "Output: $out/$name"
