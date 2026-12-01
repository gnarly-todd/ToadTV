# ToadTV

**Version 0.2.0 | Android & Fire TV | Media3 ExoPlayer**

ToadTV is an independent, account-free IPTV player for publicly available, authorized live streams and user-provided M3U playlists. No app-inserted advertising or telemetry.

## Design & navigation

ToadTV uses a charcoal/navy interface, lime focus indicators, teal accents, a custom toad-and-TV mascot, branded launcher icon and Fire TV banner. The category-first browser keeps the original 16 exclusive categories in the same order. Category tiles are color-coded by programming group, with actual channel counts. Home, Favorites, Search and Settings are accessible from a consistent navigation bar. Channel rows show source logos when available, favorites, category and optional guide data, without invented channel numbers or playback metadata.

The player uses a cinematic overlay with source selection, adaptive quality, favorites, mute, closed-caption preference, and fullscreen controls. In fullscreen, controls hide automatically; Select, arrow keys or tapping the video reveals them, Menu toggles fullscreen and Back exits fullscreen. Playback settings include a preferred resolution and an optional fullscreen-on-start preference. Settings are organized into General, Playback, Appearance and About.

## Features

- AndroidX Media3 ExoPlayer 1.8.0: HLS, DASH and progressive MPEG-TS.
- Fullscreen playback with Fire TV remote controls, adaptive quality and automatic source failover.
- Search, favorites, channel logos and optional XMLTV now/next guide.
- Cached playlists, daily refresh on launch and manual refresh.
- On-device checks of geo-tagged streams: remove the tag when accessible, hide channels when every source explicitly reports regional denial.
- Exactly one category per channel, with duplicate channel IDs and identical stream URLs merged.

## Home screen

ToadTV opens to the category browser, with channel counts and a remote-friendly responsive layout. Select a category to open its channel list. Back returns from playback to the previous list and then to the category browser. The home screen also provides Favorites, global Search and Settings shortcuts. Global search displays results after entering a query.

## Channel categories

The category browser displays all 16 categories in this order, with channel counts:

1. ABC Local Networks
2. CBS Local Networks
3. FOX Local Networks
4. NBC Local Networks
5. USA Local Networks
6. USA Entertainment
7. MLB
8. NBA
9. NFL
10. NHL
11. Soccer
12. USA Sports Networks
13. 24/7 Movies
14. 24/7 Shows
15. Foreign
16. Adults Only

Local affiliates are identified using network labels and known call signs. National news channels are not local affiliates. League-specific and soccer channels take priority over general sports; known non-US general channels go to Foreign. Unclassified domestic or unknown-origin channels fall back to USA Entertainment. Classification uses playlist metadata and names, so errors remain possible. Movie- and series-themed channels are grouped in the 24/7 categories. No additional streaming sources are added by this release.

## Installation

Download a successful build from [GitHub Actions](https://github.com/gnarly-todd/ToadTV/actions), extract the APK from the artifact ZIP and sideload it on Android or Fire TV. The package is `com.toadtv.player`. Debug signing keys can vary between CI builds; if installation reports a conflicting signature, uninstall the previous build first (this clears app data).

Minimum Android API 23; target API 32; compile API 35.

## Controls

- Select a channel to start playback.
- Hold Select to toggle favorites.
- Use the Fullscreen button, Fire TV Menu button or tap the video to enter fullscreen.
- Select, arrow keys or a tap reveals fullscreen controls; Back exits fullscreen without restarting playback.

## Building from source

JDK 17, Gradle 8.9, Android SDK Platform 35 and Build Tools 35.0.1 are required.

```sh
bash scripts/test.sh
gradle --no-daemon :app:assembleDebug
```

The workflow runs regression tests, compiles the APK and checks its signature and version. The versioned APK is uploaded as a workflow artifact. See `scripts/prepare-offline.sh` for offline dependencies.

## Changelog

- **0.2.0** — Native UI redesign based on the ToadTV brand concept: branded icon/banner, responsive category cards, consistent navigation, channel list styling, settings sections, and cinematic fullscreen controls.

- **0.1.6** — Category-first home screen with live channel counts, global Favorites and Search, and hierarchical Back navigation.

- **0.1.5** — Move USA Entertainment to sixth position and reorder sports: MLB, NBA, NFL, NHL, Soccer, USA Sports Networks. Category identity is independent of display order. Expanded README.
- **0.1.4** — Exclusive 16-category system; affiliate and country classification; duplicate stream merging.
- **0.1.3** — Regional availability checks and geo-blocked label cleanup.
- **0.1.2** — Immersive fullscreen and simplified channel categories.
- **0.1.1** — Media3 playback and automated Android CI.

## Limitations

Channel availability and metadata depend on playlist providers. Generic network errors and uncertain geo checks are not treated as confirmed regional denial. HTTP streams are unencrypted. Broadcasters may include their own advertising. Use only streams authorized for viewing; ToadTV does not bypass geographic restrictions. Device playback and Fire TV navigation require physical-device testing.
