---
name: Dart sample project with FINDINGS.md
state: complete
version: 1
---

## Goal

`sample-projects/dart/` is a "Cellars and Centaurs" Flutter package by `sample-projects/README.md`, like every other
language, and its `FINDINGS.md` reports what `unifiedparser`, `dependencyparser` and `domainlanguageparser` find in it.

## Tasks

### 1. Project
- Dart package layout: `pubspec.yaml` depending on Flutter, `lib/cellars_and_centaurs.dart`, the four layers below
  `lib/src/`, `test/creature_service_test.dart`, a path-dependency package `packages/dice_bag`
- the shared domain model and the 12 stress constructs, the domain texts and identifier forms, `Zentaurenhoehle`
- Dart's own constructs: `part`/`part of`, a missing generated `*.g.dart` part, `export` with `show`, conditional
  import, prefix import, `show`/`hide`, extension, extension type, mixin, sealed class, records and patterns
- Flutter: a `CreatureCard` widget that renders a `SpeedBadge` widget of a second file

### 2. Expected values
- `EncounterResolver` and `EncounterEdgeCases` counted by hand into FINDINGS.md before the first run

### 3. Runs and report
- the commands of "How to run"; FINDINGS.md by the template, the verdict without decisions
- README language lists and the SUMMARY.md overview row

## Steps

- [x] Complete Task 1: Project
- [x] Complete Task 2: Expected values
- [x] Complete Task 3: Runs and report

## Notes

- Dart identifiers are ASCII only, so the German type is `Zentaurenhoehle` with the field `ruestungsklasse`
- result: dependency 90 / 90 file edges, `EncounterResolver` 14 / 21 / 6 as counted, 17 / 7 domain words; the
  differences in `EncounterEdgeCases` all follow conventions SUMMARY.md already decided, except constructors with a body
- the verdict items carry no decisions yet
