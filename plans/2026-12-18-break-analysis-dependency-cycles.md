---
name: Break the dependency cycles and upward dependencies of the analysis
state: complete
version: 1
---

## Goal

`ccsh gate analysis` reports 17 cycles between files, 6 inside files and 22 upward dependencies. Remove their
causes so every dependency points one way, without changing behaviour.

## Tasks

### 1. Model: MutableNode is data, merging and inserting are operations on it
- The per-node `NodeMergerStrategy` has one implementation and one variation (folders the inserter creates
  merge their children): replace it with a flag on the node and turn `NodeMaxAttributeMerger` into a merger object
- Remove `merge` and `insertAt` from `Tree`, `Node` and `MutableNode` (Node only threw); callers use
  `NodeInserter` and the merger
- `Node.toMutableNode()` moves next to `MutableNode`, so the immutable node no longer knows its builder

### 2. MergeFilter: base class without knowledge of its subclasses
- Move the `recursive`/`leaf` factories out of the sealed base class
- Extract the name folding into its own class so `ReferenceIndex` is no inner class reaching back

### 3. GitLogParser: parent command without logic its subcommands need
- Move project building and log encoding detection out of `GitLogParser` into their own classes

### 4. Small layering fixes
- ccsh: `ManifestVersionProvider` into its own file, reading the manifest without naming `Ccsh`
- dialogProvider: `InputType` into its own file
- `ProjectStructurePrinter` moves down into AnalyserInterface, so StructureModifier no longer depends on a tool

### 5. Tree-sitter
- Split `NativeTreeSitter`: native library loading (used by `TreeSitterApi`) vs. grammar loading (uses it)
- `FfmNode` depends on a small interface the tree implements, not on `FfmSyntaxTree`
- Kotlin: parent-path lookup of class declarations into its own object used by both extractors
- JS/Python pattern extractors: one recursive function each instead of mutually recursive ones

## Steps

- [x] Complete Task 1: Model
- [x] Complete Task 2: MergeFilter
- [x] Complete Task 3: GitLogParser
- [x] Complete Task 4: Small layering fixes
- [x] Complete Task 5: Tree-sitter
- [x] ktlintCheck, tests and `ccsh gate analysis` show no cycles and one remaining upward dependency
- [x] Raise `cyclesBetweenFiles` and `cyclesInsideFiles` to error in `analysis/.codecharta.yml`

## Review Feedback Addressed

1. **CODE_QUALITY.md**: example still used `MergeResolverStrategy.recursive`; now `MergeResolvers.recursive`
2. **Python keyword pattern**: no test guarded the rewritten branch; added one that the keyword is no capture
3. **LogEncoding**: comment named a wrong fallback; corrected. The detector's input stream is now closed
4. **NodeMaxAttributeMerger**: KDoc states when children survive a merge
5. **Names**: `NativeTreeSitter` → `NativeGrammars`, `FfmNode.tree` → `context`, `manifest` → `ccshPackage`
6. **ProjectStructurePrinterTest**: "should" names, AAA comments, writes to its own stream instead of `System.out`

## Notes

- Out of scope, older behaviour, own PR: a keyword pattern's value (`case Point(x=px)`) is never captured in
  Python; a JS pair value with a default (`{ a: b = 1 }`) is probably not bound;
  `GitLogProjectBuilder.build` takes 7 parameters; `KotlinScopes` repeats the class-name lookup

- Pure refactoring: no CHANGELOG entry
- Result: 45 gate warnings down to 1, 0 cycles. The remaining upward dependency `TreeSitterApi.java` →
  `NativeLibraries.kt` stays by decision: the binding must be Java (`invokeExact`) and needs the Kotlin loader;
  the gate levels the `java/` and `kotlin/` source roots as sibling folders. `upward` therefore stays a warning
- Verified: ktlintCheck, unit tests, integration (golden) tests, `ccsh gate analysis` exits 0
