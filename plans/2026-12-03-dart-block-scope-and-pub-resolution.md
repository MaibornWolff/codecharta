---
name: Dart block scope, pub package resolution and the ccsh gate
state: complete
version: 1
---

## Goal

Fix the `ccsh gate` error of `feature/dart-language-support`, scope a Dart local to its block instead of its whole
member, and pick a package of a duplicated name the way `pub` does instead of by the longest shared folder path.

## Tasks

### 1. ccsh gate
- `Metric.kt` had 25 comment lines (max 23): drop the two KDoc lines the branch added that repeat the class name

### 2. Block scope
- a local binds its name in the block it is declared in, a loop variable in its `for`, a catch variable in its catch
  clause, a pattern variable in its `if`-case or switch case, a closure's parameter in the closure; a parameter of a
  member or function stays bound in all of it, a class member in all of the class
- probe `spec-block-scope` first, then `DartUses`; rewrite rule 1, decision 1 and the "Not supported" entry of `dart.md`

### 3. Pub package resolution
- for the package of the writing file (its nearest `pubspec.yaml`), in this order: `.dart_tool/package_config.json` of
  its folder or the nearest folder above (a workspace), then `dependency_overrides` of `pubspec_overrides.yaml`, then
  `dependency_overrides` and `dependencies`/`dev_dependencies` with a `path` of `pubspec.yaml`; then today's guess
- a `package_config.json` decides alone: a package it maps outside the analysis root, or does not list, means no file
- probes for a path dependency, an override and a package config with two packages of one name; `DartPackagesTest`
- rewrite "URIs" rule 1 and the "Not supported" entry of `dart.md`

### 4. Docs
- `dart.md` and the dependency parser docs: run `build_runner` (or `flutter gen-l10n`) before the analysis, so
  generated files are there to draw edges to

## Steps

- [x] Complete Task 1: ccsh gate
- [x] Complete Task 2: Block scope
- [x] Complete Task 3: Pub package resolution
- [x] Complete Task 4: Docs
- [x] Run `ccsh gate analysis`, `./gradlew ktlintCheck test`, the Dart probes and AppFlowy (edge share must not drop)

## Notes

- AppFlowy has no duplicated package name and no `package_config.json`: task 3 changes nothing there
- AppFlowy: file edges unchanged (9873), 2 more declaration edges from task 2, both right: a top-level name used beside
  a closure whose parameter or local has the same name
- a dependency given by version says nothing about where the package lies, as in a workspace it means the local one
