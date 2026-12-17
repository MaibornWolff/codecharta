---
title: "Plugins"
description: "Add views of your own to the Web Studio with a plugin: import a .ccplugin file, bring the data it shows in your cc.json, and write one yourself."
---

A plugin adds views to the Web Studio without changing CodeCharta. Each of its views gets a tab next to the Metric,
Domain and Dependencies views and can be opened from a node's context menu. A plugin may bring data of its own, which
travels inside your cc.json and is checked against what the plugin declares.

## Using a plugin

1. Select **Plugins** in the nav bar.
2. Select **Import plugin…** and choose a `.ccplugin` file.
3. Read the confirmation and select **Import**.

:::caution
A plugin runs code with full access to the Web Studio and the maps you load. Import only plugins whose source you
trust.
:::

The plugin stays installed in your browser. In the same dialog you can turn it off or remove it. Importing a plugin with
the id of an installed one replaces it.

The desktop app also starts every `.ccplugin` file in its plugins folder; the Plugins dialog names that folder.

### Data a plugin brings

A plugin that needs data of its own reads it from a lens in your cc.json, `lenses["plugin:<id>"]`. The plugin comes with
its own tool that writes this data; join its output with your map using `ccsh merge`:

```bash
my-plugin-producer --repo . -o plugin.cc.json
ccsh merge map.cc.json plugin.cc.json -o combined.cc.json
ccsh check combined.cc.json --plugin my-plugin.ccplugin
```

When you load a map, the Web Studio checks the data of each installed plugin against that plugin. You see a warning
when a map carries data for a plugin that is not installed or is turned off, and when the data does not match the
plugin; such data stays unused.

## Writing a plugin

A `.ccplugin` file is a zip holding at its root:

| File          | Content                                                                         |
| ------------- | ------------------------------------------------------------------------------- |
| `plugin.json` | The manifest: who the plugin is and the shape of the data it brings.            |
| `index.js`    | One ES module with every dependency bundled in; its default export the plugin. |

```json
{
    "id": "notes",
    "name": "Notes",
    "version": "1.0.0",
    "apiVersion": 1,
    "description": "Notes on files",
    "lens": {
        "dataVersion": 1,
        "nodeSchema": { "type": "object", "properties": { "note": { "type": "string" } }, "additionalProperties": false }
    }
}
```

`id` is lower-case letters, digits and hyphens. `nodeSchema` describes the entry of each node, `dataSchema` the data
that belongs to the map as a whole, both as JSON Schema draft-07. Leave out `lens` when the plugin only reads the maps.
Raise `dataVersion` whenever the shape of the data changes.

```js
export default {
    views: [
        {
            id: "list",
            label: "Notes",
            jumpTarget: {},
            isAvailable: data => data.files.some(file => file.lens !== null),
            mount(element, api) {
                element.style.whiteSpace = "pre-line"
                const show = data => {
                    element.textContent = Object.entries(data.files[0]?.lens?.nodes ?? {})
                        .map(([path, entry]) => `${path}: ${entry.note}`)
                        .join("\n")
                }
                show(api.data.current())
                return api.data.onChange(show)
            }
        }
    ]
}
```

`mount` draws the view into its element, with any framework or none, and returns what to do when the view goes away.
Through `api` a view reads the shown maps and its own lens, keeps settings, opens other views and nodes, and prints
itself. The TypeScript types of the API are in
[`visualization/plugin-api`](https://github.com/MaibornWolff/codecharta/tree/main/visualization/plugin-api), and the
format of the package and the lens in
[`dev_docs/cc-json-2.0-plugin-lenses.md`](https://github.com/MaibornWolff/codecharta/blob/main/dev_docs/cc-json-2.0-plugin-lenses.md).

To start, copy the example plugin in
[`plugins/example`](https://github.com/MaibornWolff/codecharta/tree/main/plugins/example): a view written in TypeScript
without a framework, a lens with its producer, tests, and a build that packs the `.ccplugin` file. Its README also explains
what a bundle must look like to load: a single file, no code split off, styles and assets inlined.
