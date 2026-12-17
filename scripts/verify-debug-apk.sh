#!/usr/bin/env bash
# Verify packaging and optionally match a recorded digest. Does not launch the APK.
set -euo pipefail

if [[ $# -lt 1 || $# -gt 2 || ! -f "${1:-}" ]]; then
    printf 'Usage: ANDROID_HOME=/path/to/sdk %s path/to/app-debug.apk [expected-sha256]\n' "$0" >&2
    exit 2
fi
apk="$1"
if [[ $# == 2 ]]; then
    expected="$2"
    if [[ ! "$expected" =~ ^[[:xdigit:]]{64}$ ]]; then
        printf 'Expected SHA-256 must be 64 hexadecimal characters.\n' >&2
        exit 2
    fi
    if command -v sha256sum >/dev/null 2>&1; then
        output=$(sha256sum < "$apk")
    else
        output=$(shasum -a 256 < "$apk")
    fi
    actual=${output%% *}
    expected=$(printf '%s' "$expected" | tr 'A-F' 'a-f')
    if [[ "$actual" != "$expected" ]]; then
        printf 'APK SHA-256 mismatch: expected %s, got %s.\n' "$expected" "$actual" >&2
        exit 1
    fi
    printf 'APK SHA-256 matches the supplied digest.\n'
fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
tools="${ANDROID_BUILD_TOOLS:-${sdk:+$sdk/build-tools/35.0.0}}"
for tool in aapt apksigner zipalign; do
    if [[ -z "$tools" || ! -x "$tools/$tool" ]]; then
        printf 'Android build tool %s missing; set ANDROID_HOME or ANDROID_BUILD_TOOLS.\n' "$tool" >&2
        exit 2
    fi
done

badging=$("$tools/aapt" dump badging "$apk")
# Package metadata includes version fields after the ID. The policy below
# expects complete lines for the SDK levels.
IFS= read -r package_line <<< "$badging"
if [[ "$package_line" != "package: name='com.ducvuathuduc.picofocusroom' "* ]]; then
    printf 'Unexpected APK package ID.\n' >&2
    exit 1
fi
fields=(
    "sdkVersion:'34'"
    "targetSdkVersion:'35'"
)
for field in "${fields[@]}"; do
    if ! grep -Fxq -- "$field" <<< "$badging"; then
        printf 'Unexpected APK metadata: expected %s\n' "$field" >&2
        exit 1
    fi
done
# Some dependencies bundle other ABIs; arm64 must be present, not first.
if ! grep -Eq "^native-code: (.* )?'arm64-v8a'( |$)" <<< "$badging"; then
    printf 'Unexpected APK metadata: arm64-v8a is missing.\n' >&2
    exit 1
fi
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
printf 'APK packaging verified; runtime not tested.\n'
