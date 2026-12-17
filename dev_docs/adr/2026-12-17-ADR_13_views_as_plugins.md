---
categories:
  - ADR
tags:
  - visualization
  - analysis
  - format
title: "ADR 13: Views as Plugins"
---

Some views are worth having for one team and not worth releasing: a fork's report view took about 8,000
lines across the visualization, a new state slice, the cc.json schema and two analysers. Keeping such a
view in a fork means rebasing it onto every release.

# Status

accepted

# Decision

A view can live outside CodeCharta as a **plugin** the user imports at runtime.

- **Package**: a `.ccplugin` zip with a manifest (`plugin.json`) and one bundled ES module (`index.js`).
  It is imported through the UI and kept in IndexedDB; the desktop app also reads a plugins folder. A
  plugin is never loaded from a URL, so a shared link cannot run code.
- **Trust**: a plugin runs in the page with the app's rights. The first import says so and asks for
  confirmation. Sandboxing is left for when plugins come from strangers.
- **API**: a plugin draws into an element it is handed (`mount(element, api)`) with whatever it likes, and
  sees CodeCharta only through a small versioned API: read-only data, its own settings, navigation. ngrx,
  selectors and Angular services stay internal, so they can keep changing.
- **Data**: a plugin's data lives in its own lens, `lenses["plugin:<id>"]`, whose shape the manifest
  declares as JSON Schema. Both `ccsh check` and the visualization validate it; nothing undeclared rides
  along. A file whose plugin is not installed still loads, with a warning.
- **Producers**: ccsh runs no plugin code. A plugin brings its own producer, and `ccsh merge` joins its
  output with the map. Merge and modify know the lens envelope, so they move and unite plugin lenses
  without knowing their content.

See [plugins and their lenses](../cc-json-2.0-plugin-lenses.md) for the format.

# Consequences

- Built-in views register through the same view registry a plugin view does.
- The plugin API is a public contract: a breaking change is a new `apiVersion` major.
- A plugin cannot change the 3D map or add analysers.
- The content security policy allows `blob:` scripts, since a plugin's module is imported from a blob URL.
  Nothing but an imported plugin creates one.
