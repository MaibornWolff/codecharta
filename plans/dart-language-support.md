---
name: Dart support for the metrics, domain and dependency lenses
state: complete
version: 4
---

## Goal

Dart files (`.dart`) get metrics, domain words and dependencies, so all three lenses work on Dart and Flutter
projects. The grammar is commit `0038280` of `UserNobody14/tree-sitter-dart`, compiled into `libs/` with zig.

## Tasks

### 1. Grammar spike
- first `master-a` from Maven Central; it predates Dart 3 syntax, so 13 AppFlowy files did not parse
- then built from upstream: zig 0.11 `cc -O2 -fPIC -shared` for the five platforms, as tree-sitter-ng's `buildNative`

### 2. Register the language
- `Language.DART` for `.dart`, `FileExtension.DART`, registered with `GrammarLibrary("dart")`

### 3. Metrics lens
- `DartMetricMapping`; a body stands beside its signature (`Metric.FunctionBodyBesideSignature`), and the selectors of
  a chain stand side by side, so chains are counted with `Metric.Counted` and `MetricCondition.Holds`

### 4. Domain lens
- `DartExtractionMapping`, `dart-keywords.txt`, Flutter stop words when a `pubspec.yaml` depends on Flutter

### 5. Dependency lens
- `dartFile()` facts in the grammar module; `DartProject`, `DartPackages`, `DartLibraries`, `DartAnalyzer`,
  `DartNameRules`; `docs/name-resolution/dart.md`; probes under `sample-projects/regression/dart/`
- `_test.dart` files and `integration_test/` folders are tests

### 6. Docs and changelog
- parser docs, READMEs, `analysis/CHANGELOG.md`

### 7. The rest
- extension types, a local scoped to its own member, Dart colouring in the source view

### 8. Review fixes
- 23 findings of a multi-agent review fixed test-first: export namespaces as a fixed point, conditional exports,
  pattern and loop variables, labels, mixin applications, external declarations, framework words for a relative path

## Steps

- [x] Complete Task 1: Grammar spike
- [x] Complete Task 2: Register the language
- [x] Complete Task 3: Metrics lens
- [x] Complete Task 4: Domain lens
- [x] Complete Task 5: Dependency lens
- [x] Complete Task 6: Docs and changelog
- [x] Complete Task 7: The rest
- [x] Complete Task 8: Review fixes
- [x] Run all checks (the visualization unit tests and lint need a run on macOS: the sandbox has no Linux build of their tools)

## Notes

- test project: AppFlowy (`/AppFlowy/`, git-ignored, not committed): all 1976 Dart files parse without error
- AppFlowy: 98.5% of the imports between project files draw a file edge; the rest import generated parts that are
  not in the repository or names an outside package re-exports
- extension members are matched by name alone: without type inference that cannot be told apart further
