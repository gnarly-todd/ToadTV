# ToadTV 0.1.1 — Media3

Independent Android / Fire TV player for publicly available authorized IPTV streams. No account, telemetry, or app-inserted advertising.

## Changes from 0.1.0

- AndroidX Media3 ExoPlayer 1.8.0 with HLS, DASH and progressive MPEG-TS.
- Adaptive quality and preferred maximum resolution selection.
- Automatic failover on error, end of stream or 30-second buffering timeout.
- Cached public playlists, search, categories, favorites, logos, optional XMLTV now/next and custom public M3U imports.
- Audio focus, decoder release and reconnect after backgrounding.
- Stream diagnostics redact URL paths and query parameters.

Package: com.toadtv.player; version code 2; minimum API 23, target API 32, compile API 35.

## Build

JDK 17, Gradle 8.9, SDK Platform 35, Build Tools 35.0.1. Official dependencies are resolved via Google Maven and Maven Central.

```sh
bash scripts/test.sh
gradle --no-daemon :app:assembleDebug
```

GitHub Actions runs on pushes to main or manual dispatch using a standard Ubuntu runner. Download the signed debug APK from the workflow's artifacts after a successful build. The debug signing certificate differs from the original local 0.1.0 release, so uninstalling the previous app may be necessary (clears favorites and settings). Device playback and Fire TV navigation require testing.

Use only streams authorized for viewing. Playlist availability, georestrictions and broadcaster advertising vary. HTTP streams are not encrypted.

For offline builds see scripts/prepare-offline.sh.
