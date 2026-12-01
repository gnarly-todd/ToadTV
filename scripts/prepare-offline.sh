#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK root}"
: "${GRADLE_HOME:?Set GRADLE_HOME to the extracted Gradle 8.9 directory}"
[[ -x "$GRADLE_HOME/bin/gradle" ]]
[[ -f "$ANDROID_HOME/platforms/android-35/android.jar" ]]
[[ -x "$ANDROID_HOME/build-tools/35.0.1/aapt2" ]]
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
export GRADLE_USER_HOME="$stage/gradle-cache"
"$GRADLE_HOME/bin/gradle" --no-daemon :app:assembleDebug
rm -rf "$GRADLE_USER_HOME/daemon" "$GRADLE_USER_HOME/workers" "$GRADLE_USER_HOME/notifications"
mkdir -p "$stage/sdk/platforms"
cp -a "$ANDROID_HOME/platforms/android-35" "$stage/sdk/platforms/"
cp -a "$GRADLE_HOME" "$stage/gradle"
tar -czf "$PWD/ToadTV_0.1.6_Offline_Dependencies.tar.gz" -C "$stage" gradle-cache sdk gradle
printf 'Dependency archive: %s\n' "$PWD/ToadTV_0.1.6_Offline_Dependencies.tar.gz"
