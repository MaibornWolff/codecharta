---
name: Dart support for the metrics, domain and dependency lenses
state: complete
version: 2
---

## Goal

Dart files (`.dart`) get metrics, domain words and dependencies, so all three lenses work on Dart and Flutter
projects. The grammar comes from `io.github.bonede:tree-sitter-dart` `master-a` on Maven Central.

## Tasks

### 1. Grammar spike
- add `tree-sitter-dart` `master-a` to `libs.versions.toml` and the `treeSitterExcavationSite` build
- the grammar loads on core 0.26.6 and parses the test project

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

## Steps

- [x] Complete Task 1: Grammar spike
- [x] Complete Task 2: Register the language
- [x] Complete Task 3: Metrics lens
- [x] Complete Task 4: Domain lens
- [x] Complete Task 5: Dependency lens
- [x] Complete Task 6: Docs and changelog
- [x] Run `./gradlew ktlintCheck test` and `npm run format:check`

## Notes

- `master-a` was built in May 2024 against core 0.22.6; it loads on core 0.26.6 like `objc` `main-a`
- test project: AppFlowy (`/AppFlowy/`, git-ignored, not committed): 1963 of 1976 Dart files parse without error;
  the rest use `extension type` or an unnamed `library;`, which the grammar predates
- AppFlowy: 98.4% of the imports between project files draw a file edge; the rest import generated parts that are
  not in the repository or names an outside package re-exports
- the visualization's source view (`sourceLanguage.ts`) has no Dart highlighting; out of scope here
