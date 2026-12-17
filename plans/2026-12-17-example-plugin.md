---
name: Example plugin
state: complete
version: 1
---

## Goal

Put a small, complete plugin in the repository that people can copy to write their own: a view, a lens of its own
and a producer, with build, pack and tests.

## Tasks

### 1. TODO markers plugin in `plugins/example`
- Own `package.json` (Vite library build, Vitest with jsdom, fflate for packing), outside the visualization's build
- `plugin.json` declaring a `plugin:todos` lens: per file its TODO and FIXME counts, lens-wide the number of scanned files
- One view in plain TypeScript: lists the files with markers, sortable (setting mirrored into the URL), opens a file on
  the map, jump target from the node context menu, hides excluded files, prints
- Types come from `visualization/plugin-api` through a tsconfig path

### 2. Producer
- Node script reading a map and the repository, writing a cc.json with the files carrying markers and the lens
- Joined with `ccsh merge`, checked with `ccsh check --plugin`

### 3. Docs
- README in the example walking through each file and the pipeline
- Link the example from the user docs page and the lens dev doc

## Steps

- [x] Complete Task 1: TODO markers plugin
- [x] Complete Task 2: Producer
- [x] Complete Task 3: Docs
- [x] Run the pipeline on a real map and load the plugin in the Web Studio

## Notes

- Not wired into CI; tests run with `npm test` inside the folder
- The producer and pack script are `.mjs` with JSDoc types: Node builds without type stripping (seen with 22.22.1 here)
  cannot run `.ts`, and the producer ships inside the plugin for users to run
- Verified: unifiedparser on `visualization/app`, producer, `ccsh merge` (leaf count unchanged), `ccsh check --plugin`
  exit 0; imported into the Web Studio with a throwaway e2e test: the view drew, a path opened the map, no console errors
- A sort setting only reaches the URL when the map was opened from a `file=` link (QueryParamsService.hasFile)
