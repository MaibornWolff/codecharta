---
name: Fix the Bad items of the Dart sample findings
state: complete
version: 1
---

## Goal

Close the Bad items of `sample-projects/dart/FINDINGS.md`: the leaf kinds of extension types and interface classes, the
word `ignore` from analyzer directives, and record the decisions for the rest.

## Tasks

### 1. Leaf kinds
- an extension type is a `valueclass` leaf, an `abstract interface class` an `interface` leaf; a mixin, an extension and
  a typedef stay `class` (decided 2026-12-03: no new kinds)

### 2. Analyzer directives
- a Dart comment that is an analyzer directive (`// ignore: …`, `// ignore_for_file: …`) gives no domain words

### 3. Decisions in the reports
- nested function lines: each line counts for one function, the nested one keeps its own (decided 2026-12-03)
- Flutter's `init` stays filtered; `entity`/`repository`/`facade`, the bare `20`, German stop words and commented-out
  code stay as decided in October
- a constructor counts as a function when it has a body, as decided for Java: no Bad item
- rerun the parsers on `sample-projects/dart`, update FINDINGS.md and SUMMARY.md

## Steps

- [x] Complete Task 1: Leaf kinds
- [x] Complete Task 2: Analyzer directives
- [x] Complete Task 3: Decisions in the reports
- [x] Run `./gradlew ktlintCheck test` and the gate
