# ToadTV

**Version 0.2.7 | Android & Fire TV | Media3 ExoPlayer**

ToadTV is an independent, account-free IPTV player for publicly available, authorized live streams and user-provided M3U playlists. No app-inserted advertising or telemetry.

## Design & navigation

ToadTV uses a charcoal/navy interface, lime focus indicators, teal accents, a custom toad-and-TV mascot, branded launcher icon and Fire TV banner. The category-first browser keeps the 17 exclusive categories in the same order. Category tiles are color-coded by programming group, with actual channel counts. Home, Favorites, Search and Settings are accessible from a consistent navigation bar. Channel rows show source logos when available, favorites, category and optional guide data, without invented channel numbers or playback metadata.

The player uses a cinematic overlay with source selection, adaptive quality, favorites, mute, closed-caption preference, and fullscreen controls. In fullscreen, controls hide automatically; Select, arrow keys or tapping the video reveals them, Menu toggles fullscreen and Back exits fullscreen. Playback settings include a preferred resolution and an optional fullscreen-on-start preference. Settings are organized into General, Playback, Appearance, Categories and About.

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

The category browser displays enabled, non-empty categories in the following order. Foreign and Adults Only are disabled by default. Settings → Categories provides persistent visibility switches. Hidden categories are excluded from Search and Favorites.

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
13. Live Events / PPV
14. 24/7 Movies
15. 24/7 Shows
16. Foreign
17. Adults Only

Local affiliates are identified using network labels and known call signs. National news channels are not local affiliates. Confirmed foreign feeds, including Latin America/LATAM variants of US brands, take priority over all US and league categories and go to Foreign. Country ID suffixes, playlist country attributes, explicit regional labels and cached IPTV-ORG country metadata are considered; language alone does not establish country. Unclassified domestic or unknown-origin channels fall back to USA Entertainment. Classification uses playlist metadata and names, so errors remain possible. Movie- and series-themed channels are grouped in the 24/7 categories. No additional streaming sources are added by this release.

## Free sources and library tools

New account-free M3U sources are enabled by default: [Nexonic Verified](https://github.com/nexonic-technologies/nexonic-iptv), [dearbulut US](https://github.com/dearbulut/iptv), and [RW1986 FAST](https://github.com/RW1986/IPTV). Nexonic and dearbulut publish periodically checked playlists; availability from a provider's checker is not proof of local playback. Individual source switches are under Settings → General → Playlist sources.

Custom playlists accepts up to 20 HTTP(S) M3U URLs, one per line, including a locally hosted account-free FastChannels M3U feed if the user has independently configured one. Existing custom URL settings migrate into this list. No FastChannels server, authenticated integration, DRM bridge, or paid source is bundled.

Live Events / PPV categorizes event-labelled channels from the imported playlists and uses existing XMLTV now/next data when available. It does not grant access to paid events. No unverified premium or adult playlist is bundled.

Adults Only is locally PIN-protected and excluded from global search and Favorites. The first visit sets a 4–8 digit PIN, and a subsequent visit unlocks it. PIN hashes use a random salt and PBKDF2. Returning Home relocks the category. IPTV-ORG channel metadata (is_nsfw) is cached for up to seven days and supplements playlist labels; classification is not infallible and the local PIN is not a substitute for device-level parental controls.

Stream health checks run automatically across enabled non-adult categories, prioritizing domestic and geo-tagged streams. Every unique stream URL is checked; HLS variants and recent media segments are sampled. Definitive failures are retried. Repeated transport failures are treated as offline only with independently validated connectivity. Channels are hidden only when all sources are confirmed offline/restricted; unknown sources remain visible. Actual playback failures update stream health. Results are cached with short lifetimes; the manual health check and Refresh channels include offline streams in enabled categories so recovered channels can return. Checks pause in the background and are throttled during playback.

## Installation

Download a successful build from [GitHub Actions](https://github.com/gnarly-todd/ToadTV/actions), extract the APK from the artifact ZIP and sideload it on Android or Fire TV. The package is `com.toadtv.player`. Release builds use a persistent private signing key configured through GitHub Actions secrets. A one-time uninstall of older differently signed debug builds may be necessary (this clears app data). Subsequent releases must retain the same signing key.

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

- **0.2.7** — Up to 20 parallel stream probes, enabled-category scanning, longer health cache reuse and bounded HLS probe budgets; playback limits scanning to three workers.

- **0.2.6** — Persistent release signing configuration for in-place updates; requires repository signing secrets.

- **0.2.5** — Automatically hide empty categories; persistent per-category visibility switches; Foreign and Adults Only hidden by default.
- **0.2.4** — Keep the Fire TV screen awake during foreground stream health checks; restore normal sleep behavior when checks finish.

- **0.2.3** — Full-library background stream health pass, offline/geo-aware fallback filtering, recovery checks, stricter country classification, alternate channel logos and a byte-bounded image cache. Includes all v0.2.2 navigation and logo fixes.

- **0.2.2** — Bundled category vector icons, independent active-tab and remote-focus styling, settings tab highlighting, larger centered channel artwork, SVG logo support, transparent-padding normalization, category-specific fallback icons and bounded logo downloads that update the visible list even after playlist refreshes. Failed logo requests retry after five minutes or a manual refresh.

- **0.2.1** — Expanded free M3U sources, multiple custom playlists, live-event category, cached adult metadata, local PIN, and sampled stream health checks.

- **0.2.0** — Native UI redesign based on the ToadTV brand concept: branded icon/banner, responsive category cards, consistent navigation, channel list styling, settings sections, and cinematic fullscreen controls.

- **0.1.6** — Category-first home screen with live channel counts, global Favorites and Search, and hierarchical Back navigation.

- **0.1.5** — Move USA Entertainment to sixth position and reorder sports: MLB, NBA, NFL, NHL, Soccer, USA Sports Networks. Category identity is independent of display order. Expanded README.
- **0.1.4** — Exclusive 16-category system; affiliate and country classification; duplicate stream merging.
- **0.1.3** — Regional availability checks and geo-blocked label cleanup.
- **0.1.2** — Immersive fullscreen and simplified channel categories.
- **0.1.1** — Media3 playback and automated Android CI.

## Limitations

Channel availability and metadata depend on playlist providers. Generic network errors with unvalidated connectivity and uncertain checks are not treated as confirmed outages or regional denials. HTTP streams are unencrypted. Broadcasters may include their own advertising. Use only streams authorized for viewing; ToadTV does not bypass geographic restrictions. Device playback and Fire TV navigation require physical-device testing.

### 0.2.8
Local affiliate channel titles include city and US state abbreviation when supplied by channel metadata. Unknown locations remain unchanged; channel IDs and favorites are preserved.

### 0.2.9
Fallback US station call-sign market lookup for local titles when provider city/state metadata is missing. Market cities may differ from FCC cities of license.

### 0.2.10
Strict US station/network allowlist before merging and health scanning. Explicit 24/7 and PPV categories exempt. Foreign and unverified channels excluded.

### 0.2.11
Add Broadcast Atlas official free-stream playlist alongside existing ColdOpen source; expand recognized US public and national network names. Existing strict filtering and stream availability checks remain in place.

### 0.2.12
Remove accidental Markdown from Java source; retain strict US filtering and additional playlist source.

### 0.2.13
Route ABC/CBS/FOX/NBC broadcast feeds into network categories and infer known broadcast markets from names; preserve location during merging.

### 0.2.14
Refresh bundled category vector artwork to match the mockup: network wordmarks, league-inspired marks, popcorn, white pictograms and pink lock.

### 0.2.15
Parallel playlist fetching (six workers), parse each response once, retain cached fallback, shorter network timeouts and precomputed network allowlist keys.

### 0.2.16
Use extracted original mockup artwork for the first eight categories, with local bitmap caching and aspect-preserving scaling.

### 0.2.17
Correct specified network categories, preserve overrides during deduplication, expand station market mapping and read explicit playlist city/state metadata.

### 0.2.18
Remove low-resolution mockup crops; bundle high-resolution brand artwork when available, with scalable vector fallbacks for all categories.

### 0.2.19
Replace unavailable television logo URLs with dedicated TV logo repository assets; fail build rather than silently omit required logos.

### 0.2.21
Enable default US XMLTV guide, normalized channel ID and unambiguous display-name matching, now/next channel row information and periodic refresh.

### 0.2.22
Guide diagnostics, call-sign matching, timestamp handling and live player guide updates.

### 0.2.23
Replace retired US1 guide with US2, US_LOCALS1 and US_SPORTS1. Stream gzip XML parsing to limit memory use.

### 0.2.24
Use Android XML pull parser for guide parsing, reject document type declarations, and tolerate unsupported SAX security feature flags.

### 0.2.25
Publish guide results incrementally, reuse timestamp parsers, and add a read-only Filtered category for rejected non-adult playlist entries.


### Channel management backups (v0.2.69+)
Open **Settings → Categories → Export channel management** to export a versioned JSON file of saved category moves, custom channel titles, and city/state overrides. Use **Import channel management** on the other device. Merge overwrites only fields present in the backup; Replace all removes existing channel overrides before importing. Unmatched channel IDs are retained for future playlist loads. Playlist URLs, favorites, parental PINs, and other settings are not included. On Fire TV devices without a document picker, use the app's local backup folder (the export dialog displays the path); copy the JSON between devices with a file manager or ADB. The import reloads the cached library when available, without requiring a fresh download.

For v0.2.70+, if Fire OS has no system document picker, **Choose where to save** opens a ToadTV location chooser instead of silently saving to the default backup folder. Android 5.1–9 can browse shared folders with storage permission; Android 10+ can select a subfolder and filename in shared Downloads using MediaStore. The default backup-folder option is unchanged.

For v0.2.71+, **Import channel management** uses ToadTV's own remote-navigable file browser, not Android's document picker or an external file manager. Choose Downloads, the ToadTV backup folder, or shared internal storage where permitted. Android 5.1–9 may require storage permission; Android 10+ lists accessible Downloads entries, including exports created by ToadTV. Android 11+ optionally permits browsing other shared files after the user grants file access in system settings. If permission is unavailable, copy the JSON into the ToadTV backup folder. No existing edits are changed until the validated import is confirmed.

For v0.2.72+, **Export channel management** also opens the built-in Fire TV folder browser. Choose shared Downloads or the app backup folder, navigate to a folder, create a new folder if needed, and select Save in this folder to name the JSON. A quick save option retains the old default. On scoped-storage Android 10+, the Downloads browser lists accessible subfolders and creates new folders when saving; optional all-files permission on Android 11+ permits browsing other shared folders. No external document picker is used for export or import.

For v0.2.73+, Fire TV backup file access uses Android's ordinary runtime Storage permission when legacy storage is available. The sideloaded app targets API 29 with requestLegacyExternalStorage enabled for Fire OS compatibility (minimum API 22 remains unchanged). It no longer opens the unsupported special all-files settings activity. Permission denial keeps the user in the backup workflow, and app-specific backups or accessible scoped Downloads remain available. No backup or channel data is changed merely by requesting permission. This supersedes the special-permission instructions above.

### Direct M3U8 / HLS support (v0.2.74+)
Settings → General → Custom playlists accepts HTTP(S) channel lists (.m3u/.m3u8) and standalone HLS master/media manifests. A standalone manifest becomes one channel named after the custom playlist; variant playlists and video segments are not imported as channels. The original stream URL, including query parameters, is passed to Media3 HLS playback. Content-based detection also supports HLS endpoints without a .m3u8 suffix. Existing channel lists and adaptive quality are unchanged. Only use streams you are authorized to access; authentication, DRM and regional restrictions are not bypassed.

### Scoped refresh and health checks (v0.2.76+)
Settings → General separates **Refresh built-in channels**, **Refresh custom channels**, **Check built-in stream health**, and **Check custom stream health**. A scoped refresh downloads only the chosen enabled playlists, rebuilding the combined library with saved data from the other group. Health checks use each stream URL's source provenance, including shared URLs, rather than channel category alone. Disabled sources are excluded; existing non-adult health-check rules remain. Startup continues to load and refresh both groups under the existing cache interval.

### Program guide lineup (v0.2.78+)
The default guide refresh loads Sports (US_SPORTS1) and National (US2). The much larger US_LOCALS1 feed is no longer included automatically, to avoid recurring Fire TV timeouts. Local-channel streaming remains unchanged; local listings not covered by the remaining feeds may be unavailable. An explicitly configured custom XMLTV URL is still supported. Settings → General → Program guide sources shows each guide's latest in-session status and error, and the refresh label names the feed being loaded.

### Local guide restored (v0.2.79+)
Restores US_LOCALS1 alongside Sports and National. The large local feed is downloaded to a temporary file with a 480-second limit and 30-second idle read timeout, then atomically moved into the app cache and parsed separately with a 300-second limit. A completed compressed download is reused for six hours, including manual refreshes, and the parser evaluates current program times on each refresh. Memory stays bounded through streaming gzip/SAX parsing. Downloaded MB and XML-processing MB are shown in named progress; the aggregate timeout includes both local phases. Once the local job starts, ordinary category navigation/playlist refresh does not cancel it; the worker uses background thread priority. An interrupted or invalid download is not published as guide data. Supersedes the v0.2.78 removal.

### US channel country labels (v0.2.80+)
US network names with a redundant United States label (such as ESPN 2 (United States)) match their unlabelled counterparts and display without the redundant label. Alternate stream URLs and provenance remain available under the merged channel. Foreign-language/foreign-country, adult, event and 24/7 feeds are not matched using this new rule; local affiliates require known station identity. The saved channel library migrates to schema 12 with alias identifiers so favorites and channel edits survive merging; existing primary-key preferences take priority if aliases conflict.
