# KHInsider SSPL add-on

ShineStream add-on for searching KHInsider's video-game soundtrack album catalogue.

## Features

- Search KHInsider's public album catalogue.
- Resolve album metadata.
- Expose a stream action that opens the original album page in a browser.
- Validate album IDs and restrict resolved pages to downloads.khinsider.com.

## Stream behavior

The stream handler intentionally returns an `externalUrl` browser hand-off, not a direct audio file. It does not scrape, proxy, or bulk-download copyrighted audio. This lets users visit the source page and review its available content and usage terms.

The current ShineStream music playback UI is not yet wired to consume add-on stream responses, so this endpoint is available to the add-on protocol but does not make the in-app player play KHInsider audio.

## Package

Create a ZIP containing `manifest.json` and `index.js` at its root, then rename it to `KHInsider.sspl` and import it through ShineStream's local add-on importer.

## Notes

- Search requests are made on demand and are not mirrored or cached by this add-on.
- KHInsider may change its page markup, which can require parser updates.
- KHInsider is an independent third-party website and is not affiliated with ShineStream.
