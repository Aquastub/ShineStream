# KHInsider SSPL add-on

ShineStream add-on for searching KHInsider's video-game soundtrack album catalogue.

## Features

- Search KHInsider's album catalogue.
- Show album titles and available artwork in catalog results.
- Resolve album metadata, including the page title, artwork, and description.
- Open the original album page through the add-on's stream action.
- Validate album IDs and restrict album and artwork URLs to `downloads.khinsider.com`.

## Stream behavior

The stream handler returns an `externalUrl` to the album page. KHInsider's own page is the playback destination; this add-on does not extract direct file URLs, proxy audio, or bypass source-site access controls.

The current ShineStream in-app player is not yet wired to consume add-on stream responses, so this action opens the source page rather than playing KHInsider audio inside the native player.

## Package

Create a ZIP containing `manifest.json` and `index.js` at its root, then rename it to `KHInsider.sspl` and import it through ShineStream's local add-on importer.

## Notes

- Search requests are made on demand and are not mirrored or cached by this add-on.
- KHInsider may change its page markup, which can require parser updates.
- KHInsider is an independent third-party website and is not affiliated with ShineStream.
