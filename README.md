# ToadTV 0.1.4 — Media3

Independent Android / Fire TV player for publicly available authorized IPTV streams. No account, telemetry, or app-inserted advertising.

## Changes in 0.1.4

- Exactly 16 channel categories, in order: ABC Local Networks, CBS Local Networks, FOX Local Networks, NBC Local Networks, USA Local Networks, NFL, NHL, MLB, NBA, Soccer, USA Sports Networks, USA Entertainment, 24/7 Movies, 24/7 Shows, Foreign, Adults Only.
- Every channel has one category. Matching channel IDs and identical stream URLs are merged; known affiliate call signs, country metadata, source categories and channel names determine placement.
- National news channels stay out of local affiliate groups; named league and soccer streams take precedence over generic sports and foreign groups.
- Unclassified US/unknown-origin channels fall back to USA Entertainment. Known non-US general channels go to Foreign. Movie- and series-themed continuous channels use the 24/7 buckets. Classification is heuristic, not a verified station directory.
- No All/Other category; all sixteen categories remain in the picker with counts, even when empty. USA Entertainment is the initial category. No new adult stream sources are included.

## Changes in 0.1.3

- On-device background checks for geo-tagged channels, with three workers and bounded reads.
- Remove the geo-blocked label when a source is verified accessible; hide a channel only when all its sources report explicit regional denial.
- Generic HTTP errors, timeouts and uncertain probes remain visible with original labels. Actual playback updates availability.
- Recheck when refreshing playlists or reopening the app; no proxy or geographic restriction bypass.

## Changes in 0.1.2

- Immersive fullscreen: choose Fullscreen in playback, tap the video or use the Fire TV Menu button. Back or Select exits fullscreen without reloading the video; the original aspect ratio is preserved.
- Ten fixed channel categories, with counts and empty categories hidden. Original source group names remain searchable. Unknown channels stay available under Other.
- Category consolidation prefers useful metadata across duplicate streams.

## Changes from 0.1.0

- AndroidX Media3 ExoPlayer 1.8.0 with HLS, DASH and progressive MPEG-TS.
- Adaptive quality and preferred maximum resolution selection.
- Automatic failover on error, end of stream or 30-second buffering timeout.
- Cached public playlists, search, categories, favorites, logos, optional XMLTV now/next and custom public M3U imports.
- Audio focus, decoder release and reconnect after backgrounding.
- Stream diagnostics redact URL paths and query parameters.

Package: com.toadtv.player; version code 5; minimum API 23, target API 32, compile API 35.

## Build

JDK 17, Gradle 8.9, SDK Platform 35, Build Tools 35.0.1. Official dependencies are resolved via Google Maven and Maven Central.

```sh
bash scripts/test.sh
gradle --no-daemon :app:assembleDebug
```

GitHub Actions runs on pushes to main or manual dispatch using a standard Ubuntu runner. Download the signed debug APK from the workflow's artifacts after a successful build. Debug signing certificates may differ across builds, so uninstalling the previous app may be necessary (clears favorites and settings). Device playback and Fire TV navigation require testing.

Use only streams authorized for viewing. Playlist availability, georestrictions and broadcaster advertising vary. HTTP streams are not encrypted.

For offline builds see scripts/prepare-offline.sh.
