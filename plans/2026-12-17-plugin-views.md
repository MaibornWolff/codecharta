---
name: Plugin views
issue: <none>
state: complete
version: 1
---

## Goal

Let a user write a view (such as the fork's report in `Ideas/CodeChartaReport`, commit `087e3ad4e`) outside
CodeCharta and import it as a plugin, without a fork or a rebuild. The plugin declares the cc.json data it
needs, and both `ccsh check` and the visualization validate that data against the plugin's own schema.

## Decisions

- **Runtime import**: the user imports a `.ccplugin` file in the UI. The app keeps it in IndexedDB, and the
  desktop app also reads a plugins folder. Plugins are never loaded from a URL or a query parameter.
- **Trusted, not sandboxed**: a plugin runs in the page with full rights, behind a confirmation on the first
  import that says so.
- **Declared data only**: a plugin's data lives in its own lens, `lenses["plugin:<id>"]`, and the manifest
  carries the JSON Schema for it. A file carrying a plugin lens that no installed plugin declares still
  loads, shows a warning that names the plugin, and the data goes unused.
- **The plugin brings its own producer**: a script or CLI in any language writes a cc.json containing only
  its lens, and `ccsh mergefilter` joins it with the map. ccsh runs no plugin code.

## Tasks

### 1. Plugin package and lens format (docs + schema)
- `.ccplugin` = zip containing `plugin.json` (manifest), `index.js` (ES module bundle, all dependencies
  inlined, echarts included if needed) and optionally `producer/` and `README.md`.
- Manifest: `id`, `name`, `version`, `apiVersion` (plugin API major), `lens: { dataVersion, nodeSchema,
  dataSchema }`.
- Lens envelope: `{ dataVersion, nodes?: { <nodeId>: <nodeSchema> }, data?: <dataSchema> }`. Node ids follow
  the existing rule (`sha256(type + canonical path)[:16]`), so a producer can compute them itself.
- Reserve the `plugin:` prefix in `ccJson2Schema.json` (a `patternProperties` entry checks only the envelope)
  and in `dev_docs/cc-json-2.0-format.md`. Core lenses never use the prefix.
- ADR: views as plugins, the trust model, data only through declared lenses.

### 2. Analysis: plugin lenses as a known lens kind
- `LensSet`: lift `plugin:*` lenses out of `opaqueLenses` into a typed `PluginLens` (`dataVersion`, `nodes` by
  id, `data` as JSON).
- Rekeying (StructureModifier) moves and drops `nodes` the same way it does for the domain lens, instead of
  refusing the file.
- Merging (MergeFilter): union of `nodes` by id; the same node in both inputs with different entries →
  refuse and name the plugin and node. `data` is kept when only one side has it or both are equal, and
  otherwise refused.
- `ccsh check --plugin <file.ccplugin>` (repeatable): validates each declared lens against the manifest's
  schemas and its `dataVersion`. A plugin lens without a matching `--plugin` → warning, not an error.

### 3. Visualization: view registry (structural, no behaviour change)
- One registry of view descriptors (`id`, `label`, `icon`, `title`, `modeGroupLabel`, `jumpTarget`,
  `isAvailable`) replaces the hard-coded `routePaths`, `VIEW_TABS`, `groupLabels` and `JUMP_TARGETS`.
- The built-in views (metrics, domain, dependencies) register through it, and `ViewId` becomes a registry key.
- The routes stay static: one extra route `plugin/:viewId` renders a generic `PluginViewHostComponent`, so the
  router is never reconfigured at runtime.

### 4. Visualization: plugin lenses on load
- `ccJson2ToCCFile` keeps every `plugin:*` lens raw on the loaded file, its node ids translated to paths.
- Validation runs when a plugin asks for its data, with Ajv against the installed manifest (already a
  dependency), so a plugin installed after the file still sees the data without a reload.
- File load: one warning per plugin lens that no installed plugin declares, and per `dataVersion` major that
  doesn't match.

### 5. Visualization: plugin API v1 (`plugins/` home, behind a facade)
- Contract: `index.js` default-exports `{ views: [{ id, label, icon, title, isAvailable(data),
  mount(element, api) => unmount }], contextMenuEntries?: [{ label, icon, viewId }] }`.
- `api.data`: `current()` → its own versioned public model per shown file: path tree with attributes,
  attribute types and descriptors, edges, clusterings, and the plugin's validated lens (by path). Also
  focus, exclusions and the selected node. `onChange(callback)` returns an unsubscribe function. Neither
  ngrx nor internal types leak.
- `api.settings`: `get`, `set` and `onChange` per plugin, persisted in IndexedDB. Keys the view declares as
  `urlKeys` are mirrored into the query string as `p.<id>.<key>`.
- `api.navigate`: `toView(viewId, { path })` through the existing view handoff, and `showOnMap(path)`.
- `api.print()` prints only the plugin's element. `api.theme` documents the host's CSS custom properties.
- Isolation from faults: a throwing `mount` or `isAvailable` shows an error state in the view and never
  breaks the app. A plugin with a different `apiVersion` major is refused on import.
- Publish the API types as a types-only package (`visualization/plugin-api/`), so a plugin compiles against
  them without the app.

### 6. Visualization: plugin manager
- A dialog to import a `.ccplugin` (unzipped with fflate), list plugins with their version and lens, turn
  them on or off, and remove them. The first import of a plugin id shows the "runs code with full access"
  confirmation.
- Load enabled plugins at startup from IndexedDB. Desktop also loads from `<userData>/plugins/`, the folder
  shown in the dialog.
- Re-import of the same id replaces it after showing old → new version.

### 7. Tests, docs, changelogs
- Unit tests per task. An e2e test with a minimal fixture plugin (one view, one lens) covers import,
  confirmation, tab, context-menu jump, a setting that survives a reload, a lens warning and removal.
- gh-pages: "Writing a plugin" (package layout, manifest, lens envelope, node id rule, API, producer and
  `mergefilter` workflow, `ccsh check --plugin`) and "Using plugins".
- CHANGELOG entries: visualization (plugins), analysis (`ccsh check --plugin`, plugin lenses survive merge
  and restructure).

### 8. Proof: the report as a plugin (outside this repo)
- New repo from `Ideas/CodeChartaReport`: move `lenses/report/**` over nearly as-is (it is plain TS over
  `ReportSource`), rewrite the ~40 Angular components for `mount()` (Lit or plain DOM) and bundle echarts.
- Producer: commit details, test links and SBOM rows from the fork's analysis commit `09cb4143f` → lens
  `plugin:report`, merged with `mergefilter`.
- `reportState` → `api.settings` with `urlKeys`. People aliases move into the plugin.
- Gaps the port uncovers go back into the v1 API before it is released.

## Steps

- [x] Complete Task 1: Plugin package and lens format
- [x] Complete Task 2: Analysis plugin lenses (rekey, merge, `ccsh check --plugin`)
- [x] Complete Task 3: View registry (structural commit first)
- [x] Complete Task 4: Plugin lenses on load
- [x] Complete Task 5: Plugin API v1
- [x] Complete Task 6: Plugin manager
- [x] Complete Task 7: Tests, docs, changelogs
- [x] Complete Task 8: Report plugin proves the API (separate repo)

## Notes

- Order: 3 (structural) → 1 → 2 and 4 → 5 → 6 → 7. Task 8 runs alongside 5 and 6, so the API is shaped by
  a real plugin before v1 is frozen.
- Nothing a plugin needs comes from a 1.x file: plugin lenses exist only in cc.json 2.x.
- The view handoff, keep-alive routes and spinner guard already exist in `routing/`. The plugin host reuses
  them instead of adding its own.
- Built differently from the outline: the plugin route is `plugin/:pluginId/:viewId`; a view offers itself in
  the context menu through `jumpTarget` instead of a separate `contextMenuEntries`; showing a node on the map
  is `navigate.toView("metrics", { path })`.
- Task 8 lives in `Ideas/codecharta-report-plugin`. It added to v1: `excludedPaths` in `api.data`, the cycle and
  layer flags on edges, and `settings.set(key, undefined)` deleting a setting. `api.theme` is not needed: the
  host's CSS custom properties reach a plugin's shadow root. Still open: telling a kept-alive view whether it
  is shown, so a plugin can skip work in the background.
- Out of scope for v1: sandboxed (iframe) plugins, plugins that change the 3D map, analysis-side plugin code,
  a plugin catalogue.
