# KHInsider SSPL add-on

ShineStream add-on for browsing KHInsider's video-game soundtrack catalogue.

## Features

- Search KHInsider album listings.
- Show album titles and listing artwork.
- Resolve album title, artwork, description, platforms, year, developer, publisher and file count when present.
- Parse the album track table into track names, disc/track numbers, durations and original KHInsider track-page links.
- Open the original album page through the stream action.
- Validate album and track links against HTTPS and the downloads.khinsider.com host.

## How the pages are used

KHInsider's public pages are server-rendered HTML, not a public JSON API. Search results provide album links; the album page is the main metadata and track-list source. The add-on reads the visible track table and creates website links to the corresponding KHInsider track pages.

The site may also expose media URLs on separate CDN hosts. This version deliberately does not extract CDN audio URLs, download audio bytes, unpack private player payloads, or use the login-only ZIP endpoint. It keeps playback on the original KHInsider page and does not bypass site access controls.

## Playback status

The stream handler returns an externalUrl to the album page. It is an external hand-off, not a native audio stream. ShineStream's in-app player still needs a separately defined, authorized audio-source contract before it can play tracks directly.

## Package

Create a ZIP containing manifest.json and index.js at its root, then rename it to KHInsider.sspl and import it through ShineStream's local add-on importer.

## Notes

- Search requests are made on demand; results are not mirrored.
- Missing artwork, optional metadata, and albums without a readable track table are handled as partial results.
- KHInsider may change its markup, so parsers may need maintenance.
- KHInsider is an independent third-party website and is not affiliated with ShineStream.