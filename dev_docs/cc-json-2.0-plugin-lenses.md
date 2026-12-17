# Plugins and their lenses

A plugin adds a view to the visualization without changing CodeCharta. It brings the data it shows in a
lens of its own, `lenses["plugin:<id>"]`, and declares that lens's shape in its manifest, so `ccsh check`
and the visualization can validate it. See [ADR 13](adr/2026-12-17-ADR_13_views_as_plugins.md).
[`plugins/example`](../plugins/example) is a complete plugin to start from.

## The plugin package

A plugin is a `.ccplugin` file: a zip holding, at its root,

| File | Required | Content |
| --- | --- | --- |
| `plugin.json` | yes | The manifest, below. |
| `index.js` | yes | One ES module with every dependency bundled in; its default export is the plugin (see the plugin API types in `visualization/plugin-api/`). |
| anything else | no | Ignored by CodeCharta: a producer, a README, a licence. |

```json
{
    "id": "report",
    "name": "Report",
    "version": "1.4.0",
    "apiVersion": 1,
    "description": "Health, risk and activity report",
    "lens": {
        "dataVersion": 1,
        "nodeSchema": { "type": "object", "properties": { "isTest": { "type": "boolean" } }, "additionalProperties": false },
        "dataSchema": { "type": "object", "properties": { "commits": { "type": "array" } }, "additionalProperties": false }
    }
}
```

- `id` matches `^[a-z][a-z0-9-]{0,63}$` and names the lens: `plugin:<id>`.
- `version` is the plugin's own version; `apiVersion` is the major of the plugin API it is written against.
- `lens` is optional: a plugin that only reads the core lenses declares none.
- `lens.nodeSchema` and `lens.dataSchema` are JSON Schema draft-07. A part without a schema must be absent
  from the lens (an empty `nodes` counts as absent): a plugin carries no data it did not declare.
- Other top-level keys are ignored, so a manifest written for a newer CodeCharta still reads; `lens` takes no
  other keys.

## The lens

```json
"lenses": {
    "plugin:report": {
        "dataVersion": 1,
        "nodes": { "<node id>": { "isTest": true } },
        "data": { "commits": [] }
    }
}
```

- `dataVersion` (integer ≥ 1, required) must equal the manifest's `lens.dataVersion`. A plugin changing the
  shape of its data bumps it.
- `nodes` (optional) maps node ids from `files` to an entry valid against `nodeSchema`. Every id names a node
  of the file.
- `data` (optional) is lens-wide data valid against `dataSchema`.
- No other keys. The cc.json schema checks only this envelope; the content is checked against the manifest.

A node id is `sha256(<type><canonical path>)[:16]` in lower-case hex, where `<type>` is `File` or `Folder`
and the canonical path starts at `/` without the `root` segment (`/src/App.kt`), NFC-normalised. A producer
can compute ids itself without reading the map.

## Producing a lens

ccsh runs no plugin code. A plugin brings its own producer, in any language, which writes a cc.json whose
`files` hold the nodes it describes and whose `lenses` hold only its plugin lens. `ccsh merge` joins it with
the map:

```bash
my-report-producer --repo . -o report.cc.json
ccsh merge map.cc.json report.cc.json -o combined.cc.json
ccsh check combined.cc.json --plugin report.ccplugin
```

## How the tools treat a plugin lens

| Tool | Behaviour |
| --- | --- |
| `ccsh merge` | Unites `nodes` by id; the same node with different entries is refused, naming plugin and node. `data` is kept when one side has it or both are equal, else refused. Different `dataVersion`s are refused. |
| `ccsh modify` | Moves `nodes` with their files and drops the entries of removed files. |
| `ccsh check` | Checks the envelope always. With `--plugin <file.ccplugin>` it also checks the content against the manifest; a plugin lens without a matching `--plugin` is a warning. |
| Visualization | Keeps every plugin lens of a loaded file. An installed plugin gets its lens validated against its manifest; a lens no installed plugin declares, or with another `dataVersion`, is a warning on load and stays unused. |
