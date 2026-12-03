#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/toadtv/player/{Playlist,Guide,GeoAvailability,ChannelManagement}.java tests/PlaylistTest.java
java -cp "$out" PlaylistTest
