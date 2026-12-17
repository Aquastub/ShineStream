# SSPL Package Format

**Format name:** ShineStream Plugin Package  
**Extension:** `.sspl`  
**Specification status:** Initial draft for implementation review  
**Compatibility goal:** Replace the legacy `.bex` extension while retaining its useful package capabilities and addon metadata model.

## 1. Package container

An SSPL file is a ZIP-compatible archive with the `.sspl` extension. The archive must contain exactly one root `manifest.json`. Paths are relative to the archive root.

Suggested layout:

```text
example-addon.sspl
├── manifest.json
├── icon.png                 (optional)
├── assets/                  (optional)
├── wasm/                    (optional)
│   └── addon.wasm
├── python/                  (optional; Android runtime only in this phase)
│   └── main.py
└── scripts/                 (optional)
```

The package can contain a WASM entry point, a Python entry point, or both. The runtime selected by the manifest must be available on the current platform. A missing runtime must produce a clear unsupported-runtime error; do not silently substitute another runtime.

## 2. Manifest

The manifest is UTF-8 JSON. Version 1 requires the following fields:

```json
{
  "format": "sspl",
  "formatVersion": 1,
  "id": "org.example.sample-addon",
  "name": "Sample Addon",
  "version": "1.0.0",
  "description": "An example ShineStream addon.",
  "author": "Example Author",
  "runtime": {
    "type": "wasm",
    "entry": "wasm/addon.wasm"
  },
  "permissions": [],
  "capabilities": []
}
```

### Required fields

| Field | Type | Meaning |
|---|---|---|
| `format` | string | Must be `sspl`. |
| `formatVersion` | integer | Manifest contract version; currently `1`. |
| `id` | string | Stable reverse-domain addon identifier. |
| `name` | string | Human-readable addon name. |
| `version` | string | Semantic version of the addon. |
| `description` | string | Short explanation of the addon. |
| `author` | string | Addon author or publisher. |
| `runtime` | object | Runtime type and package-relative entry point. |
| `permissions` | array | Requested permissions; empty when none are needed. |
| `capabilities` | array | Declared addon features. |

Supported runtime type values in this phase:
- `wasm`: existing WASM runtime/API; compatibility must be preserved.
- `python`: Android Python runtime hosted by Chaquopy.

## 3. Permissions and capabilities

Permissions must be declared in the manifest and presented to the user before activation when they grant access to user data, network access, or platform resources. Unknown permissions must not be granted automatically.

Capabilities describe what the addon provides (for example, metadata providers, library tools, playback integrations or UI extensions). They do not grant permissions by themselves.

The exact permission and capability identifiers must be registered in the implementation's central allowlist. An addon cannot invent a permission by adding a string to its manifest.

## 4. Validation and safety

Installers and importers must:
- Reject archives with duplicate or ambiguous manifest paths.
- Reject absolute paths, parent-directory traversal and paths escaping the extraction root.
- Enforce configurable compressed and expanded size limits.
- Validate JSON types, required fields, identifier syntax, version syntax and entry-point existence.
- Reject unsupported format versions and runtime types with actionable errors.
- Never execute code during import, inspection, preview or installation.
- Require explicit user action to enable an addon.
- Keep addon data in an isolated per-addon directory.
- Apply runtime and permission policy before execution.

## 5. Lifecycle

The addon manager should expose explicit states such as discovered, installed, disabled, enabled, update-available and error. Installation, update, enable, disable and uninstall are separate operations. Updates must not silently broaden an addon's granted permissions.

## 6. Backward compatibility

The `.sspl` extension is the new package extension. Existing `.bex` packages should be supported through a compatibility importer only after the repository's actual legacy package structure has been inventoried. Do not guess or rewrite legacy manifests. A migration must preserve addon identity, metadata, assets and supported runtime entry points.

## 7. Versioning

The `formatVersion` field versions this package contract independently of an addon's own `version`. Future incompatible manifest changes require a new format version and an explicit migration path.
