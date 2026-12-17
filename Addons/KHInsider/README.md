# KHInsider SSPL addon

A ShineStream Android Mobile SSPL addon for browsing KHInsider's video-game-music album catalogue.

## Package contents

- `manifest.json` — declares a `music` catalogue with a required search field.
- `index.js` — searches KHInsider and resolves album metadata.

## Current scope

This first version is a **catalogue and metadata browser**. It returns album names and links to the corresponding pages on the original KHInsider website. It does not extract audio URLs, proxy audio, or provide bulk-download functionality.

## Build the SSPL package

Create a ZIP containing these two files at its root:

```text
manifest.json
index.js
```

Rename the resulting ZIP file to:

```text
KHInsider.sspl
```

Then import it through ShineStream's local addon importer.

## Notes

- Search uses KHInsider's public search page.
- Requests are made on demand; results are not mirrored or cached by this addon.
- The site may change its HTML, which can require parser updates.
- KHInsider is an independent third-party website and is not affiliated with ShineStream.
