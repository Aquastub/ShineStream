# SSPL Package Format

**Format name:** ShineStream Add-on Package  
**Extension:** `.sspl`  
**Specification status:** Implemented JavaScript package baseline; TypeScript authoring and optional native-library support are evolving.

## 1. Compatibility-first package layout

An SSPL package is a ZIP archive renamed to `.sspl`. The importer reuses ShineStream's existing local ZIP-addon pipeline rather than introducing a second, incompatible addon model.

The supported baseline is:

```text
example-addon.sspl
├── manifest.json       Required; existing Stremio-style addon manifest
├── index.js            Default script entry; exports handle(request)
├── assets/             Optional addon assets
├── bin/                Optional packaged helper programs (legacy compatibility)
├── native/             Optional ABI-specific native libraries (planned; not loaded yet)
│   ├── arm64-v8a/
│   └── armeabi-v7a/
└── ...                 Other package files retained on disk
```

A single wrapping directory is accepted for compatibility with existing packages. Otherwise, `manifest.json` must be at the archive root.

The importer accepts `.sspl` and the existing `.adinst` extension as a compatibility alias during migration. New packages should use `.sspl`. The repository's actual legacy importer is ADINST-based; a separate historical `.bex` layout has not yet been verified, so the importer does not claim to support arbitrary BEX archives.

## 2. Manifest compatibility

The required manifest fields remain compatible with the existing addon parser:

- `id`: stable addon identifier.
- `name`: display name.
- `resources`: non-empty resource declaration.

The existing addon fields such as `version`, `description`, `types`, `idPrefixes`, `catalogs`, `logo` and `behaviorHints` remain available and are preserved as part of the manifest text.

Example:

```json
{
  "id": "org.example.music-addon",
  "name": "Example Music Addon",
  "version": "1.0.0",
  "description": "Example addon.",
  "resources": ["catalog", "meta", "stream"],
  "types": ["music"],
  "main": "index.js",
  "nuvio": {
    "permissions": [],
    "settings": [],
    "playerActions": [],
    "programs": {}
  }
}
```

The optional `main` field selects the JavaScript entry file; it defaults to `index.js`. TypeScript is the authoring language; add-on publishers compile it to JavaScript before packaging. The entry module must expose `handle(request)` through `module.exports` or the global scope. The bundled JavaScript runtime executes the compiled script through the add-on host API.

## 3. Existing addon capabilities

The importer retains the existing `nuvio` extension metadata:

- `permissions`: permission requests, including program execution, Python access, player UI actions and preroll integration.
- `settings`: addon-defined settings.
- `playerActions`: player actions, subject to the player UI permission.
- `programs`: per-ABI paths to packaged executable tools, retained for legacy package compatibility.
- `nativeLibraries`: reserved metadata for optional ABI-specific `.so` libraries; loading is not yet implemented and packages must not assume these libraries will execute.

Native libraries are part of their owning add-on and do not have a separate Plugins manager. Before native loading is enabled, the Android host must verify the declared ABI, file integrity and explicit user approval. Never load arbitrary or untrusted `.so` files. This phase targets Android Mobile only; there is no Desktop or TV runtime target.

The current repository's `WasmBridge` is a placeholder, not a functioning package execution engine. SSPL import must not advertise WASM execution as implemented until a real runtime and ABI are present. Existing WASM-related source and APIs must not be removed as part of this importer work.

## 4. Archive validation

The Android importer must:

- Reject empty packages and packages without `manifest.json`.
- Reject duplicate archive paths.
- Reject absolute paths, Windows drive paths, empty path segments, `.` and `..` traversal segments.
- Enforce the existing archive entry-count, package-size, per-file-size and script-size limits.
- Validate the manifest JSON, required fields and entry-point existence before installation.
- Never execute addon code during inspection or installation.
- Keep installed files and addon working data in the existing per-addon directories.
- Require the user's explicit confirmation before installation.

## 5. Installation and compatibility

The importer continues to use the existing local addon registry and runtime, preserving installed addon behavior, settings, packaged programs and update identity. The existing `.adinst` extension remains accepted for migration; the cache filename and new user-facing package extension use `.sspl`.

Historical `.bex` support remains pending an inventory of actual BEX packages and their manifest/runtime structure. Do not reinterpret a BEX manifest by guessing.

## 6. Future format evolution

A future incompatible manifest revision must introduce an explicit format-version field and migration path. Do not require a new manifest schema merely to change the archive extension while the compatibility baseline is being established.
