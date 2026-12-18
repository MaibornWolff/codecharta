---
name: Visualization dependency layering
state: complete
version: 1
---

## Goal

Clear the dependency warnings `ccsh gate visualization` reports: the cycles inside files and the upward
dependencies, without raising or loosening any rule.

## Tasks

### 1. Move shared code down to where its users can reach it
- Dependency bar card and popover classes out of `dependencyBar/` into a folder of their own
- `edgeStyleChoices` out of `edgeStyleSegment/` into a folder of their own
- The pure part of `renderInvalidation` next to the render service; the ngrx action mapping stays in the
  effect folder as `invalidationForAction`, since only `effects/` may import ngrx

### 2. Keep e2e tests in the feature that sits higher
- Excluding from the explorer context menu: into the node context menu e2e
- Applying a scenario to the metrics bar: into `metricsBarScenarios.e2e.ts` next to the metrics bar

### 3. Unwind the cycles inside files
- `CodeMapNode`: one interface instead of a base that names its own subtype
- `inkCentre`: name the context type instead of deriving it from the function
- `radialTreemapLayout`, `jsonBytes`: the recursion stays in one function

### 4. Break the recursive explorer component
- `ExplorerTreeNodeComponent` renders one row and holds its state, with a slot for its children
- `ExplorerTreeLevelComponent` recurses through an `ng-template` of its own instead of its own selector
- Drop the accept entries for it from `.codecharta.yml`

## Steps

- [x] Complete Task 1: Move shared code down
- [x] Complete Task 2: Keep e2e tests in the higher feature
- [x] Complete Task 3: Unwind the cycles inside files
- [x] Complete Task 4: Break the recursive explorer component
- [x] Gate, tests, lint, type check and format all green
- [x] Cycles inside files and upward dependencies are errors, so a new one fails the gate

## Notes

- Structural only: no behaviour change, so no CHANGELOG entry
- Verified: gate (no rule broken), format, tsc, lint, unit tests, the full e2e suite (149)
