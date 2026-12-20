# ShineStream Architecture

**Status:** Unified add-on direction; incremental implementation  
**Repository:** `Aquastub/ShineStream`  
**Implementation branch:** `feature/music-first-foundation`

## Product direction

ShineStream is a standalone, music-first application. This repository is the source of truth. StreamStation is not the development base.

The existing Kotlin Multiplatform / Compose Multiplatform application remains the foundation. Preserve working playback, library behavior, platform integrations and build variants while gradually removing inherited Nuvio-specific product assumptions. Do not perform a wholesale rewrite.

## Current platform scope

**In scope now**
- Android phones and tablets (touch-first).

**Not in scope for this phase**
- Android TV / Google TV.
- Desktop application support and a Desktop Python runtime.
- Desktop-specific UI, packaging, distribution or release workflows.

Existing non-Android source sets are not being deleted or broken as part of this phase. They are simply not active targets for new ShineStream feature work. Revisit them only when explicitly prioritized.

## Existing technical foundation

- Gradle includes `:composeApp` and `:androidApp`.
- `composeApp` currently has shared `commonMain`, Android, Desktop and iOS source sets.
- Android uses Chaquopy with Python 3.11 configured in `androidApp/build.gradle.kts`.
- The version catalog already includes QuickJS, Ktor, Kotlin serialization and Supabase libraries.
- Existing playback and media dependencies are already integrated; feature work must reuse them rather than replace the playback stack without a separately approved migration.
- The current package namespace and portions of build configuration still use `com.nuvio` / `Nuvio`. Treat branding and application-ID migration as a separate, planned compatibility change.

## Logical architecture

These are ownership boundaries first, not a requirement to create new Gradle modules immediately.

### Core

Owns shared domain models, playback contracts, storage abstractions, networking primitives, diagnostics and platform capability interfaces.

### Music

Owns tracks, albums, artists, playlists, queue state, library indexing, metadata and music-oriented search.

### Add-ons

Owns discovery, package validation, installation, updates, enable/disable state, permissions, settings and runtime dispatch. This is the single user-facing extension system: script integrations, repository-provided extensions and native libraries are all managed under **Settings → Add-ons**. There is no separate Plugins menu.

The installable package extension is `.sspl`; see [SSPL Package Format](SSPL_FORMAT.md). TypeScript add-ons are authored as TypeScript and shipped as JavaScript for the embedded QuickJS runtime. The existing JavaScript addon contract remains compatible while the runtime evolves.

### Runtime and native extensions

Owns JavaScript runtime adapters, lifecycle management and the controlled host API exposed to add-ons. Android native libraries (`.so`) are optional implementation extensions belonging to an add-on, not standalone user-facing plugins. Native libraries must be declared by ABI, validated against the device ABI, and explicitly approved before use. Never load arbitrary or untrusted native code. Dynamic `.so` loading is not considered available until the Android loader, integrity checks, permission flow and tests are implemented.

### Sync

Owns authenticated account sync for user-selected data such as settings, playlists, library metadata and addon configuration. Use versioned records, explicit conflict handling, and secure platform credential storage. Never sync secrets or runtime credentials as ordinary preferences.

### UI

Owns Android-adaptive experiences:
- Mobile: touch-first phone and tablet UI.


## Implementation sequence

1. **Foundation and contracts:** document architecture and freeze the `.sspl` compatibility contract before runtime changes.
2. **Addon inventory:** map the current addon importer, WASM runtime, manifest parser, permission handling and tests. Preserve the existing WASM API.
3. **Android Python adapter:** integrate with the existing Chaquopy configuration behind a shared runtime contract. Do not silently fall back between runtimes.
4. **Music domain:** map existing library/playback code to music domain boundaries and add missing models incrementally.
5. **Sync:** specify data ownership, schema versioning, conflict policy and credential handling before enabling cloud writes.
6. **Android UX:** evolve the touch-first Mobile experience while reusing shared domain and playback services.

## Engineering rules

- Prefer the smallest change that establishes a useful boundary.
- Do not add Gradle modules or dependencies merely to mirror this document.
- Keep platform-specific code in the appropriate source set.
- Treat add-on packages as untrusted input: validate archive paths and sizes, validate manifests, require explicit permissions, isolate execution, and never auto-load native libraries.
- Never execute package-provided install hooks automatically.
- Do not embed account secrets in source code or generated resources.
- Add tests alongside parsers, package validation, runtime dispatch and sync conflict logic.
- Record build/test evidence for each implementation milestone.
