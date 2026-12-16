#!/usr/bin/env bash
# Verify packaging only. This does not launch the APK or identify its source revision.
set -euo pipefail

if [[ $# != 1 || ! -f "${1:-}" ]]; then
    printf 'Usage: ANDROID_HOME=/path/to/sdk %s path/to/app-debug.apk\n' "$0" >&2
    exit 2
fi
apk="$1"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
tools="${ANDROID_BUILD_TOOLS:-${sdk:+$sdk/build-tools/35.0.0}}"
for tool in aapt apksigner zipalign; do
    if [[ -z "$tools" || ! -x "$tools/$tool" ]]; then
        printf 'Android build tool %s missing; set ANDROID_HOME or ANDROID_BUILD_TOOLS.\n' "$tool" >&2
        exit 2
    fi
done

badging=$("$tools/aapt" dump badging "$apk")
fields=(
    "package: name='com.ducvuathuduc.picofocusroom' "
    "sdkVersion:'34'"
    "targetSdkVersion:'35'"
    "native-code: 'arm64-v8a'"
)
for field in "${fields[@]}"; do
    if ! grep -Fq -- "$field" <<< "$badging"; then
        printf 'Unexpected APK metadata: expected %s\n' "$field" >&2
        exit 1
    fi
done
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
printf 'APK packaging verified; runtime not tested.\n'
