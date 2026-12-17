# ShineStream Architecture

**Status:** Approved direction; incremental implementation  
**Repository:** `Aquastub/ShineStream`  
**Implementation branch:** `feature/music-first-foundation`

## Product direction

ShineStream is a standalone, music-first application. This repository is the source of truth. StreamStation is not the development base.

The existing Kotlin Multiplatform / Compose Multiplatform application remains the foundation. Preserve working playback, library behavior, platform integrations and build variants while gradually removing inherited Nuvio-specific product assumptions. Do not perform a wholesale rewrite.

## Current platform scope

**In scope now**
- Android phones and tablets (touch-first).
- Android TV / Google TV (remote and focus-first), where supported by the current application target.

**Not in scope for this phase**
- Desktop application support and a Desktop Python runtime.
- Desktop-specific UI, packaging, distribution or release workflows.

The existing Desktop source set is not being deleted or broken as part of this phase. It is simply not an active target for new ShineStream feature work. Revisit it only when explicitly prioritized.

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

### Addons

Owns addon discovery, package validation, installation, updates, enable/disable state, permissions and runtime dispatch. The package extension is `.sspl`; see [SSPL Package Format](SSPL_FORMAT.md).

### Runtime

Owns runtime adapters and lifecycle management. Keep the existing WASM ABI/API intact. Python is an additional runtime:
- Android: embedded Python through the existing Chaquopy integration.
- No Desktop Python host is planned in this phase.
- Shared addon-facing contracts and permission policy should be defined independently of the runtime.

### Sync

Owns authenticated account sync for user-selected data such as settings, playlists, library metadata and addon configuration. Use versioned records, explicit conflict handling, and secure platform credential storage. Never sync secrets or runtime credentials as ordinary preferences.

### UI

Owns Android-adaptive experiences:
- Mobile: touch-first phone and tablet UI.
- TV: remote/focus-first layout where supported by the app target.

## Implementation sequence

1. **Foundation and contracts:** document architecture and freeze the `.sspl` compatibility contract before runtime changes.
2. **Addon inventory:** map the current addon importer, WASM runtime, manifest parser, permission handling and tests. Preserve the existing WASM API.
3. **Android Python adapter:** integrate with the existing Chaquopy configuration behind a shared runtime contract. Do not silently fall back between runtimes.
4. **Music domain:** map existing library/playback code to music domain boundaries and add missing models incrementally.
5. **Sync:** specify data ownership, schema versioning, conflict policy and credential handling before enabling cloud writes.
6. **Android UX:** evolve Mobile and TV independently while reusing shared domain and playback services.

## Engineering rules

- Prefer the smallest change that establishes a useful boundary.
- Do not add Gradle modules or dependencies merely to mirror this document.
- Keep platform-specific code in the appropriate source set.
- Treat addon packages as untrusted input: validate archive paths and sizes, validate manifests, require explicit permissions, and isolate execution.
- Never execute package-provided install hooks automatically.
- Do not embed account secrets in source code or generated resources.
- Add tests alongside parsers, package validation, runtime dispatch and sync conflict logic.
- Record build/test evidence for each implementation milestone.
