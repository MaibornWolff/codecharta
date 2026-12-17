# Example plugin: TODO markers

A complete, small CodeCharta plugin to copy when you write your own. It adds a **TODOs** view to the Web Studio that
lists the files with `TODO` and `FIXME` comments, and brings that data in a lens of its own, written by a producer.

What a plugin is, and how a user imports one, is on the [Plugins](https://maibornwolff.github.io/codecharta/docs/visualization/user-controls/plugins)
page. The package and lens format are in [`dev_docs/cc-json-2.0-plugin-lenses.md`](../../dev_docs/cc-json-2.0-plugin-lenses.md).

## Try it

With Node 22.19 or newer:

```bash
npm ci
npm run build                     # dist/todos.ccplugin

# a map of your project, then the plugin's data for it, joined into one file
ccsh unifiedparser ~/my-project -o map.cc.json             # writes map.cc.json.gz
npm run produce -- map.cc.json.gz --repo ~/my-project -o todos.cc.json
ccsh merge map.cc.json.gz todos.cc.json -o combined.cc.json  # writes combined.cc.json.gz
ccsh check combined.cc.json.gz --plugin dist/todos.ccplugin
```

In the Web Studio, select **Plugins** → **Import plugin…**, choose `dist/todos.ccplugin`, then load `combined.cc.json.gz`.
The **TODOs** tab appears next to the other views, and a file's context menu offers **Show in TODOs**.

## The parts

| File | What it does |
| --- | --- |
| [`plugin.json`](plugin.json) | The manifest: the plugin's id, name and version, the plugin API it is written against, and the shape of its lens as JSON Schema. CodeCharta and `ccsh check` validate the lens against it. |
| [`src/index.ts`](src/index.ts) | The entry: its default export lists the plugin's views. |
| [`src/todosView.ts`](src/todosView.ts) | The view: how it is offered (label, jump target, availability) and `mount`, which draws it and follows the host. |
| [`src/todoRows.ts`](src/todoRows.ts) | The rows and summary the view shows, as plain functions of the plugin data, tested without a DOM. |
| [`src/testing/fakePluginApi.ts`](src/testing/fakePluginApi.ts) | A `PluginApi` in memory, to test the view as the Web Studio would drive it. |
| [`producer/todosLens.mjs`](producer/todosLens.mjs) | Builds the lens file: the files with markers, under the folders that hold them, and their markers by node id. |
| [`producer/todos-producer.mjs`](producer/todos-producer.mjs) | The command line around it: reads the map and the repository, writes the lens file. |
| [`scripts/pack.mjs`](scripts/pack.mjs) | Zips `plugin.json`, the bundled `index.js` and the producer into `dist/todos.ccplugin`. |

### The view

`mount(element, api)` gets an empty element and the plugin API. This view uses no framework, but any framework works
as long as everything is bundled into the one `index.js`. Through `api` it

- reads the shown maps with `api.data.current()`, its own lens in each map's `lens` keyed by node path, and redraws on
  `api.data.onChange`, which also fires when the reader selects a node or excludes files;
- keeps the sort order with `api.settings`; listing the key in `urlSettingKeys` puts it into a shared link;
- opens a file on the map with `api.navigate.toView("metrics", { path })`, and marks the file a reader jumps from with
  **Show in TODOs** through `api.navigate.onShowNode`;
- prints itself with `api.print()`.

`mount` returns what to do when the view goes away: here, unsubscribing from the host. A view that styles itself
prefixes its classes, as `todos-` here, because its element shares the page with the Web Studio; the host's colours are
available as CSS custom properties such as `--color-base-300`.

The API types come from [`visualization/plugin-api`](../../visualization/plugin-api/index.d.ts) through the path
`@codecharta/plugin-api` in [`tsconfig.json`](tsconfig.json). Only types are imported, so nothing of CodeCharta ends
up in the bundle.

### Bundling and packing

The Web Studio reads `index.js` out of the package and imports it from a blob URL. A module loaded that way has no
folder around it, so `index.js` must stand on its own:

- **One file, no imports left.** Neither `./util.js` nor `react` can be loaded: bundle every dependency in. Its
  default export is the plugin.
- **No chunks.** A dynamic `import()` makes a bundler split code into extra files the plugin cannot load.
  [`vite.config.ts`](vite.config.ts) turns that off with `codeSplitting: false`.
- **Styles and assets inside the JavaScript.** A separate `.css`, image or font file cannot be fetched. With Vite,
  import CSS as a string with `?inline` and put it into a `<style>` element in `mount`; library mode already inlines
  imported images and fonts as data URLs.
- **The rest of the package stays in the package.** Other files in the zip, like the producer, travel with the plugin,
  but the view cannot read them.

`npm run build` runs Vite in library mode (entry `src/index.ts`, ES module, `dist/index.js`), then
[`scripts/pack.mjs`](scripts/pack.mjs) zips `plugin.json` and `index.js` at the root of `dist/todos.ccplugin`, with the
producer next to them. Any bundler that writes one ES module works, and the package is a plain zip:

```bash
npx esbuild src/index.ts --bundle --format=esm --outfile=dist/index.js
zip -j dist/todos.ccplugin plugin.json dist/index.js
```

### The lens and its producer

CodeCharta runs no plugin code while analysing, so a plugin that needs data of its own brings a producer. It writes a
cc.json whose `files` hold the nodes it describes and whose `lenses` hold only `plugin:<id>`; `ccsh merge` joins that
with the map. The lens has

- `dataVersion`, equal to the manifest's `lens.dataVersion`; raise both when the shape of the data changes;
- `nodes`, an entry per node id, valid against `lens.nodeSchema`;
- `data`, lens-wide data valid against `lens.dataSchema`: here the number of files the producer read.

This producer reads the map to know which files it describes and their ids, so it never adds a file the map lacks. A
producer that does not read a map computes the ids itself, as the lens format describes. It is plain JavaScript with JSDoc
types, so it runs on any Node without a build while `tsc` still checks it; a producer can be written in any language.

## Make it your own

1. Copy this folder, and copy `visualization/plugin-api/index.d.ts` into it; point the `@codecharta/plugin-api` path
   in `tsconfig.json` at the copy.
2. Pick an id in `plugin.json` (lower-case letters, digits and hyphens) and describe your data in `lens`, or drop
   `lens` when your view only reads the maps.
3. Write your view in `src/` and your producer in `producer/`, and list the producer's files in `scripts/pack.mjs`.
4. `npm test`, `npm run typecheck`, `npm run build`.
