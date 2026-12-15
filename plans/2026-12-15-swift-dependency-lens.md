---
name: Swift dependency lens
state: complete
version: 1
---

## Goal

Swift files get the dependency lens, so all three lenses work on Swift, and the grammar moves to tree-sitter-swift
0.7.4 so Swift 5.9 macros and Swift 6 syntax parse. Task 1 of `2026-11-30-all-three-lenses-for-every-language.md`,
branch `feature/swift-dependency-lens`.

## Tasks

### 1. Grammar 0.7.4
- build `alex-pinkus/tree-sitter-swift` tag `0.7.4-with-generated-files` (ABI 14 parser) for the five platforms as
  `buildNative` does, into `treeSitterExcavationSite/libs/`; source, commit and license in `libs.versions.toml` and
  `resources/lib/tree-sitter-swift.LICENSE`
- re-check the Swift metric and extraction mappings against the new node types; Swift tests and goldens stay green, every
  changed value explained

### 2. Spec page
- `DependencyParser/docs/name-resolution/swift.md`, in the shape of `dart.md` and `rust.md`, with decisions 1–3 below and
  the derived ones (kinds of use by the resolved declaration as in C#, no member edge on a value as in Rust, `#if`
  branches all read as Go build tags, leaf kinds)

### 3. Probes
- one per rule under `sample-projects/regression/swift/spec-*`, expected edges from the rule; `known-gaps.md`; table in
  the spec page; compiled with a Swift toolchain where one runs here

### 4. Dependency lens
- TSE: Swift facts (declarations with kind and access level, extensions, imports, uses in signatures and bodies, local
  scopes); `SupportedLanguage.SWIFT`, `SwiftProject` (Package.swift targets), `SwiftAnalyzer`, `SwiftNameRules`
- one commit per group of gaps, test first

### 5. Sample project, docs and changelog
- rerun the three parsers on `sample-projects/swift/`, update `FINDINGS.md`
- `dependency.md` on gh-pages, READMEs, one `analysis/CHANGELOG.md` entry

## Steps

- [x] Complete Task 1: Grammar 0.7.4
- [x] Complete Task 2: Spec page
- [x] Complete Task 3: Probes
- [x] Complete Task 4: Dependency lens
- [x] Complete Task 5: Sample project, docs and changelog
- [x] Run all checks

## Notes

- decided by Christian on 2026-12-15: (1) bundle 0.7.4, 0.5.0 fails on 370 of 1759 files of Alamofire, swift-nio, TCA
  and Vapor, 0.7.4 on 79, each locally; (2) modules from the targets of every `Package.swift`, a file no target covers
  belongs to one module named after the analysis root; no Xcode projects; (3) an extension in another file is an
  implementation part as a Rust `impl` (rust.md decisions 3 and 10): it uses its type, a use of the type points at the
  declaration only, a member call on a value draws no edge
- logical path: module plus type, as Swift writes it (`CellarsAndCentaurs.Creature`); folders carry no namespace
- no Swift compiler here: download.swift.org is refused by the proxy, so the probes follow the language reference
  without being compiled
- 40 probes, 131 expected lines, all missing at the start
- derived on 2026-12-15 while implementing: decision 7 (top-level code is a script leaf, as php.md and typescript.md)
  and decision 8 (a type nested in an extension of a library type is found as a nested type, from vapor's
  `HTTPFields.LastModified`); 42 probes, all ok
- real-world check on Alamofire, swift-nio, TCA and vapor: exit 0, 1-2 s each, no edge from Sources into Tests; the
  remaining leaf-level noise comes from tree-sitter-swift parse errors (listed under "Not supported")
