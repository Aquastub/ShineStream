# KHInsider SSPL add-on

ShineStream add-on for browsing and listening to KHInsider's video-game soundtrack catalogue.

## Features
- Search KHInsider album listings.
- Show album artwork and metadata.
- Parse visible track listings, including disc/track numbers and durations.
- Resolve direct audio file URLs exposed by public track pages (MP3, OGG, FLAC, WAV, M4A and AAC).
- Return track streams to ShineStream's native player and download manager.

## Audio URL handling
The add-on reads the public track page and checks ordinary HTML audio/source elements and direct audio-file links. It accepts HTTPS audio URLs hosted on vgmtreasurechest.com and its subdomains. It does not unpack private player payloads, bypass authentication, use the login-only ZIP endpoint, or defeat access controls. If a track page does not expose a supported direct audio URL, that track is skipped.

## Playback and downloads
ShineStream consumes the returned streams[].url values. Native playback and downloading are performed by ShineStream, not by the add-on.

## Install
Import KHInsider.sspl using ShineStream's local add-on importer.

KHInsider is an independent third-party website and is not affiliated with ShineStream.
